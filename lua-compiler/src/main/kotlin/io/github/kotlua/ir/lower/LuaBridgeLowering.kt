/*
 * Copyright 2026 The kotlua Authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.github.kotlua.ir.lower

import io.github.kotlua.ir.LuaIrBackendContext
import io.github.kotlua.ir.lower.coroutines.LuaAddContinuationToFunctionCallsLowering
import io.github.kotlua.ir.lower.coroutines.LuaSuspendFunctionsLowering
import io.github.kotlua.ir.utils.luaFunctionSignature
import org.jetbrains.kotlin.backend.common.FileLoweringPass
import org.jetbrains.kotlin.backend.common.lower.coroutines.AddContinuationToNonLocalSuspendFunctionsLowering
import org.jetbrains.kotlin.backend.common.phaser.PhasePrerequisites
import org.jetbrains.kotlin.descriptors.Modality
import org.jetbrains.kotlin.ir.IrElement
import org.jetbrains.kotlin.ir.UNDEFINED_OFFSET
import org.jetbrains.kotlin.ir.backend.js.utils.realOverrideTarget
import org.jetbrains.kotlin.ir.builders.declarations.addFunction
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.declarations.IrDeclarationOrigin
import org.jetbrains.kotlin.ir.declarations.IrFile
import org.jetbrains.kotlin.ir.declarations.IrParameterKind
import org.jetbrains.kotlin.ir.declarations.IrSimpleFunction
import org.jetbrains.kotlin.ir.expressions.impl.IrCallImpl
import org.jetbrains.kotlin.ir.expressions.impl.IrGetObjectValueImpl
import org.jetbrains.kotlin.ir.expressions.impl.IrGetValueImpl
import org.jetbrains.kotlin.ir.expressions.impl.IrReturnImpl
import org.jetbrains.kotlin.ir.symbols.IrSimpleFunctionSymbol
import org.jetbrains.kotlin.ir.types.isUnit
import org.jetbrains.kotlin.ir.util.copyTo
import org.jetbrains.kotlin.ir.util.copyTypeParametersFrom
import org.jetbrains.kotlin.ir.util.defaultType
import org.jetbrains.kotlin.ir.util.implicitCastIfNeededTo
import org.jetbrains.kotlin.ir.util.isEffectivelyExternal
import org.jetbrains.kotlin.ir.util.isInterface
import org.jetbrains.kotlin.ir.util.isReal
import org.jetbrains.kotlin.ir.util.makeTypeParameterSubstitutionMap
import org.jetbrains.kotlin.ir.util.nonDispatchParameters
import org.jetbrains.kotlin.ir.util.parentAsClass
import org.jetbrains.kotlin.ir.util.passTypeArgumentsFrom
import org.jetbrains.kotlin.ir.util.remapTypeParameters
import org.jetbrains.kotlin.ir.util.resolveFakeOverride
import org.jetbrains.kotlin.ir.util.substitute
import org.jetbrains.kotlin.ir.visitors.IrVisitorVoid
import org.jetbrains.kotlin.ir.visitors.acceptChildrenVoid
import org.jetbrains.kotlin.ir.visitors.acceptVoid

@PhasePrerequisites(
    LuaSuspendFunctionsLowering::class,
    AddContinuationToNonLocalSuspendFunctionsLowering::class,
    LuaAddContinuationToFunctionCallsLowering::class,
)
class LuaBridgeLowering(
    private val context: LuaIrBackendContext,
) : FileLoweringPass {
    private val irBuiltIns = context.irBuiltIns

    override fun lower(irFile: IrFile) {
        val classes = mutableListOf<IrClass>()
        irFile.acceptVoid(
            object : IrVisitorVoid() {
                override fun visitElement(element: IrElement) {
                    element.acceptChildrenVoid(this)
                }

                override fun visitClass(declaration: IrClass) {
                    classes += declaration
                    super.visitClass(declaration)
                }
            },
        )
        for (klass in classes) {
            processClass(klass)
        }
    }

    private fun processClass(klass: IrClass) {
        if (klass.isEffectivelyExternal() || klass.isExpect || klass.thisReceiver == null) return

        val memberFunctions =
            klass.declarations
                .filterIsInstance<IrSimpleFunction>()
                .filter { it.dispatchReceiverParameter != null }

        val existingSignatures =
            memberFunctions
                .filter { !it.isFakeOverride }
                .mapTo(hashSetOf()) { luaFunctionSignature(it) }

        for (fn in memberFunctions) {
            if (fn.modality == Modality.ABSTRACT) continue

            val (bridgesDfsRoots, implementedDfsRoots) =
                if (fn.isRealOrOverridesInterface) {
                    fn.overriddenSymbols to emptyList()
                } else {
                    fn.overriddenSymbols.partition { it.owner.modality == Modality.ABSTRACT }
                }

            if (bridgesDfsRoots.isEmpty()) continue

            val implementation = if (fn.isRealOrOverridesInterface) fn else fn.realOverrideTarget
            if (implementation.isFakeOverride ||
                implementation.modality == Modality.ABSTRACT ||
                implementation.dispatchReceiverParameter == null ||
                implementation.body == null
            ) {
                continue
            }

            val implementationSignature = luaFunctionSignature(implementation)

            val implementedBridges = hashSetOf<String>()
            dfsForOverrides(implementedDfsRoots) { override ->
                implementedBridges += luaFunctionSignature(override)
            }

            val bridgesToGenerate = linkedMapOf<String, IrSimpleFunction>()
            dfsForOverrides(bridgesDfsRoots) { override ->
                val signature = luaFunctionSignature(override)
                if (signature != implementationSignature && signature !in implementedBridges) {
                    bridgesToGenerate.putIfAbsent(signature, override)
                }
            }

            for ((signature, overridden) in bridgesToGenerate) {
                if (existingSignatures.add(signature)) {
                    createBridge(klass, implementation, overridden)
                }
            }
        }
    }

    private val IrSimpleFunction.isRealOrOverridesInterface: Boolean
        get() = isReal || resolveFakeOverride()?.parentAsClass?.let { it.isInterface && !it.isEffectivelyExternal() } == true

    private fun dfsForOverrides(
        currentFunction: IrSimpleFunction,
        afterChild: (IrSimpleFunction) -> Unit,
    ) {
        dfsForOverrides(currentFunction.overriddenSymbols, afterChild)
        if (currentFunction.isRealOrOverridesInterface) {
            afterChild(currentFunction)
        }
    }

    private fun dfsForOverrides(
        functions: List<IrSimpleFunctionSymbol>,
        afterChild: (IrSimpleFunction) -> Unit,
    ) {
        for (currentFunction in functions) {
            dfsForOverrides(currentFunction.owner, afterChild)
        }
    }

    private fun createBridge(
        klass: IrClass,
        target: IrSimpleFunction,
        overridden: IrSimpleFunction,
    ): IrSimpleFunction {
        val bridge =
            klass.addFunction {
                startOffset = target.startOffset
                endOffset = target.endOffset
                origin = IrDeclarationOrigin.BRIDGE
                name = overridden.name
                modality = Modality.FINAL
                visibility = overridden.visibility
                isSuspend = overridden.isSuspend
            }
        bridge.overriddenSymbols = listOf(overridden.symbol)
        bridge.copyTypeParametersFrom(overridden)

        val substitutionMap = makeTypeParameterSubstitutionMap(overridden, bridge)
        bridge.returnType = overridden.returnType.substitute(substitutionMap)

        val dispatchParam = klass.thisReceiver!!.copyTo(bridge, type = klass.defaultType)
        bridge.parameters =
            listOf(dispatchParam) +
            overridden.nonDispatchParameters.map { param ->
                param.copyTo(
                    bridge,
                    defaultValue = null,
                    type = param.type.substitute(substitutionMap),
                    varargElementType = param.varargElementType?.substitute(substitutionMap),
                )
            }

        val targetReturnType =
            if (target.typeParameters.isNotEmpty() && bridge.typeParameters.size == target.typeParameters.size) {
                target.returnType.remapTypeParameters(target, bridge)
            } else {
                target.returnType
            }

        val call =
            IrCallImpl(
                startOffset = UNDEFINED_OFFSET,
                endOffset = UNDEFINED_OFFSET,
                type = targetReturnType,
                symbol = target.symbol,
                typeArgumentsCount = target.typeParameters.size,
            ).apply {
                if (target.typeParameters.isNotEmpty() && bridge.typeParameters.size == target.typeParameters.size) {
                    passTypeArgumentsFrom(bridge)
                }
                val bridgeNonDispatch = bridge.nonDispatchParameters
                var nonDispatchIdx = 0
                for (targetParam in target.parameters) {
                    when (targetParam.kind) {
                        IrParameterKind.DispatchReceiver -> {
                            arguments[targetParam.indexInParameters] =
                                IrGetValueImpl(UNDEFINED_OFFSET, UNDEFINED_OFFSET, dispatchParam.type, dispatchParam.symbol)
                        }

                        else -> {
                            if ((target.isSuspend xor bridge.isSuspend) && nonDispatchIdx >= bridgeNonDispatch.size) {
                                break
                            }
                            val bridgeParam = bridgeNonDispatch[nonDispatchIdx++]
                            val argGet = IrGetValueImpl(UNDEFINED_OFFSET, UNDEFINED_OFFSET, bridgeParam.type, bridgeParam.symbol)
                            arguments[targetParam.indexInParameters] = argGet.implicitCastIfNeededTo(targetParam.type)
                        }
                    }
                }
            }

        val bodyStatements =
            if (bridge.returnType.isUnit()) {
                listOf(
                    call,
                    IrReturnImpl(
                        UNDEFINED_OFFSET,
                        UNDEFINED_OFFSET,
                        irBuiltIns.nothingType,
                        bridge.symbol,
                        IrGetObjectValueImpl(
                            UNDEFINED_OFFSET,
                            UNDEFINED_OFFSET,
                            irBuiltIns.unitType,
                            irBuiltIns.unitClass,
                        ),
                    ),
                )
            } else {
                listOf(
                    IrReturnImpl(
                        UNDEFINED_OFFSET,
                        UNDEFINED_OFFSET,
                        irBuiltIns.nothingType,
                        bridge.symbol,
                        call.implicitCastIfNeededTo(bridge.returnType),
                    ),
                )
            }

        bridge.body =
            context.irFactory.createBlockBody(target.startOffset, target.endOffset).apply {
                statements += bodyStatements
            }
        return bridge
    }
}

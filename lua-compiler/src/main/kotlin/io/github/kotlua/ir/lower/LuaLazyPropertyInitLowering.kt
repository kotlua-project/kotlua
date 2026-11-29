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
import org.jetbrains.kotlin.backend.common.ModuleLoweringPass
import org.jetbrains.kotlin.backend.common.lower.createIrBuilder
import org.jetbrains.kotlin.backend.common.lower.irBlockBody
import org.jetbrains.kotlin.backend.common.lower.irIfThen
import org.jetbrains.kotlin.backend.common.lower.irNot
import org.jetbrains.kotlin.descriptors.DescriptorVisibilities
import org.jetbrains.kotlin.ir.IrStatement
import org.jetbrains.kotlin.ir.UNDEFINED_OFFSET
import org.jetbrains.kotlin.ir.builders.declarations.buildField
import org.jetbrains.kotlin.ir.builders.declarations.buildFun
import org.jetbrains.kotlin.ir.declarations.*
import org.jetbrains.kotlin.ir.expressions.*
import org.jetbrains.kotlin.ir.expressions.impl.*
import org.jetbrains.kotlin.ir.irAttribute
import org.jetbrains.kotlin.ir.types.isUnit
import org.jetbrains.kotlin.ir.util.isEffectivelyExternal
import org.jetbrains.kotlin.ir.util.patchDeclarationParents
import org.jetbrains.kotlin.ir.visitors.IrElementTransformerVoid
import org.jetbrains.kotlin.name.Name

var IrField.lazyInitFunction: IrSimpleFunction? by irAttribute(copyByDefault = false)

class LuaLazyPropertyInitLowering(
    private val context: LuaIrBackendContext,
) : ModuleLoweringPass {
    private val irBuiltIns = context.irBuiltIns

    private data class LazyFieldInfo(
        val initedField: IrField,
        val initFn: IrSimpleFunction,
    )

    private val lazyFields = hashMapOf<IrField, LazyFieldInfo>()

    override fun lower(irModule: IrModuleFragment) {
        for (irFile in irModule.files) {
            collectAndCreateLazyInitializers(irFile)
        }
        for (irFile in irModule.files) {
            rewriteFieldAccesses(irFile)
        }
    }

    private fun collectAndCreateLazyInitializers(container: IrDeclarationContainer) {
        val snapshot = container.declarations.toList()
        for (decl in snapshot) {
            when (decl) {
                is IrField -> {
                    if (shouldMakeLazy(decl)) {
                        createLazyInitForField(decl, container)
                    }
                }

                is IrClass -> {
                    if (!decl.isEffectivelyExternal() && !decl.isExpect) {
                        collectAndCreateLazyInitializers(decl)
                    }
                }
            }
        }
    }

    private fun shouldMakeLazy(field: IrField): Boolean {
        if (field.isEffectivelyExternal()) return false
        if (!field.isStatic && field.parent !is IrFile) return false
        if (field.origin == LAZY_INIT_FIELD_ORIGIN) return false
        val initExpr = field.initializer?.expression ?: return false
        return !initExpr.isTriviallyConstant()
    }

    private fun IrExpression.isTriviallyConstant(): Boolean =
        when (this) {
            is IrConst -> true
            is IrGetObjectValue -> type.isUnit()
            is IrFunctionExpression -> true
            else -> false
        }

    private fun createLazyInitForField(
        field: IrField,
        container: IrDeclarationContainer,
    ) {
        val originalInit = field.initializer ?: return

        val initedField =
            context.irFactory
                .buildField {
                    startOffset = field.startOffset
                    endOffset = field.endOffset
                    origin = LAZY_INIT_FIELD_ORIGIN
                    name = Name.identifier("${field.name.asString()}\$inited")
                    type = irBuiltIns.booleanType
                    visibility = DescriptorVisibilities.PRIVATE
                    isFinal = false
                    isStatic = true
                }.apply {
                    parent = container
                }

        val initFn =
            context.irFactory
                .buildFun {
                    startOffset = field.startOffset
                    endOffset = field.endOffset
                    origin = LAZY_INIT_FN_ORIGIN
                    name = Name.identifier("_init_${field.name.asString()}")
                    returnType = irBuiltIns.unitType
                    visibility = DescriptorVisibilities.PRIVATE
                }.apply {
                    parent = container
                }

        val initExpr = originalInit.expression
        initExpr.patchDeclarationParents(initFn)

        val builder = context.createIrBuilder(initFn.symbol, field.startOffset, field.endOffset)
        initFn.body =
            context.irFactory.createBlockBody(field.startOffset, field.endOffset) {
                statements +=
                    builder
                        .irBlockBody(initFn) {
                            val isNotInited =
                                irNot(
                                    IrGetFieldImpl(
                                        startOffset = UNDEFINED_OFFSET,
                                        endOffset = UNDEFINED_OFFSET,
                                        symbol = initedField.symbol,
                                        type = irBuiltIns.booleanType,
                                        origin = null,
                                    ),
                                )
                            val bodyBlock =
                                IrCompositeImpl(
                                    startOffset = field.startOffset,
                                    endOffset = field.endOffset,
                                    type = irBuiltIns.unitType,
                                    origin = null,
                                    statements =
                                        listOf(
                                            IrSetFieldImpl(
                                                UNDEFINED_OFFSET,
                                                UNDEFINED_OFFSET,
                                                initedField.symbol,
                                                null,
                                                IrConstImpl.boolean(UNDEFINED_OFFSET, UNDEFINED_OFFSET, irBuiltIns.booleanType, true),
                                                irBuiltIns.unitType,
                                            ),
                                            IrSetFieldImpl(
                                                field.startOffset,
                                                field.endOffset,
                                                field.symbol,
                                                null,
                                                initExpr,
                                                irBuiltIns.unitType,
                                            ),
                                        ),
                                )
                            +irIfThen(isNotInited, bodyBlock)
                        }.statements
            }

        field.initializer =
            context.irFactory.createExpressionBody(
                startOffset = field.startOffset,
                endOffset = field.endOffset,
                expression =
                    IrCallImpl(
                        startOffset = field.startOffset,
                        endOffset = field.endOffset,
                        type = irBuiltIns.unitType,
                        symbol = initFn.symbol,
                        typeArgumentsCount = 0,
                    ),
            )
        field.lazyInitFunction = initFn

        container.declarations += initedField
        container.declarations += initFn
        lazyFields[field] = LazyFieldInfo(initedField, initFn)
    }

    private fun rewriteFieldAccesses(irFile: IrFile) {
        irFile.transformChildren(
            object : IrElementTransformerVoid() {
                private var currentFunction: IrFunction? = null

                override fun visitFunction(declaration: IrFunction): IrStatement {
                    val prev = currentFunction
                    currentFunction = declaration
                    try {
                        return super.visitFunction(declaration)
                    } finally {
                        currentFunction = prev
                    }
                }

                override fun visitField(declaration: IrField): IrStatement {
                    if (declaration.lazyInitFunction != null) {
                        return declaration
                    }
                    return super.visitField(declaration)
                }

                override fun visitGetField(expression: IrGetField): IrExpression {
                    val transformed = super.visitGetField(expression) as IrGetField
                    val info = lazyFields[transformed.symbol.owner] ?: return transformed
                    if (transformed.receiver != null) return transformed

                    val initCall =
                        IrCallImpl(
                            startOffset = transformed.startOffset,
                            endOffset = transformed.endOffset,
                            type = irBuiltIns.unitType,
                            symbol = info.initFn.symbol,
                            typeArgumentsCount = 0,
                        )
                    return IrCompositeImpl(
                        startOffset = transformed.startOffset,
                        endOffset = transformed.endOffset,
                        type = transformed.type,
                        origin = null,
                        statements = listOf(initCall, transformed),
                    )
                }

                override fun visitSetField(expression: IrSetField): IrExpression {
                    val transformed = super.visitSetField(expression) as IrSetField
                    val info = lazyFields[transformed.symbol.owner] ?: return transformed
                    if (transformed.receiver != null) return transformed
                    if (currentFunction === info.initFn) return transformed

                    val markInited =
                        IrSetFieldImpl(
                            startOffset = UNDEFINED_OFFSET,
                            endOffset = UNDEFINED_OFFSET,
                            symbol = info.initedField.symbol,
                            receiver = null,
                            value = IrConstImpl.boolean(UNDEFINED_OFFSET, UNDEFINED_OFFSET, irBuiltIns.booleanType, true),
                            type = irBuiltIns.unitType,
                        )
                    return IrCompositeImpl(
                        startOffset = transformed.startOffset,
                        endOffset = transformed.endOffset,
                        type = transformed.type,
                        origin = null,
                        statements = listOf(markInited, transformed),
                    )
                }
            },
            null,
        )
    }

    companion object {
        private val LAZY_INIT_FIELD_ORIGIN = IrDeclarationOriginImpl("LUA_LAZY_INIT_FIELD")
        private val LAZY_INIT_FN_ORIGIN = IrDeclarationOriginImpl("LUA_LAZY_INIT_FN")
    }
}

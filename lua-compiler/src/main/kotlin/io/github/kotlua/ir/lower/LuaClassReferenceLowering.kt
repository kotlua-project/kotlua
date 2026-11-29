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
import org.jetbrains.kotlin.backend.common.BodyLoweringPass
import org.jetbrains.kotlin.backend.common.IrElementTransformerVoidWithContext
import org.jetbrains.kotlin.backend.common.compilationException
import org.jetbrains.kotlin.backend.common.ir.createArrayOfExpression
import org.jetbrains.kotlin.backend.common.phaser.PhasePrerequisites
import org.jetbrains.kotlin.ir.UNDEFINED_OFFSET
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.declarations.IrDeclaration
import org.jetbrains.kotlin.ir.declarations.IrProperty
import org.jetbrains.kotlin.ir.declarations.IrSimpleFunction
import org.jetbrains.kotlin.ir.declarations.IrTypeParameter
import org.jetbrains.kotlin.ir.expressions.IrBody
import org.jetbrains.kotlin.ir.expressions.IrCall
import org.jetbrains.kotlin.ir.expressions.IrClassReference
import org.jetbrains.kotlin.ir.expressions.IrConst
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.expressions.IrGetClass
import org.jetbrains.kotlin.ir.expressions.IrGetObjectValue
import org.jetbrains.kotlin.ir.expressions.IrGetValue
import org.jetbrains.kotlin.ir.expressions.impl.IrBlockImpl
import org.jetbrains.kotlin.ir.expressions.impl.IrCallImpl
import org.jetbrains.kotlin.ir.expressions.impl.IrConstImpl
import org.jetbrains.kotlin.ir.expressions.impl.IrGetObjectValueImpl
import org.jetbrains.kotlin.ir.inline.FunctionInlining
import org.jetbrains.kotlin.ir.symbols.IrClassifierSymbol
import org.jetbrains.kotlin.ir.symbols.IrSimpleFunctionSymbol
import org.jetbrains.kotlin.ir.symbols.IrTypeParameterSymbol
import org.jetbrains.kotlin.ir.types.IrDynamicType
import org.jetbrains.kotlin.ir.types.IrSimpleType
import org.jetbrains.kotlin.ir.types.IrType
import org.jetbrains.kotlin.ir.types.IrTypeArgument
import org.jetbrains.kotlin.ir.types.IrTypeProjection
import org.jetbrains.kotlin.ir.types.classOrNull
import org.jetbrains.kotlin.ir.types.defaultType
import org.jetbrains.kotlin.ir.types.isAny
import org.jetbrains.kotlin.ir.types.isBoolean
import org.jetbrains.kotlin.ir.types.isByte
import org.jetbrains.kotlin.ir.types.isChar
import org.jetbrains.kotlin.ir.types.isDouble
import org.jetbrains.kotlin.ir.types.isFloat
import org.jetbrains.kotlin.ir.types.isInt
import org.jetbrains.kotlin.ir.types.isLong
import org.jetbrains.kotlin.ir.types.isMarkedNullable
import org.jetbrains.kotlin.ir.types.isNothing
import org.jetbrains.kotlin.ir.types.isNumber
import org.jetbrains.kotlin.ir.types.isShort
import org.jetbrains.kotlin.ir.types.isString
import org.jetbrains.kotlin.ir.types.isUnit
import org.jetbrains.kotlin.ir.types.makeNotNull
import org.jetbrains.kotlin.ir.util.isFunctionOrKFunction
import org.jetbrains.kotlin.ir.util.isSuspendFunction
import org.jetbrains.kotlin.ir.util.isTypeOfIntrinsic
import org.jetbrains.kotlin.ir.util.kotlinFqName
import org.jetbrains.kotlin.ir.util.packageFqName
import org.jetbrains.kotlin.ir.visitors.transformChildrenVoid
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.StandardClassIds
import org.jetbrains.kotlin.types.Variance

@PhasePrerequisites(FunctionInlining::class)
class LuaClassReferenceLowering(
    private val context: LuaIrBackendContext,
) : BodyLoweringPass {
    private val reflectionSymbols get() = context.symbols.reflectionSymbols
    private val primitiveClassesObject get() = context.symbols.primitiveClassesObject

    private val primitiveClassProperties by lazy(LazyThreadSafetyMode.NONE) {
        primitiveClassesObject.owner.declarations.filterIsInstance<IrProperty>()
    }

    private val primitiveClassFunctionClass by lazy(LazyThreadSafetyMode.NONE) {
        primitiveClassesObject.owner.declarations
            .filterIsInstance<IrSimpleFunction>()
            .single { it.name == Name.identifier("functionClass") }
    }

    private fun primitiveClassProperty(name: String): IrSimpleFunction =
        primitiveClassProperties.singleOrNull { it.name == Name.identifier(name) }?.getter
            ?: primitiveClassesObject.owner.declarations
                .filterIsInstance<IrSimpleFunction>()
                .single { it.name == Name.special("<get-$name>") }

    private val finalPrimitiveClasses: Map<(IrType) -> Boolean, IrSimpleFunction> by lazy(LazyThreadSafetyMode.NONE) {
        mapOf(
            IrType::isBoolean to "booleanClass",
            IrType::isChar to "charClass",
            IrType::isByte to "byteClass",
            IrType::isShort to "shortClass",
            IrType::isInt to "intClass",
            IrType::isFloat to "floatClass",
            IrType::isDouble to "doubleClass",
            IrType::isLong to "longClass",
            IrType::isString to "stringClass",
            IrType::isUnit to "unitClass",
        ).mapValues {
            primitiveClassProperty(it.value)
        }
    }

    private val openPrimitiveClasses: Map<(IrType) -> Boolean, IrSimpleFunction> by lazy(LazyThreadSafetyMode.NONE) {
        mapOf(
            IrType::isAny to "anyClass",
            IrType::isNumber to "numberClass",
            IrType::isNothing to "nothingClass",
        ).mapValues {
            primitiveClassProperty(it.value)
        }
    }

    private fun getPrimitiveClass(
        target: IrSimpleFunction,
        returnType: IrType,
    ): IrCall =
        IrCallImpl(
            startOffset = UNDEFINED_OFFSET,
            endOffset = UNDEFINED_OFFSET,
            type = returnType,
            symbol = target.symbol,
            typeArgumentsCount = 0,
        ).apply {
            dispatchReceiver =
                IrGetObjectValueImpl(
                    startOffset = UNDEFINED_OFFSET,
                    endOffset = UNDEFINED_OFFSET,
                    type = primitiveClassesObject.defaultType,
                    symbol = primitiveClassesObject,
                )
        }

    private fun getFinalPrimitiveKClass(
        returnType: IrType,
        typeArgument: IrType,
    ): IrCall? {
        for ((predicate, getter) in finalPrimitiveClasses) {
            if (predicate(typeArgument)) {
                return getPrimitiveClass(getter, returnType)
            }
        }
        return null
    }

    private fun getOpenPrimitiveKClass(
        returnType: IrType,
        typeArgument: IrType,
    ): IrCall? {
        for ((predicate, getter) in openPrimitiveClasses) {
            if (predicate(typeArgument)) {
                return getPrimitiveClass(getter, returnType)
            }
        }

        val klass = typeArgument.classOrNull?.owner
        if (klass != null && (typeArgument.isFunctionOrKFunction() || typeArgument.isSuspendFunction() || isIgnoredFunctionClass(klass))) {
            val arity = (klass.typeParameters.size - 1).coerceAtLeast(0)
            return getPrimitiveClass(primitiveClassFunctionClass, returnType).apply {
                arguments[1] = IrConstImpl.int(UNDEFINED_OFFSET, UNDEFINED_OFFSET, context.irBuiltIns.intType, arity)
            }
        }

        return null
    }

    private fun isIgnoredFunctionClass(klass: IrClass): Boolean {
        val pkg = klass.packageFqName
        val name = klass.name.asString()
        return (pkg == StandardClassIds.BASE_KOTLIN_PACKAGE && name.startsWith("Function")) ||
            (pkg == StandardClassIds.BASE_COROUTINES_PACKAGE && name.startsWith("SuspendFunction")) ||
            (pkg == StandardClassIds.BASE_REFLECT_PACKAGE && (name.startsWith("KFunction") || name.startsWith("KSuspendFunction")))
    }

    private fun callGetKClass(
        returnType: IrType = reflectionSymbols.getKClass.owner.returnType,
        typeArgument: IrType,
    ): IrCall {
        val primitiveKClass =
            getFinalPrimitiveKClass(returnType, typeArgument)
                ?: getOpenPrimitiveKClass(returnType, typeArgument)

        if (primitiveKClass != null) {
            return primitiveKClass
        }

        return IrCallImpl(
            startOffset = UNDEFINED_OFFSET,
            endOffset = UNDEFINED_OFFSET,
            type = returnType,
            symbol = reflectionSymbols.getKClass,
            typeArgumentsCount = 1,
        ).apply {
            typeArguments[0] = typeArgument
            arguments[0] = callGetClassByType(typeArgument)
        }
    }

    private fun callGetClassByType(type: IrType): IrCall =
        IrCallImpl(
            startOffset = UNDEFINED_OFFSET,
            endOffset = UNDEFINED_OFFSET,
            type = context.irBuiltIns.anyNType,
            symbol = context.symbols.luaClass,
            typeArgumentsCount = 1,
        ).apply {
            typeArguments[0] = type
        }

    private fun callGetKClassFromExpression(
        returnType: IrType,
        typeArgument: IrType,
        argument: IrExpression,
    ): IrExpression {
        val primitiveKClass = getFinalPrimitiveKClass(returnType, typeArgument)
        if (primitiveKClass != null) {
            return if (argument is IrConst || argument is IrGetValue || argument is IrGetObjectValue) {
                primitiveKClass
            } else {
                IrBlockImpl(
                    startOffset = argument.startOffset,
                    endOffset = argument.endOffset,
                    type = returnType,
                    origin = null,
                    statements = listOf(argument, primitiveKClass),
                )
            }
        }

        return IrCallImpl(
            startOffset = argument.startOffset,
            endOffset = argument.endOffset,
            type = returnType,
            symbol = reflectionSymbols.getKClassFromExpression,
            typeArgumentsCount = 1,
        ).apply {
            typeArguments[0] = typeArgument
            arguments[0] = argument
        }
    }

    private fun buildCall(
        symbol: IrSimpleFunctionSymbol,
        vararg args: IrExpression,
    ): IrExpression =
        IrCallImpl(
            startOffset = UNDEFINED_OFFSET,
            endOffset = UNDEFINED_OFFSET,
            type = symbol.owner.returnType,
            symbol = symbol,
            typeArgumentsCount = 0,
        ).apply {
            args.forEachIndexed { index, arg ->
                arguments[index] = arg
            }
        }

    private fun createKType(
        type: IrType,
        visitedTypeParams: MutableSet<IrTypeParameter>,
    ): IrExpression =
        when (type) {
            is IrSimpleType -> createSimpleKType(type, visitedTypeParams)
            is IrDynamicType -> buildCall(reflectionSymbols.createDynamicKType)
            else -> compilationException("Unexpected type in typeOf: $type", type)
        }

    private fun createSimpleKType(
        type: IrSimpleType,
        visitedTypeParams: MutableSet<IrTypeParameter>,
    ): IrExpression {
        val kClassifier = createKClassifier(type.classifier, visitedTypeParams)
        val arguments =
            context.createArrayOfExpression(
                startOffset = UNDEFINED_OFFSET,
                endOffset = UNDEFINED_OFFSET,
                arrayElementType = reflectionSymbols.kTypeClass.defaultType,
                arrayElements = type.arguments.map { createKTypeProjection(it, visitedTypeParams) },
            )
        val isMarkedNullable =
            IrConstImpl.boolean(
                UNDEFINED_OFFSET,
                UNDEFINED_OFFSET,
                context.irBuiltIns.booleanType,
                type.isMarkedNullable(),
            )
        return buildCall(
            reflectionSymbols.createKType,
            kClassifier,
            arguments,
            isMarkedNullable,
        )
    }

    private fun createKTypeProjection(
        tp: IrTypeArgument,
        visitedTypeParams: MutableSet<IrTypeParameter>,
    ): IrExpression {
        if (tp !is IrTypeProjection) {
            return buildCall(reflectionSymbols.getStarKTypeProjection)
        }

        val factory =
            when (tp.variance) {
                Variance.INVARIANT -> reflectionSymbols.createInvariantKTypeProjection
                Variance.IN_VARIANCE -> reflectionSymbols.createContravariantKTypeProjection
                Variance.OUT_VARIANCE -> reflectionSymbols.createCovariantKTypeProjection
            }

        val kType = createKType(tp.type, visitedTypeParams)
        return buildCall(factory, kType)
    }

    private fun createKClassifier(
        classifier: IrClassifierSymbol,
        visitedTypeParams: MutableSet<IrTypeParameter>,
    ): IrExpression =
        when (classifier) {
            is IrTypeParameterSymbol -> createKTypeParameter(classifier.owner, visitedTypeParams)
            else -> callGetKClass(typeArgument = classifier.defaultType)
        }

    private fun createKTypeParameter(
        typeParameter: IrTypeParameter,
        visitedTypeParams: MutableSet<IrTypeParameter>,
    ): IrExpression {
        if (typeParameter in visitedTypeParams) {
            TODO("Non-reified type parameters with recursive bounds are not supported yet")
        }

        visitedTypeParams.add(typeParameter)
        try {
            val name =
                IrConstImpl.string(
                    UNDEFINED_OFFSET,
                    UNDEFINED_OFFSET,
                    context.irBuiltIns.stringType,
                    typeParameter.name.asString(),
                )
            val upperBounds =
                context.createArrayOfExpression(
                    startOffset = UNDEFINED_OFFSET,
                    endOffset = UNDEFINED_OFFSET,
                    arrayElementType = reflectionSymbols.kTypeClass.defaultType,
                    arrayElements = typeParameter.superTypes.map { createKType(it, visitedTypeParams) },
                )
            val varianceName =
                when (typeParameter.variance) {
                    Variance.INVARIANT -> "invariant"
                    Variance.IN_VARIANCE -> "in"
                    Variance.OUT_VARIANCE -> "out"
                }
            val variance =
                IrConstImpl.string(
                    UNDEFINED_OFFSET,
                    UNDEFINED_OFFSET,
                    context.irBuiltIns.stringType,
                    varianceName,
                )
            val isReified =
                IrConstImpl.boolean(
                    UNDEFINED_OFFSET,
                    UNDEFINED_OFFSET,
                    context.irBuiltIns.booleanType,
                    typeParameter.isReified,
                )
            val container =
                IrConstImpl.string(
                    UNDEFINED_OFFSET,
                    UNDEFINED_OFFSET,
                    context.irBuiltIns.stringType,
                    typeParameter.parent.kotlinFqName.asString(),
                )

            return buildCall(
                reflectionSymbols.createKTypeParameter,
                name,
                upperBounds,
                variance,
                isReified,
                container,
            )
        } finally {
            visitedTypeParams.remove(typeParameter)
        }
    }

    override fun lower(
        irBody: IrBody,
        container: IrDeclaration,
    ) {
        irBody.transformChildrenVoid(
            object : IrElementTransformerVoidWithContext() {
                override fun visitGetClass(expression: IrGetClass): IrExpression =
                    callGetKClassFromExpression(
                        returnType = expression.type,
                        typeArgument = expression.argument.type,
                        argument = expression.argument.transform(this, null),
                    )

                override fun visitClassReference(expression: IrClassReference): IrExpression =
                    callGetKClass(
                        returnType = expression.type,
                        typeArgument = expression.classType.makeNotNull(),
                    )

                override fun visitCall(expression: IrCall): IrExpression =
                    if (expression.symbol.isTypeOfIntrinsic()) {
                        createKType(expression.typeArguments[0]!!, hashSetOf())
                    } else {
                        super.visitCall(expression)
                    }
            },
        )
    }
}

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
package io.github.kotlua.ir.lower.calls

import io.github.kotlua.ir.LuaIrBackendContext
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.declarations.IrFunction
import org.jetbrains.kotlin.ir.declarations.IrSimpleFunction
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.expressions.IrFunctionAccessExpression
import org.jetbrains.kotlin.ir.expressions.impl.IrCallImpl
import org.jetbrains.kotlin.ir.symbols.IrSimpleFunctionSymbol
import org.jetbrains.kotlin.ir.types.IrDynamicType
import org.jetbrains.kotlin.ir.types.IrType
import org.jetbrains.kotlin.ir.types.isBoolean
import org.jetbrains.kotlin.ir.types.isByte
import org.jetbrains.kotlin.ir.types.isChar
import org.jetbrains.kotlin.ir.types.isComparable
import org.jetbrains.kotlin.ir.types.isDouble
import org.jetbrains.kotlin.ir.types.isFloat
import org.jetbrains.kotlin.ir.types.isInt
import org.jetbrains.kotlin.ir.types.isLong
import org.jetbrains.kotlin.ir.types.isShort
import org.jetbrains.kotlin.ir.types.isString
import org.jetbrains.kotlin.ir.types.makeNotNull
import org.jetbrains.kotlin.ir.util.hasShape
import org.jetbrains.kotlin.ir.util.isNullConst
import org.jetbrains.kotlin.ir.util.parentAsClass
import org.jetbrains.kotlin.util.OperatorNameConventions

class EqualityAndComparisonCallsTransformer(
    context: LuaIrBackendContext,
) : CallsTransformer {
    private val symbols = context.symbols
    private val irBuiltIns = context.irBuiltIns
    private val hasNativeInt64 = context.luaLanguageFeatures.hasNativeInt64
    private val int64Symbols = symbols.int64Symbols.getValue(context.luaLanguageFeatures.integer64Mode)
    private val symbolToTransformer: SymbolToTransformer = hashMapOf()

    init {
        symbolToTransformer.run {
            add(irBuiltIns.eqeqeqSymbol, ::transformEqeqeqOperator)
            add(irBuiltIns.eqeqSymbol, ::transformEqeqOperator)
            for (fn in irBuiltIns.ieee754equalsFunByOperandType.values) {
                add(fn, symbols.luaEq)
            }

            add(irBuiltIns.booleanNotSymbol, symbols.luaNot)
            add(irBuiltIns.andandSymbol, symbols.luaAnd)
            add(irBuiltIns.ororSymbol, symbols.luaOr)

            for ((typeKey, fn) in irBuiltIns.lessFunByOperandType) {
                val target =
                    if (typeKey == irBuiltIns.longClass && !hasNativeInt64) int64Symbols.longLt else symbols.luaLt
                add(fn, target)
            }
            for ((typeKey, fn) in irBuiltIns.lessOrEqualFunByOperandType) {
                val target =
                    if (typeKey == irBuiltIns.longClass && !hasNativeInt64) int64Symbols.longLte else symbols.luaLte
                add(fn, target)
            }
            for ((typeKey, fn) in irBuiltIns.greaterFunByOperandType) {
                val target =
                    if (typeKey == irBuiltIns.longClass && !hasNativeInt64) int64Symbols.longGt else symbols.luaGt
                add(fn, target)
            }
            for ((typeKey, fn) in irBuiltIns.greaterOrEqualFunByOperandType) {
                val target =
                    if (typeKey == irBuiltIns.longClass && !hasNativeInt64) int64Symbols.longGte else symbols.luaGte
                add(fn, target)
            }
        }
    }

    override fun transformFunctionAccess(
        call: IrFunctionAccessExpression,
        doNotIntrinsify: Boolean,
    ): IrExpression {
        if (doNotIntrinsify) return call
        symbolToTransformer[call.symbol]?.let {
            return it(call)
        }
        return when (call.symbol.owner.name) {
            OperatorNameConventions.COMPARE_TO -> transformCompareToMethodCall(call)
            else -> call
        }
    }

    private fun transformCompareToMethodCall(call: IrFunctionAccessExpression): IrExpression {
        val function = call.symbol.owner as? IrSimpleFunction ?: return call
        if (function.parent !is IrClass) return call
        if (!function.hasShape(dispatchReceiver = true, regularParameters = 1)) return call

        val lhsType = function.parameters[0].type.makeNotNull()
        val rhsType = function.parameters[1].type.makeNotNull()

        if (lhsType.isLong() || rhsType.isLong()) {
            val lhsArg = call.arguments[0]!!
            val rhsArg = call.arguments[1]!!
            return when {
                lhsType.isLong() && rhsType.isLong() -> {
                    replaceCall(call, int64Symbols.longCompare)
                }

                lhsType.isLong() && (rhsType.isByte() || rhsType.isShort() || rhsType.isInt()) -> {
                    if (hasNativeInt64) {
                        replaceCall(call, int64Symbols.longCompare)
                    } else {
                        makeBinaryCall(call, int64Symbols.longCompare, lhsArg, wrapWithCall(rhsArg, int64Symbols.longFromInt))
                    }
                }

                (lhsType.isByte() || lhsType.isShort() || lhsType.isInt()) && rhsType.isLong() -> {
                    if (hasNativeInt64) {
                        replaceCall(call, int64Symbols.longCompare)
                    } else {
                        makeBinaryCall(call, int64Symbols.longCompare, wrapWithCall(lhsArg, int64Symbols.longFromInt), rhsArg)
                    }
                }

                lhsType.isLong() && (rhsType.isFloat() || rhsType.isDouble()) -> {
                    makeBinaryCall(call, symbols.luaCompareTo, wrapWithCall(lhsArg, int64Symbols.longToNumber), rhsArg)
                }

                (lhsType.isFloat() || lhsType.isDouble()) && rhsType.isLong() -> {
                    makeBinaryCall(call, symbols.luaCompareTo, lhsArg, wrapWithCall(rhsArg, int64Symbols.longToNumber))
                }

                else -> {
                    replaceCall(call, symbols.luaCompareTo)
                }
            }
        }

        fun IrSimpleFunction.isFakeOverriddenFromComparable(): Boolean =
            when {
                !isFakeOverride -> {
                    dispatchReceiverParameter != null &&
                        parentAsClass.thisReceiver?.type?.isComparable() == true
                }

                else -> {
                    overriddenSymbols.all { it.owner.isFakeOverriddenFromComparable() }
                }
            }

        return when {
            function.isMethodOfPrimitiveLuaType() || function.isFakeOverriddenFromComparable() -> {
                replaceCall(call, symbols.luaCompareTo)
            }

            else -> {
                call
            }
        }
    }

    private fun transformEqeqeqOperator(call: IrFunctionAccessExpression): IrExpression {
        val lhs = call.arguments[0]!!
        val rhs = call.arguments[1]!!

        return when {
            !hasNativeInt64 && lhs.type.isLong() && rhs.type.isLong() -> replaceCall(call, int64Symbols.longEquals)
            else -> replaceCall(call, symbols.luaEq)
        }
    }

    private fun transformEqeqOperator(call: IrFunctionAccessExpression): IrExpression {
        val lhs = call.arguments[0]!!
        val rhs = call.arguments[1]!!

        return when {
            lhs.type is IrDynamicType || rhs.type is IrDynamicType -> {
                replaceCall(call, symbols.luaEq)
            }

            lhs.isNullConst() || rhs.isNullConst() -> {
                replaceCall(call, symbols.luaEq)
            }

            lhs.type.isLuaPrimitive() && rhs.type.isLuaPrimitive() -> {
                replaceCall(call, symbols.luaEq)
            }

            lhs.type.isLong() && rhs.type.isLong() -> {
                replaceCall(call, if (hasNativeInt64) symbols.luaEq else int64Symbols.longEquals)
            }

            else -> {
                replaceCall(call, symbols.luaEquals)
            }
        }
    }

    private fun IrFunction.isMethodOfPrimitiveLuaType(): Boolean =
        dispatchReceiverParameter?.let {
            val type = it.type.makeNotNull()
            type.isLuaPrimitive() || type.isLong()
        } ?: false

    private fun IrType.isLuaPrimitive(): Boolean =
        makeNotNull().run {
            isBoolean() || isByte() || isShort() || isInt() || isFloat() || isDouble() || isString() || isChar()
        }

    private fun wrapWithCall(
        arg: IrExpression,
        target: IrSimpleFunctionSymbol,
    ): IrExpression =
        IrCallImpl(
            startOffset = arg.startOffset,
            endOffset = arg.endOffset,
            type = target.owner.returnType,
            symbol = target,
            typeArgumentsCount = 0,
        ).apply {
            arguments[0] = arg
        }

    private fun makeBinaryCall(
        call: IrFunctionAccessExpression,
        target: IrSimpleFunctionSymbol,
        lhs: IrExpression,
        rhs: IrExpression,
    ): IrExpression =
        IrCallImpl(
            startOffset = call.startOffset,
            endOffset = call.endOffset,
            type = call.type,
            symbol = target,
            typeArgumentsCount = 0,
            origin = call.origin,
        ).apply {
            arguments[0] = lhs
            arguments[1] = rhs
        }

    private fun replaceCall(
        call: IrFunctionAccessExpression,
        target: IrSimpleFunctionSymbol,
    ): IrExpression =
        IrCallImpl(
            startOffset = call.startOffset,
            endOffset = call.endOffset,
            type = call.type,
            symbol = target,
            typeArgumentsCount = 0,
            origin = call.origin,
        ).apply {
            for (i in call.arguments.indices) {
                arguments[i] = call.arguments[i]
            }
        }
}

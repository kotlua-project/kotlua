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
package io.github.kotlua.ir.transformers

import io.github.kotlua.ast.LuaBinaryOperator
import io.github.kotlua.ast.LuaBlock
import io.github.kotlua.ast.LuaExpression
import io.github.kotlua.ast.LuaField
import io.github.kotlua.ast.LuaLValue
import io.github.kotlua.ast.LuaName
import io.github.kotlua.ast.LuaStatement
import io.github.kotlua.ast.LuaUnaryOperator
import io.github.kotlua.ast.scope.LuaFunctionScope
import io.github.kotlua.cli.compiler.LuaLanguageFeatures
import io.github.kotlua.ir.LuaIrBackendContext
import io.github.kotlua.ir.utils.LuaGenerationContext
import org.jetbrains.kotlin.backend.common.compilationException
import org.jetbrains.kotlin.ir.expressions.IrCall
import org.jetbrains.kotlin.ir.expressions.IrConstructorCall
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.expressions.IrFunctionAccessExpression
import org.jetbrains.kotlin.ir.expressions.IrVararg
import org.jetbrains.kotlin.ir.symbols.IrConstructorSymbol
import org.jetbrains.kotlin.ir.symbols.IrSimpleFunctionSymbol
import org.jetbrains.kotlin.ir.symbols.IrSymbol
import org.jetbrains.kotlin.ir.types.classOrNull
import org.jetbrains.kotlin.ir.util.irError

private typealias LuaIrCallTransformer<T, R> = (T, context: LuaGenerationContext) -> R
private typealias LuaIrExpressionCallTransformer<T> = LuaIrCallTransformer<T, LuaExpression>
private typealias LuaIrStatementCallTransformer<T> = LuaIrCallTransformer<T, LuaStatement>
private typealias LuaIntrinsicMap<T, R> = MutableMap<IrSymbol, LuaIrCallTransformer<T, R>>

abstract class LuaIntrinsicTransformers<in T, R> {
    protected abstract val transformers: Map<IrSymbol, LuaIrCallTransformer<T, R>>
}

class LuaExpressionIntrinsicTransformers(
    val backendContext: LuaIrBackendContext,
) : LuaIntrinsicTransformers<IrFunctionAccessExpression, LuaExpression>() {
    override val transformers: Map<IrSymbol, LuaIrExpressionCallTransformer<IrFunctionAccessExpression>>

    init {
        val symbols = backendContext.symbols

        transformers =
            hashMapOf<IrSymbol, LuaIrExpressionCallTransformer<IrFunctionAccessExpression>>().apply {
                binOp(symbols.luaEq, LuaBinaryOperator.Eq)
                binOp(symbols.luaNeq, LuaBinaryOperator.Neq)
                binOp(symbols.luaGt, LuaBinaryOperator.Gt)
                binOp(symbols.luaGte, LuaBinaryOperator.Gte)
                binOp(symbols.luaLt, LuaBinaryOperator.Lt)
                binOp(symbols.luaLte, LuaBinaryOperator.Lte)

                prefixOp(symbols.luaNot, LuaUnaryOperator.Not)
                binOp(symbols.luaAnd, LuaBinaryOperator.And)
                binOp(symbols.luaOr, LuaBinaryOperator.Or)

                binOp(symbols.luaPlus, LuaBinaryOperator.Add)
                binOp(symbols.luaMinus, LuaBinaryOperator.Subtract)
                binOp(symbols.luaMult, LuaBinaryOperator.Multiply)
                binOp(symbols.luaDiv, LuaBinaryOperator.Divide)
                binOp(symbols.luaMod, LuaBinaryOperator.Modulo)
                binOp(symbols.luaPow, LuaBinaryOperator.Power)
                prefixOp(symbols.luaUnaryMinus, LuaUnaryOperator.Negate)

                binOp(symbols.luaConcat, LuaBinaryOperator.Concat)
                prefixOp(symbols.luaLength, LuaUnaryOperator.Length)

                binOp(symbols.luaBitwiseAnd, LuaBinaryOperator.BitAnd, LuaLanguageFeatures::hasNativeBitwiseOperators)
                binOp(symbols.luaBitwiseOr, LuaBinaryOperator.BitOr, LuaLanguageFeatures::hasNativeBitwiseOperators)
                binOp(symbols.luaBitwiseXor, LuaBinaryOperator.BitXor, LuaLanguageFeatures::hasNativeBitwiseOperators)
                prefixOp(symbols.luaBitwiseNot, LuaUnaryOperator.BitNot, LuaLanguageFeatures::hasNativeBitwiseOperators)
                binOp(symbols.luaShiftLeft, LuaBinaryOperator.ShiftLeft, LuaLanguageFeatures::hasNativeBitwiseOperators)
                binOp(symbols.luaShiftRight, LuaBinaryOperator.ShiftRight, LuaLanguageFeatures::hasNativeBitwiseOperators)
                binOp(symbols.luaFloorDiv, LuaBinaryOperator.FloorDivide, LuaLanguageFeatures::hasFloorDivision)

                put(symbols.luaEmptyTable) { _, _ ->
                    LuaExpression.TableConstructor(emptyList())
                }
                withTranslatedArgs(symbols.luaTableGet) { args ->
                    LuaLValue.TableIndex(target = args[0], index = args[1])
                }
                put(symbols.luaTableSet) { call, context ->
                    val args = translateAllArguments(call, context)
                    val fnScope = LuaFunctionScope(context.currentScope)
                    val assignment =
                        LuaStatement.Assignment(
                            targets = listOf(LuaLValue.TableIndex(target = args[0], index = args[1])),
                            values = listOf(args[2]),
                        )
                    val anonFn =
                        LuaExpression.AnonymousFunction(
                            parameters = emptyList(),
                            isVararg = false,
                            block = LuaBlock(listOf(assignment), fnScope),
                            scope = fnScope,
                        )
                    LuaExpression.FunctionCall(target = anonFn, args = emptyList())
                }

                addIfNotNull(symbols.luaCode) { call, _ ->
                    compilationException("lua() should be handled by LuaCallTransformer", call)
                }

                val sharedBox = symbols.genericSharedVariableBox

                put(sharedBox.constructor) { call, context ->
                    val args = translateAllArguments(call, context)
                    val initExpr = args.singleOrNull() ?: LuaExpression.NilLiteral
                    val fields =
                        if (initExpr is LuaExpression.NilLiteral) {
                            emptyList()
                        } else {
                            listOf(LuaField.Positional(initExpr))
                        }
                    LuaExpression.TableConstructor(fields)
                }

                withTranslatedArgs(sharedBox.load) { args ->
                    LuaLValue.TableIndex(target = args[0], index = LuaExpression.IntLiteral(1))
                }

                put(sharedBox.store) { call, context ->
                    val args = translateAllArguments(call, context)
                    val fnScope = LuaFunctionScope(context.currentScope)
                    val assignment =
                        LuaStatement.Assignment(
                            targets = listOf(LuaLValue.TableIndex(target = args[0], index = LuaExpression.IntLiteral(1))),
                            values = listOf(args[1]),
                        )
                    val anonFn =
                        LuaExpression.AnonymousFunction(
                            parameters = emptyList(),
                            isVararg = false,
                            block = LuaBlock(listOf(assignment), fnScope),
                            scope = fnScope,
                        )
                    LuaExpression.FunctionCall(target = anonFn, args = emptyList())
                }

                withTranslatedArgs(symbols.luaTypeOf) { args ->
                    LuaExpression.FunctionCall(target = LuaName("type"), args = listOf(args[0]))
                }
                withTranslatedArgs(symbols.luaIsTypeOf) { args ->
                    LuaExpression.BinaryOp(
                        left = LuaExpression.FunctionCall(target = LuaName("type"), args = listOf(args[0])),
                        op = LuaBinaryOperator.Eq,
                        right = args[1],
                    )
                }
                withTranslatedArgs(symbols.luaGetMetatable) { args ->
                    LuaExpression.FunctionCall(target = LuaName("getmetatable"), args = listOf(args[0]))
                }
                withTranslatedArgs(symbols.luaSetMetatable) { args ->
                    LuaExpression.FunctionCall(target = LuaName("setmetatable"), args = listOf(args[0], args[1]))
                }
                put(symbols.luaClass) { call, context ->
                    val klass =
                        call.typeArguments[0]?.classOrNull?.owner
                            ?: compilationException("luaClass requires a class type argument", call)
                    context.getRefForStaticDeclaration(klass)
                }
                withTranslatedArgs(symbols.luaError) { args ->
                    LuaExpression.FunctionCall(target = LuaName("error"), args = listOf(args[0]))
                }
                withTranslatedArgs(symbols.luaPCall) { args ->
                    LuaExpression.FunctionCall(target = LuaName("pcall"), args = listOf(args[0]))
                }
                withTranslatedArgs(symbols.luaPackToTable) { args ->
                    LuaExpression.TableConstructor(listOf(LuaField.Positional(args[0])))
                }
            }
    }

    @Suppress("UNCHECKED_CAST")
    operator fun get(symbol: IrSimpleFunctionSymbol): LuaIrCallTransformer<IrCall, LuaExpression>? =
        transformers[symbol] as LuaIrCallTransformer<IrCall, LuaExpression>?

    @Suppress("UNCHECKED_CAST")
    operator fun get(symbol: IrConstructorSymbol): LuaIrCallTransformer<IrConstructorCall, LuaExpression>? =
        transformers[symbol] as LuaIrCallTransformer<IrConstructorCall, LuaExpression>?

    private fun <T : IrFunctionAccessExpression> LuaIntrinsicMap<T, LuaExpression>.binOp(
        function: IrSimpleFunctionSymbol,
        op: LuaBinaryOperator,
        isAvailable: (LuaLanguageFeatures) -> Boolean = { true }
    ) {
        put(function) { call: T, context ->
            val features = backendContext.luaLanguageFeatures
            if (!isAvailable(features)) {
                irError("Lua binary operator '$op' (${function.owner.name}) is not supported for $features") {
                    withIrEntry("call", call)
                }
            }
            val args = translateAllArguments(call, context)
            LuaExpression.BinaryOp(args[0], op, args[1])
        }
    }

    private fun <T : IrFunctionAccessExpression> LuaIntrinsicMap<T, LuaExpression>.prefixOp(
        function: IrSimpleFunctionSymbol,
        op: LuaUnaryOperator,
        isAvailable: (LuaLanguageFeatures) -> Boolean = { true }
    ) {
        put(function) { call: T, context ->
            val features = backendContext.luaLanguageFeatures
            if (!isAvailable(features)) {
                irError("Lua prefix operator '$op' (${function.owner.name}) is not supported for $features") {
                    withIrEntry("call", call)
                }
            }
            val args = translateAllArguments(call, context)
            LuaExpression.UnaryOp(op, args[0])
        }
    }
}

class LuaStatementIntrinsicTransformers(
    backendContext: LuaIrBackendContext,
) : LuaIntrinsicTransformers<IrFunctionAccessExpression, LuaStatement>() {
    override val transformers: Map<IrSymbol, LuaIrStatementCallTransformer<IrFunctionAccessExpression>>

    init {
        val symbols = backendContext.symbols

        transformers =
            hashMapOf<IrSymbol, LuaIrStatementCallTransformer<IrFunctionAccessExpression>>().apply {
                withTranslatedArgs(symbols.luaTableSet) { args ->
                    LuaStatement.Assignment(
                        targets = listOf(LuaLValue.TableIndex(target = args[0], index = args[1])),
                        values = listOf(args[2]),
                    )
                }
                put(symbols.unreachable) { _, _ ->
                    LuaStatement.Empty
                }
                withTranslatedArgs(symbols.genericSharedVariableBox.store) { args ->
                    LuaStatement.Assignment(
                        targets = listOf(LuaLValue.TableIndex(target = args[0], index = LuaExpression.IntLiteral(1))),
                        values = listOf(args[1]),
                    )
                }
                withTranslatedArgs(symbols.luaSetMetatable) { args ->
                    LuaExpression.FunctionCall(target = LuaName("setmetatable"), args = listOf(args[0], args[1]))
                }
                withTranslatedArgs(symbols.luaError) { args ->
                    LuaExpression.FunctionCall(target = LuaName("error"), args = listOf(args[0]))
                }
                put(symbols.luaGoto) { call, _ ->
                    val label = (call.arguments[0] as org.jetbrains.kotlin.ir.expressions.IrConst).value as String
                    LuaStatement.Goto(LuaName(label))
                }
                put(symbols.luaLabel) { call, _ ->
                    val label = (call.arguments[0] as org.jetbrains.kotlin.ir.expressions.IrConst).value as String
                    LuaStatement.Label(LuaName(label))
                }
                put(symbols.luaMultiReturn) { call, context ->
                    val vararg = call.arguments[0] as IrVararg
                    val exprTransformer = IrElementToLuaExpressionTransformer()
                    val values =
                        vararg.elements.map { element ->
                            (element as IrExpression).accept(exprTransformer, context)
                        }
                    LuaStatement.Return(values)
                }
            }
    }

    operator fun get(symbol: IrSimpleFunctionSymbol): LuaIrStatementCallTransformer<IrFunctionAccessExpression>? = transformers[symbol]
}

private fun <T : IrFunctionAccessExpression> translateAllArguments(
    expression: T,
    context: LuaGenerationContext,
): List<LuaExpression> {
    val exprTransformer = IrElementToLuaExpressionTransformer()
    return expression.symbol.owner.parameters.map { param ->
        expression.arguments[param.indexInParameters]
            ?.accept(exprTransformer, context)
            ?: LuaExpression.NilLiteral
    }
}

private fun <T, R> LuaIntrinsicMap<T, R>.addIfNotNull(
    symbol: IrSimpleFunctionSymbol?,
    t: LuaIrCallTransformer<T, R>,
) {
    if (symbol != null) put(symbol, t)
}

private inline fun <T : IrFunctionAccessExpression, R> LuaIntrinsicMap<T, R>.withTranslatedArgs(
    function: IrSimpleFunctionSymbol,
    crossinline t: (List<LuaExpression>) -> R,
) {
    put(function) { call: T, context -> t(translateAllArguments(call, context)) }
}

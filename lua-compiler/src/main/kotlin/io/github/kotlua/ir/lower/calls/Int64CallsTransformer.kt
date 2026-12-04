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
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.expressions.IrFunctionAccessExpression
import org.jetbrains.kotlin.ir.expressions.impl.IrConstImpl

internal class Int64CallsTransformer(
    context: LuaIrBackendContext,
) : CallsTransformer {
    private val irBuiltIns = context.irBuiltIns
    private val symbols = context.symbols
    private val int64Symbols = symbols.int64Symbols.getValue(context.luaLanguageFeatures.integer64Mode)
    private val symbolToTransformer: SymbolToTransformer = hashMapOf()

    init {
        if (context.luaLanguageFeatures.hasNativeInt64) {
            symbolToTransformer.add(symbols.isBoxedLong) { call ->
                IrConstImpl.boolean(call.startOffset, call.endOffset, irBuiltIns.booleanType, false)
            }
            symbolToTransformer.add(symbols.isNativeLong, int64Symbols.isLong)
            symbolToTransformer.add(symbols.int64ToString) { call ->
                IrConstImpl.string(call.startOffset, call.endOffset, irBuiltIns.stringType, "")
            }
            symbolToTransformer.add(symbols.int64Equals) { call ->
                IrConstImpl.boolean(call.startOffset, call.endOffset, irBuiltIns.booleanType, false)
            }
            symbolToTransformer.add(symbols.int64HashCode, int64Symbols.longHashCode)
            symbolToTransformer.add(symbols.int64Compare) { call ->
                IrConstImpl.int(call.startOffset, call.endOffset, irBuiltIns.intType, 0)
            }
        } else {
            symbolToTransformer.add(symbols.isBoxedLong, int64Symbols.isLong)
            symbolToTransformer.add(symbols.isNativeLong) { call ->
                IrConstImpl.boolean(call.startOffset, call.endOffset, irBuiltIns.booleanType, false)
            }
            symbolToTransformer.add(symbols.int64ToString, int64Symbols.longToString)
            symbolToTransformer.add(symbols.int64Equals, int64Symbols.longEquals)
            symbolToTransformer.add(symbols.int64HashCode, int64Symbols.longHashCode)
            symbolToTransformer.add(symbols.int64Compare, int64Symbols.longCompare)
        }
    }

    override fun transformFunctionAccess(
        call: IrFunctionAccessExpression,
        doNotIntrinsify: Boolean,
    ): IrExpression {
        if (doNotIntrinsify) return call
        return symbolToTransformer[call.symbol]?.invoke(call) ?: call
    }
}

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
package io.github.kotlua.parser

import io.github.kotlua.ast.LuaBlock
import io.github.kotlua.ast.LuaExpression
import io.github.kotlua.ast.LuaStatement
import io.github.kotlua.ast.scope.LuaRootScope
import io.github.kotlua.ast.scope.LuaScope
import io.github.kotlua.parser.generated.LuaLexer
import io.github.kotlua.parser.generated.LuaParser
import org.antlr.v4.kotlinruntime.BaseErrorListener
import org.antlr.v4.kotlinruntime.CharStreams
import org.antlr.v4.kotlinruntime.CommonTokenStream
import org.antlr.v4.kotlinruntime.RecognitionException
import org.antlr.v4.kotlinruntime.Recognizer

class LuaAstMapper(
    scope: LuaScope = LuaRootScope(),
) {
    private val scopeContext = LuaScopeContext(scope)

    fun mapCode(code: String): List<LuaStatement> {
        val errorListener =
            object : BaseErrorListener() {
                override fun syntaxError(
                    recognizer: Recognizer<*, *>,
                    offendingSymbol: Any?,
                    line: Int,
                    charPositionInLine: Int,
                    msg: String,
                    e: RecognitionException?,
                ) {
                    error("Lua syntax error at $line:$charPositionInLine: $msg")
                }
            }

        val lexer =
            LuaLexer(CharStreams.fromString(code)).apply {
                removeErrorListeners()
                addErrorListener(errorListener)
            }
        val parser =
            LuaParser(CommonTokenStream(lexer)).apply {
                removeErrorListeners()
                addErrorListener(errorListener)
            }

        return when (val tree = parser.expressionOrStatements()) {
            is LuaParser.SingleExpInputContext -> {
                val expr = mapExpression(tree.exp())
                listOf(LuaStatement.Return(listOf(expr)))
            }

            is LuaParser.StatementsInputContext -> {
                mapChunk(tree.chunk()).statements
            }

            else -> {
                emptyList()
            }
        }
    }

    fun mapChunk(chunk: LuaParser.ChunkContext): LuaBlock = LuaAstMapperVisitor(scopeContext).visitChunk(chunk)

    fun mapStatement(statement: LuaParser.StatContext): LuaStatement =
        LuaAstMapperVisitor(scopeContext).visit(statement) as? LuaStatement
            ?: error("Expecting a statement")

    fun mapExpression(expression: LuaParser.ExpContext): LuaExpression =
        LuaAstMapperVisitor(scopeContext).visit(expression) as? LuaExpression
            ?: error("Expecting an expression")
}

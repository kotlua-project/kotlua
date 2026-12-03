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

import io.github.kotlua.ast.LuaExpression
import io.github.kotlua.ast.LuaLValue
import io.github.kotlua.ast.LuaName
import io.github.kotlua.ast.LuaStatement
import io.github.kotlua.parser.util.parseSingleExpression
import io.github.kotlua.parser.util.parseWithScope
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LuaParserCallsAndTablesTests {
    @Test
    fun `parses chained field, call, index, and method expressions`() {
        val expr = parseSingleExpression("a.b(1)[2]:c(3)")
        val methodC = expr as LuaExpression.MethodCall
        assertEquals("c", methodC.methodName)

        val index2 = methodC.target as LuaLValue.TableIndex
        assertEquals(LuaExpression.IntLiteral(2), index2.index)

        val callB = index2.target as LuaExpression.FunctionCall
        val fieldB = callB.target as LuaLValue.TableField
        assertEquals("b", fieldB.fieldName)
        assertEquals("a", (fieldB.target as LuaName).identifier)
    }

    @Test
    fun `parses Lua syntactic sugar for string and table function call arguments`() {
        val code =
            """
            print 'hello'
            setup { 10, key = true }
            """.trimIndent()

        val (statements, rootScope) = parseWithScope(code)
        assertEquals(setOf("print", "setup"), rootScope.ownNames.keys)
        assertEquals(2, statements.size)
        assertTrue(statements[0] is LuaExpression.FunctionCall)
        assertTrue(statements[1] is LuaExpression.FunctionCall)
    }

    @Test
    fun `parses semicolon-separated statements and IIFE cleanly`() {
        val code =
            """
            local a = func()
            ;(function(b)
                return b + 5
            end)(3)
            """.trimIndent()

        val (statements, rootScope) = parseWithScope(code)
        assertEquals(setOf("func"), rootScope.ownNames.keys)
        assertEquals(3, statements.size)
        assertTrue(statements[0] is LuaStatement.LocalVarDeclaration)
        assertTrue(statements[1] is LuaStatement.Empty)
        assertTrue(statements[2] is LuaExpression.FunctionCall)
    }

    @Test
    fun `parses continue and break inside loop statements`() {
        val code =
            """
            for i = 1, 10 do
                if i == 2 then
                    continue
                elseif i == 5 then
                    break
                end
            end
            """.trimIndent()

        val (statements, rootScope) = parseWithScope(code)
        assertTrue(rootScope.ownNames.isEmpty())

        val forStmt = statements.single() as LuaStatement.NumericFor
        val ifStmt = forStmt.body.statements.single() as LuaStatement.If
        assertEquals(LuaStatement.Continue, ifStmt.thenBlock.statements.single())
        assertEquals(
            LuaStatement.Break,
            ifStmt.elseIfs
                .single()
                .block.statements
                .single(),
        )
    }
}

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
import io.github.kotlua.ast.LuaStatement
import io.github.kotlua.parser.util.parseSingleExpression
import io.github.kotlua.parser.util.parseWithScope
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LuaParserLiteralsAndCommentsTests {
    @Test
    fun `parses primitive literals and varargs`() {
        val code = "return nil, true, false, 42, 3.14, ..."
        val (statements, _) = parseWithScope(code)

        val ret = statements.single() as LuaStatement.Return
        assertEquals(6, ret.values.size)
        assertEquals(LuaExpression.NilLiteral, ret.values[0])
        assertEquals(LuaExpression.BooleanLiteral(true), ret.values[1])
        assertEquals(LuaExpression.BooleanLiteral(false), ret.values[2])
        assertEquals(LuaExpression.IntLiteral(42), ret.values[3])
        assertEquals(LuaExpression.DoubleLiteral(3.14), ret.values[4])
        assertEquals(LuaExpression.VarargLiteral, ret.values[5])
    }

    @Test
    fun `parses hex integers and Lua 5_2 hex floats`() {
        assertEquals(LuaExpression.IntLiteral(255), parseSingleExpression("0xFF"))
        assertEquals(LuaExpression.DoubleLiteral(16.0), parseSingleExpression("0x1p4"))
        assertEquals(LuaExpression.DoubleLiteral(6.0), parseSingleExpression("0x1.8p2"))
        assertEquals(LuaExpression.DoubleLiteral(1.5), parseSingleExpression("0x1.8"))
    }

    @Test
    fun `parses Lua 5_2 and 5_3 escape sequences including z, hex, and unicode`() {
        val expr = parseSingleExpression("""'A\x42\z   \n\u{43}\u{1F600}'""") as LuaExpression.StringLiteral
        assertEquals("AB\nC\uD83D\uDE00", expr.value)
    }

    @Test
    fun `parses long strings and nested bracket strings without treating comments as code`() {
        val validCode =
            """
            --[=[
                nested [[comment]] should be ignored
            ]=]
            local s1 = [[hello world]]
            local s2 = [=[nested [[brackets]] inside]=]
            return s1, s2
            """.trimIndent()

        val (statements, rootScope) = parseWithScope(validCode)
        assertTrue(rootScope.ownNames.isEmpty())
        assertEquals(3, statements.size)

        val s1 = (statements[0] as LuaStatement.LocalVarDeclaration).initializers.single() as LuaExpression.StringLiteral
        val s2 = (statements[1] as LuaStatement.LocalVarDeclaration).initializers.single() as LuaExpression.StringLiteral
        assertEquals("hello world", s1.value)
        assertEquals("nested [[brackets]] inside", s2.value)
    }
}

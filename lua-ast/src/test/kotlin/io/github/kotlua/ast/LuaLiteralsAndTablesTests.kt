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
package io.github.kotlua.ast

import io.github.kotlua.ast.scope.LuaLocalScope
import io.github.kotlua.ast.scope.LuaRootScope
import io.github.kotlua.ast.util.renderExpr
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test

class LuaLiteralsAndTablesTests {
    @Test
    fun `LuaName uses referential equality instead of structural equality`() {
        val first = LuaName("x")
        val second = LuaName("x")

        assertEquals(first, first)
        assertNotEquals(first, second)
    }

    @Test
    fun `primitive literals render to valid Lua 5_1 representations`() {
        assertEquals("nil", renderExpr(LuaExpression.NilLiteral))
        assertEquals("true", renderExpr(LuaExpression.BooleanLiteral(true)))
        assertEquals("false", renderExpr(LuaExpression.BooleanLiteral(false)))
        assertEquals("42", renderExpr(LuaExpression.IntLiteral(42)))
        assertEquals("3.14", renderExpr(LuaExpression.DoubleLiteral(3.14)))
        assertEquals("...", renderExpr(LuaExpression.VarargLiteral))
    }

    @Test
    fun `string literal escapes single quotes, backslashes, and control characters`() {
        val expr = LuaExpression.StringLiteral("line1\n\t'single' \"double\"\\end")
        assertEquals("'line1\\n\\t\\'single\\' \"double\"\\\\end'", renderExpr(expr))
    }

    @Test
    fun `special DoubleLiterals render as Lua 5_1 expressions`() {
        assertEquals("0 / 0", renderExpr(LuaExpression.DoubleLiteral(Double.NaN)))
        assertEquals("1 / 0", renderExpr(LuaExpression.DoubleLiteral(Double.POSITIVE_INFINITY)))
        assertEquals("-1 / 0", renderExpr(LuaExpression.DoubleLiteral(Double.NEGATIVE_INFINITY)))
        assertEquals("-0.0", renderExpr(LuaExpression.DoubleLiteral(-0.0)))
    }

    @Test
    fun `empty table constructor renders as empty braces`() {
        assertEquals("{}", renderExpr(LuaExpression.TableConstructor(emptyList())))
    }

    @Test
    fun `table constructor renders positional, named, and indexed fields`() {
        val table =
            LuaExpression.TableConstructor(
                listOf(
                    LuaField.Positional(LuaExpression.IntLiteral(10)),
                    LuaField.Named("x", LuaExpression.IntLiteral(20)),
                    LuaField.Indexed(LuaExpression.StringLiteral("key-1"), LuaExpression.BooleanLiteral(true)),
                ),
            )

        assertEquals("{ 10; x = 20; ['key-1'] = true }", renderExpr(table))
    }

    @Test
    fun `LongLiteral renders decimal representation`() {
        assertEquals("0", renderExpr(LuaExpression.LongLiteral(0L)))
        assertEquals("9223372036854775807", renderExpr(LuaExpression.LongLiteral(Long.MAX_VALUE)))
    }

    @Test
    fun `LuaVarAttribute resolves known keywords and returns null for unknown`() {
        assertEquals(LuaVarAttribute.Const, LuaVarAttribute.fromKeywordOrNull("const"))
        assertEquals(LuaVarAttribute.Close, LuaVarAttribute.fromKeywordOrNull("close"))
        assertNull(LuaVarAttribute.fromKeywordOrNull("readonly"))
    }

    @Test
    fun `LuaScope keeps label namespace isolated from variables and resolves parent labels`() {
        val root = LuaRootScope()
        val child = LuaLocalScope(root)

        val rootVar = root.declareName("done")
        val rootLabel = root.declareLabel("done")
        val childLabel = child.declareLabel("inner")

        assertNotEquals(rootVar, rootLabel)
        assertSame(rootLabel, root.declareLabel("done"))
        assertSame(rootLabel, child.findLabel("done"))
        assertSame(childLabel, child.findLabel("inner"))
        assertNull(root.findLabel("inner"))
        assertEquals(setOf("done"), root.ownNames.keys)
        assertEquals(setOf("done"), root.ownLabels.keys)
        assertEquals(setOf("inner"), child.ownLabels.keys)
    }
}

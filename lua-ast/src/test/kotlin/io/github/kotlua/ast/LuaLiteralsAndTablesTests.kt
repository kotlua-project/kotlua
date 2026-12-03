package io.github.kotlua.ast

import io.github.kotlua.ast.util.renderExpr
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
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
}
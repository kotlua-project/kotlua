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

import io.github.kotlua.ast.LuaBinaryOperator
import io.github.kotlua.ast.LuaExpression
import io.github.kotlua.ast.LuaName
import io.github.kotlua.ast.LuaUnaryOperator
import io.github.kotlua.parser.util.parseSingleExpression
import io.github.kotlua.parser.util.parseWithScope
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LuaParserExpressionsAndPrecedenceTests {
    @Test
    fun `single expression wraps result in Return statement`() {
        val expr = parseSingleExpression("a + b * c") as LuaExpression.BinaryOp

        assertEquals(LuaBinaryOperator.Add, expr.op)
        assertEquals("a", (expr.left as LuaName).identifier)

        val right = expr.right as LuaExpression.BinaryOp
        assertEquals(LuaBinaryOperator.Multiply, right.op)
        assertEquals("b", (right.left as LuaName).identifier)
        assertEquals("c", (right.right as LuaName).identifier)
    }

    @Test
    fun `power and concat are right-associative`() {
        val powExpr = parseSingleExpression("a ^ b ^ c") as LuaExpression.BinaryOp
        assertEquals(LuaBinaryOperator.Power, powExpr.op)
        assertEquals("a", (powExpr.left as LuaName).identifier)
        assertTrue(powExpr.right is LuaExpression.BinaryOp)

        val concatExpr = parseSingleExpression("a .. b .. c") as LuaExpression.BinaryOp
        assertEquals(LuaBinaryOperator.Concat, concatExpr.op)
        assertEquals("a", (concatExpr.left as LuaName).identifier)
        assertTrue(concatExpr.right is LuaExpression.BinaryOp)
    }

    @Test
    fun `power binds tighter than unary minus`() {
        val expr = parseSingleExpression("-a ^ b") as LuaExpression.UnaryOp
        assertEquals(LuaUnaryOperator.Negate, expr.op)

        val innerPow = expr.operand as LuaExpression.BinaryOp
        assertEquals(LuaBinaryOperator.Power, innerPow.op)
        assertEquals("a", (innerPow.left as LuaName).identifier)
        assertEquals("b", (innerPow.right as LuaName).identifier)
    }

    @Test
    fun `parses Lua 5_4 bitwise and floor division operators with correct precedence`() {
        // a | b ~ c & d << e
        val expr = parseSingleExpression("a | b ~ c & d << e") as LuaExpression.BinaryOp
        assertEquals(LuaBinaryOperator.BitOr, expr.op)
        assertEquals("a", (expr.left as LuaName).identifier)

        val xorExpr = expr.right as LuaExpression.BinaryOp
        assertEquals(LuaBinaryOperator.BitXor, xorExpr.op)
        assertEquals("b", (xorExpr.left as LuaName).identifier)

        val andExpr = xorExpr.right as LuaExpression.BinaryOp
        assertEquals(LuaBinaryOperator.BitAnd, andExpr.op)
        assertEquals("c", (andExpr.left as LuaName).identifier)

        val shiftExpr = andExpr.right as LuaExpression.BinaryOp
        assertEquals(LuaBinaryOperator.ShiftLeft, shiftExpr.op)
        assertEquals("d", (shiftExpr.left as LuaName).identifier)
        assertEquals("e", (shiftExpr.right as LuaName).identifier)

        // ~a ^ b -> ~(a ^ b)
        val bitNotPow = parseSingleExpression("~a ^ b") as LuaExpression.UnaryOp
        assertEquals(LuaUnaryOperator.BitNot, bitNotPow.op)
        assertEquals(LuaBinaryOperator.Power, (bitNotPow.operand as LuaExpression.BinaryOp).op)

        // a // b + c -> (a // b) + c
        val floorPlus = parseSingleExpression("a // b + c") as LuaExpression.BinaryOp
        assertEquals(LuaBinaryOperator.Add, floorPlus.op)
        assertEquals(LuaBinaryOperator.FloorDivide, (floorPlus.left as LuaExpression.BinaryOp).op)
    }

    @Test
    fun `empty or comment-only code produces empty statement list`() {
        val (emptyStmts, emptyScope) = parseWithScope("   \n  ")
        assertTrue(emptyStmts.isEmpty())
        assertTrue(emptyScope.ownNames.isEmpty())

        val (commentStmts, commentScope) = parseWithScope("-- just a comment\n--[[ block comment ]]")
        assertTrue(commentStmts.isEmpty())
        assertTrue(commentScope.ownNames.isEmpty())
    }
}

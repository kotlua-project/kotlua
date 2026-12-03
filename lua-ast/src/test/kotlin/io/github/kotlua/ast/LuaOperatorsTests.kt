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

import io.github.kotlua.ast.util.renderExpr
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LuaOperatorsTests {
    @Test
    fun `nested unary minus wraps inner negation in parentheses to prevent Lua comment`() {
        val expression =
            LuaExpression.UnaryOp(
                LuaUnaryOperator.Negate,
                LuaExpression.UnaryOp(LuaUnaryOperator.Negate, LuaName("x")),
            )
        assertEquals("-(-x)", renderExpr(expression))
    }

    @Test
    fun `unary minus on negative number literal wraps literal to prevent Lua comment`() {
        val expression =
            LuaExpression.UnaryOp(
                LuaUnaryOperator.Negate,
                LuaExpression.IntLiteral(-5),
            )
        assertEquals("-(-5)", renderExpr(expression))
    }

    @Test
    fun `unary minus applied to power expression omits redundant parentheses`() {
        val expression =
            LuaExpression.UnaryOp(
                LuaUnaryOperator.Negate,
                LuaExpression.BinaryOp(LuaName("a"), LuaBinaryOperator.Power, LuaName("b")),
            )
        assertEquals("-a ^ b", renderExpr(expression))
    }

    @Test
    fun `power expression with unary minus or negative literal base wraps base in parentheses`() {
        val negVarPow =
            LuaExpression.BinaryOp(
                LuaExpression.UnaryOp(LuaUnaryOperator.Negate, LuaName("a")),
                LuaBinaryOperator.Power,
                LuaName("b"),
            )
        val negLitPow =
            LuaExpression.BinaryOp(
                LuaExpression.IntLiteral(-2),
                LuaBinaryOperator.Power,
                LuaExpression.IntLiteral(2),
            )
        assertEquals("(-a) ^ b", renderExpr(negVarPow))
        assertEquals("(-2) ^ 2", renderExpr(negLitPow))
    }

    @Test
    fun `binary operator precedence omits outer and redundant inner parentheses`() {
        val noParens =
            LuaExpression.BinaryOp(
                LuaName("a"),
                LuaBinaryOperator.Add,
                LuaExpression.BinaryOp(LuaName("b"), LuaBinaryOperator.Multiply, LuaName("c")),
            )
        val withParens =
            LuaExpression.BinaryOp(
                LuaExpression.BinaryOp(LuaName("a"), LuaBinaryOperator.Add, LuaName("b")),
                LuaBinaryOperator.Multiply,
                LuaName("c"),
            )
        assertEquals("a + b * c", renderExpr(noParens))
        assertEquals("(a + b) * c", renderExpr(withParens))
    }

    @Test
    fun `left-associative subtraction wraps right child of same precedence`() {
        val leftGrouped =
            LuaExpression.BinaryOp(
                LuaExpression.BinaryOp(LuaName("a"), LuaBinaryOperator.Subtract, LuaName("b")),
                LuaBinaryOperator.Subtract,
                LuaName("c"),
            )
        val rightGrouped =
            LuaExpression.BinaryOp(
                LuaName("a"),
                LuaBinaryOperator.Subtract,
                LuaExpression.BinaryOp(LuaName("b"), LuaBinaryOperator.Subtract, LuaName("c")),
            )
        assertEquals("a - b - c", renderExpr(leftGrouped))
        assertEquals("a - (b - c)", renderExpr(rightGrouped))
    }

    @Test
    fun `right-associative power and concat wrap left child and omit parens on right`() {
        val leftPow =
            LuaExpression.BinaryOp(
                LuaExpression.BinaryOp(LuaName("a"), LuaBinaryOperator.Power, LuaName("b")),
                LuaBinaryOperator.Power,
                LuaName("c"),
            )
        val rightPow =
            LuaExpression.BinaryOp(
                LuaName("a"),
                LuaBinaryOperator.Power,
                LuaExpression.BinaryOp(LuaName("b"), LuaBinaryOperator.Power, LuaName("c")),
            )
        val rightConcat =
            LuaExpression.BinaryOp(
                LuaName("a"),
                LuaBinaryOperator.Concat,
                LuaExpression.BinaryOp(LuaName("b"), LuaBinaryOperator.Concat, LuaName("c")),
            )
        assertEquals("(a ^ b) ^ c", renderExpr(leftPow))
        assertEquals("a ^ b ^ c", renderExpr(rightPow))
        assertEquals("a .. b .. c", renderExpr(rightConcat))
    }

    @Test
    fun `unary minus on negative zero DoubleLiteral wraps literal to prevent Lua comment`() {
        val expression =
            LuaExpression.UnaryOp(
                LuaUnaryOperator.Negate,
                LuaExpression.DoubleLiteral(-0.0),
            )
        assertEquals("-(-0.0)", renderExpr(expression))
    }

    @Test
    fun `special DoubleLiterals respect division precedence in surrounding expressions`() {
        val divByPosInf =
            LuaExpression.BinaryOp(
                LuaExpression.IntLiteral(10),
                LuaBinaryOperator.Divide,
                LuaExpression.DoubleLiteral(Double.POSITIVE_INFINITY),
            )
        val divByNegInf =
            LuaExpression.BinaryOp(
                LuaExpression.IntLiteral(10),
                LuaBinaryOperator.Divide,
                LuaExpression.DoubleLiteral(Double.NEGATIVE_INFINITY),
            )
        val nanPow =
            LuaExpression.BinaryOp(
                LuaExpression.DoubleLiteral(Double.NaN),
                LuaBinaryOperator.Power,
                LuaExpression.IntLiteral(2),
            )
        val negInfPow =
            LuaExpression.BinaryOp(
                LuaExpression.DoubleLiteral(Double.NEGATIVE_INFINITY),
                LuaBinaryOperator.Power,
                LuaExpression.IntLiteral(2),
            )
        val negatePosInf =
            LuaExpression.UnaryOp(
                LuaUnaryOperator.Negate,
                LuaExpression.DoubleLiteral(Double.POSITIVE_INFINITY),
            )
        val negateNegInf =
            LuaExpression.UnaryOp(
                LuaUnaryOperator.Negate,
                LuaExpression.DoubleLiteral(Double.NEGATIVE_INFINITY),
            )
        val negateNan =
            LuaExpression.UnaryOp(
                LuaUnaryOperator.Negate,
                LuaExpression.DoubleLiteral(Double.NaN),
            )
        val addPosInf =
            LuaExpression.BinaryOp(
                LuaExpression.IntLiteral(1),
                LuaBinaryOperator.Add,
                LuaExpression.DoubleLiteral(Double.POSITIVE_INFINITY),
            )
        val subNegInf =
            LuaExpression.BinaryOp(
                LuaExpression.IntLiteral(1),
                LuaBinaryOperator.Subtract,
                LuaExpression.DoubleLiteral(Double.NEGATIVE_INFINITY),
            )

        assertEquals("10 / (1 / 0)", renderExpr(divByPosInf))
        assertEquals("10 / (-1 / 0)", renderExpr(divByNegInf))
        assertEquals("(0 / 0) ^ 2", renderExpr(nanPow))
        assertEquals("(-1 / 0) ^ 2", renderExpr(negInfPow))
        assertEquals("-(1 / 0)", renderExpr(negatePosInf))
        assertEquals("-(-1 / 0)", renderExpr(negateNegInf))
        assertEquals("-(0 / 0)", renderExpr(negateNan))
        assertEquals("1 + 1 / 0", renderExpr(addPosInf))
        assertEquals("1 - -1 / 0", renderExpr(subNegInf))
    }

    @Test
    fun `bitwise and floor division operators render with Lua 5_4 symbols`() {
        assertEquals("a | b", renderExpr(LuaExpression.BinaryOp(LuaName("a"), LuaBinaryOperator.BitOr, LuaName("b"))))
        assertEquals("a ~ b", renderExpr(LuaExpression.BinaryOp(LuaName("a"), LuaBinaryOperator.BitXor, LuaName("b"))))
        assertEquals("a & b", renderExpr(LuaExpression.BinaryOp(LuaName("a"), LuaBinaryOperator.BitAnd, LuaName("b"))))
        assertEquals("a << b", renderExpr(LuaExpression.BinaryOp(LuaName("a"), LuaBinaryOperator.ShiftLeft, LuaName("b"))))
        assertEquals("a >> b", renderExpr(LuaExpression.BinaryOp(LuaName("a"), LuaBinaryOperator.ShiftRight, LuaName("b"))))
        assertEquals("a // b", renderExpr(LuaExpression.BinaryOp(LuaName("a"), LuaBinaryOperator.FloorDivide, LuaName("b"))))
        assertEquals("~a", renderExpr(LuaExpression.UnaryOp(LuaUnaryOperator.BitNot, LuaName("a"))))
    }

    @Test
    fun `bitwise operator precedence orders or, xor, and, shifts, and comparisons properly`() {
        val naturalOrder =
            LuaExpression.BinaryOp(
                LuaName("a"),
                LuaBinaryOperator.BitOr,
                LuaExpression.BinaryOp(
                    LuaName("b"),
                    LuaBinaryOperator.BitXor,
                    LuaExpression.BinaryOp(
                        LuaName("c"),
                        LuaBinaryOperator.BitAnd,
                        LuaExpression.BinaryOp(LuaName("d"), LuaBinaryOperator.ShiftLeft, LuaName("e")),
                    ),
                ),
            )
        val reversedOrder =
            LuaExpression.BinaryOp(
                LuaExpression.BinaryOp(
                    LuaExpression.BinaryOp(LuaName("a"), LuaBinaryOperator.BitOr, LuaName("b")),
                    LuaBinaryOperator.BitXor,
                    LuaName("c"),
                ),
                LuaBinaryOperator.BitAnd,
                LuaName("d"),
            )
        val eqInsideBitOr =
            LuaExpression.BinaryOp(
                LuaExpression.BinaryOp(LuaName("a"), LuaBinaryOperator.Eq, LuaName("b")),
                LuaBinaryOperator.BitOr,
                LuaName("c"),
            )
        val bitOrInsideEq =
            LuaExpression.BinaryOp(
                LuaExpression.BinaryOp(LuaName("a"), LuaBinaryOperator.BitOr, LuaName("b")),
                LuaBinaryOperator.Eq,
                LuaName("c"),
            )

        assertEquals("a | b ~ c & d << e", renderExpr(naturalOrder))
        assertEquals("((a | b) ~ c) & d", renderExpr(reversedOrder))
        assertEquals("(a == b) | c", renderExpr(eqInsideBitOr))
        assertEquals("a | b == c", renderExpr(bitOrInsideEq))
    }

    @Test
    fun `bitwise shifts bind looser than concat and addition`() {
        val shiftWithAdd =
            LuaExpression.BinaryOp(
                LuaExpression.BinaryOp(LuaName("a"), LuaBinaryOperator.Add, LuaName("b")),
                LuaBinaryOperator.ShiftLeft,
                LuaExpression.BinaryOp(LuaName("c"), LuaBinaryOperator.Concat, LuaName("d")),
            )
        val concatWrappingShift =
            LuaExpression.BinaryOp(
                LuaExpression.BinaryOp(LuaName("a"), LuaBinaryOperator.ShiftLeft, LuaName("b")),
                LuaBinaryOperator.Concat,
                LuaName("c"),
            )

        assertEquals("a + b << c .. d", renderExpr(shiftWithAdd))
        assertEquals("(a << b) .. c", renderExpr(concatWrappingShift))
    }

    @Test
    fun `bitwise and floor division operators are left-associative`() {
        val leftShift =
            LuaExpression.BinaryOp(
                LuaExpression.BinaryOp(LuaName("a"), LuaBinaryOperator.ShiftLeft, LuaName("b")),
                LuaBinaryOperator.ShiftRight,
                LuaName("c"),
            )
        val rightShift =
            LuaExpression.BinaryOp(
                LuaName("a"),
                LuaBinaryOperator.ShiftLeft,
                LuaExpression.BinaryOp(LuaName("b"), LuaBinaryOperator.ShiftRight, LuaName("c")),
            )
        val leftFloorDiv =
            LuaExpression.BinaryOp(
                LuaExpression.BinaryOp(LuaName("a"), LuaBinaryOperator.FloorDivide, LuaName("b")),
                LuaBinaryOperator.FloorDivide,
                LuaName("c"),
            )
        val rightFloorDiv =
            LuaExpression.BinaryOp(
                LuaName("a"),
                LuaBinaryOperator.FloorDivide,
                LuaExpression.BinaryOp(LuaName("b"), LuaBinaryOperator.FloorDivide, LuaName("c")),
            )
        val rightBitAnd =
            LuaExpression.BinaryOp(
                LuaName("a"),
                LuaBinaryOperator.BitAnd,
                LuaExpression.BinaryOp(LuaName("b"), LuaBinaryOperator.BitAnd, LuaName("c")),
            )

        assertEquals("a << b >> c", renderExpr(leftShift))
        assertEquals("a << (b >> c)", renderExpr(rightShift))
        assertEquals("a // b // c", renderExpr(leftFloorDiv))
        assertEquals("a // (b // c)", renderExpr(rightFloorDiv))
        assertEquals("a & (b & c)", renderExpr(rightBitAnd))
    }

    @Test
    fun `unary bitwise not respects unary precedence with bitwise ops and power`() {
        val notPower =
            LuaExpression.UnaryOp(
                LuaUnaryOperator.BitNot,
                LuaExpression.BinaryOp(LuaName("a"), LuaBinaryOperator.Power, LuaName("b")),
            )
        val powerOfNot =
            LuaExpression.BinaryOp(
                LuaExpression.UnaryOp(LuaUnaryOperator.BitNot, LuaName("a")),
                LuaBinaryOperator.Power,
                LuaName("b"),
            )
        val notBitAnd =
            LuaExpression.UnaryOp(
                LuaUnaryOperator.BitNot,
                LuaExpression.BinaryOp(LuaName("a"), LuaBinaryOperator.BitAnd, LuaName("b")),
            )
        val doubleNot =
            LuaExpression.UnaryOp(
                LuaUnaryOperator.BitNot,
                LuaExpression.UnaryOp(LuaUnaryOperator.BitNot, LuaName("a")),
            )

        assertEquals("~a ^ b", renderExpr(notPower))
        assertEquals("(~a) ^ b", renderExpr(powerOfNot))
        assertEquals("~(a & b)", renderExpr(notBitAnd))
        assertEquals("~~a", renderExpr(doubleNot))
    }

    @Test
    fun `unary minus and power wrap negative LongLiteral properly`() {
        val negateNegLong =
            LuaExpression.UnaryOp(
                LuaUnaryOperator.Negate,
                LuaExpression.LongLiteral(-5L),
            )
        val negLongPow =
            LuaExpression.BinaryOp(
                LuaExpression.LongLiteral(-2L),
                LuaBinaryOperator.Power,
                LuaExpression.IntLiteral(3),
            )

        assertEquals("-(-5)", renderExpr(negateNegLong))
        assertEquals("(-2) ^ 3", renderExpr(negLongPow))
    }
}

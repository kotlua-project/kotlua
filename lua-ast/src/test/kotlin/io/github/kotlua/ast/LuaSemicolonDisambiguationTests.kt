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

import io.github.kotlua.ast.scope.LuaFunctionScope
import io.github.kotlua.ast.scope.LuaRootScope
import io.github.kotlua.ast.util.renderProgram
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LuaSemicolonDisambiguationTests {
    private fun makeIife(returnValue: Int = 5): LuaExpression.FunctionCall {
        val fnScope = LuaFunctionScope(LuaRootScope())
        val param = LuaName("b")
        val body =
            LuaBlock(
                listOf(
                    LuaStatement.Return(
                        listOf(LuaExpression.BinaryOp(param, LuaBinaryOperator.Add, LuaExpression.IntLiteral(returnValue))),
                    ),
                ),
                fnScope,
            )
        val anonFn =
            LuaExpression.AnonymousFunction(
                parameters = listOf(param),
                block = body,
                scope = fnScope,
                isVararg = false,
            )
        return LuaExpression.FunctionCall(target = anonFn, args = listOf(LuaExpression.IntLiteral(3)))
    }

    @Test
    fun `inserts semicolon before IIFE after local variable initialization`() {
        val localDecl =
            LuaStatement.LocalVarDeclaration(
                names = listOf(LuaName("a")),
                initializers = listOf(LuaExpression.FunctionCall(LuaName("func"), emptyList())),
            )
        val iife = makeIife()

        assertEquals(
            """
            local a = func()
            ;(function(b)
                return b + 5
            end)(3)
            """.trimIndent(),
            renderProgram(localDecl, iife),
        )
    }

    @Test
    fun `inserts semicolon before IIFE after assignment and function call statements`() {
        val assign =
            LuaStatement.Assignment(
                targets = listOf(LuaName("a")),
                values = listOf(LuaName("x")),
            )
        val call = LuaExpression.FunctionCall(LuaName("foo"), emptyList())
        val iife = makeIife()

        assertEquals(
            """
            a = x
            foo()
            ;(function(b)
                return b + 5
            end)(3)
            """.trimIndent(),
            renderProgram(assign, call, iife),
        )
    }

    @Test
    fun `inserts semicolon before method call on literal or parenthesized assignment target`() {
        val call = LuaExpression.FunctionCall(LuaName("func"), emptyList())
        val stringMethodCall =
            LuaExpression.MethodCall(
                target = LuaExpression.StringLiteral("abc"),
                methodName = "len",
                args = emptyList(),
            )
        val parenthesizedAssign =
            LuaStatement.Assignment(
                targets =
                    listOf(
                        LuaLValue.TableField(
                            target = LuaExpression.TableConstructor(emptyList()),
                            fieldName = "x",
                        ),
                    ),
                values = listOf(LuaExpression.IntLiteral(1)),
            )

        assertEquals(
            """
            func()
            ;('abc'):len()
            ;({}).x = 1
            """.trimIndent(),
            renderProgram(call, stringMethodCall, parenthesizedAssign),
        )
    }

    @Test
    fun `inserts semicolon before IIFE after repeat-until loop because until ends with expression`() {
        val scope = LuaRootScope()
        val repeatUntil =
            LuaStatement.RepeatUntil(
                body =
                    LuaBlock(
                        listOf(LuaExpression.FunctionCall(LuaName("step"), emptyList())),
                        scope,
                    ),
                condition = LuaExpression.FunctionCall(LuaName("done"), emptyList()),
            )
        val iife = makeIife()

        assertEquals(
            """
            repeat
                step()
            until done()
            ;(function(b)
                return b + 5
            end)(3)
            """.trimIndent(),
            renderProgram(repeatUntil, iife),
        )
    }

    @Test
    fun `preserves expression tracking across LuaCompositeBlock and Empty statements`() {
        val localDecl =
            LuaStatement.LocalVarDeclaration(
                names = listOf(LuaName("a")),
                initializers = listOf(LuaExpression.IntLiteral(1)),
            )
        val compositeWithIife =
            LuaCompositeBlock(
                listOf(
                    LuaStatement.Empty,
                    makeIife(),
                    LuaStatement.Assignment(listOf(LuaName("a")), listOf(LuaExpression.IntLiteral(2))),
                ),
            )
        val trailingIife = makeIife()

        assertEquals(
            """
            local a = 1
            ;(function(b)
                return b + 5
            end)(3)
            a = 2
            ;(function(b)
                return b + 5
            end)(3)
            """.trimIndent(),
            renderProgram(localDecl, compositeWithIife, LuaStatement.Empty, trailingIife),
        )
    }

    @Test
    fun `does not insert leading semicolon at the start of a program`() {
        val iife = makeIife()

        assertEquals(
            """
            (function(b)
                return b + 5
            end)(3)
            """.trimIndent(),
            renderProgram(LuaStatement.Empty, iife),
        )
    }

    @Test
    fun `resets expression tracking inside nested while, if, do-end, and function blocks`() {
        val rootScope = LuaRootScope()
        val fnScope = LuaFunctionScope(rootScope)

        val precedingAssign =
            LuaStatement.LocalVarDeclaration(
                names = listOf(LuaName("a")),
                initializers = listOf(LuaExpression.FunctionCall(LuaName("func"), emptyList())),
            )
        val whileStmt =
            LuaStatement.While(
                condition = LuaExpression.BooleanLiteral(true),
                body = LuaBlock(listOf(makeIife()), rootScope),
            )
        val ifStmt =
            LuaStatement.If(
                condition = LuaName("cond"),
                thenBlock = LuaBlock(listOf(makeIife()), rootScope),
                elseIfs = emptyList(),
                elseBlock = LuaBlock(listOf(makeIife()), rootScope),
            )
        val doBlock = LuaBlock(listOf(makeIife()), rootScope)
        val fnDecl =
            LuaStatement.FunctionDeclaration(
                target = LuaName("testFn"),
                methodName = null,
                function =
                    LuaExpression.AnonymousFunction(
                        parameters = emptyList(),
                        block = LuaBlock(listOf(makeIife()), fnScope),
                        scope = fnScope,
                        isVararg = false,
                    ),
            )

        assertEquals(
            """
            local a = func()
            while true do
                (function(b)
                    return b + 5
                end)(3)
            end
            if cond then
                (function(b)
                    return b + 5
                end)(3)
            else
                (function(b)
                    return b + 5
                end)(3)
            end
            do
                (function(b)
                    return b + 5
                end)(3)
            end
            function testFn()
                (function(b)
                    return b + 5
                end)(3)
            end
            """.trimIndent(),
            renderProgram(precedingAssign, whileStmt, ifStmt, doBlock, fnDecl),
        )
    }

    @Test
    fun `does not insert semicolon after end keyword or uninitialized local declaration`() {
        val rootScope = LuaRootScope()
        val uninitLocal =
            LuaStatement.LocalVarDeclaration(
                names = listOf(LuaName("x")),
                initializers = emptyList(),
            )
        val doBlock =
            LuaBlock(
                listOf(LuaStatement.Assignment(listOf(LuaName("x")), listOf(LuaExpression.IntLiteral(1)))),
                rootScope,
            )

        assertEquals(
            """
            local x
            (function(b)
                return b + 5
            end)(3)
            do
                x = 1
            end
            (function(b)
                return b + 5
            end)(3)
            """.trimIndent(),
            renderProgram(uninitLocal, makeIife(), doBlock, makeIife()),
        )
    }

    @Test
    fun `does not insert semicolon before regular LValue call after expression statement`() {
        val localDecl =
            LuaStatement.LocalVarDeclaration(
                names = listOf(LuaName("a")),
                initializers = listOf(LuaExpression.FunctionCall(LuaName("func"), emptyList())),
            )
        val regularCall = LuaExpression.FunctionCall(LuaName("bar"), listOf(LuaName("a")))

        assertEquals(
            """
            local a = func()
            bar(a)
            """.trimIndent(),
            renderProgram(localDecl, regularCall),
        )
    }

    @Test
    fun `inserts semicolon before IIFE after initialized global declaration and omits after uninitialized or labels`() {
        val initGlobal =
            LuaStatement.GlobalVarDeclaration(
                names = listOf(LuaName("g")),
                initializers = listOf(LuaExpression.FunctionCall(LuaName("func"), emptyList())),
            )
        val uninitGlobal =
            LuaStatement.GlobalVarDeclaration(
                names = listOf(LuaName("h")),
            )
        val labelStmt = LuaStatement.Label(LuaName("done"))
        val gotoStmt = LuaStatement.Goto(LuaName("done"))
        val wildcard = LuaStatement.GlobalWildcard(LuaVarAttribute.Const)

        assertEquals(
            """
            global g = func()
            ;(function(b)
                return b + 5
            end)(3)
            global h
            (function(b)
                return b + 5
            end)(3)
            ::done::
            (function(b)
                return b + 5
            end)(3)
            goto done
            (function(b)
                return b + 5
            end)(3)
            global <const> *
            (function(b)
                return b + 5
            end)(3)
            """.trimIndent(),
            renderProgram(
                initGlobal,
                makeIife(),
                uninitGlobal,
                makeIife(),
                labelStmt,
                makeIife(),
                gotoStmt,
                makeIife(),
                wildcard,
                makeIife(),
            ),
        )
    }
}

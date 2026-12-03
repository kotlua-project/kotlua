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
import io.github.kotlua.ast.util.renderExpr
import io.github.kotlua.ast.util.renderStmt
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LuaPrefixAndCallsTests {
    @Test
    fun `immediately invoked anonymous function wraps function target in parentheses`() {
        val scope = LuaFunctionScope(LuaRootScope())
        val anonFn =
            LuaExpression.AnonymousFunction(
                parameters = emptyList(),
                block = LuaBlock(listOf(LuaStatement.Return(listOf(LuaExpression.IntLiteral(1)))), scope),
                scope = scope,
                isVararg = false,
            )
        val call = LuaExpression.FunctionCall(target = anonFn, args = emptyList())

        val actual = renderExpr(call)
        assertEquals(
            """
            (function()
                return 1
            end)()
            """.trimIndent(),
            actual,
        )
    }

    @Test
    fun `method call on string literal wraps target in parentheses`() {
        val call =
            LuaExpression.MethodCall(
                target = LuaExpression.StringLiteral("abc"),
                methodName = "len",
                args = emptyList(),
            )

        assertEquals("('abc'):len()", renderExpr(call))
    }

    @Test
    fun `method call on table constructor wraps target in parentheses`() {
        val call =
            LuaExpression.MethodCall(
                target = LuaExpression.TableConstructor(emptyList()),
                methodName = "foo",
                args = listOf(LuaExpression.IntLiteral(1)),
            )

        assertEquals("({}):foo(1)", renderExpr(call))
    }

    @Test
    fun `chained prefix expressions do not add redundant parentheses`() {
        // a.b(1)[2]:c(3)
        val fieldAccess = LuaLValue.TableField(LuaName("a"), "b")
        val callB = LuaExpression.FunctionCall(fieldAccess, listOf(LuaExpression.IntLiteral(1)))
        val index2 = LuaLValue.TableIndex(callB, LuaExpression.IntLiteral(2))
        val methodC = LuaExpression.MethodCall(index2, "c", listOf(LuaExpression.IntLiteral(3)))

        assertEquals("a.b(1)[2]:c(3)", renderExpr(methodC))
    }

    @Test
    fun `function with named vararg renders name with and without leading parameters`() {
        val scope = LuaFunctionScope(LuaRootScope())
        val withParams =
            LuaStatement.LocalFunctionDeclaration(
                name = LuaName("collect"),
                function =
                    LuaExpression.AnonymousFunction(
                        parameters = listOf(LuaName("first")),
                        isVararg = true,
                        block = LuaBlock(listOf(LuaStatement.Return(listOf(LuaName("first")))), scope),
                        scope = scope,
                        varargName = LuaName("rest"),
                    ),
            )
        val varargOnly =
            LuaStatement.LocalFunctionDeclaration(
                name = LuaName("all"),
                function =
                    LuaExpression.AnonymousFunction(
                        parameters = emptyList(),
                        isVararg = true,
                        block = LuaBlock(listOf(LuaStatement.Return(listOf(LuaName("args")))), scope),
                        scope = scope,
                        varargName = LuaName("args"),
                    ),
            )

        assertEquals(
            """
            local function collect(first, ...rest)
                return first
            end
            """.trimIndent(),
            renderStmt(withParams),
        )
        assertEquals(
            """
            local function all(...args)
                return args
            end
            """.trimIndent(),
            renderStmt(varargOnly),
        )
    }
}

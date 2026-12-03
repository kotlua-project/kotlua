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
import io.github.kotlua.ast.util.renderStmt
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class LuaStatementsTests {
    @Test
    fun `local variable declaration without initializer omits equals sign`() {
        val stmt =
            LuaStatement.LocalVarDeclaration(
                names = listOf(LuaName("x")),
                initializers = emptyList(),
            )

        assertEquals("local x", renderStmt(stmt))
    }

    @Test
    fun `local variable declaration with initializer prints assignment`() {
        val stmt =
            LuaStatement.LocalVarDeclaration(
                names = listOf(LuaName("x")),
                initializers = listOf(LuaExpression.IntLiteral(5)),
            )

        assertEquals("local x = 5", renderStmt(stmt))
    }

    @Test
    fun `composite block emits inner statements directly without do-end wrapper`() {
        val composite =
            LuaCompositeBlock(
                listOf(
                    LuaStatement.LocalVarDeclaration(listOf(LuaName("a")), listOf(LuaExpression.IntLiteral(1))),
                    LuaStatement.Return(listOf(LuaName("a"))),
                ),
            )

        assertEquals(
            """
            local a = 1
            return a
            """.trimIndent(),
            renderStmt(composite),
        )
    }

    @Test
    fun `function declaration prints global and method syntax properly`() {
        val scope = LuaFunctionScope(LuaRootScope())
        val body = LuaBlock(listOf(LuaStatement.Return(listOf(LuaName("x")))), scope)
        val fn =
            LuaExpression.AnonymousFunction(
                parameters = listOf(LuaName("x")),
                block = body,
                isVararg = false,
                scope = scope,
            )

        val globalDecl =
            LuaStatement.FunctionDeclaration(
                target = LuaName("foo"),
                methodName = null,
                function = fn,
            )

        assertEquals(
            """
            function foo(x)
                return x
            end
            """.trimIndent(),
            renderStmt(globalDecl),
        )

        val methodDecl =
            LuaStatement.FunctionDeclaration(
                target = LuaName("MyClass"),
                methodName = "bar",
                function = fn,
            )
        assertEquals(
            """
            function MyClass:bar(x)
                return x
            end
            """.trimIndent(),
            renderStmt(methodDecl),
        )
    }

    @Test
    fun `empty statement produces no output`() {
        assertEquals("", renderStmt(LuaStatement.Empty))
    }

    @Test
    fun `continue, label, and goto render to valid Lua syntax`() {
        assertEquals("continue", renderStmt(LuaStatement.Continue))
        assertEquals("::retry::", renderStmt(LuaStatement.Label(LuaName("retry"))))
        assertEquals("goto retry", renderStmt(LuaStatement.Goto(LuaName("retry"))))
    }

    @Test
    fun `local variable declaration prints per-variable and default attributes`() {
        val perVarAttr =
            LuaStatement.LocalVarDeclaration(
                names = listOf(LuaName("x")),
                initializers = listOf(LuaExpression.IntLiteral(1)),
                attributes = listOf(LuaVarAttribute.Const),
            )
        val defaultAndOverride =
            LuaStatement.LocalVarDeclaration(
                names = listOf(LuaName("a"), LuaName("b")),
                initializers = listOf(LuaExpression.IntLiteral(1), LuaName("res")),
                attributes = listOf(null, LuaVarAttribute.Close),
                defaultAttribute = LuaVarAttribute.Const,
            )

        assertEquals("local x <const> = 1", renderStmt(perVarAttr))
        assertEquals("local <const> a, b <close> = 1, res", renderStmt(defaultAndOverride))
    }

    @Test
    fun `global variable, function, and wildcard declarations render properly`() {
        val uninitGlobal =
            LuaStatement.GlobalVarDeclaration(
                names = listOf(LuaName("g")),
            )
        val initGlobalWithAttr =
            LuaStatement.GlobalVarDeclaration(
                names = listOf(LuaName("a"), LuaName("b")),
                initializers = listOf(LuaExpression.IntLiteral(10), LuaExpression.IntLiteral(20)),
                attributes = listOf(LuaVarAttribute.Const, null),
            )
        val scope = LuaFunctionScope(LuaRootScope())
        val fn =
            LuaExpression.AnonymousFunction(
                parameters = listOf(LuaName("x")),
                isVararg = false,
                block = LuaBlock(listOf(LuaStatement.Return(listOf(LuaName("x")))), scope),
                scope = scope,
            )
        val globalFn =
            LuaStatement.GlobalFunctionDeclaration(
                name = LuaName("entry"),
                function = fn,
            )
        val wildcard = LuaStatement.GlobalWildcard()
        val constWildcard = LuaStatement.GlobalWildcard(LuaVarAttribute.Const)

        assertEquals("global g", renderStmt(uninitGlobal))
        assertEquals("global a <const>, b = 10, 20", renderStmt(initGlobalWithAttr))
        assertEquals(
            """
            global function entry(x)
                return x
            end
            """.trimIndent(),
            renderStmt(globalFn),
        )
        assertEquals("global *", renderStmt(wildcard))
        assertEquals("global <const> *", renderStmt(constWildcard))
    }

    @Test
    fun `variable declarations reject mismatched attributes list size`() {
        assertThrows(IllegalArgumentException::class.java) {
            LuaStatement.LocalVarDeclaration(
                names = listOf(LuaName("a"), LuaName("b")),
                initializers = emptyList(),
                attributes = listOf(LuaVarAttribute.Const),
            )
        }
        assertThrows(IllegalArgumentException::class.java) {
            LuaStatement.GlobalVarDeclaration(
                names = listOf(LuaName("a"), LuaName("b")),
                initializers = emptyList(),
                attributes = listOf(LuaVarAttribute.Const),
            )
        }
    }
}

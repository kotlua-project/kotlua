package io.github.kotlua.ast

import io.github.kotlua.ast.scope.LuaFunctionScope
import io.github.kotlua.ast.scope.LuaRootScope
import io.github.kotlua.ast.util.renderStmt
import org.junit.jupiter.api.Assertions.assertEquals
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
}
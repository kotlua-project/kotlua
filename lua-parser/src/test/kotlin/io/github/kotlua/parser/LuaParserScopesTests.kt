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

import io.github.kotlua.ast.LuaBlock
import io.github.kotlua.ast.LuaExpression
import io.github.kotlua.ast.LuaName
import io.github.kotlua.ast.LuaStatement
import io.github.kotlua.ast.LuaVarAttribute
import io.github.kotlua.parser.util.parseWithScope
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LuaParserScopesTests {
    @Test
    fun `free variables land in root scope while locals stay isolated`() {
        val code =
            """
            local a = ktVar1 + 1
            local b = a + ktVar2
            return b
            """.trimIndent()

        val (_, rootScope) = parseWithScope(code)

        assertEquals(setOf("ktVar1", "ktVar2"), rootScope.ownNames.keys)
        assertFalse("a" in rootScope.ownNames)
        assertFalse("b" in rootScope.ownNames)
    }

    @Test
    fun `local self-shadowing captures outer variable on RHS and creates distinct LHS name`() {
        val code = "local x = x"
        val (statements, rootScope) = parseWithScope(code)

        assertEquals(setOf("x"), rootScope.ownNames.keys)

        val decl = statements.single() as LuaStatement.LocalVarDeclaration
        val lhsName = decl.names.single()
        val rhsName = decl.initializers.single() as LuaName

        assertEquals("x", lhsName.identifier)
        assertEquals("x", rhsName.identifier)
        assertSame(rootScope.ownNames["x"], rhsName)
        assertNotEquals(lhsName, rhsName)
    }

    @Test
    fun `nested do-end block shadows outer variable without mutating outer binding`() {
        val code =
            """
            local a = ext1
            do
                local a = ext2
                local b = a
            end
            return a
            """.trimIndent()

        val (statements, rootScope) = parseWithScope(code)

        assertEquals(setOf("ext1", "ext2"), rootScope.ownNames.keys)

        val outerDecl = statements[0] as LuaStatement.LocalVarDeclaration
        val doBlock = statements[1] as LuaBlock
        val innerDecl = doBlock.statements[0] as LuaStatement.LocalVarDeclaration
        val innerUse = doBlock.statements[1] as LuaStatement.LocalVarDeclaration
        val ret = statements[2] as LuaStatement.Return

        assertSame(innerDecl.names.single(), innerUse.initializers.single())
        assertSame(outerDecl.names.single(), ret.values.single())
        assertNotEquals(outerDecl.names.single(), innerDecl.names.single())
    }

    @Test
    fun `recursive local function binds self-reference to local function name`() {
        val code =
            """
            local function fact(n)
                if n <= 1 then
                    return extBase
                end
                return n * fact(n - 1)
            end
            return fact(extArg)
            """.trimIndent()

        val (_, rootScope) = parseWithScope(code)

        assertEquals(setOf("extBase", "extArg"), rootScope.ownNames.keys)
        assertFalse("fact" in rootScope.ownNames)
        assertFalse("n" in rootScope.ownNames)
    }

    @Test
    fun `repeat-until condition sees local variables declared inside loop body`() {
        val code =
            """
            repeat
                local done = check(ext1)
            until done or ext2
            """.trimIndent()

        val (statements, rootScope) = parseWithScope(code)

        assertEquals(setOf("check", "ext1", "ext2"), rootScope.ownNames.keys)
        assertFalse("done" in rootScope.ownNames)

        val repeatStmt = statements.single() as LuaStatement.RepeatUntil
        val localDecl = repeatStmt.body.statements.single() as LuaStatement.LocalVarDeclaration
        val condOr = repeatStmt.condition as LuaExpression.BinaryOp
        assertSame(localDecl.names.single(), condOr.left)
    }

    @Test
    fun `colon method declaration binds implicit self and hides parameters from root scope`() {
        val code =
            """
            function myObj:compute(arg1, arg2)
                return self.base + arg1 + arg2 + extOffset
            end
            """.trimIndent()

        val (statements, rootScope) = parseWithScope(code)

        assertEquals(setOf("myObj", "extOffset"), rootScope.ownNames.keys)
        assertFalse("self" in rootScope.ownNames)
        assertFalse("arg1" in rootScope.ownNames)
        assertFalse("arg2" in rootScope.ownNames)
        assertFalse("compute" in rootScope.ownNames)

        val fnDecl = statements.single() as LuaStatement.FunctionDeclaration
        assertEquals("compute", fnDecl.methodName)
        assertSame(rootScope.ownNames["myObj"], fnDecl.target)
    }

    @Test
    fun `numeric and generic for loops keep loop variables out of root scope`() {
        val code =
            """
            for i = 1, extLimit do
                local v = i
            end
            for k, v in pairs(extTable) do
                consume(k, v)
            end
            """.trimIndent()

        val (_, rootScope) = parseWithScope(code)

        assertEquals(setOf("extLimit", "pairs", "extTable", "consume"), rootScope.ownNames.keys)
        assertFalse("i" in rootScope.ownNames)
        assertFalse("k" in rootScope.ownNames)
        assertFalse("v" in rootScope.ownNames)
    }

    @Test
    fun `same free variable used multiple times shares the same LuaName instance`() {
        val code = "return ext + ext * 2"
        val (statements, rootScope) = parseWithScope(code)

        val ret = statements.single() as LuaStatement.Return
        val add = ret.values.single() as LuaExpression.BinaryOp
        val mul = add.right as LuaExpression.BinaryOp

        assertSame(rootScope.ownNames["ext"], add.left)
        assertSame(add.left, mul.left)
    }

    @Test
    fun `goto and label share LuaName instance and stay isolated from variable namespace`() {
        val code =
            """
            local done = false
            do
                goto done
                ::done::
            end
            return done
            """.trimIndent()

        val (statements, rootScope) = parseWithScope(code)
        assertTrue(rootScope.ownNames.isEmpty())
        assertTrue(rootScope.ownLabels.isEmpty())

        val localDone = (statements[0] as LuaStatement.LocalVarDeclaration).names.single()
        val doBlock = statements[1] as LuaBlock
        assertEquals(setOf("done"), doBlock.scope.ownLabels.keys)

        val gotoStmt = doBlock.statements[0] as LuaStatement.Goto
        val labelStmt = doBlock.statements[1] as LuaStatement.Label

        assertSame(gotoStmt.target, labelStmt.name)
        assertNotEquals(localDone, labelStmt.name)
    }

    @Test
    fun `parses local attributes and Lua 5_5 global declarations`() {
        val code =
            """
            local <const> a, b <close> = 1, res
            global <const> g1, g2 = 10, 20
            global *
            global <const> *
            global function topFn(x)
                return x
            end
            """.trimIndent()

        val (statements, rootScope) = parseWithScope(code)
        assertEquals(setOf("res", "g1", "g2", "topFn"), rootScope.ownNames.keys)

        val localDecl = statements[0] as LuaStatement.LocalVarDeclaration
        assertEquals(LuaVarAttribute.Const, localDecl.defaultAttribute)
        assertEquals(listOf(null, LuaVarAttribute.Close), localDecl.attributes)

        val globalDecl = statements[1] as LuaStatement.GlobalVarDeclaration
        assertEquals(LuaVarAttribute.Const, globalDecl.defaultAttribute)
        assertEquals(listOf("g1", "g2"), globalDecl.names.map { it.identifier })

        val wildcardPlain = statements[2] as LuaStatement.GlobalWildcard
        assertNull(wildcardPlain.attribute)

        val wildcardConst = statements[3] as LuaStatement.GlobalWildcard
        assertEquals(LuaVarAttribute.Const, wildcardConst.attribute)

        val globalFn = statements[4] as LuaStatement.GlobalFunctionDeclaration
        assertEquals("topFn", globalFn.name.identifier)
    }

    @Test
    fun `parses named vararg parameter and keeps it local to function scope`() {
        val code =
            """
            local function collect(first, ...rest)
                return first, rest
            end
            """.trimIndent()

        val (statements, rootScope) = parseWithScope(code)
        assertTrue(rootScope.ownNames.isEmpty())

        val fnDecl = statements.single() as LuaStatement.LocalFunctionDeclaration
        assertTrue(fnDecl.function.isVararg)
        assertEquals("rest", fnDecl.function.varargName?.identifier)
        assertEquals(listOf("first"), fnDecl.function.parameters.map { it.identifier })
    }

    @Test
    fun `treats global and continue as contextual keywords without breaking old identifiers`() {
        val code =
            """
            do
                local global = 1
                local continue = 2
                local tbl = { global = global, continue = continue }
            end
            t.global = t.continue
            global = 3
            continue = 4
            """.trimIndent()

        val (statements, rootScope) = parseWithScope(code)
        assertEquals(setOf("t", "global", "continue"), rootScope.ownNames.keys)
        assertEquals(4, statements.size)

        val doBlock = statements[0] as LuaBlock
        assertEquals(3, doBlock.statements.size)
        assertTrue(statements[1] is LuaStatement.Assignment)
        assertTrue(statements[2] is LuaStatement.Assignment)
        assertTrue(statements[3] is LuaStatement.Assignment)
    }
}

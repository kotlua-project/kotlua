package io.github.kotlua.ast.util

import io.github.kotlua.LuaToStringGenerator
import io.github.kotlua.ast.LuaBlock
import io.github.kotlua.ast.LuaExpression
import io.github.kotlua.ast.LuaStatement
import io.github.kotlua.ast.scope.LuaRootScope

internal fun renderExpr(expression: LuaExpression): String = LuaToStringGenerator.generateExpression(expression)

internal fun renderStmt(statement: LuaStatement): String = LuaToStringGenerator.generateStatement(statement)

internal fun renderProgram(vararg statements: LuaStatement): String {
    val program = LuaBlock(statements.toList(), LuaRootScope())
    return LuaToStringGenerator.generate(program).trimEnd()
}
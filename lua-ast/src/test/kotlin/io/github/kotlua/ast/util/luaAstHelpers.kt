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

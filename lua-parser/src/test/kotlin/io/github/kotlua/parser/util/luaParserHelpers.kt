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
package io.github.kotlua.parser.util

import io.github.kotlua.LuaToStringGenerator
import io.github.kotlua.ast.LuaBlock
import io.github.kotlua.ast.LuaExpression
import io.github.kotlua.ast.LuaStatement
import io.github.kotlua.ast.scope.LuaRootScope
import io.github.kotlua.parser.LuaAstMapper
import org.junit.jupiter.api.Assertions.assertEquals

internal fun parseWithScope(code: String): Pair<List<LuaStatement>, LuaRootScope> {
    val rootScope = LuaRootScope()
    val statements = LuaAstMapper(rootScope).mapCode(code)
    return statements to rootScope
}

internal fun parseSingleExpression(code: String): LuaExpression {
    val (statements, _) = parseWithScope(code)
    assertEquals(1, statements.size, "Expected single Return statement for expression '$code'")
    val ret = statements.single() as LuaStatement.Return
    return ret.values.single()
}

internal fun roundTrip(code: String): String {
    val (statements, scope) = parseWithScope(code)
    return LuaToStringGenerator.generate(LuaBlock(statements, scope))
}

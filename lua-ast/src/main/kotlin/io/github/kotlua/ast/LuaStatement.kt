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

sealed interface LuaStatement : LuaNode {
    data class LocalVarDeclaration(
        val names: List<LuaName>,
        val initializers: List<LuaExpression>,
        val attributes: List<LuaVarAttribute?> = emptyList(),
        val defaultAttribute: LuaVarAttribute? = null,
    ) : LuaStatement {
        init {
            require(names.isNotEmpty())
            require(attributes.isEmpty() || attributes.size == names.size)
        }
    }

    data class GlobalVarDeclaration(
        val names: List<LuaName>,
        val initializers: List<LuaExpression> = emptyList(),
        val attributes: List<LuaVarAttribute?> = emptyList(),
        val defaultAttribute: LuaVarAttribute? = null,
    ) : LuaStatement {
        init {
            require(names.isNotEmpty())
            require(attributes.isEmpty() || attributes.size == names.size)
        }
    }

    data class GlobalFunctionDeclaration(
        val name: LuaName,
        val function: LuaExpression.AnonymousFunction,
    ) : LuaStatement

    data class GlobalWildcard(
        val attribute: LuaVarAttribute? = null,
    ) : LuaStatement

    data object Empty : LuaStatement

    data class NumericFor(
        val variable: LuaName,
        val start: LuaExpression,
        val limit: LuaExpression,
        val step: LuaExpression? = null,
        val body: LuaBlock,
    ) : LuaStatement

    data class GenericFor(
        val variables: List<LuaName>,
        val iterators: List<LuaExpression>,
        val body: LuaBlock,
    ) : LuaStatement {
        init {
            require(variables.isNotEmpty())
        }
    }

    data class FunctionDeclaration(
        val target: LuaLValue,
        val methodName: String? = null,
        val function: LuaExpression.AnonymousFunction,
    ) : LuaStatement

    data class LocalFunctionDeclaration(
        val name: LuaName,
        val function: LuaExpression.AnonymousFunction,
    ) : LuaStatement

    data class Assignment(
        val targets: List<LuaLValue>,
        val values: List<LuaExpression>,
    ) : LuaStatement

    data class If(
        val condition: LuaExpression,
        val thenBlock: LuaBlock,
        val elseIfs: List<ElseIf> = emptyList(),
        val elseBlock: LuaBlock? = null,
    ) : LuaStatement {
        data class ElseIf(
            val condition: LuaExpression,
            val block: LuaBlock,
        )
    }

    data class While(
        val condition: LuaExpression,
        val body: LuaBlock,
    ) : LuaStatement

    data class RepeatUntil(
        val body: LuaBlock,
        val condition: LuaExpression,
    ) : LuaStatement

    data object Break : LuaStatement

    data object Continue : LuaStatement

    data class Label(
        val name: LuaName,
    ) : LuaStatement

    data class Goto(
        val target: LuaName,
    ) : LuaStatement

    data class Return(
        val values: List<LuaExpression> = emptyList(),
    ) : LuaStatement
}

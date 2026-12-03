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

import io.github.kotlua.parser.util.roundTrip
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LuaParserRoundTripTests {
    @Test
    fun `parsed AST prints to valid Lua 5_1 and reparses identically`() {
        val source =
            """
            local function fib(n)
                if n <= 1 then
                    return n
                else
                    return fib(n - 1) + fib(n - 2)
                end
            end
            local result = fib(10)
            ;(function(x)
                print(x)
            end)(result)
            repeat
                result = result - 1
            until result == 0
            """.trimIndent()

        val firstPass = roundTrip(source)
        val secondPass = roundTrip(firstPass)

        assertEquals(firstPass, secondPass)
    }

    @Test
    fun `parsed AST prints and reparses Lua 5_4, 5_5, and Luau constructs identically`() {
        val source =
            """
            local <const> mask = 255
            local x = ~mask & 15 | 2 << 1
            local y = 7 // 2
            local function f(a, ...args)
                for i = 1, 10 do
                    if i == 3 then
                        continue
                    end
                    if i == 5 then
                        goto done
                    end
                end
                ::done::
                return x, y
            end
            global <const> *
            global function entry()
                return f(1, 2, 3)
            end
            """.trimIndent()

        val firstPass = roundTrip(source)
        val secondPass = roundTrip(firstPass)

        assertEquals(firstPass, secondPass)
    }
}

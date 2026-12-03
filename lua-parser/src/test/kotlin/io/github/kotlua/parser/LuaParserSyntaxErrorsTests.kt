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

import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class LuaParserSyntaxErrorsTests {
    @Test
    fun `throws IllegalStateException on unclosed block or string`() {
        assertThrows(IllegalStateException::class.java) {
            LuaAstMapper().mapCode("if true then return 1")
        }

        assertThrows(IllegalStateException::class.java) {
            LuaAstMapper().mapCode("local s = 'unclosed")
        }

        assertThrows(IllegalStateException::class.java) {
            LuaAstMapper().mapCode("local s = [[unclosed long string")
        }
    }

    @Test
    fun `throws IllegalStateException on invalid assignments`() {
        assertThrows(IllegalStateException::class.java) {
            LuaAstMapper().mapCode("123 = 456")
        }
    }

    @Test
    fun `throws IllegalStateException on unknown variable attribute or invalid escape sequence`() {
        assertThrows(IllegalStateException::class.java) {
            LuaAstMapper().mapCode("local x <unknown> = 1")
        }

        assertThrows(IllegalStateException::class.java) {
            LuaAstMapper().mapCode("local s = '\\x1'")
        }

        assertThrows(IllegalArgumentException::class.java) {
            LuaAstMapper().mapCode("local s = '\\u{110000}'")
        }
    }
}

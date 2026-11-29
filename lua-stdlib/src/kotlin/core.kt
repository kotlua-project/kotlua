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
package kotlin.lua

/**
 * Embeds raw Lua code directly at the call site.
 *
 * [code] must be a compile-time constant string literal; it is parsed into Lua AST
 * during compilation (so syntax errors in [code] are reported at compile time).
 *
 * Can be used either as a statement or as an expression returning `dynamic`.
 * Identifiers matching in-scope Kotlin variables or parameters are bound to their
 * generated Lua names.
 *
 * ```kotlin
 * fun addAndLog(a: Int, b: Int): Int {
 *     val sum: Int = lua("a + b")
 *     lua("print('sum =', sum)")
 *     return sum
 * }
 * ```
 */
external fun lua(code: String): dynamic

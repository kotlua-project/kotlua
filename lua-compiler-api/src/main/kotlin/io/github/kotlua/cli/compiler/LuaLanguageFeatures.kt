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
package io.github.kotlua.cli.compiler

import java.io.Serializable

enum class LuaBitwiseMode(
    val cliName: String,
) : Serializable {
    POLYFILL("polyfill"),
    BIT_LIB("bit"),
    BIT32_LIB("bit32"),
    NATIVE_64("native64"),
    ;

    companion object {
        val acceptableArguments by lazy {
            entries.mapTo(hashSetOf(), LuaBitwiseMode::cliName)
        }

        fun fromCliNameOrNull(value: String?): LuaBitwiseMode? =
            when (value?.trim()?.lowercase()) {
                "polyfill" -> POLYFILL
                "bit", "bit_lib" -> BIT_LIB
                "bit32", "bit32_lib" -> BIT32_LIB
                "native", "native64" -> NATIVE_64
                else -> null
            }
    }
}

enum class LuaInteger64Mode(
    val cliName: String,
) : Serializable {
    EMULATED_DOUBLE("emulated"),
    NATIVE_INT64("native"),
    ;

    companion object {
        val acceptableArguments by lazy {
            entries.mapTo(hashSetOf(), LuaInteger64Mode::cliName)
        }

        fun fromCliNameOrNull(value: String?): LuaInteger64Mode? =
            when (value?.trim()?.lowercase()) {
                "emulated", "double" -> EMULATED_DOUBLE
                "native", "int64", "native_int64" -> NATIVE_INT64
                else -> null
            }
    }
}

enum class LuaProfile(
    val cliName: String,
    val features: LuaLanguageFeatures,
) : Serializable {
    LUA_51("5.1", LuaLanguageFeatures.LUA_51),
    LUA_52("5.2", LuaLanguageFeatures.LUA_52),
    LUA_53("5.3", LuaLanguageFeatures.LUA_53),
    LUA_54("5.4", LuaLanguageFeatures.LUA_54),
    LUAJIT("luajit", LuaLanguageFeatures.LUAJIT),
    LUAU("luau", LuaLanguageFeatures.LUAU),
    ;

    companion object {
        val DEFAULT: LuaProfile = LUA_51

        val acceptableArguments by lazy {
            entries.mapTo(hashSetOf(), LuaProfile::cliName)
        }

        fun fromCliNameOrNull(value: String?): LuaProfile? =
            when (value?.trim()?.lowercase()) {
                LUA_51.cliName, "51", "lua51", "lua5.1" -> LUA_51
                LUA_52.cliName, "52", "lua52", "lua5.2" -> LUA_52
                LUA_53.cliName, "53", "lua53", "lua5.3" -> LUA_53
                LUA_54.cliName, "54", "lua54", "lua5.4" -> LUA_54
                LUAJIT.cliName, "jit" -> LUAJIT
                LUAU.cliName -> LUAU
                else -> null
            }
    }
}

data class LuaLanguageFeatures(
    val bitwiseMode: LuaBitwiseMode = LuaBitwiseMode.POLYFILL,
    val integer64Mode: LuaInteger64Mode = LuaInteger64Mode.EMULATED_DOUBLE,
    val hasFloorDivision: Boolean = false,
    val hasContinue: Boolean = false,
    val hasGoto: Boolean = false,
    val maxLocalVars: Int = 200,
    val maxUpvalues: Int = 60,
    val deduplicatesNegativeZero: Boolean = true,
) : Serializable {
    init {
        require(maxLocalVars > 0) { "maxLocalVars must be positive, got $maxLocalVars" }
        require(maxUpvalues > 0) { "maxUpvalues must be positive, got $maxUpvalues" }
    }

    val hasNativeBitwiseOperators: Boolean
        get() = bitwiseMode == LuaBitwiseMode.NATIVE_64

    val hasNativeInt64: Boolean
        get() = integer64Mode == LuaInteger64Mode.NATIVE_INT64

    companion object {
        const val serialVersionUID: Long = 1L

        val LUA_51 =
            LuaLanguageFeatures(
                bitwiseMode = LuaBitwiseMode.POLYFILL,
                integer64Mode = LuaInteger64Mode.EMULATED_DOUBLE,
                hasFloorDivision = false,
                hasContinue = false,
                hasGoto = false,
                maxLocalVars = 200,
                maxUpvalues = 60,
                deduplicatesNegativeZero = true,
            )

        val LUA_52 =
            LuaLanguageFeatures(
                bitwiseMode = LuaBitwiseMode.BIT32_LIB,
                integer64Mode = LuaInteger64Mode.EMULATED_DOUBLE,
                hasFloorDivision = false,
                hasContinue = false,
                hasGoto = true,
                maxLocalVars = 200,
                maxUpvalues = 255,
                deduplicatesNegativeZero = true,
            )

        val LUA_53 =
            LuaLanguageFeatures(
                bitwiseMode = LuaBitwiseMode.NATIVE_64,
                integer64Mode = LuaInteger64Mode.NATIVE_INT64,
                hasFloorDivision = true,
                hasContinue = false,
                hasGoto = true,
                maxLocalVars = 200,
                maxUpvalues = 255,
                deduplicatesNegativeZero = true,
            )

        val LUA_54 =
            LuaLanguageFeatures(
                bitwiseMode = LuaBitwiseMode.NATIVE_64,
                integer64Mode = LuaInteger64Mode.NATIVE_INT64,
                hasFloorDivision = true,
                hasContinue = false,
                hasGoto = true,
                maxLocalVars = 200,
                maxUpvalues = 255,
                deduplicatesNegativeZero = true,
            )

        val LUAJIT =
            LuaLanguageFeatures(
                bitwiseMode = LuaBitwiseMode.BIT_LIB,
                integer64Mode = LuaInteger64Mode.EMULATED_DOUBLE,
                hasFloorDivision = false,
                hasContinue = false,
                hasGoto = true,
                maxLocalVars = 200,
                maxUpvalues = 60,
                deduplicatesNegativeZero = false,
            )

        val LUAU =
            LuaLanguageFeatures(
                bitwiseMode = LuaBitwiseMode.BIT32_LIB,
                integer64Mode = LuaInteger64Mode.EMULATED_DOUBLE,
                hasFloorDivision = true,
                hasContinue = true,
                hasGoto = false,
                maxLocalVars = 200,
                maxUpvalues = 200,
                deduplicatesNegativeZero = false,
            )
    }
}

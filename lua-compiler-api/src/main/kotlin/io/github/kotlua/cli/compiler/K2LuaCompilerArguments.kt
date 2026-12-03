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

import org.jetbrains.kotlin.cli.common.arguments.Argument
import org.jetbrains.kotlin.cli.common.arguments.CommonCompilerArgumentsConfigurator
import org.jetbrains.kotlin.cli.common.arguments.CommonKlibBasedCompilerArguments
import org.jetbrains.kotlin.cli.common.arguments.cliArgument

class K2LuaCompilerArguments : CommonKlibBasedCompilerArguments() {
    @Argument(
        value = "-Xinclude",
        valueDescription = "<path>",
        description = "Path to the main KLib to be compiled into executable Lua.",
    )
    var includes: String? = null
        set(value) {
            checkFrozen()
            field = if (value.isNullOrEmpty()) null else value
        }

    @Argument(
        value = "-nopack",
        description = "Don't pack the library into a klib file.",
    )
    var nopack: Boolean = false
        set(value) {
            checkFrozen()
            field = value
        }

    @Argument(
        value = "-libraries",
        valueDescription = "<path>",
        description = "Paths to dependent KLibs separated by path separator.",
    )
    var libraries: String? = null
        set(value) {
            checkFrozen()
            field = if (value.isNullOrEmpty()) null else value
        }

    @Argument(
        value = "-ir-output-dir",
        valueDescription = "<directory>",
        description = "Destination directory for generated KLib or Lua files.",
    )
    var outputDir: String? = null
        set(value) {
            checkFrozen()
            field = if (value.isNullOrEmpty()) null else value
        }

    @Argument(
        value = "-ir-output-name",
        valueDescription = "<name>",
        description = "Base name of generated files (e.g. 'app.klib' or 'app.lua').",
    )
    var moduleName: String? = null
        set(value) {
            checkFrozen()
            field = if (value.isNullOrEmpty()) null else value
        }

    @Argument(
        value = "-main",
        valueDescription = "{call|noCall}",
        description = "Generate call to main() function upon execution.",
    )
    var main: String? = null
        set(value) {
            checkFrozen()
            field = if (value.isNullOrEmpty()) null else value
        }

    @Argument(
        value = "-Xlua-version",
        valueDescription = "{5.1|5.2|5.3|5.4|luajit|luau}",
        description = "Base Lua language/runtime profile for code generation.",
    )
    var luaVersion: String? = null
        set(value) {
            checkFrozen()
            field = if (value.isNullOrEmpty()) null else value
        }

    @Argument(
        value = "-Xlua-bitwise",
        valueDescription = "{polyfill|bit|bit32|native64}",
        description = "Override bitwise operations codegen mode.",
    )
    var luaBitwise: String? = null
        set(value) {
            checkFrozen()
            field = if (value.isNullOrEmpty()) null else value
        }

    @Argument(
        value = "-Xlua-int64",
        valueDescription = "{emulated|native}",
        description = "Override 64-bit integer representation mode.",
    )
    var luaInt64: String? = null
        set(value) {
            checkFrozen()
            field = if (value.isNullOrEmpty()) null else value
        }

    @Argument(
        value = "-Xlua-floor-division",
        valueDescription = "{true|false}",
        description = "Override usage of Lua '//' floor division operator.",
    )
    var luaFloorDivision: String? = null
        set(value) {
            checkFrozen()
            field = if (value.isNullOrEmpty()) null else value
        }

    @Argument(
        value = "-Xlua-continue",
        valueDescription = "{true|false}",
        description = "Override usage of native Lua 'continue' statement (e.g. Luau).",
    )
    var luaContinue: String? = null
        set(value) {
            checkFrozen()
            field = if (value.isNullOrEmpty()) null else value
        }

    @Argument(
        value = "-Xlua-goto",
        valueDescription = "{true|false}",
        description = "Override usage of Lua 'goto' statements and labels.",
    )
    var luaGoto: String? = null
        set(value) {
            checkFrozen()
            field = if (value.isNullOrEmpty()) null else value
        }

    @Argument(
        value = "-Xlua-max-locals",
        valueDescription = "<count>",
        description = "Override VM local variable limit per function/chunk.",
    )
    var luaMaxLocals: String? = null
        set(value) {
            checkFrozen()
            field = if (value.isNullOrEmpty()) null else value
        }

    @Argument(
        value = "-Xlua-max-upvalues",
        valueDescription = "<count>",
        description = "Override VM upvalue limit per closure.",
    )
    var luaMaxUpvalues: String? = null
        set(value) {
            checkFrozen()
            field = if (value.isNullOrEmpty()) null else value
        }

    @Argument(
        value = "-Xlua-dedup-negative-zero",
        valueDescription = "{true|false}",
        description = "Whether the target Lua compiler deduplicates 0.0 and -0.0 in constant pool.",
    )
    var luaDedupNegativeZero: String? = null
        set(value) {
            checkFrozen()
            field = if (value.isNullOrEmpty()) null else value
        }

    @field:Transient
    override val configurator: CommonCompilerArgumentsConfigurator = K2LuaCompilerArgumentsConfigurator()
}

fun K2LuaCompilerArguments.resolveLuaLanguageFeatures(
    reportError: (String) -> Unit = { throw IllegalArgumentException(it) },
): LuaLanguageFeatures? {
    var hasErrors = false
    val onError: (String) -> Unit = { message ->
        hasErrors = true
        reportError(message)
    }

    val baseProfile =
        if (luaVersion == null) {
            LuaProfile.DEFAULT
        } else {
            LuaProfile.fromCliNameOrNull(luaVersion) ?: run {
                onError(
                    "Unknown ${K2LuaCompilerArguments::luaVersion.cliArgument}='$luaVersion'. " +
                        "Expected one of: ${LuaProfile.acceptableArguments.joinToString(", ")}.",
                )
                LuaProfile.DEFAULT
            }
        }
    val base = baseProfile.features

    val bitwiseMode =
        luaBitwise?.let { raw ->
            LuaBitwiseMode.fromCliNameOrNull(raw) ?: run {
                onError(
                    "Unknown ${K2LuaCompilerArguments::luaBitwise.cliArgument}='$raw'. " +
                        "Expected one of: ${LuaBitwiseMode.acceptableArguments.joinToString(", ")}.",
                )
                null
            }
        } ?: base.bitwiseMode

    val integer64Mode =
        luaInt64?.let { raw ->
            LuaInteger64Mode.fromCliNameOrNull(raw) ?: run {
                onError(
                    "Unknown ${K2LuaCompilerArguments::luaInt64.cliArgument}='$raw'. " +
                        "Expected one of: ${LuaInteger64Mode.acceptableArguments.joinToString(", ")}.",
                )
                null
            }
        } ?: base.integer64Mode

    val hasFloorDivision =
        parseBooleanFlag(K2LuaCompilerArguments::luaFloorDivision.cliArgument, luaFloorDivision, onError)
            ?: base.hasFloorDivision
    val hasContinue =
        parseBooleanFlag(K2LuaCompilerArguments::luaContinue.cliArgument, luaContinue, onError)
            ?: base.hasContinue
    val hasGoto =
        parseBooleanFlag(K2LuaCompilerArguments::luaGoto.cliArgument, luaGoto, onError)
            ?: base.hasGoto
    val maxLocalVars =
        parsePositiveIntFlag(K2LuaCompilerArguments::luaMaxLocals.cliArgument, luaMaxLocals, onError)
            ?: base.maxLocalVars
    val maxUpvalues =
        parsePositiveIntFlag(K2LuaCompilerArguments::luaMaxUpvalues.cliArgument, luaMaxUpvalues, onError)
            ?: base.maxUpvalues
    val deduplicatesNegativeZero =
        parseBooleanFlag(K2LuaCompilerArguments::luaDedupNegativeZero.cliArgument, luaDedupNegativeZero, onError)
            ?: base.deduplicatesNegativeZero

    if (hasErrors) return null

    return base.copy(
        bitwiseMode = bitwiseMode,
        integer64Mode = integer64Mode,
        hasFloorDivision = hasFloorDivision,
        hasContinue = hasContinue,
        hasGoto = hasGoto,
        maxLocalVars = maxLocalVars,
        maxUpvalues = maxUpvalues,
        deduplicatesNegativeZero = deduplicatesNegativeZero,
    )
}

private fun parseBooleanFlag(
    flagName: String,
    raw: String?,
    reportError: (String) -> Unit,
): Boolean? {
    if (raw == null) return null
    val value = raw.trim().lowercase().toBooleanStrictOrNull()
    if (value == null) {
        reportError("Invalid value '$raw' for $flagName. Expected 'true' or 'false'.")
        return null
    }
    return value
}

private fun parsePositiveIntFlag(
    flagName: String,
    raw: String?,
    reportError: (String) -> Unit,
): Int? {
    if (raw == null) return null
    val parsed = raw.trim().toIntOrNull()
    if (parsed == null || parsed <= 0) {
        reportError("Invalid value '$raw' for $flagName. Expected a positive integer.")
        return null
    }
    return parsed
}

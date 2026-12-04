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
import java.io.StringReader
import java.util.Properties
import io.github.kotlua.publishKotluaJvmLibrary

plugins {
    alias(libs.plugins.kotlua.kotlin)
    alias(libs.plugins.kotlua.publishing)
}

kotlin {
    compilerOptions {
        optIn.add("org.jetbrains.kotlin.ir.symbols.UnsafeDuringIrConstructionAPI")
    }
}

dependencies {
    implementation(projects.luaAst)
    implementation(projects.luaParser)
    implementation(projects.luaCompilerApi)
    implementation(libs.kotlin.compiler.embeddable)

    testImplementation(libs.luaj.jse)
}

publishKotluaJvmLibrary(
    artifactId = "kotlua-compiler",
    description = "Kotlin to Lua compiler",
)

val stdlibKlibFile =
    rootProject.layout.projectDirectory.file("lua-stdlib/build/lua/classes/kotlin-stdlib-lua.klib")
val stdlibKlibPath = stdlibKlibFile.asFile.absolutePath
val localPropertiesFile = rootProject.layout.projectDirectory.file("local.properties")

val localProps: Map<String, String> =
    providers
        .fileContents(localPropertiesFile)
        .asText
        .map { content ->
            Properties()
                .apply { load(StringReader(content)) }
                .entries
                .associate { (k, v) -> k.toString() to v.toString().trim() }
        }.orNull
        .orEmpty()

fun resolveTestProperty(name: String): String? =
    providers.gradleProperty(name).orNull?.trim()?.takeIf { it.isNotEmpty() }
        ?: localProps[name]?.takeIf { it.isNotEmpty() }

val lua51Executable = resolveTestProperty("kotlua.test.lua51Executable") ?: resolveTestProperty("kotlua.test.luaExecutable")
val lua52Executable = resolveTestProperty("kotlua.test.lua52Executable")
val luajitExecutable = resolveTestProperty("kotlua.test.luajitExecutable")
val lua54Executable = resolveTestProperty("kotlua.test.lua54Executable")

fun Test.configureKotluaTest(
    luaVersion: String,
    executable: String?,
    bitwise: String? = null,
    int64: String? = null,
    floorDivision: Boolean? = null,
    hasContinue: Boolean? = null,
    hasGoto: Boolean? = null,
    dedupNegativeZero: Boolean? = null,
) {
    useJUnitPlatform()
    systemProperty("kotlua.test.stdlib", stdlibKlibPath)
    systemProperty("kotlua.test.luaVersion", luaVersion)

    if (executable != null) {
        systemProperty("kotlua.test.luaExecutable", executable)
    }
    bitwise?.let { systemProperty("kotlua.test.luaBitwise", it) }
    int64?.let { systemProperty("kotlua.test.luaInt64", it) }
    floorDivision?.let { systemProperty("kotlua.test.luaFloorDivision", it.toString()) }
    hasContinue?.let { systemProperty("kotlua.test.luaContinue", it.toString()) }
    hasGoto?.let { systemProperty("kotlua.test.luaGoto", it.toString()) }
    dedupNegativeZero?.let { systemProperty("kotlua.test.luaDedupNegativeZero", it.toString()) }
}

val testSourceSet = sourceSets.test.get()

fun registerLuaTestTask(
    name: String,
    luaVersion: String,
    executable: String?,
    requireExecutable: Boolean = true,
    bitwise: String? = null,
    int64: String? = null,
    floorDivision: Boolean? = null,
    hasContinue: Boolean? = null,
    hasGoto: Boolean? = null,
    dedupNegativeZero: Boolean? = null,
): TaskProvider<Test> =
    tasks.register<Test>(name) {
        group = LifecycleBasePlugin.VERIFICATION_GROUP
        description = "Runs Kotlua compiler tests targeting Lua '$luaVersion'."
        testClassesDirs = testSourceSet.output.classesDirs
        classpath = testSourceSet.runtimeClasspath

        if (requireExecutable) {
            onlyIf("Lua executable for '$luaVersion' is configured") { executable != null }
        }

        configureKotluaTest(
            luaVersion = luaVersion,
            executable = executable,
            bitwise = bitwise,
            int64 = int64,
            floorDivision = floorDivision,
            hasContinue = hasContinue,
            hasGoto = hasGoto,
            dedupNegativeZero = dedupNegativeZero,
        )
    }

tasks.test {
    configureKotluaTest(
        luaVersion = resolveTestProperty("kotlua.test.luaVersion") ?: "5.1",
        executable = lua51Executable,
        bitwise = resolveTestProperty("kotlua.test.luaBitwise"),
        int64 = resolveTestProperty("kotlua.test.luaInt64"),
        floorDivision = resolveTestProperty("kotlua.test.luaFloorDivision")?.toBooleanStrictOrNull(),
        hasContinue = resolveTestProperty("kotlua.test.luaContinue")?.toBooleanStrictOrNull(),
        hasGoto = resolveTestProperty("kotlua.test.luaGoto")?.toBooleanStrictOrNull(),
        dedupNegativeZero = resolveTestProperty("kotlua.test.luaDedupNegativeZero")?.toBooleanStrictOrNull(),
    )
}

val testLua51 =
    registerLuaTestTask(
        name = "testLua51",
        luaVersion = "5.1",
        executable = lua51Executable,
        requireExecutable = false,
    )

val testLua52 =
    registerLuaTestTask(
        name = "testLua52",
        luaVersion = "5.2",
        executable = lua52Executable,
    )

val testLuaJit =
    registerLuaTestTask(
        name = "testLuaJit",
        luaVersion = "luajit",
        executable = luajitExecutable,
    )

val testLua54 =
    registerLuaTestTask(
        name = "testLua54",
        luaVersion = "5.4",
        executable = lua54Executable,
    )

tasks.register("testAllLua") {
    group = LifecycleBasePlugin.VERIFICATION_GROUP
    description = "Runs tests across all configured Lua runtimes."
    dependsOn(testLua51, testLua52, testLuaJit, testLua54)
}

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
package io.github.kotlua.gradle.model

import java.io.File

object LuaExecutableResolver {
    const val DEFAULT_ENTRY_FILE_NAME = "main.lua"
    const val GRADLE_LINK_TASK_NAME = "kotlinLuaIrLink"

    private val pathNames = listOf("lua5.1", "lua51", "luajit", "lua")

    val osBinaryDirectoryName = OperatingSystem.subDirectory

    fun findDirectoriesInPath(path: String = System.getenv("PATH").orEmpty()): Sequence<File> =
        path
            .split(File.pathSeparator)
            .asSequence()
            .map { it.trim().trim('"') }
            .filter { it.isNotBlank() }
            .map { File(it) }
            .filter { it.isDirectory }

    fun defaultOutputPathOf(projectPath: String): String = "$projectPath/build/lua/generated"

    fun findLuaExecutable(
        projectPath: String,
        rootPath: String,
    ): String? =
        findLuaExecutable(
            binaryDirectories =
                sequenceOf(
                    File(projectPath, "binaries"),
                    File(rootPath, "binaries"),
                ),
        )

    fun findLuaExecutable(binaryDirectories: Sequence<File>): String? {
        for (baseDir in binaryDirectories) {
            if (!baseDir.isDirectory) continue
            for (dir in listOf(baseDir.resolve(OperatingSystem.subDirectory), baseDir)) {
                findLuaInBinaryDir(dir)?.let {
                    return it.absolutePath
                }
            }
        }

        return findDirectoriesInPath()
            .flatMap { dir ->
                pathNames.flatMap { name ->
                    OperatingSystem.executableExtensions.map { ext ->
                        File(dir, "$name$ext")
                    }
                }
            }.firstOrNull { it.isFile && (OperatingSystem.isWindows || it.canExecute()) }
            ?.absolutePath
    }

    fun findLuaInBinaryDir(dir: File): File? {
        if (!dir.isDirectory) return null
        val files = dir.listFiles()?.filter { it.isFile } ?: return null

        return files
            .mapNotNull { file ->
                val candidateName =
                    if (OperatingSystem.isWindows) {
                        stripWindowsExtension(file.name) ?: return@mapNotNull null
                    } else {
                        if (!file.canExecute()) return@mapNotNull null
                        file.name
                    }
                val priority = luaExecutablePriority(candidateName) ?: return@mapNotNull null
                file to priority
            }.sortedWith(compareBy({ it.second }, { it.first.name }))
            .firstOrNull()
            ?.first
    }

    private fun stripWindowsExtension(fileName: String): String? {
        val lower = fileName.lowercase()
        val ext = OperatingSystem.WINDOWS_EXECUTABLE_EXTENSIONS.firstOrNull { lower.endsWith(it) } ?: return null
        return fileName.dropLast(ext.length)
    }

    private fun luaExecutablePriority(baseName: String): Int? =
        when (val lower = baseName.lowercase()) {
            "lua5.1" -> {
                0
            }

            "lua51" -> {
                1
            }

            "luajit" -> {
                2
            }

            "lua" -> {
                3
            }

            else -> {
                if (lower.startsWith("luajit-") &&
                    !lower.endsWith(".so") &&
                    !lower.contains(".so.") &&
                    !lower.endsWith(".dylib") &&
                    !lower.endsWith(".lua")
                ) {
                    2
                } else {
                    null
                }
            }
        }
}

private object OperatingSystem {
    val WINDOWS_EXECUTABLE_EXTENSIONS = listOf(".exe", ".bat", ".cmd")

    enum class Type {
        Windows,
        Mac,
        Linux,
    }

    val type: Type =
        run {
            val osName = System.getProperty("os.name").lowercase()
            when {
                osName.startsWith("windows") -> Type.Windows
                osName.startsWith("mac") -> Type.Mac
                else -> Type.Linux
            }
        }

    val subDirectory = type.subDirectory
    val isWindows = type.isWindows

    val executableExtensions =
        if (isWindows) {
            WINDOWS_EXECUTABLE_EXTENSIONS
        } else {
            listOf("")
        }
}

private val OperatingSystem.Type.subDirectory: String
    get() {
        return when (this) {
            OperatingSystem.Type.Windows -> "windows"
            OperatingSystem.Type.Mac -> "macos"
            OperatingSystem.Type.Linux -> "linux"
        }
    }

private val OperatingSystem.Type.isWindows: Boolean
    get() = this == OperatingSystem.Type.Windows

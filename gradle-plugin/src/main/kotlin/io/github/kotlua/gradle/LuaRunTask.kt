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
package io.github.kotlua.gradle

import io.github.kotlua.gradle.model.LuaExecutableResolver
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.UntrackedTask
import org.gradle.api.tasks.options.Option
import org.gradle.process.ExecOperations
import java.io.File
import javax.inject.Inject

@UntrackedTask(because = "Executes a Lua script with side effects and interactive stdin")
abstract class LuaRunTask
    @Inject
    constructor(
        private val execOperations: ExecOperations,
    ) : DefaultTask() {
        @get:InputDirectory
        @get:PathSensitive(PathSensitivity.RELATIVE)
        abstract val outputDir: DirectoryProperty

        @get:Input
        @get:Option(option = "entry", description = "Lua entry file relative to outputDir")
        abstract val entryFile: Property<String>

        @get:Input
        abstract val programArgs: ListProperty<String>

        @get:Input
        @get:Optional
        @get:Option(option = "args", description = "Additional command-line arguments passed to the Lua script")
        abstract val commandLineArgs: Property<String>

        @get:Internal
        abstract val binariesDirectories: ConfigurableFileCollection

        init {
            entryFile.convention(LuaExecutableResolver.DEFAULT_ENTRY_FILE_NAME)
            programArgs.convention(emptyList())
        }

        @TaskAction
        fun run() {
            val dir = outputDir.get().asFile
            val requestedEntry = entryFile.get()
            val scriptFile = dir.resolve(requestedEntry)

            val dirPath = dir.canonicalFile.toPath()
            val scriptPath = scriptFile.canonicalFile.toPath()
            if (!scriptPath.startsWith(dirPath)) {
                throw GradleException(
                    "Lua entry file '$requestedEntry' must resolve inside ${dir.absolutePath}.",
                )
            }

            if (!scriptFile.isFile) {
                val available =
                    dir
                        .walkTopDown()
                        .filter { it.isFile && it.extension.equals("lua", ignoreCase = true) }
                        .map { it.toRelativeString(dir).replace(File.separatorChar, '/') }
                        .sorted()
                        .toList()
                        .ifEmpty { listOf("<none>") }
                        .joinToString(", ")

                throw GradleException(
                    "Lua entry file '$requestedEntry' not found in ${dir.absolutePath}. " +
                        "Available .lua files: $available",
                )
            }

            val executable = findLuaExecutable()
            val cliArgs = programArgs.get() + splitArgs(commandLineArgs.orNull)

            execOperations.exec {
                workingDir = dir
                this.executable = executable
                standardInput = System.`in`
                args(listOf(requestedEntry) + cliArgs)
            }
        }

        private fun findLuaExecutable(): String {
            val searchedBinaryDirs = binariesDirectories.files.distinct()

            val executable = LuaExecutableResolver.findLuaExecutable(searchedBinaryDirs.asSequence())
            if (executable != null) {
                return executable
            }

            val dirsText = searchedBinaryDirs.joinToString(", ") { it.absolutePath }
            throw GradleException(
                buildString {
                    appendLine("Lua interpreter not found.")
                    appendLine("Checked:")
                    appendLine("  - Project binaries directories: $dirsText")
                    appendLine("  - System PATH")
                    append(
                        "Install Lua 5.1 / LuaJIT on PATH or place the binary into 'binaries/' (or 'binaries/${LuaExecutableResolver.osBinaryDirectoryName}/') in your project.",
                    )
                },
            )
        }
    }

private fun splitArgs(raw: String?): List<String> {
    if (raw.isNullOrBlank()) return emptyList()
    val result = mutableListOf<String>()
    val current = StringBuilder()
    var quote: Char? = null
    var hasToken = false
    var i = 0

    while (i < raw.length) {
        val ch = raw[i]
        when {
            ch == '\\' && i + 1 < raw.length -> {
                val next = raw[i + 1]
                if (next == '"' || next == '\'' || next == '\\') {
                    current.append(next)
                    hasToken = true
                    i += 2
                    continue
                } else {
                    current.append(ch)
                    hasToken = true
                }
            }

            quote != null -> {
                if (ch == quote) {
                    quote = null
                } else {
                    current.append(ch)
                }
                hasToken = true
            }

            ch == '"' || ch == '\'' -> {
                quote = ch
                hasToken = true
            }

            ch.isWhitespace() -> {
                if (hasToken) {
                    result.add(current.toString())
                    current.clear()
                    hasToken = false
                }
            }

            else -> {
                current.append(ch)
                hasToken = true
            }
        }
        i++
    }

    if (quote != null) {
        throw GradleException("Unclosed quote ($quote) in command-line arguments: $raw")
    }
    if (hasToken) {
        result.add(current.toString())
    }
    return result
}

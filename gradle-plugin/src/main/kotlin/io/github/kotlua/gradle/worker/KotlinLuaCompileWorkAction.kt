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
package io.github.kotlua.gradle.worker

import org.gradle.api.GradleException
import org.gradle.workers.WorkAction

abstract class KotlinLuaCompileWorkAction : WorkAction<KotlinLuaCompileWorkParameters> {
    override fun execute() {
        val args = parameters.compilerArgs.get().toTypedArray()

        val compilerClass = Class.forName("io.github.kotlua.cli.compiler.K2LuaCompiler")
        val compiler = compilerClass.getDeclaredConstructor().newInstance()
        val cliCompilerClass = Class.forName("org.jetbrains.kotlin.cli.common.CLICompiler")
        val doMainNoExit =
            cliCompilerClass.getMethod(
                "doMainNoExit",
                cliCompilerClass,
                Array<String>::class.java,
            )

        val exitCode = doMainNoExit.invoke(null, compiler, args)
        val code = exitCode.javaClass.getMethod("getCode").invoke(exitCode) as Int
        if (code != 0) {
            throw GradleException("Kotlua compilation failed with exit code: $code")
        }
    }
}

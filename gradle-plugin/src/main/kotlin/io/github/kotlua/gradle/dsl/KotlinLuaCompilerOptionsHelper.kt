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
package io.github.kotlua.gradle.dsl

import io.github.kotlua.cli.compiler.K2LuaCompilerArguments

internal object KotlinLuaCompilerOptionsHelper {
    internal fun fillCompilerArguments(
        from: KotlinLuaCompilerOptions,
        args: K2LuaCompilerArguments,
    ) {
        args.apiVersion = from.apiVersion.orNull?.version
        args.languageVersion = from.languageVersion.orNull?.version
        args.optIn = from.optIn.get().toTypedArray()
        args.progressiveMode = from.progressiveMode.get()
        args.allWarningsAsErrors = from.allWarningsAsErrors.get()
        args.extraWarnings = from.extraWarnings.get()
        args.suppressWarnings = from.suppressWarnings.get()
        args.verbose = from.verbose.get()
        args.freeArgs += from.freeCompilerArgs.get()
        args.nopack = from.nopack.get()
    }
}

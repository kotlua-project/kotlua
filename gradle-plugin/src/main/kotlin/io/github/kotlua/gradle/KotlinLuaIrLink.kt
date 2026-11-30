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

import io.github.kotlua.cli.compiler.K2LuaCompilerArguments
import io.github.kotlua.gradle.dsl.KotlinLuaCompilerOptionsDefault
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.FileCollection
import org.gradle.api.model.ObjectFactory
import org.gradle.api.provider.ProviderFactory
import org.gradle.api.tasks.IgnoreEmptyDirectories
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.SkipWhenEmpty
import org.gradle.kotlin.dsl.newInstance
import org.gradle.work.NormalizeLineEndings
import org.gradle.workers.WorkerExecutor
import org.jetbrains.kotlin.gradle.InternalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.plugin.KotlinCompilerArgumentsProducer.ContributeCompilerArgumentsContext
import javax.inject.Inject

@OptIn(InternalKotlinGradlePluginApi::class)
abstract class KotlinLuaIrLink
    @Inject
    constructor(
        objectFactory: ObjectFactory,
        workerExecutor: WorkerExecutor,
        providers: ProviderFactory,
    ) : Kotlin2LuaCompile(
            compilerOptions = objectFactory.newInstance<KotlinLuaCompilerOptionsDefault>(),
            objectFactory = objectFactory,
            workerExecutor = workerExecutor,
            providers = providers,
        ) {
        init {
            disallowSourceChanges()
        }

        @get:Internal
        override val sources: FileCollection = super.sources

        @get:SkipWhenEmpty
        @get:IgnoreEmptyDirectories
        @get:NormalizeLineEndings
        @get:InputDirectory
        @get:PathSensitive(PathSensitivity.RELATIVE)
        internal abstract val entryModule: DirectoryProperty

        override fun contributeAdditionalCompilerArguments(context: ContributeCompilerArgumentsContext<K2LuaCompilerArguments>) {
            context.primitive { args ->
                args.includes = entryModule.get().asFile.absolutePath
            }
        }
    }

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

import io.github.kotlua.gradle.model.DEFAULT_LUA_COMMON_SOURCE_SET_NAME
import io.github.kotlua.gradle.model.DEFAULT_LUA_MAIN_SOURCE_SET_NAME
import io.github.kotlua.gradle.model.KotluaGradleModel
import io.github.kotlua.gradle.model.impl.DefaultKotlinLanguageSettings
import io.github.kotlua.gradle.model.impl.DefaultKotluaCompilation
import io.github.kotlua.gradle.model.impl.DefaultKotluaGradleModel
import io.github.kotlua.gradle.model.impl.DefaultKotluaSourceSet
import org.gradle.api.Project
import org.gradle.api.file.SourceDirectorySet
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.api.tasks.SourceSet
import org.gradle.tooling.provider.model.ToolingModelBuilder
import java.io.File

class KotluaModelBuilder : ToolingModelBuilder {
    override fun canBuild(modelName: String): Boolean = modelName == KotluaGradleModel::class.java.name

    override fun buildAll(
        modelName: String,
        project: Project,
    ): Any {
        val javaExtension =
            project.extensions.findByType(JavaPluginExtension::class.java)
                ?: return emptyModel()

        val luaMain =
            javaExtension.sourceSets.findByName(DEFAULT_LUA_MAIN_SOURCE_SET_NAME)
                ?: return emptyModel()

        val compileTask =
            project.tasks.withType(Kotlin2LuaCompile::class.java).findByName("kotlinLuaCompile")
                ?: return emptyModel()

        val compilerOptions = compileTask.compilerOptions
        val userArgs = compilerOptions.freeCompilerArgs.getOrElse(emptyList())

        val languageSettings =
            DefaultKotlinLanguageSettings(
                languageVersion = compilerOptions.languageVersion.orNull?.version,
                apiVersion = compilerOptions.apiVersion.orNull?.version,
                isProgressiveMode = compilerOptions.progressiveMode.getOrElse(false),
                optInAnnotationsInUse = compilerOptions.optIn.getOrElse(emptyList()).toSet(),
                freeCompilerArgs = emptyArray(),
            )

        val commonMain = javaExtension.sourceSets.findByName(DEFAULT_LUA_COMMON_SOURCE_SET_NAME)
        val commonKotlinDirs = (commonMain?.extensions?.findByName("kotlin") as? SourceDirectorySet)?.srcDirs ?: emptySet()

        val commonSourceSetModel =
            DefaultKotluaSourceSet(
                name = DEFAULT_LUA_COMMON_SOURCE_SET_NAME,
                sourceDirs = commonKotlinDirs,
                resourceDirs = commonMain?.resources?.srcDirs ?: emptySet(),
                dependsOn = emptySet(),
                isTest = false,
                languageSettings = languageSettings,
            )

        val luaKotlinDirs = (luaMain.extensions.findByName("kotlin") as? SourceDirectorySet)?.srcDirs ?: emptySet()

        val luaSourceSetModel =
            DefaultKotluaSourceSet(
                name = DEFAULT_LUA_MAIN_SOURCE_SET_NAME,
                sourceDirs = luaKotlinDirs,
                resourceDirs = luaMain.resources.srcDirs,
                dependsOn = setOf(commonSourceSetModel.name),
                isTest = false,
                languageSettings = languageSettings,
            )

        val destinationDir =
            compileTask.destinationDirectory.orNull?.asFile
                ?: project.layout.buildDirectory
                    .dir("classes/kotlin/${luaSourceSetModel.name}")
                    .get()
                    .asFile

        return DefaultKotluaGradleModel(
            kotluaPluginVersion = KotluaBuildConfig.VERSION,
            sourceSetsByName =
                mapOf(
                    commonSourceSetModel.name to commonSourceSetModel,
                    luaSourceSetModel.name to luaSourceSetModel,
                ),
            compilationsBySourceSetName =
                mapOf(
                    luaSourceSetModel.name to
                        DefaultKotluaCompilation(
                            name = "main",
                            sourceSetName = luaSourceSetModel.name,
                            outputDir = destinationDir,
                            compilerArguments = userArgs,
                            compileClasspath = project.resolveKLibs(luaMain),
                        ),
                    commonSourceSetModel.name to
                        DefaultKotluaCompilation(
                            name = "main",
                            sourceSetName = commonSourceSetModel.name,
                            outputDir =
                                project.layout.buildDirectory
                                    .dir("classes/kotlin/${commonSourceSetModel.name}")
                                    .get()
                                    .asFile,
                            compilerArguments = userArgs,
                            compileClasspath = commonMain?.let { project.resolveKLibs(it) } ?: emptySet(),
                        ),
                ),
        )
    }

    private fun Project.resolveKLibs(sourceSet: SourceSet): Set<File> {
        val config =
            configurations.findByName(sourceSet.compileClasspathConfigurationName)
                ?: configurations.findByName("compileClasspath")

        return config
            ?.incoming
            ?.artifacts
            ?.artifactFiles
            ?.files
            ?.filter { it.extension == "klib" || it.isDirectory }
            ?.toSet() ?: emptySet()
    }

    private fun emptyModel(): KotluaGradleModel =
        DefaultKotluaGradleModel(
            kotluaPluginVersion = KotluaBuildConfig.VERSION,
            sourceSetsByName = emptyMap(),
            compilationsBySourceSetName = emptyMap(),
        )
}

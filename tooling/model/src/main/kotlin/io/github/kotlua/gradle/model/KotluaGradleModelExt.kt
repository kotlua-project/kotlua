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

const val DEFAULT_LUA_MAIN_SOURCE_SET_NAME = "luaMain"
const val DEFAULT_LUA_COMMON_SOURCE_SET_NAME = "commonMain"

val KotluaGradleModel.defaultMainSourceSet: KotluaSourceSet
    get() = requireNotNull(defaultMainSourceSetOrNull)

val KotluaGradleModel.defaultMainCompilation: KotluaCompilation
    get() = requireNotNull(defaultMainCompilationOrNull)

val KotluaGradleModel.defaultMainSourceSetOrNull: KotluaSourceSet?
    get() = sourceSetsByName[DEFAULT_LUA_MAIN_SOURCE_SET_NAME]

val KotluaGradleModel.defaultMainCompilationOrNull: KotluaCompilation?
    get() = compilationsBySourceSetName[DEFAULT_LUA_MAIN_SOURCE_SET_NAME]

val KotluaGradleModel.defaultCommonSourceSet: KotluaSourceSet
    get() = requireNotNull(defaultCommonSourceSetOrNull)

val KotluaGradleModel.defaultCommonCompilation: KotluaCompilation
    get() = requireNotNull(defaultCommonCompilationOrNull)

val KotluaGradleModel.defaultCommonSourceSetOrNull: KotluaSourceSet?
    get() = sourceSetsByName[DEFAULT_LUA_COMMON_SOURCE_SET_NAME]

val KotluaGradleModel.defaultCommonCompilationOrNull: KotluaCompilation?
    get() = compilationsBySourceSetName[DEFAULT_LUA_COMMON_SOURCE_SET_NAME]

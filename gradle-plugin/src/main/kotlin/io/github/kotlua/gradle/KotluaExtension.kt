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

import io.github.kotlua.gradle.dsl.KotlinLuaCompilerOptions
import io.github.kotlua.gradle.dsl.KotlinLuaCompilerOptionsDefault
import org.gradle.api.model.ObjectFactory
import org.gradle.api.provider.Property
import org.gradle.kotlin.dsl.newInstance
import org.gradle.kotlin.dsl.property
import org.jetbrains.kotlin.gradle.dsl.HasConfigurableKotlinCompilerOptions
import javax.inject.Inject

abstract class KotluaExtension
    @Inject
    constructor(
        objects: ObjectFactory,
    ) : HasConfigurableKotlinCompilerOptions<KotlinLuaCompilerOptions> {
        override val compilerOptions: KotlinLuaCompilerOptions = objects.newInstance<KotlinLuaCompilerOptionsDefault>()

        val multiPlatformEnabled: Property<Boolean> = objects.property<Boolean>().convention(false)
    }

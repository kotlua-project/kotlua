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

import org.gradle.api.model.ObjectFactory
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.kotlin.dsl.property
import org.jetbrains.kotlin.gradle.dsl.KotlinVersion
import javax.inject.Inject

internal abstract class KotlinLuaCompilerOptionsDefault
    @Inject
    constructor(
        objectFactory: ObjectFactory,
    ) : KotlinLuaCompilerOptions {
        override val apiVersion: Property<KotlinVersion> =
            objectFactory.property(KotlinVersion::class.java)

        override val languageVersion: Property<KotlinVersion> =
            objectFactory.property(KotlinVersion::class.java)

        override val optIn: ListProperty<String> =
            objectFactory.listProperty(String::class.java).convention(emptyList<String>())

        override val progressiveMode: Property<Boolean> =
            objectFactory.property(Boolean::class.java).convention(false)

        override val allWarningsAsErrors: Property<Boolean> =
            objectFactory.property(Boolean::class.java).convention(false)

        override val extraWarnings: Property<Boolean> =
            objectFactory.property(Boolean::class.java).convention(false)

        override val suppressWarnings: Property<Boolean> =
            objectFactory.property(Boolean::class.java).convention(false)

        override val verbose: Property<Boolean> =
            objectFactory.property(Boolean::class.java).convention(false)

        override val freeCompilerArgs: ListProperty<String> =
            objectFactory.listProperty(String::class.java).convention(emptyList<String>())

        override val moduleName: Property<String> =
            objectFactory.property<String>()

        override val nopack: Property<Boolean> =
            objectFactory.property(Boolean::class.java).convention(true)
    }

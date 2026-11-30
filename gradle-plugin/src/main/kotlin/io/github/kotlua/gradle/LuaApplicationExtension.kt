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
import org.gradle.api.model.ObjectFactory
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.kotlin.dsl.listProperty
import org.gradle.kotlin.dsl.property
import javax.inject.Inject

abstract class LuaApplicationExtension
    @Inject
    constructor(
        objects: ObjectFactory,
    ) {
        val entryFile: Property<String> = objects.property<String>().convention(LuaExecutableResolver.DEFAULT_ENTRY_FILE_NAME)
        val args: ListProperty<String> = objects.listProperty<String>().convention(emptyList())
    }

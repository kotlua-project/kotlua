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
package io.github.kotlua

import org.junit.jupiter.api.Test

class SuspendInlineSamBoxTest : AbstractKotluaTest() {
    @Test
    fun `inline crossinline suspend lambda with SAM conversion and labeled return`() {
        assertBoxOk(
            """
            import kotlin.coroutines.*

            val queue = ArrayList<Continuation<Int>>()

            suspend fun pauseAdd(delta: Int): Int {
                val base = suspendCoroutine<Int> { queue.add(it) }
                return base + delta
            }

            fun interface MiniCollector<in T> {
                suspend fun emit(value: T)
            }

            interface MiniFlow<out T> {
                suspend fun collect(collector: MiniCollector<T>)
            }

            inline fun <T> unsafeMiniFlow(
                crossinline block: suspend MiniCollector<T>.() -> Unit,
            ): MiniFlow<T> = object : MiniFlow<T> {
                override suspend fun collect(collector: MiniCollector<T>) {
                    collector.block()
                }
            }

            inline fun <T, R> MiniFlow<T>.unsafeTransform(
                crossinline transform: suspend MiniCollector<R>.(value: T) -> Unit,
            ): MiniFlow<R> = unsafeMiniFlow {
                collect { value ->
                    transform(value)
                }
            }

            inline fun <T> MiniFlow<T>.filterValues(
                crossinline predicate: suspend (T) -> Boolean,
            ): MiniFlow<T> = unsafeTransform { value ->
                if (predicate(value)) return@unsafeTransform emit(value)
            }

            inline fun <T, R> MiniFlow<T>.mapValues(
                crossinline transform: suspend (T) -> R,
            ): MiniFlow<R> = unsafeTransform { value ->
                return@unsafeTransform emit(transform(value))
            }

            fun sourceFlow(): MiniFlow<Int> = unsafeMiniFlow {
                for (i in 1..4) {
                    emit(i)
                }
            }

            fun box(): String {
                queue.clear()
                val collected = ArrayList<Int>()
                var out: Result<Unit>? = null

                suspend {
                    sourceFlow()
                        .filterValues { v ->
                            val x = pauseAdd(v)
                            x % 2 == 1
                        }
                        .mapValues { v ->
                            pauseAdd(v * 10)
                        }
                        .collect { v ->
                            collected.add(v)
                        }
                }.startCoroutine(object : Continuation<Unit> {
                    override val context: CoroutineContext get() = EmptyCoroutineContext
                    override fun resumeWith(result: Result<Unit>) {
                        out = result
                    }
                })

                // i=1: filter pause(0)->1 (odd) -> map pause(10)->10 -> emit(10)
                // i=2: filter pause(0)->2 (even) -> skip
                // i=3: filter pause(0)->3 (odd) -> map pause(30)->30 -> emit(30)
                // i=4: filter pause(0)->4 (even) -> skip
                val inputs = listOf(0, 0, 0, 0, 0, 0)
                for (inp in inputs) {
                    if (queue.isEmpty()) return "FAIL: queue empty at ${'$'}collected"
                    queue.removeAt(0).resume(inp)
                }
                if (queue.isNotEmpty()) return "FAIL: leftover continuations ${'$'}{queue.size}"
                out?.getOrThrow()

                val actual = collected.joinToString(",")
                if (actual != "10,30") return "FAIL: expected 10,30, got ${'$'}actual"
                return "OK"
            }
            """.trimIndent(),
        )
    }
}

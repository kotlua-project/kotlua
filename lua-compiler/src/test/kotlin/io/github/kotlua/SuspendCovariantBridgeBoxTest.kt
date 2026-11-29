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

class SuspendCovariantBridgeBoxTest : AbstractKotluaTest() {
    @Test
    fun `covariant generic interface suspend method overridden in private implementation class`() {
        assertBoxOk(
            """
            import kotlin.coroutines.*

            val queue = ArrayList<Continuation<Any?>>()

            suspend fun pauseAny(): Any? = suspendCoroutine { queue.add(it) }

            interface BaseHandle {
                suspend fun join()
            }

            interface ValueHandle<out T> : BaseHandle {
                suspend fun await(): T
            }

            open class HandleSupport : BaseHandle {
                override suspend fun join() {
                    pauseAny()
                }

                protected suspend fun awaitInternal(): Any? {
                    return pauseAny()
                }
            }

            abstract class AbstractHandle<T> : HandleSupport()

            private open class DeferredHandle<T> : AbstractHandle<T>(), ValueHandle<T> {
                @Suppress("UNCHECKED_CAST")
                override suspend fun await(): T = awaitInternal() as T
            }

            fun <T> createHandle(): ValueHandle<T> = DeferredHandle()

            interface Producer<out T> {
                suspend fun produce(): T
            }

            private class SimpleProducer<T>(private val value: T) : Producer<T> {
                override suspend fun produce(): T {
                    pauseAny()
                    return value
                }
            }

            fun <T> makeProducer(value: T): Producer<T> = SimpleProducer(value)

            fun box(): String {
                queue.clear()
                val h: ValueHandle<String> = createHandle()
                val p: Producer<Int> = makeProducer(32)

                var out: Result<String>? = null
                suspend {
                    val s = h.await()
                    val n = p.produce()
                    "${'$'}s:${'$'}n"
                }.startCoroutine(object : Continuation<String> {
                    override val context: CoroutineContext get() = EmptyCoroutineContext
                    override fun resumeWith(result: Result<String>) {
                        out = result
                    }
                })

                if (queue.size != 1) return "FAIL: expected 1st pause, got ${'$'}{queue.size}"
                queue.removeAt(0).resume("ok")

                if (queue.size != 1) return "FAIL: expected 2nd pause, got ${'$'}{queue.size}"
                queue.removeAt(0).resume(Unit)

                val value = out?.getOrThrow() ?: return "FAIL: no result"
                if (value != "ok:32") return "FAIL: expected ok:32, got ${'$'}value"
                return "OK"
            }
            """.trimIndent(),
        )
    }
}

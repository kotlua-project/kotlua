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

class SuspendThisCaptureBoxTest : AbstractKotluaTest() {
    private val harness =
        """
        import kotlin.coroutines.*

        val queue = ArrayList<Continuation<Any?>>()

        suspend fun pauseAny(): Any? = suspendCoroutine { queue.add(it) }

        fun runSuspended(block: suspend () -> String): String {
            queue.clear()
            var out: Result<String>? = null
            block.startCoroutine(object : Continuation<String> {
                override val context: CoroutineContext get() = EmptyCoroutineContext
                override fun resumeWith(result: Result<String>) {
                    out = result
                }
            })
            var steps = 0
            while (queue.isNotEmpty()) {
                steps++
                if (steps > 100) return "FAIL: infinite suspension loop"
                queue.removeAt(0).resume(Unit)
            }
            return out?.getOrThrow() ?: "FAIL: no result"
        }
        """.trimIndent()

    @Test
    fun `anonymous object field and captured local accessed inside nested suspend SAM lambda`() {
        assertBoxOk(
            """
            $harness

            fun interface SuspendCollector<in T> {
                suspend fun emit(value: T)
            }

            interface SimpleFlow<out T> {
                suspend fun collect(collector: SuspendCollector<T>)
            }

            fun <T> simpleFlow(block: suspend SuspendCollector<T>.() -> Unit): SimpleFlow<T> =
                object : SimpleFlow<T> {
                    override suspend fun collect(collector: SuspendCollector<T>) {
                        collector.block()
                    }
                }

            fun <T> SimpleFlow<T>.takeFirst(limit: Int): SimpleFlow<T> =
                object : SimpleFlow<T> {
                    private val savedLimit = limit

                    override suspend fun collect(collector: SuspendCollector<T>) {
                        var consumed = 0
                        this@takeFirst.collect { value ->
                            consumed++
                            if (consumed <= limit && consumed <= savedLimit) {
                                pauseAny()
                                collector.emit(value)
                            }
                        }
                    }
                }

            fun box(): String = runSuspended {
                val src = simpleFlow {
                    emit(10)
                    pauseAny()
                    emit(20)
                    emit(30)
                    emit(40)
                }
                val result = ArrayList<Int>()
                src.takeFirst(3).collect {
                    result.add(it)
                }
                if (result.toString() != "[10, 20, 30]") {
                    "FAIL: expected [10, 20, 30], got ${'$'}result"
                } else {
                    "OK"
                }
            }
            """.trimIndent(),
        )
    }

    @Test
    fun `nested suspend lambda captures outer class this and anonymous object this`() {
        assertBoxOk(
            """
            $harness

            interface StepRunner {
                suspend fun run(action: suspend (Int) -> Unit)
            }

            class Outer(private val multiplier: Int, private val tag: String) {
                fun makeRunner(offset: Int): StepRunner = object : StepRunner {
                    private val localOffset = offset

                    private fun formatItem(v: Int): String = "${'$'}tag:${'$'}{v * multiplier + localOffset}"

                    override suspend fun run(action: suspend (Int) -> Unit) {
                        val acc = ArrayList<String>()
                        val inner: suspend (Int) -> Unit = { x ->
                            pauseAny()
                            acc.add(formatItem(x))
                            action(x * this@Outer.multiplier + this.localOffset)
                        }
                        inner(2)
                        pauseAny()
                        inner(5)
                        if (acc.toString() != "[${'$'}tag:${'$'}{2 * multiplier + offset}, ${'$'}tag:${'$'}{5 * multiplier + offset}]") {
                            error("bad acc: ${'$'}acc")
                        }
                    }
                }
            }

            fun box(): String = runSuspended {
                val out = ArrayList<Int>()
                Outer(10, "k").makeRunner(3).run {
                    pauseAny()
                    out.add(it)
                }
                if (out.toString() != "[23, 53]") "FAIL: got ${'$'}out" else "OK"
            }
            """.trimIndent(),
        )
    }

    @Test
    fun `suspend lambda captures both dispatch receiver and extension receiver`() {
        assertBoxOk(
            """
            $harness

            class BoxedSource(val items: List<Int>)

            class Processor(private val prefix: String) {
                private val log = ArrayList<String>()

                suspend fun BoxedSource.processAll(transform: suspend (Int) -> Int): String {
                    suspend fun handleOne(v: Int) {
                        pauseAny()
                        val mapped = transform(v)
                        log.add("${'$'}prefix:${'$'}mapped:${'$'}{items.size}")
                    }

                    for (item in this.items) {
                        handleOne(item)
                    }
                    return log.joinToString(",")
                }
            }

            fun box(): String = runSuspended {
                val p = Processor("p")
                val src = BoxedSource(listOf(1, 2, 3))
                val res = with(p) {
                    src.processAll {
                        pauseAny()
                        it * 2
                    }
                }
                if (res != "p:2:3,p:4:3,p:6:3") "FAIL: got ${'$'}res" else "OK"
            }
            """.trimIndent(),
        )
    }

    @Test
    fun `inner class suspend method and nested suspend lambda capture both inner and outer this`() {
        assertBoxOk(
            """
            $harness

            class Outer(private val outerVal: Int) {
                private fun outerScale(x: Int): Int = x + outerVal

                inner class Inner(private val innerVal: Int) {
                    suspend fun execute(onStep: suspend (Int) -> Unit): Int {
                        var sum = 0
                        val step: suspend (Int) -> Unit = { x ->
                            pauseAny()
                            val v = outerScale(x) * innerVal
                            sum += v
                            onStep(v)
                        }
                        step(1)
                        pauseAny()
                        step(2)
                        return sum
                    }
                }
            }

            fun box(): String = runSuspended {
                val seen = ArrayList<Int>()
                val total = Outer(10).Inner(3).execute {
                    pauseAny()
                    seen.add(it)
                }
                // (1 + 10) * 3 = 33, (2 + 10) * 3 = 36 => sum = 69
                if (total != 69 || seen.toString() != "[33, 36]") {
                    "FAIL: total=${'$'}total, seen=${'$'}seen"
                } else {
                    "OK"
                }
            }
            """.trimIndent(),
        )
    }

    @Test
    fun `inline crossinline unsafeFlow and unsafeTransform with SAM collector and this capture`() {
        assertBoxOk(
            """
            $harness

            fun interface MyCollector<in T> {
                suspend fun emit(value: T)
            }

            interface MyFlow<out T> {
                suspend fun collect(collector: MyCollector<T>)
            }

            inline fun <T> myUnsafeFlow(crossinline block: suspend MyCollector<T>.() -> Unit): MyFlow<T> =
                object : MyFlow<T> {
                    override suspend fun collect(collector: MyCollector<T>) {
                        collector.block()
                    }
                }

            inline fun <T, R> MyFlow<T>.myTransform(
                crossinline transform: suspend MyCollector<R>.(T) -> Unit,
            ): MyFlow<R> = myUnsafeFlow {
                collect { value ->
                    transform(value)
                }
            }

            fun <T> MyFlow<T>.myFilter(predicate: suspend (T) -> Boolean): MyFlow<T> =
                myTransform { value ->
                    if (predicate(value)) emit(value)
                }

            fun <T, R> MyFlow<T>.myMap(mapper: suspend (T) -> R): MyFlow<R> =
                myTransform { value ->
                    emit(mapper(value))
                }

            class Pipeline(private val factor: Int) {
                suspend fun run(input: List<Int>): List<Int> {
                    val out = ArrayList<Int>()
                    val flow = myUnsafeFlow<Int> {
                        for (x in input) {
                            pauseAny()
                            emit(x)
                        }
                    }
                        .myFilter {
                            pauseAny()
                            it % 2 == 1
                        }
                        .myMap {
                            pauseAny()
                            it * factor
                        }
                    flow.collect { out.add(it) }
                    return out
                }
            }

            fun box(): String = runSuspended {
                val res = Pipeline(5).run(listOf(1, 2, 3, 4, 5))
                if (res.toString() != "[5, 15, 25]") "FAIL: got ${'$'}res" else "OK"
            }
            """.trimIndent(),
        )
    }

    @Test
    fun `three-level nested suspend lambdas capturing enclosing object this`() {
        assertBoxOk(
            """
            $harness

            class Builder(private val seed: Int) {
                fun build(): suspend () -> Int = {
                    val l1: suspend (Int) -> Int = { a ->
                        pauseAny()
                        val l2: suspend (Int) -> Int = { b ->
                            pauseAny()
                            seed + a + b
                        }
                        l2(a * 10)
                    }
                    l1(2) + l1(3)
                }
            }

            fun box(): String = runSuspended {
                val fn = Builder(100).build()
                val res = fn()
                // (100 + 2 + 20) + (100 + 3 + 30) = 122 + 133 = 255
                if (res != 255) "FAIL: expected 255, got ${'$'}res" else "OK"
            }
            """.trimIndent(),
        )
    }

    @Test
    fun `non-local return from let inside try-catch returns early`() {
        assertBoxOk(
            """
            class Handler {
                var handled = false
                fun handle() {
                    handled = true
                }
            }

            fun process(h: Handler?): String {
                try {
                    h?.let {
                        it.handle()
                        return "HANDLED"
                    }
                } catch (t: Throwable) {
                    return "CATCH"
                }
                return "FALLBACK"
            }

            fun box(): String {
                val h = Handler()
                val r1 = process(h)
                if (r1 != "HANDLED" || !h.handled) return "FAIL 1: r1=${'$'}r1, handled=${'$'}{h.handled}"
                val r2 = process(null)
                if (r2 != "FALLBACK") return "FAIL 2: r2=${'$'}r2"
                return "OK"
            }
            """.trimIndent(),
        )
    }
}

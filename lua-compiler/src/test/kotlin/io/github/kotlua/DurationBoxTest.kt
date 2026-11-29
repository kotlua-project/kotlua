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

class DurationBoxTest : AbstractKotluaTest() {
    @Test
    fun `duration from Int and Long milliseconds and unit conversions`() {
        assertBoxOk(
            """
            import kotlin.time.Duration.Companion.microseconds
            import kotlin.time.Duration.Companion.milliseconds
            import kotlin.time.Duration.Companion.nanoseconds
            import kotlin.time.Duration.Companion.seconds
            import kotlin.time.DurationUnit

            fun box(): String {
                val d = 10.milliseconds
                if (d.inWholeNanoseconds != 10_000_000L) return "FAIL ns=${'$'}{d.inWholeNanoseconds}"
                if (d.inWholeMicroseconds != 10_000L) return "FAIL us=${'$'}{d.inWholeMicroseconds}"
                if (d.inWholeMilliseconds != 10L) return "FAIL ms=${'$'}{d.inWholeMilliseconds}"
                if (d.toLong(DurationUnit.NANOSECONDS) != 10_000_000L) return "FAIL toLong ns"
                if (d.toInt(DurationUnit.MICROSECONDS) != 10_000) return "FAIL toInt us"

                val dLong = 250L.milliseconds
                if (dLong.inWholeNanoseconds != 250_000_000L) return "FAIL dLong ns"
                if (dLong.toDouble(DurationUnit.SECONDS) != 0.25) return "FAIL dLong toDouble s"

                val neg = (-10).milliseconds
                if (neg.inWholeNanoseconds != -10_000_000L) return "FAIL neg ns"
                if (!neg.isNegative() || neg.isPositive()) return "FAIL neg sign"
                if (neg.absoluteValue != 10.milliseconds) return "FAIL abs"

                val roundTrip = 10_000_000L.nanoseconds
                if (roundTrip != 10.milliseconds) return "FAIL ns == ms"
                if (500_000L.microseconds != 500.milliseconds) return "FAIL us == ms"
                if (2.seconds != 2000.milliseconds) return "FAIL s == ms"
                return "OK"
            }
            """.trimIndent(),
        )
    }

    @Test
    fun `toDuration and convertDurationUnit across all units with Int Long and Double`() {
        assertBoxOk(
            """
            import kotlin.time.DurationUnit
            import kotlin.time.toDuration

            fun box(): String {
                val msToNs = 10L.toDuration(DurationUnit.MILLISECONDS).toLong(DurationUnit.NANOSECONDS)
                if (msToNs != 10_000_000L) return "FAIL msToNs=${'$'}msToNs"

                val nsToMs = 10_000_000L.toDuration(DurationUnit.NANOSECONDS).toLong(DurationUnit.MILLISECONDS)
                if (nsToMs != 10L) return "FAIL nsToMs=${'$'}nsToMs"

                val minToSec = 5.toDuration(DurationUnit.MINUTES).toLong(DurationUnit.SECONDS)
                if (minToSec != 300L) return "FAIL minToSec=${'$'}minToSec"

                val hrToMin = 1.5.toDuration(DurationUnit.HOURS).toLong(DurationUnit.MINUTES)
                if (hrToMin != 90L) return "FAIL hrToMin=${'$'}hrToMin"

                val dayToHr = 2L.toDuration(DurationUnit.DAYS).toLong(DurationUnit.HOURS)
                if (dayToHr != 48L) return "FAIL dayToHr=${'$'}dayToHr"

                val secToUs = 250L.toDuration(DurationUnit.MILLISECONDS).toDouble(DurationUnit.SECONDS)
                if (secToUs != 0.25) return "FAIL secToUs=${'$'}secToUs"
                return "OK"
            }
            """.trimIndent(),
        )
    }

    @Test
    fun `duration arithmetic and comparisons`() {
        assertBoxOk(
            """
            import kotlin.time.Duration
            import kotlin.time.Duration.Companion.milliseconds
            import kotlin.time.Duration.Companion.nanoseconds
            import kotlin.time.Duration.Companion.seconds

            fun box(): String {
                val a = 1.seconds + 500.milliseconds
                if (a != 1500.milliseconds) return "FAIL add"
                if (2.seconds - 500.milliseconds != a) return "FAIL sub"
                if (250.milliseconds * 4 != 1.seconds) return "FAIL mul Int"
                if (1.seconds * 1.5 != 1500.milliseconds) return "FAIL mul Double"
                if (3.seconds / 2 != 1500.milliseconds) return "FAIL div Int"
                if (3.seconds / 1.5 != 2.seconds) return "FAIL div Double"
                if (3.seconds / 500.milliseconds != 6.0) return "FAIL div Duration"

                if (Duration.ZERO.isPositive() || Duration.ZERO.isNegative()) return "FAIL ZERO"
                if (!(10.milliseconds < 11.milliseconds)) return "FAIL cmp"
                if (!(10.milliseconds + 999_999.nanoseconds).inWholeMilliseconds.equals(10L)) return "FAIL sub-ms"
                if ((10.milliseconds + 1_000_000.nanoseconds).inWholeMilliseconds != 11L) return "FAIL +1ms"
                return "OK"
            }
            """.trimIndent(),
        )
    }

    @Test
    fun `duration toComponents decomposition`() {
        assertBoxOk(
            """
            import kotlin.time.Duration.Companion.days
            import kotlin.time.Duration.Companion.hours
            import kotlin.time.Duration.Companion.milliseconds
            import kotlin.time.Duration.Companion.minutes
            import kotlin.time.Duration.Companion.seconds

            fun box(): String {
                val d = 1.days + 2.hours + 3.minutes + 4.seconds + 5.milliseconds
                val formatted = d.toComponents { days, hours, minutes, seconds, nanoseconds ->
                    "${'$'}days:${'$'}hours:${'$'}minutes:${'$'}seconds:${'$'}nanoseconds"
                }
                if (formatted != "1:2:3:4:5000000") return "FAIL formatted=${'$'}formatted"

                val totalMin = d.toComponents { minutes, seconds, nanoseconds ->
                    "${'$'}minutes:${'$'}seconds:${'$'}nanoseconds"
                }
                // (24 + 2) * 60 + 3 = 1563 minutes
                if (totalMin != "1563:4:5000000") return "FAIL totalMin=${'$'}totalMin"
                return "OK"
            }
            """.trimIndent(),
        )
    }

    @Test
    fun `large durations switching to millisecond representation and infinity`() {
        assertBoxOk(
            """
            import kotlin.time.Duration
            import kotlin.time.Duration.Companion.days
            import kotlin.time.Duration.Companion.milliseconds
            import kotlin.time.Duration.Companion.seconds

            fun box(): String {
                val big = 100_000_000.days
                if (big.inWholeDays != 100_000_000L) return "FAIL big.inWholeDays=${'$'}{big.inWholeDays}"
                if (big.inWholeHours != 2_400_000_000L) return "FAIL big.inWholeHours=${'$'}{big.inWholeHours}"

                val combined = big + 500.milliseconds
                if (combined <= big) return "FAIL big + 500ms"

                val inf = Duration.INFINITE
                if (!inf.isInfinite() || inf.isFinite()) return "FAIL isInfinite"
                if ((inf + 1.seconds) != inf) return "FAIL inf + 1s"
                if (!(-inf).isNegative() || !(-inf).isInfinite()) return "FAIL -inf"
                if (100_000_000.days >= inf) return "FAIL big < inf"
                return "OK"
            }
            """.trimIndent(),
        )
    }

    @Test
    fun `duration value class in nullable generics collections and lambda`() {
        assertBoxOk(
            """
            import kotlin.time.Duration
            import kotlin.time.Duration.Companion.milliseconds

            fun <T> id(value: T): T = value

            fun addIfPresent(d: Duration?): Duration = (d ?: Duration.ZERO) + 5.milliseconds

            fun box(): String {
                val nullable: Duration? = 10.milliseconds
                if (addIfPresent(nullable) != 15.milliseconds) return "FAIL nullable non-null"
                if (addIfPresent(null) != 5.milliseconds) return "FAIL nullable null"

                val fromGeneric = id(10.milliseconds) + 20.milliseconds
                if (fromGeneric != 30.milliseconds) return "FAIL generic"

                val list = listOf(10.milliseconds, 20.milliseconds, 30.milliseconds)
                var sum = Duration.ZERO
                list.forEach { sum += it }
                if (sum != 60.milliseconds) return "FAIL list sum"
                return "OK"
            }
            """.trimIndent(),
        )
    }
}

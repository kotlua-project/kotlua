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

class BitwiseOperationsBoxTest : AbstractKotluaTest() {
    @Test
    fun `Int and or xor inv preserve signed 32-bit semantics across edge values`() {
        assertBoxOk(
            """
            private var antiFold = 0

            private fun opaque(x: Int): Int {
                if (antiFold == 123456789) return 0
                return x
            }

            fun box(): String {
                val values = intArrayOf(
                    0,
                    1,
                    -1,
                    Int.MAX_VALUE,
                    Int.MIN_VALUE,
                    0x12345678,
                    -0x12345678,
                    0x55555555,
                    -0x55555556,
                )

                if (opaque(0).inv() != -1) return "FAIL: 0.inv()"
                if (opaque(-1).inv() != 0) return "FAIL: (-1).inv()"
                if (opaque(Int.MAX_VALUE).inv() != Int.MIN_VALUE) return "FAIL: MAX.inv()"
                if (opaque(Int.MIN_VALUE).inv() != Int.MAX_VALUE) return "FAIL: MIN.inv()"

                if ((opaque(-1) and opaque(-1)) != -1) return "FAIL: -1 and -1"
                if ((opaque(0) or opaque(Int.MIN_VALUE)) != Int.MIN_VALUE) return "FAIL: 0 or MIN"
                if ((opaque(0) xor opaque(-1)) != -1) return "FAIL: 0 xor -1"
                if ((opaque(Int.MIN_VALUE) xor opaque(Int.MAX_VALUE)) != -1) return "FAIL: MIN xor MAX"
                if ((opaque(Int.MIN_VALUE) and opaque(Int.MAX_VALUE)) != 0) return "FAIL: MIN and MAX"
                if ((opaque(Int.MIN_VALUE) or opaque(Int.MAX_VALUE)) != -1) return "FAIL: MIN or MAX"

                for (a in values) {
                    val oa = opaque(a)
                    if (oa.inv().inv() != a) return "FAIL: double inv for " + a
                    if ((oa and oa) != a) return "FAIL: a and a for " + a
                    if ((oa or oa) != a) return "FAIL: a or a for " + a
                    if ((oa xor oa) != 0) return "FAIL: a xor a for " + a
                    if ((oa and oa.inv()) != 0) return "FAIL: a and ~a for " + a
                    if ((oa or oa.inv()) != -1) return "FAIL: a or ~a for " + a
                    if ((oa xor oa.inv()) != -1) return "FAIL: a xor ~a for " + a
                    if (oa.inv() != -a - 1) return "FAIL: ~a != -a - 1 for " + a
                }

                for (a in values) {
                    for (b in values) {
                        val oa = opaque(a)
                        val ob = opaque(b)
                        if ((oa and ob).inv() != (oa.inv() or ob.inv())) return "FAIL: DeMorgan and"
                        if ((oa or ob).inv() != (oa.inv() and ob.inv())) return "FAIL: DeMorgan or"
                        if ((oa xor ob) != ((oa and ob.inv()) or (oa.inv() and ob))) return "FAIL: xor identity"
                    }
                }

                return "OK"
            }
            """.trimIndent(),
        )
    }

    @Test
    fun `Int shl truncates to 32 bits and masks shift count by 31`() {
        assertBoxOk(
            """
            private var antiFold = 0

            private fun opaque(x: Int): Int {
                if (antiFold == 123456789) return 0
                return x
            }

            fun box(): String {
                if ((opaque(1) shl opaque(31)) != Int.MIN_VALUE) return "FAIL: 1 shl 31"
                if ((opaque(-1) shl opaque(31)) != Int.MIN_VALUE) return "FAIL: -1 shl 31"

                if ((opaque(Int.MIN_VALUE) shl opaque(1)) != 0) return "FAIL: MIN shl 1"
                if ((opaque(-1) shl opaque(1)) != -2) return "FAIL: -1 shl 1"
                if ((opaque(Int.MAX_VALUE) shl opaque(1)) != -2) return "FAIL: MAX shl 1"
                if ((opaque(Int.MAX_VALUE) shl opaque(2)) != -4) return "FAIL: MAX shl 2"
                if ((opaque(0x12345678) shl opaque(4)) != 0x23456780) return "FAIL: hex shl 4"
                if ((opaque(-0x12345678) shl opaque(8)) != -0x34567800) return "FAIL: neg hex shl 8"

                val samples = intArrayOf(0, 1, -1, Int.MIN_VALUE, Int.MAX_VALUE, 0x12345678, -0x12345678)
                val shifts = intArrayOf(0, 1, 15, 31, 32, 33, 63, 64, -1, -31, -32, -33, Int.MIN_VALUE, Int.MAX_VALUE)

                for (x in samples) {
                    val ox = opaque(x)
                    if ((ox shl opaque(0)) != x) return "FAIL: shl 0 for " + x
                    if ((ox shl opaque(32)) != x) return "FAIL: shl 32 for " + x
                    if ((ox shl opaque(-32)) != x) return "FAIL: shl -32 for " + x
                    if ((ox shl opaque(Int.MIN_VALUE)) != x) return "FAIL: shl MIN for " + x

                    for (s in shifts) {
                        val expected = ox shl opaque(s and 31)
                        val actual = ox shl opaque(s)
                        if (actual != expected) return "FAIL: shl mask x=" + x + " s=" + s
                    }
                }

                if ((opaque(1) shl opaque(-1)) != Int.MIN_VALUE) return "FAIL: 1 shl -1"
                if ((opaque(1) shl opaque(Int.MAX_VALUE)) != Int.MIN_VALUE) return "FAIL: 1 shl MAX"

                return "OK"
            }
            """.trimIndent(),
        )
    }

    @Test
    fun `Int shr performs arithmetic sign-extending shift and masks shift count by 31`() {
        assertBoxOk(
            """
            private var antiFold = 0

            private fun opaque(x: Int): Int {
                if (antiFold == 123456789) return 0
                return x
            }

            fun box(): String {
                if ((opaque(-1) shr opaque(1)) != -1) return "FAIL: -1 shr 1"
                if ((opaque(-1) shr opaque(31)) != -1) return "FAIL: -1 shr 31"
                if ((opaque(-8) shr opaque(1)) != -4) return "FAIL: -8 shr 1"
                if ((opaque(-9) shr opaque(1)) != -5) return "FAIL: -9 shr 1"
                if ((opaque(Int.MIN_VALUE) shr opaque(1)) != -1073741824) return "FAIL: MIN shr 1"
                if ((opaque(Int.MIN_VALUE) shr opaque(31)) != -1) return "FAIL: MIN shr 31"

                if ((opaque(Int.MAX_VALUE) shr opaque(1)) != 0x3FFFFFFF) return "FAIL: MAX shr 1"
                if ((opaque(Int.MAX_VALUE) shr opaque(31)) != 0) return "FAIL: MAX shr 31"
                if ((opaque(0) shr opaque(15)) != 0) return "FAIL: 0 shr 15"

                val samples = intArrayOf(0, 1, -1, -8, -9, Int.MIN_VALUE, Int.MAX_VALUE, 0x12345678, -0x12345678)
                val shifts = intArrayOf(0, 1, 15, 31, 32, 33, 64, -1, -31, -32, Int.MIN_VALUE, Int.MAX_VALUE)

                for (x in samples) {
                    val ox = opaque(x)
                    if ((ox shr opaque(0)) != x) return "FAIL: shr 0 for " + x
                    if ((ox shr opaque(32)) != x) return "FAIL: shr 32 for " + x
                    if ((ox shr opaque(-32)) != x) return "FAIL: shr -32 for " + x
                    if ((ox shr opaque(Int.MIN_VALUE)) != x) return "FAIL: shr MIN for " + x

                    for (s in shifts) {
                        val expected = ox shr opaque(s and 31)
                        val actual = ox shr opaque(s)
                        if (actual != expected) return "FAIL: shr mask x=" + x + " s=" + s
                    }
                }

                if ((opaque(Int.MIN_VALUE) shr opaque(-1)) != -1) return "FAIL: MIN shr -1"
                if ((opaque(-8) shr opaque(-31)) != -4) return "FAIL: -8 shr -31"

                return "OK"
            }
            """.trimIndent(),
        )
    }

    @Test
    fun `Int ushr performs logical unsigned right shift and preserves int32 on zero shift`() {
        assertBoxOk(
            """
            private var antiFold = 0

            private fun opaque(x: Int): Int {
                if (antiFold == 123456789) return 0
                return x
            }

            fun box(): String {
                if ((opaque(-1) ushr opaque(0)) != -1) return "FAIL: -1 ushr 0"
                if ((opaque(Int.MIN_VALUE) ushr opaque(0)) != Int.MIN_VALUE) return "FAIL: MIN ushr 0"

                if ((opaque(-1) ushr opaque(1)) != Int.MAX_VALUE) return "FAIL: -1 ushr 1"
                if ((opaque(-1) ushr opaque(31)) != 1) return "FAIL: -1 ushr 31"
                if ((opaque(Int.MIN_VALUE) ushr opaque(1)) != 0x40000000) return "FAIL: MIN ushr 1"
                if ((opaque(Int.MIN_VALUE) ushr opaque(31)) != 1) return "FAIL: MIN ushr 31"
                if ((opaque(-8) ushr opaque(1)) != 0x7FFFFFFC) return "FAIL: -8 ushr 1"
                if ((opaque(0) ushr opaque(5)) != 0) return "FAIL: 0 ushr 5"

                val samples = intArrayOf(0, 1, -1, -8, Int.MIN_VALUE, Int.MAX_VALUE, 0x12345678, -0x12345678)
                val shifts = intArrayOf(0, 1, 15, 31, 32, 33, 64, -1, -31, -32, Int.MIN_VALUE, Int.MAX_VALUE)

                for (x in samples) {
                    val ox = opaque(x)
                    if ((ox ushr opaque(32)) != x) return "FAIL: ushr 32 for " + x
                    if ((ox ushr opaque(-32)) != x) return "FAIL: ushr -32 for " + x
                    if ((ox ushr opaque(Int.MIN_VALUE)) != x) return "FAIL: ushr MIN for " + x

                    for (s in shifts) {
                        val expected = ox ushr opaque(s and 31)
                        val actual = ox ushr opaque(s)
                        if (actual != expected) return "FAIL: ushr mask x=" + x + " s=" + s
                    }
                }

                if ((opaque(-1) ushr opaque(-1)) != 1) return "FAIL: -1 ushr -1"
                if ((opaque(-1) ushr opaque(Int.MAX_VALUE)) != 1) return "FAIL: -1 ushr MAX"

                return "OK"
            }
            """.trimIndent(),
        )
    }

    @Test
    fun `Int bitwise results preserve integer formatting, boxing, and conversions`() {
        assertBoxOk(
            """
            private var antiFold = 0

            private fun opaqueInt(x: Int): Int {
                if (antiFold == 123456789) return 0
                return x
            }

            private fun opaqueDouble(x: Double): Double {
                if (antiFold == 123456789) return 0.0
                return x
            }

            private fun opaqueLong(x: Long): Long {
                if (antiFold == 123456789) return 0L
                return x
            }

            private fun checkStr(actual: Int, expected: String, label: String): String? {
                val s = actual.toString()
                if (s != expected) return "FAIL " + label + ": got '" + s + "', expected '" + expected + "'"
                return null
            }

            fun box(): String {
                checkStr(opaqueInt(5) and opaqueInt(3), "1", "and")?.let { return it }
                checkStr(opaqueInt(0).inv(), "-1", "inv")?.let { return it }
                checkStr(opaqueInt(1) shl opaqueInt(31), "-2147483648", "shl31")?.let { return it }
                checkStr(opaqueInt(-8) shr opaqueInt(1), "-4", "shr")?.let { return it }
                checkStr(opaqueInt(-1) ushr opaqueInt(0), "-1", "ushr0")?.let { return it }
                checkStr(opaqueInt(-1) ushr opaqueInt(1), "2147483647", "ushr1")?.let { return it }

                val fromDouble = opaqueDouble(255.9).toInt()
                val fromLong = opaqueLong(0x1_0000_0005L).toInt()
                val fromLongNeg = opaqueLong(0x8000_0000L).toInt()

                checkStr(fromDouble and opaqueInt(0x0F), "15", "fromDouble and")?.let { return it }
                checkStr(fromLong, "5", "fromLong")?.let { return it }
                checkStr(fromLong or opaqueInt(2), "7", "fromLong or")?.let { return it }
                if (fromLongNeg != Int.MIN_VALUE) return "FAIL: 0x80000000L.toInt()"
                checkStr(fromLongNeg, "-2147483648", "fromLongNeg")?.let { return it }

                val boxedShift: Any = opaqueInt(1) shl opaqueInt(31)
                if (boxedShift != Int.MIN_VALUE) return "FAIL: boxed shl 31"
                if (boxedShift.hashCode() != Int.MIN_VALUE.hashCode()) return "FAIL: boxed hashCode"

                if (opaqueInt(-1).countOneBits() != 32) return "FAIL: countOneBits(-1)"
                if (opaqueInt(0).countOneBits() != 0) return "FAIL: countOneBits(0)"
                if (opaqueInt(0x12345678).countOneBits() != 13) return "FAIL: countOneBits(0x12345678)"
                if (opaqueInt(Int.MIN_VALUE).countOneBits() != 1) return "FAIL: countOneBits(MIN)"
                if (opaqueInt(-1).countLeadingZeroBits() != 0) return "FAIL: clz(-1)"
                if (opaqueInt(0).countLeadingZeroBits() != 32) return "FAIL: clz(0)"
                if (opaqueInt(1).rotateLeft(-1) != Int.MIN_VALUE) return "FAIL: rotateLeft(1, -1)"
                if (opaqueInt(Int.MIN_VALUE).rotateRight(-1) != 1) return "FAIL: rotateRight(MIN, -1)"

                return "OK"
            }
            """.trimIndent(),
        )
    }

    @Test
    fun `Long bitwise operations and shift masking preserve 64-bit semantics`() {
        assertBoxOk(
            """
            private var antiFold = 0

            private fun opaque(x: Long): Long {
                if (antiFold == 123456789) return 0L
                return x
            }

            private fun opaqueInt(x: Int): Int {
                if (antiFold == 123456789) return 0
                return x
            }

            fun box(): String {
                if (opaque(0L).inv() != -1L) return "FAIL: 0L.inv()"
                if (opaque(-1L).inv() != 0L) return "FAIL: -1L.inv()"
                if (opaque(Long.MAX_VALUE).inv() != Long.MIN_VALUE) return "FAIL: Long.MAX.inv()"
                if (opaque(Long.MIN_VALUE).inv() != Long.MAX_VALUE) return "FAIL: Long.MIN.inv()"

                if ((opaque(1L) shl opaqueInt(63)) != Long.MIN_VALUE) return "FAIL: 1L shl 63"
                if ((opaque(1L) shl opaqueInt(64)) != 1L) return "FAIL: 1L shl 64"
                if ((opaque(1L) shl opaqueInt(-1)) != Long.MIN_VALUE) return "FAIL: 1L shl -1"
                if ((opaque(Long.MIN_VALUE) shl opaqueInt(1)) != 0L) return "FAIL: Long.MIN shl 1"

                if ((opaque(-1L) shr opaqueInt(1)) != -1L) return "FAIL: -1L shr 1"
                if ((opaque(-1L) shr opaqueInt(63)) != -1L) return "FAIL: -1L shr 63"
                if ((opaque(Long.MIN_VALUE) shr opaqueInt(1)) != -4611686018427387904L) return "FAIL: Long.MIN shr 1"
                if ((opaque(Long.MIN_VALUE) shr opaqueInt(64)) != Long.MIN_VALUE) return "FAIL: Long.MIN shr 64"

                if ((opaque(-1L) ushr opaqueInt(0)) != -1L) return "FAIL: -1L ushr 0"
                if ((opaque(-1L) ushr opaqueInt(1)) != Long.MAX_VALUE) return "FAIL: -1L ushr 1"
                if ((opaque(-1L) ushr opaqueInt(63)) != 1L) return "FAIL: -1L ushr 63"
                if ((opaque(-1L) ushr opaqueInt(64)) != -1L) return "FAIL: -1L ushr 64"
                if ((opaque(-1L) ushr opaqueInt(-1)) != 1L) return "FAIL: -1L ushr -1"
                if ((opaque(Long.MIN_VALUE) ushr opaqueInt(32)) != 0x80000000L) return "FAIL: Long.MIN ushr 32"

                val a = opaque(0x0123_4567_89AB_CDEFL)
                val b = opaque(-0x0123_4567_89AB_CDF0L) // a.inv()
                if ((a and b) != 0L) return "FAIL: Long a and ~a"
                if ((a or b) != -1L) return "FAIL: Long a or ~a"
                if ((a xor b) != -1L) return "FAIL: Long a xor ~a"
                if (a.toInt() != -0x76543211) return "FAIL: a.toInt()"

                return "OK"
            }
            """.trimIndent(),
        )
    }
}
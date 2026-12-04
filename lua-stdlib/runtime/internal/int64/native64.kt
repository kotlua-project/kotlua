@file:OptIn(LuaIntrinsic::class)

package kotlin.lua.internal.int64.native64

import kotlin.internal.UsedFromCompilerGeneratedCode
import kotlin.lua.*

@LuaImport(code = "math.type")
private external fun luaMathType(x: Any?): String?

@LuaImport(code = "math.tointeger")
private external fun luaToInteger(x: dynamic): Long

@UsedFromCompilerGeneratedCode
internal fun isLong(o: Any?): Boolean = luaEq(luaMathType(o), "integer")

@UsedFromCompilerGeneratedCode
internal fun longFromInt(v: Int): Long = v.unsafeCast<Long>()

@UsedFromCompilerGeneratedCode
internal fun charToLong(c: Char): Long = charToInt(c).unsafeCast<Long>()

@UsedFromCompilerGeneratedCode
internal fun numberToLong(v: Double): Long {
    if (luaNeq(v, v)) return 0L
    if (luaGte(v, 9223372036854775808.0)) return Long.MAX_VALUE
    if (luaLte(v, -9223372036854775808.0)) return Long.MIN_VALUE
    val trunc: dynamic = if (luaGte(v, 0.0)) LuaMath.floor(v) else LuaMath.ceil(v)
    return luaToInteger(trunc)
}

@UsedFromCompilerGeneratedCode
internal fun longToInt(v: Long): Int {
    val u = luaBitwiseAnd(v, 4294967295L)
    return if (luaGte(u, 2147483648L)) {
        luaMinus(u, 4294967296L).unsafeCast<Int>()
    } else {
        u.unsafeCast<Int>()
    }
}

@UsedFromCompilerGeneratedCode
internal fun longToByte(v: Long): Byte {
    val b = luaBitwiseAnd(v, 255L)
    return if (luaGte(b, 128L)) luaMinus(b, 256L).unsafeCast<Byte>() else b.unsafeCast<Byte>()
}

@UsedFromCompilerGeneratedCode
internal fun longToShort(v: Long): Short {
    val s = luaBitwiseAnd(v, 65535L)
    return if (luaGte(s, 32768L)) luaMinus(s, 65536L).unsafeCast<Short>() else s.unsafeCast<Short>()
}

@UsedFromCompilerGeneratedCode
internal fun longToChar(v: Long): Char = intToChar(longToInt(v))

@UsedFromCompilerGeneratedCode
internal fun longToNumber(v: Long): Double = luaPlus(v, 0.0).unsafeCast<Double>()

@UsedFromCompilerGeneratedCode
internal fun dynamicNumberToByte(v: Any?): Byte =
    if (isLong(v)) longToByte(v.unsafeCast<Long>()) else numberToByte(v)

@UsedFromCompilerGeneratedCode
internal fun dynamicNumberToShort(v: Any?): Short =
    if (isLong(v)) longToShort(v.unsafeCast<Long>()) else numberToShort(v)

@UsedFromCompilerGeneratedCode
internal fun dynamicNumberToInt(v: Any?): Int =
    if (isLong(v)) longToInt(v.unsafeCast<Long>()) else numberToInt(v)

@UsedFromCompilerGeneratedCode
internal fun dynamicNumberToLong(v: Any?): Long =
    if (isLong(v)) v.unsafeCast<Long>() else numberToLong(v.unsafeCast<Double>())

@UsedFromCompilerGeneratedCode
internal fun dynamicNumberToDouble(v: Any?): Double =
    if (isLong(v)) longToNumber(v.unsafeCast<Long>()) else v.unsafeCast<Double>()

@UsedFromCompilerGeneratedCode
internal fun dynamicNumberToChar(v: Any?): Char =
    if (isLong(v)) longToChar(v.unsafeCast<Long>()) else numberToChar(v)

@UsedFromCompilerGeneratedCode
internal fun longEquals(a: Long, b: Long): Boolean = luaEq(a, b)

@UsedFromCompilerGeneratedCode
internal fun longHashCode(a: Long): Int {
    val x = luaBitwiseXor(luaShiftRight(a, 32), luaBitwiseAnd(a, 4294967295L))
    return if (luaGte(x, 2147483648L)) {
        luaMinus(x, 4294967296L).unsafeCast<Int>()
    } else {
        x.unsafeCast<Int>()
    }
}

@UsedFromCompilerGeneratedCode
internal fun longCompare(a: Long, b: Long): Int {
    if (luaLt(a, b)) return -1
    if (luaGt(a, b)) return 1
    return 0
}

@UsedFromCompilerGeneratedCode
internal fun longLt(a: Long, b: Long): Boolean = luaLt(a, b)

@UsedFromCompilerGeneratedCode
internal fun longLte(a: Long, b: Long): Boolean = luaLte(a, b)

@UsedFromCompilerGeneratedCode
internal fun longGt(a: Long, b: Long): Boolean = luaGt(a, b)

@UsedFromCompilerGeneratedCode
internal fun longGte(a: Long, b: Long): Boolean = luaGte(a, b)

@UsedFromCompilerGeneratedCode
internal fun longNegate(a: Long): Long = luaUnaryMinus(a).unsafeCast<Long>()

@UsedFromCompilerGeneratedCode
internal fun longInc(a: Long): Long = luaPlus(a, 1L).unsafeCast<Long>()

@UsedFromCompilerGeneratedCode
internal fun longDec(a: Long): Long = luaMinus(a, 1L).unsafeCast<Long>()

@UsedFromCompilerGeneratedCode
internal fun longAdd(a: Long, b: Long): Long = luaPlus(a, b).unsafeCast<Long>()

@UsedFromCompilerGeneratedCode
internal fun longSubtract(a: Long, b: Long): Long = luaMinus(a, b).unsafeCast<Long>()

@UsedFromCompilerGeneratedCode
internal fun longMultiply(a: Long, b: Long): Long = luaMult(a, b).unsafeCast<Long>()

@UsedFromCompilerGeneratedCode
internal fun longDivide(a: Long, b: Long): Long {
    if (luaEq(b, 0L)) luaError("/ by zero")
    val q = luaFloorDiv(a, b)
    if (luaLt(luaBitwiseXor(a, b), 0L) && luaNeq(luaMod(a, b), 0L)) {
        return luaPlus(q, 1L).unsafeCast<Long>()
    }
    return q.unsafeCast<Long>()
}

@UsedFromCompilerGeneratedCode
internal fun longModulo(a: Long, b: Long): Long {
    if (luaEq(b, 0L)) luaError("/ by zero")
    return LuaMath.fmod(a, b).unsafeCast<Long>()
}

@UsedFromCompilerGeneratedCode
internal fun longAnd(a: Long, b: Long): Long = luaBitwiseAnd(a, b).unsafeCast<Long>()

@UsedFromCompilerGeneratedCode
internal fun longOr(a: Long, b: Long): Long = luaBitwiseOr(a, b).unsafeCast<Long>()

@UsedFromCompilerGeneratedCode
internal fun longXor(a: Long, b: Long): Long = luaBitwiseXor(a, b).unsafeCast<Long>()

@UsedFromCompilerGeneratedCode
internal fun longInv(a: Long): Long = luaBitwiseNot(a).unsafeCast<Long>()

@UsedFromCompilerGeneratedCode
internal fun longShiftLeft(a: Long, bitCount: Int): Long =
    luaShiftLeft(a, luaBitwiseAnd(bitCount, 63)).unsafeCast<Long>()

@UsedFromCompilerGeneratedCode
internal fun longShiftRight(a: Long, bitCount: Int): Long {
    val s = luaBitwiseAnd(bitCount, 63)
    if (luaLt(a, 0L)) {
        return luaBitwiseNot(luaShiftRight(luaBitwiseNot(a), s)).unsafeCast<Long>()
    }
    return luaShiftRight(a, s).unsafeCast<Long>()
}

@UsedFromCompilerGeneratedCode
internal fun longShiftRightUnsigned(a: Long, bitCount: Int): Long =
    luaShiftRight(a, luaBitwiseAnd(bitCount, 63)).unsafeCast<Long>()

@UsedFromCompilerGeneratedCode
internal fun longToString(a: Long): String = anyToString(a)

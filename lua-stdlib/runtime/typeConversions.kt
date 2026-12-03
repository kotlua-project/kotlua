@file:OptIn(LuaIntrinsic::class)

package kotlin.lua

import kotlin.internal.UsedFromCompilerGeneratedCode

@UsedFromCompilerGeneratedCode
internal fun numberToInt(v: Any?): Int {
    if (luaNeq(v, v)) {
        return 0
    }
    if (luaGte(v, 2147483647.0)) {
        return 2147483647
    }
    if (luaLte(v, -2147483648.0)) {
        return -2147483648
    }
    return if (luaGte(v, 0)) {
        LuaMath.floor(v)
    } else {
        LuaMath.ceil(v)
    }
}

@UsedFromCompilerGeneratedCode
internal fun numberToByte(v: Any?): Byte = intToByte(numberToInt(v))

@UsedFromCompilerGeneratedCode
internal fun numberToShort(v: Any?): Short = intToShort(numberToInt(v))

@UsedFromCompilerGeneratedCode
internal fun charToInt(c: Char): Int {
    val len = luaLength(c)
    val s = c.unsafeCast<String>()
    val b0 = LuaString.byte(s, 1)
    if (luaEq(len, 1)) {
        return b0
    }
    if (luaEq(len, 2)) {
        val b1 = LuaString.byte(s, 2)
        return bitOr(bitShl(bitAnd(b0, 0x1F), 6), bitAnd(b1, 0x3F))
    }
    if (luaEq(len, 3)) {
        val b1 = LuaString.byte(s, 2)
        val b2 = LuaString.byte(s, 3)
        return bitOr(
            bitShl(bitAnd(b0, 0x0F), 12),
            bitOr(bitShl(bitAnd(b1, 0x3F), 6), bitAnd(b2, 0x3F)),
        )
    }
    return b0
}

@UsedFromCompilerGeneratedCode
internal fun charToByte(c: Char): Byte = intToByte(charToInt(c))

@UsedFromCompilerGeneratedCode
internal fun charToShort(c: Char): Short = intToShort(charToInt(c))

@UsedFromCompilerGeneratedCode
internal fun intToChar(code: Int): Char {
    val c = bitAnd(code, 0xFFFF)
    if (luaLt(c, 0x80)) {
        return LuaString.char(c).unsafeCast<Char>()
    }
    if (luaLt(c, 0x800)) {
        val b0 = bitOr(0xC0, bitShr(c, 6))
        val b1 = bitOr(0x80, bitAnd(c, 0x3F))
        return luaConcat(LuaString.char(b0), LuaString.char(b1)).unsafeCast<Char>()
    }
    val b0 = bitOr(0xE0, bitShr(c, 12))
    val b1 = bitOr(0x80, bitAnd(bitShr(c, 6), 0x3F))
    val b2 = bitOr(0x80, bitAnd(c, 0x3F))
    return luaConcat(luaConcat(LuaString.char(b0), LuaString.char(b1)), LuaString.char(b2)).unsafeCast<Char>()
}

@UsedFromCompilerGeneratedCode
internal fun numberToChar(v: Any?): Char = intToChar(numberToInt(v))

@UsedFromCompilerGeneratedCode
internal fun charPlusInt(c: Char, other: Int): Char =
    intToChar(luaPlus(charToInt(c), other).unsafeCast<Int>())

@UsedFromCompilerGeneratedCode
internal fun charMinusChar(a: Char, b: Char): Int =
    luaMinus(charToInt(a), charToInt(b)).unsafeCast<Int>()

@UsedFromCompilerGeneratedCode
internal fun charMinusInt(c: Char, other: Int): Char =
    intToChar(luaMinus(charToInt(c), other).unsafeCast<Int>())

@UsedFromCompilerGeneratedCode
internal fun intToByte(v: Int): Byte {
    val b: Any? = luaMod(v, 256)
    return if (luaGte(b, 128)) luaMinus(b, 256).unsafeCast<Byte>() else b.unsafeCast<Byte>()
}

@UsedFromCompilerGeneratedCode
internal fun intToShort(v: Int): Short {
    val s: Any? = luaMod(v, 65536)
    return if (luaGte(s, 32768)) luaMinus(s, 65536).unsafeCast<Short>() else s.unsafeCast<Short>()
}

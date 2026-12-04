@file:OptIn(LuaIntrinsic::class)

package kotlin.lua.internal.bitwise.native64

import kotlin.internal.UsedFromCompilerGeneratedCode

private fun toInt32Native(x: dynamic): Int {
    val mask32: dynamic = luaShiftRight(-1, 32)
    val signBit: dynamic = luaShiftLeft(1, 31)
    return luaMinus(luaBitwiseXor(luaBitwiseAnd(x, mask32), signBit), signBit).unsafeCast<Int>()
}

@UsedFromCompilerGeneratedCode
internal fun bitAnd(a: Int, b: Int): Int = luaBitwiseAnd(a, b).unsafeCast<Int>()

@UsedFromCompilerGeneratedCode
internal fun bitOr(a: Int, b: Int): Int = luaBitwiseOr(a, b).unsafeCast<Int>()

@UsedFromCompilerGeneratedCode
internal fun bitXor(a: Int, b: Int): Int = luaBitwiseXor(a, b).unsafeCast<Int>()

@UsedFromCompilerGeneratedCode
internal fun bitNot(a: Int): Int = luaBitwiseNot(a).unsafeCast<Int>()

@UsedFromCompilerGeneratedCode
internal fun bitShl(a: Int, bitCount: Int): Int {
    val s: dynamic = luaBitwiseAnd(bitCount, 31)
    return toInt32Native(luaShiftLeft(a, s))
}

@UsedFromCompilerGeneratedCode
internal fun bitShr(a: Int, bitCount: Int): Int {
    val s: dynamic = luaBitwiseAnd(bitCount, 31)
    return toInt32Native(luaShiftRight(a, s))
}

@UsedFromCompilerGeneratedCode
internal fun bitUshr(a: Int, bitCount: Int): Int {
    val s: dynamic = luaBitwiseAnd(bitCount, 31)
    val mask32: dynamic = luaShiftRight(-1, 32)
    return toInt32Native(luaShiftRight(luaBitwiseAnd(a, mask32), s))
}

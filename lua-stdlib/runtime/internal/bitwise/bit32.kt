package kotlin.lua.internal.bitwise.bit32

import kotlin.internal.UsedFromCompilerGeneratedCode

@LuaGlobal
@LuaName("bit32")
private external object LuaBit32 {
    @LuaFunction
    fun band(a: Int, b: Int): dynamic

    @LuaFunction
    fun bor(a: Int, b: Int): dynamic

    @LuaFunction
    fun bxor(a: Int, b: Int): dynamic

    @LuaFunction
    fun bnot(a: Int): dynamic

    @LuaFunction
    fun lshift(a: Int, disp: dynamic): dynamic

    @LuaFunction
    fun arshift(a: Int, disp: dynamic): dynamic

    @LuaFunction
    fun rshift(a: Int, disp: dynamic): dynamic
}

@UsedFromCompilerGeneratedCode
internal fun bitAnd(a: Int, b: Int): Int = toInt32(LuaBit32.band(a, b))

@UsedFromCompilerGeneratedCode
internal fun bitOr(a: Int, b: Int): Int = toInt32(LuaBit32.bor(a, b))

@UsedFromCompilerGeneratedCode
internal fun bitXor(a: Int, b: Int): Int = toInt32(LuaBit32.bxor(a, b))

@UsedFromCompilerGeneratedCode
internal fun bitNot(a: Int): Int = toInt32(LuaBit32.bnot(a))

@UsedFromCompilerGeneratedCode
internal fun bitShl(a: Int, bitCount: Int): Int =
    toInt32(LuaBit32.lshift(a, LuaBit32.band(bitCount, 31)))

@UsedFromCompilerGeneratedCode
internal fun bitShr(a: Int, bitCount: Int): Int =
    toInt32(LuaBit32.arshift(a, LuaBit32.band(bitCount, 31)))

@UsedFromCompilerGeneratedCode
internal fun bitUshr(a: Int, bitCount: Int): Int =
    toInt32(LuaBit32.rshift(a, LuaBit32.band(bitCount, 31)))

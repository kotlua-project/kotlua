package kotlin.lua.internal.bitwise.bitlib

import kotlin.internal.UsedFromCompilerGeneratedCode

@LuaName("bit")
@LuaGlobal
private external object LuaBit {
    @LuaFunction
    fun band(a: Int, b: Int): Int

    @LuaFunction
    fun bor(a: Int, b: Int): Int

    @LuaFunction
    fun bxor(a: Int, b: Int): Int

    @LuaFunction
    fun bnot(a: Int): Int

    @LuaFunction
    fun lshift(a: Int, n: Int): Int

    @LuaFunction
    fun arshift(a: Int, n: Int): Int

    @LuaFunction
    fun rshift(a: Int, n: Int): Int
}

@UsedFromCompilerGeneratedCode
internal fun bitAnd(a: Int, b: Int): Int = LuaBit.band(a, b)

@UsedFromCompilerGeneratedCode
internal fun bitOr(a: Int, b: Int): Int = LuaBit.bor(a, b)

@UsedFromCompilerGeneratedCode
internal fun bitXor(a: Int, b: Int): Int = LuaBit.bxor(a, b)

@UsedFromCompilerGeneratedCode
internal fun bitNot(a: Int): Int = LuaBit.bnot(a)

@UsedFromCompilerGeneratedCode
internal fun bitShl(a: Int, bitCount: Int): Int = LuaBit.lshift(a, bitCount)

@UsedFromCompilerGeneratedCode
internal fun bitShr(a: Int, bitCount: Int): Int = LuaBit.arshift(a, bitCount)

@UsedFromCompilerGeneratedCode
internal fun bitUshr(a: Int, bitCount: Int): Int = LuaBit.rshift(a, bitCount)

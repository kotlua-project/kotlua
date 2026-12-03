@file:OptIn(LuaIntrinsic::class)

package kotlin.lua

import kotlin.internal.UsedFromCompilerGeneratedCode

internal fun toInt32(u: dynamic): Int =
    if (luaGte(u, 2147483648.0)) {
        luaMinus(u, 4294967296.0)
    } else {
        u
    }

@UsedFromCompilerGeneratedCode
internal fun bitAnd(
    a: Int,
    b: Int,
): Int {
    var ua: dynamic = luaMod(a, 4294967296.0)
    var ub: dynamic = luaMod(b, 4294967296.0)
    var res: dynamic = 0
    var bit: dynamic = 1
    while (luaGt(ua, 0) && luaGt(ub, 0)) {
        val ra: dynamic = luaMod(ua, 2)
        val rb: dynamic = luaMod(ub, 2)
        if (luaEq(ra, 1) && luaEq(rb, 1)) {
            res = luaPlus(res, bit)
        }
        ua = luaDiv(luaMinus(ua, ra), 2)
        ub = luaDiv(luaMinus(ub, rb), 2)
        bit = luaMult(bit, 2)
    }
    return toInt32(res)
}

@UsedFromCompilerGeneratedCode
internal fun bitOr(
    a: Int,
    b: Int,
): Int {
    var ua: dynamic = luaMod(a, 4294967296.0)
    var ub: dynamic = luaMod(b, 4294967296.0)
    var res: dynamic = 0
    var bit: dynamic = 1
    while (luaGt(ua, 0) || luaGt(ub, 0)) {
        val ra: dynamic = luaMod(ua, 2)
        val rb: dynamic = luaMod(ub, 2)
        if (luaEq(ra, 1) || luaEq(rb, 1)) {
            res = luaPlus(res, bit)
        }
        ua = luaDiv(luaMinus(ua, ra), 2)
        ub = luaDiv(luaMinus(ub, rb), 2)
        bit = luaMult(bit, 2)
    }
    return toInt32(res)
}

@UsedFromCompilerGeneratedCode
internal fun bitXor(
    a: Int,
    b: Int,
): Int {
    var ua: dynamic = luaMod(a, 4294967296.0)
    var ub: dynamic = luaMod(b, 4294967296.0)
    var res: dynamic = 0
    var bit: dynamic = 1
    while (luaGt(ua, 0) || luaGt(ub, 0)) {
        val ra: dynamic = luaMod(ua, 2)
        val rb: dynamic = luaMod(ub, 2)
        if (luaNeq(ra, rb)) {
            res = luaPlus(res, bit)
        }
        ua = luaDiv(luaMinus(ua, ra), 2)
        ub = luaDiv(luaMinus(ub, rb), 2)
        bit = luaMult(bit, 2)
    }
    return toInt32(res)
}

@UsedFromCompilerGeneratedCode
internal fun bitNot(a: Int): Int {
    val u: dynamic = luaMinus(4294967295.0, luaMod(a, 4294967296.0))
    return toInt32(u)
}

@UsedFromCompilerGeneratedCode
internal fun bitShl(
    a: Int,
    bitCount: Int,
): Int {
    val s: dynamic = luaMod(bitCount, 32)
    val u: dynamic = luaMod(luaMult(a, luaPow(2, s)), 4294967296.0)
    return toInt32(u)
}

@UsedFromCompilerGeneratedCode
internal fun bitShr(
    a: Int,
    bitCount: Int,
): Int {
    val s: dynamic = luaMod(bitCount, 32)
    val q: dynamic = luaDiv(a, luaPow(2, s))
    val u: dynamic = luaMod(LuaMath.floor(q), 4294967296.0)
    return toInt32(u)
}

@UsedFromCompilerGeneratedCode
internal fun bitUshr(
    a: Int,
    bitCount: Int,
): Int {
    val s: dynamic = luaMod(bitCount, 32)
    val q: dynamic = luaDiv(luaMod(a, 4294967296.0), luaPow(2, s))
    val u: dynamic = LuaMath.floor(q)
    return toInt32(u)
}

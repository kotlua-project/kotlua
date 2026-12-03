@file:OptIn(LuaIntrinsic::class)

package kotlin.lua

import kotlin.internal.UsedFromCompilerGeneratedCode

@UsedFromCompilerGeneratedCode
internal fun isInt(o: Any?): Boolean =
    isTypeOf(o, "number") &&
            luaEq(luaMod(o, 1), 0) &&
            luaGte(o, -2147483648.0) &&
            luaLte(o, 2147483647.0)

@UsedFromCompilerGeneratedCode
internal fun isByte(o: Any?): Boolean =
    isTypeOf(o, "number") &&
            luaEq(luaMod(o, 1), 0) &&
            luaGte(o, -128.0) &&
            luaLte(o, 127.0)

@UsedFromCompilerGeneratedCode
internal fun isShort(o: Any?): Boolean =
    isTypeOf(o, "number") &&
            luaEq(luaMod(o, 1), 0) &&
            luaGte(o, -32768.0) &&
            luaLte(o, 32767.0)

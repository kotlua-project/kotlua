@file:OptIn(LuaIntrinsic::class)

package kotlin.lua

@LuaImport(code = "math.tointeger or function(x) return x end")
private external fun toLuaInteger(x: dynamic): dynamic

internal fun toInt32(u: dynamic): Int {
    val wrapped: dynamic = luaMod(u, 4294967296.0)
    val res: dynamic =
        if (luaGte(wrapped, 2147483648.0)) {
            luaMinus(wrapped, 4294967296.0)
        } else {
            wrapped
        }
    return toLuaInteger(res)
}

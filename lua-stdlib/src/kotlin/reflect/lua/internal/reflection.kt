@file:OptIn(LuaIntrinsic::class)

package kotlin.reflect.lua.internal

import kotlin.internal.UsedFromCompilerGeneratedCode
import kotlin.lua.isInt
import kotlin.lua.lua
import kotlin.lua.luaEq
import kotlin.lua.luaGetMetatable
import kotlin.lua.luaNeq
import kotlin.lua.luaTypeOf
import kotlin.reflect.KClass

@UsedFromCompilerGeneratedCode
internal fun <T : Any> getKClass(luaClass: dynamic): KClass<T> {
    if (luaEq(luaClass, null)) {
        return PrimitiveClasses.anyClass.unsafeCast<KClass<T>>()
    }
    val cached: Any? = luaClass.__kclass
    if (cached != null) {
        return cached.unsafeCast<KClass<T>>()
    }
    val kClass = SimpleKClassImpl<T>(luaClass)
    luaClass.__kclass = kClass
    return kClass
}

@UsedFromCompilerGeneratedCode
internal fun <T : Any> getKClassFromExpression(e: T): KClass<T> =
    when (luaTypeOf(e)) {
        "string" -> PrimitiveClasses.stringClass
        "number" -> when {
            isInt(e) -> PrimitiveClasses.intClass
            isNativeLong(e) -> PrimitiveClasses.longClass
            else -> PrimitiveClasses.doubleClass
        }
        "boolean" -> PrimitiveClasses.booleanClass
        "function" -> PrimitiveClasses.functionClass(getLuaFunctionArity(e))
        else -> {
            if (isBoxedLong(e)) {
                PrimitiveClasses.longClass
            } else {
                val mt: dynamic = luaGetMetatable(e)
                if (luaNeq(mt, null) && luaNeq(mt.__types, null)) {
                    getKClass<T>(mt)
                } else {
                    PrimitiveClasses.anyClass
                }
            }
        }
    }.unsafeCast<KClass<T>>()

private fun getLuaFunctionArity(fn: Any?): Int =
    lua(
        """
        (function()
            if debug ~= nil and debug.getinfo ~= nil then
                local info = debug.getinfo(fn, 'u')
                if info ~= nil and info.nparams ~= nil then
                    return info.nparams
                end
            end
            return 0
        end)()
        """,
    )

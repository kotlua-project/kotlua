@file:OptIn(LuaIntrinsic::class)

package kotlin.reflect.lua.internal

import kotlin.lua.anyHashCode
import kotlin.lua.isInstance as luaIsInstance
import kotlin.lua.lua
import kotlin.lua.luaEq
import kotlin.reflect.KClass

internal const val KCLASS_FLAG_FINAL = 1
internal const val KCLASS_FLAG_OPEN = 2
internal const val KCLASS_FLAG_ABSTRACT = 4
internal const val KCLASS_FLAG_SEALED = 8
internal const val KCLASS_FLAG_DATA = 16
internal const val KCLASS_FLAG_INNER = 32
internal const val KCLASS_FLAG_COMPANION = 64
internal const val KCLASS_FLAG_FUN = 128
internal const val KCLASS_FLAG_VALUE = 256
internal const val KCLASS_FLAG_OBJECT = 512

internal abstract class KClassImpl<T : Any> : KClass<T> {
    override fun toString(): String =
        "class ${qualifiedName ?: simpleName ?: "<anonymous>"}"
}

internal class SimpleKClassImpl<T : Any>(
    internal val luaClass: dynamic,
) : KClassImpl<T>() {
    override val simpleName: String? = (luaClass.__simpleName as Any?).unsafeCast<String?>()
    override val qualifiedName: String? = (luaClass.__qualifiedName as Any?).unsafeCast<String?>()
    private val flags: Int = (luaClass.__flags as Any?).unsafeCast<Int?>() ?: 0

    override val objectInstance: T?
        get() =
            if ((flags and KCLASS_FLAG_OBJECT) != 0) {
                val cls: dynamic = luaClass
                val instance: Any? = lua("cls.__getInstance()")
                instance.unsafeCast<T?>()
            } else {
                null
            }

    override fun isInstance(value: Any?): Boolean = luaIsInstance(value, luaClass)

    override val isFinal: Boolean get() = (flags and KCLASS_FLAG_FINAL) != 0
    override val isOpen: Boolean get() = (flags and KCLASS_FLAG_OPEN) != 0
    override val isAbstract: Boolean get() = (flags and KCLASS_FLAG_ABSTRACT) != 0
    override val isSealed: Boolean get() = (flags and KCLASS_FLAG_SEALED) != 0
    override val isData: Boolean get() = (flags and KCLASS_FLAG_DATA) != 0
    override val isInner: Boolean get() = (flags and KCLASS_FLAG_INNER) != 0
    override val isCompanion: Boolean get() = (flags and KCLASS_FLAG_COMPANION) != 0
    override val isFun: Boolean get() = (flags and KCLASS_FLAG_FUN) != 0
    override val isValue: Boolean get() = (flags and KCLASS_FLAG_VALUE) != 0

    override fun equals(other: Any?): Boolean =
        other is SimpleKClassImpl<*> && luaEq(luaClass, other.luaClass)

    override fun hashCode(): Int =
        qualifiedName?.hashCode() ?: simpleName?.hashCode() ?: anyHashCode(luaClass)
}

internal class PrimitiveKClassImpl<T : Any>(
    override val simpleName: String,
    override val qualifiedName: String,
    private val isInstanceFunction: (Any?) -> Boolean,
    override val isFinal: Boolean = true,
    override val isOpen: Boolean = false,
    override val isAbstract: Boolean = false,
    override val objectInstance: T? = null,
) : KClassImpl<T>() {
    override fun isInstance(value: Any?): Boolean = isInstanceFunction(value)

    override val isSealed: Boolean get() = false
    override val isData: Boolean get() = false
    override val isInner: Boolean get() = false
    override val isCompanion: Boolean get() = false
    override val isFun: Boolean get() = false
    override val isValue: Boolean get() = false

    override fun equals(other: Any?): Boolean = other === this

    override fun hashCode(): Int = qualifiedName.hashCode()
}

internal object NothingKClassImpl : KClassImpl<Nothing>() {
    override val simpleName: String = "Nothing"
    override val qualifiedName: String = "kotlin.Nothing"
    override val objectInstance: Nothing? get() = null

    override fun isInstance(value: Any?): Boolean = false

    override val isFinal: Boolean get() = true
    override val isOpen: Boolean get() = false
    override val isAbstract: Boolean get() = false
    override val isSealed: Boolean get() = false
    override val isData: Boolean get() = false
    override val isInner: Boolean get() = false
    override val isCompanion: Boolean get() = false
    override val isFun: Boolean get() = false
    override val isValue: Boolean get() = false

    override fun equals(other: Any?): Boolean = other === this

    override fun hashCode(): Int = qualifiedName.hashCode()
}

@file:OptIn(LuaIntrinsic::class)

package kotlin.reflect.lua.internal

import kotlin.internal.UsedFromCompilerGeneratedCode

@UsedFromCompilerGeneratedCode
internal object PrimitiveClasses {
    val anyClass: KClassImpl<Any> =
        PrimitiveKClassImpl("Any", "kotlin.Any", { it != null }, isFinal = false, isOpen = true)

    val numberClass: KClassImpl<Number> =
        PrimitiveKClassImpl("Number", "kotlin.Number", { it is Number }, isFinal = false, isAbstract = true)

    val nothingClass: KClassImpl<Nothing> = NothingKClassImpl

    val unitClass: KClassImpl<Unit> =
        PrimitiveKClassImpl("Unit", "kotlin.Unit", { false }, objectInstance = Unit)

    val booleanClass: KClassImpl<Boolean> =
        PrimitiveKClassImpl("Boolean", "kotlin.Boolean", { it is Boolean })

    val charClass: KClassImpl<Char> =
        PrimitiveKClassImpl("Char", "kotlin.Char", { it is Char })

    val byteClass: KClassImpl<Byte> =
        PrimitiveKClassImpl("Byte", "kotlin.Byte", { it is Byte })

    val shortClass: KClassImpl<Short> =
        PrimitiveKClassImpl("Short", "kotlin.Short", { it is Short })

    val intClass: KClassImpl<Int> =
        PrimitiveKClassImpl("Int", "kotlin.Int", { it is Int })

    val longClass: KClassImpl<Long> =
        PrimitiveKClassImpl("Long", "kotlin.Long", { it is Long })

    val floatClass: KClassImpl<Float> =
        PrimitiveKClassImpl("Float", "kotlin.Float", { it is Float })

    val doubleClass: KClassImpl<Double> =
        PrimitiveKClassImpl("Double", "kotlin.Double", { it is Double })

    val stringClass: KClassImpl<String> =
        PrimitiveKClassImpl("String", "kotlin.String", { it is String })

    private val functionClasses = mutableMapOf<Int, KClassImpl<Any>>()

    fun functionClass(arity: Int): KClassImpl<Any> =
        functionClasses.getOrPut(arity) {
            PrimitiveKClassImpl(
                simpleName = "Function$arity",
                qualifiedName = "kotlin.Function$arity",
                isInstanceFunction = { kotlin.lua.isTypeOf(it, "function") },
                isFinal = false,
                isAbstract = true,
            )
        }
}
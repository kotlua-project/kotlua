@file:OptIn(LuaIntrinsic::class)

package kotlin.reflect.lua.internal

import kotlin.internal.UsedFromCompilerGeneratedCode
import kotlin.lua.lua
import kotlin.lua.luaGetMetatable
import kotlin.lua.luaNeq
import kotlin.reflect.KMutableProperty
import kotlin.reflect.KMutableProperty0
import kotlin.reflect.KMutableProperty1
import kotlin.reflect.KMutableProperty2
import kotlin.reflect.KProperty
import kotlin.reflect.KProperty0
import kotlin.reflect.KProperty1
import kotlin.reflect.KProperty2

private inline fun installCallMetamethod(
    instance: Any,
    callFn: dynamic,
) {
    val mt: dynamic = luaGetMetatable(instance)
    if (luaNeq(mt, null) && lua("rawget(mt, '__call') == nil")) {
        mt.__call = callFn
    }
}

internal abstract class KPropertyAccessorBase<out V, out R>(
    override val property: KProperty<V>,
    override val name: String,
) : KProperty.Accessor<V>,
    kotlin.reflect.KFunction<R> {
    override val isInline: Boolean get() = false
    override val isExternal: Boolean get() = false
    override val isOperator: Boolean get() = false
    override val isInfix: Boolean get() = false
}

internal abstract class KPropertyBase<out V>(
    override val name: String,
) : KProperty<V> {
    override val isLateinit: Boolean get() = false
    override val isConst: Boolean get() = false

    override fun equals(other: Any?): Boolean = this === other

    override fun hashCode(): Int = name.hashCode()

    override fun toString(): String = "property $name"
}

internal open class KProperty0Impl<out V>(
    name: String,
    private val getterFn: () -> V,
) : KPropertyBase<V>(name),
    KProperty0<V> {
    private class GetterImpl<out V>(
        override val property: KProperty0<V>,
    ) : KPropertyAccessorBase<V, V>(property, "<get-${property.name}>"),
        KProperty0.Getter<V> {
        init {
            installCallMetamethod(this) { self: GetterImpl<Any?> ->
                self.invoke()
            }
        }

        override fun invoke(): V = property.get()
    }

    init {
        installCallMetamethod(this) { self: KProperty0Impl<Any?> ->
            self.get()
        }
    }

    override val getter: KProperty0.Getter<V> by lazy { GetterImpl(this) }

    override fun get(): V = getterFn()

    override fun getDelegate(): Any? = null

    override fun invoke(): V = get()
}

internal class KMutableProperty0Impl<V>(
    name: String,
    getterFn: () -> V,
    private val setterFn: (V) -> Unit,
) : KProperty0Impl<V>(name, getterFn),
    KMutableProperty0<V> {
    private class SetterImpl<V>(
        override val property: KMutableProperty0<V>,
    ) : KPropertyAccessorBase<V, Unit>(property, "<set-${property.name}>"),
        KMutableProperty0.Setter<V> {
        init {
            installCallMetamethod(this) { self: SetterImpl<Any?>, value: Any? ->
                self.invoke(value)
            }
        }

        override fun invoke(p1: V) {
            property.set(p1)
        }
    }

    init {
        installCallMetamethod(this) { self: KMutableProperty0Impl<Any?> ->
            self.get()
        }
    }

    override val setter: KMutableProperty0.Setter<V> by lazy { SetterImpl(this) }

    override fun set(value: V) {
        setterFn(value)
    }
}

internal open class KProperty1Impl<T, out V>(
    name: String,
    private val getterFn: (T) -> V,
) : KPropertyBase<V>(name),
    KProperty1<T, V> {
    private class GetterImpl<T, out V>(
        override val property: KProperty1<T, V>,
    ) : KPropertyAccessorBase<V, V>(property, "<get-${property.name}>"),
        KProperty1.Getter<T, V> {
        init {
            installCallMetamethod(this) { self: GetterImpl<Any?, Any?>, receiver: Any? ->
                self.invoke(receiver)
            }
        }

        override fun invoke(p1: T): V = property.get(p1)
    }

    init {
        installCallMetamethod(this) { self: KProperty1Impl<Any?, Any?>, receiver: Any? ->
            self.get(receiver)
        }
    }

    override val getter: KProperty1.Getter<T, V> by lazy { GetterImpl(this) }

    override fun get(receiver: T): V = getterFn(receiver)

    override fun getDelegate(receiver: T): Any? = null

    override fun invoke(p1: T): V = get(p1)
}

internal class KMutableProperty1Impl<T, V>(
    name: String,
    getterFn: (T) -> V,
    private val setterFn: (T, V) -> Unit,
) : KProperty1Impl<T, V>(name, getterFn),
    KMutableProperty1<T, V> {
    private class SetterImpl<T, V>(
        override val property: KMutableProperty1<T, V>,
    ) : KPropertyAccessorBase<V, Unit>(property, "<set-${property.name}>"),
        KMutableProperty1.Setter<T, V> {
        init {
            installCallMetamethod(this) { self: SetterImpl<Any?, Any?>, receiver: Any?, value: Any? ->
                self.invoke(receiver, value)
            }
        }

        override fun invoke(
            p1: T,
            p2: V,
        ) {
            property.set(p1, p2)
        }
    }

    init {
        installCallMetamethod(this) { self: KMutableProperty1Impl<Any?, Any?>, receiver: Any? ->
            self.get(receiver)
        }
    }

    override val setter: KMutableProperty1.Setter<T, V> by lazy { SetterImpl(this) }

    override fun set(
        receiver: T,
        value: V,
    ) {
        setterFn(receiver, value)
    }
}

internal open class KProperty2Impl<D, E, out V>(
    name: String,
    private val getterFn: (D, E) -> V,
) : KPropertyBase<V>(name),
    KProperty2<D, E, V> {
    private class GetterImpl<D, E, out V>(
        override val property: KProperty2<D, E, V>,
    ) : KPropertyAccessorBase<V, V>(property, "<get-${property.name}>"),
        KProperty2.Getter<D, E, V> {
        init {
            installCallMetamethod(this) { self: GetterImpl<Any?, Any?, Any?>, r1: Any?, r2: Any? ->
                self.invoke(r1, r2)
            }
        }

        override fun invoke(
            p1: D,
            p2: E,
        ): V = property.get(p1, p2)
    }

    init {
        installCallMetamethod(this) { self: KProperty2Impl<Any?, Any?, Any?>, r1: Any?, r2: Any? ->
            self.get(r1, r2)
        }
    }

    override val getter: KProperty2.Getter<D, E, V> by lazy { GetterImpl(this) }

    override fun get(
        receiver1: D,
        receiver2: E,
    ): V = getterFn(receiver1, receiver2)

    override fun getDelegate(
        receiver1: D,
        receiver2: E,
    ): Any? = null

    override fun invoke(
        p1: D,
        p2: E,
    ): V = get(p1, p2)
}

internal class KMutableProperty2Impl<D, E, V>(
    name: String,
    getterFn: (D, E) -> V,
    private val setterFn: (D, E, V) -> Unit,
) : KProperty2Impl<D, E, V>(name, getterFn),
    KMutableProperty2<D, E, V> {
    private class SetterImpl<D, E, V>(
        override val property: KMutableProperty2<D, E, V>,
    ) : KPropertyAccessorBase<V, Unit>(property, "<set-${property.name}>"),
        KMutableProperty2.Setter<D, E, V> {
        init {
            installCallMetamethod(this) { self: SetterImpl<Any?, Any?, Any?>, r1: Any?, r2: Any?, value: Any? ->
                self.invoke(r1, r2, value)
            }
        }

        override fun invoke(
            p1: D,
            p2: E,
            p3: V,
        ) {
            property.set(p1, p2, p3)
        }
    }

    init {
        installCallMetamethod(this) { self: KMutableProperty2Impl<Any?, Any?, Any?>, r1: Any?, r2: Any? ->
            self.get(r1, r2)
        }
    }

    override val setter: KMutableProperty2.Setter<D, E, V> by lazy { SetterImpl(this) }

    override fun set(
        receiver1: D,
        receiver2: E,
        value: V,
    ) {
        setterFn(receiver1, receiver2, value)
    }
}

@UsedFromCompilerGeneratedCode
internal fun getPropertyCallableRef(
    name: String,
    paramCount: Int,
    getter: Any?,
    setter: Any?,
): KProperty<*> =
    when (paramCount) {
        0 -> {
            if (setter != null) {
                KMutableProperty0Impl(name, getter.unsafeCast<() -> Any?>(), setter.unsafeCast<(Any?) -> Unit>())
            } else {
                KProperty0Impl(name, getter.unsafeCast<() -> Any?>())
            }
        }

        1 -> {
            if (setter != null) {
                KMutableProperty1Impl(name, getter.unsafeCast<(Any?) -> Any?>(), setter.unsafeCast<(Any?, Any?) -> Unit>())
            } else {
                KProperty1Impl(name, getter.unsafeCast<(Any?) -> Any?>())
            }
        }

        2 -> {
            if (setter != null) {
                KMutableProperty2Impl(
                    name,
                    getter.unsafeCast<(Any?, Any?) -> Any?>(),
                    setter.unsafeCast<(Any?, Any?, Any?) -> Unit>(),
                )
            } else {
                KProperty2Impl(name, getter.unsafeCast<(Any?, Any?) -> Any?>())
            }
        }

        else -> {
            error("Unsupported property reference arity: $paramCount")
        }
    }

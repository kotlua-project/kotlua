package kotlin.reflect.lua.internal

import kotlin.reflect.*

internal class KTypeParameterImpl(
    override val name: String,
    override val upperBounds: List<KType>,
    override val variance: KVariance,
    override val isReified: Boolean,
    override val containerFqName: String,
) : KTypeParameterBase()

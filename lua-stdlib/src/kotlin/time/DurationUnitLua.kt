@file:OptIn(ExperimentalTime::class)

package kotlin.time

@SinceKotlin("1.6")
@WasExperimental(ExperimentalTime::class)
public actual enum class DurationUnit(
    internal val nanosScale: Double,
) {
    NANOSECONDS(1.0),
    MICROSECONDS(1_000.0),
    MILLISECONDS(1_000_000.0),
    SECONDS(1_000_000_000.0),
    MINUTES(60_000_000_000.0),
    HOURS(3_600_000_000_000.0),
    DAYS(86_400_000_000_000.0),
}

private fun DurationUnit.toNanosLong(): Long =
    when (this) {
        DurationUnit.NANOSECONDS -> 1L
        DurationUnit.MICROSECONDS -> 1_000L
        DurationUnit.MILLISECONDS -> 1_000_000L
        DurationUnit.SECONDS -> 1_000_000_000L
        DurationUnit.MINUTES -> 60_000_000_000L
        DurationUnit.HOURS -> 3_600_000_000_000L
        DurationUnit.DAYS -> 86_400_000_000_000L
    }

@SinceKotlin("1.3")
internal actual fun convertDurationUnit(
    value: Double,
    sourceUnit: DurationUnit,
    targetUnit: DurationUnit,
): Double {
    if (sourceUnit == targetUnit) return value
    val sourceInTarget = sourceUnit.nanosScale / targetUnit.nanosScale
    return if (sourceUnit > targetUnit) {
        value * sourceInTarget
    } else {
        value / (targetUnit.nanosScale / sourceUnit.nanosScale)
    }
}

@SinceKotlin("1.5")
internal actual fun convertDurationUnitOverflow(
    value: Long,
    sourceUnit: DurationUnit,
    targetUnit: DurationUnit,
): Long {
    if (sourceUnit <= targetUnit) {
        return convertDurationUnit(value, sourceUnit, targetUnit)
    }
    val factor = sourceUnit.toNanosLong() / targetUnit.toNanosLong()
    val maxBeforeOverflow = Long.MAX_VALUE / factor
    if (value > maxBeforeOverflow) return Long.MAX_VALUE
    if (value < -maxBeforeOverflow) return Long.MIN_VALUE
    return value * factor
}

@SinceKotlin("1.5")
internal actual fun convertDurationUnit(
    value: Long,
    sourceUnit: DurationUnit,
    targetUnit: DurationUnit,
): Long {
    if (sourceUnit == targetUnit) return value
    return if (sourceUnit > targetUnit) {
        val factor = sourceUnit.toNanosLong() / targetUnit.toNanosLong()
        value * factor
    } else {
        val factor = targetUnit.toNanosLong() / sourceUnit.toNanosLong()
        value / factor
    }
}

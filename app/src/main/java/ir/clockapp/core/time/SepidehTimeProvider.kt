package ir.clockapp.core.time

import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime

/** User must explicitly opt in to either correction mode. No system time is changed. */
enum class IranTimeMode { FOLLOW_DEVICE, CORRECT_IRAN_ZONE, FIXED_IRAN }

/** Pure zone policy. Keep wall-clock time separate from elapsed timer/stopwatch time. */
object IranTimePolicy {
    val officialOffset: ZoneOffset = ZoneOffset.ofHoursMinutes(3, 30)
    private val obsoleteSummerOffset = ZoneOffset.ofHoursMinutes(4, 30)
    private val iranIds = setOf("Asia/Tehran", "Iran")
    private const val firstNoDstYear = 2023

    fun isIranZone(zone: ZoneId): Boolean = zone.id in iranIds

    /** Injectable offset lookup makes detection testable even on a modern tzdb. */
    fun hasObsoleteRules(
        zone: ZoneId,
        year: Int,
        offsetAt: (ZoneId, Instant) -> ZoneOffset = { z, t -> z.rules.getOffset(t) }
    ): Boolean {
        if (!isIranZone(zone) || year < firstNoDstYear) return false
        // Sample each month, including midsummer even when today's phone offset is correct.
        val offsets = (1..12).map { month ->
            offsetAt(zone, LocalDate.of(year, month, 15).atTime(12, 0).toInstant(ZoneOffset.UTC))
        }
        return officialOffset in offsets && obsoleteSummerOffset in offsets
    }

    /**
     * Resolve the effective local zone for the requested civil year. Fixed-Iran is an
     * explicit choice even when traveling; automatic correction never changes non-Iran zones.
     * Preserve historical rules before 2023.
     */
    fun localZone(device: ZoneId, mode: IranTimeMode, year: Int): ZoneId = when {
        mode == IranTimeMode.FOLLOW_DEVICE -> device
        year < firstNoDstYear -> device
        mode == IranTimeMode.FIXED_IRAN -> officialOffset
        isIranZone(device) -> officialOffset
        else -> device
    }

    /** Explicit world/prayer city zones remain independent of the selected local clock mode. */
    fun namedZone(zone: ZoneId, mode: IranTimeMode, year: Int): ZoneId =
        if (mode != IranTimeMode.FOLLOW_DEVICE && year >= firstNoDstYear && isIranZone(zone))
            officialOffset else zone

    data class Preview(
        val device: ZonedDateTime,
        val effective: ZonedDateTime,
        val correctionAvailable: Boolean,
        val offsetDifferenceSeconds: Int
    )

    fun preview(now: Instant, device: ZoneId, mode: IranTimeMode): Preview {
        val displayed = now.atZone(device)
        val effective = now.atZone(localZone(device, mode, displayed.year))
        return Preview(displayed, effective, hasObsoleteRules(device, displayed.year) ||
            hasObsoleteRules(device, displayed.year + 1),
            effective.offset.totalSeconds - displayed.offset.totalSeconds)
    }
}

/** Injectable clock for future integration. All dates in the app should share this policy. */
class SepidehTimeProvider(
    private val clock: Clock = Clock.systemUTC(),
    private val deviceZone: () -> ZoneId = { ZoneId.systemDefault() },
    private val mode: () -> IranTimeMode = { IranTimeMode.FOLLOW_DEVICE }
) {
    fun instant(): Instant = clock.instant()
    fun localZone(year: Int): ZoneId = IranTimePolicy.localZone(deviceZone(), mode(), year)
    fun localNow(): ZonedDateTime {
        val now = instant()
        val device = deviceZone()
        return now.atZone(IranTimePolicy.localZone(device, mode(), now.atZone(device).year))
    }
    fun namedZone(zone: ZoneId, year: Int): ZoneId = IranTimePolicy.namedZone(zone, mode(), year)
    fun preview(): IranTimePolicy.Preview = IranTimePolicy.preview(instant(), deviceZone(), mode())
}

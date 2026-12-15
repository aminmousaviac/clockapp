package ir.clockapp.core.time

import org.junit.Assert.*
import org.junit.Test
import java.time.*

class IranTimePolicyTest {
    private val tehran = ZoneId.of("Asia/Tehran")
    private val berlin = ZoneId.of("Europe/Berlin")
    private val fixed = ZoneOffset.ofHoursMinutes(3, 30)
    private val summer = ZoneOffset.ofHoursMinutes(4, 30)
    private val oldRules: (ZoneId, Instant) -> ZoneOffset = { _, t ->
        if (t.atOffset(ZoneOffset.UTC).monthValue in 4..9) summer else fixed
    }

    @Test fun legacyRulesDetectedEvenDuringWinter() {
        assertTrue(IranTimePolicy.hasObsoleteRules(tehran, 2026, oldRules))
        assertTrue(IranTimePolicy.hasObsoleteRules(tehran, 2027, oldRules))
        assertFalse(IranTimePolicy.hasObsoleteRules(tehran, 2022, oldRules))
        assertFalse(IranTimePolicy.hasObsoleteRules(berlin, 2026, oldRules))
    }

    @Test fun modernRulesNotReportedAsObsolete() {
        assertFalse(IranTimePolicy.hasObsoleteRules(tehran, 2026) { _, _ -> fixed })
        assertFalse(IranTimePolicy.hasObsoleteRules(tehran, 2026) { _, _ -> summer })
    }

    @Test fun defaultNeverChangesDeviceZone() {
        assertEquals(tehran, IranTimePolicy.localZone(tehran, IranTimeMode.FOLLOW_DEVICE, 2026))
        assertEquals(berlin, IranTimePolicy.localZone(berlin, IranTimeMode.FOLLOW_DEVICE, 2026))
    }

    @Test fun autoOnlyCorrectsIranAndPreservesHistory() {
        assertEquals(fixed, IranTimePolicy.localZone(tehran, IranTimeMode.CORRECT_IRAN_ZONE, 2026))
        assertEquals(tehran, IranTimePolicy.localZone(tehran, IranTimeMode.CORRECT_IRAN_ZONE, 2022))
        assertEquals(berlin, IranTimePolicy.localZone(berlin, IranTimeMode.CORRECT_IRAN_ZONE, 2026))
    }

    @Test fun fixedIranDoesNotModifyExplicitForeignCity() {
        assertEquals(fixed, IranTimePolicy.localZone(berlin, IranTimeMode.FIXED_IRAN, 2026))
        assertEquals(berlin, IranTimePolicy.namedZone(berlin, IranTimeMode.FIXED_IRAN, 2026))
        assertEquals(fixed, IranTimePolicy.namedZone(tehran, IranTimeMode.FIXED_IRAN, 2026))
    }

    @Test fun targetTimeUsesSameOffsetInSummerAndWinter() {
        for (month in listOf(1, 7)) {
            val date = LocalDate.of(2026, month, 15)
            val zone = IranTimePolicy.localZone(tehran, IranTimeMode.CORRECT_IRAN_ZONE, date.year)
            assertEquals(date.atTime(4, 0).toInstant(ZoneOffset.UTC), date.atTime(7, 30).atZone(zone).toInstant())
        }
    }

    @Test fun correctionChangesCivilDateAtMidnightButNotInstant() {
        val now = Instant.parse("2026-07-14T20:45:00Z")
        val provider = SepidehTimeProvider(Clock.fixed(now, ZoneOffset.UTC), { berlin }, { IranTimeMode.FIXED_IRAN })
        assertEquals(LocalDate.of(2026, 7, 15), provider.localNow().toLocalDate())
        assertEquals(LocalTime.of(0, 15), provider.localNow().toLocalTime())
        assertEquals(now, provider.instant())
        assertEquals(now, provider.localNow().toInstant())
        assertEquals(now, provider.preview().effective.toInstant())
    }

    @Test fun explicitIranCorrectionDoesNotDoubleCorrectModernClock() {
        val now = Instant.parse("2026-07-15T04:00:00Z")
        val provider = SepidehTimeProvider(Clock.fixed(now, ZoneOffset.UTC), { tehran }, { IranTimeMode.CORRECT_IRAN_ZONE })
        assertEquals(now.atOffset(fixed).toLocalDateTime(), provider.localNow().toLocalDateTime())
        assertEquals(fixed, provider.localNow().offset)
    }
}

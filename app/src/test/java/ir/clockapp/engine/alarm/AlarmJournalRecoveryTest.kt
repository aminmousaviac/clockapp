package ir.clockapp.engine.alarm

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class AlarmJournalRecoveryTest {
    private val session = "profile/2026-12-16"
    private val state = AlarmState(
        nextId = 4,
        alarms = listOf(
            AlarmSpec(id = 1, days = 31, nextAt = 123456L, snoozeAt = 123400L),
            AlarmSpec(id = 2, profileId = "profile", session = session, offsetMinutes = -5,
                enabled = false, checkIndex = 1, checkResponseSeconds = 60),
            AlarmSpec(id = 3, timerDurationMs = 60000L, timerRemainingMs = 40000L,
                timerEndElapsed = 90000L, timerBoot = 2)
        ),
        active = listOf(Occurrence(2, AlarmKind.REGULAR, 123000L, 123001L, 123002L, 55000L, 2)),
        skips = mapOf(session to 2),
        closedSessions = setOf("profile/2026-12-15")
    )
    private val encoded = AlarmJournalCodec.encode(state)

    @Test fun legacyShapeRoundTripsWithoutDroppingFields() {
        assertEquals(state, AlarmJournalCodec.decode(encoded))
    }

    @Test fun validPrimaryWinsOverOlderMirror() {
        val older = AlarmJournalCodec.encode(AlarmState())
        val result = AlarmJournalCodec.recover(encoded, older)
        assertEquals(AlarmJournalCodec.Source.PRIMARY, result.source)
        assertEquals(state, result.state)
    }

    @Test fun corruptPrimaryRecoversFullMirrorIncludingActiveAndBudget() {
        val result = AlarmJournalCodec.recover("{broken", encoded)
        assertEquals(AlarmJournalCodec.Source.MIRROR, result.source)
        assertEquals(encoded, result.raw)
        assertEquals(state, result.state)
    }

    @Test fun missingPrimaryRecoversMirror() {
        assertEquals(state, AlarmJournalCodec.recover(null, encoded).state)
    }

    @Test fun invalidatedMirrorCannotReplayOldOccurrences() {
        assertThrows(AlarmJournalUnavailableException::class.java) {
            AlarmJournalCodec.recover("{broken", encoded, mirrorReady = false)
        }
        assertThrows(AlarmJournalUnavailableException::class.java) {
            AlarmJournalCodec.recover(null, null, mirrorReady = false)
        }
        assertEquals(state, AlarmJournalCodec.recover(encoded, "bad", mirrorReady = false).state)
    }

    @Test fun oneMalformedAlarmDoesNotSilentlyDeleteOtherAlarms() {
        val damaged = JSONObject(encoded)
        damaged.getJSONArray("alarms").getJSONObject(1).put("hour", 99)
        assertEquals(state, AlarmJournalCodec.recover(damaged.toString(), encoded).state)
        assertThrows(AlarmJournalUnavailableException::class.java) {
            AlarmJournalCodec.recover(damaged.toString(), null)
        }
    }

    @Test fun duplicateIdsAndOrphanActiveAreRejected() {
        val duplicate = JSONObject(encoded)
        duplicate.getJSONArray("alarms").getJSONObject(1).put("id", 1)
        assertThrows(AlarmJournalUnavailableException::class.java) {
            AlarmJournalCodec.recover(duplicate.toString(), null)
        }
        val orphan = JSONObject(encoded)
        orphan.getJSONArray("active").getJSONObject(0).put("id", 99)
        assertThrows(AlarmJournalUnavailableException::class.java) {
            AlarmJournalCodec.recover(orphan.toString(), null)
        }
    }

    @Test fun bothUnreadableAreNotAnEmptyJournal() {
        assertThrows(AlarmJournalUnavailableException::class.java) {
            AlarmJournalCodec.recover("not-json", "{bad")
        }
    }

    @Test fun firstInstallCanStartEmptyAndBadMirrorCannotOverrideGoodPrimary() {
        assertEquals(AlarmJournalCodec.Source.EMPTY, AlarmJournalCodec.recover(null, null).source)
        assertEquals(AlarmState(), AlarmJournalCodec.recover(null, null).state)
        assertEquals(state, AlarmJournalCodec.recover(encoded, "bad").state)
    }

    @Test fun oldOptionalFieldsStillDecode() {
        val old = JSONObject(encoded)
        old.remove("skips"); old.remove("closedSessions")
        val item = old.getJSONArray("alarms").getJSONObject(0)
        item.remove("timerDuration"); item.remove("timerRemaining"); item.remove("timerEndElapsed"); item.remove("timerBoot")
        val restored = AlarmJournalCodec.decode(old.toString())
        assertEquals(state.alarms.first(), restored.alarms.first())
        assertTrue(restored.skips.isEmpty())
        assertTrue(restored.closedSessions.isEmpty())
    }
}

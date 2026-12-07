package ir.clockapp.engine.challenge
import org.junit.Assert.*
import org.junit.Test

class ChallengePlaylistTest{
    @Test fun snapshotRemainsIndependent(){
        val cfg=ChallengeConfig(listOf(ChallengeKind.MATH,ChallengeKind.QR),ChallengeMode.COMBINED,
            qrIds=listOf("q1","q2"),qrMode=QrMode.COUNT,qrCount=2,roundsByKind=mapOf(ChallengeKind.MATH to 3))
        val playlist=ChallengePlaylist("p","Morning",cfg)
        val snapshot=playlist.snapshot()
        assertEquals("p",snapshot.sourcePlaylistId)
        assertFalse(playlist.differsFrom(snapshot))
        val edited=playlist.copy(config=cfg.copy(qrCount=1,roundsByKind=mapOf(ChallengeKind.MATH to 1)))
        assertTrue(edited.differsFrom(snapshot))
        assertEquals(2,snapshot.qrCount)
        assertEquals(3,snapshot.roundsFor(ChallengeKind.MATH))
        assertEquals(cfg,snapshot.copy(sourcePlaylistId=null))
        assertFalse(playlist.copy(name="Renamed").differsFrom(snapshot))
        assertNotEquals(snapshot.sourcePlaylistId,playlist.copy(id="copy").snapshot().sourcePlaylistId)
    }
    @Test fun sourceIsAdditive(){
        val cfg=ChallengeConfig(listOf(ChallengeKind.MATH))
        assertEquals(cfg,ChallengeOverrides.read(org.json.JSONObject(),cfg))
        val snapshot=ChallengePlaylist("id","Morning",cfg).snapshot()
        assertEquals(snapshot,ChallengeOverrides.read(ChallengeOverrides.write(org.json.JSONObject(),snapshot),cfg))
    }
}

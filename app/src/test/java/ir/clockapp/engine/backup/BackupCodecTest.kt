package ir.clockapp.engine.backup
import ir.clockapp.core.model.*
import ir.clockapp.engine.calendar.*
import ir.clockapp.engine.alarm.*
import ir.clockapp.engine.challenge.*
import ir.clockapp.engine.music.*
import ir.clockapp.engine.smartwake.*
import org.junit.Assert.*
import org.junit.Test
class BackupCodecTest{
    @Test fun roundTrip(){
        val cfg=ChallengeConfig(listOf(ChallengeKind.MATH))
        val p=WakeProfile("p","Work")
        val song=Track("content://media/1","Song","Artist","Album","Music",120000)
        val data=BackupData(AppSettings(AppLanguage.FA,AppTheme.AMOLED,true),ClockOptions(),listOf("Asia/Tehran"),
            listOf(SavedAlarm(AlarmSpec(hour=7),"Alarm","music",cfg)),listOf(SavedProfile(p,cfg,ChallengeConfig())),
            listOf(Playlist("music","Morning",listOf(PlaylistEntry(song,ClipRule(SegmentMode.FIRST))))),emptyList())
        val encoded=BackupCodec.encode(data)
        assertFalse(encoded.contains("content://"))
        val restored=BackupCodec.decode(encoded)
        assertEquals(data.settings,restored.settings);assertEquals(data.alarms,restored.alarms)
        assertEquals(data.profiles,restored.profiles);assertEquals("Song",restored.playlists.single().entries.single().track.title)
        assertEquals("unlinked:0",restored.playlists.single().entries.single().track.uri)
    }
    // Version 2 was introduced by R07; reject an unknown future version instead.
    @Test(expected=IllegalArgumentException::class)fun unsupported(){BackupCodec.decode("{\"format\":\"clockapp-backup\",\"version\":3}")}
    @Test fun supportedVersions(){
        val d=BackupData(AppSettings(setupSeen=true),ClockOptions(),emptyList(),emptyList(),emptyList(),emptyList(),emptyList())
        val current=org.json.JSONObject(BackupCodec.encode(d))
        assertEquals(2,current.getInt("version"))
        assertEquals(d,BackupCodec.decode(current.toString()))
        // Simulate the version-1 shape: no R06/R07 optional appearance fields.
        current.put("version",1)
        listOf("custom","ring","images","widgetStyles").forEach{current.remove(it)}
        val clock=current.getJSONObject("clock")
        listOf("face","gap","corner","margin","animationMs").forEach{clock.remove(it)}
        assertEquals(d,BackupCodec.decode(current.toString()))
    }
    @Test fun challengePlaylistRoundTrip(){
        val template=ChallengePlaylist("p","Morning",ChallengeConfig(listOf(ChallengeKind.MATH,ChallengeKind.QR),
            ChallengeMode.COMBINED,qrIds=listOf("q1","q2"),qrMode=QrMode.COUNT,qrCount=2))
        val data=BackupData(AppSettings(setupSeen=true),ClockOptions(),emptyList(),
            listOf(SavedAlarm(AlarmSpec(hour=7),"Alarm",null,template.snapshot())),emptyList(),emptyList(),emptyList(),
            challengePlaylists=listOf(template))
        val restored=BackupCodec.decode(BackupCodec.encode(data))
        assertEquals(data.challengePlaylists,restored.challengePlaylists)
        assertEquals(data.alarms,restored.alarms)
        val legacy=org.json.JSONObject(BackupCodec.encode(data))
        legacy.remove("challengePlaylists")
        assertTrue(BackupCodec.decode(legacy.toString()).challengePlaylists.isEmpty())
    }
    @Test fun qrRequiresActivation(){
        val q=QrTarget("q","Kitchen","clockapp:qr:v1:123e4567-e89b-12d3-a456-426614174000",true)
        val d=BackupData(AppSettings(),ClockOptions(),emptyList(),emptyList(),emptyList(),emptyList(),listOf(q))
        assertFalse(BackupCodec.decode(BackupCodec.encode(d)).qr.single().active)
    }
}

package ir.clockapp.engine.backup

import ir.clockapp.engine.music.*

/** Restore never trusts source URIs, and unresolved entries remain repairable in playlist maintenance. */
object BackupPolicy{
    data class Relinked(val entries:List<PlaylistEntry>,val missing:Int)
    fun relink(p:Playlist,library:List<Track>,newId:String):Relinked{
        fun fingerprint(t:Track)=listOf(t.title,t.artist,t.album,t.folder,t.durationMs.toString())
        val matches=library.groupBy(::fingerprint)
        val used=hashSetOf<String>()
        var missing=0
        val entries=p.entries.mapIndexed{i,e->
            val match=matches[fingerprint(e.track)]?.singleOrNull()?.takeIf{used.add(it.uri)}
            if(match!=null)e.copy(track=match)else{
                missing++
                e.copy(track=e.track.copy(uri="unlinked:$newId:$i"))
            }
        }
        return Relinked(entries,missing)
    }
    /** Decode before opening the destination, so an invalid export cannot replace a valid file. */
    fun verifiedBytes(data:BackupData):ByteArray{
        val raw=BackupCodec.encode(data)
        val bytes=raw.toByteArray(Charsets.UTF_8)
        require(bytes.size<=BackupCodec.MAX_BYTES){"Backup exceeds size limit"}
        BackupCodec.decode(raw)
        return bytes
    }
}

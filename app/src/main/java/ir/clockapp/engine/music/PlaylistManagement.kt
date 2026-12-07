package ir.clockapp.engine.music

object PlaylistManagement{
    /** First playlist wins duplicate URI; freeze inherited rules to preserve the original clips. */
    fun merge(id:String,name:String,lists:List<Playlist>):Playlist{
        require(lists.size>=2&&name.isNotBlank())
        val first=lists.first()
        val entries=lists.flatMap{p->p.entries.map{it.copy(rule=p.rule(it))}}.distinctBy{it.track.uri}
        require(entries.isNotEmpty()&&entries.size<=2000)
        return Playlist(id,name,entries,first.defaultRule,first.order,first.endBehavior)
    }
    fun replace(p:Playlist,oldUri:String,track:Track):Playlist{
        require(p.entries.any{it.track.uri==oldUri})
        require(track.durationMs>0&&p.entries.none{it.track.uri==track.uri&&it.track.uri!=oldUri})
        return p.copy(entries=p.entries.map{if(it.track.uri==oldUri)it.copy(track=track)else it})
    }
    fun effectiveDuration(p:Playlist):Long=p.entries.sumOf{e->
        if(e.track.durationMs<=0)0 else p.rule(e).resolve(e.track.durationMs,kotlin.random.Random(0)).let{it.endMs-it.startMs}
    }
}

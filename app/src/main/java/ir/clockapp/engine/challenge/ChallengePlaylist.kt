package ir.clockapp.engine.challenge

/** A library template, never a live dependency of an alarm. */
data class ChallengePlaylist(val id:String,val name:String,val config:ChallengeConfig){
    init {
        require(id.isNotBlank()&&id.length<=200&&name.isNotBlank()&&name.length<=100)
        require(config.enabled&&config.sourcePlaylistId==null)
    }
    fun snapshot():ChallengeConfig=ChallengeEditing.normalized(config).copy(sourcePlaylistId=id)
    fun differsFrom(saved:ChallengeConfig):Boolean=snapshot()!=ChallengeEditing.normalized(saved)
}

package ir.clockapp.engine.challenge

/** Explicitly selecting one task changes only its composition. Existing per-kind settings are kept. */
object QuickChallenge {
    fun select(current:ChallengeConfig,kind:ChallengeKind):ChallengeConfig =
        current.copy(kinds=listOf(kind),mode=ChallengeMode.SINGLE,sourcePlaylistId=null)
    fun needsSetup(config:ChallengeConfig,activeQr:Set<String>):Boolean =
        !ChallengeEditing.valid(config,activeQr)
}

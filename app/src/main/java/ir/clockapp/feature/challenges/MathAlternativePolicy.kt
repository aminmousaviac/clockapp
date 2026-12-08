package ir.clockapp.feature.challenges
import ir.clockapp.engine.challenge.ChallengeKind
internal fun mathAlternativeAllowed(enabled:Boolean,kind:ChallengeKind)=enabled&&(kind==ChallengeKind.STEPS||kind==ChallengeKind.QR)

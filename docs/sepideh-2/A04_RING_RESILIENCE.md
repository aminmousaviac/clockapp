# A04 — Ring, challenge and scheduling resilience (checkpoint)

Based on A02 implementation commit a8b70fb748efd3c52ce7a8c79a202c692084a303. Owner requested continuing development without waiting for every CI run; full regression/device gates remain Q01/Q02, targeted CI remains automatic.

## Implementation
- R04: WakeSchedule.conflicts skips duplicate rows only when profile ID AND target date match. Distinct dates for the same alarm may overlap due to date overrides around midnight. Added direct overlap and realistic override tests.
- R05: save step count using rememberSaveable; step-counter re-registration takes a new baseline while retaining already observed progress; no movement while unregistered is inferred, counter reset/NaN does not decrease or fabricate steps, cap at target. RingActivity requested/solved flags persist within occurrence token across Activity recreation. Memory reveal uses a monotonic saved deadline and flag instead of restarting reveal on recreation. Three pure JVM tests for progress/deadline. Existing QR, typing, puzzle and math behavior preserved.
- Audio: audio-focus setup, unlock check and local music permission check are guarded; failures fall through to system/built-in tone instead of aborting alarm setup. Alarm MusicPlayer reports readiness only when actually in playing state (not merely buffered/READY); existing startup watchdog can then fall back if playback never starts. Preview semantics unchanged.
- No new hardware permission; no new emergency-stop bypass; keep existing ring authorization and audio ownership. A03 integration intentionally separate.

## Validation / remaining
CI pending for combined implementation. Source review and tests authored; no Android runtime or physical test here. Rotation/recreation while challenge active, permission removal, hardware step counter, media startup/stall/route, locked screen, Doze, simultaneous timers and alarm queue need Q01/Q02 acceptance. Review RingService timeout/refresh on journal errors and actual A02 fault boundaries; do not claim complete system reliability from JVM tests. No official release.


## CI checkpoint — 2026-12-15
Automated CI for A02/A04 combined head f6964e5 succeeded: https://github.com/aminmousaviac/clockapp/actions/runs/49604216208 . The subsequent A03 integrated head 2d33f47 also passed: https://github.com/aminmousaviac/clockapp/actions/runs/49605535332 . PR #1 was merged by fast-forward to the verified head without force. Physical acceptance, fault injection and remaining review documented above are still outstanding; no claim of real device verification.

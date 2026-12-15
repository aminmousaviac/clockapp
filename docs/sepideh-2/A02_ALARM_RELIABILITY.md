# A02 — Alarm reliability checkpoint 1 (2026-12-15)

Status: IN PROGRESS. A01 verified; base 40c6c8dd3a994c5ec617b0bd33b54acecb8901ce. This checkpoint implements the first part of R02, not the whole A02. R03 remains open.

## Verified source findings
- AlarmStorage.read parsed one JSON string directly; a malformed record or unknown enum could prevent the entire journal from reading.
- AlarmEngine.saveProfile writes main challenge, check challenge, profile, clears materialized slots, then reconciles. ChallengeStore.save separately commits credential config and device-protected flag; WakeStore.save separately commits private metadata and operational profiles. Process death or I/O errors between writes can leave a mixed profile and stale slots.
- AlarmEngine is the serialized writer, no multi-process manifest. Device-protected journal must remain authoritative; private titles/audio paths/QR configs must not be copied there. Preserve token-based claim, wake checks, timers, snooze and closed-session data.

## Implemented checkpoint
- Extracted existing v1 JSON codec without changing keys or format. Strict whole-snapshot validation (IDs, next ID, active references/tokens, skip counters, profile session date). Existing optional fields retain their legacy defaults.
- Separate device-protected SharedPreferences mirror, populated from a successfully decoded primary on first read and updated after successful primary writes. Primary takes precedence; invalid/missing primary uses validated ready mirror, logs and attempts repair. Neither valid copy: throw a specific exception, do not replace corrupt records with an empty schedule. Both absent and no invalidation marker: original first-install behavior.
- Before a primary write, commit ready=false in the mirror; after successful primary commit, copy new snapshot and ready=true together. Invalidated mirrors are never used to replay old consumed/deleted occurrences. If primary write fails, attempt to restore prior value, leaving mirror invalid. If redundant refresh fails, do not falsely report committed primary as failed; attempt to keep mirror invalid. Old alarm_journal_v1 unchanged; no schema or package/version bump. Mirror contains only the same operational journal, no additional private data.
- Added ten JVM tests for legacy round-trip, recovery precedence, invalid/missing primary, invalidated mirror, malformed entry, duplicate/orphan identifiers, both corrupt, initial empty and optional fields. CI not yet verified.

## Limits / remaining work
- The mirror is not an independent scheduling source. Separate files cannot be committed atomically. Invalidating before write deliberately prefers fail-closed to stale replay when both current primary and valid mirror are unavailable. A failed SharedPreferences disk commit can affect in-memory values; this checkpoint uses best-effort rollback/invalidations but does not prove durability under power loss. Both files physically lost are indistinguishable from first install. Need fault-injection tests at persistence boundaries, explicit unrecoverable storage state in user/health UI and safe handling in boot/receiver/activity; a thrown exception currently can interrupt callers. Measure extra synchronous writes/latency; real Android Direct Boot/process-kill tests required. No claim of complete R02.
- R03: design durable resumable profile update with a narrow transaction scoped to edited profile; preserve credential-only fields in credential storage and direct-boot scheduling consistency. Inspect all callers (UI/backup/legacy). Validate before mutation. Recovery must run before materializing or claiming affected slots; avoid lock inversion, preserve old/new atomicity or explicit roll-forward, ensure no stale active session resurrected. Reconcile Android PendingIntents from journal after commit and account for schedule permission failures; never claim scheduling success on false.
- Do not do broad Room migration here (A05), DST/holiday changes (A03) or challenge lifecycle fixes (A04).
- Next: verify current CI, inspect receiver and app startup failure handling, implement remaining R02/R03 and add fault-injection/transaction tests. Physical alarm acceptance remains Q01/Q02.

Test commands: gradle :app:testDebugUnitTest :app:lintDebug :app:lintRelease :app:assembleDebug :app:assembleRelease (CI). No local Android build claimed.

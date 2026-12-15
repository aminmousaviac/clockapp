# A03 — time policy checkpoint 1

Status: IN PROGRESS on isolated task branch sepideh/v2.0.0-a03-time, based on A02 checkpoint 4c033c201881c124f91d64354a3f3e92885532ce. Owner authorized independent A03 work while A02 CI 49601651729 was in progress. Do not mark A02 or A03 complete. Branch-local CI is enabled; integration CI is not canceled by this branch.

## Implemented
- Pure IranTimePolicy / SepidehTimeProvider: follow-device default, opt-in Iran named-zone correction, opt-in fixed Iran local clock; fixed UTC+03:30 for post-2022 Iran, explicit foreign zones unaffected, old tzdb detection across all months and next year, preview comparing device/effective times. Clock injectable; no change to system time, no new permission/network. Eight JVM tests.
- Holiday registry explicitly distinguishes scheduling years 1405–1406, historical display-only and unknown. Wake holiday rule delegates to registry; existing behavior and dates unchanged. Dataset revision and test added. No new holiday dates claimed or invented.
- No setting is enabled and no live alarm/clock/widget time path is switched in this checkpoint. Pure policy is not yet a user-visible capability. No owner-signed build or physical testing.

## Integration required after A02
1. Add confirmed opt-in preference in device-protected store (accessible before first unlock); default FOLLOW_DEVICE, explicit preview/warning, no silently overriding other zones. Persist mode, expose diagnostics, reconcile and refresh affected schedules on changes. Failure must not falsely show armed status; backup/restore opt-in policy.
2. Inventory every ZoneId.systemDefault/Instant.now/System.currentTimeMillis use and classify: civil scheduling/display uses policy, monotonic timer/stopwatch/wake-check durations remain elapsed time, events recorded as actual epoch. Resolve target year and midnight consistently; historical data uses historical rule. Prayer engine place zone, world-clock conversion and RemoteViews TextClock require special adapters (fixed-offset support must be tested). Do not use global JVM TimeZone.setDefault or change system time.
3. Reconcile normal/dated/smart alarms, forecasts, reminders, calendar, prayer, widgets, history and mission day boundaries. Test summer/winter, old tzdb, modern tzdb, travel, year rollover, midnight, boot before unlock, no double correction and mode switch with active alarms. Explicit foreign cities remain independent. Warn that bad absolute device time cannot be corrected offline.
4. Holiday coverage UI: when SKIP/ALTERNATE enabled and unsupported year reached, show clear warning in editor/forecast/health; no guessed holiday suppression. Source/version new annual data before expanding registry; Friday is user-defined independent behavior. R07 remains open until UI coverage warning verified.
5. Review branch diff; integrate only after A02 persistence contract is complete and verified. Run full CI on resulting integration HEAD. Physical device acceptance Q01/Q02.

Test status: new tests authored, CI not yet verified. No local Android build claimed.

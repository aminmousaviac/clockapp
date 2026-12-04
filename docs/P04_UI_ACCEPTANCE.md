# P04 UI acceptance
Use Android 8–15 where available; Samsung three-button and gesture navigation, portrait and landscape, default and 1.5–2x text scaling, open and closed keyboard.
- Challenge settings: select all modes, change difficulty and rounds, scroll to save; verify pinned action on tall screen and reachable in-content action on compact screen; practice math and typing with keyboard; return preserves draft.
- QR: create with keyboard, print/PDF and scan/activate in nested dialog; camera controls and return reachable.
- Alarm sound picker: select a single song or many songs, search while IME visible, scroll filters/results, continue, edit clip, save and return to alarm; playlist persists, alarm only changes on save.
- Music tab: large library, filter, bulk select, review, reorder, edit clip and save; all footer actions visible or scrollable; no nested unbounded lazy layout.
- Alarm editor: time, weekdays at large text, music, advanced, appearance, check, exceptions, save at top/bottom.
- Clock and widget config: analog/digital, HEX keyboard, save, cancel; desk in landscape with large text.
- Ring: normal/smart, check prompt, math/typing/QR, keyboard, 5x5 memory, emergency path. Confirm no scheduling, authorization, audio or wake-check regressions.
- Backup, settings, onboarding and insights: scroll to bottom with gesture and three-button navigation.
Pass criteria: no button overlaps system bars or keyboard, no inaccessible action, no accidental double activation, no truncated essential text, draft retained on return. Automated policy tests cover breakpoint; actual device tests still required.

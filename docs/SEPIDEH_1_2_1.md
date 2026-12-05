# Sepideh 1.2.1 pre-store hardening

Base: public test release 1.2.0, commit 1ff40e9c. The public release/tag remains immutable.

- R09 — system bar / primary action safety. Full-page dialogs explicitly edge-to-edge and resize for IME. Native root system bar and cutout insets merged with Compose insets, plus guarded minimum (56dp in dialogs, 48dp in normal nonimmersive windows). Main Scaffold consumes insets; navigation bar also uses guarded bottom insets. Native IME height merged with Compose IME insets. Compact lazy pages offer action before results and at end; roomy pages use guarded footer. Remove duplicate alarm-sound wizard header. Ring success and world clock scroll reachability. Existing immersive desk clock remains immersive with extra vertical spacing. Unit guard tests.
- R10 — time until next alarm popup: pending.
- R11 — owner-controlled permanent signing, upgrade acceptance: pending. Existing debug signatures may differ; no production signing key generated.
- R12 — Myket listing finalization, screenshots, signed release and device acceptance: pending.

R09 verification: automated CI required, and reproduce actual Samsung three-button navigation in the exact reported path (Alarms > sound > create playlist > select six tracks > continue). Button must be fully visible/tappable, with system buttons separated. Also test Music tab select/review/clip, challenge and QR setup/activation, clock/widget config, alarm editor and profiles, backup/onboarding, ring math and typing with IME open, small landscape, 1.5–2x font, gesture and three-button navigation. No claim of physical verification until tested. No alarm logic or signing changes in R09.

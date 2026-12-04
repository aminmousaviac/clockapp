# Sepideh 1.2.0 development plan

Base: verified 1.1.2 (2418c0ac). Source branch sepideh/v1.2.0. No production publish until final P05.

- P01 — Single-page challenge selection and settings: implemented. Independent difficulty and round counts for each selected kind in single/combined modes. Random retains existing per-stage selection and shared total count, each kind has its own difficulty. Legacy configs without overrides retain shared settings and round-robin sequence. QR selection, ordering, example problems/phrases, practice and save available from same editor. Optional persisted override fields in preferences, saved state and backups; defaults migrate without losing prior settings. Dialog uses platform-fitted system bars and keyboard, save/return actions in scrollable content with bottom space.
- P02 — implemented: four arithmetic levels with multiple templates and exact integer division; 320 distinct generated phrases per language (80/level); bounded local recent-prompt cache for math, typing, memory and puzzle, separate practice/alarm history; memory grid 3–5 and display time automatic or 1–15 seconds; solvable puzzle grading by Manhattan distance. Existing backup fields remain compatible. User-defined phrases are not included in this stage. CI/device verification pending.
- P03 — implemented: prominent sound card directly after repeat days; full-screen source picker (system, built-in Sepideh, single local song, existing or newly created playlist); reuses existing library filtering and clip editor; preview capped at 15 seconds and stopped by alarm gate; advanced settings collapsed by default with all prior controls preserved. Single songs use reusable one-track playlists, intentionally saved in music library before alarm save. CI and physical device verification pending.
- P04 — Systematic inset, scroll, accessibility and device layout audit: pending.
- P05 — CI, device acceptance and Myket release signing/privacy materials: pending.

P01 adds unit tests for per-kind counts, difficulty, legacy sequence and codec compatibility. Actual UI/device behavior remains unverified until build and physical acceptance.

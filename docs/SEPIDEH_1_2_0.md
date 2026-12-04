# Sepideh 1.2.0 development plan

Base: verified 1.1.2 (2418c0ac). Source branch sepideh/v1.2.0. No production publish until final P05.

- P01 — Single-page challenge selection and settings: implemented. Independent difficulty and round counts for each selected kind in single/combined modes. Random retains existing per-stage selection and shared total count, each kind has its own difficulty. Legacy configs without overrides retain shared settings and round-robin sequence. QR selection, ordering, example problems/phrases, practice and save available from same editor. Optional persisted override fields in preferences, saved state and backups; defaults migrate without losing prior settings. Dialog uses platform-fitted system bars and keyboard, save/return actions in scrollable content with bottom space.
- P02 — Larger math/typing banks, challenge variation and additional difficulty options: pending.
- P03 — Simplified alarm creation, direct audio and playlist selection: pending.
- P04 — Systematic inset, scroll, accessibility and device layout audit: pending.
- P05 — CI, device acceptance and Myket release signing/privacy materials: pending.

P01 adds unit tests for per-kind counts, difficulty, legacy sequence and codec compatibility. Actual UI/device behavior remains unverified until build and physical acceptance.

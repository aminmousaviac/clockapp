# Sepideh | سپیده

Native, offline Android alarm, clock and personal time management. Stable release: [v1.4.1](https://github.com/aminmousaviac/clockapp/releases/tag/v1.4.1). This branch, `sepideh/v2.0.0`, is the integration branch for the planned 2.0 update, not a released version. The Q01/Q02 candidate declares 2.0.0 / 24; physical acceptance remains pending and the stable published release is still 1.4.1.

## Start here for Sepideh 2.0
- [Current development checkpoint / next part](docs/sepideh-2/STATUS.md)
- [Combined Q01/Q02 release candidate acceptance](docs/sepideh-2/Q01_Q02_ACCEPTANCE.md)
- [Master Blueprint (FA)](docs/sepideh-2/MASTER_BLUEPRINT.fa.md)
- [Baseline features and regression contract](docs/sepideh-2/BASELINE.md)
- [A01 repository, build and release policy](docs/sepideh-2/A01_FOUNDATION.md)
- [Developer and agent instructions](AGENTS.md)

The primary product goal is simpler UX in every screen, while preserving alarm reliability and building complete offline features. Do not use the historical publishing branches as source.

## Existing documentation
- [Architecture](docs/ARCHITECTURE.md), [product specification](docs/PRODUCT_SPEC.md), [design system](design-system/clock-app/MASTER.md), [test plan](docs/TEST_PLAN.md)
- [Alarm engine](docs/ALARM_ENGINE.md), [smart wake](docs/SMART_WAKE.md), [challenges](docs/CHALLENGES.md), [music engine](docs/MUSIC_ENGINE.md)
- [Clock and tools](docs/CLOCK_TOOLS.md), [calendar](docs/CALENDAR_F03.md), [prayer](docs/PRAYER_ENGINE.md), [insights and backup](docs/INSIGHTS_BACKUP.md), [changelog](docs/CHANGELOG.md)

## Build
JDK 17, Android SDK 35 / build-tools 35.0.0, Gradle 8.9 (no wrapper in baseline).
`gradle --no-daemon --max-workers=1 :app:testDebugUnitTest :app:lintDebug :app:lintRelease :app:assembleDebug :app:assembleRelease`

`bash scripts/test-release-verifier.sh` exercises signature-verifier rejection paths without a private key. CI artifacts are debug-signed or unsigned only, not owner-signed releases. Physical device acceptance and upgrade testing are separate. No official release before Q02 and explicit owner approval.

Created ByJavad.

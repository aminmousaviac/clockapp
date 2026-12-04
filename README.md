# Clock App

Native, offline Android alarm and clock. Current source milestone: P07 / 0.7.0 (insights, backup and final feature integration; build and device validation deferred).

- [Product specification](docs/PRODUCT_SPEC.md)
- [Architecture](docs/ARCHITECTURE.md)
- [Roadmap](docs/ROADMAP.md)
- [Test plan](docs/TEST_PLAN.md)
- [Alarm engine](docs/ALARM_ENGINE.md)
- [Music engine](docs/MUSIC_ENGINE.md)
- [Smart wake engine](docs/SMART_WAKE.md)
- [Challenge engine](docs/CHALLENGES.md)
- [Clock and time tools](docs/CLOCK_TOOLS.md)
- [Insights and backup](docs/INSIGHTS_BACKUP.md)
- [Changelog](docs/CHANGELOG.md)

Build with JDK 17, Android SDK 35 and Gradle 8.9: `gradle :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`.
CI is manual (Actions > Android CI > Run workflow) by user agreement; build/test/installation verification is deferred to P08. Never use an unverified build as the sole alarm.

# Clock App

Native, offline Android alarm and clock. Current development milestone: R08 / 1.1.0 (redesign branch; verification pending). Stable 1.0.0 remains on main.

- [Product specification](docs/PRODUCT_SPEC.md)
- [Architecture](docs/ARCHITECTURE.md)
- [Roadmap](docs/ROADMAP.md)
- [Redesign roadmap](docs/REDESIGN_ROADMAP.md)
- [Midnight design system](design-system/clock-app/MASTER.md)
- [Test plan](docs/TEST_PLAN.md)
- [Alarm engine](docs/ALARM_ENGINE.md)
- [Music engine](docs/MUSIC_ENGINE.md)
- [Smart wake engine](docs/SMART_WAKE.md)
- [Challenge engine](docs/CHALLENGES.md)
- [Clock and time tools](docs/CLOCK_TOOLS.md)
- [Insights and backup](docs/INSIGHTS_BACKUP.md)
- [Changelog](docs/CHANGELOG.md)

Build with JDK 17, Android SDK 35 and Gradle 8.9: `gradle :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`.
R08 CI on redesign branch: unit tests, lint, debug APK and signature verification. No automatic public release. Physical device acceptance pending. Created ByJavad.

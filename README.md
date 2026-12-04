# Clock App

Native, offline Android alarm and clock. Current development milestone: R01 / 1.1.0-r01 (redesign branch; CI and physical acceptance pending). Stable 1.0.0 remains on main.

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
Redesign CI checks compile, unit tests, lint and debug artifact; no prerelease published until R08. Created ByJavad.

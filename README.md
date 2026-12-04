# Clock App

Native, offline Android alarm and clock. Current source milestone: P08 / 1.0.0 (device-test candidate; CI and physical acceptance pending).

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
P08: CI runs on main pushes and manual dispatch. Successful CI uploads the debug-signed APK and creates a test prerelease. Physical acceptance remains pending; never rely on this as the sole alarm before testing. Debug signing cache may expire; back up settings before updating.

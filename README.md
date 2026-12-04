# Clock App

Native, offline Android alarm and clock. Current milestone: P01 / 0.1.0 (foundation, not a working alarm yet).

- [Product specification](docs/PRODUCT_SPEC.md)
- [Architecture](docs/ARCHITECTURE.md)
- [Roadmap](docs/ROADMAP.md)
- [Test plan](docs/TEST_PLAN.md)
- [Changelog](docs/CHANGELOG.md)

Build with JDK 17, Android SDK 35 and Gradle 8.9: `gradle :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`.
CI creates an internal debug APK artifact. Physical-device acceptance is deferred to v1.0.0 by agreement. Never use an intermediate build as the sole alarm.

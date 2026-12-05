# R11 — permanent signing and upgrade policy

## Verified incident
CI run 47406392177, v1.1.2: signer SHA-256 05de99b0bf1da92c813b6ba43bd0a40560e16d172d0f8e3d1713e68bff9edc17
CI run 47428103632, v1.2.0: signer SHA-256 38c9c5611a4a8e69dbd4dd7931b029e45a80ce21876b3e5f3b1780145314b9a6

These are distinct debug certificates, despite an identical application ID and increasing versionCode. GitHub cache scope and eviction do not provide a permanent signing identity. No promise of upgrade compatibility is made for debug artifacts.

## Owner-controlled initialization
Use a trusted local machine with Java 17, Gradle 8.9, Android SDK 35/build-tools 35.0.0, Bash and OpenSSL. Clone the repo and check out sepideh/v1.2.1. Run:
```bash
bash scripts/init-release-key.sh
```
The script creates the key outside the repo at ~/.sepideh-signing/sepideh-release.jks only if no key and no existing pin are present. Choose strong passwords interactively. Back up the key in two secured locations and keep passwords in a password manager. Commit only release-signing.sha256, the public certificate fingerprint. Never commit or send the keystore, passwords, or private key. A missing original key is not a reason to create a different one after publication.

```bash
bash scripts/build-release.sh
# On later releases optionally pass the previous OFFICIAL APK (absolute path)
bash scripts/build-release.sh /absolute/path/to/previous-official.apk
```
The signed output is dist/official/Sepideh-release.apk. Gradle rejects a mismatched pinned certificate or incomplete signing configuration. Verification rejects unsigned/debuggable APKs, wrong package, Internet permission, unexpected/multiple signers, and non-increasing versionCode when previous official APK is supplied. CI only builds unsigned release and clearly labeled debug test artifacts; it never receives production credentials. Windows Git Bash can use the same scripts with SDK/Java/Gradle on PATH and ANDROID_HOME configured. Myket and other stores must receive the same owner-signed APK identity (verify each store's delivery signature before assuming cross-store updates). Do not publish CI test APKs as production.

## Migration from the public test versions
There is no supported transparent upgrade from arbitrary debug certs to a new permanent cert. Export backup first, export history separately if wanted, then uninstall debug, install the first official release, import disabled copies, reactivate QR and relink tracks, re-enable alarms, test alarm permissions and recreate widgets if needed. Exported history is not imported. This is a one-time migration, not a way to bypass Android signature checks.

## Acceptance
- Compare pinned SHA-256 against actual official APK and record certificate fingerprint and versionCode.
- Install official baseline on a physical test phone; create a test alarm/profile, challenge, playlist and widget.
- Build later version with larger versionCode and same cert; run verify-release.sh with both APKs.
- On the test device run adb install -r <new official APK> (no uninstall, no clearing data). Verify existing settings and alarms, widget, reboot, notification/exact alarm permissions and real alarm behavior.
- Do not use any command to uninstall or clear production user data as part of this test.
- Owner generated permanent JKS on Android on 2026-12-05; certificate SHA-256 pin recorded in release-signing.sha256: 842f249565cbfa59aae6661a60649884c4f518402922ec10f5505fe96288a01c. RSA 3072, alias sepideh, expires 2054-04-22. No private key/password received or stored. Backup verification, first signed APK and physical upgrade acceptance remain.
- Phone workflow: CI uploads zipaligned unsigned Release APK, checksum and public certificate pin; owner signs locally using apksigner and checks the signer SHA-256 matches the pin. Never upload private key.

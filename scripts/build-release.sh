#!/usr/bin/env bash
# Owner-local release build. Use bash on macOS/Linux; Windows can use Git Bash
# with the Android SDK and Java/Gradle configured.
set -euo pipefail
umask 077
cd "$(dirname "$0")/.."
export SEPIDEH_KEYSTORE_PATH="$HOME/.sepideh-signing/sepideh-release.jks"
export SEPIDEH_KEY_ALIAS=sepideh
[[ -f "$SEPIDEH_KEYSTORE_PATH" && -f release-signing.sha256 ]] || { echo "Run bash scripts/init-release-key.sh first." >&2; exit 1; }
trap 'unset SEPIDEH_STORE_PASSWORD SEPIDEH_KEY_PASSWORD' EXIT
read -rs -p "Keystore password: " SEPIDEH_STORE_PASSWORD; echo
read -rs -p "Key password: " SEPIDEH_KEY_PASSWORD; echo
export SEPIDEH_STORE_PASSWORD SEPIDEH_KEY_PASSWORD
GRADLE=gradle
if [[ -x ./gradlew ]]; then GRADLE=./gradlew; fi
"$GRADLE" --no-daemon --max-workers=1 :app:testDebugUnitTest :app:lintRelease
"$GRADLE" --no-daemon --max-workers=1 :app:assembleRelease
APK="app/build/outputs/apk/release/app-release.apk"
test -f "$APK"
bash scripts/verify-release.sh "$APK" "${1:-}"
mkdir -p dist/official
cp "$APK" dist/official/Sepideh-release.apk
openssl dgst -sha256 dist/official/Sepideh-release.apk
echo "Verified signed release: dist/official/Sepideh-release.apk"

#!/usr/bin/env bash
# Test rejection behavior with mock SDK outputs. Never requires a private key.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
mkdir -p "$TMP/scripts" "$TMP/sdk/build-tools/35.0.0"
cp "$ROOT/scripts/verify-release.sh" "$TMP/scripts/"
printf '%064d\n' 1 > "$TMP/release-signing.sha256"
export ANDROID_HOME="$TMP/sdk"
cat > "$ANDROID_HOME/build-tools/35.0.0/apksigner" <<'MOCK'
#!/usr/bin/env bash
case "$*" in *invalid-signature*) exit 7;; *wrong-signer*) printf 'Signer #1 certificate SHA-256 digest: %064d\n' 2;; *) printf 'Signer #1 certificate SHA-256 digest: %064d\n' 1;; esac
MOCK
cat > "$ANDROID_HOME/build-tools/35.0.0/aapt" <<'MOCK'
#!/usr/bin/env bash
case "$2" in
 badging)
   pkg=ir.clockapp; code=20
   case "$3" in *wrong-package*) pkg=ir.other;; *older*) code=19;; esac
   printf "package: name='%s' versionCode='%s' versionName='1.2.1'\n" "$pkg" "$code"
   case "$3" in *debuggable*) echo application-debuggable;; esac
   ;;
 permissions)
   case "$3" in *internet*) echo android.permission.INTERNET;; *invalid-permissions*) exit 9;; esac
   ;;
 *) exit 2;;
esac
MOCK
chmod +x "$ANDROID_HOME/build-tools/35.0.0/"*
bash "$TMP/scripts/verify-release.sh" current.apk older.apk
reject(){
 if bash "$TMP/scripts/verify-release.sh" "$@" >/dev/null 2>&1; then
   echo "Unexpected acceptance: $*" >&2
   exit 1
 fi
}
reject wrong-signer.apk
reject wrong-package.apk
reject invalid-signature.apk
reject debuggable.apk
reject internet.apk
reject invalid-permissions.apk
reject current.apk same-version.apk
reject older.apk current.apk
echo "Signing verifier rejection tests passed."

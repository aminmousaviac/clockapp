#!/usr/bin/env bash
# Verify one signed release; optionally compare to the previous official APK.
set -euo pipefail
cd "$(dirname "$0")/.."
SDK_ROOT="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [[ -z "$SDK_ROOT" ]]; then echo "Set ANDROID_HOME" >&2; exit 1; fi
TOOLS="$SDK_ROOT/build-tools/35.0.0"
APK="${1:?Supply signed APK path}"
PREVIOUS="${2:-}"
PIN="$(tr -d '[:space:]' < release-signing.sha256 | tr '[:upper:]' '[:lower:]')"
[[ "$PIN" =~ ^[0-9a-f]{64}$ ]]
verify() {
  local apk="$1" report actual meta perms
  report="$("$TOOLS/apksigner" verify --verbose --print-certs "$apk")" || { echo "APK signature verification failed: $apk" >&2; return 1; }
  actual="$(printf '%s\n' "$report" | sed -n 's/^Signer #1 certificate SHA-256 digest: //p' | tr '[:upper:]' '[:lower:]')"
  [[ "$actual" == "$PIN" ]] || { echo "Unexpected signer: $apk" >&2; exit 1; }
  [[ "$(printf '%s\n' "$report" | grep -c 'certificate SHA-256 digest:')" == "1" ]] || { echo "Expected exactly one signer" >&2; exit 1; }
  meta="$("$TOOLS/aapt" dump badging "$apk")" || return 1
  perms="$("$TOOLS/aapt" dump permissions "$apk")" || return 1
  grep -Fq "package: name='ir.clockapp'" <<< "$meta" || { echo "Wrong application ID" >&2; return 1; }
  if grep -Fq "application-debuggable" <<< "$meta"; then echo "Debug APK rejected" >&2; exit 1; fi
  if grep -Fq "android.permission.INTERNET" <<< "$perms"; then echo "Unexpected Internet permission" >&2; exit 1; fi
  printf '%s\n' "$meta" | sed -n "s/^package:.*versionCode='\([0-9]*\)'.*/\1/p"
}
CURRENT="$(verify "$APK")"
[[ "$CURRENT" =~ ^[0-9]+$ ]]
if [[ -n "$PREVIOUS" ]]; then
  OLD="$(verify "$PREVIOUS")"
  [[ "$OLD" =~ ^[0-9]+$ ]] && (( CURRENT > OLD )) || { echo "versionCode must increase for upgrades" >&2; exit 1; }
  echo "Previous and current official APKs have the same pinned certificate; versionCode $OLD -> $CURRENT."
else
  echo "Verified release versionCode $CURRENT. No previous official APK supplied."
fi
echo "Pinned certificate: $PIN"
echo "Physical installation and upgrade testing still required."

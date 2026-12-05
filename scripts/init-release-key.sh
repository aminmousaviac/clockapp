#!/usr/bin/env bash
# Run only on the publisher's trusted device, never in CI or a public terminal.
set -euo pipefail
umask 077
cd "$(dirname "$0")/.."
KEY_DIR="$HOME/.sepideh-signing"
KEY="$KEY_DIR/sepideh-release.jks"
PIN="$PWD/release-signing.sha256"
mkdir -p "$KEY_DIR"
chmod 700 "$KEY_DIR"
if [[ ! -f "$KEY" ]]; then
  if [[ -e "$PIN" ]]; then
    echo "A release identity is already pinned. Restore its original key; never generate a replacement." >&2
    exit 1
  fi
  keytool -genkeypair -storetype JKS -keystore "$KEY" -alias sepideh -keyalg RSA -keysize 3072 -validity 10000 -dname "CN=Sepideh,O=Sepideh"
else
  echo "Using existing owner key; never overwriting it."
fi
CERT="$(mktemp)"
trap 'rm -f "$CERT"' EXIT
keytool -exportcert -keystore "$KEY" -alias sepideh -file "$CERT"
FP="$(openssl dgst -sha256 "$CERT" | awk '{print tolower($NF)}')"
[[ "$FP" =~ ^[0-9a-f]{64}$ ]]
if [[ -f "$PIN" ]]; then
  [[ "$(cat "$PIN")" == "$FP" ]] || { echo "Existing pin differs. Restore the original key." >&2; exit 1; }
else
  printf '%s\n' "$FP" > "$PIN"
fi
chmod 600 "$KEY"
echo "Public certificate SHA-256: $FP"
echo "Owner key: $KEY"
echo "Back up the key and its password separately in secure offline storage."
echo "Commit ONLY release-signing.sha256, never the keystore or passwords."

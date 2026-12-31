#!/usr/bin/env bash
set -euo pipefail

# Verify BODHI MUSIC release APK metadata, signing status, and SHA-256 checksums.
# Usage: scripts/verify_release_apk.sh [apk_dir]
APK_DIR="${1:-app/build/outputs/apk/prod/release}"
SDK="${ANDROID_HOME:-/opt/android-sdk}"
EXPECTED_PKG="com.dhammaedition.bodhimusic"
EXPECTED_LABEL="BODHI MUSIC"

if [[ ! -d "$APK_DIR" ]]; then
  echo "ERROR: APK directory not found: $APK_DIR" >&2
  exit 1
fi

AAPT2="$(find "$SDK/build-tools" -maxdepth 2 -name aapt2 2>/dev/null | sort | tail -n 1)"
APKSIGNER="$(find "$SDK/build-tools" -maxdepth 2 -name apksigner 2>/dev/null | sort | tail -n 1)"

if [[ -z "$AAPT2" || -z "$APKSIGNER" ]]; then
  echo "ERROR: aapt2 or apksigner not found under $SDK/build-tools" >&2
  exit 1
fi

shopt -s nullglob
apks=("$APK_DIR"/*.apk)
if [[ ${#apks[@]} -eq 0 ]]; then
  echo "ERROR: No .apk files found in $APK_DIR" >&2
  exit 1
fi

failed=0
for apk in "${apks[@]}"; do
  echo "=== $(basename "$apk") ==="
  badging="$("$AAPT2" dump badging "$apk")"
  pkg_line="$(grep -m1 '^package:' <<< "$badging")"
  label_line="$(grep -m1 '^application-label:' <<< "$badging")"
  echo "  $pkg_line"
  echo "  $label_line"

  if [[ "$pkg_line" != *"name='$EXPECTED_PKG'"* ]]; then
    echo "  FAIL: package ID does not match $EXPECTED_PKG" >&2
    failed=1
  fi
  if [[ "$label_line" != "application-label:'$EXPECTED_LABEL'" ]]; then
    echo "  FAIL: application label does not match '$EXPECTED_LABEL'" >&2
    failed=1
  fi

  if "$APKSIGNER" verify "$apk" >/dev/null 2>&1; then
    signer_dn="$("$APKSIGNER" verify --print-certs "$apk" | grep -m1 'Signer #1 certificate DN:' || true)"
    echo "  SIGNED: $signer_dn"
    if [[ "$signer_dn" == *"CN=Android Debug"* ]]; then
      echo "  FAIL: APK is signed with a debug certificate" >&2
      failed=1
    fi
  else
    echo "  FAIL: APK is unsigned or signature failed verification" >&2
    failed=1
  fi

  echo "  SHA-256: $(sha256sum "$apk" | awk '{print $1}')"
done

if [[ $failed -ne 0 ]]; then
  echo "Release APK verification FAILED." >&2
  exit 1
fi

echo "Release APK verification PASSED."

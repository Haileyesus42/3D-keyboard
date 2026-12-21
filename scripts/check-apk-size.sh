#!/usr/bin/env bash
set -euo pipefail

APK="${1:?usage: check-apk-size.sh path/to/app.apk [max-bytes]}"
MAX_BYTES="${2:-12582912}" # 12 MiB

if [[ ! -f "$APK" ]]; then
  echo "APK not found: $APK" >&2
  exit 1
fi

SIZE=$(stat -c%s "$APK")
if (( SIZE > MAX_BYTES )); then
  echo "APK too large: $APK is $SIZE bytes (limit $MAX_BYTES)" >&2
  exit 1
fi
echo "APK size OK: $APK is $SIZE bytes (limit $MAX_BYTES)"

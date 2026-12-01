#!/usr/bin/env bash
set -euo pipefail

usage() {
    echo "Usage: $0 <setting-name> [package-name] [device-serial]" >&2
    echo "Defaults: package-name=org.moire.opensudoku.debug; device-serial=auto-detect one connected device" >&2
}

if [[ $# -lt 1 || $# -gt 3 ]]; then
    usage
    exit 2
fi

setting_name="$1"
package_name="${2:-org.moire.opensudoku.debug}"
device_serial="${3:-${ANDROID_SERIAL:-}}"

if [[ ! "$setting_name" =~ ^[A-Za-z0-9_.-]+$ ]]; then
    echo "Invalid setting name; use only letters, numbers, underscores, dots, and hyphens." >&2
    exit 2
fi

if [[ ! "$package_name" =~ ^[A-Za-z0-9_.]+$ ]]; then
    echo "Invalid Android package name." >&2
    exit 2
fi

if ! command -v adb >/dev/null 2>&1; then
    echo "adb was not found on PATH." >&2
    exit 1
fi

if [[ -z "$device_serial" ]]; then
    connected_devices="$(adb devices | awk 'NR > 1 && $2 == "device" { print $1 }')"
    device_count="$(printf '%s\n' "$connected_devices" | awk 'NF { count++ } END { print count+0 }')"
    if [[ "$device_count" -ne 1 ]]; then
        echo "Expected exactly one connected Android device; found $device_count. Set ANDROID_SERIAL or pass device-serial." >&2
        exit 1
    fi
    device_serial="$connected_devices"
fi

adb_cmd=(adb -s "$device_serial")
preferences_file="shared_prefs/${package_name}_preferences.xml"
escaped_setting_name="${setting_name//./\\.}"
entry_pattern="name=.$escaped_setting_name.[[:space:]]"

"${adb_cmd[@]}" shell run-as "$package_name" test -f "$preferences_file" || {
    echo "Preferences file not found for $package_name on $device_serial." >&2
    exit 1
}

"${adb_cmd[@]}" shell am force-stop "$package_name"

setting_line="$("${adb_cmd[@]}" shell run-as "$package_name" sed -n "/$entry_pattern/p" "$preferences_file" 2>&1 || true)"

if [[ "$setting_line" == *"$setting_name"* ]]; then
    "${adb_cmd[@]}" shell run-as "$package_name" sed -i "/$entry_pattern/d" "$preferences_file"
    remaining_line="$("${adb_cmd[@]}" shell run-as "$package_name" sed -n "/$entry_pattern/p" "$preferences_file" 2>&1 || true)"
    if [[ "$remaining_line" == *"$setting_name"* ]]; then
        echo "Failed to remove setting '$setting_name'." >&2
        exit 1
    fi
    echo "Removed setting '$setting_name' for $package_name on $device_serial."
elif [[ -n "$setting_line" ]]; then
    echo "Failed to read preferences: $setting_line" >&2
    exit 1
else
    echo "Setting '$setting_name' was already absent for $package_name on $device_serial."
fi

echo "Relaunch the app for the change to take effect."

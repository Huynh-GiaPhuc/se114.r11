#!/usr/bin/env bash
set -euo pipefail

sdk_root="${ANDROID_HOME:-$RUNNER_TEMP/android-sdk}"
sdk_manager="$(find "$sdk_root/cmdline-tools" -path '*/bin/sdkmanager' -type f 2>/dev/null | head -n 1 || true)"
if [[ -z "$sdk_manager" ]]; then
    curl --fail --location --retry 3 \
        https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip \
        --output "$RUNNER_TEMP/android-tools.zip"
    mkdir -p "$sdk_root/cmdline-tools"
    unzip -q "$RUNNER_TEMP/android-tools.zip" -d "$RUNNER_TEMP/android-tools"
    mv "$RUNNER_TEMP/android-tools/cmdline-tools" "$sdk_root/cmdline-tools/safenote"
    sdk_manager="$sdk_root/cmdline-tools/safenote/bin/sdkmanager"
fi

export JAVA_HOME="${JAVA_HOME_21_X64:-$JAVA_HOME}"
(set +o pipefail; yes | "$sdk_manager" --sdk_root="$sdk_root" --licenses)
"$sdk_manager" --sdk_root="$sdk_root" 'platforms;android-35' 'build-tools;35.0.0' "$@"
echo "ANDROID_HOME=$sdk_root" >> "$GITHUB_ENV"
echo "$sdk_root/platform-tools" >> "$GITHUB_PATH"

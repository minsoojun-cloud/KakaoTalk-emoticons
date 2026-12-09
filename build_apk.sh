#!/usr/bin/env bash
set -euo pipefail

export JAVA_HOME="/usr/local/google/home/minsoojun/.local/jdk-17"
export ANDROID_HOME="/usr/local/google/home/minsoojun/.local/android-sdk"
export PATH="${JAVA_HOME}/bin:/usr/local/google/home/minsoojun/.local/gradle-8.7/bin:${PATH}"

PROJECT_DIR="/usr/local/google/home/minsoojun/work/kakao_sticker_android_app"
DRIVE_FOLDER_ID="1s2XkXUlTNyQTuBr3v-g1flY3Os29TP56"

cd "${PROJECT_DIR}"
gradle assembleRelease bundleRelease --no-daemon

VER_NAME=$(grep -oP 'versionName\s*=\s*"\K[^"]+' "${PROJECT_DIR}/app/build.gradle.kts" || echo "4.0")

mkdir -p "${PROJECT_DIR}/dist"
APK_OUT="${PROJECT_DIR}/dist/kakao-sticker-studio-v${VER_NAME}.apk"
AAB_OUT="${PROJECT_DIR}/dist/kakao-sticker-studio-v${VER_NAME}-playstore.aab"

cp -f "${PROJECT_DIR}/app/build/outputs/apk/release/app-release.apk" "${PROJECT_DIR}/dist/kakao-sticker-studio.apk"
cp -f "${PROJECT_DIR}/app/build/outputs/apk/release/app-release.apk" "${APK_OUT}"
cp -f "${PROJECT_DIR}/app/build/outputs/bundle/release/app-release.aab" "${AAB_OUT}"

echo "=== Verifying APK Signature ==="
"${ANDROID_HOME}/build-tools/36.1.0/apksigner" verify --verbose --print-certs "${APK_OUT}"

echo "=== Verifying AAB Signature (Google Play Store Bundle) ==="
jarsigner -verify -verbose -certs "${AAB_OUT}" | tail -n 15

ls -lh "${APK_OUT}" "${AAB_OUT}"
echo "Output Drive Folder (kakao_sticker): ${DRIVE_FOLDER_ID}"

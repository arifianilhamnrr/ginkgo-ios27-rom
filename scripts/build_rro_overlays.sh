#!/usr/bin/env bash
set -euo pipefail

# Compiles StatusBarIOS27Overlay.apk & FrameworkLiquidGlassOverlay.apk using Android SDK aapt2 + zipalign + apksigner
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT="$(cd "${SCRIPT_DIR}/.." && pwd)"
BUILD_TOOLS="/opt/android-sdk/build-tools/35.0.0"
ANDROID_JAR="/opt/android-sdk/platforms/android-35/android.jar"
OUT_DIR="${ROOT}/dist/overlays"
KEYSTORE="${ROOT}/dist/glass27-release.keystore"

mkdir -p "${OUT_DIR}"

if [[ ! -f "${KEYSTORE}" ]]; then
  keytool -genkeypair -v \
    -keystore "${KEYSTORE}" \
    -storepass glass27pass \
    -keypass glass27pass \
    -alias glass27 \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Glass27 ROM, OU=ginkgo, O=Glass27, L=Jakarta, ST=ID, C=ID" >/dev/null 2>&1
fi

build_rro() {
  local NAME="$1"
  local SRC="${ROOT}/vendor/glass27/overlays/${NAME}"
  local WORK="${OUT_DIR}/work_${NAME}"
  rm -rf "${WORK}"
  mkdir -p "${WORK}/flat"

  "${BUILD_TOOLS}/aapt2" compile --dir "${SRC}/res" -o "${WORK}/res.zip"
  "${BUILD_TOOLS}/aapt2" link \
    -I "${ANDROID_JAR}" \
    --manifest "${SRC}/AndroidManifest.xml" \
    -R "${WORK}/res.zip" \
    --auto-add-overlay \
    -o "${WORK}/${NAME}-unsigned.apk"

  "${BUILD_TOOLS}/zipalign" -f -p 4 "${WORK}/${NAME}-unsigned.apk" "${WORK}/${NAME}-aligned.apk"
  "${BUILD_TOOLS}/apksigner" sign \
    --ks "${KEYSTORE}" \
    --ks-key-alias glass27 \
    --ks-pass pass:glass27pass \
    --key-pass pass:glass27pass \
    --out "${OUT_DIR}/${NAME}.apk" \
    "${WORK}/${NAME}-aligned.apk"

  "${BUILD_TOOLS}/apksigner" verify "${OUT_DIR}/${NAME}.apk"
  rm -rf "${WORK}"
  echo "OK: Built & verified ${OUT_DIR}/${NAME}.apk"
}

build_rro "StatusBarIOS27Overlay"
build_rro "FrameworkLiquidGlassOverlay"

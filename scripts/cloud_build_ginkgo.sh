#!/usr/bin/env bash
set -euo pipefail

# ==============================================================================
# One-Shot Cloud Build Script — LineageOS 24.0 (Android 17) + Glass27 UI
# Target Device: Xiaomi Redmi Note 8 (ginkgo)
# Recommended Cloud VM: Ubuntu 24.04, 16+ vCPU, 32GB RAM, 350-400GB NVMe SSD
# ==============================================================================

ROM_DIR="${ROM_DIR:-$HOME/lineage-24}"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(cd "${SCRIPT_DIR}/.." && pwd)"
GITHUB_OWNER="${GITHUB_OWNER:-arifianilhamnrr}"
GITHUB_REPO="${GITHUB_REPO:-ginkgo-ios27-rom}"

echo "==> [1/6] Preparing build directory: ${ROM_DIR}"
mkdir -p "${ROM_DIR}/.repo/local_manifests"
cd "${ROM_DIR}"

if [[ ! -d ".repo/manifests" ]]; then
  echo "==> [2/6] Initializing LineageOS 24.0 (Android 17) shallow repo..."
  repo init -u https://github.com/LineageOS/android.git -b lineage-24.0 --git-lfs --depth=1
fi

echo "==> [3/6] Installing verified ginkgo lineage-24.0 local manifest..."
cp "${PROJECT_ROOT}/manifests/local_manifest_ginkgo.xml" "${ROM_DIR}/.repo/local_manifests/ginkgo.xml"

echo "==> [4/6] Syncing LineageOS 24.0 + ginkgo device/kernel/vendor trees..."
repo sync -c --no-clone-bundle --no-tags --optimized-fetch --prune -j"$(nproc --all)"

echo "==> [5/6] Injecting vendor/glass27 overlays, apps, SystemUI controller & Rust daemon..."
rm -rf "${ROM_DIR}/vendor/glass27"
cp -a "${PROJECT_ROOT}/vendor/glass27" "${ROM_DIR}/vendor/glass27"
mkdir -p "${ROM_DIR}/vendor/glass27/apps"
for app_dir in launcher voice-recorder settings-app photos calendar files notes messages phone; do
  cp -a "${PROJECT_ROOT}/apps/${app_dir}" "${ROM_DIR}/vendor/glass27/apps/${app_dir}"
done
cp -a "${PROJECT_ROOT}/apps/liquid-glass-ui" "${ROM_DIR}/vendor/glass27/apps/liquid-glass-ui"

# Hook vendor/glass27/config/common.mk into ginkgo product makefile if not already included
GINKGO_MK="${ROM_DIR}/device/xiaomi/ginkgo/lineage_ginkgo.mk"
if ! grep -q "vendor/glass27/config/common.mk" "${GINKGO_MK}"; then
  echo "" >> "${GINKGO_MK}"
  echo "# Glass27 iOS 27 Liquid Glass UI & GitHub Releases OTA" >> "${GINKGO_MK}"
  echo '$(call inherit-product-if-exists, vendor/glass27/config/common.mk)' >> "${GINKGO_MK}"
fi

# Drop SystemUI LiquidGlassController into LineageOS SystemUI tree
SYSTEMUI_DEST="${ROM_DIR}/frameworks/base/packages/SystemUI/src/com/android/systemui/glass27"
mkdir -p "${SYSTEMUI_DEST}"
cp "${PROJECT_ROOT}/vendor/glass27/patches/systemui/LiquidGlassController.kt" "${SYSTEMUI_DEST}/"

echo "==> [6/6] Starting LineageOS 24.0 build for Redmi Note 8 (ginkgo)..."
export USE_CCACHE=1
export CCACHE_EXEC=/usr/bin/ccache
ccache -M 40G || true
export GLASS27_OTA_GITHUB_OWNER="${GITHUB_OWNER}"
export GLASS27_OTA_GITHUB_REPO="${GITHUB_REPO}"

set +u
source build/envsetup.sh
breakfast ginkgo
mka bacon
set -u

ZIP_OUT="$(ls -t "${ROM_DIR}/out/target/product/ginkgo/"*ginkgo*.zip | head -n 1)"
echo "==> Build selesai! File ROM siap flash: ${ZIP_OUT}"
echo "==> Jalankan ./ota/update_ota_json.sh \"${ZIP_OUT}\" v1.0 lalu upload ke GitHub Releases!"

#!/usr/bin/env bash
set -euo pipefail

# ==============================================================================
# Verified 1-File Full ROM Repack Script — Glass27 (LineageOS 24.0 / Android 17)
# Target: Xiaomi Redmi Note 8 (ginkgo / willow) — Non-A/B ext4
#
# Injects compiled iOS 27 APKs, Static RRO Overlays, Liquid Glass props, and
# GitHub Releases OTA URI into the official LineageOS 24.0 ginkgo ZIP without
# corrupting system.new.dat.br / vendor.new.dat.br / boot.img / vbmeta.img.
# ==============================================================================

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT="$(cd "${SCRIPT_DIR}/.." && pwd)"
VERSION="${1:-1.1}"
GITHUB_OWNER="${2:-arifianilhamnrr}"
GITHUB_REPO="${3:-ginkgo-ios27-rom}"

DIST_DIR="${ROOT}/dist"
WORK_DIR="${DIST_DIR}/full_rom_work"
DATE_STAMP="$(date +%Y%m%d)"
OUT_ZIP_NAME="Glass27-FULL-ROM-v${VERSION}-${DATE_STAMP}-ginkgo.zip"
OUT_ZIP="${DIST_DIR}/${OUT_ZIP_NAME}"

echo "==> [1/6] Fetching latest official LineageOS 24.0 ginkgo build URL..."
LOS_URL="$(curl -fsSL https://download.lineageos.org/api/v2/devices/ginkgo/builds | jq -r '.[] | select(.version == "24.0") | .files[0].url' | head -n 1)"
if [[ -z "${LOS_URL}" || "${LOS_URL}" == "null" ]]; then
  echo "ERROR: Could not resolve official LineageOS 24.0 ginkgo build URL."
  exit 1
fi
echo "    Official base: ${LOS_URL}"

rm -rf "${WORK_DIR}"
mkdir -p "${WORK_DIR}/base" "${WORK_DIR}/overlay_stage"

BASE_ZIP="${WORK_DIR}/lineage-24.0-ginkgo-base.zip"
echo "==> [2/6] Downloading official LineageOS 24.0 ginkgo base ROM..."
curl -fL --retry 3 --progress-bar -o "${BASE_ZIP}" "${LOS_URL}"

echo "==> [3/6] Unpacking base ZIP structure..."
unzip -q "${BASE_ZIP}" -d "${WORK_DIR}/base"
rm -f "${BASE_ZIP}"

echo "==> [4/6] Staging Glass27 iOS 27 APKs, RRO Overlays & Recovery Installer..."
G27="${WORK_DIR}/base/glass27"
mkdir -p \
  "${G27}/product/overlay" \
  "${G27}/product/priv-app/GlassLauncher" \
  "${G27}/product/priv-app/GlassSettings" \
  "${G27}/product/app/GlassRecorder" \
  "${G27}/product/app/GlassPhotos" \
  "${G27}/product/app/GlassCalendar" \
  "${G27}/product/app/GlassFiles" \
  "${G27}/product/app/GlassNotes" \
  "${G27}/product/app/GlassMessages" \
  "${G27}/product/app/GlassPhone" \
  "${G27}/config"

cp "${DIST_DIR}/overlays/StatusBarIOS27Overlay.apk" "${G27}/product/overlay/"
cp "${DIST_DIR}/overlays/FrameworkLiquidGlassOverlay.apk" "${G27}/product/overlay/"

declare -A APP_DEST=(
  ["launcher"]="product/priv-app/GlassLauncher/GlassLauncher.apk"
  ["settings-app"]="product/priv-app/GlassSettings/GlassSettings.apk"
  ["voice-recorder"]="product/app/GlassRecorder/GlassRecorder.apk"
  ["photos"]="product/app/GlassPhotos/GlassPhotos.apk"
  ["calendar"]="product/app/GlassCalendar/GlassCalendar.apk"
  ["files"]="product/app/GlassFiles/GlassFiles.apk"
  ["notes"]="product/app/GlassNotes/GlassNotes.apk"
  ["messages"]="product/app/GlassMessages/GlassMessages.apk"
  ["phone"]="product/app/GlassPhone/GlassPhone.apk"
)

for mod in "${!APP_DEST[@]}"; do
  SRC_APK="${ROOT}/apps/${mod}/build/outputs/apk/debug/${mod}-debug.apk"
  if [[ ! -f "${SRC_APK}" ]]; then
    echo "ERROR: Missing compiled APK: ${SRC_APK}"
    exit 1
  fi
  cp "${SRC_APK}" "${G27}/${APP_DEST[$mod]}"
done

cp "${ROOT}/vendor/glass27/config/liquid_glass.prop" "${G27}/config/liquid_glass.prop"
cat >> "${G27}/config/liquid_glass.prop" <<EOF

# Glass27 ROM Identity & GitHub Releases OTA Endpoint
ro.glass27.rom_name=Glass27
ro.glass27.version=${VERSION}
lineage.updater.uri=https://raw.githubusercontent.com/${GITHUB_OWNER}/${GITHUB_REPO}/main/ota/{device}.json
EOF

# Write recovery-side installer matching LineageOS 24.0 ginkgo backuptool.sh mount flow
cat > "${WORK_DIR}/base/install/bin/install_glass27.sh" <<'EOF'
#!/sbin/sh
# Installs Glass27 iOS 27 APKs, RRO Overlays & Props onto freshly flashed ginkgo ext4 system
SYSDEV="$(readlink -nf "$1")"
SYSFS="${2:-ext4}"

if grep -q -e "^$SYSDEV" /proc/mounts; then
  umount $(grep -e "^$SYSDEV" /proc/mounts | cut -d" " -f2) 2>/dev/null || true
fi

if [ -d /mnt/system ]; then
  SYSMOUNT="/mnt/system"
elif [ -d /system_root ]; then
  SYSMOUNT="/system_root"
else
  SYSMOUNT="/system"
fi

mkdir -p "$SYSMOUNT"
mount -t "$SYSFS" "$SYSDEV" "$SYSMOUNT" -o rw,discard || exit 1

S="$SYSMOUNT/system"
P="$S/product"
if [ ! -d "$P" ] && [ -d "$SYSMOUNT/product" ]; then
  P="$SYSMOUNT/product"
fi

if [ ! -d "$P" ]; then
  umount "$SYSMOUNT" 2>/dev/null || true
  exit 2
fi

# 1. Static RRO Overlays (Status Bar iOS 27 Wi-Fi/Signal + Framework Blur)
mkdir -p "$P/overlay"
cp -f /tmp/glass27/product/overlay/*.apk "$P/overlay/"
chmod 0644 "$P/overlay/"*.apk

# 2. Privileged Apps (GlassLauncher + GlassSettings)
for app in GlassLauncher GlassSettings; do
  mkdir -p "$P/priv-app/$app"
  cp -f "/tmp/glass27/product/priv-app/$app/$app.apk" "$P/priv-app/$app/"
  chmod 0755 "$P/priv-app/$app"
  chmod 0644 "$P/priv-app/$app/$app.apk"
done

# 3. Built-in iOS 27 System Apps
for app in GlassRecorder GlassPhotos GlassCalendar GlassFiles GlassNotes GlassMessages GlassPhone; do
  mkdir -p "$P/app/$app"
  cp -f "/tmp/glass27/product/app/$app/$app.apk" "$P/app/$app/"
  chmod 0755 "$P/app/$app"
  chmod 0644 "$P/app/$app/$app.apk"
done

# Remove duplicate stock Recorder/Glimpse/Etar cleanly (keep Trebuchet as safe fallback)
rm -rf "$P/app/Recorder" "$P/app/Glimpse" "$P/app/Etar" 2>/dev/null || true

# 4. Apply Liquid Glass props & point LineageOS Updater to GitHub Releases OTA
PROP_FILE="$P/etc/build.prop"
if [ -f "$PROP_FILE" ]; then
  sed -i '/^lineage\.updater\.uri=/d' "$PROP_FILE" 2>/dev/null || true
  echo "" >> "$PROP_FILE"
  cat /tmp/glass27/config/liquid_glass.prop >> "$PROP_FILE"
fi

sync
umount "$SYSMOUNT" 2>/dev/null || true
rm -rf /tmp/glass27
exit 0
EOF
chmod 0755 "${WORK_DIR}/base/install/bin/install_glass27.sh"

echo "==> [5/6] Patching META-INF/com/google/android/updater-script..."
UPDATER="${WORK_DIR}/base/META-INF/com/google/android/updater-script"
python3 - "${UPDATER}" <<'PY'
import sys
path = sys.argv[1]
txt = open(path, "r", encoding="utf-8").read()
anchor = 'run_program("/tmp/install/bin/backuptool.sh", "restore", "/dev/block/by-name/system", "ext4");'
inject = anchor + '\n' + \
    'ui_print("==========================================");\n' + \
    'ui_print("  Installing Glass27 iOS 27 Liquid Glass  ");\n' + \
    'ui_print("==========================================");\n' + \
    'package_extract_dir("glass27", "/tmp/glass27");\n' + \
    'run_program("/tmp/install/bin/install_glass27.sh", "/dev/block/by-name/system", "ext4") ||\n' + \
    '  abort("E2701: Failed to install Glass27 iOS 27 suite.");'
assert anchor in txt, "Expected LineageOS backuptool.sh restore anchor in updater-script"
open(path, "w", encoding="utf-8").write(txt.replace(anchor, inject, 1))
print("Patched updater-script cleanly.")
PY

# Remove stale official LineageOS whole-file signature artifacts (repacked ZIP is unofficial)
rm -rf "${WORK_DIR}/base/META-INF/CERT.RSA" "${WORK_DIR}/base/META-INF/CERT.SF" "${WORK_DIR}/base/META-INF/MANIFEST.MF"

echo "==> [6/6] Repacking 1-File Full ROM ZIP (fast store mode for pre-compressed .br/.apk)..."
rm -f "${OUT_ZIP}" "${OUT_ZIP}.sha256sum"
(cd "${WORK_DIR}/base" && zip -r -0 "${OUT_ZIP}" . >/dev/null)
sha256sum "${OUT_ZIP}" > "${OUT_ZIP}.sha256sum"
rm -rf "${WORK_DIR}"

echo "OK: Full 1-File ROM ready -> ${OUT_ZIP}"
ls -lh "${OUT_ZIP}"
cat "${OUT_ZIP}.sha256sum"

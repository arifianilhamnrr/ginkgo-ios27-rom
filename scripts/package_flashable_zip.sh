#!/usr/bin/env bash
set -euo pipefail

# Boot-Safe Recovery Flashable Add-on ZIP for LineageOS 24.0 on Redmi Note 8 (ginkgo)
# Installs all 9 apps to /product/app + non-static StatusBarIOS27Overlay + SELinux contexts

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT="$(cd "${SCRIPT_DIR}/.." && pwd)"
VERSION="${1:-1.2}"
DATE_STAMP="$(date +%Y%m%d)"
DIST_DIR="${ROOT}/dist"
STAGE="${DIST_DIR}/flashable_stage"
ZIP_NAME="Glass27-iOS27Suite-v${VERSION}-${DATE_STAMP}-ginkgo.zip"
ZIP_OUT="${DIST_DIR}/${ZIP_NAME}"

rm -rf "${STAGE}"
mkdir -p \
  "${STAGE}/META-INF/com/google/android" \
  "${STAGE}/product/overlay" \
  "${STAGE}/product/app/GlassLauncher" \
  "${STAGE}/product/app/GlassSettings" \
  "${STAGE}/product/app/GlassRecorder" \
  "${STAGE}/product/app/GlassPhotos" \
  "${STAGE}/product/app/GlassCalendar" \
  "${STAGE}/product/app/GlassFiles" \
  "${STAGE}/product/app/GlassNotes" \
  "${STAGE}/product/app/GlassMessages" \
  "${STAGE}/product/app/GlassPhone" \
  "${STAGE}/config"

cp "${DIST_DIR}/overlays/StatusBarIOS27Overlay.apk" "${STAGE}/product/overlay/"

declare -A APP_MAP=(
  ["launcher"]="product/app/GlassLauncher/GlassLauncher.apk"
  ["settings-app"]="product/app/GlassSettings/GlassSettings.apk"
  ["voice-recorder"]="product/app/GlassRecorder/GlassRecorder.apk"
  ["photos"]="product/app/GlassPhotos/GlassPhotos.apk"
  ["calendar"]="product/app/GlassCalendar/GlassCalendar.apk"
  ["files"]="product/app/GlassFiles/GlassFiles.apk"
  ["notes"]="product/app/GlassNotes/GlassNotes.apk"
  ["messages"]="product/app/GlassMessages/GlassMessages.apk"
  ["phone"]="product/app/GlassPhone/GlassPhone.apk"
)

mkdir -p "${DIST_DIR}/apks"
for mod in "${!APP_MAP[@]}"; do
  SRC_APK="${ROOT}/apps/${mod}/build/outputs/apk/debug/${mod}-debug.apk"
  if [[ ! -f "${SRC_APK}" ]]; then
    echo "ERROR: Missing compiled APK: ${SRC_APK}"
    exit 1
  fi
  DEST_REL="${APP_MAP[$mod]}"
  cp "${SRC_APK}" "${STAGE}/${DEST_REL}"
  cp "${SRC_APK}" "${DIST_DIR}/apks/$(basename "${DEST_REL}")"
done

cp "${ROOT}/vendor/glass27/config/liquid_glass.prop" "${STAGE}/config/liquid_glass.prop"
echo "# Dummy file; update-binary is a shell script." > "${STAGE}/META-INF/com/google/android/updater-script"

cat > "${STAGE}/META-INF/com/google/android/update-binary" <<'EOF'
#!/sbin/sh
OUTFD=/proc/self/fd/$2
ZIPFILE="$3"
TMPDIR=/tmp/glass27_install

ui_print() {
  echo "ui_print $1" > "$OUTFD"
  echo "ui_print" > "$OUTFD"
}

set_sys_ctx() {
  chown -R 0:0 "$1" 2>/dev/null || true
  chcon -R u:object_r:system_file:s0 "$1" 2>/dev/null || true
}

ui_print "=========================================="
ui_print "  Glass27 iOS 27 Suite (Boot-Safe v1.2)   "
ui_print "  Target: Redmi Note 8 (ginkgo) / LOS 24  "
ui_print "=========================================="

rm -rf "$TMPDIR"
mkdir -p "$TMPDIR"
unzip -o "$ZIPFILE" -d "$TMPDIR" >/dev/null 2>&1

mount /system_root 2>/dev/null || mount /mnt/system 2>/dev/null || mount /system 2>/dev/null || true
mount -o rw,remount /system_root 2>/dev/null || mount -o rw,remount /mnt/system 2>/dev/null || mount -o rw,remount /system 2>/dev/null || true

PRODUCT_DIR=""
for cand in /mnt/system/system/product /system_root/system/product /product /system/product; do
  if [ -d "$cand/app" ] || [ -d "$cand/overlay" ]; then
    PRODUCT_DIR="$cand"
    break
  fi
done

if [ -z "$PRODUCT_DIR" ]; then
  ui_print "! Gagal mount partisi /system/product. Pastikan LineageOS 24 sudah terpasang."
  exit 1
fi

ui_print "- Memasang StatusBarIOS27Overlay (non-static)..."
mkdir -p "$PRODUCT_DIR/overlay"
cp -f "$TMPDIR/product/overlay/StatusBarIOS27Overlay.apk" "$PRODUCT_DIR/overlay/"
chmod 0644 "$PRODUCT_DIR/overlay/StatusBarIOS27Overlay.apk"
set_sys_ctx "$PRODUCT_DIR/overlay/StatusBarIOS27Overlay.apk"

ui_print "- Memasang 9 Aplikasi iOS 27 ke /product/app..."
for dir in GlassLauncher GlassSettings GlassRecorder GlassPhotos GlassCalendar GlassFiles GlassNotes GlassMessages GlassPhone; do
  mkdir -p "$PRODUCT_DIR/app/$dir"
  cp -f "$TMPDIR/product/app/$dir/$dir.apk" "$PRODUCT_DIR/app/$dir/"
  chmod 0755 "$PRODUCT_DIR/app/$dir"
  chmod 0644 "$PRODUCT_DIR/app/$dir/$dir.apk"
  set_sys_ctx "$PRODUCT_DIR/app/$dir"
done

PROP_FILE="$PRODUCT_DIR/etc/build.prop"
if [ -f "$PROP_FILE" ]; then
  if ! grep -q "persist.glass27.blur_enabled" "$PROP_FILE"; then
    echo "" >> "$PROP_FILE"
    cat "$TMPDIR/config/liquid_glass.prop" >> "$PROP_FILE"
  fi
  chmod 0644 "$PROP_FILE"
  set_sys_ctx "$PROP_FILE"
fi

rm -rf "$TMPDIR"
sync
ui_print "✓ Selesai! Reboot ke sistem — boot-safe & tanpa Magisk/LSPosed."
exit 0
EOF
chmod +x "${STAGE}/META-INF/com/google/android/update-binary"

rm -f "${ZIP_OUT}" "${ZIP_OUT}.sha256sum"
(cd "${STAGE}" && zip -r -9 "${ZIP_OUT}" . >/dev/null)
sha256sum "${ZIP_OUT}" > "${ZIP_OUT}.sha256sum"
rm -rf "${STAGE}"

echo "OK: Boot-safe addon ZIP -> ${ZIP_OUT}"

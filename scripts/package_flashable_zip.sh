#!/usr/bin/env bash
set -euo pipefail

# Packages all 9 compiled iOS 27 APKs + 2 compiled Static RRO Overlays + Liquid Glass props
# into a Recovery Flashable ZIP for LineageOS 24.0 on Redmi Note 8 (ginkgo) — NO Magisk / NO LSPosed!

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT="$(cd "${SCRIPT_DIR}/.." && pwd)"
VERSION="${1:-1.0}"
DATE_STAMP="$(date +%Y%m%d)"
DIST_DIR="${ROOT}/dist"
STAGE="${DIST_DIR}/flashable_stage"
ZIP_NAME="Glass27-iOS27Suite-v${VERSION}-${DATE_STAMP}-ginkgo.zip"
ZIP_OUT="${DIST_DIR}/${ZIP_NAME}"

rm -rf "${STAGE}"
mkdir -p \
  "${STAGE}/META-INF/com/google/android" \
  "${STAGE}/product/overlay" \
  "${STAGE}/product/priv-app/GlassLauncher" \
  "${STAGE}/product/priv-app/GlassSettings" \
  "${STAGE}/product/app/GlassRecorder" \
  "${STAGE}/product/app/GlassPhotos" \
  "${STAGE}/product/app/GlassCalendar" \
  "${STAGE}/product/app/GlassFiles" \
  "${STAGE}/product/app/GlassNotes" \
  "${STAGE}/product/app/GlassMessages" \
  "${STAGE}/product/app/GlassPhone" \
  "${STAGE}/config"

# Copy compiled RRO overlays
cp "${DIST_DIR}/overlays/StatusBarIOS27Overlay.apk" "${STAGE}/product/overlay/"
cp "${DIST_DIR}/overlays/FrameworkLiquidGlassOverlay.apk" "${STAGE}/product/overlay/"

# Copy compiled APKs
declare -A APP_MAP=(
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

# Create dummy updater-script (standard for shell update-binary recovery installers)
echo "# Dummy file; update-binary is a shell script." > "${STAGE}/META-INF/com/google/android/updater-script"

# Create Recovery Flashable update-binary (TWRP / OrangeFox / Lineage Recovery)
cat > "${STAGE}/META-INF/com/google/android/update-binary" <<'EOF'
#!/sbin/sh
OUTFD=/proc/self/fd/$2
ZIPFILE="$3"
TMPDIR=/tmp/glass27_install

ui_print() {
  echo "ui_print $1" > "$OUTFD"
  echo "ui_print" > "$OUTFD"
}

ui_print "=========================================="
ui_print "  Glass27 iOS 27 Liquid Glass Suite v1.0  "
ui_print "  Target: Redmi Note 8 (ginkgo) / LOS 24  "
ui_print "=========================================="

rm -rf "$TMPDIR"
mkdir -p "$TMPDIR"
unzip -o "$ZIPFILE" -d "$TMPDIR" >/dev/null 2>&1

# Mount /product (or /system_root/system/product on SAR devices)
mount /product 2>/dev/null || true
mount -o rw,remount /product 2>/dev/null || true

PRODUCT_DIR=""
for cand in /product /system_root/system/product /mnt/system/system/product /system/product; do
  if [ -d "$cand/app" ] || [ -d "$cand/overlay" ]; then
    PRODUCT_DIR="$cand"
    break
  fi
done

if [ -z "$PRODUCT_DIR" ]; then
  ui_print "! Gagal mount partisi /product. Pastikan LineageOS 24 sudah terpasang."
  exit 1
fi

ui_print "- Memasang Static RRO Overlays (Status Bar iOS 27 & Blur)..."
mkdir -p "$PRODUCT_DIR/overlay"
cp -f "$TMPDIR/product/overlay/"*.apk "$PRODUCT_DIR/overlay/"
chmod 0644 "$PRODUCT_DIR/overlay/"*.apk

ui_print "- Memasang 9 Aplikasi Bawaan iOS 27..."
for dir in GlassLauncher GlassSettings; do
  mkdir -p "$PRODUCT_DIR/priv-app/$dir"
  cp -f "$TMPDIR/product/priv-app/$dir/"*.apk "$PRODUCT_DIR/priv-app/$dir/"
  chmod 0755 "$PRODUCT_DIR/priv-app/$dir"
  chmod 0644 "$PRODUCT_DIR/priv-app/$dir/"*.apk
done

for dir in GlassRecorder GlassPhotos GlassCalendar GlassFiles GlassNotes GlassMessages GlassPhone; do
  mkdir -p "$PRODUCT_DIR/app/$dir"
  cp -f "$TMPDIR/product/app/$dir/"*.apk "$PRODUCT_DIR/app/$dir/"
  chmod 0755 "$PRODUCT_DIR/app/$dir"
  chmod 0644 "$PRODUCT_DIR/app/$dir/"*.apk
done

if [ -f "$PRODUCT_DIR/etc/build.prop" ]; then
  ui_print "- Menerapkan properti Liquid Glass & Snapdragon 665..."
  if ! grep -q "persist.glass27.blur_enabled" "$PRODUCT_DIR/etc/build.prop"; then
    echo "" >> "$PRODUCT_DIR/etc/build.prop"
    cat "$TMPDIR/config/liquid_glass.prop" >> "$PRODUCT_DIR/etc/build.prop"
  fi
fi

rm -rf "$TMPDIR"
sync
ui_print "✓ Selesai! Reboot ke sistem — tanpa Magisk / LSPosed."
exit 0
EOF
chmod +x "${STAGE}/META-INF/com/google/android/update-binary"

rm -f "${ZIP_OUT}" "${ZIP_OUT}.sha256sum"
(cd "${STAGE}" && zip -r -9 "${ZIP_OUT}" . >/dev/null)
sha256sum "${ZIP_OUT}" > "${ZIP_OUT}.sha256sum"
rm -rf "${STAGE}"

echo "OK: Packaged flashable ZIP -> ${ZIP_OUT}"
ls -lh "${ZIP_OUT}"
cat "${ZIP_OUT}.sha256sum"

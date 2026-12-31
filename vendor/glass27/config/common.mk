# Glass27 Custom ROM Product Configuration (Base: LineageOS 24.0 / Android 17)
# Include this file at the end of device/xiaomi/ginkgo/lineage_ginkgo.mk:
#   $(call inherit-product-if-exists, vendor/glass27/config/common.mk)

# ROM Branding (ubah nama ROM di sini kapan saja)
GLASS27_ROM_NAME := Glass27
GLASS27_ROM_VERSION := 1.0
GLASS27_OTA_GITHUB_OWNER ?= arifianilhamnrr
GLASS27_OTA_GITHUB_REPO ?= ginkgo-ios27-rom

# Static RRO Overlays (aktif otomatis saat first boot tanpa Magisk / LSPosed)
PRODUCT_PACKAGES += \
    StatusBarIOS27Overlay \
    FrameworkLiquidGlassOverlay

# Built-in iOS 27 System Apps (tanpa App Drawer + seluruh app basic bawaan)
PRODUCT_PACKAGES += \
    GlassLauncher \
    GlassRecorder \
    GlassSettings \
    GlassPhotos \
    GlassCalendar \
    GlassFiles \
    GlassNotes \
    GlassMessages \
    GlassPhone

# Native Rust Thermal & GPU Blur Governor untuk Snapdragon 665 (Adreno 610)
PRODUCT_PACKAGES += \
    glass_thermal_daemon

# Init RC script for Rust daemon
PRODUCT_COPY_FILES += \
    vendor/glass27/config/ginkgo_perf.rc:$(TARGET_COPY_OUT_PRODUCT)/etc/init/glass_thermal_daemon.rc

# System Properties (SurfaceFlinger Blur + SD665 Tuning + GitHub Releases OTA Endpoint)
PRODUCT_PRODUCT_PROPERTIES += \
    ro.glass27.version=$(GLASS27_ROM_VERSION) \
    ro.glass27.rom_name=$(GLASS27_ROM_NAME) \
    lineage.updater.uri=https://raw.githubusercontent.com/$(GLASS27_OTA_GITHUB_OWNER)/$(GLASS27_OTA_GITHUB_REPO)/main/ota/{device}.json

TARGET_PRODUCT_PROP += vendor/glass27/config/liquid_glass.prop

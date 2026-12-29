#
# Quantivo accessory support (Arduino Nano R4 USB HID hall sensor + fan).
#
# Inherit from a device tree:
#   $(call inherit-product, hardware/quantivo/quantivo.mk)
#
# Requires the platform sepolicy to let hal_sensors_default read/write
# /dev/hidraw* (sm8550 gets this from device/qcom/sepolicy_vndr), and
# android.hardware.sensors-service.multihal as the sensors HAL.
#

QUANTIVO_PATH := hardware/quantivo

PRODUCT_SOONG_NAMESPACES += \
    $(QUANTIVO_PATH)

# Charger
# Boot into Android when a charger or USB cable is attached while powered off.
PRODUCT_SYSTEM_EXT_PROPERTIES += \
    ro.charger_mode_autoboot=true

# Hall sensor sub-HAL
# Multihal reads /vendor/etc/sensors/hals.conf and then
# /odm/etc/sensors/hals.conf, loading the sub-HALs from both, so the
# device's vendor copy stays stock.
PRODUCT_PACKAGES += \
    sensors.hall

PRODUCT_COPY_FILES += \
    $(QUANTIVO_PATH)/sensors/hals.conf:$(TARGET_COPY_OUT_ODM)/etc/sensors/hals.conf

# Init
PRODUCT_COPY_FILES += \
    $(QUANTIVO_PATH)/init/init.quantivo.rc:$(TARGET_COPY_OUT_VENDOR)/etc/init/init.quantivo.rc

# Kiosk mode
PRODUCT_PACKAGES += \
    QuantivoKiosk \
    QuantivoKioskSettingsProvider

# PRODUCT_PACKAGES += \
#     Binacular \
#     com.urubah.binacular_default-permissions

PRODUCT_SYSTEM_EXT_PROPERTIES += \
    ro.quantivo.kiosk=1 \
    persist.wm.debug.spoof_display=2160x3840

PRODUCT_PRODUCT_PROPERTIES += \
    persist.adb.tcp.port=5555

ifneq ($(TARGET_BUILD_VARIANT),user)
PRODUCT_SYSTEM_EXT_PROPERTIES += \
    persist.service.adb.enable=1 \
    persist.sys.usb.config=adb
endif

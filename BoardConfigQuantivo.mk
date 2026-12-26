#
# Quantivo board configuration.
#
# Include from a device BoardConfig.mk, after the common board config:
#   include hardware/quantivo/BoardConfigQuantivo.mk
#

# USB HID fan cooling device (CONFIG_USBHID_FAN=m). Appended so it loads
# after msm_kgsl and the thermal zones it follows.
BOARD_VENDOR_KERNEL_MODULES_LOAD += usbhid_fan.ko

# SELinux
# Lets the charger read ro.charger_mode_autoboot and leave off-mode charging.
SYSTEM_EXT_PRIVATE_SEPOLICY_DIRS += hardware/quantivo/sepolicy/private

BOARD_VENDOR_SEPOLICY_DIRS += hardware/quantivo/sepolicy/vendor

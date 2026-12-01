#
# Quantivo board configuration.
#
# Include from a device BoardConfig.mk, after the common board config:
#   include hardware/quantivo/BoardConfigQuantivo.mk
#

# USB HID fan cooling device (CONFIG_USBHID_FAN=m). Appended so it loads
# after msm_kgsl and the thermal zones it follows.
BOARD_VENDOR_KERNEL_MODULES_LOAD += usbhid_fan.ko

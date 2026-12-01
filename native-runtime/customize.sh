# Standard Magisk/KernelSU installer environment. Never alters launcher/system files.
[ "$ARCH" = arm64 ] || abort 'HyperDream Runtime requires arm64.'
[ "$API" -ge 31 ] || abort 'Android 12 or newer required.'
[ -x /system_ext/bin/hyos_spawner ] || abort 'HyperOS native spawner not present.'
ui_print 'Requires Zygisk Next with module API v4 and HYOS API v1.'
ui_print 'Experimental native duration hook; disabled by default. Exact-image hashes required.'
ui_print 'Reboot, configure duration in HyperDream, Apply native duration, then restart launcher.'
ui_print 'Recovery: disable HyperDream Native Duration Test in your root manager.'
set_perm_recursive "$MODPATH" 0 0 0755 0644
set_perm "$MODPATH/duration.conf" 0 0 0600

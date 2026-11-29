package io.github.hyperdream.nativelab;

/** Fixed own-file operations only; never a shell supplied by the caller/UI. */
final class LabPolicy {
    static final String DIRECTORY="/data/user/0/com.miui.home/files/hyperdream-native-lab";
    static final String SAVED="HYPERDREAM_LAB_SAVED_REBOOT_REQUIRED";
    static String command(int mode,int permille,String build) {
        if(mode<0||mode>2||(permille!=750&&permille!=1000&&permille!=1500))throw new IllegalArgumentException();
        if(build==null||!build.matches("[0-9a-f]{8}"))throw new IllegalArgumentException();
        return "test \"$(id -u)\" = 0 || exit 77; test \"$(am get-current-user)\" = 0 || exit 78; "
            +"for legacy in /data/adb/modules/hyperdream_runtime /data/adb/modules_update/hyperdream_runtime; do "
            +"if test -e \"$legacy\" || test -L \"$legacy\"; then test -d \"$legacy\" && test ! -L \"$legacy\" && test -f \"$legacy/disable\" && test ! -L \"$legacy/disable\" || exit 88; fi; done; "
            +"base=/data/user/0/com.miui.home; dir="+DIRECTORY+"; "
            +"test -d \"$base\" && test ! -L \"$base\" && test -d \"$base/files\" && test ! -L \"$base/files\" || exit 79; "
            +"uid=$(stat -c %u \"$base\"); case \"$uid\" in ''|*[!0-9]*) exit 80;; esac; "
            +"test \"$uid\" -gt 0 && test \"$uid\" -lt 100000 && test \"$(stat -c %u \"$base/files\")\" = \"$uid\" || exit 80; "
            +"test \"$(cmd package list packages -U --user 0 com.miui.home)\" = \"package:com.miui.home uid:$uid\" || exit 81; "
            +"test ! -L \"$dir\" || exit 82; if test -e \"$dir\"; then test -d \"$dir\" && test \"$(stat -c %u \"$dir\")\" = 0 || exit 82; "
            +"else umask 077; mkdir \"$dir\" || exit 82; fi; "
            +"chmod 755 \"$dir\" && restorecon -F \"$dir\" || exit 83; "
            +"test ! -L \"$dir/duration.conf\" || exit 84; "
            +"if test -e \"$dir/duration.conf\"; then test -f \"$dir/duration.conf\" && test \"$(stat -c %u \"$dir/duration.conf\")\" = 0 && test \"$(stat -c %h \"$dir/duration.conf\")\" = 1 || exit 84; fi; "
            +"umask 077; tmp=$(mktemp \"$dir/.duration.XXXXXX\") || exit 85; "
            +"printf 'HDL2\\n"+mode+"\\n"+permille+"\\n"+build+"\\n' > \"$tmp\" && chmod 644 \"$tmp\" && restorecon -F \"$tmp\" "
            +"&& mv -f \"$tmp\" \"$dir/duration.conf\" || exit 86; "
            +"test \"$(cat \"$dir/duration.conf\")\" = \"$(printf 'HDL2\\n"+mode+"\\n"+permille+"\\n"+build+"\\n')\" || exit 87; echo "+SAVED;
    }
    static final String REPORT="test \"$(id -u)\" = 0 || exit 77; test \"$(am get-current-user)\" = 0 || exit 78; "
        +"echo HYPERDREAM_LAB_CURRENT_PIDS; pidof com.miui.home; echo HYPERDREAM_LAB_LOGS; "
        +"logcat -d -v brief -t 300 -s HyperDreamLsNative:I '*:S' | tail -n 100 | head -c 16384";
    private LabPolicy(){}
}

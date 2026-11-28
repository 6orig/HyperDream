package io.github.hyperdream.recoverycore;

/** Fixed own-module rollback only. No launcher data, binaries, other modules or reboot commands. */
public final class RecoveryPolicy {
    public static final String DISABLED="HYPERDREAM_RECOVERY_DISABLED_REBOOT_REQUIRED";
    public static final String ABSENT="HYPERDREAM_RECOVERY_NO_MODULE_FOUND";
    public static final String COMMAND="test \"$(id -u)\" = 0 || exit 77; "
        + "test \"$(am get-current-user)\" = 0 || exit 78; failed=0; found=0; "
        + "for dir in /data/adb/modules/hyperdream_runtime /data/adb/modules_update/hyperdream_runtime; do "
        + "if test -e \"$dir\" || test -L \"$dir\"; then found=$((found+1)); "
        + "if ! test -d \"$dir\" || test -L \"$dir\" || test \"$(stat -c %u \"$dir\")\" != 0; then failed=1; continue; fi; "
        + "if ! test -f \"$dir/module.prop\" || test -L \"$dir/module.prop\" || ! grep -qx 'id=hyperdream_runtime' \"$dir/module.prop\"; then failed=1; continue; fi; "
        + "if test -L \"$dir/disable\" || { test -e \"$dir/disable\" && ! test -f \"$dir/disable\"; }; then failed=1; continue; fi; "
        + "umask 077; if ! { : > \"$dir/disable\" && chmod 600 \"$dir/disable\" && test -f \"$dir/disable\"; }; then failed=1; continue; fi; "
        + "unsafe=0; for file in duration.conf recovery-duration.tmp; do if test -L \"$dir/$file\" || { test -e \"$dir/$file\" && ! test -f \"$dir/$file\"; }; then unsafe=1; fi; done; "
        + "if test \"$unsafe\" != 0; then failed=1; continue; fi; "
        + "if ! { printf 'HDD1\\n0\\n1000\\n' > \"$dir/recovery-duration.tmp\" && chmod 600 \"$dir/recovery-duration.tmp\" "
        + "&& mv -f \"$dir/recovery-duration.tmp\" \"$dir/duration.conf\" "
        + "&& test \"$(head -c 32 \"$dir/duration.conf\")\" = \"$(printf 'HDD1\\n0\\n1000\\n')\"; }; then failed=1; fi; "
        + "fi; done; if test \"$failed\" != 0; then echo HYPERDREAM_RECOVERY_INCOMPLETE; exit 90; fi; "
        + "if test \"$found\" = 0; then echo "+ABSENT+"; else echo "+DISABLED+"; fi";
    public static boolean confirmed(int code,String output){return code==0&&output!=null&&(output.contains(DISABLED)||output.contains(ABSENT));}
    private RecoveryPolicy(){}
}

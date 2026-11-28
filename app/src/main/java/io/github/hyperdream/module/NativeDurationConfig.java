package io.github.hyperdream.module;

import android.content.Context;
import android.os.UserManager;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

/** Root writes only our own module configuration, after explicit confirmation. No restart/OS settings. */
final class NativeDurationConfig {
    static final String MARKER = "HYPERDREAM_DURATION_CONFIG_SAVED";
    private NativeDurationConfig() {}
    static int permille(AnimationSettings settings) { return Math.round(settings.durationScale * 1000); }
    static String command(boolean enabled, int scale) {
        if (scale < 100 || scale > 10000) throw new IllegalArgumentException("Invalid scale");
        String dir = NativeHookReport.MODULE;
        return "test \"$(id -u)\" = 0 || exit 77; test \"$(am get-current-user)\" = 0 || exit 78; "
                + "test -d " + dir + " && test ! -L " + dir + " || exit 79; "
                + "test ! -e " + dir + "/disable && test ! -e " + dir + "/remove || exit 80; "
                + "grep -qx 'versionCode=19' " + dir + "/module.prop || exit 81; "
                + "test ! -L " + dir + "/duration.conf && test ! -L " + dir + "/duration.conf.tmp || exit 82; "
                + "umask 077; printf 'HDD1\\n" + (enabled ? "1" : "0") + "\\n" + scale + "\\n' > " + dir + "/duration.conf.tmp || exit 83; "
                + "chmod 600 " + dir + "/duration.conf.tmp && mv -f " + dir + "/duration.conf.tmp " + dir + "/duration.conf || exit 84; "
                + "echo " + MARKER;
    }
    static String apply(Context context, AnimationSettings settings) {
        if(NativeSafety.PAUSED)return "Native testing is paused after a launcher incident. Use Recover launcher and reboot. No configuration was written.";
        if (!RestartGuard.begin()) return "Busy: another root operation is running.";
        Process process = null; File output = null;
        try {
            UserManager users = context.getSystemService(UserManager.class);
            if (users == null || !users.isSystemUser()) return "Owner user only; configuration was not changed.";
            output = File.createTempFile("native-config-", ".txt", context.getCacheDir());
            process = new ProcessBuilder("su", "-c", command(settings.enabled, permille(settings)))
                    .redirectErrorStream(true).redirectOutput(output).start();
            if (!process.waitFor(30, TimeUnit.SECONDS)) return "Timed out; configuration state is unknown. Collect a report before retrying.";
            String text;
            try (FileInputStream input = new FileInputStream(output)) {
                byte[] bytes = new byte[4096]; int count = input.read(bytes);
                text = count > 0 ? new String(bytes, 0, count, StandardCharsets.UTF_8) : "";
            }
            if (process.exitValue() == 0 && text.contains(MARKER))
                return "Native configuration saved: enabled=" + settings.enabled + ", duration multiplier=" + settings.durationScale
                        + ". Restart the launcher (or reboot) to use it. Saving is NOT hook installation or visual success.";
            return "Configuration not confirmed (exit=" + process.exitValue()
                    + "). Install/enable the 1.6 native module first, allow root, and collect a report. No hook success inferred.";
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt(); return "Interrupted; configuration state is unknown. Collect a report.";
        } catch (IOException | RuntimeException failed) {
            return "Configuration not confirmed: " + failed.getClass().getSimpleName();
        } finally {
            if (process != null && process.isAlive()) process.destroyForcibly();
            if (output != null) output.delete();
            RestartGuard.release();
        }
    }
}

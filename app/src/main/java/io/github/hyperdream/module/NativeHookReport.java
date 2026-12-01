package io.github.hyperdream.module;

import android.content.Context;
import android.os.SystemClock;
import android.os.UserManager;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.concurrent.TimeUnit;

/** Explicit, read-only root collection. No launcher files, complete logcat, or automatic uploads. */
final class NativeHookReport {
    static final String MODULE = "/data/adb/modules/hyperdream_runtime";
    // Fixed command only: no settings or UI text is interpolated into a shell.
    static final String COMMAND = "test \"$(id -u)\" = 0 || exit 77; "
            + "test \"$(am get-current-user)\" = 0 || exit 78; "
            + "echo RUNTIME_ENVIRONMENT; test ! -x /system_ext/bin/hyos_spawner || echo HYOS_SPAWNER_PRESENT; "
            + "echo NATIVE_MODULE_STATUS; "
            + "if test -d " + MODULE + "; then "
            + "head -c 2048 " + MODULE + "/module.prop; echo; "
            + "echo NATIVE_DURATION_CONFIGURATION; if test -f " + MODULE + "/duration.conf && test ! -L " + MODULE + "/duration.conf; then head -c 32 " + MODULE + "/duration.conf; echo; else echo NO_CONFIG; fi; "
            + "test ! -f " + MODULE + "/disable || echo DISABLED_PENDING_REBOOT; "
            + "test ! -f " + MODULE + "/remove || echo REMOVAL_PENDING_REBOOT; "
            + "else echo NOT_INSTALLED; fi; "
            + "echo CURRENT_LAUNCHER_PIDS; pids=$(pidof com.miui.home); echo \"$pids\"; "
            + "for p in $pids; do case \"$p\" in ''|*[!0-9]*) continue;; esac; "
            + "name=$(tr '\\000' '\\n' < /proc/$p/cmdline | head -n 1); "
            + "test \"$name\" = com.miui.home || continue; "
            + "echo TARGET_MAPS_PID=$p; "
            + "if test -r /proc/$p/maps; then "
            + "awk '{n=split($NF,a,\"/\"); if(a[n]==\"libapp.so\") app=1; "
            + "if(a[n]==\"libapp_launcher.so\") launcher=1; if(a[n]==\"libhyper_os_flutter.so\") engine=1; if(index($NF,\"libhyperdream_runtime.so\")) payload=1} "
            + "END {print \"mapped_libapp=\" (app+0) \" mapped_launcher=\" (launcher+0) \" mapped_engine=\" (engine+0) \" mapped_payload_name=\" (payload+0)}' /proc/$p/maps; "
            + "else echo MAPS_UNAVAILABLE; fi; done; "
            + "echo NATIVE_LOG_HISTORY; "
            + "/system/bin/logcat -g >/dev/null 2>&1 || exit 82; "
            + "/system/bin/logcat -d -v epoch -s HyperDreamNative:I '*:S' 2>&1"
            + " | tail -n 160 | head -c 32768";
    private NativeHookReport() {}

    static String collectRoot(Context context) {
        if (!RestartGuard.begin()) { return "Collection busy: another root operation is running."; }
        Process process = null;
        File output = null;
        try {
            UserManager users = context.getSystemService(UserManager.class);
            if (users == null || !users.isSystemUser()) { return "Root collection supports owner user only."; }
            output = File.createTempFile("native-report-", ".txt", context.getCacheDir());
            process = new ProcessBuilder("su", "-c", COMMAND).redirectErrorStream(true)
                    .redirectOutput(output).start();
            if (!process.waitFor(30, TimeUnit.SECONDS)) { return "Root collection timed out. No native success inferred."; }
            String text;
            try (FileInputStream input = new FileInputStream(output)) {
                byte[] bytes = new byte[49152];
                int count = input.read(bytes);
                text = count <= 0 ? "" : new String(bytes, 0, count, StandardCharsets.UTF_8);
            }
            return "Root collector exit=" + process.exitValue() + "\n"
                    + (text.isEmpty() ? "No output; root may have been denied." : text);
        } catch (IOException unavailable) {
            return "Root collection unavailable: " + unavailable.getClass().getSimpleName();
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt(); return "Root collection interrupted.";
        } catch (RuntimeException denied) {
            return "Root collection failed: " + denied.getClass().getSimpleName();
        } finally {
            if (process != null && process.isAlive()) { process.destroyForcibly(); }
            if (output != null) { output.delete(); }
            RestartGuard.release();
        }
    }

    static String assemble(Context context, String runtime, String nativeOutput) {
        AnimationSettings settings = SettingsStore.read(context);
        return "NATIVE TESTING PAUSED: reported launcher instability. Disable hyperdream_runtime and reboot; use Recover launcher. No live recovery certification.\n\nHYPERDREAM HOOK REPORT\nGenerated: " + new Date()
                + "\nUptime ms: " + SystemClock.elapsedRealtime()
                + "\n\n" + DeviceDiagnostics.describe(context)
                + "\n\nSAVED UI SETTINGS (not proof of application)"
                + "\nDuration enabled=" + settings.enabled + " scale=" + settings.durationScale
                + " curve=" + settings.curve + " scaleDelays=" + settings.scaleDelays
                + "\nSpring: " + SettingsStore.readSpring(context).snapshot()
                + "\n\nCURRENT EVIDENCE / NEXT STEP\n" + NativeDiagnosis.explain(nativeOutput, BuildConfig.BUILD_ID)
                + "\n\nNATIVE DURATION: EXPERIMENTAL / DEVICE EFFECT UNVERIFIED"
                + "\nAn opt-in native duration updater hook is implemented for one exact libapp_launcher.so image."
                + " Both immutable segment hashes must match before hooking. Curves/springs remain NOT IMPLEMENTED natively."
                + "\nExpected Rust file SHA256: df847e90cb030800d33c0a974ec23a721883ec682844194bccc2f3b9631269b0"
                + "\nNative configuration is separate from saved UI settings: install the 1.6 module, explicitly Apply native duration, then restart launcher."
                + " Scale 1.0 and disabled settings deliberately install no duration hook."
                + "\nNative stages: RUNTIME_REGISTRATION(result=0) -> LAUNCHER_SPECIALIZED"
                + " -> OBSERVER_INSTALLED -> IMAGE_SEEN. Observer stages do not mean duration hook installed."
                + "\nDURATION_PROFILE_MISMATCH means no duration hook. DURATION_HOOK_INSTALLED means detour registration only."
                + " DURATION_UPDATE_OBSERVED means the original updater ran. DURATION_RATIO_APPLIED means its ratio field was changed."
                + " None proves a visible transition changed; visual_verified=0 requires your phone test."
                + "\nLogs are historical, may be absent/rotated, and may contain older builds/PIDs."
                + " Compare build=" + BuildConfig.BUILD_ID + " and the launcher PID."
                + " Absence does not prove a loader failure. Module files and mapped libraries do not prove the observer loaded."
                + "\n\nNATIVE COLLECTOR\n" + nativeOutput
                + "\n\nAPK RUNTIME INSPECTION\n" + runtime
                + "\n\nJAVA HOOK HISTORY (separate from native observer)\n" + HookReports.describe(context)
                + "\n\nNo automatic upload. Review this report before sharing.";
    }
}

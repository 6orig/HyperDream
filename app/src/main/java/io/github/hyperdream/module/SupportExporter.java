package io.github.hyperdream.module;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import java.io.*;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.*;

/** Explicit Storage Access Framework exports. Never installs a root module or uploads anything. */
final class SupportExporter {
    private SupportExporter() {}
    static File[] apks(ApplicationInfo info) {
        List<File> files = new ArrayList<>();
        if (info.sourceDir != null) files.add(new File(info.sourceDir));
        if (info.splitSourceDirs != null) for (String split : info.splitSourceDirs) if (split != null) files.add(new File(split));
        return files.toArray(new File[0]);
    }
    static void export(Context context, Uri destination, boolean probe) throws IOException, PackageManager.NameNotFoundException {
        if(probe && NativeSafety.PAUSED)throw new IOException("Native module distribution is paused. Use launcher recovery instead.");
        try (OutputStream output = context.getContentResolver().openOutputStream(destination, "wt")) {
            if (output == null) throw new IOException("Destination unavailable");
            if (probe) { probe(context, output); }
            else {
                ApplicationInfo launcher = context.getPackageManager().getApplicationInfo(TargetPackages.MIUI_HOME, 0);
                SupportArchive.launcher(apks(launcher), output, DeviceDiagnostics.describe(context));
            }
        }
    }
    private static void probe(Context context, OutputStream destination) throws IOException {
        try (ZipOutputStream out = new ZipOutputStream(destination)) {
            for (String name : new String[]{"module.prop", "customize.sh", "zn_modules.txt", "skip_mount", "duration.conf", "META-INF/com/google/android/update-binary", "META-INF/com/google/android/updater-script"}) {
                out.putNextEntry(new ZipEntry(name));
                try (InputStream in = context.getAssets().open(name)) { SupportArchive.copy(in, out, null, 16384); }
                if ("module.prop".equals(name)) out.write(("\n# Build: " + BuildConfig.BUILD_ID + "\n").getBytes(java.nio.charset.StandardCharsets.UTF_8));
                out.closeEntry();
            }
            boolean found = false;
            for (File apk : apks(context.getApplicationInfo())) {
                try (ZipFile source = new ZipFile(apk)) {
                    String path = "lib/arm64-v8a/libhyperdream_runtime.so";
                    ZipEntry entry = source.getEntry(path);
                    if (entry == null) continue;
                    out.putNextEntry(new ZipEntry(path));
                    try (InputStream in = source.getInputStream(entry)) { SupportArchive.copy(in, out, null, 8 * 1024 * 1024); }
                    out.closeEntry(); found = true; break;
                }
            }
            if (!found) throw new IOException("Packaged native probe library unavailable");
        }
    }
}

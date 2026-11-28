package io.github.hyperdream.module;

import java.io.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashSet;
import java.util.Set;
import java.util.zip.*;

/** Copies only named libraries from APK ZIPs. No code execution, root, or arbitrary ZIP paths. */
final class SupportArchive {
    static final String[] LIBRARIES = {"libapp.so", "libapp_launcher.so", "libhyper_os_flutter.so", "libflutter.so"};
    static final long MAX_LIBRARY = 96L * 1024 * 1024;
    private SupportArchive() {}

    static int launcher(File[] apks, OutputStream destination, String identity) throws IOException {
        if (apks == null || apks.length == 0 || apks.length > 32) throw new IOException("Invalid APK list");
        Set<String> copied = new HashSet<>();
        StringBuilder manifest = new StringBuilder(identity).append("\n\nSHA256 library bytes filename\n");
        try (ZipOutputStream out = new ZipOutputStream(destination)) {
            for (File apk : apks) {
                if (apk == null) continue;
                try (ZipFile source = new ZipFile(apk)) {
                    for (String library : LIBRARIES) {
                        if (copied.contains(library)) continue;
                        ZipEntry entry = source.getEntry("lib/arm64-v8a/" + library);
                        if (entry == null || entry.isDirectory()) continue;
                        if (entry.getSize() > MAX_LIBRARY) throw new IOException("Library exceeds size limit");
                        MessageDigest hash = digest();
                        out.putNextEntry(new ZipEntry(library));
                        long count;
                        try (InputStream input = source.getInputStream(entry)) {
                            count = copy(input, out, hash, MAX_LIBRARY);
                        }
                        out.closeEntry(); copied.add(library);
                        manifest.append(hex(hash.digest())).append(' ').append(count).append(' ').append(library).append('\n');
                    }
                }
            }
            if (copied.isEmpty()) throw new IOException("No readable arm64 launcher libraries found");
            for (String library : LIBRARIES) if (!copied.contains(library)) manifest.append("NOT_IN_APK: ").append(library).append('\n');
            manifest.append("\nLibraries absent from these APKs may live in system paths. No process memory or system libraries were collected.\n")
                    .append("Export is diagnostic material, not proof of hook compatibility. Review before sharing. No automatic upload.\n");
            out.putNextEntry(new ZipEntry("REPORT.txt"));
            out.write(manifest.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8)); out.closeEntry();
        }
        return copied.size();
    }

    static long copy(InputStream in, OutputStream out, MessageDigest digest, long limit) throws IOException {
        byte[] buffer = new byte[32768]; long count = 0; int read;
        while ((read = in.read(buffer)) != -1) {
            count += read;
            if (count > limit) throw new IOException("Export size limit exceeded");
            out.write(buffer, 0, read); if (digest != null) digest.update(buffer, 0, read);
        }
        return count;
    }
    private static MessageDigest digest() {
        try { return MessageDigest.getInstance("SHA-256"); }
        catch (NoSuchAlgorithmException impossible) { throw new IllegalStateException(impossible); }
    }
    private static String hex(byte[] bytes) {
        StringBuilder text = new StringBuilder();
        for (byte b : bytes) text.append(Character.forDigit((b >> 4) & 15, 16)).append(Character.forDigit(b & 15, 16));
        return text.toString();
    }
}

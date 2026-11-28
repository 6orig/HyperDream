package io.github.hyperdream.module;

import static org.junit.Assert.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.*;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public final class SupportArchiveTest {
    @Rule public TemporaryFolder temp = new TemporaryFolder();
    private File apk(String... paths) throws Exception {
        File file = temp.newFile();
        try (ZipOutputStream zip = new ZipOutputStream(new FileOutputStream(file))) {
            for (String path : paths) {
                zip.putNextEntry(new ZipEntry(path)); zip.write(new byte[]{1,2,3}); zip.closeEntry();
            }
        }
        return file;
    }
    private Map<String, byte[]> contents(byte[] bytes) throws Exception {
        Map<String, byte[]> result = new HashMap<>();
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) result.put(entry.getName(), zip.readAllBytes());
        }
        return result;
    }
    @Test public void exportsBothAppLibrariesWithChecksumsAndNoOtherFiles() throws Exception {
        File base = apk("lib/arm64-v8a/libapp.so", "lib/arm64-v8a/libapp_launcher.so", "classes.dex", "../secret");
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        assertEquals(2, SupportArchive.launcher(new File[]{base}, out, "test-build"));
        Map<String, byte[]> result = contents(out.toByteArray());
        assertEquals(new HashSet<>(Arrays.asList("libapp.so", "libapp_launcher.so", "REPORT.txt")), result.keySet());
        assertArrayEquals(new byte[]{1,2,3}, result.get("libapp_launcher.so"));
        String report = new String(result.get("REPORT.txt"), StandardCharsets.UTF_8);
        assertTrue(report.contains("039058c6f2c0cb492c533b0a4d14ef77cc0f78abccced5287d84a1a2011cfb81 3 libapp.so"));
        assertTrue(report.contains("NOT_IN_APK: libhyper_os_flutter.so"));
    }
    @Test public void readsSplitsAndDeduplicatesLibraries() throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        assertEquals(2, SupportArchive.launcher(new File[]{apk("lib/arm64-v8a/libapp.so"),
                apk("lib/arm64-v8a/libapp.so", "lib/arm64-v8a/libhyper_os_flutter.so")}, out, "split-build"));
        assertEquals(3, contents(out.toByteArray()).size());
    }
    @Test(expected = IOException.class) public void noNamedLibraryIsAnErrorNotSuccess() throws Exception {
        SupportArchive.launcher(new File[]{apk("lib/x86/libapp.so", "assets/libapp.so")}, new ByteArrayOutputStream(), "test");
    }
    @Test(expected = IOException.class) public void rejectsTooManySources() throws Exception {
        SupportArchive.launcher(new File[33], new ByteArrayOutputStream(), "test");
    }
    @Test(expected = IOException.class) public void streamedCopyIsBoundedEvenWithoutEntrySize() throws Exception {
        SupportArchive.copy(new ByteArrayInputStream(new byte[10]), new ByteArrayOutputStream(), null, 9);
    }
}

package io.github.hyperdream.module;
import static org.junit.Assert.*;
import java.io.*;
import java.util.zip.*;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
public final class RustImageIdentityTest {
    @Rule public TemporaryFolder temp=new TemporaryFolder();
    @Test public void unknownBytesCannotPassSourceIdentity() throws Exception {
        File apk=temp.newFile();try(ZipOutputStream zip=new ZipOutputStream(new FileOutputStream(apk))){zip.putNextEntry(new ZipEntry("lib/arm64-v8a/libapp_launcher.so"));zip.write(new byte[]{1,2,3});zip.closeEntry();}
        String result=RustImageIdentity.describe(new File[]{apk});assertTrue(result.contains("SOURCE IMAGE MISMATCH"));assertFalse(result.contains("SOURCE IMAGE MATCH:"));assertTrue(result.contains("039058c6f2c0cb492c533b0a4d14ef77cc0f78abccced5287d84a1a2011cfb81"));
    }
    @Test public void missingAndExcessiveInputsNeverImplyCompatibility(){assertTrue(RustImageIdentity.describe(null).contains("INCOMPLETE"));assertTrue(RustImageIdentity.describe(new File[33]).contains("INCOMPLETE"));assertTrue(RustImageIdentity.describe(new File[]{new File("/missing.apk")}).contains("incomplete"));}
}

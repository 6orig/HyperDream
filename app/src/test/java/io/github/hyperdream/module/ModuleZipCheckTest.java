package io.github.hyperdream.module;
import static org.junit.Assert.*;
import java.io.*;import java.util.zip.*;
import org.junit.*;import org.junit.rules.TemporaryFolder;
public final class ModuleZipCheckTest {
    @Rule public TemporaryFolder temp=new TemporaryFolder();
    private File archive(String... names)throws Exception{File f=temp.newFile();try(ZipOutputStream zip=new ZipOutputStream(new FileOutputStream(f))){for(String name:names){zip.putNextEntry(new ZipEntry(name));zip.write(name.endsWith("updater-script")?"#MAGISK\n".getBytes():new byte[]{1,2,3});zip.closeEntry();}}return f;}
    @Test public void distinguishesOuterDownloadApkAndIncompleteModule()throws Exception{
        assertTrue(ModuleZipCheck.check(archive("app.apk","inner.zip")).contains("not the inner"));
        assertTrue(ModuleZipCheck.check(archive("AndroidManifest.xml","classes.dex")).contains("This is an APK"));
        assertTrue(ModuleZipCheck.check(archive("module.prop")).contains("META-INF"));
    }
    @Test public void completeStructureIsNotMistakenForHookSuccess()throws Exception{
        String result=ModuleZipCheck.check(archive("module.prop","META-INF/com/google/android/update-binary","META-INF/com/google/android/updater-script","customize.sh","zn_modules.txt","duration.conf","lib/arm64-v8a/libhyperdream_runtime.so"));
        assertTrue(result.contains("DO NOT INSTALL"));assertTrue(result.contains("CRCs passed"));assertTrue(result.contains("does NOT establish"));
    }
    @Test public void randomDataIsRejected()throws Exception{File f=temp.newFile();try(FileOutputStream o=new FileOutputStream(f)){o.write(new byte[]{0,1,2});}assertTrue(ModuleZipCheck.check(f).contains("corrupt ZIP"));}
}

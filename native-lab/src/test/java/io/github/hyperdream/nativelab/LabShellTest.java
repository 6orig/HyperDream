package io.github.hyperdream.nativelab;
import static org.junit.Assert.*;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.io.*;
import java.util.concurrent.TimeUnit;
public final class LabShellTest {
    @Rule public TemporaryFolder temp=new TemporaryFolder();
    private Path base,files,dir,tools;
    private void write(Path p,String s)throws IOException{Files.write(p,s.getBytes(StandardCharsets.UTF_8));}
    private String read(Path p)throws IOException{return new String(Files.readAllBytes(p),StandardCharsets.UTF_8);}
    private void tool(String name,String body)throws Exception{Path p=tools.resolve(name);write(p,"#!/bin/sh\n"+body+"\n");assertTrue(p.toFile().setExecutable(true));}
    @Before public void setup()throws Exception{
        base=Files.createDirectory(temp.getRoot().toPath().resolve("com.miui.home"));files=Files.createDirectory(base.resolve("files"));dir=files.resolve("hyperdream-native-lab");tools=Files.createDirectory(temp.getRoot().toPath().resolve("bin"));
        tool("id","echo 0");tool("am","echo 0");tool("cmd","echo 'package:com.miui.home uid:10042'");tool("restorecon","exit 0");
        tool("stat","if [ \"$2\" = %u ]; then case \"$3\" in \"$LAB_BASE\"|\"$LAB_BASE/files\") echo 10042;; *) echo 0;; esac; else /usr/bin/stat \"$@\"; fi");
    }
    private int run(int mode)throws Exception{
        String c=LabPolicy.command(mode,1500,"1234abcd").replace("/data/user/0/com.miui.home",base.toString())
            .replace("/data/adb/modules/hyperdream_runtime",temp.getRoot().toPath().resolve("legacy").toString())
            .replace("/data/adb/modules_update/hyperdream_runtime",temp.getRoot().toPath().resolve("legacy-update").toString());
        assertFalse(c.contains("/data/user/0/"));assertFalse(c.contains("/data/adb/"));ProcessBuilder b=new ProcessBuilder("sh","-c",c).redirectErrorStream(true);
        b.environment().put("PATH",tools+":"+System.getenv("PATH"));b.environment().put("LAB_BASE",base.toString());
        Process p=b.start();assertTrue(p.waitFor(5,TimeUnit.SECONDS));String text=new String(p.getInputStream().readAllBytes(),StandardCharsets.UTF_8);
        if(p.exitValue()==0)assertTrue(text.contains(LabPolicy.SAVED));return p.exitValue();
    }
    @Test public void defaultProbeOptinAndOffWriteOnlyOwnFile()throws Exception{
        Path original=files.resolve("home-layout");write(original,"preserve");
        for(int mode:new int[]{1,2,0}){assertEquals(0,run(mode));assertEquals("HDL2\n"+mode+"\n1500\n1234abcd\n",read(dir.resolve("duration.conf")));}
        assertEquals("preserve",read(original));
    }
    @Test public void oldNativeModuleMustAlreadyBeDisabled()throws Exception{
        Path legacy=Files.createDirectory(temp.getRoot().toPath().resolve("legacy"));assertEquals(88,run(2));assertFalse(Files.exists(dir));
        write(legacy.resolve("disable"),"");assertEquals(0,run(1));
        Files.createDirectory(temp.getRoot().toPath().resolve("legacy-update"));assertEquals(88,run(2));
    }
    @Test public void noRootNoDirectory()throws Exception{tool("id","echo 2000");assertEquals(77,run(2));assertFalse(Files.exists(dir));}
    @Test public void wrongPackageUidNoDirectory()throws Exception{tool("cmd","echo 'package:com.miui.home uid:10043'");assertEquals(81,run(2));assertFalse(Files.exists(dir));}
    @Test public void directorySymlinkRefused()throws Exception{Path victim=Files.createDirectory(temp.getRoot().toPath().resolve("victim"));Files.createSymbolicLink(dir,victim);assertEquals(82,run(2));assertFalse(Files.exists(victim.resolve("duration.conf")));}
    @Test public void fileSymlinkRefused()throws Exception{Files.createDirectory(dir);Path victim=temp.getRoot().toPath().resolve("victim");write(victim,"preserve");Files.createSymbolicLink(dir.resolve("duration.conf"),victim);assertEquals(84,run(2));assertEquals("preserve",read(victim));}
    @Test public void hardlinkRefused()throws Exception{Files.createDirectory(dir);Path victim=temp.getRoot().toPath().resolve("victim");write(victim,"preserve");Files.createLink(dir.resolve("duration.conf"),victim);assertEquals(84,run(2));assertEquals("preserve",read(victim));}
    @Test public void failedRestoreconNeverClaimsSaved()throws Exception{tool("restorecon","exit 1");assertEquals(83,run(2));assertFalse(Files.exists(dir.resolve("duration.conf")));}
}

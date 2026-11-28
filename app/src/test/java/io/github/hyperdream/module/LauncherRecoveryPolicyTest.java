package io.github.hyperdream.module;

import io.github.hyperdream.recoverycore.RecoveryPolicy;
import static org.junit.Assert.*;
import java.io.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import org.junit.*;
import org.junit.rules.TemporaryFolder;

/** Executes the exact fixed rollback shell against isolated fixtures, never /data/adb. */
public final class LauncherRecoveryPolicyTest {
    @Rule public TemporaryFolder temp=new TemporaryFolder();
    private Path root,installed,pending,tools;
    @Before public void setup() throws Exception {
        root=temp.getRoot().toPath(); installed=root.resolve("installed");pending=root.resolve("pending");tools=Files.createDirectory(root.resolve("bin"));
        tool("id","echo 0");tool("am","echo 0");tool("stat","if [ \"$2\" = %u ]; then echo 0; else /usr/bin/stat \"$@\"; fi");
    }
    private void write(Path path,String text)throws IOException{Files.write(path,text.getBytes(StandardCharsets.UTF_8));}
    private String read(Path path)throws IOException{return new String(Files.readAllBytes(path),StandardCharsets.UTF_8);}
    private void tool(String name,String body)throws Exception{Path file=tools.resolve(name);write(file,"#!/bin/sh\n"+body+"\n");assertTrue(file.toFile().setExecutable(true));}
    private void module(Path dir)throws Exception{Files.createDirectory(dir);write(dir.resolve("module.prop"),"id=hyperdream_runtime\nversionCode=19\n");write(dir.resolve("duration.conf"),"HDD1\n1\n1500\n");}
    private String[] run()throws Exception{
        String command=RecoveryPolicy.COMMAND.replace("/data/adb/modules/hyperdream_runtime",installed.toString()).replace("/data/adb/modules_update/hyperdream_runtime",pending.toString());
        assertFalse(command.contains("/data/adb/"));
        ProcessBuilder builder=new ProcessBuilder("sh","-c",command).redirectErrorStream(true);
        builder.environment().put("PATH",tools+":"+System.getenv("PATH"));
        Process p=builder.start();String out=new String(p.getInputStream().readAllBytes(),StandardCharsets.UTF_8);return new String[]{Integer.toString(p.waitFor()),out};
    }
    private void off(Path dir)throws Exception{assertTrue(Files.isRegularFile(dir.resolve("disable")));assertEquals("HDD1\n0\n1000\n",read(dir.resolve("duration.conf")));}
    @Test public void installedAndPendingAreDisabledIdempotentlyWithoutTouchingOthers()throws Exception{
        module(installed);module(pending);Path other=root.resolve("other");module(other);
        for(int i=0;i<2;i++){String[] r=run();assertEquals("0",r[0]);assertTrue(r[1].contains(RecoveryPolicy.DISABLED));off(installed);off(pending);}
        assertFalse(Files.exists(other.resolve("disable")));assertEquals("HDD1\n1\n1500\n",read(other.resolve("duration.conf")));
    }
    @Test public void absentIsNotReportedAsDisabled()throws Exception{String[] r=run();assertEquals("0",r[0]);assertTrue(r[1].contains(RecoveryPolicy.ABSENT));assertFalse(r[1].contains(RecoveryPolicy.DISABLED));}
    @Test public void deniedRootAndSecondaryUserDoNotWrite()throws Exception{
        module(installed);tool("id","echo 2000");assertEquals("77",run()[0]);assertFalse(Files.exists(installed.resolve("disable")));
        tool("id","echo 0");tool("am","echo 10");assertEquals("78",run()[0]);assertFalse(Files.exists(installed.resolve("disable")));
    }
    @Test public void wrongIdentityFailsClosedButPendingStillGetsDisabled()throws Exception{
        module(installed);module(pending);write(installed.resolve("module.prop"),"id=unrelated\n");String[] r=run();assertEquals("90",r[0]);assertFalse(Files.exists(installed.resolve("disable")));off(pending);assertFalse(RecoveryPolicy.confirmed(90,r[1]));
    }
    @Test public void directoryAndMarkerSymlinksNeverFollowed()throws Exception{
        Path other=root.resolve("other");module(other);Files.createSymbolicLink(installed,other);assertEquals("90",run()[0]);assertFalse(Files.exists(other.resolve("disable")));
        Files.delete(installed);module(installed);Path victim=root.resolve("victim");write(victim,"preserve");Files.createSymbolicLink(installed.resolve("disable"),victim);assertEquals("90",run()[0]);assertEquals("preserve",read(victim));
    }
    @Test public void unsafeConfigStillLeavesDisableMarkerButNeverClaimsCompletion()throws Exception{
        module(installed);Files.delete(installed.resolve("duration.conf"));Path victim=root.resolve("victim");write(victim,"preserve");Files.createSymbolicLink(installed.resolve("duration.conf"),victim);
        String[] r=run();assertEquals("90",r[0]);assertTrue(Files.exists(installed.resolve("disable")));assertEquals("preserve",read(victim));assertFalse(RecoveryPolicy.confirmed(90,r[1]));
    }
    @Test public void incompleteFilesystemCannotBecomeSuccess()throws Exception{
        module(installed);Files.createDirectory(installed.resolve("disable"));assertEquals("90",run()[0]);assertEquals("HDD1\n1\n1500\n",read(installed.resolve("duration.conf")));
    }
    @Test public void noDestructiveOperationsOrRebootsInFixedPolicy(){
        String c=RecoveryPolicy.COMMAND;
        for(String forbidden:new String[]{"rm ","reboot","force-stop","pm clear","settings put","/system/","/data/data/","kill ","chown"})assertFalse(c.contains(forbidden));
        assertFalse(RecoveryPolicy.confirmed(77,RecoveryPolicy.DISABLED));assertFalse(RecoveryPolicy.confirmed(0,""));assertFalse(RecoveryPolicy.confirmed(0,null));
    }
}

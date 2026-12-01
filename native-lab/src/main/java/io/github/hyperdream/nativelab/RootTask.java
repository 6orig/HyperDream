package io.github.hyperdream.nativelab;
import android.content.Context;
import android.os.UserManager;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
final class RootTask {
    static final AtomicBoolean RUNNING=new AtomicBoolean();
    static final class Result {
        final int code;final String text;
        Result(int c,String t){code=c;text=t;}
    }
    static Result run(Context context,String command) {
        if(!RUNNING.compareAndSet(false,true))return new Result(-1,"Busy. No request made.");
        Process process=null;File output=null;
        try {
            UserManager user=context.getSystemService(UserManager.class);
            if(user==null||!user.isSystemUser())return new Result(-1,"Owner user 0 only. No request made.");
            output=File.createTempFile("native-lab-",".txt",context.getCacheDir());
            process=new ProcessBuilder("su","-c",command).redirectErrorStream(true).redirectOutput(output).start();
            if(!process.waitFor(30,TimeUnit.SECONDS))return new Result(-1,"Timed out; state UNKNOWN. Disable HyperDream Native Lab in LSPosed and reboot if you were applying settings.");
            try(FileInputStream in=new FileInputStream(output)) {
                byte[] data=new byte[20000];int n=in.read(data);
                return new Result(process.exitValue(),n>0?new String(data,0,n,StandardCharsets.UTF_8):"No command output");
            }
        } catch(InterruptedException interrupted) {Thread.currentThread().interrupt();return new Result(-1,"Interrupted; state UNKNOWN.");}
        catch(IOException|RuntimeException failure) {return new Result(-1,"Root operation unavailable: "+failure.getClass().getSimpleName()+". State unconfirmed.");}
        finally {if(process!=null&&process.isAlive())process.destroyForcibly();if(output!=null)output.delete();RUNNING.set(false);}
    }
    private RootTask(){}
}

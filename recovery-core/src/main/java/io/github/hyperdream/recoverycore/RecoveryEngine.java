package io.github.hyperdream.recoverycore;

import android.content.Context;
import android.os.UserManager;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public final class RecoveryEngine {
    private static final AtomicBoolean RUNNING=new AtomicBoolean();
    public static String disableOwnModule(Context context){
        if(!RUNNING.compareAndSet(false,true))return "Busy: a HyperDream recovery request is already running.";
        Process process=null;File output=null;
        try{
            UserManager user=context.getSystemService(UserManager.class);
            if(user==null||!user.isSystemUser())return "Owner user 0 only. No module changes requested.";
            output=File.createTempFile("hyperdream-recovery-",".txt",context.getCacheDir());
            process=new ProcessBuilder("su","-c",RecoveryPolicy.COMMAND).redirectErrorStream(true).redirectOutput(output).start();
            if(!process.waitFor(30,TimeUnit.SECONDS))return "Timed out. Changes may be partial; do not assume recovery. Disable HyperDream Native Duration Test in your root manager and reboot.";
            String text;
            try(FileInputStream in=new FileInputStream(output)){byte[] bytes=new byte[4096];int n=in.read(bytes);text=n<=0?"":new String(bytes,0,n,StandardCharsets.UTF_8);}
            if(RecoveryPolicy.confirmed(process.exitValue(),text)){
                if(text.contains(RecoveryPolicy.DISABLED))return "HyperDream native module disable markers and disabled duration configuration verified on disk (including a pending update, if present). REBOOT THE DEVICE NOW using the power menu. A launcher-only restart cannot unload inherited native hooks. This does not prove Home has recovered or repair damaged launcher files/data.";
                return "No HyperDream native module found in the installed or pending-update locations. A previously loaded copy may remain in memory: reboot. If Home still fails, disable HyperDream in LSPosed too and collect the error. No other modules, launcher data or system files were changed.";
            }
            return "Recovery NOT fully confirmed (root command exit="+process.exitValue()+"). Some disable markers may already have been written. Use your root manager to disable HyperDream Native Duration Test and reboot. No launcher health success is claimed.";
        }catch(InterruptedException interrupted){Thread.currentThread().interrupt();return "Interrupted; module state unknown. Disable HyperDream Native Duration Test manually and reboot.";}
        catch(IOException|RuntimeException unavailable){return "Recovery unavailable: "+unavailable.getClass().getSimpleName()+". Allow the explicit root request, or disable HyperDream Native Duration Test in your root manager and reboot.";}
        finally{if(process!=null&&process.isAlive())process.destroyForcibly();if(output!=null)output.delete();RUNNING.set(false);}
    }
    private RecoveryEngine(){}
}

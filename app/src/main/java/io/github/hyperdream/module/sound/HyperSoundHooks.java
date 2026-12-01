package io.github.hyperdream.module.sound;
import android.content.Context;
import android.media.*;
import android.net.Uri;
import java.util.*;
import de.robv.android.xposed.*;

/** Sound-only adapters. Missing OEM classes/methods fail open; no auth/lifecycle result is ever replaced. */
public final class HyperSoundHooks {
    private static final Map<Object,Integer> USAGES=Collections.synchronizedMap(new WeakHashMap<>());
    private static final StringBuilder COVERAGE=new StringBuilder("HyperSound registration (not invocation/visual proof):\n");
    private interface Action { void run(XC_MethodHook.MethodHookParam p)throws Throwable; }
    private static XC_MethodHook before(Action action){return new XC_MethodHook(){@Override protected void beforeHookedMethod(MethodHookParam p){try{action.run(p);}catch(Throwable ignored){/* original executes */}}};}
    private static XC_MethodHook after(Action action){return new XC_MethodHook(){@Override protected void afterHookedMethod(MethodHookParam p){if(p.hasThrowable())return;try{action.run(p);}catch(Throwable ignored){/* preserve original */}}};}
    private static void hook(ClassLoader loader,String cls,String method,XC_MethodHook callback){
        try{Class<?> type=XposedHelpers.findClass(cls,loader);int n=XposedBridge.hookAllMethods(type,method,callback).size();COVERAGE.append(cls).append('.').append(method).append(n==0?": MISSING\n":": REGISTERED "+n+"\n");}
        catch(Throwable absent){COVERAGE.append(cls).append('.').append(method).append(": UNSUPPORTED\n");}
    }
    private static Context context(Object object){if(object instanceof Context)return (Context)object;try{Object c=XposedHelpers.getObjectField(object,"mContext");return c instanceof Context?(Context)c:null;}catch(Throwable missing){return null;}}
    public static void install(ClassLoader loader,boolean framework){
        // Only framework-owned AudioService effects or selected app processes enter this code.
        hook(loader,"android.media.MediaPlayer","setAudioAttributes",before(p->{if(p.args.length>0&&p.args[0] instanceof AudioAttributes)USAGES.put(p.thisObject,((AudioAttributes)p.args[0]).getUsage());}));
        hook(loader,"android.media.Ringtone","setAudioAttributes",before(p->{if(p.args.length>0&&p.args[0] instanceof AudioAttributes)USAGES.put(p.thisObject,((AudioAttributes)p.args[0]).getUsage());}));
        XC_MethodHook source=before(p->{
            for(int i=0;i<p.args.length;i++){
                Object arg=p.args[i];Uri uri=arg instanceof Uri?(Uri)arg:arg instanceof String?Uri.parse((String)arg):null;
                if(uri==null||SoundPolicy.AUTHORITY.equals(uri.getAuthority()))continue;
                SoundEvent event=SoundPolicy.file(uri.getPath());
                Integer usage=USAGES.get(p.thisObject);
                if(!SoundPolicy.fileUsageAllowed(usage))continue;
                if(event==null&&usage!=null&&usage==AudioAttributes.USAGE_NOTIFICATION)event=SoundEvent.NOTIFICATION;
                // All shutter-like paths preserve enforced camera sound policy.
                if(event==SoundEvent.SCREENSHOT && cameraEnforced(p.thisObject))continue;
                if(SoundRuntime.configured(event))p.args[i]=arg instanceof Uri?SoundRuntime.uri(event):SoundRuntime.uri(event).toString();
            }
        });
        // Only Context+Uri overloads support content providers; never replace raw path strings with content://.
        hook(loader,"android.media.MediaPlayer","setDataSource",before(p->{if(p.args.length>=2&&p.args[0] instanceof Context&&p.args[1] instanceof Uri)sourceBefore(p);}));
        hook(loader,"android.media.Ringtone","setUri",source);
        hook(loader,"android.media.MediaActionSound","play",before(p->{if(p.args.length==1&&Integer.valueOf(MediaActionSound.SHUTTER_CLICK).equals(p.args[0])&&!cameraEnforced(p.thisObject)&&SoundRuntime.play(SoundEvent.CAMERA))p.setResult(null);}));
        if(framework){
            String pwm="com.android.server.policy.PhoneWindowManager";
            hook(loader,pwm,"init",after(p->{for(Object arg:p.args)if(arg instanceof Context){Context c=(Context)arg;SoundRuntime.init(c);SoundRuntime.report(c,COVERAGE.toString());break;}}));
            hook(loader,pwm,"screenTurnedOn",after(p->{if(p.args.length==0||Integer.valueOf(0).equals(p.args[0]))SoundRuntime.play(SoundEvent.SCREEN_ON);}));
            hook(loader,pwm,"screenTurnedOff",after(p->{if(p.args.length==0||Integer.valueOf(0).equals(p.args[0]))SoundRuntime.play(SoundEvent.SCREEN_OFF);}));
            // Authentication is NOT in PhoneWindowManager; observe fingerprint-specific clients after OEM processing.
            for(String cls:new String[]{"com.android.server.biometrics.sensors.fingerprint.aidl.FingerprintAuthenticationClient","com.android.server.biometrics.sensors.fingerprint.hidl.FingerprintAuthenticationClient"})
                hook(loader,cls,"onAuthenticated",after(p->{if(p.args.length>=2&&p.args[1] instanceof Boolean)SoundRuntime.play((Boolean)p.args[1]?SoundEvent.FINGERPRINT_OK:SoundEvent.FINGERPRINT_FAIL);}));
            String audio="com.android.server.audio.AudioService";
            XC_MethodHook effects=before(p->{if(p.args.length>0&&p.args[0] instanceof Integer){
                if((Boolean)XposedHelpers.callMethod(p.thisObject,"isStreamMute",AudioManager.STREAM_SYSTEM))return;
                if(p.args.length>1&&p.args[1] instanceof Float&&(Float)p.args[1]==0f)return;
                SoundEvent e=SoundPolicy.effect((Integer)p.args[0]);if(((java.lang.reflect.Method)p.method).getReturnType()==void.class&&SoundRuntime.play(e)){Class<?> r=((java.lang.reflect.Method)p.method).getReturnType();if(r==void.class)p.setResult(null);}}});
            hook(loader,audio,"playSoundEffectVolume",effects);
            hook(loader,"com.android.server.am.ActivityManagerService","finishBooting",after(p->{Context c=context(p.thisObject);SoundRuntime.init(c);new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(()->SoundRuntime.play(SoundEvent.BOOT),30000);}));
        }else{
            hook(loader,"android.app.Application","attach",after(p->{if(p.args.length>0&&p.args[0] instanceof Context){Context c=(Context)p.args[0];SoundRuntime.init(c);SoundRuntime.report(c,COVERAGE.toString());}}));
            hook(loader,"com.android.nfc.NfcService","playSound",before(p->{if(p.args.length==1&&Integer.valueOf(1).equals(p.args[0])&&SoundRuntime.play(SoundEvent.NFC))p.setResult(null);}));
        }
        XposedBridge.log(COVERAGE.toString());
    }
    // Avoid reflection into XC_MethodHook protected methods: common URI adapter is called directly below.
    private static void sourceBefore(XC_MethodHook.MethodHookParam p){
        Uri uri=(Uri)p.args[1];if(SoundPolicy.AUTHORITY.equals(uri.getAuthority()))return;
        SoundEvent event=SoundPolicy.file(uri.getPath());Integer usage=USAGES.get(p.thisObject);
        if(!SoundPolicy.fileUsageAllowed(usage))return;
        if(event==null&&usage!=null&&usage==AudioAttributes.USAGE_NOTIFICATION)event=SoundEvent.NOTIFICATION;
        if(event==SoundEvent.SCREENSHOT&&cameraEnforced(p.thisObject))return;
        if(SoundRuntime.configured(event))p.args[1]=SoundRuntime.uri(event);
    }
    private static boolean cameraEnforced(Object ignored){
        // Hidden system API, queried read-only. If unavailable, do not override a camera-like cue.
        try{return (Boolean)XposedHelpers.callStaticMethod(AudioManager.class,"isCameraSoundForced");}catch(Throwable unknown){return true;}
    }
    private HyperSoundHooks(){}
}

package io.github.hyperdream.module.sound;
import android.app.NotificationManager;
import android.content.Context;
import android.media.*;
import android.net.Uri;
import android.os.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import de.robv.android.xposed.XposedBridge;

/** Process-local preloader. Never performs provider I/O or decoding on a framework hook thread. */
final class SoundRuntime {
    private static final AtomicBoolean STARTED=new AtomicBoolean();
    private static volatile Map<SoundEvent,Integer> ready=Collections.emptyMap();
    private static volatile Context context;private static volatile SoundPool pool;
    private static final java.util.concurrent.ConcurrentHashMap<SoundEvent,Long> LAST=new java.util.concurrent.ConcurrentHashMap<>();
    static Uri uri(SoundEvent e){return Uri.parse("content://"+SoundPolicy.AUTHORITY+"/hypersound/"+e.name());}
    static boolean owner(){return android.os.Process.myUid()/100000==0;}
    static void init(Context c){if(c==null||!owner()||!STARTED.compareAndSet(false,true))return;context=c;
        HandlerThread thread=new HandlerThread("HyperSound-loader",android.os.Process.THREAD_PRIORITY_BACKGROUND);thread.start();Handler handler=new Handler(thread.getLooper());
        handler.post(new Runnable(){int attempts;
            @Override public void run(){try{
                Bundle config=c.getContentResolver().call(Uri.parse("content://"+SoundPolicy.AUTHORITY),SoundPolicy.METHOD,null,null);
                if(config==null)throw new IllegalStateException();
                if(!config.getBoolean("enabled")){thread.quitSafely();return;}
                SoundPool sounds=new SoundPool.Builder().setMaxStreams(3).setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();pool=sounds;
                Map<Integer,SoundEvent> loading=new java.util.concurrent.ConcurrentHashMap<>();
                Map<SoundEvent,Integer> loaded=new java.util.concurrent.ConcurrentHashMap<>();
                sounds.setOnLoadCompleteListener((p,id,status)->{SoundEvent event=loading.get(id);if(status==0&&event!=null){loaded.put(event,id);EnumMap<SoundEvent,Integer> snapshot=new EnumMap<>(SoundEvent.class);snapshot.putAll(loaded);ready=Collections.unmodifiableMap(snapshot);}});
                for(SoundEvent e:SoundEvent.values())if(e.implemented()&&config.getBoolean(e.name())){
                    try(android.content.res.AssetFileDescriptor fd=c.getContentResolver().openAssetFileDescriptor(uri(e),"r")){
                        if(fd!=null){int id=sounds.load(fd,1);if(id>0)loading.put(id,e);}
                    }catch(Exception failure){XposedBridge.log("[HyperSound] Clip unavailable: "+e.name());}
                }
                // callbacks are delivered to this looper; release it only after process termination.
            }catch(Exception unavailable){if(++attempts<6)handler.postDelayed(this,10000);else thread.quitSafely();}}
        });
    }
    static boolean permitted(){try{Context c=context;if(c==null)return false;AudioManager audio=c.getSystemService(AudioManager.class);NotificationManager dnd=c.getSystemService(NotificationManager.class);
        int current=(Integer)de.robv.android.xposed.XposedHelpers.callStaticMethod(android.app.ActivityManager.class,"getCurrentUser");
        return audio!=null&&dnd!=null&&SoundPolicy.playbackAllowed(audio.getRingerMode(),dnd.getCurrentInterruptionFilter(),audio.getStreamVolume(AudioManager.STREAM_SYSTEM),current);
    }catch(RuntimeException unavailable){return false;}}
    static boolean lockSoundsEnabled(){try{return context!=null&&android.provider.Settings.System.getInt(context.getContentResolver(),"lockscreen_sounds_enabled",1)!=0;}catch(RuntimeException unavailable){return false;}}
    static boolean effectsEnabled(){try{return context!=null&&android.provider.Settings.System.getInt(context.getContentResolver(),android.provider.Settings.System.SOUND_EFFECTS_ENABLED,0)!=0;}catch(RuntimeException unavailable){return false;}}
    static boolean configured(SoundEvent event){return event!=null&&ready.containsKey(event)&&permitted();}
    static boolean play(SoundEvent event){if(!configured(event))return false;
        long now=SystemClock.elapsedRealtime();Long previous=LAST.put(event,now);if(previous!=null&&now-previous<100)return false;
        try{Integer id=ready.get(event);return id!=null&&pool!=null&&pool.play(id,1,1,1,0,1)!=0;}catch(RuntimeException failure){return false;}}
    static void report(Context c,String detail){if(c==null)return;new Thread(()->{try{Bundle b=new Bundle();b.putString("text",detail);c.getContentResolver().call(Uri.parse("content://"+SoundPolicy.AUTHORITY),SoundPolicy.REPORT,null,b);}catch(RuntimeException ignored){/* framework must not depend on diagnostic transport */}},"HyperSound-report").start();}
    private SoundRuntime(){}
}

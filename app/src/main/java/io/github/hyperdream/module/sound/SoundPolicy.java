package io.github.hyperdream.module.sound;
import java.util.Locale;
public final class SoundPolicy {
    public static final String METHOD="hypersound_settings", REPORT="hypersound_report";
    public static final String AUTHORITY="io.github.hyperdream.module.settings";
    public static boolean target(String pkg,String process){return ("android".equals(pkg)&&"android".equals(process))
        ||("com.android.systemui".equals(pkg)&&"com.android.systemui".equals(process))
        ||("com.android.nfc".equals(pkg)&&"com.android.nfc".equals(process))
        ||("com.android.camera".equals(pkg)&&"com.android.camera".equals(process));}
    public static boolean reader(int uid,int own,String[] packages){
        if(uid==own || uid==1000)return true;
        if(packages!=null)for(String p:packages)if("com.android.systemui".equals(p)||"com.android.nfc".equals(p)||"com.android.camera".equals(p))return true;
        return false;
    }
    public static boolean playbackAllowed(int ringer,int filter,int systemVolume,int currentUser){return ringer==2&&filter==1&&systemVolume>0&&currentUser==0;}
    public static boolean fileUsageAllowed(Integer usage){return usage==null||usage==0||usage==13||usage==5;}
    public static boolean enteringLowStorage(int oldLevel,int newLevel){return oldLevel>=-1&&oldLevel<=2&&newLevel>=1&&newLevel<=2&&oldLevel<1;}
    public static boolean errorTone(int stream,int volume,int tone){return stream==1&&volume>0&&tone==26;}
    public static boolean volumeFeedback(long elapsed,long window){return window>0&&window<=5000&&elapsed>=0&&elapsed<window;}
    public static SoundEvent effect(int id){if(id==0)return SoundEvent.TOUCH;if(id>=5&&id<=9)return SoundEvent.KEYBOARD;return null;}
    public static SoundEvent file(String path){
        if(path==null)return null;
        String name=path.substring(path.lastIndexOf('/')+1).toLowerCase(Locale.ROOT);
        if(name.matches("unlock\\.(ogg|wav|mp3)"))return SoundEvent.UNLOCK;
        if(name.matches("lock\\.(ogg|wav|mp3)"))return SoundEvent.LOCK;
        if(name.matches("lowbattery\\.(ogg|wav|mp3)"))return SoundEvent.LOW_BATTERY;
        if(name.matches("(chargingstarted|wirelesschargingstarted)\\.(ogg|wav|mp3)"))return SoundEvent.CHARGING;
        if(name.matches("(camera_click|screenshot)\\.(ogg|wav|mp3)"))return SoundEvent.SCREENSHOT;
        return null;
    }
    private SoundPolicy(){}
}

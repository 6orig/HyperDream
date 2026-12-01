package io.github.hyperdream.module;
import static org.junit.Assert.*;
import io.github.hyperdream.module.sound.*;
import android.net.Uri;
import android.content.Context;
import android.content.pm.ProviderInfo;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import java.io.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk=35)
public final class HyperSoundProviderTest {
    private Context context;private SettingsProvider provider;
    @Before public void setup(){context=RuntimeEnvironment.getApplication();SoundStore.prefs(context).edit().clear().commit();provider=new SettingsProvider();ProviderInfo info=new ProviderInfo();info.authority=SoundPolicy.AUTHORITY;provider.attachInfo(context,info);}
    private void clip(SoundEvent e)throws Exception{File file=SoundStore.file(context,e);file.getParentFile().mkdirs();try(FileOutputStream out=new FileOutputStream(file)){out.write(new byte[]{1,2,3});}}
    @Test public void masterDefaultsOffAndMissingClipIsNotEnabled(){SoundStore.prefs(context).edit().putBoolean(SoundEvent.LOCK.name(),true).commit();android.os.Bundle b=provider.call(SoundPolicy.METHOD,null,null);assertFalse(b.getBoolean("enabled"));assertFalse(b.getBoolean("LOCK"));}
    @Test public void snapshotIncludesOnlyImportedEnabledEvents()throws Exception{clip(SoundEvent.LOCK);SoundStore.prefs(context).edit().putBoolean("enabled",true).putBoolean("LOCK",true).commit();assertTrue(provider.call(SoundPolicy.METHOD,null,null).getBoolean("LOCK"));SoundStore.prefs(context).edit().putBoolean("LOCK",false).commit();assertFalse(provider.call(SoundPolicy.METHOD,null,null).getBoolean("LOCK"));}
    @Test public void soundEndpointIsReadOnlyAndEnumDerived()throws Exception{
        clip(SoundEvent.LOCK);Uri uri=Uri.parse("content://"+SoundPolicy.AUTHORITY+"/hypersound/LOCK");
        try(android.os.ParcelFileDescriptor fd=provider.openFile(uri,"r")){assertNotNull(fd);}
        try(android.content.res.AssetFileDescriptor audio=provider.openAssetFile(uri,"r")){assertEquals(3,audio.getLength());assertEquals(0,audio.getStartOffset());}
        for(String path:new String[]{"/hypersound/../LOCK","/hypersound/unknown","/other/LOCK","/hypersound/LOCK/extra"}){
            try{provider.openFile(Uri.parse("content://"+SoundPolicy.AUTHORITY+path),"r");fail(path);}catch(FileNotFoundException expected){}
        }
        try{provider.openFile(uri,"rw");fail("write access");}catch(FileNotFoundException expected){}
    }
    @Test public void processReportsAreBoundedAndSeparateFromLauncherReports(){android.os.Bundle b=new android.os.Bundle();b.putString("text","HyperSound REGISTERED; not invocation proof");provider.call(SoundPolicy.REPORT,null,b);assertTrue(SoundStore.prefs(context).getString("last_report","").contains("not invocation proof"));b.putString("text","x".repeat(12001));provider.call(SoundPolicy.REPORT,null,b);assertFalse(SoundStore.prefs(context).getString("last_report","").contains("xxxxx"));}
}

package io.github.hyperdream.module;
import io.github.hyperdream.module.sound.*;
import static org.junit.Assert.*;
import org.junit.Test;
public final class HyperSoundPolicyTest {
    @Test public void soundScopeIsNotLauncherOrOtherProcesses(){
        assertTrue(SoundPolicy.target("android","android"));assertTrue(SoundPolicy.target("com.android.nfc","com.android.nfc"));
        assertFalse(SoundPolicy.target("com.miui.home","com.miui.home"));assertFalse(SoundPolicy.target("android","android:remote"));assertFalse(SoundPolicy.target(null,null));
    }
    @Test public void settingsNeverOpenToArbitraryApps(){assertTrue(SoundPolicy.reader(1000,123,null));assertFalse(SoundPolicy.reader(9999,123,new String[]{"malicious.app"}));assertTrue(SoundPolicy.reader(9999,123,new String[]{"com.android.systemui"}));}
    @Test public void noInventedUniversalSoundIds(){assertEquals(SoundEvent.TOUCH,SoundPolicy.effect(0));assertEquals(SoundEvent.KEYBOARD,SoundPolicy.effect(5));assertNull(SoundPolicy.effect(10));assertFalse(SoundEvent.VOLUME.implemented());assertFalse(SoundEvent.LOW_STORAGE.implemented());assertFalse(SoundEvent.ERROR.implemented());}
    @Test public void URIClassificationUsesExactBasenamesNotSubstrings(){assertEquals(SoundEvent.UNLOCK,SoundPolicy.file("/system/media/audio/ui/Unlock.ogg"));assertEquals(SoundEvent.LOCK,SoundPolicy.file("/system/media/audio/ui/Lock.ogg"));assertNull(SoundPolicy.file("/my-lock/music.ogg"));assertNull(SoundPolicy.file(null));assertNull(SoundPolicy.file("/Lock.ogg.exe"));}
    @Test public void silenceDndMuteAndSecondaryUsersTakePrecedence(){assertTrue(SoundPolicy.playbackAllowed(2,1,5,0));assertFalse(SoundPolicy.playbackAllowed(0,1,5,0));assertFalse(SoundPolicy.playbackAllowed(1,1,5,0));assertFalse(SoundPolicy.playbackAllowed(2,2,5,0));assertFalse(SoundPolicy.playbackAllowed(2,3,5,0));assertFalse(SoundPolicy.playbackAllowed(2,1,0,0));assertFalse(SoundPolicy.playbackAllowed(2,1,5,10));}
    @Test public void callsAlarmsAndMediaAreNotFileClassified(){assertFalse(SoundPolicy.fileUsageAllowed(4));assertFalse(SoundPolicy.fileUsageAllowed(6));assertFalse(SoundPolicy.fileUsageAllowed(1));assertTrue(SoundPolicy.fileUsageAllowed(13));assertTrue(SoundPolicy.fileUsageAllowed(5));}
}

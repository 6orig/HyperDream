package io.github.hyperdream.module.sound;

/** Explicit sound-only events. Never hook authentication decisions or lifecycle return values. */
public enum SoundEvent {
    SCREEN_ON("Screen on", "PhoneWindowManager.screenTurnedOn — additional cue"),
    SCREEN_OFF("Screen off", "PhoneWindowManager.screenTurnedOff — additional cue"),
    LOCK("Lock", "KeyguardViewMediator.playSound lock ID; known lock URI with sound attributes"),
    UNLOCK("Unlock", "KeyguardViewMediator.playSound unlock ID; known unlock URI with sound attributes"),
    FINGERPRINT_OK("Fingerprint accepted", "Fingerprint AuthenticationClient.onAuthenticated — additional cue, not an auth override"),
    FINGERPRINT_FAIL("Fingerprint rejected", "Fingerprint AuthenticationClient.onAuthenticated — additional cue"),
    BOOT("Boot completed", "ActivityManagerService.finishBooting — best effort, after credential storage becomes available"),
    LOW_BATTERY("Low battery", "Known LowBattery sound URI"),
    VOLUME("Volume adjustment", "SystemUI volume-panel playTouchFeedback (ringer-toggle window only); not every volume change"),
    SCREENSHOT("Screenshot", "Known camera_click/screenshot URI or MediaActionSound.SHUTTER_CLICK; may also classify camera clicks"),
    CHARGING("Charging connected", "Known ChargingStarted/WirelessChargingStarted URI"),
    NOTIFICATION("Incoming notification", "MediaPlayer/Ringtone with notification AudioAttributes only; excludes calls and alarms"),
    LOW_STORAGE("Low storage", "DeviceStorageMonitorService.updateNotifications on entry into low storage — extra cue, warning preserved"),
    CAMERA("Camera shutter", "MediaActionSound.SHUTTER_CLICK with camera sound not enforced; native/vendor camera paths unsupported"),
    NFC("NFC detected", "com.android.nfc.NfcService.playSound(SOUND_END=1); AOSP adapter only"),
    TOUCH("Touch click", "AudioService.playSoundEffect* FX_KEY_CLICK=0"),
    KEYBOARD("Keyboard typing", "AudioService sound effect IDs 5–9 only; app-owned keyboard audio unsupported"),
    ERROR("System error", "ToneGenerator TONE_PROP_NACK on STREAM_SYSTEM only; not all errors, calls and alarms excluded");
    public final String title, coverage;
    SoundEvent(String title,String coverage){this.title=title;this.coverage=coverage;}
    public boolean implemented(){return true;}
    public static SoundEvent named(String id){try{return valueOf(id);}catch(IllegalArgumentException|NullPointerException e){return null;}}
}

from pathlib import Path
import xml.etree.ElementTree as ET
entry=Path('app/src/main/java/io/github/hyperdream/module/HyperDreamEntry.java').read_text()
assert 'LauncherAnimationHook.install' not in entry
assert 'HyperSoundHooks.install' in entry
strings=ET.parse('app/src/main/res/values/strings.xml').getroot()
scope=[x.text for x in strings.find("string-array[@name='xposed_scope']")]
assert scope==['android','com.android.systemui','com.android.nfc','com.android.camera'], scope
hooks=Path('app/src/main/java/io/github/hyperdream/module/sound/HyperSoundHooks.java').read_text()
for lifecycle in ['screenTurnedOn','screenTurnedOff','onAuthenticated','finishBooting','updateNotifications']:
    assert '"'+lifecycle+'",after(' in hooks
for required in ['playSoundEffectVolume','setDataSource','setUri','MediaActionSound','NfcService','ToneGenerator','playTouchFeedback']:
    assert required in hooks
print('HyperSound scope, sound-only entry and lifecycle observation invariants passed (not device proof).')

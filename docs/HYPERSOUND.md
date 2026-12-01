# HyperSound 1.7 — sound-only Xposed integration

Animation pages are removed from navigation (Home and the former Animator destination now open the HyperSound section). Their old resources/settings remain private migration/test fixtures, but the module entry no longer installs any launcher animation hooks. No old native ZIP is reinstated. Native Lab remains a separate, unpublished development project, not part of HyperSound.

## Usage and scope

HyperSound defaults **off**. Open **HyperSound → Open HyperSound controls**, enable the master, import a local short audio clip per event, and enable that event. The document picker copies at most 2 MiB and accepts only media with reported duration 1–10000 ms. No broad storage permission or root command. Restore-original switches never overwrite system sound files. Reboot after configuration changes: clips/settings are cached once per scoped process. Master off also needs a reboot to clear cached overrides; until then disable the module and reboot for complete rollback.

LSPosed scopes: **System Framework (`android`), System UI (`com.android.systemui`), NFC (`com.android.nfc`)**. Optional Xiaomi Camera (`com.android.camera`) for Java shutter playback. No all-app scope, keyboard-wide scope, system-server authentication changes, firmware modifications or automatic reboot. Scope in code also checks exact main-process names. Owner user 0 only; sound playback is refused for secondary current users.

## Implemented adapters and limits

| Requested event | Actual adapter / limits |
|---|---|
| Screen on/off | Observe PhoneWindowManager `screenTurnedOn` / `screenTurnedOff` after successful OEM method; default display only. Additional cues, never skip lifecycle methods. |
| Fingerprint authentication | Observe AIDL/HIDL fingerprint `onAuthenticated` **after** normal processing and classify the Boolean result. Not a PhoneWindowManager authentication hook. Never alter biometric results, authorization, lockscreen or timing. Additional success/failure cue only. |
| Lock/unlock | Replace only `KeyguardViewMediator.playSound(int)` when the ID equals its nonzero lock/unlock sound ID and lockscreen sounds are enabled. Also classify exact `Lock`/`Unlock` URI basenames with known sonification/notification attributes. Other IDs/trust cues and OEM native paths remain original. Screen-off is not equated with locking. |
| Boot | Best-effort extra cue 30 seconds after AMS `finishBooting`; settings must be available and preload must have finished. Not the bootloader/vendor boot animation audio, and may not play before first unlock. |
| Low battery | Exact `LowBattery` sound URI. Does not suppress a notification/warning or battery logic. |
| Charging | Exact `ChargingStarted` / `WirelessChargingStarted` URI. OEM direct SoundPool/native implementations are not covered. |
| Incoming notifications | Replace URI only for a MediaPlayer/Ringtone instance whose previously set AudioAttributes usage is **USAGE_NOTIFICATION**. Calls, alarms, unknown audio usage and arbitrary media are not redirected. Other notification usages/attribute ordering/OEM players may bypass it. |
| Screenshot | Exact `camera_click` / `screenshot` URI, only when camera-sound enforcement is known false. This basename may also be used by camera, so it is not claimed screenshot-exclusive. |
| Camera | Java `MediaActionSound.play(SHUTTER_CLICK)` only, and only if camera sound is not enforced. Unknown enforcement means no override. Native/vendor camera paths, recording sounds and legal restrictions are not bypassed. |
| NFC | AOSP `NfcService.playSound(1)` successful-detection sound only. Missing/different OEM method fails open. |
| Touch | AudioService `playSoundEffectVolume` effect 0 only. Original upper-level effect-enabled setting remains checked; stream mute and zero requested volume remain respected. |
| Keyboard | AudioService effect IDs 5–9 only. Gboard/vendor keyboards often use their own audio players and are not intercepted. |
| Volume feedback | SystemUI `VolumeDialogControllerImpl.playTouchFeedback` only inside its original ringer-toggle feedback window. Replaces that narrow sound-only method, not every volume adjustment or volume key. Unknown OEM route remains original. |
| Low storage | Observe `DeviceStorageMonitorService.updateNotifications(VolumeInfo,int,int)` after successful original on entering LOW/FULL from NORMAL/UNKNOWN. Extra cue only; the warning/notification and its existing audio are retained. Not a universal native low-storage override. |
| System errors | `ToneGenerator.startTone(int,int)` only for `TONE_PROP_NACK` and an instance constructed on STREAM_SYSTEM with nonzero volume. Other tones, call/DTMF/emergency/alarm streams and vendor-native alerts are excluded. Not universal error coverage. |

This is Java/Xposed audio-call interception, **not universal native audio interception**. The sound eventually plays through native audio, but HAL/DSP/AAudio/native SoundPool and vendor Rust playback do not thereby become hooked. No total-coverage or physical-device success claim.

## Safety and failure behavior

Clips are decoded/preloaded on a dedicated background looper, never inside PhoneWindowManager/biometric callbacks. A failed/unready clip leaves original sound-only methods untouched. SoundPool substitution suppresses only the narrow void sound method after replacement playback was accepted. URI adapters preserve the original player, attributes and volume and replace only supported Uri arguments; direct FD/raw path overloads remain untouched. Original lifecycle/authentication methods are never replaced. Missing classes/methods are recorded as unsupported.

Silent/vibrate mode, any active DND filter and muted/zero system stream block custom playback/replacement. If policy queries fail, original behavior is retained. Camera-like sounds additionally require a successful read-only enforcement query returning false. This is not a tool to bypass mandatory camera audio.

Provider methods authenticate the UID (self, system UID, or explicitly scoped System UI/NFC/Camera package UID). If a player fails later while opening/decoding a substituted URI, the adapter cannot guarantee automatic original-audio recovery; use Restore original and reboot. Imported files are app-private; the provider opens read-only enum-derived filenames, rejects unsupported events/malformed paths/write modes and never grants arbitrary filesystem access. No public settings write endpoint. Registration reports are bounded/historical and do not imply invocation or audible success.

## Validation

Policy/provider tests cover process/UID allowlists, URI exact-basename classification, known effect IDs, dedicated narrow-adapter admission, DND/mute/user gating, bounded reports, default-off settings, missing clips, read-only file access, explicit non-UNKNOWN asset lengths required by SoundPool and malformed paths. UI tests check animation navigation is gone. CI builds/lints/tests Android and retains recovery/native-lab regressions. No HyperOS physical device is connected; OEM signatures, framework injection, audible behavior, stream/DND interaction, camera enforcement and boot timing remain device-unverified.

The prior testing private signing key is not present in this workspace snapshot. The existing certificate pin is not rotated, and no differently signed replacement is represented as an in-place update. CI produces intermediate debug artifacts; protected-key release publication is separate.

## Source contracts inspected

AOSP reference methods (public source inspected through GitHub; OEM equivalence not assumed):

- https://github.com/aosp-mirror/platform_frameworks_base/blob/main/services/core/java/com/android/server/policy/PhoneWindowManager.java
- https://github.com/aosp-mirror/platform_frameworks_base/blob/main/services/core/java/com/android/server/audio/AudioService.java
- https://github.com/aosp-mirror/platform_frameworks_base/blob/main/services/core/java/com/android/server/storage/DeviceStorageMonitorService.java
- https://github.com/aosp-mirror/platform_frameworks_base/blob/main/packages/SystemUI/src/com/android/systemui/volume/VolumeDialogControllerImpl.java
- https://github.com/aosp-mirror/platform_frameworks_base/blob/main/media/java/android/media/ToneGenerator.java

Only event semantics/signatures were used; no AOSP implementation was copied. These sources establish adapter intent, not proof of matching HyperOS methods.

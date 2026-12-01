> **WITHDRAWN: do not install/apply NativeProbe.** A user reported launcher corruption. Historical instructions below are not current advice. Disable HyperDream’s native module and reboot; do not clear launcher data. See [Launcher recovery](LAUNCHER-RECOVERY.md).

> **1.6 update:** native ZIPs now include the missing standard installer entry files. Duration configuration supports 0.1–10×, still off by default and exact-image gated. Direct testing-release assets and an in-app read-only package checker avoid confusion between APK, outer Actions archive and inner module ZIP. See [the current installation/repair instructions](MOTION-LAB-1.6.md). The 1.4 procedure below is historical context; use the matching current APK/module pair.

# HyperDream 1.4-native-test: first opt-in native duration hook

**Not a guaranteed fix.** This version implements a real native updater detour for **one exactly identified Rust library**, rather than only observing loading. It has not been tested on a phone. Registration, function execution, field modification and visible transitions are different milestones.

## What changed

Two user-provided ARM64 ELF libraries were downloaded privately for static analysis. Their embedded `.gnu_debugdata` contained named symbols. The Rust library exposes a local `TransitionAnimDurationHelper::update_anim_duration_ratio` routine; the FRB getter reads its float field and Dart `getAnimDurationRatio` / `FolmeSpringRegistry.getAnimDurationRatioCached` consume that API. See [analysis, identity and limits](NATIVE-DURATION-PROFILE.md).

The hook calls the original updater **exactly once**, then multiplies the freshly calculated native ratio by the explicitly selected factor (0.5, 0.75, 1.0, 1.5). Zero stays zero; invalid/non-finite/out-of-range native values are not changed. It does not write Android's animation settings, change clocks, modify launcher APKs, patch Dart calling conventions, replace curves/springs, or claim every app/window transition uses this ratio. The function is admitted only after the two complete immutable PT_LOAD segment SHA-256 values, geometry/permissions and entry fingerprint match. Different images or pre-existing code patches fail closed.

The module is still independently installed through your root manager. **APK alone is insufficient.** Exact launcher package/main-process guards precede any observer/duration detour; the shared spawner is never patched by this module. The two pass-through loader observers discover native images. Config is read via a declared Zygisk Next companion, not JNI or readable world-writable settings files.

## Requirements and safety

- Owner user 0, arm64 device with `/system_ext/bin/hyos_spawner`.
- Zygisk Next supporting **module API v4, HYOS API v1 and companion connections**. Standard Magisk Zygisk alone is not sufficient. A version label is not API verification.
- Root manager supporting the Zygisk Next manifest and ordinary module ZIPs.
- The **exact analysed `libapp_launcher.so` image**; no launcher-version-wide compatibility assumption. Input size 16,249,232 bytes, file SHA-256 `df847e90cb030800d33c0a974ec23a721883ec682844194bccc2f3b9631269b0` (ZIP CRC diagnostic `92c615de`).
- Working root-module disable / recovery access. **Do not enable if you cannot recover when Home is unavailable.** Native detours may crash the launcher even when identity checks pass.
- Java-only HyperDream features still use LSPosed. This native module does not require additional System Framework/System UI scope.

## Install and test (duration only)

1. Install the **1.4-native-test APK**. Existing app themes/navigation/settings are retained.
2. In Device, **Save native module ZIP**, or extract the inner `HyperDream-NativeProbe-1.4-native-test-…zip` from the Actions distribution.
3. Install/update that inner ZIP through the root manager. Do not install the outer Actions archive or flash either ZIP in recovery. The module appears as **HyperDream Native Duration Test**, ID `hyperdream_runtime` (same ID as the old observer). Reboot.
4. In **Animator**, enable duration and choose **1.5×** for an easily distinguishable first test. Curves, delay scaling and spring controls do not configure the native duration hook.
5. In **Device → Apply native duration**, review the exact enabled/factor snapshot and confirm the root request. This writes only this module's fixed configuration file. It does **not** install the module, reload a live hook, restart Home or certify success.
6. Use the separate confirmed **Restart launcher** action, or reboot. Native config is sampled on the next launcher specialization, before hook installation. App toggles alone do not update an existing process.
7. Open/close apps, enter/exit recents, then **Device → Hook report → Collect with root → Copy/Share**. Compare the current APK/native build and launcher PID; share complete stages, including mismatch/failure messages. No automatic upload.
8. To disable the duration detour, turn duration off in Animator, **Apply native duration**, then restart the launcher. 1.0× also deliberately installs no duration detour. Loader observation remains until the root module is disabled and the device rebooted.

## Reports: do not conflate milestones

- `RUNTIME_REGISTRATION result=0`: runtime callback accepted, not launcher execution.
- `LAUNCHER_SPECIALIZED`: exact package/process guard passed.
- `DURATION_CONFIG enabled=… scale=…`: companion returned its validated snapshot; scales are in permille (1500 = 1.5×).
- `DURATION_CONFIG_UNAVAILABLE` / `_REJECTED`: no opt-in duration hook; defaults off. Check module update, root config action and companion support.
- `OBSERVER_INSTALLED`: public loader observer only, not the duration detour.
- `IMAGE_SEEN`: native ELF appeared. Rust library has no GNU build ID, so `unavailable` is expected there; its SHA-256 checks are separate.
- `DURATION_DISABLED`: disabled or factor 1.0; no duration detour attempted.
- `DURATION_PROFILE_MISMATCH reason=SEGMENTS/IMMUTABLE_HASHES/PROLOGUE`: **no duration detour installed**. Need the actual loaded library/build; do not bypass this gate. Other modules patching this image can also cause a mismatch.
- `DURATION_HOOK_INSTALLED`: backend accepted the native detour; no invocation/effect yet established.
- `DURATION_UPDATE_OBSERVED`: original updater executed; no value change established (e.g. native zero remains zero).
- `DURATION_RATIO_APPLIED original=… result=…`: original updater executed and the ratio field was changed. **Still not a visible transition success claim**; `visual_verified=0` requires your phone observation. First eight updater observations per process are logged.
- `DURATION_VALUE_REJECTED`: native ratio outside the analysed safe range; untouched.
- `NOT_INSTALLED`, disabled markers, old builds, missing/rotated logs and failed root reads remain distinct. Files on disk do not prove they are active in the current process. No automatic success inference from historical text.

A hook installed after an already initialized helper may wait for its next legitimate update; no unsafe forced call from the loader callback is made. Restart/reboot after configuration is therefore part of the test. Even a changed ratio might not affect a given transition if the ROM caches/bypasses it.

## Recovery and separate installation

Disable **HyperDream Native Duration Test** in your root manager and reboot. If Home is unavailable, use ADB/another reachable app or your root manager's documented safe mode/recovery mechanism. An authorized recovery shell can create `/data/adb/modules/hyperdream_runtime/disable` before rebooting. **Uninstalling the APK does not remove the root module.** Module update installs default-disabled config; configure explicitly again after an update.

## Export/privacy and validation

Device → Export launcher libraries copies only named arm64 libraries from installed APKs with SHA-256/version metadata to a document you choose. No private app data, process memory or system runtime outside APKs is collected. Inputs from Drive remain private, ignored by Git, not included in the APK/root ZIP or CI artifacts, and were never executed natively.

Native host ASan/UBSan tests cover SHA-256 standard/million-byte vectors, chunking, strict config parsing, safe ratio scaling and process/library guards. Local ARM64 emulation of the supplied updater (platform calls stubbed) verified x0=self, field offset 16, zero handling, clamp path, SP/x19 restoration. **Neither is a real detour/device test.** CI additionally compiles ARM64 and verifies `zn_module` + `zn_companion_module` exports, tests/lints Android UI and config command safety, signs the APK and packages/validates templates. Zygisk delivery, companion behavior, SELinux, inline-hook backend behavior, startup stability and visual changes remain unverified on physical hardware.

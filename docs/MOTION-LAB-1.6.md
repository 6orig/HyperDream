> **WITHDRAWN: do not install/apply NativeProbe.** A user reported launcher corruption. Historical instructions below are not current advice. Disable HyperDream’s native module and reboot; do not clear launcher data. See [Launcher recovery](LAUNCHER-RECOVERY.md).

# 1.6 Motion Lab — packaging repair and tangible customization

## A concrete installer defect, not a presumed hook fix

Earlier native ZIPs omitted `META-INF/com/google/android/update-binary` and `updater-script`. CRC validation alone could not catch that missing installer contract. The repaired template includes an independent minimal entry delegating to Magisk's documented installed `install_module` utility and the `#MAGISK` marker. Both the CI ZIP builder and the app's export include these paths. CI additionally checks their presence/marker and verifies every archive member CRC. KernelSU/APatch use their own compatible module-manager installation paths; no physical-manager installation is claimed here.

This does **not** explain every “bad file” report. A DEFLATE/CRC failure while reading an Actions download is different from a root manager refusing a module structure. The new read-only **Device → Check a downloaded APK / module ZIP** identifies APK versus outer distribution versus inner module, checks bounded expanded data and member CRCs, and diagnoses missing installer files. It does not extract, execute, install, upload, verify APK signatures or establish framework compatibility.

An explicitly dispatched CI build can now publish **individual APK and module ZIP assets** to a GitHub testing prerelease. This avoids the extra Actions archive/extraction step for phone downloads. Automatic push/PR builds cannot publish; only the separate dispatch-only release job receives contents-write permission.

### Correct installation

1. Download the **APK asset directly** and install with Android. Do not feed an APK to the root manager.
2. For the experimental native test, download the separate **NativeProbe ZIP asset**, or save it from the app. Install only that inner ZIP through the root manager, not recovery or MT Manager.
3. Keep module recovery access. Reboot after installation, enable duration/select a factor, explicitly **Apply native duration**, then restart Home.
4. Collect the root Hook report and compare native build/PID. ZIP validation and installation are not evidence of animation interception.
5. If installation fails, retain the exact error screenshot and say whether it is Android's installer, the archive app, or the root manager. Do not clear launcher data or weaken SELinux.

Android debug signing can differ between CI runner environments; an `UPDATE_INCOMPATIBLE` signature error is not archive corruption. Do not uninstall or clear data blindly—export local profiles first, and report the exact installer message.

## Duration control

The Animator now has an accessible **0.10–10.00× duration slider** with a live refracting lens thumb and existing quick presets. Smaller means shorter/faster, larger means longer/slower; this is not an inverse “speed” factor. Continuous values are rounded to permille for saved/native configuration. High values may make Home feel frozen. Native application still requires explicit confirmed configuration/restart, an exact admitted image, and a compatible companion runtime. Default remains off; 1× installs no duration detour. Zero OEM duration is preserved.

Native text parsing now admits only canonical decimal integers 100–10000 in the existing HDD1 envelope, rejects trailing data/non-digits/leading zeros/out-of-range values, and the binary packet remains a validated 12-byte struct. The immutable Rust hash/prologue gates and original-call wrapper are unchanged. Wider multipliers are **not** physically verified. Curves still are not hooked in native Rust/Dart.

## Easing graph

Animator adds cubic in, cubic out, cubic in-out and a **two-control-point Bézier editor**. Drag numbered handles, or use keyboard arrows and Enter to switch handles. Screen-reader click switches selected handle and forward/back adjusts its Y coordinate. Points are bounded to the unit square and encoded as a small validated `bezier:x1,y1,x2,y2` value. Presets/custom curves persist in settings and existing profile JSON, drive local preview, and are available to the existing guarded **Java** ValueAnimator adapter. Native duration configuration never receives curve data. The graph is not evidence of native easing control.

## Dedicated Icons section

A fifth, separate Icons destination replaces the Device-only entry. It auto-scans on opening and offers manual rescan, lists pack candidates and opens their exact mappings. Eatos-family IDs (`com.eatos.*` and older `com.dtaf.alonso.*`) are prioritized, including launchable older packs without a theme action. These prefixes are discovery hints—not verified publisher signatures or a promise of every Eatos pack's format compatibility. No pack is silently applied, purchased or downloaded.

Original, circle, rounded-square, squircle, diamond and hexagon masks and **50–120% glyph size** apply to the actual bitmap used for HyperDream's own user-confirmed pinned shortcuts. A live real HyperDream app-icon preview shows the mask/size. Existing original Home icons, grid spacing, folders and app drawer are not modified. Already pinned HyperDream shortcuts update when explicitly requested again. Launcher confirmation/support/badging/caching remain OEM-controlled.

## Portrait preview

The local preview is now a portrait phone-shaped screen, not a landscape tablet slab. It has a wallpaper, status/time area, dock, a real HyperDream icon and Android system artwork, an icon-to-full-window opening/closing simulation, and readable app-like content. It does not pretend to be a recording of the installed launcher, live app content or physical-device verification. Curve and duration settings drive the simulation; disabled system animators still show a static frame.

## HyperChanger research

The requested current repository was inspected for licensing and entry architecture:

- https://github.com/ColdP/HyperChanger — current repository reports AGPL-3.0; older third-party descriptions calling it Apache are not the current license source.
- https://github.com/ColdP/HyperChanger/blob/main/app/src/main/cpp/dock_entry.cpp — its native entry consumes LSPosed's native hook API and observes loader/process state before installing native Dock behavior. Native support is not the same as ordinary Java hook registration.
- https://github.com/Dr-TSNG/ZygiskNext/blob/main/docs/hyos_runtime.md — separate HYOS specialization/companion contract used by HyperDream's existing native module.
- https://topjohnwu.github.io/Magisk/guides.html — module-installer contract and customization environment.

No HyperChanger implementation, build-specific layout, assembly patch or native offset was copied. Its success on other vendor builds is not proof of this uploaded Rust image or this user's hook delivery. A native LSPosed transport would be a separate implementation/integration task, not something obtained by renaming `zn_module` to `native_init`. This change repairs a confirmed packaging defect without asserting it fixes all injection or animation failures.

## Validation boundaries

Added tests cover slider range/storage, custom graph editing/protocol validation, independent Icons navigation and Eatos hints, actual mask/size pixel output, archive type diagnosis and malformed ZIP rejection, plus widened native parser/math bounds. Existing Android tests/lint, ARM64 compile/signing, template/ZIP checks and native sanitizers remain required. Device-only items—root-manager installation, companion delivery, safe launcher startup, actual native ratio consumers, shortcut pinning and frame timing—remain unverified until a phone report/test. Do not equate the preview or a green build with working launcher customization.

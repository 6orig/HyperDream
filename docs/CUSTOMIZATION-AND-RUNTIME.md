# 1.5 Studio: local customization and evidence-driven runtime debugging

## Scope and verification contract

This version adds useful functionality, not dummy assets to force a 60 MB download. APK size is not a measure of features or correctness. No physical HyperOS 4 result has been observed here. **Do not treat CI, a preview, a requested shortcut or a native registration log as proof of launcher customization.** The experimental duration hook is unchanged; a missing device report prevents diagnosing the user's actual failure. No new unverified curve/spring hooks, Dart ABI guesses, clock hacks, global scopes or force-applied icon database edits are introduced.

## Real local additions

- Icon studio detects installed packs advertising ADW, Nova or Go theme actions through narrow package visibility. It reads `res/xml/appfilter.xml` or bounded `assets/appfilter.xml`, canonicalizes exact component mappings, matches launchable exported activities, supports app/package search and renders the selected static drawable. No dynamic clocks/calendars or mask/compositing rules yet. No pack code is executed.
- The user can request a themed **pinned shortcut**, with a launcher confirmation where supported. This does **not** replace the native launcher icon database, existing Home icons, folders or app drawer. Pinned icons may have an app badge. Unsupported launchers are reported before requesting. Android's request acceptance is not pin confirmation. A separate confirmed action disables only HyperDream's own `pack:` shortcuts. Removing disabled icons remains a Home action.
- Shortcut dispatch accepts only a stored, previously approved component ID, rechecks its enabled/exported launchable activity and never deserializes an external Intent URI. No background mass-pinning or legacy shortcut permission is used.
- Motion profiles: four built-in local duration starting points; up to 20 named snapshots of duration/curve/delay and Java spring settings. Save, confirm-load, rename, confirm-delete, copy JSON and bounded schema-1 JSON import. Imports reject wrong types/ranges/schema. Loading never writes the native module, restarts anything or makes unsupported hooks functional.
- Appearance: standard/comfortable/large reading size on top of Android's font scaling; comfortable/compact/airy outer spacing; persisted reduced interface motion. This suppresses entrance, tab and pressed/acknowledgement effects, not user-requested motion-lab playback.
- Apple-inspired layout changes include large titles, hidden redundant logo, inset section groups, row separators, left-aligned compact actions, segmented duration selector, restyled switches/sliders and a floating frosted tab bar without the Material active indicator. ColorOS-inspired uses spacious larger-radius grouped cards, larger headings, rounded action controls and heavier slider tracks. Material remains unchanged until explicitly selected. These use Android controls/accessibility, not UIKit, OPPO frameworks or proprietary fonts. Real optical Liquid Glass refraction is not claimed.

## Runtime investigation

Primary API documentation confirms HyperOS Rust Runtime is independent of ART and does not provide JNI/Java objects. It documents native specialization after uid/gid/SELinux transition and companion connections from that callback:

- https://github.com/Dr-TSNG/ZygiskNext/blob/main/docs/hyos_runtime.md
- https://github.com/Dr-TSNG/ZygiskNext/blob/main/zygisk_next_api.h

Additional independent project research documents APK-direct Rust loading and native LSPosed paths, but cannot certify this device/build. Its old ZN-loader report explicitly labels itself historical. We did not copy a native implementation or infer compatible Dart ABIs from these projects:

- https://github.com/YuKongA/MiuiBackGestureHook
- https://github.com/YuKongA/MiuiBackGestureHook/blob/main/ANDROID_17_MIUI_HOME_NATIVE_LOADER_REPORT.md
- https://github.com/JingMatrix/Vector/pull/973

Framework implementation reports show companion and HYOS injection bugs are possible; this is **not** evidence that replacing the user's framework is necessary or safe. No automatic root-framework replacement or SELinux weakening is performed:

- https://github.com/HSSkyBoy/NyaZygisk/pull/5
- https://github.com/HSSkyBoy/NyaZygisk/releases

### New diagnostics

The read-only APK probe now streams SHA-256 of `lib/arm64-v8a/libapp_launcher.so` (bounded at 32 MiB per library / 64 MiB total) and compares the analysed source identity. A source mismatch establishes unsupported **input bytes**, not a loading failure. A source match still cannot replace the runtime immutable-segment hashes or establish which image is loaded when multiple APK entries exist.

Root reports now include spawner presence and a payload-name mapping flag (mapping names can be hidden or APK-backed, so absence is not conclusive). A new conservative next-step summary only interprets stage records matching **both the current main launcher PID and this APK build**. It distinguishes missing module, disabled marker, old native payload, no current evidence, companion/config failure, profile mismatch, hook failure, registered-but-never-called, observed-but-unchanged and ratio-field-changed-but-visual-unverified. Raw evidence remains in the report. Truncated/failed root collection does not become a success summary. PID reuse/log rotation remain limits; even matching stages are historical evidence, not a live health attestation.

Without a fresh **Hook report → Collect with root**, we cannot distinguish these failures. We deliberately do not respond to “still doesn't work” by weakening exact-image admission or claiming a repair based only on research.

## Design references

Apple's materials guidance reserves Liquid Glass for a distinct navigation/control layer and avoids applying it indiscriminately to content. OPPO's official Aquamorphic design article describes rounded organic contours, typography and grouped card hierarchy:

- https://developer.apple.com/design/human-interface-guidelines/materials
- https://www.oppo.com/en/newsroom/stories/introducing-aquamorphic-design-of-coloros13/

Android pinned shortcuts are a user/launcher-mediated request, not a global icon-pack setter:

- https://developer.android.com/reference/android/content/pm/ShortcutManager

## Tests versus device validation

Automated tests cover parser bounds/normalization, unsupported mapping rejection, profile round trips and invalid imports, no implicit settings load, theme geometry/grouping, reduced motion, blocked untrusted shortcut dispatch, unknown-image SHA rejection and historical build/PID filtering. Android build/lint and native tests continue in CI. No private user binary is shipped in tests. Real OEM rendering, icon-pack resource compatibility, pin confirmation, SELinux/companion behavior and visible launcher transitions still require a device; do not market them as proven by these tests.

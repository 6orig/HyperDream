# APK-based LSPosed native duration backend — development only

This is implementation work, **not a claim that the user's launcher is fixed**. The old NativeProbe ZIP remains withdrawn after the reported launcher incident. The existing main/recovery release remains unchanged. No new native APK is published or offered for installation by this change.

## Concrete gap addressed

The main APK only declares the classic Java `assets/xposed_init`; it does not provide a native LSPosed entry. The withdrawn runtime `.so` exports Zygisk Next's `zn_module`, not LSPosed's `native_init`. Those are different loaders and different APIs. Re-enabling an old app toggle does not bridge them.

The separate `:native-lab` application now supplies:

- Modern API-102 module discovery: Java discovery class, native library list, `module.prop`, launcher-only `scope.list`.
- A directly packaged arm64 `libhyperdream_ls_native.so` exporting LSPosed's `native_init`, with the public native API v2 ABI (including its leading version field). No Zygisk module/companion or root ZIP.
- A framework-provided library-load callback, process/owner-user verification, full immutable segment SHA-256 and exact entry-prologue admission for the independently analysed Rust updater.
- An actual duration replacement using the framework-provided inline backend and original continuation. It calls the original once for each invocation; validates/aligned-CAS-writes only the analysed ratio field; preserves zero; bounds scale choices to 0.75 and 1.5 initially. No guessed Dart ABI or new offsets.
- Reentrancy/concurrency handling without holding a mutex across OEM code. This removes a *potential* recursive-lock hang in the old experimental wrapper; it is **not an established diagnosis of the reported incident**.
- Bounded invocation/write-count logging, distinguished from installation and from visible success.

No native curves, springs, home layout, global icon replacement, or lock-screen fingerprint feature is implemented here. The main app is not silently wired to this development module.

## Default-off, staged admission

Opening Native Lab requests no root. Its native initializer only validates/copies the framework API and returns a callback. It creates no thread, hooks no libc/linker/process-renaming/property function, and does not scan/patch the shared spawner. Work is admitted only after `/proc/self/cmdline` is exactly `com.miui.home`, current UID matches the existing owner-user launcher directory, and the process is not root/a secondary Android user.

Configuration defaults off when absent/unreadable/malformed. A root-confirmed operation creates only a new, dedicated directory/file:

`/data/user/0/com.miui.home/files/hyperdream-native-lab/duration.conf`

It first refuses configuration if the withdrawn root module (installed or pending) is present without a disable marker; it does not change that module. A full reboot is still necessary to unload any already inherited hooks. It does not edit existing launcher settings/databases/layout/binaries, clear storage, install root modules, change global animations, broaden LSPosed scope, or reboot automatically. It requires existing launcher directories, a PackageManager UID match, no symlinks, root ownership, a single file hard-link, a new temporary file plus atomic rename and SELinux `restorecon` on only its own new paths. No `chmod 777` or permissive policy change. These platform/SELinux assumptions remain **device-unverified**; unreadability means no detour, not permission bypass.

The protocol is `HDL2\n<mode>\n<permille>\n<build-id>\n`. Config from another build is rejected. Mode 0 is off, mode 1 is a read-only image probe, mode 2 explicitly permits a duration detour. The UI does not offer mode 2 until a fresh root collection contains a read-only match for a current launcher PID and this exact build. Native mode 2 independently re-verifies process, config, immutable hashes and prologue; UI evidence is not the memory-admission gate.

Every setting change asks for a full manual device reboot. Saving config is not hook success. Disabling the **Native Lab APK in LSPosed and rebooting** is the independent recovery path. The older standalone Launcher Recovery only disables the withdrawn `hyperdream_runtime` root module, **not this separate APK**. No automatic startup receiver re-enables anything.

## Known integration blockers — must not be hidden

1. The exact LSPosed build on the user's device has not been inspected/validated against this APK. API-102 modern discovery and native v2 are implemented from public contracts, not proven delivery on that build.
2. A framework library-load callback must arrive **after** the native child has its final launcher identity. If callbacks only happen in the spawner or before process renaming, this conservative implementation intentionally does nothing. It does not install pre-fork libc hooks to force delivery. A missing read-only match keeps the enable button blocked.
3. The analysed Rust library is not proven identical to the user's current mapped library. A mismatch is a refusal, not a reason to weaken fingerprints.
4. Installing a detour is not observing an updater call. The updater may already have run before attachment; this implementation does **not** call OEM initializers or write an arbitrary global object to force an effect. If it never runs again, no visual effect is claimed. Timing semantics and cached Dart consumers still require real-device validation.
5. Host wrapper tests do not emulate the actual inline engine, Android loader, SELinux, fork lifecycle or HyperOS UI. A successful `hook()` without a continuation is refused and best-effort-unhooked, but cannot certify a broken backend safe.
6. A persistent public testing-certificate pin exists, but its private key is not present in the current workspace snapshot. This change does not rotate that identity or publish a differently signed replacement. CI lab signatures are intermediate per-run debug identities only.

## Verification

Host ASan/UBSan tests compile the actual native initializer/callback against a logging shim, verify no hooks are installed at initialization or for a non-launcher process, and exercise the actual replacement under a mock backend: configuration/process rejection, backend errors, missing continuation, unit-scale refusal, null backend/target, both scale factors, zero/invalid values, null/misaligned objects, recursive calls and concurrent calls. JVM tests cover fixed root commands against isolated filesystem fixtures (including denial, wrong UID, symlinks/hardlinks and failed relabel), and current-build/PID evidence admission.

CI compiles/tests/lints the separate APK; checks its native symbol, modern metadata, 16 KiB ELF/ZIP alignment, signature and ZIP CRCs. It deliberately does not upload/publish the lab APK as a recommended download. Main/recovery APK checks and rollback tests still run. `native-lab/build/` is ignored.

## Sources and licensing boundary

Public ABI/metadata documentation inspected:

- https://github.com/LSPosed/LSPosed/blob/master/core/src/main/jni/src/native_api.h — native API struct and callback contract.
- https://github.com/LSPosed/LSPosed/blob/master/daemon/src/main/java/org/lsposed/lspd/service/ConfigFileManager.java — modern vs legacy metadata selection; a native list alone is insufficient without a Java discovery entry.
- https://github.com/libxposed/api/tree/102.0.0 — API-102 superclass and modern module contract, Apache-2.0 compile-only dependency.
- https://github.com/libxposed/example/tree/master/app/src/main/resources/META-INF/xposed — metadata layout.
- https://github.com/wxxsfxyzm/MiuiBackGestureHook/blob/main/refs/android17/ANDROID_17_MIUI_HOME_NATIVE_LOADER_REPORT.md — third-party native-loader investigation, explicitly not proof about this phone/build.

HyperChanger/HyperCeiler source descriptions were inspected to distinguish their LSPosed route from the withdrawn transport. Their AGPL implementations/patches/offsets are **not copied**. This lab's loader, admission, config policy and wrapper are independently implemented; the existing HyperDream independently analysed exact-image duration profile is reused.

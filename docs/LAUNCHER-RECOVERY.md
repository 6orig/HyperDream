# Launcher safety incident and recovery build

**Native testing is withdrawn after a user reported launcher corruption. Do not install old NativeProbe ZIPs.** The failure mechanism and extent of damage are not confirmed. Do not clear System Launcher storage: that can erase your home-screen layout.

## Recover first

1. If possible, disable **HyperDream Native Duration Test** (`hyperdream_runtime`) in your root manager, then **reboot the entire device**. A Home force-stop/restart cannot reliably unload inherited hooks.
2. Alternatively, install **HyperDream Launcher Recovery**, a separate package (`io.github.hyperdream.recovery`) that does not replace/uninstall your old HyperDream app. It contains no Xposed entry point, native library, services or boot receivers. Opening it does nothing privileged.
3. Tap **Disable HyperDream native module**, confirm, and approve the explicit root request. Read the result; denial, timeout, unexpected paths and partial errors are not reported as success.
4. **Reboot manually using the power menu.** No reboot or launcher restart is automatic. If Home still fails, disable HyperDream in LSPosed as well and reboot again. Save the exact error and describe whether Home crashes, icons/layout changed, or the installer rejects a file.

The main **HyperDream 1.6.1-recovery** APK also has **Device → Launcher recovery → Disable HyperDream and prepare recovery**. It additionally saves its own duration and Java spring overrides off before requesting native rollback. The standalone app cannot edit the other app’s private settings, so use LSPosed to disable its Java hooks if needed.

## Exact scope of the root rollback

Owner user 0 only. It verifies root, exact module ID, directory ownership and non-symlink paths, and handles both:

- `/data/adb/modules/hyperdream_runtime`
- `/data/adb/modules_update/hyperdream_runtime` (pending update)

It creates a `disable` marker and writes `HDD1\n0\n1000\n` to `duration.conf` using a temporary file and rename. It does not remove the module, touch other modules, clear any app’s storage, replace launcher files, reset global animations, download firmware, force-stop Home, or reboot. Root-manager implementations can differ; verify the module remains disabled after reboot. If the OS/launcher is inaccessible, use your root manager’s documented safe-mode/recovery process rather than depending on this APK.

**This is a rollback, not a repair guarantee.** Already lost data, modified launcher binaries, firmware errors or damage from another cause are not repaired. Disable markers verified on disk do not prove the running launcher has recovered.

## APK signing and integrity

Published recovery APKs use one persistent private **testing** key, with its public DER certificate SHA-256 pinned in `signing/TESTING-CERTIFICATE-SHA256.txt`. Both main and standalone APKs are verified with Android `apksigner` (v1/v2/v3), ZIP CRC checks and published SHA-256 checksums. This remains a testing/debug build, not a production key or Play release.

Older builds used a different per-run debug key. An APK certificate cannot recover that old private key, so an in-place main-app update may report **App not installed / package conflicts / INSTALL_FAILED_UPDATE_INCOMPATIBLE**. **Do not uninstall the old app just to run recovery:** install the separately named Recovery APK first. If either APK still fails to install, share the exact installer error. Signing does not cure a truncated download, unsupported OS version or launcher damage.

CI build artifacts are intermediate per-run debug-signed APKs. **Use the published release assets**, which are re-signed with the pinned testing identity. No private key goes into Git, public Actions caches, artifacts, logs or plaintext dispatch inputs. The signing workflow requests an authenticated, encrypted handoff from the private workspace key: an ephemeral RSA transport key stays on the runner, and AES-GCM binds the encrypted payload to the full commit and workflow run. Subsequent publication requires the same private key (or explicit owner setup of protected signing infrastructure); losing it must not silently rotate the certificate.

## What is paused

- Native apply and module-export buttons are disabled, with enforcement in the backend as well as UI.
- Main APK no longer packages the native runtime `.so` or module ZIP assets. Recovery APK contains no native code or hooks.
- Release packaging emits APKs only; no NativeProbe ZIP is published. The reported 1.6 ZIP was removed from its release and a warning added.
- Local themes, motion previews, curve editor and icon tools remain available, with their existing limitations. Native curves/global Xiaomi icon replacement are not implemented.

CI tests cover shell rollback fixtures (installed, staged, absent, denied root, secondary user, wrong ID, symlinks and partial filesystem failure), confirmation/cancellation and safety gating, plus the existing regression suite. **No physical HyperOS launcher recovery has been verified.**

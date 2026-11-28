# Native duration profile: independently analysed user files

## Inputs and provenance

User supplied four renamed `.bin` shared libraries through a connected Drive. Only the two relevant files were downloaded; neither was executed natively, committed, uploaded publicly, or redistributed in builds.

| Analysed input | Size | SHA-256 | Identification |
|---|---:|---|---|
| DOC-20261128-WA0007.bin | 16,249,232 | df847e90cb030800d33c0a974ec23a721883ec682844194bccc2f3b9631269b0 | ELF64 little-endian AArch64, Rust app_launcher symbols/debuglink; libapp_launcher.so candidate matching screenshot |
| DOC-20261128-WA0008.bin | 29,983,448 | 1adaa4466d8516c14174a36814948c03f70579090468f7d40937156e05b87b20 | ELF64 little-endian AArch64, Dart AOT snapshot; build ID 4f1bdaed0cbb13e0de7d3ebc28d28dc6 |

**Version caveat:** the earlier phone report listed libapp.so size 31,124,752 / CRC 225e1966, while this input is 29,983,448 / CRC 3d5f24c8. They are not the same bytes. We cannot infer the uploaded files are the current process's libraries or certify launcher 801030308 support. Runtime admission is based on the actual Rust image, not that version label or the Dart file. If the Rust image differs, fail closed and collect a report/current export.

## Static evidence, not guessed offsets

Both inputs contain LZMA `.gnu_debugdata` with ELF symbol tables. The Rust symbol names identify:

- `TransitionAnimDurationHelper::update_anim_duration_ratio`: RVA **0x7b3e40**, size **352** bytes.
- Initialization at callsite **0x62d068** passes the helper in **x0**; two content-observer callsites **0x73da3c** and **0x73dae8** do the same. All three observed direct callers ignore a return value. The method uses native SP, ordinary callee-saved ARM64 registers and no Dart registers/stack convention.
- The updater reads the OEM `transition_animation_duration_ratio` setting, parses and clamps it, combines an OEM feature factor, and stores a **32-bit float at self+0x10**. It does not read back the old field to derive the new one, so post-original multiplication is not intentionally cumulative. The wrapper serializes its complete original+adjust sequence to avoid compounding between concurrent intercepted calls.
- The native FRB getter reads the same global helper's **field+0x10** at **0x8e5e24**, passing the float into `transform_result_sse<f32>`.
- Dart symbols `getAnimDurationRatio` (0xeb7058), `FolmeSpringRegistry.getAnimDurationRatioCached` (0x16ced54) and `FlightCohort.animDurationRatio` (0x18570bc) show native API consumption and caching. This motivates testing launcher transitions, but does not establish every effect uses it or prove a specific visible duration interpretation.

No Dart body, custom Dart calling convention, raw global clock, or unrelated rendering/timing function is replaced. No global Android animation setting is written. The replacement uses the **observed ABI for this exact native image**, not a promise that the Rust ABI is stable across builds.

## Mandatory runtime admission

Only the exact launcher package AND process `com.miui.home` can configure/install. For `libapp_launcher.so`, the profile requires all of:

| PT_LOAD | RVA | filesz=memsz | flags | SHA-256 of mapped immutable bytes |
|---|---:|---:|---|---|
| Read-only | 0 | 0x4edcf8 | R only | 98bc15ac58ff9a86b184ade18ffae07810f315ee8979ee359b0713e67c577378 |
| Executable | 0x4f1d00 | 0x916cd0 | R+X only | af0a8f98148adb237edd8267acb27c83e7681df002d2b6d26955d1a38e734cb1 |

Static relocation inspection found no `.rela.dyn`/`.rela.plt` writes into these segments; normal relocation should not alter their hashes. Existing inline patches will cause rejection rather than unchecked chaining. The four entry instructions are additionally matched exactly. The inspected image has no GNU build ID; a name, size, CRC or missing ID alone is never the admission gate.

Only after admission does the Zygisk Next inline-hook backend receive the identified function address. Hooking failure is reported; no signature scan, fallback guessed offset or alternate build admission is attempted. Identity checks reduce mismatch risk, but do **not** prove ABI/backend/runtime safety or UI compatibility.

## Config and reporting

The root module ships `duration.conf` as `HDD1\n0\n1000\n`, owner root/mode 0600. An explicit app confirmation writes only bounded enum data to a fixed own-module temporary path and atomically renames it. The shared root guard, owner/current-user checks, no-symlink checks and 30s timeout apply. No reboot/restart/system-setting write is part of that action.

A Zygisk Next root companion reads only that fixed regular root-owned private file (max 32 bytes) and sends a 12-byte magic/enabled/permille packet. It never accepts a command/path or performs remote writes. The specialized child reads with a one-second receive timeout and defaults off on errors. Config stays immutable in that launcher process; changes require a new launcher start. The unit multiplier deliberately installs no duration detour.

The wrapper calls the original once under a child-local mutex, validates a finite [0,4] float, multiplies by the chosen [.5,.75,1,1.5] factor, and uses an aligned atomic compare/exchange at the validated field. Zero remains zero. Other existing native readers are not synchronized by this module, and a legitimate concurrent write causes the CAS to skip. Only the first eight observations are logged; a field write is not visual success.

## Reproducing the local checks

Use a private copy of the exact Rust library (do not add it to Git):

```sh
python3 -m venv .venv
.venv/bin/pip install pyelftools unicorn
.venv/bin/python tools/verify_native_duration_profile.py /private/path/libapp_launcher.so
```

The tool refuses an unknown full-file hash, verifies mapped-segment hashes, then emulates the actual ARM64 updater with **stubbed** platform calls for inputs 0, .5, .75, 1, 1.5. Checked x0=self, actual field+16 output, OEM clamp path, SP and x19 restoration. This is static/machine-code evidence for the chosen ABI/field, **not an integration test** of real settings, root companion, detour backend, Android lifecycle or visible effects. No original proprietary binary is bundled with the test.

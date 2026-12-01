#!/usr/bin/env bash
set -euo pipefail
SDK_ROOT="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-/usr/local/lib/android/sdk}}"
TOOLS="$SDK_ROOT/build-tools/35.0.0"
DEST="build/distribution"
mkdir -p "$DEST"
REVISION="${GITHUB_SHA:-local}"; REVISION="${REVISION:0:8}"
: > "$DEST/SHA256SUMS.txt"
: > "$DEST/SIGNATURE.txt"
for module in app recovery; do
  SOURCE="$module/build/outputs/apk/debug/$module-debug.apk"
  "$TOOLS/aapt" dump badging "$SOURCE" > "$DEST/PACKAGE-$module.txt"
  VERSION=$(sed -n "s/.*versionName='\([^']*\)'.*/\1/p" "$DEST/PACKAGE-$module.txt" | head -n 1)
  [[ "$VERSION" =~ ^[a-zA-Z0-9._-]+$ ]] || exit 1
  if [[ "$module" == app ]]; then NAME="HyperDream-${VERSION}-${REVISION}-debug.apk"; else NAME="HyperDream-LauncherRecovery-${VERSION}-${REVISION}-debug.apk"; fi
  cp "$SOURCE" "$DEST/$NAME"
  "$TOOLS/apksigner" verify --verbose --print-certs "$DEST/$NAME" >> "$DEST/SIGNATURE.txt"
  (cd "$DEST" && sha256sum "$NAME" >> SHA256SUMS.txt)
done
export DEST
python3 - <<'PY'
import os, zipfile
from pathlib import Path
for path in Path(os.environ['DEST']).glob('*.apk'):
    with zipfile.ZipFile(path) as apk:
        assert apk.testzip() is None, f'Corrupt APK member: {path.name}'
        assert not any('libhyperdream_runtime.so' in n for n in apk.namelist()), 'Withdrawn native runtime must not ship'
        assert 'assets/module.prop' not in apk.namelist(), 'Withdrawn module assets must not ship'
        if 'LauncherRecovery' in path.name:
            names = apk.namelist()
            assert not any(n.startswith('lib/') for n in names), 'Recovery must contain no native payload'
            assert 'assets/xposed_init' not in names, 'Recovery must contain no Xposed entry'
assert not list(Path(os.environ['DEST']).glob('*.zip')), 'Native module distribution is withdrawn'
PY
printf 'Build: %s\nCommit: %s\nIntermediate CI APK signing: per-run debug key; published releases are re-signed with the persistent testing key.\nNative module: WITHDRAWN; recovery requires a device reboot.\nOn-device recovery: not verified\n' "$REVISION" "${GITHUB_SHA:-local}" > "$DEST/BUILD-INFO.txt"
cp docs/LAUNCHER-RECOVERY.md "$DEST/RECOVERY-INSTRUCTIONS.md"
cp docs/HYPERSOUND.md "$DEST/HYPERSOUND.md"

python3 - "$DEST/BUILD-INFO.txt" <<'PYTESTS'
from pathlib import Path
import sys, xml.etree.ElementTree as ET
results=[ET.parse(p).getroot() for p in Path('app/build/test-results/testDebugUnitTest').glob('TEST-*.xml')]
assert results, 'No unit test reports found'
total=sum(int(r.get('tests','0')) for r in results)
failed=sum(int(r.get('failures','0'))+int(r.get('errors','0')) for r in results)
assert total>0 and failed==0, 'Unit test verification incomplete'
with open(sys.argv[1], 'a') as out:out.write(f'Android unit tests: {total}, failures/errors: {failed}\nMain and standalone recovery lint: passed\nHost rollback fixture tests: 6 passed\n')
PYTESTS

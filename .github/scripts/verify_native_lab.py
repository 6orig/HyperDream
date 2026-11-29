"""Verify an explicitly non-published lab APK; never include it in recovery release assets."""
import os
from pathlib import Path
import re
import subprocess
import tempfile
import zipfile
apk = Path('native-lab/build/outputs/apk/debug/native-lab-debug.apk')
sdk = Path(os.environ.get('ANDROID_HOME', os.environ.get('ANDROID_SDK_ROOT', '/usr/local/lib/android/sdk')))
tools = sdk / 'build-tools/35.0.0'
with zipfile.ZipFile(apk) as z:
    assert z.testzip() is None
    assert z.read('META-INF/xposed/native_init.list') == b'libhyperdream_ls_native.so\n'
    assert z.read('META-INF/xposed/java_init.list') == b'io.github.hyperdream.nativelab.NativeModule\n'
    assert z.read('META-INF/xposed/scope.list') == b'com.miui.home\n'
    assert b'autoHotReload=false' in z.read('META-INF/xposed/module.prop')
    assert not any(n.endswith('libhyperdream_runtime.so') or n.endswith('zn_modules.txt') for n in z.namelist())
    with tempfile.TemporaryDirectory() as temp:
        so = Path(temp) / 'native.so'
        so.write_bytes(z.read('lib/arm64-v8a/libhyperdream_ls_native.so'))
        readelf = sdk / 'ndk/27.2.12479018/toolchains/llvm/prebuilt/linux-x86_64/bin/llvm-readelf'
        symbols = subprocess.check_output([str(readelf), '--dyn-syms', str(so)], text=True)
        assert re.search(r'GLOBAL\s+DEFAULT\s+\d+\s+native_init\b', symbols), 'Missing public native_init'
        assert not re.search(r'\bzn_(?:companion_)?module\b', symbols), 'Withdrawn transport must not be linked'
        segments = subprocess.check_output([str(readelf), '-lW', str(so)], text=True)
        loads = [line for line in segments.splitlines() if line.strip().startswith('LOAD ')]
        assert loads and all(int(line.split()[-1], 16) >= 16384 for line in loads), 'ELF 16 KiB alignment required'
subprocess.run([str(tools / 'apksigner'), 'verify', '--verbose', '--print-certs', str(apk)], check=True)
subprocess.run([str(tools / 'zipalign'), '-c', '-P', '16', '4', str(apk)], check=True)
print('Native lab metadata, entry symbol, transport isolation, alignment, signature and CRC checks passed. NOT on-device validation.')

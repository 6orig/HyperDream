"""Early host smoke test of the exact Java shell literal (no real /data/adb access)."""
import json
import os
from pathlib import Path
import re
import subprocess
import tempfile
import unittest

source = Path('recovery-core/src/main/java/io/github/hyperdream/recoverycore/RecoveryPolicy.java').read_text()
expression = source.split('public static final String COMMAND=', 1)[1].split(';\n    public static boolean', 1)[0]
for constant in ('ABSENT', 'DISABLED'):
    value = re.search(rf'String {constant}=("[^"]+")', source)[1]
    expression = expression.replace('+' + constant + '+', '+' + value + '+')
COMMAND = ''.join(json.loads(s) for s in re.findall(r'"(?:\\.|[^"\\])*"', expression))


class Rollback(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.root = Path(self.tmp.name)
        self.installed, self.pending = [self.root / n for n in ('installed', 'pending')]
        self.tools = self.root / 'bin'
        self.tools.mkdir()
        self.tool('id', 'echo 0')
        self.tool('am', 'echo 0')
        self.tool('stat', 'if [ "$2" = %u ]; then echo 0; else /usr/bin/stat "$@"; fi')
        self.command = COMMAND.replace('/data/adb/modules/hyperdream_runtime', str(self.installed)).replace('/data/adb/modules_update/hyperdream_runtime', str(self.pending))
        self.assertNotIn('/data/adb/', self.command)

    def tool(self, name, body):
        file = self.tools / name
        file.write_text('#!/bin/sh\n' + body + '\n')
        file.chmod(0o755)

    def module(self, directory):
        directory.mkdir()
        (directory / 'module.prop').write_text('id=hyperdream_runtime\n')
        (directory / 'duration.conf').write_text('HDD1\n1\n1500\n')

    def run_policy(self):
        return subprocess.run(['sh', '-c', self.command], env={**os.environ, 'PATH': str(self.tools) + ':' + os.environ['PATH']}, capture_output=True, text=True, timeout=5)

    def off(self, directory):
        self.assertTrue((directory / 'disable').is_file())
        self.assertEqual((directory / 'duration.conf').read_text(), 'HDD1\n0\n1000\n')

    def test_absent(self):
        r = self.run_policy()
        self.assertEqual(r.returncode, 0, r.stderr)
        self.assertIn('NO_MODULE_FOUND', r.stdout)

    def test_installed_pending_idempotent(self):
        self.module(self.installed)
        self.module(self.pending)
        for _ in range(2):
            r = self.run_policy()
            self.assertEqual(r.returncode, 0, r.stderr)
            self.assertIn('DISABLED_REBOOT_REQUIRED', r.stdout)
            self.off(self.installed)
            self.off(self.pending)

    def test_partial_failure_does_not_skip_pending(self):
        self.module(self.installed)
        self.module(self.pending)
        (self.installed / 'module.prop').write_text('id=other\n')
        r = self.run_policy()
        self.assertEqual(r.returncode, 90, r.stderr)
        self.assertIn('INCOMPLETE', r.stdout)
        self.assertFalse((self.installed / 'disable').exists())
        self.off(self.pending)

    def test_denied_or_non_owner(self):
        self.module(self.installed)
        self.tool('id', 'echo 2000')
        self.assertEqual(self.run_policy().returncode, 77)
        self.tool('id', 'echo 0')
        self.tool('am', 'echo 10')
        self.assertEqual(self.run_policy().returncode, 78)
        self.assertFalse((self.installed / 'disable').exists())

    def test_symlink_never_followed(self):
        other = self.root / 'other'
        self.module(other)
        self.installed.symlink_to(other)
        self.assertEqual(self.run_policy().returncode, 90)
        self.assertFalse((other / 'disable').exists())

    def test_failed_rename_keeps_disable_marker_without_success(self):
        self.module(self.installed)
        self.tool('mv', 'exit 1')
        r = self.run_policy()
        self.assertEqual(r.returncode, 90)
        self.assertIn('INCOMPLETE', r.stdout)
        self.assertTrue((self.installed / 'disable').exists())
        self.assertEqual((self.installed / 'duration.conf').read_text(), 'HDD1\n1\n1500\n')


if __name__ == '__main__':
    unittest.main(verbosity=2)

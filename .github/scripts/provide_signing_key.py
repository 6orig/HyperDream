#!/usr/bin/env python3
"""Operator-side encrypted handoff. Requires gh and cryptography; never uploads a plaintext key.
Usage: python3 .github/scripts/provide_signing_key.py <full-commit> <run-id>
The private key remains in signing/hyperdream-testing.keystore, which Git ignores.
"""
import base64
import json
import os
from pathlib import Path
import subprocess
import sys
import tempfile
from cryptography.hazmat.primitives import hashes, serialization
from cryptography.hazmat.primitives.asymmetric import padding, rsa
from cryptography.hazmat.primitives.ciphers.aead import AESGCM

commit, run_id = sys.argv[1:]
assert len(commit) == 40 and all(c in '0123456789abcdef' for c in commit) and run_id.isdigit()
def gh(*args):
    return subprocess.check_output(['gh', *args], text=True)
run = json.loads(gh('run', 'view', run_id, '--json', 'headSha,event,status,headBranch'))
assert run['headSha'] == commit and run['event'] == 'workflow_dispatch' and run['status'] == 'in_progress'
assert run['headBranch'] == 'arena/833d5349-hyperdream'
tag = 'testing-' + commit[:8]
request = json.loads(json.loads(gh('release', 'view', tag, '--json', 'body'))['body'])
assert request['state'] == 'AWAITING_ENCRYPTED_SIGNING_KEY'
assert request['commit'] == commit and request['run_id'] == run_id
key = serialization.load_pem_public_key(request['public_key'].encode())
assert isinstance(key, rsa.RSAPublicKey) and key.key_size >= 3072
aes, nonce = os.urandom(32), os.urandom(12)
reply = {'state': 'ENCRYPTED_SIGNING_KEY', 'commit': commit, 'run_id': run_id}
for name, data in {
    'wrapped_key': key.encrypt(aes, padding.OAEP(mgf=padding.MGF1(hashes.SHA256()), algorithm=hashes.SHA256(), label=None)),
    'nonce': nonce,
    'ciphertext': AESGCM(aes).encrypt(nonce, Path('signing/hyperdream-testing.keystore').read_bytes(), (commit + ':' + run_id).encode()),
}.items():
    reply[name] = base64.b64encode(data).decode()
with tempfile.TemporaryDirectory() as directory:
    path = Path(directory) / 'encrypted-reply.json'
    path.write_text(json.dumps(reply))
    gh('release', 'edit', tag, '--notes-file', str(path))
print('Encrypted, run-bound signing handoff delivered. No plaintext key uploaded.')

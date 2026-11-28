#!/usr/bin/env bash
# Private-key handoff: the runner's ephemeral private key never leaves this job.
# Only an encrypted envelope travels through draft-release notes. Never use a
# public Actions cache or a workflow_dispatch plaintext input for signing keys.
set -euo pipefail
DIR="${1:?distribution directory}"
SDK_ROOT="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-/usr/local/lib/android/sdk}}"
TOOLS="$SDK_ROOT/build-tools/35.0.0"
WORK=$(mktemp -d); chmod 700 "$WORK"
trap 'rm -rf "$WORK"' EXIT
TAG="testing-${GITHUB_SHA:0:8}"
openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:3072 -out "$WORK/transport.pem" 2>/dev/null
openssl pkey -in "$WORK/transport.pem" -pubout -out "$WORK/public.pem"
python3 - "$WORK" <<'PY'
import json,os,sys
from pathlib import Path
w=Path(sys.argv[1])
(w/'request.json').write_text(json.dumps({'state':'AWAITING_ENCRYPTED_SIGNING_KEY','commit':os.environ['GITHUB_SHA'],'run_id':os.environ['GITHUB_RUN_ID'],'public_key':(w/'public.pem').read_text()}))
PY
gh release create "$TAG" --draft --prerelease --target "$GITHUB_SHA" --title "Recovery signing in progress · ${GITHUB_SHA:0:8}" --notes-file "$WORK/request.json"
# Bounded 20-minute handoff window; stdout contains no key or decrypted envelope.
for attempt in $(seq 1 120); do
  gh release view "$TAG" --json body --jq .body > "$WORK/reply.json"
  if python3 - "$WORK/reply.json" <<'PY'
import json,os,sys
x=json.load(open(sys.argv[1]));sys.exit(0 if x.get('state')=='ENCRYPTED_SIGNING_KEY' and x.get('commit')==os.environ['GITHUB_SHA'] and x.get('run_id')==os.environ['GITHUB_RUN_ID'] else 1)
PY
  then break; fi
  sleep 10
done
python3 - "$WORK" <<'PY'
import base64,json,os,sys
from pathlib import Path
w=Path(sys.argv[1]); x=json.loads((w/'reply.json').read_text())
assert x.get('state')=='ENCRYPTED_SIGNING_KEY' and x['commit']==os.environ['GITHUB_SHA'] and x['run_id']==os.environ['GITHUB_RUN_ID'], 'Signing handoff timed out'
for name in ['wrapped_key','nonce','ciphertext']:(w/name).write_bytes(base64.b64decode(x[name],validate=True))
PY
openssl pkeyutl -decrypt -inkey "$WORK/transport.pem" -pkeyopt rsa_padding_mode:oaep -pkeyopt rsa_oaep_md:sha256 -in "$WORK/wrapped_key" -out "$WORK/aes.key"
# cryptography is installed explicitly by the workflow, not fetched from a shell pipe.
python3 - "$WORK" <<'PY'
from pathlib import Path
from cryptography.hazmat.primitives.ciphers.aead import AESGCM
import os,sys
w=Path(sys.argv[1]);data=AESGCM((w/'aes.key').read_bytes()).decrypt((w/'nonce').read_bytes(),(w/'ciphertext').read_bytes(),(os.environ['GITHUB_SHA']+':'+os.environ['GITHUB_RUN_ID']).encode())
(w/'testing.keystore').write_bytes(data)
PY
keytool -exportcert -keystore "$WORK/testing.keystore" -storepass android -alias hyperdream-testing -file "$WORK/cert.der"
sha256sum "$WORK/cert.der" | awk '{print $1}' > "$DIR/SIGNING-CERTIFICATE.txt"
# Pin to the public certificate committed with the recovery implementation.
cmp "$DIR/SIGNING-CERTIFICATE.txt" signing/TESTING-CERTIFICATE-SHA256.txt
: > "$DIR/SHA256SUMS.txt"; : > "$DIR/SIGNATURE.txt"
for apk in "$DIR"/*.apk; do
  "$TOOLS/apksigner" sign --ks "$WORK/testing.keystore" --ks-key-alias hyperdream-testing --ks-pass pass:android --key-pass pass:android \
    --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true --out "$apk.signed" "$apk"
  mv "$apk.signed" "$apk"
  "$TOOLS/apksigner" verify --verbose --print-certs "$apk" >> "$DIR/SIGNATURE.txt"
  (cd "$DIR" && sha256sum "$(basename "$apk")" >> SHA256SUMS.txt)
done
printf '\nPublished APKs re-signed with persistent TESTING identity. Certificate DER SHA-256 is in SIGNING-CERTIFICATE.txt. Not a production/release key. Old per-run debug certificates cannot be reproduced from APKs.\n' >> "$DIR/BUILD-INFO.txt"

python3 - "$DIR" <<'PYVERIFY'
import sys, zipfile
from pathlib import Path
for path in Path(sys.argv[1]).glob('*.apk'):
    with zipfile.ZipFile(path) as apk:
        assert apk.testzip() is None, f'Corrupt signed APK: {path.name}'
PYVERIFY

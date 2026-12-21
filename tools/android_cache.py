"""Protect private task and compiler outputs in public Actions caches."""
import hmac
import os
from pathlib import Path
import subprocess
import sys
import tempfile

from cryptography.hazmat.primitives.ciphers.aead import AESGCM


def main(mode):
    archive = Path(os.environ['RUNNER_TEMP']) / 'ds-cache.bin'
    # Domain separation keeps signing material entirely out of the cache.
    # Rotating the private checkout token simply causes one cold build.
    token = os.environ.pop('DS_ART_TOKEN').encode()
    if not token:
        raise ValueError('Missing private checkout token')
    cipher = AESGCM(hmac.digest(token, b'isaacdsplus/android-cache/v1', 'sha256'))
    home = Path.home()
    paths = ['.cache/ccache', '.gradle/caches/build-cache-1']
    with tempfile.TemporaryFile() as data:
        if mode == 'save':
            for path in paths:
                (home / path).mkdir(parents=True, exist_ok=True)
            subprocess.run(['tar', '-cf', '-', *paths], cwd=home, stdout=data, check=True)
            data.seek(0)
            nonce = os.urandom(12)
            sealed = cipher.encrypt(nonce, data.read(), None)
            with archive.open('wb') as output:
                output.write(nonce)
                output.write(sealed)
        elif mode == 'restore':
            if not archive.exists():
                return
            with archive.open('rb') as source:
                data.write(cipher.decrypt(source.read(12), source.read(), None))
            data.seek(0)
            subprocess.run(['tar', '-xf', '-', *paths], cwd=home, stdin=data, check=True)
        else:
            raise ValueError('Expected restore or save')


if __name__ == '__main__':
    main(sys.argv[1])

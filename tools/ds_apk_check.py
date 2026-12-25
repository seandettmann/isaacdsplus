#!/usr/bin/env python3
"""Check the build's declared package/version and expected ARM64 ZIP payload, not runtime behavior."""
import argparse
import hashlib
import json
import re
import stat
from pathlib import Path
import zipfile

ROOT = Path(__file__).resolve().parents[1]
PACKAGE = 'io.github.isaacrecomp.thorpreview'
REQUIRED = {'AndroidManifest.xml', 'classes.dex', 'lib/arm64-v8a/libmain.so', 'lib/arm64-v8a/libSDL2.so'}


# Match notices to the reviewed checkout, including the actual vendored licenses.
NOTICES = {
    'IsaacRecomp.txt': ROOT/'LICENSE',
    'THIRD-PARTY-LICENSES.txt': ROOT/'THIRD-PARTY-LICENSES.txt',
    'STEAM-LICENSES.txt': ROOT/'android/STEAM-LICENSES.txt',
    'PlutoVG.txt': ROOT/'third_party/plutovg/LICENSE',
    'FTL.TXT': ROOT/'third_party/plutovg/source/FTL.TXT',
    'Kalam-OFL.txt': ROOT/'third_party/fonts/Kalam-OFL.txt',
    'DejaVu-LICENSE.txt': ROOT/'third_party/fonts/DejaVu-LICENSE.txt',
    'LICENSE-SDL.txt': ROOT/'android/app/src/main/java/org/libsdl/app/LICENSE-SDL.txt',
}
NDK_NOTICES = ('NOTICE', 'NOTICE.toolchain')


def check_notices(z, names):
    if any(re.fullmatch(r'res/mipmap[^/]*/ic_launcher[.]png', n) for n in names):
        raise ValueError('Unexpected upstream launcher artwork')
    for filename in (*NOTICES, *NDK_NOTICES):
        entry = 'assets/licenses/' + filename
        if entry not in names or z.getinfo(entry).file_size == 0:
            raise ValueError('Missing notice: ' + filename)
        if filename in NOTICES:
            data = NOTICES[filename].read_bytes()
            if z.getinfo(entry).file_size != len(data) or z.read(entry) != data:
                raise ValueError('Notice differs from source: ' + filename)


# Include backup and temporary suffixes for private files tracked in .gitignore.
PRIVATE = re.compile(
    r'\.(?:swf|exe|sol|recovery|ds-candidates|ds-token|keystore|jks|p12|pkcs12|pfx|pem|key|env)(?:\.|$)'
    r'|^(?:steam-session-v1\.enc.*|ds-steam-metadata\.tsv|local\.properties|'
    r'keystore\.properties|isaac\.ini|log\.txt|performance\.txt|preload.*\.txt|screenshot_.*\.bmp)$'
)


def check_entry(info):
    name = info.orig_filename  # ZipInfo.filename truncates at a NUL byte.
    parts = name.removesuffix('/').split('/')
    if (name != info.filename or re.search(r'[\\:\x00-\x1f\x7f]', name)
            or any(not part or part.endswith((' ', '.')) for part in parts)
            or stat.S_ISLNK(info.external_attr >> 16)):
        raise ValueError('Unsafe APK entry')
    if any(PRIVATE.search(part.casefold()) for part in parts):
        raise ValueError('Unexpected game asset, save, credential or local data payload')


def inspect(apk, badging, identity):
    # aapt reports binary-manifest data; reject mismatched version or unexpected ABIs.
    package = re.findall(r"^package: name='([^']+)' versionCode='([0-9]+)' versionName='([^']+)'", badging, re.M)
    expected = (PACKAGE, str(identity['android_version_code']), identity['ds_version'])
    if package != [expected]:
        raise ValueError('Unexpected or ambiguous APK package/version')
    abis = re.findall(r'^native-code:\s*(.*)$', badging, re.M)
    if len(abis) != 1 or abis[0].split() != ["'arm64-v8a'"]:
        raise ValueError('Expected ARM64-only native-code')
    with zipfile.ZipFile(apk) as z:
        infos = z.infolist()
        names = {i.filename for i in infos}
        if len(names) != len(infos) or len(names) > 100000:
            raise ValueError('Duplicate or excessive APK entries')
        for info in infos:
            check_entry(info)
        check_notices(z, names)
        if not REQUIRED <= names or any(z.getinfo(n).file_size == 0 for n in REQUIRED):
            raise ValueError('Missing or empty required Android payload')
        if any(n.startswith('lib/') and n.endswith('.so') and not n.startswith('lib/arm64-v8a/') for n in names):
            raise ValueError('Unexpected native library architecture')
        # Check actual ELF headers rather than trusting directory names.
        for n in sorted(names):
            if n.startswith('lib/') and n.endswith('.so'):
                with z.open(n) as stream:
                    h = stream.read(20)
                if len(h) != 20 or h[:6] != b'\x7fELF\x02\x01' or int.from_bytes(h[18:20], 'little') != 183:
                    raise ValueError('Non-AArch64 ELF library: '+n)
    digest = hashlib.sha256()
    with open(apk, 'rb') as f:
        for block in iter(lambda: f.read(1024*1024), b''):
            digest.update(block)
    return {'package': PACKAGE, 'version_code': identity['android_version_code'],
            'version_name': identity['ds_version'], 'abi': 'arm64-v8a', 'apk_sha256': digest.hexdigest(),
            'apk_bytes': Path(apk).stat().st_size, 'status': 'package-check-passed',
            'license_notices': 'present',
            'note': 'Static package checks only. Verify signing, runtime behavior and rights separately.'}


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument('apk', type=Path)
    p.add_argument('--badging', required=True, type=Path)
    p.add_argument('--lock', type=Path, default=ROOT/'DS_UPSTREAM.json')
    a = p.parse_args()
    try:
        if a.badging.stat().st_size > 1024*1024:
            raise ValueError('Oversized aapt report')
        print(json.dumps(inspect(a.apk, a.badging.read_text(), json.loads(a.lock.read_text())), indent=2))
    except (ValueError, OSError, KeyError, zipfile.BadZipFile) as e:
        p.error(str(e))

if __name__ == '__main__':
    main()

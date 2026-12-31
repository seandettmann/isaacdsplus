"""Reconstruct a disposable build tree from verified upstream and DS+ inputs."""
import argparse
import hashlib
import json
import os
import re
from pathlib import Path
import shutil
import subprocess
import tarfile
import tempfile

root = Path(__file__).resolve().parents[1]
source = root/'src'
config = root/'tools/config'
lock = json.loads((config/'DS_UPSTREAM.json').read_text())
up = lock['upstream']


def digest(folder):
    h = hashlib.sha256()
    for f in sorted(folder.rglob('*')):
        if f.is_file():
            h.update(f.relative_to(folder).as_posix().encode() + b'\0' + hashlib.sha256(f.read_bytes()).digest())
    return h.hexdigest()


def install_atlas_fonts(out):
    """Reuse the exact verified Atlas subsets without adding font binaries to Git."""
    source = (out/'rt/atlas/atlas_fonts.inc').read_text()
    assets = out/'android/app/src/main/assets/ds'
    assets.mkdir(parents=True, exist_ok=True)
    for symbol, weight in [('kFontHand', 'Regular'), ('kFontHandBold', 'Bold')]:
        match = re.search(symbol + r'\[(\d+)\] = \{([^}]+)\}', source)
        if not match:
            raise ValueError('Missing Atlas font ' + symbol)
        data = bytes(int(n) for n in match[2].split(',') if n.strip())
        if len(data) != int(match[1]) or not data.startswith(b'\x00\x01\x00\x00'):
            raise ValueError('Invalid Atlas font ' + symbol)
        (assets/('Kalam-' + weight + '.ttf')).write_bytes(data)
    shutil.copyfile(out/'third_party/fonts/Kalam-OFL.txt', assets/'Kalam-OFL.txt')


def assemble(out, archive, art):
    out.mkdir(parents=True)
    with tarfile.open(archive) as tar:
        for entry in tar:
            if not (entry.isfile() or entry.isdir()):
                raise ValueError('Unexpected link or special file')
            entry.name = entry.name.partition('/')[2]
            if entry.name:
                tar.extract(entry, out, filter='data')
    if digest(out) != up['tree_sha256']:
        raise ValueError('Upstream contents differ from verified source')
    for patch in sorted((source/'patches').glob('*.patch')):
        subprocess.run(['git','apply','--whitespace=nowarn',str(patch)], cwd=out, env=dict(os.environ, GIT_CEILING_DIRECTORIES=str(out.parent)), check=True)
    for patch in sorted((source/'patches').glob('*.json')):
        spec = json.loads(patch.read_text())
        target = out/spec['path']
        lines = target.read_text().splitlines(True)
        for start, end, replacement in reversed(spec['edits']):
            lines[start:end] = [replacement]
        target.write_text(''.join(lines))
    copy_overlay(out)
    install_atlas_fonts(out)
    if art:
        install_art(out, art)


def copy_overlay(out):
    # Keep IsaacRecomp's layout inside the disposable build tree.
    for name in ('rt', 'android', 'tests'):
        shutil.copytree(source/name, out/name, dirs_exist_ok=True)
    shutil.copytree(root/'tools', out/'tools', dirs_exist_ok=True)
    for path in (config/'DS_UPSTREAM.json', config/'ANDROID_SIGNER_SHA256.txt',
                 root/'docs/licenses/THIRD-PARTY-LICENSES.txt', root/'docs/CHANGELOG.md'):
        shutil.copyfile(path, out/path.name)


def install_art(out, art):
    main = out/'android/app/src/main'
    destinations = {
        'ds_setup_loops.png': main/'assets',
        'ds_setup_ink.png': main/'res/drawable-nodpi',
        'ds_mom_portrait.png': main/'res/drawable-xxxhdpi',
        'ds_isaac_oled.png': main/'res/drawable-nodpi',
        'Hero.png': main/'assets/cocoon/artwork',
        'Logo.png': main/'assets/cocoon/artwork',
    }
    for name, folder in destinations.items():
        data = (art/name).read_bytes()
        if hashlib.sha256(data).hexdigest() != lock['art']['files'][name]:
            raise ValueError('Resource checksum mismatch for ' + name)
        folder.mkdir(parents=True, exist_ok=True)
        (folder/name).write_bytes(data)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('output', type=Path)
    parser.add_argument('--archive', type=Path)
    parser.add_argument('--art', type=Path)
    args = parser.parse_args()
    with tempfile.TemporaryDirectory() as tmp:
        archive = args.archive or Path(tmp)/'upstream.tar.gz'
        if not args.archive:
            url = 'https://codeload.github.com/whylurking/IsaacRecomp/tar.gz/' + up['commit']
            subprocess.run(['curl','-fsSL','--retry','3',url,'-o',str(archive)], check=True)
        assemble(args.output.resolve(), archive, args.art)

"""Prepare version metadata and player notes for a Android build, offline."""
import argparse
import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]


def prepare(lock, changelog, channel, run):
    version = lock['ds_version']
    if not re.fullmatch(r'(?:0|[1-9][0-9]*)(?:\.(?:0|[1-9][0-9]*)){2}(?:-dev)?', version):
        raise ValueError('Expected X.Y.Z or X.Y.Z-dev')
    if channel not in ('test', 'stable'):
        raise ValueError('Unknown channel')
    if channel == 'stable' and version.endswith('-dev'):
        raise ValueError('Finalize the version in DS_UPSTREAM.json before staging stable builds')
    # Offset preserves the previous release sequence.
    floor = lock['android_version_code']
    offset = lock.get('android_run_offset', 0)
    if type(offset) is not int or offset < 0 or type(run) is not int or run < 1:
        raise ValueError('Invalid run offset or run number')
    run += offset
    if type(floor) is not int or not (0 < floor < floor + run <= 2100000000):
        raise ValueError('Invalid Android version code or run number')

    sections = re.split(r'^## (.+)$', changelog, flags=re.M)
    matches = [body.strip() for heading, body in zip(sections[1::2], sections[2::2])
               if heading.strip() == version]
    if len(matches) != 1 or not matches[0]:
        raise ValueError('Expected one nonempty changelog section for ' + version)

    base = version.removesuffix('-dev')
    test = channel == 'test'
    name = f'{base}-test.{run}' if test else base
    metadata = {
        'ds_version': name,
        'android_version_code': floor + run,
        'tag': 'v' + name,
        'title': f'DS+ {base} test {run}' if test else f'DS+ {base}',
        'prerelease': test,
        'asset': f'isaacdsplus-{name}.apk',
    }
    return metadata, matches[0] + '\n'


def refresh_readme(text, lock, notes, channel):
    """Refresh release facts without rewriting the player guide or its history."""
    def replace(pattern, value):
        nonlocal text
        text, count = re.subn(pattern, lambda _: value, text, flags=re.M)
        if count != 1:
            raise ValueError('Expected one README field matching ' + pattern)

    upstream = lock['upstream']
    replace(r'\[IsaacRecomp v[^\]]+\]\([^)]+\)',
            f"[IsaacRecomp v{upstream['release']}]({upstream['repository']}/tree/{upstream['commit']})")
    if channel == 'stable':
        tag = 'v' + lock['ds_version']
        highlights = notes.split('\n', 1)[0].strip()
        if not highlights or highlights.startswith(('#', '-', '*')):
            raise ValueError('Start the stable changelog with a one-line player summary')
        replace(r'\[\*\*Download stable [^\]]+\]\([^)]+\)',
                f'[**Download stable {tag}**](https://github.com/seandettmann/isaacdsplus/releases/tag/{tag})')
        replace(r'^\*\*New in v.*$', f'**New in {tag}** — {highlights}')
        replace(r'^These instructions cover .*$', f'These instructions cover **{tag}**.')
    return text


def check_guide(channel, write=False):
    lock = json.loads((ROOT / 'tools/config/DS_UPSTREAM.json').read_text())
    _, notes = prepare(lock, (ROOT / 'docs/CHANGELOG.md').read_text(), channel, 1)
    path = ROOT / 'README.md'
    current = path.read_text(encoding='utf-8')
    updated = refresh_readme(current, lock, notes, channel)
    if updated != current and not write:
        raise ValueError('Stale README. Run tools/ds_release.py --update-readme --channel ' + channel)
    signer = (ROOT / 'tools/config/ANDROID_SIGNER_SHA256.txt').read_text().strip()
    if not signer or signer not in updated:
        raise ValueError('Check README signing fingerprint')
    if updated.count('<details>') != updated.count('</details>'):
        raise ValueError('Unbalanced README details')
    for target in re.findall(r'\]\(([^)]+)\)', updated):
        if target.startswith(('https://', 'http://')):
            continue
        name, _, anchor = target.partition('#')
        if name:
            local = (ROOT / name).resolve()
            if ROOT not in local.parents or not local.is_file():
                raise ValueError('Missing README resource ' + name)
        elif anchor and not any(line.lstrip('# ').lower().replace(' ', '-') == anchor
                                for line in updated.splitlines() if line.startswith('#')):
            raise ValueError('Missing README heading ' + anchor)
    if write and updated != current:
        path.write_text(updated, encoding='utf-8')


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--channel', choices=['test', 'stable'], required=True)
    parser.add_argument('--update-readme', action='store_true')
    parser.add_argument('--run', type=int, help='Positive run number relative to android_run_offset')
    parser.add_argument('--out', type=Path)
    args = parser.parse_args()
    try:
        check_guide(args.channel, args.update_readme)
        if args.update_readme:
            return
        if not args.run or not args.out:
            parser.error('--run and --out are required for builds')
        meta, notes = prepare(json.loads((ROOT / 'tools/config/DS_UPSTREAM.json').read_text()),
                              (ROOT / 'docs/CHANGELOG.md').read_text(encoding='utf-8'),
                              args.channel, args.run)
        args.out.mkdir(mode=0o700, parents=True, exist_ok=False)
        (args.out / 'build.json').write_text(json.dumps(meta, indent=2) + '\n', encoding='utf-8')
        (args.out / 'notes.md').write_text(notes, encoding='utf-8')
        print(meta['asset'])
    except (ValueError, OSError, KeyError) as exc:
        parser.error(str(exc))


if __name__ == '__main__':
    main()

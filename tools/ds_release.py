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


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--channel', choices=['test', 'stable'], required=True)
    parser.add_argument('--run', type=int, required=True, help='Positive run number relative to android_run_offset')
    parser.add_argument('--out', type=Path, required=True)
    args = parser.parse_args()
    try:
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

"""Small, read-only development commands for the DS+ overlay (Python 3.9+)."""
import argparse
import json
from pathlib import Path
import re
import subprocess
import sys
import tarfile
import tempfile
import time

ROOT = Path(__file__).resolve().parents[1]
REPO = 'seandettmann/isaacdsplus'
# Approved B3 exports only. Match staged Git blobs, not filenames alone.
README_IMAGES = {
    'docs/images/isaac-ds-plus.jpg': '273239e3082f941929f46004afbf294e6109fc3e',
    'docs/images/hud.jpg': '65cd41a8b4417f55909f65d0edf102debd78a381',
}
ANDROID = re.compile(r'(^android/|\.java|\.kt(s)?$|\.xml|gradle|^patches/.*\.json$|'
                     r'^tools/config/DS_UPSTREAM\.json$|^tools/assemble\.py$|^tests/check_android\.sh$)', re.I)
SAVES = re.compile(r'save|suspend|snapshot|migrat|storage|restore|cloud|flashwriter|backup|builtins', re.I)
PRIVATE = re.compile(r'(^|/)(\.env([./]|$)|\.work/|out/|build/|\.gradle/|local\.properties$|'
                     r'(?:keystore|signing)\.properties$|(?:secrets?|credentials?)([./]|$)|serial\.txt$)|'
                     r'^(?:src/)?(gen(720|psp)?/|third_party/|rt/(core|platform)\.cpp$)|'
                     r'\.(apk|aab|jks|keystore|p12|pem|key|pfx|png|zip|jar|so|exe|sol|sav|class)$', re.I)


def run(*args, cwd=None):
    result = subprocess.run(args, cwd=cwd or ROOT, stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                            text=True, errors='replace')
    if result.returncode:
        tail = '\n'.join(result.stdout.splitlines()[-16:])[-1800:]
        raise ValueError(f'{args[0]} failed ({result.returncode})\n{tail}')
    return result.stdout


def git(*args):
    return run('git', *args).rstrip('\n')


def changed(base=None, staged=False, committed=False):
    args = ['--cached'] if staged else []
    if base:
        args.append(git('rev-parse', '--verify', '--end-of-options', base + '^{commit}'))
    elif not staged:
        args.append('HEAD')
    if committed:
        args.append('HEAD')
    names = git('diff', '--name-only', '--no-renames', '-z', *args)
    if not staged and not committed:
        names += git('ls-files', '--others', '--exclude-standard', '-z')
    return sorted(set(names.split('\0')) - {''})


def plan(paths):
    """Unknown code uses the assembled host suite. Select independent groups additively."""
    groups = set()
    for path in paths:
        if path.endswith('.md') or path.startswith('.agents/'):
            continue
        path = path.removeprefix('src/')
        if ANDROID.search(path):
            groups.add('android')
        if SAVES.search(path):
            groups.add('host')
        elif path in ('tools/dev.py', 'tests/dev_test.py', '.github/workflows/checks.yml'):
            groups.add('workflow')
        elif (re.fullmatch(r'rt/(ds|thor)_\w+\.h', path) and
              (ROOT / 'src/tests' / (Path(path).stem + '_test.cpp')).is_file()):
            groups.add('native')
        elif re.fullmatch(r'tests/(ds|thor)_\w+_test\.cpp', path):
            groups.add('native')
        elif not path.startswith('android/'):
            groups.add('host')
    if 'host' in groups:
        groups.discard('native')
    return groups


def android_output(base):
    # An unavailable previous push (e.g. a new branch) must never skip verification.
    if not base or not base.strip('0'):
        return True
    try:
        return 'android' in plan(changed(base, committed=True))
    except ValueError:
        return True


def preflight(handoff=False):
    if git('branch', '--show-current') != 'develop':
        raise ValueError('Expected develop')
    urls = git('remote', 'get-url', '--push', '--all', 'origin').splitlines()
    if len(urls) != 1 or urls[0].removesuffix('.git') not in {
            prefix + REPO for prefix in ('https://github.com/', 'git@github.com:', 'ssh://git@github.com/')}:
        raise ValueError('Unexpected push destination')
    paths = changed(staged=True)
    if not paths or git('ls-files', '-u'):
        raise ValueError('Stage intended files and resolve conflicts first')
    state = 'docs/PROJECT_STATE.md'
    # A handoff may move the former root file, but never add a second copy.
    if handoff and paths == ['PROJECT_STATE.md', state] and not git('ls-files', '--', 'PROJECT_STATE.md'):
        paths = [state]
    if (handoff and paths != [state]) or (not handoff and {state, 'PROJECT_STATE.md'}.intersection(paths)):
        raise ValueError('Keep PROJECT_STATE.md separate and last')
    # Check the index, including forced additions of ignored files, never the working copy.
    added = git('diff', '--cached', '--name-only', '--no-renames', '--diff-filter=ACMT', '-z')
    for path in filter(None, added.split('\0')):
        mode, oid, _ = git('ls-files', '--stage', '--', ':(literal)' + path).split()[:3]
        if PRIVATE.search(path) or mode not in ('100644', '100755'):
            raise ValueError(f'Excluded file or link: {path}')
        if path in README_IMAGES:
            if mode != '100644' or oid != README_IMAGES[path]:
                raise ValueError(f'Unapproved README image: {path}')
            continue
        data = subprocess.check_output(['git', 'cat-file', 'blob', oid], cwd=ROOT)
        if b'\0' in data or re.search(rb'-----BEGIN [A-Z ]*PRIVATE KEY-----|gh[pousr]_[a-zA-Z0-9]{30,}', data):
            raise ValueError(f'Binary or possible credential in {path}')
    if handoff and (not added or not 0 < len(git('show', ':' + state).split()) < 500):
        raise ValueError('Keep a nonempty handoff under 500 words')
    git('diff', '--cached', '--check')
    print(f'Preflight passed for {len(paths)} staged paths. Review scope before pushing.')
    print('\n'.join(paths))


def check(groups, archive):
    if not groups:
        print('No code checks selected. No build.')
        return
    if 'workflow' in groups:
        run(sys.executable, 'src/tests/dev_test.py')
        print('PASS workflow tests', flush=True)
    if 'native' in groups:
        run('bash', 'src/tests/run_ds_tests.sh', '--policies')
        print('PASS native policy tests', flush=True)
    if not groups.intersection({'host', 'android'}):
        return
    if not hasattr(tarfile, 'data_filter'):
        raise ValueError('Assembly requires Python with tarfile data filters (e.g. Python 3.12).')
    with tempfile.TemporaryDirectory() as temp:
        build = Path(temp) / 'build'
        args = ['--archive', str(archive.resolve())] if archive else []
        run(sys.executable, 'tools/assemble.py', str(build), *args)
        if 'host' in groups:
            run('bash', 'tests/run_ds_tests.sh', cwd=build)
            print('PASS assembled host suite', flush=True)
        if 'android' in groups:
            run('bash', 'tests/check_android.sh', cwd=build)
            print('PASS unsigned Android resources, Java and unit tests', flush=True)


def report_ci(sha, wait, require_android=False):
    if not re.fullmatch('[a-f0-9]{40}', sha):
        sha = git('rev-parse', '--verify', '--end-of-options', sha + '^{commit}')
    endpoint = f'repos/{REPO}/actions/workflows/checks.yml/runs?event=push&branch=develop&head_sha={sha}'
    started = time.monotonic()
    delay = 5
    while True:
        runs = json.loads(run('gh', 'api', endpoint))['workflow_runs']
        job = next((r for r in runs if r['head_sha'] == sha), None)
        if job and job['status'] == 'completed':
            print(sha[:8], job['conclusion'], job['html_url'])
            if job['conclusion'] != 'success':
                return 1
            jobs = json.loads(run('gh', 'api', job['jobs_url']))['jobs']
            steps = [s for j in jobs for s in j['steps'] if s['name'].startswith('Verify Android')]
            result = steps[0]['conclusion'] if len(steps) == 1 else 'unknown'
            print('Android:', result)
            return 0 if result == 'success' or (result == 'skipped' and not require_android) else 1
        if not wait or time.monotonic() - started >= (32 * 60 if job else 90):
            print(sha[:8], job['status'] if job else 'no matching develop push run')
            return 2
        time.sleep(delay)
        delay = min(delay * 2, 30)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    sub = parser.add_subparsers(dest='command', required=True)
    sub.add_parser('status', help='branch, work SHA and local changes')
    sub.add_parser('preflight', help='check staged public files').add_argument('--handoff', action='store_true')
    ci = sub.add_parser('ci', help='summarize a develop work commit using gh')
    ci.add_argument('sha', nargs='?', default='HEAD')
    ci.add_argument('--wait', action='store_true')
    ci.add_argument('--require-android', action='store_true', help='fail if Android was skipped')
    workflow = sub.add_parser('plan', help='emit the Android check decision for CI')
    workflow.add_argument('--base', required=True)
    tests = sub.add_parser('check', help='run selected checks in isolation')
    tests.add_argument('--base', help='compare the working tree with this revision')
    tests.add_argument('--archive', type=Path, help='reuse a local IsaacRecomp archive')
    tests.add_argument('--full', action='store_true')
    tests.add_argument('--dry-run', action='store_true')
    args = parser.parse_args()
    if args.command == 'status':
        print(git('rev-parse', '--short', 'HEAD'), git('status', '--short', '--branch', '-uall'))
    elif args.command == 'preflight':
        preflight(args.handoff)
    elif args.command == 'ci':
        return report_ci(args.sha, args.wait, args.require_android)
    elif args.command == 'plan':
        print('android=' + str(android_output(args.base)).lower())
    else:
        groups = {'workflow', 'host', 'android'} if args.full else plan(changed(args.base))
        print('Selected:', ', '.join(sorted(groups)) or 'none', flush=True)
        if not args.dry_run:
            check(groups, args.archive)


if __name__ == '__main__':
    try:
        sys.exit(main())
    except (OSError, ValueError, subprocess.CalledProcessError) as error:
        sys.exit(str(error))

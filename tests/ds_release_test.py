from pathlib import Path
import sys

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / 'tools'))
from ds_release import prepare

dev = {'ds_version': '0.0.14-dev', 'android_version_code': 192}
final = dict(dev, ds_version='0.0.14')
changes = '# DS+\n## 0.0.14-dev\n\n### Fixed\n- Test\n## 0.0.13\n- Older\n'
released = changes.replace('-dev', '')
first, notes = prepare(dev, changes, 'test', 1)
assert first['tag'] == 'v0.0.14-test.1' and first['prerelease']
assert first['android_version_code'] == 193
assert first['asset'] == 'isaacdsplus-0.0.14-test.1.apk'
assert notes == '### Fixed\n- Test\n'
second, _ = prepare(dev, changes, 'test', 2)
stable, _ = prepare(final, released, 'stable', 3)
assert second['android_version_code'] == 194 < stable['android_version_code']
assert stable['tag'] == 'v0.0.14' and not stable['prerelease']
assert stable['asset'] == 'isaacdsplus-0.0.14.apk'
# A new private workflow starts numbering at 1 after local test 7.
migrated = dict(dev, android_run_offset=7)
next_test, _ = prepare(migrated, changes, 'test', 1)
assert next_test['android_version_code'] == 200
assert next_test['tag'] == 'v0.0.14-test.8'
assert prepare(migrated, changes, 'test', 1)[0] == next_test
assert prepare(dict(final, android_run_offset=7), released, 'stable', 2)[0]['android_version_code'] == 201
for args in [(dict(dev, android_run_offset=-1), changes, 'test', 1),
             (dict(dev, android_run_offset=True), changes, 'test', 1),
             (dict(dev, android_run_offset=2100000000), changes, 'test', 1),
             (migrated, changes, 'test', 0),
             (dev, changes, 'stable', 3), (dev, changes, 'other', 1),
             (dev, changes, 'test', 0), (dev, changes, 'test', 2100000000),
             (dev, changes + changes, 'test', 1), (dev, released, 'test', 1),
             (dev, '## 0.0.14-dev\n', 'test', 1),
             (dict(dev, ds_version='../bad'), changes, 'test', 1)]:
    try:
        prepare(*args)
    except ValueError:
        continue
    raise AssertionError('invalid version plan accepted')
print('PASS: Android test and stable naming, upgrade order, changelog selection and invalid metadata')

"""Offline coverage for the overlay helper. Never touch the active index or GitHub."""
import contextlib
import io
import json
import os
from pathlib import Path
import shutil
import sys
import tempfile
import unittest
from unittest.mock import patch

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / 'tools'))
import dev
import ds_release
import assemble


class Selection(unittest.TestCase):
    def test_build_layout(self):
        with tempfile.TemporaryDirectory() as folder:
            build = Path(folder)
            assemble.copy_overlay(build)
            for path in ('tools/config/DS_UPSTREAM.json', 'tools/config/ANDROID_SIGNER_SHA256.txt',
                         'docs/licenses/THIRD-PARTY-LICENSES.txt', 'docs/CHANGELOG.md'):
                self.assertEqual((ROOT / path).read_bytes(), (build / Path(path).name).read_bytes())
            for path in ('android/STEAM-LICENSES.txt', 'rt/thor_hud_policy.h', 'tests/run_ds_tests.sh'):
                self.assertEqual((ROOT / 'src' / path).read_bytes(), (build / path).read_bytes())
            self.assertTrue((build / 'tools/ds_apk_check.py').is_file())
            self.assertTrue(any(assemble.source.glob('patches/*.patch')))
            self.assertTrue(any(assemble.source.glob('patches/*.json')))

    def test_documentation(self):
        self.assertEqual(dev.plan(['README.md', '.agents/skills/check/agents/openai.yaml']), set())

    def test_native(self):
        self.assertEqual(dev.plan(['src/rt/thor_hud_policy.h', 'src/tests/thor_map_layout_test.cpp']), {'native'})

    def test_android_inputs(self):
        for name in ('src/android/app/res/style.xml', 'src/android/app/assets/label', 'app/build.gradle.kts',
                     'src/patches/build.gradle26.json', 'src/patches/AndroidManifest.xml27.json',
                     'src/patches/IsaacActivity.java56.json', 'src/tests/DsMenuArtTest.java', 'tools/config/DS_UPSTREAM.json'):
            with self.subTest(path=name):
                self.assertIn('android', dev.plan([name]))

    def test_save_changes_expand_coverage(self):
        for name in ('src/rt/ds_save_backup.h', 'src/patches/zz-suspend.patch', 'src/patches/snapshot.cpp.patch',
                     'src/android/DsStorage.java', 'src/android/DsCloudPull.java', 'src/android/Migration.java'):
            with self.subTest(path=name):
                self.assertIn('host', dev.plan([name, 'src/rt/thor_hud_policy.h']))
        self.assertEqual(dev.plan(['src/android/DsSaveActivity.java']), {'host', 'android'})

    def test_mixed_and_unknown(self):
        self.assertEqual(dev.plan(['tools/dev.py', 'src/rt/thor_title_visit.h', 'src/android/DsSetupFly.java']),
                         {'workflow', 'native', 'android'})
        self.assertEqual(dev.plan(['src/patches/unknown.patch', 'src/rt/unknown.h']), {'host'})

    @patch.object(dev.tarfile, 'data_filter', None, create=True)
    def test_full_uses_one_disposable_tree(self):
        with patch.object(dev, 'run') as run, contextlib.redirect_stdout(io.StringIO()):
            dev.check({'host', 'android'}, None)
        self.assertEqual(len(run.call_args_list), 3)
        self.assertEqual(run.call_args_list[1].kwargs['cwd'], run.call_args_list[2].kwargs['cwd'])
        self.assertFalse(run.call_args_list[1].kwargs['cwd'].parent.exists())

    def test_ci_step_status(self):
        sha = 'a' * 40
        job = dict(head_sha=sha, status='completed', conclusion='success', html_url='run', jobs_url='jobs')
        for result, code in [('success', 0), ('skipped', 0), ('failure', 1), (None, 1)]:
            steps = [dict(name='Verify Android resources', conclusion=result)] if result else []
            with patch.object(dev, 'run', side_effect=[json.dumps(dict(workflow_runs=[job])),
                                                      json.dumps(dict(jobs=[dict(steps=steps)]))]), \
                    contextlib.redirect_stdout(io.StringIO()):
                self.assertEqual(dev.report_ci(sha, False), code)

    def test_wrong_sha_is_not_a_pass(self):
        with patch.object(dev, 'run', return_value='{"workflow_runs":[{"head_sha":"other"}]}'), \
                contextlib.redirect_stdout(io.StringIO()):
            self.assertEqual(dev.report_ci('b' * 40, False), 2)

    def test_required_android_cannot_skip(self):
        sha = 'c' * 40
        job = dict(head_sha=sha, status='completed', conclusion='success', html_url='run', jobs_url='jobs')
        steps = [dict(name='Verify Android resources', conclusion='skipped')]
        with patch.object(dev, 'run', side_effect=[json.dumps(dict(workflow_runs=[job])),
                                                  json.dumps(dict(jobs=[dict(steps=steps)]))]), \
                contextlib.redirect_stdout(io.StringIO()):
            self.assertEqual(dev.report_ci(sha, False, require_android=True), 1)


class Sandbox(unittest.TestCase):
    def setUp(self):
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.root = Path(folder.name)
        clean = patch.dict(os.environ, {k: v for k, v in os.environ.items()
                                        if not k.startswith('GIT_')}, clear=True)
        clean.start()
        self.addCleanup(clean.stop)
        override = patch.object(dev, 'ROOT', self.root)
        override.start()
        self.addCleanup(override.stop)
        self.assertEqual(Path(dev.run('pwd').strip()).resolve(), self.root.resolve())
        dev.git('init', '-q', '-b', 'develop')
        dev.git('remote', 'add', 'origin', 'https://github.com/' + dev.REPO + '.git')
        self.stage('README.md')
        self.commit()

    def stage(self, name, contents='fixture\n'):
        path = self.root / name
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(contents)
        dev.git('add', '-f', '--', name)

    def commit(self):
        dev.git('-c', 'user.name=Test', '-c', 'user.email=test@example.invalid',
                'commit', '--no-gpg-sign', '-qm', 'fixture')
        return dev.git('rev-parse', 'HEAD')

    def test_entire_push_and_deletion(self):
        base = dev.git('rev-parse', 'HEAD')
        self.stage('src/android/First.java')
        first = self.commit()
        self.stage('README.md', 'second')
        self.commit()
        self.assertTrue(dev.android_output(base))
        self.assertFalse(dev.android_output(first))
        dev.git('mv', 'src/android/First.java', 'old.md')
        self.commit()
        self.assertTrue(dev.android_output(first))
        self.assertTrue(dev.android_output('0' * 40))
        self.assertTrue(dev.android_output('missing-base'))

    def test_local_and_ci_scopes(self):
        self.stage('docs/read me.md')
        (self.root / 'new.java').touch()
        self.assertEqual(dev.changed('HEAD'), ['docs/read me.md', 'new.java'])
        self.assertFalse(dev.android_output('HEAD'))
        self.assertEqual(dev.changed(staged=True), ['docs/read me.md'])

    def test_public_scope(self):
        self.stage('tools/ok.py')
        with contextlib.redirect_stdout(io.StringIO()):
            dev.preflight()
        dev.git('switch', '-c', 'other')
        with self.assertRaisesRegex(ValueError, 'develop'):
            dev.preflight()
        dev.git('switch', 'develop')
        dev.git('remote', 'set-url', '--push', 'origin', 'https://github.com/other/wrong.git')
        with self.assertRaisesRegex(ValueError, 'destination'):
            dev.preflight()

    def test_guards_use_staged_content(self):
        for name in ('art/File.PNG', 'signing.jks', 'out/test', 'src/android/local.properties', 'save.sol',
                     '.env.local', 'src/rt/core.cpp'):
            self.stage(name)
            with self.assertRaisesRegex(ValueError, 'Excluded'):
                dev.preflight()
            dev.git('restore', '--staged', name)
        self.stage('ordinary.txt', 'ghp_' + 'x' * 36)
        (self.root / 'ordinary.txt').write_text('safe working tree')
        with self.assertRaisesRegex(ValueError, 'credential'):
            dev.preflight()

    def test_only_approved_readme_exports(self):
        for name in dev.README_IMAGES:
            target = self.root / name
            target.parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(ROOT / name, target)
            dev.git('add', '--', name)
        with contextlib.redirect_stdout(io.StringIO()):
            dev.preflight()
        shutil.copyfile(target, self.root / 'copy.jpg')
        dev.git('add', 'copy.jpg')
        with self.assertRaisesRegex(ValueError, 'Binary'):
            dev.preflight()
        dev.git('restore', '--staged', 'copy.jpg')
        self.stage(name, 'replacement')
        shutil.copyfile(ROOT / name, target)
        with self.assertRaisesRegex(ValueError, 'Unapproved README image'):
            dev.preflight()

    def test_handoff_is_separate(self):
        self.stage('docs/PROJECT_STATE.md')
        with self.assertRaisesRegex(ValueError, 'separate'):
            dev.preflight()
        with contextlib.redirect_stdout(io.StringIO()):
            dev.preflight(True)
        self.stage('another.md')
        with self.assertRaisesRegex(ValueError, 'separate'):
            dev.preflight(True)

    def test_state_relocation(self):
        self.stage('PROJECT_STATE.md')
        self.commit()
        dev.git('rm', 'PROJECT_STATE.md')
        self.stage('docs/PROJECT_STATE.md')
        with contextlib.redirect_stdout(io.StringIO()):
            dev.preflight(True)
        with self.assertRaisesRegex(ValueError, 'separate'):
            dev.preflight()

    def test_unsigned_wrapper(self):
        (self.root / 'tests').mkdir()
        (self.root / 'android').mkdir()
        shutil.copy(ROOT / 'src/tests/check_android.sh', self.root / 'tests')
        (self.root / 'android/gradlew').write_text('echo "$@"')
        result = dev.run('bash', 'tests/check_android.sh', cwd=self.root)
        self.assertIn(':app:testReleaseUnitTest', result)
        self.assertNotIn('assembleRelease', result)
        files = list(self.root.rglob('*.png'))
        self.assertEqual(len(files), 3)
        self.assertTrue(all(f.read_bytes().startswith(b'\x89PNG') for f in files))
        with self.assertRaisesRegex(ValueError, 'disposable'):
            dev.run('bash', 'tests/check_android.sh', cwd=self.root)


class ReleaseGuide(unittest.TestCase):
    def test_current_guide(self):
        version = json.loads((ROOT / 'tools/config/DS_UPSTREAM.json').read_text())['ds_version']
        ds_release.check_guide('test' if version.endswith('-dev') else 'stable')

    def test_refresh_and_channel_isolation(self):
        guide = (ROOT / 'README.md').read_text()
        lock = json.loads((ROOT / 'tools/config/DS_UPSTREAM.json').read_text())
        lock['ds_version'] = '9.8.7'
        lock['upstream']['release'] = '8.7.6'
        refresh = ds_release.refresh_readme
        updated = refresh(guide, lock, 'New controls.\n\n### Notes', 'stable')
        self.assertIn('Download stable v9.8.7**](https://github.com/seandettmann/isaacdsplus/releases/tag/v9.8.7)', updated)
        self.assertIn('**New in v9.8.7** — New controls.', updated)
        self.assertIn('These instructions cover **v9.8.7**.', updated)
        self.assertIn('IsaacRecomp v8.7.6', updated)
        self.assertEqual(refresh(updated, lock, 'New controls.', 'stable'), updated)
        lock['ds_version'] = '9.9.0-dev'
        self.assertEqual(refresh(updated, lock, 'Next test.', 'test'), updated)
        lock['ds_version'] = '9.8.7'
        with self.assertRaises(ValueError):
            refresh(guide, lock, '### Missing summary', 'stable')
        with self.assertRaises(ValueError):
            refresh(guide + guide, lock, 'New controls.', 'stable')


if __name__ == '__main__':
    unittest.main()

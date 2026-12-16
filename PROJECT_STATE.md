# Isaac DS+ development

Work on develop. Promote reviewed changes to main only when a signed prerelease is requested. Every push to main triggers a prerelease. Stable releases require a finalized version in DS_UPSTREAM.json, matching changelog heading and a manual stable run on main. GitHub Releases is the distribution record. The legacy release.json describes test.7 only.

Thor test.21 confirmed Steam sign-in, download and Wrath gameplay. Pending device checks include edition availability, built-in A/B and X/Y correction, and the hidden touch pause button. Check Start and Back, external controllers, offline relaunch and edition-specific saves. Keep the package and signer pinned. The first new release run starts at test.22, code 214.

## Build inputs

Use Python 3.12+, Git, curl, C++17 and JDK 17 on Linux. From a clean checkout run

```sh
python3 tools/assemble.py .work/build
bash .work/build/tests/run_ds_tests.sh
```

Use a fresh output directory each time. Assembly verifies the extracted file tree of the pinned IsaacRecomp revision, applies runtime patches and Android edits, then adds DS+ sources. Android edits use zero-based half-open line ranges against the verified original. Never commit the assembled tree. See IsaacRecomp-LICENSE.txt and third-party notices for upstream terms.

Host checks need no private inputs. For packaging, add `--art PATH` to assembly with the pinned resource checkout. The release job verifies both PNGs. The main-only android-release environment needs a read-only DS_ART_TOKEN and the existing four Android signing secrets. Configure once on the signing Mac with `bash tools/configure-release.sh`. Keep all keys, tokens and private resources out of public history. Validate the first signed upgrade before retiring the previous build environment.

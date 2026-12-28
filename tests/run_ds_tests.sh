#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
bin=$(mktemp -d)
# Match the canonical storage paths asserted by DsStorageTest on macOS.
bin=$(cd "$bin" && pwd -P)
trap 'rm -rf "$bin"' EXIT
run_policies() {
    for t in ds_extras ds_mod_policy ds_frame_timing thor_map_layout thor_map_motion thor_split_policy thor_hud_policy thor_preview_policy thor_title_visit ds_achievement_observer ds_save_backup ds_feedback ds_display_settings ds_map_settings thor_pixels; do
        "${CXX:-c++}" -std=c++17 -Wall -Wextra -Werror -Irt "tests/${t}_test.cpp" -o "$bin/$t"
        "$bin/$t"
    done
}
if [[ ${1:-} == --policies ]]; then
    run_policies
    exit 0
fi
gc_sections=-Wl,--gc-sections
if [[ $(uname -s) == Darwin ]]; then gc_sections=-Wl,-dead_strip; fi
# CMake normally embeds .mod files. This test supplies its own disposable definitions.
: > "$bin/mods_builtin.inc"
"${CXX:-c++}" -std=c++17 -Irt -I"$bin" -ffunction-sections -fdata-sections tests/ds_legacy_mod_test.cpp rt/core.cpp rt/platform.cpp "$gc_sections" -o "$bin/ds_legacy_mod"
"$bin/ds_legacy_mod"
"${CXX:-c++}" -std=c++17 -Irt -ffunction-sections -fdata-sections tests/ds_suspend_test.cpp rt/core.cpp rt/platform.cpp "$gc_sections" -o "$bin/ds_suspend"
"$bin/ds_suspend"
"${CXX:-c++}" -std=c++17 -Irt -ffunction-sections -fdata-sections tests/ds_history_test.cpp rt/core.cpp rt/platform.cpp "$gc_sections" -o "$bin/history"
"$bin/history"
"${CXX:-c++}" -std=c++17 -Irt -ffunction-sections -fdata-sections tests/ds_daily_suspend_test.cpp rt/core.cpp rt/platform.cpp "$gc_sections" -o "$bin/daily"
"$bin/daily"
"${CXX:-c++}" -std=c++17 -Irt -ffunction-sections -fdata-sections tests/ds_run_menu_test.cpp "$gc_sections" -o "$bin/run_menu"
"$bin/run_menu"
bash tests/check_atlas.sh
"${CXX:-c++}" -std=c++17 -D__ANDROID__ -Irt -fsyntax-only rt/menuui.cpp rt/display.cpp rt/mod_continuum.cpp
printf 'PASS: DS+ suspension codec, storage and Android menu syntax\n'
run_policies
"${CXX:-c++}" -std=c++17 -D__ANDROID__ -Itests/controller -Irt rt/controls.cpp tests/controller/defaults.cpp -o "$bin/controller"
"$bin/controller"
"${PYTHON:-python3}" tests/ds_signing_test.py
"${PYTHON:-python3}" tests/ds_release_test.py
"${PYTHON:-python3}" tests/ds_apk_check_test.py
"${CXX:-c++}" -std=c++17 -Irt -fsyntax-only rt/snapshot.cpp
"${CXX:-c++}" -std=c++17 -D__ANDROID__ -Irt -fsyntax-only rt/snapshot.cpp
printf 'PASS: snapshot.cpp syntax (host and Android conditional paths)\n'
"${CXX:-c++}" -std=c++17 -D__ANDROID__ -Irt -fsyntax-only rt/builtins.cpp
printf "PASS: builtins.cpp Android save-observer syntax\n"
java_src=android/app/src/main/java/io/github/isaacrecomp
javac --release 17 -d "$bin" "$java_src/DsProgress.java" "$java_src/DsCatalog.java" "$java_src/DsMetadata.java" tests/DsProgressTest.java tests/DsMetadataTest.java
java -cp "$bin" io.github.isaacrecomp.DsProgressTest
javac --release 17 -cp "$bin" -d "$bin" "$java_src/DsSteamAchievements.java" "$java_src/DsAchievementQueue.java" tests/DsSteamAchievementsTest.java
java -cp "$bin" io.github.isaacrecomp.DsSteamAchievementsTest

java -cp "$bin" io.github.isaacrecomp.DsMetadataTest
javac --release 17 -cp "$bin" -d "$bin" "$java_src/DsSaveInventory.java" tests/DsSaveInventoryTest.java
java -cp "$bin" io.github.isaacrecomp.DsSaveInventoryTest

javac --release 17 -cp "$bin" -d "$bin" "$java_src/DsDisplaySettings.java" "$java_src/DsDiagnostics.java" tests/DsDisplaySettingsTest.java tests/DsDiagnosticsTest.java
java -cp "$bin" io.github.isaacrecomp.DsDisplaySettingsTest
java -cp "$bin" io.github.isaacrecomp.DsDiagnosticsTest
javac --release 17 -cp "$bin" -d "$bin" "$java_src/DsMapSettings.java" tests/DsMapSettingsTest.java
java -cp "$bin" io.github.isaacrecomp.DsMapSettingsTest
javac --release 17 -cp "$bin" -d "$bin" "$java_src/DsTokenEnvelope.java" tests/DsTokenEnvelopeTest.java
java -cp "$bin" io.github.isaacrecomp.DsTokenEnvelopeTest
javac --release 17 -cp "$bin" -d "$bin" "$java_src/DsSteamLogin.java" tests/DsSteamLoginTest.java
java -cp "$bin" io.github.isaacrecomp.DsSteamLoginTest
javac --release 17 -cp "$bin" -d "$bin" "$java_src/DsArtworkSpec.java" tests/DsArtworkSpecTest.java
java -cp "$bin" io.github.isaacrecomp.DsArtworkSpecTest
javac --release 17 -cp "$bin" -d "$bin" "$java_src/DsGameInstall.java" tests/DsGameInstallTest.java
java -cp "$bin" io.github.isaacrecomp.DsGameInstallTest
javac --release 17 -cp "$bin" -d "$bin" $(find tests/storage -name '*.java') "$java_src/DsStorage.java" tests/DsStorageTest.java
java -cp "$bin" io.github.isaacrecomp.DsStorageTest "$bin/simulation"
javac --release 17 -cp "$bin" -d "$bin" "$java_src"/{DsRestore,DsFlashSave,DsDownloadCache,DsDownloadRetry}.java tests/{DsRestoreTest,DsDownloadTest}.java
java -cp "$bin" io.github.isaacrecomp.DsDownloadTest "$bin/cache"
java -cp "$bin" io.github.isaacrecomp.DsRestoreTest "$bin/import"
javac --release 17 -cp "$bin" -d "$bin" "$java_src/DsCloudSave.java" tests/DsCloudSaveTest.java
java -cp "$bin" io.github.isaacrecomp.DsCloudSaveTest "$bin/cloud"
javac --release 17 -cp "$bin" -d "$bin" "$java_src/DsCloudReport.java" tests/DsCloudReportTest.java
java -cp "$bin" io.github.isaacrecomp.DsCloudReportTest
javac --release 17 -cp "$bin" -d "$bin" "$java_src/DsCloudPull.java" "$java_src/DsCloudSync.java" "$java_src/DsCloudRecovery.java" "$java_src/DsAchievementSync.java" "$java_src/DsSyncConsent.java" tests/DsCloudPullTest.java tests/DsSyncSafetyTest.java
java -cp "$bin" io.github.isaacrecomp.DsCloudPullTest "$bin/pulls"
java -cp "$bin" io.github.isaacrecomp.DsSyncSafetyTest "$bin/safety"
# Keep the fake Android and vault classes out of the other storage and login tests.
javac --release 17 -cp "$bin" -d "$bin/enrollment" $(find tests/enrollment -name '*.java') "$java_src"/{DsEdition,DsCloudOptions}.java
java -cp "$bin/enrollment:$bin" io.github.isaacrecomp.DsEnrollmentTest "$bin/enrollment-files"
javac --release 17 -cp "$bin" -d "$bin" "$java_src"/{DsFlashWriter,DsPortableSave}.java tests/DsPortableSaveTest.java
java -cp "$bin" io.github.isaacrecomp.DsPortableSaveTest
javac --release 17 -cp "$bin" -d "$bin" "$java_src"/{DsModRecovery,DsSoundtrack}.java tests/DsModFilesTest.java
java -cp "$bin" io.github.isaacrecomp.DsModFilesTest "$bin/mod-files"
javac --release 17 -cp "$bin" -d "$bin" "$java_src/DsFrameBuffer.java" tests/DsFrameBufferTest.java
java -cp "$bin" io.github.isaacrecomp.DsFrameBufferTest
javac --release 17 -d "$bin" "$java_src/DsDisplayRetry.java" tests/DsDisplayRetryTest.java
java -cp "$bin" io.github.isaacrecomp.DsDisplayRetryTest
javac --release 17 -d "$bin" "$java_src/DsCocoonPackage.java" tests/DsCocoonPackageTest.java
java -cp "$bin" io.github.isaacrecomp.DsCocoonPackageTest
javac --release 17 -cp "$bin" -d "$bin" "$java_src/DsTitlePhotos.java" tests/DsTitlePhotosTest.java
java -cp "$bin" io.github.isaacrecomp.DsTitlePhotosTest
javac --release 17 -d "$bin" "$java_src/DsMenuAxis.java" "$java_src/DsTitleFocus.java" tests/DsTitleFocusTest.java
java -cp "$bin" io.github.isaacrecomp.DsTitleFocusTest
javac --release 17 -d "$bin" "$java_src/DsSaveNavigation.java" tests/DsSaveNavigationTest.java
java -cp "$bin" io.github.isaacrecomp.DsSaveNavigationTest
javac --release 17 -cp "$bin" -d "$bin" "$java_src/DsSetupTimer.java" tests/DsSetupTimerTest.java
java -cp "$bin" io.github.isaacrecomp.DsSetupTimerTest
javac --release 17 -cp "$bin" -d "$bin" "$java_src/DsMenuArt.java" "$java_src/DsSteamPage.java" tests/DsMenuArtTest.java "$java_src/DsPhotoLayout.java" tests/DsPhotoLayoutTest.java
java -Djava.awt.headless=true -cp "$bin" io.github.isaacrecomp.DsMenuArtTest $(find android/app/src/main/res -name ds_setup_ink.png)
java -Djava.awt.headless=true -cp "$bin" io.github.isaacrecomp.DsPhotoLayoutTest $(find android/app/src/main/res -name ds_setup_ink.png)

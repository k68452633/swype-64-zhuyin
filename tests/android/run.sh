#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"/../..
base=$PWD
variant=standalone
[[ ${1:-standalone} == standalone ]] || exit 2
pkg=tw.nine.modern
ecj=$(realpath "${ECJ:-../ecj.jar}")
classes=$base/build/$variant/classes
mkdir -p build/robo-$variant/lib
cd build/robo-$variant
while read -r digest file url; do
 if [[ ! -f $file ]]; then
   curl --retry 2 -fLsS "$url" -o "$file.part"
   echo "$digest  $file.part" |sha256sum -c -
   mv "$file.part" "$file"
 fi
 echo "$digest  $file" |sha256sum -c - --quiet
done <"$base/tests/android/deps.txt"
unzip -p monitor-1.7.2.aar classes.jar >monitor.jar
unzip -p esp.aar classes.jar >esp.jar
out=robo-$variant
mkdir -p "$out/com/android/tools"
cat >"$out/com/android/tools/test_config.properties" <<CFG
android_resource_apk=${ANDROID_RESOURCE_APK:-$base/Swype-64-V33.5.apk}
android_merged_manifest=$base/build/$variant/AndroidManifest.xml
android_custom_package=$pkg
CFG
cp="$classes:monitor.jar:esp.jar:$(echo lib/*.jar|tr ' ' :):android-all-13-robolectric-9030017.jar"
java -jar "$ecj" -proc:none -8 -encoding UTF-8 -cp "$cp" -d "$out" "$base/tests/android/AndroidBoardTest.java" "$base/tests/android/V32FeatureTest.java" "$base/tests/android/ToneToleranceUiIndependentTest.java" "$base/tests/android/Emoji324Test.java" "$base/tests/android/ZhuyinGapTest.java" "$base/tests/android/Voice330Test.java" "$base/tests/android/V331Test.java" "$base/tests/android/V335Test.java"
java -Drobolectric.usePreinstrumentedJars=false -Drobolectric.offline=true -Drobolectric.dependency.dir="$PWD" -cp "$out:$cp" org.junit.runner.JUnitCore tw.nine.AndroidBoardTest tw.nine.V32FeatureTest tw.nine.ToneToleranceUiIndependentTest tw.nine.Emoji324Test tw.nine.ZhuyinGapTest tw.nine.Voice330Test tw.nine.V331Test tw.nine.V335Test

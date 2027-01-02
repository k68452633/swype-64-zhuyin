#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
TOOLS="${TOOLS:-../android-15}"
SDK="${SDK:-../lab20/android-35/android.jar}"
ECJ="${ECJ:-../ecj.jar}"
KS="${KS:-../test.jks}"
PASSFILE="${PASSFILE:-../pass}"
variant="${1:-standalone}"
case "$variant" in
 standalone) id=tw.nine.modern;;
 upgrade) id=com.nuance.swype.oppo.nine;;
 *) echo "Usage: bash build.sh standalone|upgrade"; exit 2;;
esac
src=app/src/main
out=build/$variant
rm -rf "$out"
mkdir -p "$out"/{classes,dex}
cp -r "$src/res" "$out/res"
sed "s/package=\"tw.nine.modern\"/package=\"$id\"/" "$src/AndroidManifest.xml" > "$out/AndroidManifest.xml"
if [[ "$variant" == upgrade ]]; then sed -i 's/九鍵注音 20 獨立版/九鍵注音 20 升級版/' "$out/res/values/strings.xml"; fi
"$TOOLS/aapt2" compile --dir "$out/res" -o "$out/compiled.zip"
"$TOOLS/aapt2" link --manifest "$out/AndroidManifest.xml" -I "$SDK" -A "$src/assets" -o "$out/resources.apk" "$out/compiled.zip"
java -jar "$ECJ" -proc:none -8 -encoding UTF-8 -cp "$SDK" -d "$out/classes" "$src"/java/tw/nine/*.java
java -cp "$TOOLS/lib/d8.jar" com.android.tools.r8.D8 --min-api 26 --lib "$SDK" --output "$out/dex" "$out"/classes/tw/nine/*.class
cp "$out/resources.apk" "$out/app.apk"
zip -qj "$out/app.apk" "$out/dex/classes.dex"
"$TOOLS/zipalign" -f 4 "$out/app.apk" "$out/aligned.apk"
apk="Nine-Zhuyin-20-$variant.apk"
"$TOOLS/apksigner" sign --ks "$KS" --ks-pass "file:$PASSFILE" --out "$apk" "$out/aligned.apk"
"$TOOLS/apksigner" verify --verbose --print-certs "$apk" |grep -E 'Verified using v[23] scheme|certificate SHA-256'
"$TOOLS/zipalign" -c 4 "$apk"

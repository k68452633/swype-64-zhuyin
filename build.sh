#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
TOOLS="${TOOLS:-../android-15}"
SDK="${SDK:-../lab20/android-35/android.jar}"
ECJ="${ECJ:-../ecj.jar}"
KS="${KS:-../test.jks}"
PASSFILE="${PASSFILE:-../pass}"
variant=standalone
[[ ${1:-standalone} == standalone ]] || exit 2
pkg=tw.nine.modern
src=app/src/main
out=build/$variant
rm -rf "$out"
mkdir -p "$out"/{classes,dex}
cp -r "$src/res" "$out/res"
cp "$src/AndroidManifest.xml" "$out/AndroidManifest.xml"
"$TOOLS/aapt2" compile --dir "$out/res" -o "$out/compiled.zip"
"$TOOLS/aapt2" link --manifest "$out/AndroidManifest.xml" -I "$SDK" -A "$src/assets" -o "$out/resources.apk" "$out/compiled.zip"
java -jar "$ECJ" -proc:none -8 -encoding UTF-8 -cp "$SDK" -d "$out/classes" "$src"/java/tw/nine/*.java
java -cp "$TOOLS/lib/d8.jar" com.android.tools.r8.D8 --min-api 26 --lib "$SDK" --output "$out/dex" "$out"/classes/tw/nine/*.class
cp "$out/resources.apk" "$out/app.apk"
zip -qj "$out/app.apk" "$out/dex/classes.dex"
# Retain the original icon PNG files byte for byte after aapt2 compilation.
python3 - "$out/app.apk" "$src" <<'PYICON'
import sys, re, zipfile
from pathlib import Path
apk,base=Path(sys.argv[1]),Path(sys.argv[2])
tmp=apk.with_suffix('.tmp')
with zipfile.ZipFile(apk) as z,zipfile.ZipFile(tmp,'w') as dest:
 for info in z.infolist():
  path=info.filename
  data=z.read(info)
  if path.endswith('/swype_logo.png'):
   data=(base / re.sub(r'-v[0-9]+/','/',path)).read_bytes()
  dest.writestr(info,data)
tmp.replace(apk)
PYICON
"$TOOLS/zipalign" -f 4 "$out/app.apk" "$out/aligned.apk"
# Build the private test resources/classes without creating a release APK.
if [[ ${BUILD_TEST_ONLY:-0} == 1 ]]; then
  echo "Internal unsigned test build ready"
  exit 0
fi
apk="Swype-64-V33.4.apk"
"$TOOLS/apksigner" sign --ks "$KS" --ks-pass "file:$PASSFILE" --out "$apk" "$out/aligned.apk"
"$TOOLS/apksigner" verify --verbose --print-certs "$apk" |grep -E 'Verified using v[23] scheme|certificate SHA-256'
"$TOOLS/zipalign" -c 4 "$apk"

#!/usr/bin/env bash
set -euo pipefail

project_dir="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)"
: "${ANDROID_SDK_ROOT:?Set ANDROID_SDK_ROOT to the Android SDK directory.}"
: "${JAVA_HOME:?Set JAVA_HOME to JDK 17 or newer.}"
: "${KEYSTORE:?Set KEYSTORE to the path of your signing keystore.}"
: "${SIGNING_ALIAS:?Set SIGNING_ALIAS to the signing key alias.}"
: "${SIGNING_PASSWORD:?Export SIGNING_PASSWORD before building.}"

tools="${ANDROID_BUILD_TOOLS:-$ANDROID_SDK_ROOT/build-tools/36.0.0}"
platform="${ANDROID_PLATFORM:-$ANDROID_SDK_ROOT/platforms/android-36/android.jar}"
out="${1:-$project_dir/out}"
mkdir -p "$out"
out="$(cd -- "$out" && pwd)"
work="$(mktemp -d)"
trap 'rm -rf -- "$work"' EXIT
mkdir -p "$work"/{classes,dex,generated}
app="$project_dir/app/src/main"
version="$(sed -n 's/.*android:versionName="\([0-9.]*\)".*/\1/p' "$app/AndroidManifest.xml")"
apk="$out/ZhuyinNine-$version.apk"
export JAVA_HOME
export PATH="$JAVA_HOME/bin:$PATH"

"$tools/aapt2" compile --dir "$app/res" -o "$work/res.zip"
"$tools/aapt2" link -I "$platform" --manifest "$app/AndroidManifest.xml" \
    --java "$work/generated" -A "$app/assets" -o "$work/packed.apk" "$work/res.zip"
mapfile -d '' java_sources < <(find "$app/java" "$work/generated" -name '*.java' -print0)
"$JAVA_HOME/bin/javac" --release 17 -cp "$platform" -d "$work/classes" "${java_sources[@]}"
"$JAVA_HOME/bin/jar" --create --file "$work/classes.jar" -C "$work/classes" .
"$tools/d8" --release --min-api 26 --lib "$platform" --output "$work/dex" "$work/classes.jar"
(cd "$work/dex" && zip -q "$work/packed.apk" classes.dex)
"$tools/zipalign" -f 4 "$work/packed.apk" "$work/aligned.apk"
"$tools/apksigner" sign --v4-signing-enabled false --ks "$KEYSTORE" --ks-key-alias "$SIGNING_ALIAS" \
    --ks-pass env:SIGNING_PASSWORD --out "$apk" "$work/aligned.apk"
"$tools/apksigner" verify --verbose "$apk"

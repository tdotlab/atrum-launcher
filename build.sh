#!/bin/sh
set -eu
: "${ANDROID_SDK_ROOT:?Set ANDROID_SDK_ROOT to your Android SDK directory}"
SDK="$ANDROID_SDK_ROOT"; BT="$SDK/build-tools/35.0.0"; JAR="$SDK/platforms/android-35/android.jar"
BASE=$(CDPATH='' cd -- "$(dirname "$0")" && pwd)
OUT="$BASE/build"
# From nothing each time: classes that are gone from the source must not end up in the APK.
rm -rf "$OUT/classes" "$OUT/dex" "$OUT/testclasses" "$OUT/unsigned.apk" "$OUT/aligned.apk"
mkdir -p "$OUT/classes" "$OUT/dex" "$OUT/testclasses"
javac --release 8 -d "$OUT/testclasses" "$BASE/src/local/a10epreview/AppIndex.java" "$BASE/test/local/a10epreview/AppIndexTest.java"
java -cp "$OUT/testclasses" local.a10epreview.AppIndexTest
javac --release 8 -classpath "$JAR" -d "$OUT/classes" "$BASE/src/local/a10epreview/AppIndex.java" "$BASE/src/local/a10epreview/MainActivity.java"
"$BT/d8" --min-api 24 --lib "$JAR" --output "$OUT/dex" "$OUT/classes/local/a10epreview/"*.class
"$BT/aapt2" link -I "$JAR" --manifest "$BASE/AndroidManifest.xml" -o "$OUT/unsigned.apk"
(cd "$OUT/dex" && zip -q -u "$OUT/unsigned.apk" classes.dex)
"$BT/zipalign" -f 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"
KEYSTORE="${A10E_DEBUG_KEYSTORE:-$HOME/.cache/a10e-android-build/preview-debug.keystore}"
if [ ! -f "$KEYSTORE" ]; then
  mkdir -p "$(dirname "$KEYSTORE")"
  keytool -genkeypair -keystore "$KEYSTORE" -storepass android -alias a10epreview -keypass android -keyalg RSA -keysize 2048 -validity 3650 -dname 'CN=A10e Local Preview' >/dev/null 2>&1
fi
"$BT/apksigner" sign --ks "$KEYSTORE" --ks-pass pass:android --key-pass pass:android --out "$OUT/home-preview.apk" "$OUT/aligned.apk"
"$BT/apksigner" verify --verbose "$OUT/home-preview.apk"
printf 'APK: %s\n' "$OUT/home-preview.apk"

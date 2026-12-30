#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")"
BT="${BT:-$ANDROID_HOME/build-tools/35.0.0}"
JAR="${JAR:-$ANDROID_HOME/platforms/android-35/android.jar}"
OUT="$(mktemp -d)"
trap 'rm -rf "$OUT"' EXIT
mkdir -p "$OUT/classes"
"$BT/aapt2" compile --dir res -o "$OUT/res.zip"
"$BT/aapt2" link --manifest AndroidManifest.xml -A assets -I "$JAR" -o "$OUT/raw.apk" "$OUT/res.zip"
if [ -n "${ECJ:-}" ]; then
 java -jar "$ECJ" -1.8 -nowarn -encoding UTF-8 -bootclasspath "$JAR:$BT/core-lambda-stubs.jar" -d "$OUT/classes" java/iq/dhergam/saff/*.java
else
 javac -source 8 -target 8 -encoding UTF-8 -bootclasspath "$JAR:$BT/core-lambda-stubs.jar" -d "$OUT/classes" java/iq/dhergam/saff/*.java
fi
"$BT/d8" --min-api 28 --lib "$JAR" --output "$OUT" "$OUT"/classes/iq/dhergam/saff/*.class
(cd "$OUT" && zip -q raw.apk classes.dex)
"$BT/zipalign" -f 4 "$OUT/raw.apk" "$OUT/app.apk"
KEY="${KEY:-$HOME/.sentinel-lens-signing.p12}"
if [ ! -f "$KEY" ]; then
 keytool -genkeypair -keystore "$KEY" -alias sentinel -keyalg RSA -keysize 3072 -validity 10000 -dname "CN=Sentinel Local Build" ${KEYPASS:+-storepass:env KEYPASS}
fi
"$BT/apksigner" sign --ks "$KEY" ${KEYPASS:+--ks-pass env:KEYPASS} --out Sentinel.apk "$OUT/app.apk"
"$BT/apksigner" verify --verbose --print-certs Sentinel.apk

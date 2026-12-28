#!/bin/sh
# Builds horizon-widget.apk without Gradle. Needs a JDK, aapt2, zipalign, apksigner and dalvik-exchange (all in Ubuntu's archive).
# Usage: tools/build-apk.sh path/to/android.jar
set -e
cd "$(dirname "$0")/.."
B=${BUILD:-$(mktemp -d)}
mkdir -p "$B/gen" "$B/classes"
aapt2 compile --dir app/res -o "$B/res.zip"
aapt2 link -I "$1" --manifest app/AndroidManifest.xml --java "$B/gen" --min-sdk-version 31 --target-sdk-version 36 \
  --version-code 8 --version-name 1.5.1 -o "$B/raw.apk" "$B/res.zip"
# Java 8 without lambdas: dalvik-exchange cannot rewrite those.
javac -nowarn --release 8 -cp "$1" -d "$B/classes" $(find app/src "$B/gen" -name '*.java')
(cd "$B/classes" && dalvik-exchange --dex --min-sdk-version=26 --output="$B/classes.dex" .)
(cd "$B" && zip -q raw.apk classes.dex)
zipalign -f 4 "$B/raw.apk" horizon-widget.apk
apksigner sign --ks signing/horizon.keystore --ks-pass pass:android horizon-widget.apk

#!/usr/bin/env bash
# Local debug build without Gradle, using the Android SDK and JDK bundled with Unity.
# (A Gradle build for GitHub Actions will replace this before the first release.)
# Output: build/key2-toolkit-debug.apk
#
# Signing key: kept OUTSIDE the repository. Default ../keys/key2-toolkit-debug.keystore,
# override with KEYSTORE=/path/to/file. Created on first run if missing.
set -euo pipefail

UNITY_ANDROID="${UNITY_ANDROID:-/c/Program Files/Unity/Hub/Editor/6000.0.58f2/Editor/Data/PlaybackEngines/AndroidPlayer}"
SDK="$UNITY_ANDROID/SDK"
BT="$SDK/build-tools/34.0.0"
ANDROID_JAR="$SDK/platforms/android-35/android.jar"
export JAVA_HOME="$UNITY_ANDROID/OpenJDK"
export PATH="$JAVA_HOME/bin:$PATH"

cd "$(dirname "$0")"
KEYSTORE="${KEYSTORE:-../keys/key2-toolkit-debug.keystore}"
OUT=build/key2-toolkit-debug.apk
rm -rf build
mkdir -p build/classes build/dex

echo "== resources"
"$BT/aapt2" compile --dir res -o build/res.zip
"$BT/aapt2" link -I "$ANDROID_JAR" --manifest AndroidManifest.xml \
  --min-sdk-version 29 --target-sdk-version 35 \
  -o build/base.apk build/res.zip

echo "== java"
find src -name '*.java' > build/sources.txt
javac -encoding UTF-8 -source 11 -target 11 -Xlint:-options \
  -classpath "$ANDROID_JAR" -d build/classes @build/sources.txt

echo "== dex"
find build/classes -name '*.class' > build/classes.txt
# d8.bat/apksigner.bat break on paths with spaces, so call the jars directly.
java -cp "$BT/lib/d8.jar" com.android.tools.r8.D8 --min-api 29 --lib "$ANDROID_JAR" --output build/dex @build/classes.txt

echo "== package"
cp build/base.apk build/unsigned.apk
(cd build/dex && jar uf ../unsigned.apk classes.dex)
"$BT/zipalign" -p -f 4 build/unsigned.apk build/aligned.apk

if [ ! -f "$KEYSTORE" ]; then
  mkdir -p "$(dirname "$KEYSTORE")"
  keytool -genkeypair -keystore "$KEYSTORE" -storepass android -keypass android \
    -alias indicator -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=KEY2 Toolkit debug" >/dev/null 2>&1
fi
java -jar "$BT/lib/apksigner.jar" sign --ks "$KEYSTORE" --ks-pass pass:android --key-pass pass:android \
  --out "$OUT" build/aligned.apk
java -jar "$BT/lib/apksigner.jar" verify "$OUT"
ls -l "$OUT"

#!/data/data/com.termux/files/usr/bin/bash
# Builds Lumen TV entirely inside Termux (no GitHub needed). Run from the project folder.
set -e
cd "$(dirname "$0")"
pkg update -y
pkg install -y openjdk-17 aapt2 unzip wget
export JAVA_HOME=$PREFIX/lib/jvm/java-17-openjdk
export ANDROID_HOME=$HOME/android-sdk
GV=8.7
mkdir -p "$HOME/tools" "$ANDROID_HOME/cmdline-tools"

if [ ! -d "$HOME/tools/gradle-$GV" ]; then
  wget -q --show-progress "https://services.gradle.org/distributions/gradle-$GV-bin.zip" -O "$HOME/tools/g.zip"
  unzip -q "$HOME/tools/g.zip" -d "$HOME/tools" && rm "$HOME/tools/g.zip"
fi
if [ ! -d "$ANDROID_HOME/cmdline-tools/latest" ]; then
  wget -q --show-progress "https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip" -O "$HOME/tools/cl.zip"
  unzip -q "$HOME/tools/cl.zip" -d "$HOME/tools/cl"
  mv "$HOME/tools/cl/cmdline-tools" "$ANDROID_HOME/cmdline-tools/latest"
  rm -rf "$HOME/tools/cl" "$HOME/tools/cl.zip"
fi
SM="$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager"
yes | "$SM" --licenses >/dev/null 2>&1 || true
"$SM" "platforms;android-34" "build-tools;34.0.0"

echo "sdk.dir=$ANDROID_HOME" > local.properties
mkdir -p "$HOME/.gradle"
# Google's aapt2 is x86 only, so point Gradle at Termux's own aarch64 aapt2.
sed -i '/aapt2FromMavenOverride\|org.gradle.jvmargs\|org.gradle.native/d' "$HOME/.gradle/gradle.properties" 2>/dev/null || true
cat >> "$HOME/.gradle/gradle.properties" <<P
android.aapt2FromMavenOverride=$PREFIX/bin/aapt2
org.gradle.jvmargs=-Xmx2g -Dfile.encoding=UTF-8
systemProp.org.gradle.native=false
org.gradle.workers.max=2
P
"$HOME/tools/gradle-$GV/bin/gradle" assembleRelease --no-daemon
echo; echo "Done: $(pwd)/app/build/outputs/apk/release/app-release.apk"

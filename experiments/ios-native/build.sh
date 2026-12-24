#!/bin/bash
# Probebau KAGAYAKI nativ auf iOS. Inoffizieller Weg, siehe AGENT_CONTEXT.md.
# Vorher im Repo-Stamm: ./gradlew jar
# Aufruf: GRAALVM_HOME=<GraalVM CE 25> experiments/ios-native/build.sh [ausgabeverzeichnis]
set -euo pipefail

here=$(cd "$(dirname "$0")" && pwd)
repo=$(cd "$here/../.." && pwd)
H=${GRAALVM_HOME:?GRAALVM_HOME fehlt}
mkdir -p "${1:-$here/build}"
B=$(cd "${1:-$here/build}" && pwd)
minos=18.0
cache=$HOME/.gradle/caches/modules-2/files-2.1
jar() { local f; f=$(find "$cache/$1" -name "$2" | head -1); [ -n "$f" ] || { echo "fehlt: $2" >&2; exit 1; }; echo "$f"; }

engine=$repo/build/libs/KAGAYAKI-1.0.0.jar
libs=$(jar com.google.code.gson/gson/2.11.0 gson-2.11.0.jar):$(jar org.joml/joml/1.10.8 joml-1.10.8.jar)
# Nur die Java-Typen: der Verifier braucht sie (InputManager, headless ungenutzt). Keine LWJGL-Natives.
for a in lwjgl lwjgl-glfw lwjgl-stb; do libs=$libs:$(jar "org.lwjgl/$a/3.3.6" "$a-3.3.6.jar"); done
shared=$repo/experiments/android-native/src/shared/java/io/github/swfdtf/androidprobe/ScriptDriver.java
precompile=$repo/experiments/android-native/src/tools/java/io/github/swfdtf/androidprobe/Precompile.java

rm -rf "${B:?}"/{gen,tools,classes,agent,blockcfg,run,image}
mkdir -p "$B"/{tools,classes,blockcfg,image/tmp}

echo "== Vorstufe: @->{}<<-Bloecke, Assets, Referenzfolge"
"$H/bin/javac" --release 21 -d "$B/tools" -cp "$engine:$libs" "$precompile" "$shared"
"$H/bin/java" -cp "$B/tools:$engine:$libs" io.github.swfdtf.androidprobe.Precompile \
    "$repo/demo/project" "$B/gen" "$engine" > "$B/precompile.log"
cp=$B/classes:$engine:$libs:$B/gen/blocks.jar
"$H/bin/javac" -d "$B/classes" -cp "$cp" --add-modules org.graalvm.nativeimage \
    "$here/src/java/io/github/swfdtf/iosprobe/Bridge.java" "$shared"

echo "== Reflection-Metadaten (Agent ueber die ganze Demo) und Blockklassen"
cp -R "$B/gen/assets/project" "$B/run"
"$H/bin/java" -agentlib:native-image-agent=config-output-dir="$B/agent" -cp "$cp" \
    io.github.swfdtf.iosprobe.Bridge "$B/run" "$B/gen/assets/blocks.bin" > "$B/agent.log"
python3 -I - "$B/gen/blocks.jar" "$B/blockcfg/reachability-metadata.json" <<'EOF'
import json, sys, zipfile
names = [n[:-6].replace('/', '.') for n in zipfile.ZipFile(sys.argv[1]).namelist() if n.endswith('.class')]
reflect = [{"type": n, "methods": [{"name": "<init>", "parameterTypes": []}]} for n in names]
with open(sys.argv[2], "w") as target:
    json.dump({"reflection": reflect}, target)
EOF

echo "== native-image (macOS arm64; Objektdatei bleibt in image/tmp)"
(cd "$B/image" && "$H/bin/native-image" --shared -o libkg -cp "$cp" -march=armv8-a \
    -H:+UnlockExperimentalVMOptions -H:ConfigurationFileDirectories="$B/agent,$B/blockcfg" \
    -H:TempDirectory="$B/image/tmp" > build.log 2>&1) || { tail -40 "$B/image/build.log"; exit 1; }
object=$(find "$B/image/tmp" -name libkg.o)

static=$H/lib/static/darwin-aarch64
svm=$H/lib/svm/clibraries/darwin-aarch64
for target in ios-simulator ios; do
    if [ $target = ios ]; then sdk=iphoneos; triple=arm64-apple-ios$minos
    else sdk=iphonesimulator; triple=arm64-apple-ios$minos-simulator; fi
    out=$B/$target
    echo "== $target: umetikettieren, statische Bibliothek, Host"
    rm -rf "${out:?}"
    mkdir -p "$out/lib" "$out/KGProbe.app"
    for a in "$svm"/{liblibchelper,libdarwin,libjvm}.a "$static"/{libnio,libnet,libjava,libzip}.a; do
        name=$(basename "$a")
        # libjvm.a kommt aus svm/clibraries (Ersatz-JVM der SVM), nicht aus lib/static.
        python3 -I "$here/retag.py" $target $minos "$a" "$out/lib/$name"
    done
    xcrun --sdk $sdk libtool -static -o "$out/libkagayaki.a" "$object" "$out"/lib/*.a
    xcrun --sdk $sdk clang -target "$triple" -fobjc-arc -O1 -Wall -DGLES_SILENCE_DEPRECATION \
        -I "$B/image" "$here/src/host/main.m" "$out/libkagayaki.a" -lz \
        -framework UIKit -framework Foundation -framework CoreGraphics -framework GLKit -framework OpenGLES \
        -Wl,-U,___darwin_check_fd_set_overflow -Wl,-map,"$out/link.map" \
        -o "$out/KGProbe.app/KGProbe" 2>&1 | tee "$out/link.log"
    cp "$here/src/host/Info.plist" "$out/KGProbe.app/"
    cp -R "$B/gen/assets/project" "$B/gen/assets/blocks.bin" "$out/KGProbe.app/"
    if [ $target = ios-simulator ]; then codesign --force --sign - "$out/KGProbe.app"; fi
done
echo "Fertig. Referenz: $B/gen/reference.txt"

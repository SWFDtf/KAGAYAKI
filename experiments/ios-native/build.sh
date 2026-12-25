#!/bin/bash
# Probebau KAGAYAKI nativ auf iOS. Inoffizieller Weg, siehe AGENT_CONTEXT.md.
# Aufruf ueber Gradle (Repo-Stamm): ./gradlew buildIosNative -PmobileProject=<vJava-Ordner>
# mit -PgraalvmHome=<GraalVM CE 25> oder GRAALVM_HOME. Argumente: ausgabe engine-jar klassenpfad projekt info.plist
set -euo pipefail

here=$(cd "$(dirname "$0")" && pwd)
repo=$(cd "$here/../.." && pwd)
H=${GRAALVM_HOME:?GRAALVM_HOME fehlt}
mkdir -p "$1"
B=$(cd "$1" && pwd)
engine=$2
libs=$3   # nur gson, joml und die LWJGL-Java-Typen (InputManager); keine LWJGL-Natives
project=$4
plist=$5
minos=18.0

shared=$repo/experiments/android-native/src/shared/java/io/github/swfdtf/androidprobe/ScriptDriver.java
precompile=$repo/experiments/android-native/src/tools/java/io/github/swfdtf/androidprobe/Precompile.java

rm -rf "${B:?}"/{gen,tools,classes,agent,blockcfg,run,image}
mkdir -p "$B"/{tools,classes,blockcfg,image/tmp}

echo "== Vorstufe: @->{}<<-Bloecke, Assets, Referenzfolge"
"$H/bin/javac" --release 21 -d "$B/tools" -cp "$engine:$libs" "$precompile" "$shared"
"$H/bin/java" -cp "$B/tools:$engine:$libs" io.github.swfdtf.androidprobe.Precompile \
    "$project" "$B/gen" "$engine" > "$B/precompile.log"
cp=$B/classes:$engine:$libs:$B/gen/blocks.jar
# lib/*.jar des Projekts (nur mit fullAccess, siehe Precompile)
for jar in "$B"/gen/libs/*.jar; do
    if [ -f "$jar" ]; then cp=$cp:$jar; fi
done
"$H/bin/javac" -d "$B/classes" -cp "$cp" --add-modules org.graalvm.nativeimage \
    "$here"/src/java/io/github/swfdtf/iosprobe/*.java "$here"/src/java/de/swfdtf/ui/*.java "$shared"

echo "== Reflection-Metadaten: Agentenlaeufe ueber das Projekt, Block- und Spielstandklassen"
cp -R "$B/gen/assets/project" "$B/run"
"$H/bin/java" -agentlib:native-image-agent=config-output-dir="$B/agent" -cp "$cp" \
    io.github.swfdtf.iosprobe.Bridge "$B/run" "$B/gen/assets/blocks.bin" > "$B/agent.log"
python3 -I - "$B/gen/blocks.jar" "$engine" "$B/blockcfg/reachability-metadata.json" <<'EOF'
import json, re, sys, zipfile


def names(jar, pattern):
    return [n[:-6].replace('/', '.') for n in zipfile.ZipFile(jar).namelist() if re.fullmatch(pattern, n)]


# Die Agentenlaeufe sehen nur erreichte Zweige: alle Blockklassen (auch Nutzertypen im Spielstand) und die
# Datensaetze des Spielstands stehen deshalb vollstaendig in den Metadaten.
saved = [r'de/swfdtf/state/(SaveSlotData|SaveRecord|HistoryLog|PersistentState|PreferencesState)(\$\w+)*\.class',
         r'de/swfdtf/graphics/SceneController\$(StageSnapshot|StageEntry)\.class',
         r'de/swfdtf/graphics/ObjectMotionController\$(MotionSnapshot|Saved\w+)\.class',
         r'de/swfdtf/graphics/stage3d/(Stage3D|Stage3DSnapshot)(\$\w+)*\.class',
         r'de/swfdtf/math/Transform2D\.class']
types = names(sys.argv[1], r'.*\.class') + names(sys.argv[2], '|'.join(saved))
reflect = [{"type": n, "allDeclaredConstructors": True, "allDeclaredMethods": True, "allDeclaredFields": True,
            "allPublicMethods": True, "allPublicFields": True,
            "unsafeAllocated": True} for n in types]
with open(sys.argv[3], "w") as target:
    json.dump({"reflection": reflect}, target)
EOF

echo "== native-image (macOS arm64; Objektdatei bleibt in image/tmp)"
(cd "$B/image" && "$H/bin/native-image" --shared -o libkg -cp "$cp" -march=armv8-a \
    -H:+UnlockExperimentalVMOptions -H:ConfigurationFileDirectories="$B/agent,$B/blockcfg" \
    -H:TempDirectory="$B/image/tmp" -H:NativeLinkerOption=-Wl,-undefined,dynamic_lookup \
    > build.log 2>&1) || { tail -40 "$B/image/build.log"; exit 1; }
object=$(find "$B/image/tmp" -name libkg.o)

static=$H/lib/static/darwin-aarch64
svm=$H/lib/svm/clibraries/darwin-aarch64
for target in ios-simulator ios; do
    if [ $target = ios ]; then sdk=iphoneos; triple=arm64-apple-ios$minos
    else sdk=iphonesimulator; triple=arm64-apple-ios$minos-simulator; fi
    out=$B/$target
    echo "== $target: umetikettieren, statische Bibliothek, Host"
    rm -rf "${out:?}"
    mkdir -p "$out/lib" "$out/KagayakiGame.app"
    for a in "$svm"/{liblibchelper,libdarwin,libjvm}.a "$static"/{libnio,libnet,libjava,libzip}.a; do
        name=$(basename "$a")
        # libjvm.a kommt aus svm/clibraries (Ersatz-JVM der SVM), nicht aus lib/static.
        python3 -I "$here/retag.py" $target $minos "$a" "$out/lib/$name"
    done
    xcrun --sdk $sdk libtool -static -o "$out/libkagayaki.a" "$object" "$out"/lib/*.a
    xcrun --sdk $sdk clang -target "$triple" -fobjc-arc -O1 -Wall -DGLES_SILENCE_DEPRECATION \
        -I "$B/image" "$here/src/host/main.m" "$here/src/host/gl3.m" "$out/libkagayaki.a" -lz \
        -framework AVFoundation -framework UIKit -framework Foundation -framework CoreGraphics -framework GLKit -framework OpenGLES -framework QuartzCore \
        -Wl,-U,___darwin_check_fd_set_overflow -Wl,-map,"$out/link.map" \
        -o "$out/KagayakiGame.app/KagayakiGame" 2>&1 | tee "$out/link.log"
    cp "$plist" "$out/KagayakiGame.app/Info.plist"
    cp -R "$B/gen/assets/project" "$B/gen/assets/blocks.bin" "$out/KagayakiGame.app/"
    if [ $target = ios-simulator ]; then codesign --force --sign - "$out/KagayakiGame.app"; fi
done
echo "Fertig: $B/ios-simulator/KagayakiGame.app (Simulator), $B/ios/KagayakiGame.app (Geraet, unsigniert)."
echo "Referenzfolge: $B/gen/reference.txt"

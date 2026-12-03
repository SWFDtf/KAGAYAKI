# Lizenz & Open-Source-Hinweise

KAGAYAKI baut auf offenen Standards und freier Software auf. Hier findest du die Lizenz des Projekts sowie eine Übersicht der eingesetzten Bibliotheken.

## 1. Projekt-Lizenz (MIT)

Die MIT-Lizenz erlaubt es dir, KAGAYAKI frei zu nutzen, zu kopieren, zu verändern und zu veröffentlichen — auch für eigene kommerzielle Spiele. Wichtig ist nur, dass der Lizenzhinweis erhalten bleibt.

```text
MIT License

Copyright (c) [2026] [KAGAYAKI / Name des Autors]

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```

## 2. Verwendete Bibliotheken

KAGAYAKI nutzt folgende bewährte Open-Source-Bibliotheken (Stand `build.gradle`):

| Bibliothek | Version | Einsatzbereich | Lizenz |
| :--- | :--- | :--- | :--- |
| LWJGL (GLFW, OpenGL, OpenAL, STB) | 3.3.6 | Fenster, Grafik, Audio & Bild-/Schrift-Dekodierung | BSD-3-Clause |
| JOML | 1.10.8 | Mathematik für Vektoren & Matrizen | MIT |
| Gson | 2.11.0 | Lesen und Schreiben von JSON-Daten | Apache-2.0 |
| Concentus (io.github.jaredmdobson) | 1.0.2 | Opus-Decoder für Voice-Chat (`OpusVoicePacketDecoder`), im Fat-JAR enthalten | BSD-3-Clause-artig (Opus/Xiph-Lizenz) |
| jHDF (io.jhdf) | 0.16.0 | HDF5-/NetCDF-4-Leser für SOFA-HRTF-Dateien (`SofaHrirProfile`), im Fat-JAR enthalten | MIT |
| jHDF-Laufzeitabhängigkeiten: slf4j-api, commons-lang3, compress-lzf, lz4-java | 2.0.20 / 3.22.0 / 1.2.1 / 1.14.1 | Logging-Fassade, Hilfsklassen und Dekompression (LZF, LZ4) für jHDF, im Fat-JAR enthalten | MIT (slf4j-api); Apache-2.0 (übrige) |
| JUnit Jupiter | 6.0.0 | Automatisierte Tests (Entwicklung) | EPL-2.0 |
| JMH (OpenJDK Java Microbenchmark Harness) | 1.37 | Benchmarks `./gradlew jmhBench` (nur Entwicklung, nicht ausgeliefert) | GPL-2.0 mit Classpath Exception |
| jqwik | 1.9.2 | Property-Based-Tests (Entwicklung, nicht ausgeliefert) | EPL-2.0 |
| TeaVM (teavm-tooling, teavm-classlib) | 0.17.0 | Echter WebAssembly-Build der portablen Binärserialisierung im Test (`./gradlew nativeIntegrationTest`, nur Entwicklung, nicht ausgeliefert) | Apache-2.0 |
| webrtc-java (dev.onvoid.webrtc, inkl. libwebrtc-Natives) | 1.0.2 | WebRTC-Cloud-Streaming-Host im Test (`nativeIntegrationTest`, nicht ausgeliefert) | Apache-2.0 (libwebrtc: BSD-3-Clause) |
| Playwright for Java | 1.65.1 | Automatisierter Browser-Latenztest mit Chromium (`nativeIntegrationTest`, nicht ausgeliefert) | Apache-2.0 |
| FFmpeg über JavaCPP (org.bytedeco:ffmpeg, javacpp) | 8.1.2-1.5.14 | Hardware-Videokodierung (VideoToolbox/NVENC/VA-API) im Test (`nativeIntegrationTest`, nicht ausgeliefert) | JavaCPP: Apache-2.0; FFmpeg (LGPL-Build): LGPL-2.1+ |

Du setzt einen Teil einer Welle von {PRIO}-Roadmap-Zielen in der Java-21/LWJGL-3-Engine KAGAYAKI um. Repo: /Users/swfd/IdeaProjects/KAGAYAKI.

WELLE {N}, AGENT {AGENT}: deine Ziele {IDS} ({THEMA}).
Parallel arbeitet im SELBEN Arbeitsbaum ein zweiter Agent an den Zielen {OTHER_IDS}. Fasse dessen Dateien nicht an.

VORBEREITUNG
1. Lies AGENTS.md und docs/{PLAN} (Leitplanken!).
2. Lies deine Zielzeilen in ZIELE.md (`grep -nE '\*\*#({IDREGEX})\*\*' ZIELE.md`) — jede hat Beschreibung und ein *Akzeptanz:*-Kriterium. Das Akzeptanzkriterium ist dein Testziel und wird vom Koordinator WÖRTLICH und STRENG geprüft.
3. Lies die AGENT_CONTEXT.md der Pakete, die du anfasst, und bestehenden Code, auf dem du aufbaust. Sieh dir src/test/java/de/swfdtf/core/ArchitectureGuardTest.java an.
4. `git status --short` zeigt dir, was der andere Agent gerade ändert.

UMSETZUNG
- Java 21. Zuerst immer eine reine Java-Lösung versuchen. KEINE neuen Gradle-Abhängigkeiten einbauen. Ist ein Kriterium ohne Bibliothek wirklich nicht erfüllbar, setze das Ziel NICHT um, sondern melde im Bericht einen konkreten Bibliotheksvorschlag (Name, Version, Lizenz, Begründung).
- Echte GPU: Kriterien, die echtes OpenGL verlangen, belegst du mit Tests im Source-Set `src/gpuTest/java` (Task `./gradlew gpuTest`, läuft lokal auf Apple M3 / OpenGL 4.1 Core, auf CI übersprungen). Hilfsklasse `de.swfdtf.gpu.GlTestContext` (unsichtbarer Kontext, `gpuTimeNanos` per GL_TIME_ELAPSED, `assertNoGlError`). OpenGL > 4.1 (Compute, MDI, GL_CLIP_CONTROL), Vulkan, mehrere Monitore gibt es hier NICHT — dann ehrlich als offen melden. Headless-Fallbacks für die normalen Tests beibehalten.
- Kein java.awt, kein javax.imageio. Neue Pakete mit AGENT_CONTEXT.md; neue Typen in der AGENT_CONTEXT.md ihres Pakets eintragen.
- Gemeinsame Dateien (ArchitectureGuardTest, EndToEndEngineTest, F12BuildComplianceE2eTest, AGENT_CONTEXT.md, build.gradle) nur minimal und gezielt per Edit ändern, direkt vorher neu lesen.
- Jedes Akzeptanzkriterium durch einen JUnit-Test belegen. Zeitkriterien: best-of-N in ns; harte CPU-Zeitgrenzen in src/test nur bei `availableProcessors() >= 8` UND Load-Average < 3/4 der Kerne. Async per Latch.
- Checkstyle (4 Spaces, max. 120 Zeichen, sortierte Imports), vollständiges Javadoc (-Xdoclint:all -Werror). Kommentare Deutsch, Bezeichner Englisch.
- docs/CHANGELOG_DEV.md, docs/{PLAN} und ZIELE.md NICHT anfassen (macht der Koordinator).

VERIFIKATION (abwechselnd mit dem anderen Agenten über eine Sperre)
- Während der Arbeit nur gezielt: `./gradlew compileJava compileTestJava compileGpuTestJava` bzw. `./gradlew test --tests '<deine Klassen>'` / `./gradlew gpuTest --tests '<…>'` — aber auch diese nur unter der Sperre.
- Sperre: `until mkdir {LOCK} 2>/dev/null; do sleep 20; done` vor JEDEM Gradle-Aufruf, danach `rmdir {LOCK}` (auch im Fehlerfall!). Nie länger als einen Gradle-Lauf halten.
- Zum Schluss voll: `./gradlew check javadoc test e2eTest gpuTest --no-daemon --console=plain > <datei> 2>&1` und `./gradlew -p demo check test lintDemo --no-daemon --console=plain` (beide unter der Sperre, nur Ende/Fehler lesen).
- Scheitert der Lauf an Dateien des ANDEREN Agenten (halbfertig), Sperre freigeben, 3–5 min warten und erneut versuchen (max. 3×); dann im Bericht vermerken.
- Nicht committen, nicht pushen, keine geschützten Dateien (.idea/, .obsidian/, .gemini/, skills/, plugin/error.log, .gitignore, master_prompt_*.md) ändern.

ABSCHLUSSBERICHT (kurz, max. ~25 Zeilen): je Ziel-ID → Klassen + Testklasse/-methode, die das Kriterium belegt, und ob VOLL erfüllt oder nur teilweise (ehrlich!); Messwerte bei Zeit-/GPU-Kriterien; ggf. Bibliotheksvorschläge; Gradle-Ergebnis; Liste aller geänderten/neuen Dateien.

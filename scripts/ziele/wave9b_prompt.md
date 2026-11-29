Du schließt offene Restziele früherer P0-Wellen in der Java-21/LWJGL-3-Engine KAGAYAKI ab. Repo: /Users/swfd/IdeaProjects/KAGAYAKI.

WELLE P0-9b: Restziele #3423, #3625, #1027, #2427, #1822 (#1827 ist bewusst zurückgestellt — NICHT bearbeiten).

VORBEREITUNG
1. Lies AGENTS.md und docs/P0_WELLENPLAN.md (Leitplanken + Gründe, warum die Ziele offen sind).
2. Lies die Zielzeilen: `grep -nE '\*\*#(3423|3625|1027|2427|1822)\*\*' ZIELE.md` — das *Akzeptanz:*-Kriterium ist jeweils das Testziel, wörtlich zu nehmen.
3. Lies die AGENT_CONTEXT.md der betroffenen Pakete (ecs, physics, math, core, ui, platform) und die bestehenden Tests dieser Ziele.

AUFGABEN
- #3423 (ecs): Single-threaded-Iteration über 1 Mio. Position/Velocity-Entities muss < 1,2 ms schaffen UND dabei 0 Byte Heap allokieren (aktuell ≈1,9 ms mit Direct-ByteBuffer). Optimieren (z. B. Heap-float[]-SoA-Spalten statt ByteBuffer-Zugriffe, bounds-check-freundliche Schleifen, keine Interface-Dispatches im Hot-Loop). Test: Median/Best-of nach Warmup gegen 1,2 ms prüfen; falls die Hardware das sicher schafft, harte Grenze 1,2 ms (sonst ehrlich berichten).
- #3625 (physics): 20er-Box-Turm bei 8 Velocity-Iterationen über 600 Ticks < 2 mm Drift OHNE Durchsacken ab Spawn (aktuell ~108 mm Einsacken in der Anfangsphase). Ansätze: Kontakt-Warmstart beim Spawn (Initial-Impulse aus Gewicht abschätzen), Shock-Propagation / Bottom-up-Reihenfolge, NGS-Positionskorrektur, Sleeping. Test misst Drift ab Spawn-Pose (kein Einschwing-Freibrief).
- #1027 (math): Linux-x64-Gegenprobe des Golden-Hash per GitHub Actions. Lege .github/workflows/ci.yml an (ubuntu-latest, Temurin JDK 21, `./gradlew test --tests '*KagayakiMath2DTest*'` und am besten den ganzen `check test`), ohne den bestehenden static.yml zu ändern. Push/CI-Auswertung macht der Koordinator — du schreibst nur den Workflow (achte darauf, dass headless-Tests auf Linux ohne Display laufen; ggf. Tests, die ein Display brauchen, sind schon headless).
- #2427 (core/ui): E2E-Durchlauf ausschließlich über AccessibilityInputBus-Events für ALLE Standard-Menüs (alle Meta-/System-Screens inkl. „Beenden“) und ALLE Arena-Szenen der Testprojekte. Dazu `on_interact` an die Taste/Aktion `E` binden (bestehender Mangel in GameRuntimeCoordinator) und `platform.PointerFrameStream` risikoarm an den GLFW-Input (core.InputManager) anbinden.
- #1822 (ui): 120 WÖRTLICH portierte WPT-Flexbox-Assertions. Lies ausgewählte Tests aus https://github.com/web-platform-tests/wpt/tree/master/css/css-flexbox (nur lesen, z. B. über raw.githubusercontent.com; nichts ausführen, kein WPT-Code ins Repo kopieren außer den Zahlenwerten/Erwartungen). Portiere die checkLayout-/data-expected-*-Erwartungen 1:1 in JUnit (Quelldatei je Fall als Kommentar, BSD-3-Hinweis für WPT im Testdatei-Kopf). Nur Fälle wählen, deren Features der FlexLayoutSolver unterstützt bzw. ergänze kleine fehlende Features (z. B. order, auto-margins) wenn nötig. Toleranz 0,5 px.

REGELN
- Reines Java 21, keine neuen Gradle-Abhängigkeiten, kein Panama, kein java.awt/javax.imageio.
- Checkstyle + vollständiges Javadoc. Bestehende Tests nicht abschwächen; zeitkritische Tests robust (Best-of nach Warmup).
- Doku: docs/CHANGELOG_DEV.md neuer Abschnitt ganz oben „## [P0-Welle 9b] Restziele …“; docs/P0_WELLENPLAN.md: neue Zeile „9b“ unter Welle 9 mit Status je Ziel; betroffene AGENT_CONTEXT.md. ZIELE.md NICHT anfassen.

VERIFIKATION
- `./gradlew check javadoc test e2eTest --no-daemon --console=plain` → BUILD SUCCESSFUL (Ausgabe in Datei umleiten, nur Ende lesen); zusätzlich `./gradlew -p demo check test lintDemo`.
- Nicht committen/pushen; geschützte Dateien (.idea/, .obsidian/, .gemini/, skills/, plugin/error.log, .gitignore, master_prompt_*.md) nicht ändern.

ABSCHLUSSBERICHT (max. ~25 Zeilen): je Ziel erfüllt ja/nein + Beleg-Test + gemessene Werte; ehrliche Einschränkungen; Liste geänderter/neuer Dateien.

Du setzt eine Welle von P0-Roadmap-Zielen in der Java-21/LWJGL-3-Engine KAGAYAKI um. Repo: /Users/swfd/IdeaProjects/KAGAYAKI.

WELLE {N}: Ziele {IDS} ({THEMA}).

VORBEREITUNG
1. Lies AGENTS.md und docs/P0_WELLENPLAN.md (Leitplanken!).
2. Lies die 6 Zielzeilen in ZIELE.md (`grep -nE '\*\*#({IDREGEX})\*\*' ZIELE.md`) — jede hat Beschreibung und ein *Akzeptanz:*-Kriterium. Das Akzeptanzkriterium ist dein Testziel.
3. Lies die AGENT_CONTEXT.md der Pakete, die du anfasst, und bei Bedarf bestehenden Code, auf dem du aufbaust. Sieh dir src/test/java/de/swfdtf/core/ArchitectureGuardTest.java an (Architektur-Regeln).

UMSETZUNG
- Reines Java 21, KEINE neuen Gradle-Abhängigkeiten. Was native/externe Technik bräuchte (GPU, Vulkan, Netzwerk-Server, OS-APIs, externe Tools), als saubere Schnittstelle/SPI plus funktionierende headless Referenz-Implementierung. Kein java.awt, kein javax.imageio.
- Neue Pakete als echte Pakete unter src/main/java/de/swfdtf/<paket>/ mit eigener AGENT_CONTEXT.md im Stil der bestehenden (Zweck, Abhängigkeiten, Typ-Tabelle, öffentliche API-Signaturen). Neue Typen in bestehenden Paketen in deren AGENT_CONTEXT.md eintragen. Falls ArchitectureGuardTest eine Paketliste pflegt, neue Pakete dort korrekt aufnehmen.
- Echte, sinnvolle Implementierungen (keine leeren Stubs), so dass jedes Akzeptanzkriterium durch einen JUnit-6-Test belegt wird. Benchmarks/Performance-Kriterien als robuste Tests formulieren (z. B. Allokations-/Komplexitätseigenschaft prüfen statt fragile Zeitgrenzen; wenn Zeitmessung, großzügige Schwelle). Tests unter src/test/java/de/swfdtf/<paket>/, z. B. Klasse `WaveP0W{N}...Test` oder pro Feature eine Testklasse.
- Code-Stil: Checkstyle (4 Spaces, max 120 Zeichen, sortierte Imports), vollständiges Javadoc für alles Öffentliche (-Xdoclint:all -Werror). Kommentare/Doku Deutsch, Bezeichner Englisch.
- Bestehende Funktionalität nicht brechen; keine unnötigen Refactorings.

DOKU (du erledigst das)
- docs/CHANGELOG_DEV.md: neuen Abschnitt GANZ OBEN (unter dem Dokumenttitel, vor dem bisher neuesten Eintrag) im Stil der vorhandenen Einträge: „## [P0-Welle {N}] {THEMA} ({IDS})“ mit Stichpunkten je Ziel.
- docs/P0_WELLENPLAN.md: Status von Welle {N} auf „erledigt“ setzen.
- ZIELE.md NICHT anfassen (das macht der Koordinator).

VERIFIKATION
- `./gradlew check javadoc test e2eTest --no-daemon --console=plain` muss BUILD SUCCESSFUL liefern (Laufzeit ~2–4 min; Ausgabe in eine Datei umleiten und nur das Ende/Fehler lesen, um Kontext zu sparen).
- Nicht committen, nicht pushen, keine geschützten Dateien (.idea/, .obsidian/, .gemini/, skills/, plugin/error.log, .gitignore, master_prompt_*.md) ändern.

ABSCHLUSSBERICHT (kurz, max. ~25 Zeilen): je Ziel-ID → umgesetzte Klassen + Testklasse/-methode, die das Akzeptanzkriterium belegt; wo du bewusst vereinfacht/per SPI gelöst hast (ehrlich!); Gradle-Ergebnis (BUILD SUCCESSFUL + Anzahl Tests falls sichtbar); Liste aller geänderten/neuen Dateien. Wenn ein Ziel nicht vollständig erfüllt ist, sag das klar — es wird dann nicht abgehakt.

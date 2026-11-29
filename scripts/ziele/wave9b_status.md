# P0-Welle 9b — Endstand (2026-11-29)

Verifiziert: `./gradlew check javadoc test e2eTest --no-daemon --console=plain` → BUILD SUCCESSFUL
(801 Unit-Tests, 205 E2E-Tests, 0 Fehler, 0 übersprungen); `./gradlew -p demo check test lintDemo` → BUILD SUCCESSFUL
(Linter 0 Fehler, 0 Warnungen). Doku: `docs/CHANGELOG_DEV.md` (Abschnitt „P0-Welle 9b“ oben), `docs/P0_WELLENPLAN.md`
(Zeile 9b), AGENT_CONTEXT von ecs/physics/core/platform/ui. ZIELE.md unverändert. Nicht committet, nicht gepusht.

| Ziel | Stand | Beleg |
| :--- | :--- | :--- |
| #3423 | OFFEN (Koordinator): Ziel verlangt Off-Heap-Chunks; <1,2 ms nur über Heap-`float[]`-Spalten (`EcsWorld.floatComponent`, `ArchetypeChunk.floatColumn`); best 0,80–0,94 ms, Median 0,92–1,37 ms, 0 Byte. Off-Heap-Pfad bleibt ≈1,9 ms. | `ArchetypeChunkLayoutTest.iteratesMillionFloatColumnEntitiesBelowOnePointTwoMillisecondsWithoutAllocation` |
| #3625 | erfüllt: `PhysicsWorld` Spawn-Warmstart aus getragenem Gewicht, Drift ab Spawn-Pose ≈0 mm über 600 Ticks. Versetzter Turm (±10 mm) instabil, nicht getestet. | `ContactSolverStackTest.twentyBoxTowerDoesNotSagFromSpawnPose` |
| #1027 | offen: `.github/workflows/ci.yml` angelegt (ubuntu-latest, Temurin 21), lokal nicht ausführbar. | Push + `gh run` durch den Koordinator |
| #2427 | erfüllt: alle Standard-Menüs inkl. „Weiter“/„Laden“/„Speichern mit Bestätigung“/„Beenden“, alle Meta-Screens, alle Arena-Szenen der E2E-Fixtures (6), Vorlagen (4) und Demo (2) nur über den Bus. Q.Load-Fehler war ein Doppel-Dispatch (Leertaste löste zusätzlich den fokussierten „Q.Save“-Button aus) → `ScreenManager.suppressWidgetKeyPress`. „Weiter“ lädt korrekt den neuesten Stand = Auto-Save am Auswahlmenü. Headless 600×960-Platzhalter-Hitboxen: einige Arenen lösen beim Betreten aus. | `P0W9bAccessibilityFullCoverageE2eTest` (5 Tests), `GlfwPointerBridgeTest` |
| #1822 | erfüllt: 120 wörtlich portierte WPT-`checkLayout`-Assertions (align-content-horiz-001a 54, align-content-vert-001a 54, align-content-horiz-002 12), Toleranz 0,5 px, ohne Solver-Änderung. | `WptFlexboxAlignContentPortTest` |
| #1827 | zurückgestellt | — |

Auftrag: `scripts/ziele/wave9b_prompt.md`.

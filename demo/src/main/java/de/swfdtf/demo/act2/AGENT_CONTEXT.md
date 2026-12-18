# Package `de.swfdtf.demo.act2` — AGENT_CONTEXT

## Zweck
Spielbare Modelle der Schneewittchen-Akt-2-Kampagne (`demo/akt2`). Die Klassen sind das Java-Zwillingsmodell zu den
Skripten `kapitel/05_zwergenmine.vjava` und `kapitel/06_spiegel_bosskampf.vjava`; die Tests prüfen beide gegeneinander.

## Typen
| Typ | Art | Aufgabe |
| :--- | :--- | :--- |
| `CrystalLightPuzzle` | `final class` | Kristalllicht-Rätsel (`#3042`): Strahl, feste und drehbare Spiegel, Empfänger; `trace`, `isLit`, `solve`, `solutionCount`. |
| `MineDungeonLevel` | `record` | Eine Stollen-Ebene (`#3042`): Kachelzeilen (Wand, Lore-Schiene `=`, Zwerge `a/b/c`, Geröll-Tor `X`, Abgrund `~`, Lore-Station `L`, Altar `K`, Start/Ausgang), Tor-Fähigkeiten, Rätsel; enthält `Ability` (`PICKAXE`, `LANTERN`, `WINCH`). |
| `MineDungeon` | `final class` | Katalog der 3 Ebenen (`snowwhite_mine_dungeon`) und Breitensuche-Löser `solve` (Zustand = Position + angeschlossene Zwerge + Rätsel gelöst + Brücke gelegt) mit `Walkthrough`. |
| `MirrorBossEncounter` | `final class` | Zustandsautomat des 3-Phasen-Bosskampfs `mirror_boss_encounter` (`#3043`): Gefahrenfelder `(phase + runde) % 3`, Strahl-Reflektion `reflect/correctAngleDegrees`, Dialog-Unterbrechungen, `variables()` im Namensraum `mb_*` (gleich wie das Skript). |

## Regeln
- Skript und Java-Modell müssen dieselben Regeln und Variablennamen verwenden (`MirrorBossEncounterTest`, Zwillings-Test).
- Alle temporären Kampfvariablen `mb_*` werden von `mirror_boss_cleanup` bei Sieg und Niederlage zurückgesetzt.
- Kein `java.awt`, keine Netzwerkzugriffe.

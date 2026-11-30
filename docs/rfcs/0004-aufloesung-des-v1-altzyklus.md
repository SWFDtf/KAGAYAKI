# RFC-0004: Auflösung des v1-Paketzyklus

| Feld | Wert |
| :--- | :--- |
| Nummer | RFC-0004 |
| Status | `Entwurf` |
| Autor:innen | KAGAYAKI-Kernteam |
| Erstellt | 2026-11-30 |
| Zielversion | 3.0 |
| Betroffene Pakete | `de.swfdtf.core`, `de.swfdtf.graphics`, `de.swfdtf.audio`, `de.swfdtf.parser`, `de.swfdtf.state` |
| Roadmap-Ziele | `#3222` |

## Zusammenfassung

Der in `ArchitectureFitnessTest` eingefrorene Zyklus `core ⇄ graphics ⇄ audio ⇄ parser ⇄ state` wird in 3.0
aufgelöst: `core` enthält nur noch Kern-Verträge (Kernel, FrameDriver, Events, Logging), die Laufzeit-Verdrahtung
wandert in ein neues Host-Paket oberhalb der Subsysteme.

## Motivation

Der Zyklus verhindert getrennte Module (JPMS), verlängert inkrementelle Builds und zwingt Tests, Grafik- und
Audio-Klassen zu laden, obwohl nur Kernlogik geprüft wird.

## Detailentwurf

- `EngineApplication`, `GameHost`-Verdrahtung und GLFW-Eingabe ziehen in ein Host-Paket um.
- `graphics`, `audio`, `parser` und `state` hängen nur noch von `core`-Verträgen ab, nie umgekehrt.
- Die Fitness-Regel `acyclicPackages` läuft danach ohne eingefrorene Ausnahmen.

## Alternativen

- **Zyklus dauerhaft einfrieren:** blockiert die Modularisierung. Verworfen.

## Kompatibilität und Migration

Öffentliche Klassen verschieben sich; für 3.0 werden Paket-Umzüge in den Release-Notes und per
Migrationshinweis im Studio dokumentiert. Skripte (`engine`-Fassade) bleiben unverändert.

## Offene Fragen

- Name und Zuschnitt des Host-Pakets.
- Reihenfolge der Umzüge, ohne den Build zwischenzeitlich zu brechen.

## Entscheidungsprotokoll

| Datum | Status | Entscheidung / Begründung |
| :--- | :--- | :--- |
| 2026-11-30 | `Entwurf` | Vorschlag eingereicht. |

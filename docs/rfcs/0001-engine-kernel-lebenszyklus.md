# RFC-0001: EngineKernel als expliziter Subsystem-Lebenszyklus

| Feld | Wert |
| :--- | :--- |
| Nummer | RFC-0001 |
| Status | `Angenommen` |
| Autor:innen | KAGAYAKI-Kernteam |
| Erstellt | 2026-11-30 |
| Zielversion | 3.0 |
| Betroffene Pakete | `de.swfdtf.core`, alle Subsystem-Pakete |
| Roadmap-Ziele | `#6026` |

## Zusammenfassung

Alle Engine-Subsysteme (Audio, Rendering, Assets, Skript-Laufzeit, Netzwerk, LiveOps, XR …) werden in 3.0 vom
`EngineKernel` erzeugt, gestartet und gestoppt. Abhängigkeiten werden über Konstruktorparameter deklariert, die
Startreihenfolge ist topologisch, die Stoppreihenfolge umgekehrt; Zyklen brechen den Start ab.

## Motivation

`EngineApplication` initialisiert Subsysteme heute in fest verdrahteter Reihenfolge und hält sie über Felder und
den Service-Locator von `EngineAPI`. Neue v2-Pakete (ECS, Physik, Netzwerk, LiveOps, XR) lassen sich nur durch
Eingriffe in diese Klasse einhängen; Reihenfolgefehler fallen erst zur Laufzeit auf, und Tests müssen die ganze
Anwendung hochfahren.

## Detailentwurf

- `KernelSubsystem` mit `start()`/`stop()`; Abhängigkeiten ausschließlich als Konstruktorparameter
  (Konstruktor-Injektion), zusätzliche reine Startabhängigkeiten über `EngineKernel.dependsOn`.
- `EngineKernel.register(Schlüssel, Implementierung)` registriert unter Schnittstellen-Schlüsseln, `provide` stellt
  extern verwaltete Objekte (Logger, Konfiguration) bereit.
- `start()` prüft fehlende Abhängigkeiten und Zyklen vor jeder Instanziierung (`KernelCycleException` mit Pfad),
  erzeugt und startet in topologischer Reihenfolge (Gleichstand: Registrierungsreihenfolge) und rollt bei einem
  Startfehler die bereits gestarteten Subsysteme zurück. `stop()` stoppt in umgekehrter Reihenfolge und sammelt
  Fehler, statt abzubrechen.

## Alternativen

- **Externes DI-Framework (Guice, Dagger):** neue Abhängigkeit, Reflexions- bzw. Annotation-Prozessor-Aufwand,
  kein expliziter Lebenszyklus. Verworfen.
- **ServiceLoader-basierte Erkennung:** keine deklarierten Abhängigkeiten, Reihenfolge nicht definiert. Verworfen.

## Kompatibilität und Migration

`EngineAPI.registerService` bleibt in 3.x als Fassade erhalten und delegiert auf `EngineKernel.get`. Subsysteme
werden schrittweise umgestellt; `EngineApplication` wird in 3.0 selbst zu einem dünnen Host über dem Kern.

## Offene Fragen

- Sollen Subsysteme optional (fehlende Abhängigkeit = Subsystem deaktiviert) registriert werden können?
- Paralleler Start unabhängiger Teilgraphen über das `JobSystem`?

## Entscheidungsprotokoll

| Datum | Status | Entscheidung / Begründung |
| :--- | :--- | :--- |
| 2026-11-28 | `Entwurf` | Vorschlag aus der P0-Wellenplanung eingereicht. |
| 2026-11-29 | `In Diskussion` | Kernvertrag und Zyklenerkennung ausformuliert. |
| 2026-11-30 | `Angenommen` | Referenzimplementierung `EngineKernel` mit 30-Subsystem-Kerntest belegt die Machbarkeit. |

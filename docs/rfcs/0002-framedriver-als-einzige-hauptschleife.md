# RFC-0002: FrameDriver als einzige Hauptschleife

| Feld | Wert |
| :--- | :--- |
| Nummer | RFC-0002 |
| Status | `In Diskussion` |
| Autor:innen | KAGAYAKI-Kernteam |
| Erstellt | 2026-11-30 |
| Zielversion | 3.0 |
| Betroffene Pakete | `de.swfdtf.core`, `de.swfdtf.platform`, `de.swfdtf.xr` |
| Roadmap-Ziele | `#5427`, `#6023` |

## Zusammenfassung

Die GLFW-Schleife in `EngineApplication` wird in 3.0 durch den invertierten `FrameDriver` ersetzt. Desktop nutzt
`BlockingLoopFrameDriver`, Web/Mobile `HostCallbackFrameDriver`, XR taktet über `XrSession` (`xrWaitFrame`).

## Motivation

Heute existieren zwei Hauptschleifen: die blockierende GLFW-Schleife und der headless testbare `FrameDriver`.
Web-, Mobile- und XR-Hosts geben den Takt selbst vor; eine eigene `while`-Schleife ist dort nicht möglich.
Doppelte Schleifen führen zu abweichendem Verhalten zwischen Tests und Produktivbetrieb.

## Detailentwurf

- `EngineApplication` erhält einen `FrameDriver` per Konstruktor-Injektion (siehe RFC-0001) und registriert einen
  einzigen `FrameCallback`, der Eingabe, Simulation (`FrameStepper`) und Rendering ausführt.
- Im XR-Modus ist `XrSession` der Callback-Wrapper: Zustandsereignisse vor jedem Frame, Rendering nur in
  `VISIBLE`/`FOCUSED`, Ende des Treibers bei `EXITING`/`LOSS_PENDING`.
- Fenster-Events (`glfwPollEvents`) wandern in einen Plattform-Callback vor dem Frame.

## Alternativen

- **Beide Schleifen behalten:** dauerhafte Doppelpflege. Verworfen.
- **Nur Host-Callbacks:** Desktop bräuchte trotzdem eine eigene Taktquelle. Verworfen.

## Kompatibilität und Migration

Keine Wirkung auf Skripte oder Spielstände. Studio-Dual-Window benötigt einen Treiber, der beide Fenster im
selben Frame bedient; das ist vor der Annahme zu klären.

## Offene Fragen

- Wie wird V-Sync (`glfwSwapInterval`) mit dem Deadline-Pacing des `BlockingLoopFrameDriver` kombiniert?
- Darf der XR-Pfad parallel ein Desktop-Spiegelfenster rendern?

## Entscheidungsprotokoll

| Datum | Status | Entscheidung / Begründung |
| :--- | :--- | :--- |
| 2026-11-30 | `Entwurf` | Vorschlag nach Welle 26 (XR-Sitzung über `FrameDriver`) eingereicht. |
| 2026-11-30 | `In Diskussion` | Studio-Dual-Window-Frage als Voraussetzung für die Entscheidung festgehalten. |

# RFC-Prozess für KAGAYAKI 3.0

Große Architekturänderungen an KAGAYAKI (neue Subsystem-Grenzen, Änderungen am Lebenszyklus, öffentliche
API-Brüche, neue Laufzeitabhängigkeiten, Datenformat-Versionen) werden ab Version 3.0 über nummerierte
**Requests for Comments (RFCs)** in diesem Verzeichnis vorgeschlagen, diskutiert und entschieden (`#6027`).
Kleine Fehlerbehebungen, Doku-Korrekturen und interne Refactorings ohne API-Wirkung brauchen kein RFC.

## Ablauf

1. **Nummer vergeben:** nächste freie vierstellige Nummer (`RFC-0005`, …). Nummern werden nie neu vergeben,
   auch nicht für abgelehnte oder zurückgezogene RFCs.
2. **Datei anlegen:** `docs/rfcs/NNNN-kurzer-titel.md` als Kopie von [`0000-vorlage.md`](0000-vorlage.md);
   alle Pflichtabschnitte der Vorlage bleiben in ihrer Reihenfolge erhalten.
3. **Entwurf → Diskussion:** Pull-Request mit Status `Entwurf`; sobald der Vorschlag vollständig ist, wechselt er
   auf `In Diskussion`. Rückmeldungen erfolgen im Pull-Request, Ergebnisse fließen in den Text ein.
4. **Entscheidung:** Die Maintainer entscheiden nach mindestens sieben Tagen Diskussion auf `Angenommen` oder
   `Abgelehnt`; die Autor:innen können jederzeit `Zurückgezogen` setzen.
5. **Umsetzung:** Nach dem Merge der Implementierung wird der Status `Umgesetzt` gesetzt und auf die
   Roadmap-Ziele (`ZIELE.md`) bzw. Commits verwiesen.

Jede Statusänderung erhält eine neue Zeile im **Entscheidungsprotokoll** des RFC (Datum, neuer Status,
Begründung). Der Status im Kopf muss dem letzten Protokolleintrag entsprechen; `RfcProcessTest` prüft Format,
Status und Protokoll aller RFCs bei jedem `./gradlew test`.

## Status-Werte

| Status | Bedeutung |
| :--- | :--- |
| `Entwurf` | Vorschlag in Arbeit, noch nicht zur Entscheidung bereit. |
| `In Diskussion` | Vollständig, Rückmeldungen erbeten. |
| `Angenommen` | Entschieden; Umsetzung darf beginnen. |
| `Abgelehnt` | Entschieden gegen den Vorschlag (bleibt als Begründung erhalten). |
| `Zurückgezogen` | Von den Autor:innen zurückgenommen. |
| `Umgesetzt` | Angenommen und vollständig implementiert. |

## Verzeichnis

| RFC | Titel | Status |
| :--- | :--- | :--- |
| [RFC-0001](0001-engine-kernel-lebenszyklus.md) | EngineKernel als expliziter Subsystem-Lebenszyklus | `Angenommen` |
| [RFC-0002](0002-framedriver-als-einzige-hauptschleife.md) | FrameDriver als einzige Hauptschleife | `In Diskussion` |
| [RFC-0003](0003-ki-opt-in-und-herkunftspflicht.md) | KI-Anbieter nur per Opt-in, Herkunftspflicht für KI-Assets | `Angenommen` |
| [RFC-0004](0004-aufloesung-des-v1-altzyklus.md) | Auflösung des v1-Paketzyklus | `Entwurf` |

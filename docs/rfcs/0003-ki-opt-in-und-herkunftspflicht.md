# RFC-0003: KI-Anbieter nur per Opt-in, Herkunftspflicht für KI-Assets

| Feld | Wert |
| :--- | :--- |
| Nummer | RFC-0003 |
| Status | `Angenommen` |
| Autor:innen | KAGAYAKI-Kernteam |
| Erstellt | 2026-11-30 |
| Zielversion | 3.0 |
| Betroffene Pakete | `de.swfdtf.ai`, `de.swfdtf.assets`, `de.swfdtf.tools` |
| Roadmap-Ziele | `#6022`, `#6025` |

## Zusammenfassung

Sprach-, Bild- und Sprachmodelle werden ausschließlich über die SPI `AiProvider` und die `AiProviderRegistry`
angesprochen. Cloud-Anbieter sind standardmäßig gesperrt und nur nach ausdrücklicher Projektfreigabe
(`AiProjectPolicy`) aktiv. Jedes KI-erzeugte oder -veränderte Asset trägt Herkunftsdaten in seiner `.vmeta` und
kann als C2PA-Manifest exportiert werden.

## Motivation

Studio-Werkzeuge (Dialogentwürfe, Platzhalter-Grafiken, Vorlese-Stimmen) sollen Modelle nutzen können, ohne dass
Projektinhalte unbemerkt das Gerät verlassen. Plattformen und Vertriebe verlangen zunehmend eine Kennzeichnung
KI-generierter Inhalte.

## Detailentwurf

- `AiProvider` mit Fähigkeitsabfrage (`AiCapability`), `remote()`-Kennzeichnung und `generate`.
- `AiProjectPolicy`: Cloud nur bei `cloudAllowed` **und** namentlicher Freigabe des Anbieters; die Registry
  prüft vor jedem Aufruf, lokale Anbieter werden bevorzugt.
- `AiProvenance` schreibt `ai.provenance.*` (Anbieter, Modell, Version, Zeitpunkt, Bearbeitungsart) in die
  `.vmeta`; `C2paManifest` exportiert ein signiertes Manifest mit `c2pa.actions.v2` und `c2pa.hash.data`.

## Alternativen

- **Cloud standardmäßig an, Opt-out:** widerspricht Datenschutz-Grundsätzen (siehe `ConsentManager`). Verworfen.
- **Herkunft nur im Build-Log:** geht beim Kopieren von Assets verloren. Verworfen.

## Kompatibilität und Migration

Rein additiv; bestehende `.vmeta`-Dateien bleiben gültig (unbekannte Einstellungen werden ignoriert).

## Offene Fragen

- Binäre C2PA-Einbettung (JUMBF/COSE mit X.509-Kette) über einen externen Signierer.
- Projektfreigabe als Feld in `project.vjava.json`.

## Entscheidungsprotokoll

| Datum | Status | Entscheidung / Begründung |
| :--- | :--- | :--- |
| 2026-11-29 | `Entwurf` | Vorschlag eingereicht. |
| 2026-11-30 | `Angenommen` | Opt-in-Pflicht und Herkunftsdaten als Voraussetzung jeder KI-Integration beschlossen. |

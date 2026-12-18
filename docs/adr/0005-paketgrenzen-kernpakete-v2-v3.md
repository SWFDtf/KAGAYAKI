# ADR-0005: Paketgrenzen und Dokumentationspflicht für neue Kernpakete (v2.x/v3.x)

| Feld | Wert |
| :--- | :--- |
| Nummer | ADR-0005 |
| Status | `Akzeptiert` |
| Erstellt | 2026-12-18 |
| Geprüft am | 2026-12-18 |
| Geprüft von | ADR-Strukturtest `AdrDocumentationTest` (Kernteam-Review ausstehend) |
| Betroffene Pakete | alle Pakete unter `de.swfdtf`, die nicht zu den neun v1-Paketen gehören |
| Roadmap-Ziele | `#3247` |

## Kontext

- AGENTS.md führt zehn v1-Pakete: `de.swfdtf` (Wurzel), `core`, `parser`, `graphics`, `ui`, `audio`, `state`,
  `math`, `tools`, `git`.
- Ab Kapitel 13 der Roadmap kommen neue Pakete hinzu: `ecs`, `physics`, `world`, `gameplay`, `narrative`, `ai`,
  `vfx`, `net`, `lsp`, `platform`, `assets`, `liveops`, `xr`.
- RFC-0004 beschreibt den früheren Paketzyklus `core ⇄ graphics ⇄ audio ⇄ parser ⇄ state`. Er soll in 3.0 aufgelöst
  werden. Neue Pakete dürfen diesen Zyklus nicht wieder einführen.
- `ArchitectureGuardTest` erzwingt Paketgrenzen, und jedes Paket hat eine `AGENT_CONTEXT.md`.

## Entscheidung

1. Jedes Paket unter `de.swfdtf`, das nicht zu den neun v1-Paketen gehört, gilt als neues Kernpaket.
2. Jedes neue Kernpaket verlinkt in seiner `AGENT_CONTEXT.md` mindestens ein geprüftes ADR. Dieses ADR ist mindestens
   dieses hier.
3. Abhängigkeiten zeigen nur in Richtung der Schichten (`math` unten, Einstieg oben). Zyklen sind verboten.
4. Die Prüfung läuft in `AdrDocumentationTest`. Das Paket wird zur Testzeit aus dem Dateisystem abgeleitet, eine
   feste Liste gibt es nicht.

## Verworfene Alternativen

- **Freie Abhängigkeiten ohne Regel:** verworfen. Der v1-Zyklus (RFC-0004) entstand genau so.
- **Eine Liste neuer Pakete im Test pflegen:** verworfen, weil neue Pakete sonst unbemerkt ungeprüft bleiben.
- **JPMS-Module jetzt einführen:** verworfen für diese Entscheidung. Die Modulgrenzen sind offen und hängen von
  RFC-0004 ab.

## Konsequenzen

- Jedes neue Paket braucht eine `AGENT_CONTEXT.md` mit Link auf dieses ADR. Ohne den Link schlägt der Test fehl.
- Architekturänderungen an einem Paket brauchen ein eigenes ADR, das in dessen `AGENT_CONTEXT.md` verlinkt wird.

## Entscheidungsprotokoll

| Datum | Status | Entscheidung / Begründung |
| :--- | :--- | :--- |
| 2026-12-18 | `Akzeptiert` | Legt die Dokumentationspflicht für Kernpakete fest und verweist auf die Prüfung im Test. |

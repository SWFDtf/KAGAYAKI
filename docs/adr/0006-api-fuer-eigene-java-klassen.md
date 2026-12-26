# ADR-0006: Stabile Schnittstelle `de.swfdtf.game` für eigene Java-Klassen

| Feld | Wert |
| :--- | :--- |
| Nummer | ADR-0006 |
| Status | `Akzeptiert` |
| Erstellt | 2026-12-25 |
| Geprüft am | 2026-12-25 |
| Geprüft von | ADR-Strukturtest `AdrDocumentationTest`; Vorhaben vom Projektinhaber freigegeben |
| Betroffene Pakete | `de.swfdtf.game` |
| Roadmap-Ziele | 1.5.0 (eigenes Java im Spielprojekt) |

## Kontext

Spielprojekte sollen optional eigene `.java`-Dateien mitbringen und aus `.vjava` aufrufen. Deren Code darf nicht von
Engine-Interna abhängen, sonst bricht er mit jeder Engine-Version und lässt sich im Web nicht übersetzen.

## Entscheidung

1. Eigene Klassen sprechen nur gegen `de.swfdtf.game` (Schnittstellen und Annotationen).
2. Das Paket hängt von keinem anderen `de.swfdtf`-Paket ab; die Engine implementiert die Schnittstellen.
3. Änderungen sind additiv.

## Verworfene Alternativen

- **Dieselben Objekte wie in `@->{ }<<`-Blöcken übergeben:** verworfen, bindet Spielcode an Engine-Interna.
- **Voller Zugriff auf alle Engine-Klassen als Schnittstelle:** verworfen, nicht stabil und im Web oft nicht möglich.

## Konsequenzen

- Neue Engine-Funktionen für Spielcode brauchen eine Erweiterung dieses Pakets.
- Die Schnittstelle ist keine Sandbox; die Rechteprüfung liegt beim Laden der Klassen.

## Entscheidungsprotokoll

| Datum | Status | Entscheidung / Begründung |
| :--- | :--- | :--- |
| 2026-12-25 | `Akzeptiert` | Schnittstelle für eigenes Java festgelegt. |

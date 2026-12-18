# ADR-0003: Netzwerk-Sync über eigenes UDP-Protokoll und Rollback-Netcode

| Feld | Wert |
| :--- | :--- |
| Nummer | ADR-0003 |
| Status | `Akzeptiert` |
| Erstellt | 2026-12-18 |
| Geprüft am | 2026-12-18 |
| Geprüft von | ADR-Strukturtest `AdrDocumentationTest` (Kernteam-Review ausstehend) |
| Betroffene Pakete | `de.swfdtf.net` |
| Roadmap-Ziele | `#5022`, `#5025`, `#5028`–`#5033`, `#5036`–`#5047`, `#5834`, `#5842` |

## Kontext

- `KagTransport` ist eine UDP-Transportschicht mit eigenem Paketformat und drei Kanälen: `UNRELIABLE`,
  `RELIABLE_ORDERED` und `RELIABLE_UNORDERED`. Sie setzt auf dem Interface `DatagramLink` auf. Produktiv ist
  `UdpDatagramLink` über `DatagramChannel`, in Tests `LoopbackDatagramLink` und `SimulatedNetworkLink`.
- `RollbackSession` implementiert einen GGPO-artigen Rollback für zwei Peers. Lokale Eingaben werden verzögert,
  Remote-Eingaben vorhergesagt, und bei Abweichung wird ab dem ersten falschen Tick neu simuliert. Die Vorhersage ist
  auf `maxPredictionTicks` begrenzt.
- Relais (`RelayTransport`), NAT-Durchbruch (`NatPuncher`) und Lobby (`LobbyService`) existieren als Schnittstellen.
  Echte Netzwerkdienste gibt es im Projekt nicht. Tests laufen nur über Loopback.

## Entscheidung

1. Der Transport ist ein eigenes UDP-Protokoll mit Sequenznummern, Ack-Feldern und Kanälen über `DatagramLink`.
2. Peer-zu-Peer-Spiele synchronisieren Eingaben über `RollbackSession`. Zustände werden im `RollbackStateRing`
   gehalten.
3. Serverseitige Gegenstücke werden nur als Schnittstelle oder über Loopback geprüft. Es gibt keine Konten und keine
   API-Schlüssel im Build.
4. Alle Daten vom Netz gelten als nicht vertrauenswürdig. Java-Serialisierung ist verboten.

## Verworfene Alternativen

- **Nur TCP:** verworfen, weil Head-of-Line-Blocking die Eingabelatenz im Spiel erhöht. Zuverlässige Kanäle laufen
  stattdessen über UDP.
- **Verzögerungs-basierte Synchronisation ohne Rollback:** verworfen, weil jede Verzögerung sofort sichtbar wird.
- **Externe WebRTC-Bibliothek als Transport:** verworfen für den Produktivpfad, weil sie eine neue Abhängigkeit
  wäre. Sie ist nur als Prüfgegenstück gedacht.
- **Java-Serialisierung der Nachrichten:** verworfen aus Sicherheitsgründen. Pakete werden über `BitWriter`/`BitReader`
  mit festem Layout codiert.

## Konsequenzen

- Die Eingabelatenz bleibt niedrig. Die Kosten liegen in der Resimulation bei Fehlvorhersagen, begrenzt durch das
  Vorhersagefenster.
- Die zuverlässigen Kanäle müssen Verlust, Duplikate und Reihenfolge selbst behandeln.
- Offen: echte Relais-Dienste, Schlüsselverwaltung im Betrieb und Prüfung gegen Fremdimplementierungen. Jede davon
  braucht eine Rückfrage.

## Entscheidungsprotokoll

| Datum | Status | Entscheidung / Begründung |
| :--- | :--- | :--- |
| 2026-12-18 | `Akzeptiert` | Beschreibt den Stand des Pakets `net` als retrospektive Entscheidung. |

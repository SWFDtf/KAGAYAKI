# `de.swfdtf.net`: PacketSocket bis WebSocketTransport.Host

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `PacketSocket`

```text
interface PacketSocket extends AutoCloseable
```

Adressierter Datagramm-Socket (SPI für `NatPuncher` und `RelayTransport`): anders als der verbindungsorientierte `DatagramLink` kann ein `PacketSocket` an beliebige Adressen senden und liefert die Absenderadresse eingehender Pakete. Das ist für STUN, Hole-Punching und Relay nötig. Implementierung für Tests und Studio: `NatTestbed` (virtuelles Netz mit NAT-Typen).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void sendTo(InetSocketAddress destination, byte[] data, int length)` | Sendet ein Datagramm (darf verloren gehen). | `destination`: Zieladresse<br>`data`: Puffer<br>`length`: Länge ab Index 0 | – | – |
| `PacketSocket.Datagram receive()` | Empfängt höchstens ein Datagramm, ohne zu blockieren. | – | Datagramm oder `null`, wenn keines anliegt | – |
| `InetSocketAddress localAddress()` | Lokale Adresse des Sockets (bei Hosts hinter NAT die private Adresse). | – | Adresse | – |
| `void close()` | Schließt den Socket; weitere Aufrufe sind wirkungslos. | – | – | – |

## `PacketSocket.Datagram`

```text
static final record PacketSocket.Datagram
```

Eingegangenes Datagramm.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `source` | `InetSocketAddress` | Absenderadresse, wie sie der Empfänger sieht (nach NAT-Übersetzung) |
| `data` | `byte[]` | Nutzdaten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Datagram(InetSocketAddress source, byte[] data)` | – | `source`<br>`data` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `InetSocketAddress source()` | – | – | – | – |
| `byte[] data()` | – | – | – | – |

## `PartyService`

```text
final class PartyService
```

Party- und Gruppensystem (`#5067`): Spieler bilden geschlossene Gruppen mit Leader-Rechten (Einladen, Kicken, Leader-Übergabe), die atomar gemeinsam in `LobbyService`-Räume und als ungeteiltes Team-Ticket in `MatchmakingQueue` eintreten. Verlässt der Party-Leader die Gruppe, übernimmt deterministisch das dienstälteste verbleibende Mitglied; eine leere Party wird automatisch aufgelöst. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PartyService()` | Erzeugt einen neuen Party-Dienst. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `PartyService.PartyInfo createParty(int leaderId, int maxSize)` | Erstellt eine neue Party mit `leaderId` als erstem Mitglied und Leader. | `leaderId`: Spieler-ID des Gründers<br>`maxSize`: maximale Gruppengröße (`>= 2`) | Momentaufnahme der neuen Party oder `null`, falls der Spieler bereits in einer Party ist | `IllegalArgumentException`: bei `maxSize < 2` |
| `PartyService.Result invite(String partyId, int actorId, int targetPlayerId)` | Lädt einen Spieler in eine Party ein (nur für den Party-Leader erlaubt). | `partyId`: Party-ID<br>`actorId`: ausführender Spieler (muss Leader sein)<br>`targetPlayerId`: einzuladender Spieler | Statuscode | – |
| `PartyService.Result acceptInvite(String partyId, int playerId)` | Nimmt eine bestehende Party-Einladung an. | `partyId`: Party-ID<br>`playerId`: annehmender Spieler | Statuscode | – |
| `PartyService.Result kick(String partyId, int actorId, int targetPlayerId)` | Entfernt ein Mitglied aus der Party (nur für den Party-Leader erlaubt; Selbst-Kick nicht zulässig). | `partyId`: Party-ID<br>`actorId`: ausführender Leader<br>`targetPlayerId`: zu entfernendes Mitglied | Statuscode | – |
| `PartyService.Result promoteLeader(String partyId, int actorId, int newLeaderId)` | Überträgt die Leader-Rechte an ein anderes Mitglied. | `partyId`: Party-ID<br>`actorId`: aktueller Leader<br>`newLeaderId`: Zielmitglied | Statuscode | – |
| `PartyService.Result leave(int playerId)` | Lässt einen Spieler seine aktuelle Party verlassen. Verlässt der Leader die Gruppe, rückt das dienstälteste verbleibende Mitglied nach; leere Gruppen werden aufgelöst. | `playerId`: Spieler-ID | Statuscode | – |
| `PartyService.Result joinLobby(String partyId, int actorId, LobbyService lobby, String roomId, String password)` | Tritt mit allen Mitgliedern der Party atomar einem `LobbyService`-Raum bei (nur Leader). Bei zu wenig freien Plätzen oder Fehlern werden bereits beigetretene Mitglieder zurückgerollt. | `partyId`: Party-ID<br>`actorId`: ausführender Leader<br>`lobby`: Lobby-Dienst<br>`roomId`: Zielraum-ID<br>`password`: optionales Raumpasswort | Statuscode | – |
| `MatchmakingQueue.Ticket enqueueForMatchmaking(String partyId, int actorId, MatchmakingQueue queue, Map<Integer, Glicko2Rating> ratings, String region, int pingMillis, long nowMillis)` | Reiht die gesamte Party als einzelnes, ungeteiltes Team-Ticket in die `MatchmakingQueue` ein (nur Leader). | `partyId`: Party-ID<br>`actorId`: ausführender Leader<br>`queue`: Ziel-Warteschlange<br>`ratings`: Glicko-2-Bewertungen je Spieler (fehlende Spieler erhalten `Glicko2Rating#initial()`)<br>`region`: Region<br>`pingMillis`: gemeinsamer Ping in ms<br>`nowMillis`: aktueller Zeitstempel in ms | eingereihtes `MatchmakingQueue.Ticket` oder `null` bei fehlender Berechtigung bzw. Ablehnung | – |
| `PartyService.PartyInfo party(String partyId)` | Momentaufnahme einer Party nach ID. | `partyId`: Party-ID | `PartyInfo` oder `null` | – |
| `PartyService.PartyInfo partyOf(int playerId)` | Momentaufnahme der Party eines Spielers. | `playerId`: Spieler-ID | `PartyInfo` oder `null` | – |
| `int partyCount()` | Anzahl aktuell aktiver Partys. | – | Party-Anzahl | – |

## `PartyService.PartyInfo`

```text
static final record PartyService.PartyInfo
```

Unveränderliche Momentaufnahme einer Party.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `partyId` | `String` | eindeutige Party-ID |
| `leaderId` | `int` | Spieler-ID des aktuellen Leaders |
| `members` | `List<Integer>` | Mitglieder in Beitrittsreihenfolge |
| `maxSize` | `int` | maximale Mitgliederzahl |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PartyInfo(String partyId, int leaderId, List<Integer> members, int maxSize)` | – | `partyId`<br>`leaderId`<br>`members`<br>`maxSize` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String partyId()` | – | – | – | – |
| `int leaderId()` | – | – | – | – |
| `List<Integer> members()` | – | – | – | – |
| `int maxSize()` | – | – | – | – |

## `PartyService.Result`

```text
static final enum PartyService.Result
```

Ergebnisstatus einer Party-Operation.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OK` | Erfolgreich ausgeführt. |
| `NOT_FOUND` | Party existiert nicht. |
| `ALREADY_IN_PARTY` | Spieler befindet sich bereits in einer Party. |
| `NOT_LEADER` | Nur der Party-Leader darf diese Aktion ausführen. |
| `PARTY_FULL` | Maximale Gruppengröße erreicht. |
| `NOT_MEMBER` | Spieler ist kein Mitglied dieser Party. |
| `NOT_INVITED` | Keine gültige Einladung vorhanden. |
| `INVALID_ARGUMENT` | Ungültige Parameter. |
| `LOBBY_FAILED` | Gemeinsamer Lobby-Beitritt fehlgeschlagen (z. B. zu wenig freie Plätze). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PartyService.Result[] values()` | – | – | – | – |
| `static PartyService.Result valueOf(String name)` | – | `name` | – | – |

## `PresenceService`

```text
final class PresenceService
```

Freundesliste und Präsenzdienst (`#5068`): verwaltet gegenseitige Freundschaften über Einladungen (Anfrage, Annahme, Ablehnung, Entfernen), Online-Status, aktuelle Spielaktivität, Lobby-Einladungen sowie unmittelbare Push-Benachrichtigungen an alle verbundenen Freunde. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PresenceService()` | Erzeugt einen neuen Präsenzdienst. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean sendFriendRequest(int fromPlayerId, int toPlayerId)` | Sendet eine Freundschaftsanfrage von `fromPlayerId` an `toPlayerId`. | `fromPlayerId`: Absender<br>`toPlayerId`: Empfänger | `true`, wenn die Anfrage neu hinterlegt wurde; `false` bei Selbst-Anfrage, bestehender Freundschaft oder bereits offener Anfrage | – |
| `boolean acceptFriendRequest(int playerId, int requesterId)` | Nimmt eine offene Freundschaftsanfrage an und stellt eine beidseitige Freundschaft her. | `playerId`: annehmender Spieler<br>`requesterId`: ursprünglicher Absender der Anfrage | `true`, wenn eine offene Anfrage angenommen wurde | – |
| `boolean declineFriendRequest(int playerId, int requesterId)` | Lehnt eine offene Freundschaftsanfrage ab. | `playerId`: ablehnender Spieler<br>`requesterId`: Absender der Anfrage | `true`, wenn die Anfrage entfernt wurde | – |
| `boolean removeFriend(int playerA, int playerB)` | Beendet eine bestehende Freundschaft beidseitig. | `playerA`: erster Spieler<br>`playerB`: zweiter Spieler | `true`, wenn eine Freundschaft bestand und entfernt wurde | – |
| `boolean areFriends(int playerA, int playerB)` | Prüft, ob zwei Spieler befreundet sind. | `playerA`: erster Spieler<br>`playerB`: zweiter Spieler | `true` bei bestehender Freundschaft | – |
| `Set<Integer> friendsOf(int playerId)` | Unveränderliche Sicht auf die Freunde eines Spielers. | `playerId`: Spieler-ID | Menge der Freundes-IDs | – |
| `Set<Integer> pendingRequestsFor(int playerId)` | Unveränderliche Sicht auf offene eingehende Freundschaftsanfragen eines Spielers. | `playerId`: Spieler-ID | Menge anfragender Spieler-IDs | – |
| `void subscribePresence(int playerId, PresenceService.PresenceListener listener)` | Registriert einen Empfänger für Präsenzänderungen aller Freunde eines Spielers. | `playerId`: Spieler-ID<br>`listener`: Listener | – | – |
| `void unsubscribePresence(int playerId)` | Meldet den Präsenz-Listener eines Spielers ab. | `playerId`: Spieler-ID | – | – |
| `void subscribeInvites(int playerId, PresenceService.InviteListener listener)` | Registriert einen Empfänger für Lobby-Einladungen eines Spielers. | `playerId`: Spieler-ID<br>`listener`: Listener | – | – |
| `PresenceService.Presence updatePresence(int playerId, PresenceService.Status status, String activity, String lobbyId, long nowMillis)` | Aktualisiert Präsenzstatus, Aktivität und Lobby eines Spielers und benachrichtigt unmittelbar alle abonnierten Freunde. | `playerId`: Spieler-ID<br>`status`: neuer Status<br>`activity`: Aktivitätsbeschreibung (darf leer sein)<br>`lobbyId`: Lobby-ID (darf leer sein)<br>`nowMillis`: Zeitstempel in ms | neuer Präsenzeintrag | – |
| `PresenceService.Presence presenceOf(int playerId)` | Aktuelle Präsenz eines Spielers (standardmäßig `Status#OFFLINE`). | `playerId`: Spieler-ID | Präsenz | – |
| `PresenceService.LobbyInvite sendLobbyInvite(int fromPlayerId, int toPlayerId, String lobbyId, long nowMillis)` | Sendet eine Lobby-Einladung an einen befreundeten Spieler. | `fromPlayerId`: einladender Spieler<br>`toPlayerId`: eingeladener Freund<br>`lobbyId`: Ziel-Lobby-ID<br>`nowMillis`: Zeitstempel in ms | gesendete `LobbyInvite` oder `null`, wenn die Spieler nicht befreundet sind | `IllegalArgumentException`: bei leerer Lobby-ID |

## `PresenceService.InviteListener`

```text
static interface PresenceService.InviteListener
```

Empfänger für eingehende Lobby-Einladungen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onLobbyInvite(PresenceService.LobbyInvite invite)` | Wird ausgelöst, wenn ein Freund eine Lobby-Einladung sendet. | `invite`: Einladungsdaten | – | – |

## `PresenceService.LobbyInvite`

```text
static final record PresenceService.LobbyInvite
```

Einladung eines Freundes in eine Lobby.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `inviteId` | `String` | eindeutige Einladungs-ID |
| `fromPlayerId` | `int` | einladender Spieler |
| `toPlayerId` | `int` | eingeladener Freund |
| `lobbyId` | `String` | Ziel-Lobby-ID |
| `sentAtMillis` | `long` | Versandzeitpunkt in ms |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LobbyInvite(String inviteId, int fromPlayerId, int toPlayerId, String lobbyId, long sentAtMillis)` | Validiert Nicht-Null der Zeichenketten. | `inviteId`<br>`fromPlayerId`<br>`toPlayerId`<br>`lobbyId`<br>`sentAtMillis` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String inviteId()` | – | – | – | – |
| `int fromPlayerId()` | – | – | – | – |
| `int toPlayerId()` | – | – | – | – |
| `String lobbyId()` | – | – | – | – |
| `long sentAtMillis()` | – | – | – | – |

## `PresenceService.Presence`

```text
static final record PresenceService.Presence
```

Unveränderlicher Präsenzeintrag eines Spielers.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `playerId` | `int` | Spieler-ID |
| `status` | `PresenceService.Status` | aktueller Online-Status |
| `activity` | `String` | frei formulierte Aktivitätsbeschreibung (z. B. Kapitel oder Modus) |
| `lobbyId` | `String` | optionale Lobby-ID (leer, falls nicht in einer Lobby) |
| `updatedAtMillis` | `long` | Zeitstempel der letzten Änderung in ms |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Presence(int playerId, PresenceService.Status status, String activity, String lobbyId, long updatedAtMillis)` | Validiert Nicht-Null der Felder. | `playerId`<br>`status`<br>`activity`<br>`lobbyId`<br>`updatedAtMillis` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int playerId()` | – | – | – | – |
| `PresenceService.Status status()` | – | – | – | – |
| `String activity()` | – | – | – | – |
| `String lobbyId()` | – | – | – | – |
| `long updatedAtMillis()` | – | – | – | – |

## `PresenceService.PresenceListener`

```text
static interface PresenceService.PresenceListener
```

Empfänger für Präsenzänderungen befreundeter Spieler.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onPresenceChanged(int recipientPlayerId, PresenceService.Presence updated)` | Wird unmittelbar ausgelöst, sobald ein Freund seinen Status oder seine Aktivität ändert. | `recipientPlayerId`: benachrichtigter Freund<br>`updated`: neuer Präsenzstatus des geänderten Spielers | – | – |

## `PresenceService.Status`

```text
static final enum PresenceService.Status
```

Präsenzstatus eines Spielers.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OFFLINE` | Nicht verbunden. |
| `ONLINE` | Online im Hauptmenü. |
| `AWAY` | Abwesend / inaktiv. |
| `IN_LOBBY` | Befindet sich in einer Multiplayer-Lobby. |
| `IN_GAME` | Befindet sich in einer laufenden Partie. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PresenceService.Status[] values()` | – | – | – | – |
| `static PresenceService.Status valueOf(String name)` | – | `name` | – | – |

## `ReconnectService`

```text
final class ReconnectService
```

Wiederverbindung mit Sitzungs-Token und Zustandsnachholung (`#5072`): stellt verbundenen Clients ein kryptografisch zufälliges Sitzungs-Token aus, hält während einer Trennung den letzten autoritativen Vollsnapshot sowie alle nachfolgenden Ereignisse bereit und liefert bei Wiederverbindung ein kompaktes `SyncBundle`, mit dem sich der Client rasch vollständig synchronisiert. `SyncBundle#encode()` und `SyncBundle#decode(byte[])` erlauben die direkte Übertragung über `MessageFragmenter` und beliebige `DatagramLink`-Verbindungen. Nicht thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BUNDLE_MAGIC` | `int` | `1263686466` | Binärmagie für serialisierte `SyncBundle`-Pakete (`"KRSB"`). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReconnectService()` | Erzeugt einen Wiederverbindungsdienst mit Standardkonfiguration. | – | – |
| `ReconnectService(ReconnectService.Config config, SecureRandom random)` | Erzeugt einen Wiederverbindungsdienst mit eigener Konfiguration und Zufallsquelle. | `config`: Konfiguration<br>`random`: Zufallsquelle für Sitzungs-Tokens | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ReconnectService.SessionToken registerClient(int clientId, long nowMillis)` | Registriert einen verbundenen Client und stellt ein neues 128-Bit-Sitzungs-Token aus. | `clientId`: Client-ID<br>`nowMillis`: aktueller Zeitpunkt in ms | ausgestelltes `SessionToken` | – |
| `void markDisconnected(int clientId, long lastEventSequence, long nowMillis)` | Markiert einen Client als getrennt und merkt sich Trennzeitpunkt sowie letzte bestätigte Ereignis-Sequenz. | `clientId`: Client-ID<br>`lastEventSequence`: letzte vom Client verarbeitete Ereignis-Sequenznummer<br>`nowMillis`: Zeitpunkt der Trennung in ms | – | – |
| `long recordEvent(long tick, byte[] payload)` | Zeichnet ein autoritatives Server-Ereignis auf und vergibt eine fortlaufende Sequenznummer. | `tick`: Simulations-Tick<br>`payload`: Ereignis-Nutzdaten | vergebene Sequenznummer | – |
| `void recordFullSnapshot(long tick, byte[] snapshotBytes, long upToEventSequence)` | Hinterlegt einen aktuellen vollständigen Server-Snapshot samt zugehöriger Ereignis-Sequenznummer. | `tick`: Simulations-Tick des Snapshots<br>`snapshotBytes`: serialisierter Vollsnapshot<br>`upToEventSequence`: höchste im Vollsnapshot bereits enthaltene Ereignis-Sequenznummer | – | – |
| `ReconnectService.ReconnectResult reconnect(int clientId, String token, long nowMillis)` | Prüft ein Wiederverbindungs-Token und erstellt bei Erfolg das vollständige `SyncBundle` aus Vollsnapshot plus allen seit dem Snapshot angefallenen Ereignissen. | `clientId`: Client-ID<br>`token`: vorgelegtes Sitzungs-Token<br>`nowMillis`: aktueller Zeitpunkt in ms | Wiederverbindungsergebnis | – |
| `int bufferedEventCount()` | Aktuelle Anzahl gepufferter Ereignisse. | – | Ereigniszahl | – |
| `ReconnectService.Config config()` | Aktive Konfiguration. | – | Konfiguration | – |

## `ReconnectService.Config`

```text
static final record ReconnectService.Config
```

Konfiguration des Wiederverbindungsdienstes.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `sessionGraceMillis` | `long` | Zeitfenster nach Trennung, in dem das Token gültig bleibt (Standard 60 s) |
| `maxBufferedEvents` | `int` | maximale Anzahl gepufferter Ereignisse zur Nachholung (`>= 1`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Config(long sessionGraceMillis, int maxBufferedEvents)` | Validiert die Konfigurationswerte. | `sessionGraceMillis`<br>`maxBufferedEvents` | `IllegalArgumentException`: bei nicht positiven Werten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ReconnectService.Config defaults()` | Standardkonfiguration: 60 s Wiederverbindungsfenster, 10 000 gepufferte Ereignisse. | – | Standardkonfiguration | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long sessionGraceMillis()` | – | – | – | – |
| `int maxBufferedEvents()` | – | – | – | – |

## `ReconnectService.GameEvent`

```text
static final record ReconnectService.GameEvent
```

Autoritative Spielereignis-Nachricht mit streng monotoner Sequenznummer.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `sequence` | `long` | fortlaufende Ereignis-Sequenznummer (`>= 1`) |
| `tick` | `long` | zugehöriger Simulations-Tick |
| `payload` | `byte[]` | Nutzdaten des Ereignisses |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GameEvent(long sequence, long tick, byte[] payload)` | Erstellt eine defensive Kopie der Nutzdaten. | `sequence`<br>`tick`<br>`payload` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long sequence()` | – | – | – | – |
| `long tick()` | – | – | – | – |
| `byte[] payload()` | – | – | – | – |

## `ReconnectService.ReconnectResult`

```text
static final record ReconnectService.ReconnectResult
```

Rückgabewert einer Wiederverbindungsanfrage.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `status` | `ReconnectService.ReconnectStatus` | Ergebnisstatus |
| `bundle` | `ReconnectService.SyncBundle` | Nachholpaket oder `null` bei Ablehnung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReconnectResult(ReconnectService.ReconnectStatus status, ReconnectService.SyncBundle bundle)` | – | `status`<br>`bundle` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `ReconnectService.ReconnectStatus status()` | – | – | – | – |
| `ReconnectService.SyncBundle bundle()` | – | – | – | – |

## `ReconnectService.ReconnectStatus`

```text
static final enum ReconnectService.ReconnectStatus
```

Ergebnisstatus eines Wiederverbindungsversuchs.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ACCEPTED` | Token gültig innerhalb des Fensters; `SyncBundle` bereitgestellt. |
| `INVALID_TOKEN` | Unbekannter Client oder ungültiges Sitzungs-Token. |
| `SESSION_EXPIRED` | Wiederverbindungsfenster abgelaufen. |
| `NO_SNAPSHOT` | Noch kein Vollsnapshot auf dem Server vorhanden. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ReconnectService.ReconnectStatus[] values()` | – | – | – | – |
| `static ReconnectService.ReconnectStatus valueOf(String name)` | – | `name` | – | – |

## `ReconnectService.SessionToken`

```text
static final record ReconnectService.SessionToken
```

Ausgestelltes Sitzungs-Token eines Clients.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `clientId` | `int` | Client-ID |
| `token` | `String` | 128-Bit-Hex-Token |
| `issuedAtMillis` | `long` | Ausstellungszeitpunkt in ms |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SessionToken(int clientId, String token, long issuedAtMillis)` | – | `clientId`<br>`token`<br>`issuedAtMillis` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int clientId()` | – | – | – | – |
| `String token()` | – | – | – | – |
| `long issuedAtMillis()` | – | – | – | – |

## `ReconnectService.SyncBundle`

```text
static final record ReconnectService.SyncBundle
```

Nachholpaket aus vollständigem Server-Snapshot und allen danach aufgetretenen Ereignissen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `snapshotTick` | `long` | Tick des Vollsnapshots |
| `snapshotEventSequence` | `long` | höchste im Vollsnapshot enthaltene Ereignis-Sequenznummer |
| `fullSnapshot` | `byte[]` | serialisierter Vollsnapshot |
| `missedEvents` | `List<ReconnectService.GameEvent>` | chronologische Liste aller Ereignisse nach dem Vollsnapshot |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SyncBundle(long snapshotTick, long snapshotEventSequence, byte[] fullSnapshot, List<ReconnectService.GameEvent> missedEvents)` | Erstellt defensive Kopien von Snapshot-Bytes und Ereignisliste. | `snapshotTick`<br>`snapshotEventSequence`<br>`fullSnapshot`<br>`missedEvents` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] encode()` | Kodiert das Nachholpaket in ein kompaktes Binärformat zur Übertragung über `MessageFragmenter`. | – | Binärdaten | – |
| `static ReconnectService.SyncBundle decode(byte[] data)` | Dekodiert ein mit `encode()` erzeugtes Nachholpaket. | `data`: Binärdaten | rekonstruiertes `SyncBundle` | `IllegalArgumentException`: bei ungültiger Magie oder beschädigten Längen |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long snapshotTick()` | – | – | – | – |
| `long snapshotEventSequence()` | – | – | – | – |
| `byte[] fullSnapshot()` | – | – | – | – |
| `List<ReconnectService.GameEvent> missedEvents()` | – | – | – | – |

## `RelayTransport`

```text
final class RelayTransport implements DatagramLink
```

Relay-Fallback (`#5042`) als `DatagramLink`: leitet den Verkehr zweier Clients über einen TURN-artigen `Server`, wenn Hole-Punching (`NatPuncher`) scheitert, und ist für die Spiellogik transparent, weil der Link unverändert unter `KagTransport`, `MessageFragmenter` oder `ConnectionLifecycle` liegt. Pfadwahl (`Path`): Solange der Puncher arbeitet (`PUNCHING`), laufen Nutzdaten bereits über den Relay – die Sitzung wartet also nie auf das Punching. Gelingt es, wechselt der Link auf `DIRECT` (Nutzdaten direkt, Pings alle `Config#pingIntervalMillis()`); scheitert es (z. B. symmetrisches NAT), bleibt es beim Relay (`RELAYED`), ohne dass eine Nachricht verloren geht oder die Sitzung abbricht. Im Zustand `DIRECT` wird der Pfad überwacht: kommt länger als `Config#directTimeoutMillis()` nichts direkt an (NAT-Rebinding, Pfadausfall), schaltet der Link automatisch auf `RELAYED` um; ein darüberliegender zuverlässiger Transport wiederholt die dabei verlorenen Pakete. Der Wechsel ist einseitig und endgültig. Wire-Format: `RELAY_REGISTER = E8 · u64 Sitzung · u32 Client` (alle `Config#registerIntervalMillis()` wiederholt, hält das NAT-Loch zum Relay offen), `RELAY_DATA = E7 · u64 Sitzung · u32 Absender · Nutzdaten`, `DIRECT_DATA = D1 · Nutzdaten`, `DIRECT_PING = D2`. Der Relay sieht Nutzdaten im Klartext; Verschlüsselung gehört in die darüberliegende Schicht (`PacketCrypto`). Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RelayTransport(PacketSocket socket, NatPuncher puncher, InetSocketAddress relay, long sessionId, int clientId, RelayTransport.Config config, RelayTransport.PathListener listener)` | Erzeugt den Link. | `socket`: Socket des Clients (derselbe wie beim Puncher)<br>`puncher`: Puncher oder `null` für reinen Relay-Betrieb<br>`relay`: Adresse des Relay-Servers<br>`sessionId`: Sitzungs-ID (beide Clients gleich)<br>`clientId`: eigene Client-ID (innerhalb der Sitzung eindeutig)<br>`config`: Zeitkonfiguration<br>`listener`: Empfänger der Pfadwechsel oder `null` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `RelayTransport.Path path()` | Aktueller Pfad. | – | Pfad | – |
| `void send(byte[] data, int length, long nowMillis)` | – | `data`<br>`length`<br>`nowMillis` | – | – |
| `int receive(byte[] dst, long nowMillis)` | – | `dst`<br>`nowMillis` | – | – |
| `void update(long nowMillis)` | Liest den Socket, treibt den Puncher an, aktualisiert Registrierung, Pings und Pfad. Wird von `send` und `receive` automatisch gerufen, kann aber auch allein zyklisch laufen. | `nowMillis`: aktuelle Zeit | – | – |
| `void close()` | – | – | – | – |
| `long directSent()` | Nutzdatenpakete, die direkt gesendet wurden. | – | Anzahl | – |
| `long relaySent()` | Nutzdatenpakete, die über den Relay gesendet wurden. | – | Anzahl | – |
| `long directReceived()` | Direkt empfangene Nutzdatenpakete. | – | Anzahl | – |
| `long relayReceived()` | Über den Relay empfangene Nutzdatenpakete. | – | Anzahl | – |
| `long fallbacks()` | Zahl der Umschaltungen von `DIRECT` auf `RELAYED` wegen Pfadausfalls. | – | Anzahl | – |

## `RelayTransport.Config`

```text
static final record RelayTransport.Config
```

Zeitkonfiguration.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `registerIntervalMillis` | `long` | Abstand der Relay-Registrierung |
| `pingIntervalMillis` | `long` | Abstand der direkten Pings |
| `directTimeoutMillis` | `long` | Stille auf dem direkten Pfad bis zum Umschalten auf den Relay |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Config(long registerIntervalMillis, long pingIntervalMillis, long directTimeoutMillis)` | Validiert die Konfiguration. | `registerIntervalMillis`<br>`pingIntervalMillis`<br>`directTimeoutMillis` | `IllegalArgumentException`: bei nicht positiven Zeiten oder Timeout ≤ Ping-Intervall |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RelayTransport.Config defaults()` | Standard: Registrierung alle 500 ms, Ping alle 250 ms, Umschalten nach 1,5 s Stille. | – | Konfiguration | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long registerIntervalMillis()` | – | – | – | – |
| `long pingIntervalMillis()` | – | – | – | – |
| `long directTimeoutMillis()` | – | – | – | – |

## `RelayTransport.Path`

```text
static final enum RelayTransport.Path
```

Aktueller Datenpfad.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PUNCHING` | Punching läuft, Nutzdaten gehen über den Relay. |
| `DIRECT` | Direkte Verbindung zur Gegenstelle. |
| `RELAYED` | Dauerhaft über den Relay. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RelayTransport.Path[] values()` | – | – | – | – |
| `static RelayTransport.Path valueOf(String name)` | – | `name` | – | – |

## `RelayTransport.PathListener`

```text
static interface RelayTransport.PathListener
```

Empfänger von Pfadwechseln.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onPathChanged(RelayTransport.Path from, RelayTransport.Path to)` | Wird bei jedem Pfadwechsel gerufen. | `from`: alter Pfad<br>`to`: neuer Pfad | – | – |

## `RelayTransport.Server`

```text
static final class RelayTransport.Server
```

TURN-artiger Relay-Server: ordnet je Sitzung bis zu zwei registrierten Clients ihre zuletzt beobachtete Adresse zu und leitet `RELAY_DATA` an den jeweils anderen weiter.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Server(PacketSocket socket)` | Erzeugt den Server. | `socket`: öffentlicher Socket | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void pump()` | Verarbeitet alle anliegenden Pakete. | – | – | – |
| `long forwarded()` | Zahl weitergeleiteter Datenpakete. | – | Anzahl | – |
| `long dropped()` | Zahl verworfener Pakete (unbekannter Absender, zu kurz, dritter Client). | – | Anzahl | – |
| `int sessions()` | Zahl aktiver Sitzungen. | – | Anzahl | – |

## `RollbackSession`

```text
final class RollbackSession
```

GGPO-artige Rollback-Netcode-Session für zwei Peers (`#5025`). Jeder Peer simuliert sofort mit seinem lokalen Input (verzögert um `Config#inputDelay()` Ticks) und einer Vorhersage des Remote-Inputs (letzter bestätigter Wert). Treffen Remote-Inputs ein, die von der Vorhersage abweichen, lädt die Session den Zustand des ersten falschen Ticks aus dem `RollbackStateRing` und resimuliert bis zum aktuellen Tick. Die Zahl vorhergesagter Ticks ist auf `Config#maxPredictionTicks()` begrenzt; ist das Fenster erschöpft, pausiert der Peer (`advanceFrame(int, long)` liefert `false`). Dadurch wird pro Frame nie mehr als `maxPredictionTicks` resimuliert. Inputs laufen redundant über `KagTransport.Channel#UNRELIABLE` (alle noch nicht bestätigten lokalen Inputs in jeder Nachricht, plus Bestätigung der empfangenen Remote-Inputs). Für jeden endgültigen Zustand (alle Inputs davor bestätigt) wird ein XXH3-64-Hash des serialisierten Zustands gebildet und mit dem Hash der Gegenstelle verglichen (`desyncDetected()`). Einschränkungen: genau zwei Spieler, keine Zeitsynchronisation über Frame-Vorsprung (beide Peers müssen mit gleicher Tickrate laufen), Inputs sind 32-Bit-Wörter.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `INPUT_WINDOW` | `int` | `256` | Größe der Input-/Hash-Ringe in Ticks. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RollbackSession(RollbackSession.Game game, KagTransport transport, int localPlayer, RollbackSession.Config config)` | Erzeugt eine Session. | `game`: deterministische Simulation<br>`transport`: Transport zur Gegenstelle<br>`localPlayer`: lokaler Spielerindex (0 oder 1)<br>`config`: Konfiguration | `IllegalArgumentException`: bei ungültigem Spielerindex |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setChecksumListener(RollbackSession.ChecksumListener listener)` | Setzt den Empfänger endgültiger Zustands-Hashes. | `listener`: Empfänger oder `null` | – | – |
| `boolean advanceFrame(int localInput, long nowMillis)` | Führt einen Frame aus: Netzwerk empfangen, ggf. Rollback + Resimulation, einen Tick mit dem lokalen Input simulieren (falls das Vorhersagefenster es erlaubt), Inputs senden. | `localInput`: lokaler Input dieses Frames (wirkt in Tick `currentTick + inputDelay`)<br>`nowMillis`: aktuelle Zeit in Millisekunden | `true`, wenn ein neuer Tick simuliert wurde; `false`, wenn der Peer warten musste | – |
| `long currentTick()` | Nächster zu simulierender Tick (= Anzahl simulierter Ticks). | – | Tick | – |
| `long remoteConfirmedTicks()` | Anzahl lückenlos bekannter Remote-Inputs (Ticks `< remoteConfirmedTicks()` sind bestätigt). | – | Anzahl | – |
| `long nextUnconfirmedState()` | Erster noch nicht endgültige Zustand. | – | Tick | – |
| `int lastFrameResimulatedTicks()` | Im letzten Frame resimulierte Ticks. | – | Anzahl | – |
| `int maxResimulatedTicks()` | Maximum der in einem Frame resimulierten Ticks. | – | Anzahl | – |
| `long totalRollbacks()` | Anzahl der Rollbacks. | – | Anzahl | – |
| `long totalResimulatedTicks()` | Summe aller resimulierten Ticks. | – | Anzahl | – |
| `long stalledFrames()` | Frames, in denen wegen erschöpften Vorhersagefensters nicht simuliert wurde. | – | Anzahl | – |
| `long checksumsCompared()` | Anzahl verglichener Zustands-Hashes mit der Gegenstelle. | – | Anzahl | – |
| `boolean desyncDetected()` | Ob ein abweichender Zustands-Hash erkannt wurde. | – | `true` bei Desync | – |
| `long desyncTick()` | Erster Tick mit abweichendem Hash. | – | Tick oder `-1` | – |
| `RollbackSession.Config config()` | Konfiguration. | – | Konfiguration | – |

## `RollbackSession.ChecksumListener`

```text
static interface RollbackSession.ChecksumListener
```

Empfänger endgültiger Zustands-Hashes.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onConfirmed(long tick, long hash)` | Wird für jeden endgültigen Zustand genau einmal in aufsteigender Tick-Reihenfolge aufgerufen. | `tick`: Tick des Zustands (Zustand vor der Simulation dieses Ticks)<br>`hash`: XXH3-64 des serialisierten Zustands | – | – |

## `RollbackSession.Config`

```text
static final record RollbackSession.Config
```

Session-Konfiguration.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `inputDelay` | `int` | Input-Verzögerung in Ticks `[0, 32]` |
| `maxPredictionTicks` | `int` | maximale Anzahl vorhergesagter Ticks `[1, 32]` |
| `maxStateBytes` | `int` | maximale Zustandsgröße in Bytes |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Config(int inputDelay, int maxPredictionTicks, int maxStateBytes)` | Validiert die Konfiguration. | `inputDelay`<br>`maxPredictionTicks`<br>`maxStateBytes` | `IllegalArgumentException`: bei ungültigen Werten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RollbackSession.Config defaults()` | Standard: 2 Ticks Input-Delay, 8 Ticks Vorhersage, 64 KiB Zustand. | – | Konfiguration | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int inputDelay()` | – | – | – | – |
| `int maxPredictionTicks()` | – | – | – | – |
| `int maxStateBytes()` | – | – | – | – |

## `RollbackSession.Game`

```text
static interface RollbackSession.Game
```

Vom Spiel bereitgestellte, deterministische Simulation.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void advance(long tick, int[] inputs)` | Simuliert einen Tick. | `tick`: Tick<br>`inputs`: Input je Spieler (Index 0 und 1; nur während des Aufrufs gültig) | – | – |
| `void saveState(ByteBuffer out)` | Serialisiert den Zustand ab der aktuellen Position (deterministisch, byte-identisch auf allen Peers). | `out`: Zielpuffer | – | – |
| `void loadState(ByteBuffer in)` | Stellt einen mit `saveState(ByteBuffer)` geschriebenen Zustand wieder her. | `in`: Quellpuffer | – | – |

## `ServerTimeSync`

```text
final class ServerTimeSync
```

Serverzeitabgleich gegen Uhrmanipulation (`#5842`). Der Server signiert (Ed25519) `"KAGTIME1" · u64 nonce · i64 serverMillis`; der Client prüft die Signatur gegen den fest eingebauten öffentlichen Schlüssel und verankert die Serverzeit an der monotonen Uhr (`System.nanoTime`), die sich über die Systemuhr nicht verstellen lässt. `trustedNowMillis()` ist damit unabhängig von der Wanduhr. Ereignisse mit Freischaltzeit werden ausschließlich gegen die vertrauenswürdige Zeit geprüft (`isUnlocked(long)`); ohne gültigen Abgleich bleibt alles gesperrt (fail closed). Manipulation erkennt `isSystemClockTampered()`: weicht die Wanduhr um mehr als die Toleranz von der vertrauenswürdigen Zeit ab, gilt sie als verstellt. Replay alter Antworten verhindert eine pro Anfrage frische Nonce (`newChallenge()`) sowie die Ablehnung rückwärts laufender Serverzeit. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ServerTimeSync(PublicKey serverKey, long toleranceMillis)` | Erzeugt einen Abgleich mit den echten Uhren. | `serverKey`: öffentlicher Ed25519-Schlüssel des Servers<br>`toleranceMillis`: erlaubte Abweichung der Wanduhr von der Serverzeit in Millisekunden | – |
| `ServerTimeSync(PublicKey serverKey, long toleranceMillis, LongSupplier monotonicNanos, LongSupplier wallClockMillis)` | Erzeugt einen Abgleich mit injizierbaren Uhren (Tests). | `serverKey`: öffentlicher Ed25519-Schlüssel des Servers<br>`toleranceMillis`: erlaubte Abweichung der Wanduhr von der Serverzeit in Millisekunden<br>`monotonicNanos`: monotone Uhr<br>`wallClockMillis`: Wanduhr (Systemzeit) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] sign(PrivateKey serverKey, long nonce, long serverMillis)` | Serverseitig: signiert einen Zeitstempel für eine Client-Nonce. | `serverKey`: privater Ed25519-Schlüssel<br>`nonce`: vom Client gesendete Nonce<br>`serverMillis`: Serverzeit in Millisekunden seit der Epoche | Antwort `u64 nonce · i64 serverMillis · signature` | `GeneralSecurityException`: bei Signaturfehlern |
| `long newChallenge()` | Beginnt einen Abgleich: erzeugt die Nonce, die der Server signieren muss. | – | frische Nonce | – |
| `boolean accept(byte[] response)` | Verarbeitet eine Serverantwort. | `response`: Antwort aus `sign` | `true`, wenn Signatur, Nonce und Zeitverlauf gültig waren und der Abgleich übernommen wurde | – |
| `boolean isSynced()` | Gibt an, ob ein gültiger Abgleich vorliegt. | – | `true` nach erfolgreichem `accept` | – |
| `long trustedNowMillis()` | Vertrauenswürdige Zeit: Server-Anker plus monoton verstrichene Zeit. | – | Millisekunden seit der Epoche | `IllegalStateException`: wenn noch kein Abgleich erfolgte |
| `boolean isUnlocked(long unlockAtMillis)` | Prüft die Freischaltung eines zukünftigen Ereignisses ausschließlich gegen die vertrauenswürdige Zeit. | `unlockAtMillis`: Freischaltzeit in Serverzeit | `true` nur bei gültigem Abgleich und erreichter Freischaltzeit | – |
| `long systemClockSkewMillis()` | Abweichung der Systemuhr von der vertrauenswürdigen Zeit. | – | `Wanduhr - vertrauenswürdige Zeit` in Millisekunden | – |
| `boolean isSystemClockTampered()` | Erkennt eine verstellte Systemuhr. | – | `true`, wenn die Wanduhr mehr als die Toleranz von der Serverzeit abweicht | – |

## `SimulatedNetworkLink`

```text
final class SimulatedNetworkLink implements DatagramLink
```

Dekorator für `DatagramLink` (`#5022`): simuliert auf der Sendeseite deterministisch geseedeten Paketverlust, feste Latenz und gleichverteilten Jitter (dadurch auch Umordnung). Zurückgehaltene Pakete werden bei jedem `send`/`receive`-Aufruf (oder `pump(long)`) an den inneren Link weitergegeben, sobald ihre Zustellzeit erreicht ist. Zeit ist die vom Aufrufer übergebene (virtuelle) Millisekundenzeit.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SimulatedNetworkLink(DatagramLink inner, long seed, double lossRate, long latencyMillis, long jitterMillis)` | Erzeugt den Simulator. | `inner`: innerer Link<br>`seed`: Seed des Verlust-/Jitter-Zufalls<br>`lossRate`: Verlustwahrscheinlichkeit `[0, 1)`<br>`latencyMillis`: feste Einweg-Latenz<br>`jitterMillis`: zusätzliche gleichverteilte Verzögerung `[0, jitter]` | `IllegalArgumentException`: bei ungültigen Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void send(byte[] data, int length, long nowMillis)` | – | `data`<br>`length`<br>`nowMillis` | – | – |
| `int receive(byte[] dst, long nowMillis)` | – | `dst`<br>`nowMillis` | – | – |
| `void pump(long nowMillis)` | Gibt alle fälligen Pakete an den inneren Link weiter. | `nowMillis`: aktuelle Zeit | – | – |
| `long sentPackets()` | Anzahl der zum Senden übergebenen Pakete. | – | Anzahl | – |
| `long droppedPackets()` | Anzahl verworfener Pakete. | – | Anzahl | – |
| `int inFlight()` | Anzahl noch zurückgehaltener Pakete. | – | Anzahl | – |
| `void close()` | – | – | – | – |

## `SpectatorBroadcaster`

```text
final class SpectatorBroadcaster
```

Verzögerter Spectator-Broadcaster (`#5063`): puffert bestätigte Eingaben eines Matches über ein konfigurierbares Verzögerungsfenster, serialisiert jeden auszuliefernden Tick genau einmal in einen wiederverwendbaren Puffer und verteilt ihn mit minimalem CPU-Overhead an alle angeschlossenen Zuschauer. Auf Zuschauerseite rekonstruiert `SpectatorReceiver` die bestätigten Eingaben strikt sequenziell zur deterministischen lokalen Simulation ohne Rollbacks. Nicht thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PACKET_MAGIC` | `int` | `1263751252` | Paket-Magie eines Spectator-Tick-Pakets (`"KSPT"`). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SpectatorBroadcaster(int playerCount, int delayTicks)` | Erzeugt einen Spectator-Broadcaster. | `playerCount`: Anzahl Spieler im Match (`>= 1`)<br>`delayTicks`: Verzögerung der Auslieferung in Ticks (`>= 0`) | `IllegalArgumentException`: bei ungültigen Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addSpectator(int spectatorId, SpectatorBroadcaster.PacketSink sink)` | Registriert einen Zuschauer. | `spectatorId`: eindeutige Zuschauer-ID<br>`sink`: Ausgabesenke | – | – |
| `boolean removeSpectator(int spectatorId)` | Entfernt einen Zuschauer. | `spectatorId`: Zuschauer-ID | `true`, wenn ein Zuschauer entfernt wurde | – |
| `boolean publishConfirmedTick(long tick, int[] inputs)` | Nimmt bestätigte Eingaben eines Ticks entgegen und sendet den um `delayTicks` verzögerten Tick an alle Zuschauer (einmalige Serialisierung für alle Empfänger). | `tick`: fortlaufender Simulations-Tick<br>`inputs`: bestätigte Eingaben der Länge `playerCount` | `true`, wenn ein verzögerter Tick ausgestrahlt wurde | – |
| `int flushRemaining()` | Liefert am Spielende alle noch im Verzögerungspuffer wartenden Ticks in Reihenfolge aus. | – | Anzahl nachträglich ausgelieferter Ticks | – |
| `int spectatorCount()` | Aktuelle Anzahl registrierter Zuschauer. | – | Zuschauerzahl | – |
| `int delayTicks()` | Konfigurierte Verzögerung in Ticks. | – | Verzögerung | – |
| `long packetsSent()` | Gesamtzahl an Zuschauer versendeter Pakete. | – | Paketzähler | – |
| `long bytesSent()` | Gesamtzahl an Zuschauer versendeter Bytes. | – | Bytezähler | – |
| `static int packetBytes(int playerCount)` | Größe eines serialisierten Spectator-Pakets für `playerCount` Spieler. | `playerCount`: Spieleranzahl | Größe in Bytes | – |

## `SpectatorBroadcaster.PacketSink`

```text
static interface SpectatorBroadcaster.PacketSink
```

Ausgabesenke für vorserialisierte Spectator-Pakete.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void send(byte[] data, int length)` | Nimmt ein fertiges Paket entgegen. Der übergebene Puffer darf nur während des Aufrufs gelesen werden. | `data`: Paketdaten<br>`length`: gültige Nutzlänge in Bytes | – | – |

## `SpectatorBroadcaster.SpectatorReceiver`

```text
static final class SpectatorBroadcaster.SpectatorReceiver
```

Zuschauerseitiger Empfänger: dekodiert eintreffende Pakete, ordnet sie nach Tick-Nummer und liefert bestätigte Eingaben ohne Rollback streng in aufsteigender Reihenfolge aus.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SpectatorReceiver(int expectedPlayers)` | Erzeugt einen Empfänger für eine feste Spielerzahl. | `expectedPlayers`: Anzahl Spieler im Match (`>= 1`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void receivePacket(byte[] data, int length)` | Verarbeitet ein vom `SpectatorBroadcaster` gesendetes Binärpaket. | `data`: Paketdaten<br>`length`: gültige Länge in Bytes | – | `IllegalArgumentException`: bei ungültiger Magie, Länge oder Spielerzahl |
| `SpectatorBroadcaster.TickFrame pollNextTick()` | Liefert den nächsten lückenlosen bestätigten Tick oder `null`, falls noch nicht eingetroffen. | – | nächster `TickFrame` oder `null` | – |
| `long nextExpectedTick()` | Nächster erwarteter Simulations-Tick. | – | Tick | – |
| `long packetsReceived()` | Anzahl bisher empfangener Pakete. | – | Paketzähler | – |
| `long duplicatesIgnored()` | Anzahl ignorierter Duplikate oder veralteter Pakete. | – | Duplikatzähler | – |
| `long ticksDelivered()` | Anzahl ausgelieferter bestätigter Ticks. | – | Tickzähler | – |
| `long rollbackCount()` | Anzahl aufgetretener Rollbacks (stets 0, da Zuschauer ausschließlich bestätigte Eingaben abspielen). | – | stets `0` | – |

## `SpectatorBroadcaster.TickFrame`

```text
static final record SpectatorBroadcaster.TickFrame
```

Bestätigter Eingabesatz eines einzelnen Ticks.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tick` | `long` | Simulations-Tick |
| `inputs` | `int[]` | bestätigte Eingaben aller Spieler |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TickFrame(long tick, int[] inputs)` | Erstellt eine defensive Kopie der Eingaben. | `tick`<br>`inputs` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long tick()` | – | – | – | – |
| `int[] inputs()` | – | – | – | – |

## `TelemetryTransport`

```text
final class TelemetryTransport
```

Gesicherter Telemetrietransport (`#5834`): überträgt Ereignisbündel GZIP-komprimiert per HTTPS ausschließlich über TLS 1.3 an einen konfigurierbaren (auch selbst gehosteten) Endpunkt. Der Client lässt nur das Protokoll `TLSv1.3` zu; ein Server, der nur TLS 1.2 anbietet, scheitert im Handshake. Zertifikatskette, Gültigkeitszeitraum und Hostname werden immer geprüft (HTTPS-Endpoint-Identification); ungültige Zertifikate führen zu einer `IOException`, es wird nie ein Byte Nutzdaten gesendet. Selbst gehostete Endpunkte mit eigener CA werden über einen expliziten Vertrauensspeicher (`KeyStore`) angebunden – eine „alles vertrauen“-Option gibt es bewusst nicht. Zusammen mit `DurableEventQueue` nutzbar über `batchSender()`. Thread-sicher (der `HttpClient` ist es).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `REQUIRED_PROTOCOL` | `String` | `"TLSv1.3"` | Einziges zugelassenes TLS-Protokoll. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TelemetryTransport(URI endpoint, Duration timeout)` | Erzeugt einen Transport mit dem Standard-Vertrauensspeicher der JVM. | `endpoint`: Endpunkt (nur `https`)<br>`timeout`: Zeitlimit für Verbindungsaufbau und Antwort | – |
| `TelemetryTransport(URI endpoint, Duration timeout, KeyStore trustStore)` | Erzeugt einen Transport mit eigenem Vertrauensspeicher (selbst gehosteter Endpunkt). | `endpoint`: Endpunkt (nur `https`)<br>`timeout`: Zeitlimit für Verbindungsaufbau und Antwort<br>`trustStore`: Vertrauensspeicher mit der CA/dem Zertifikat des Endpunkts; `null` = JVM-Standard | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `URI endpoint()` | Endpunkt dieses Transports. | – | Ziel-URI | – |
| `static byte[] compress(byte[] bundle)` | Komprimiert ein Ereignisbündel mit GZIP. | `bundle`: unkomprimierte Nutzdaten | GZIP-Bytes | `IOException`: bei Kompressionsfehlern |
| `void send(byte[] bundle)` | Sendet ein Ereignisbündel komprimiert per HTTPS-POST (`Content-Encoding: gzip`). | `bundle`: unkomprimierte Nutzdaten | – | `IOException`: wenn der Handshake scheitert (TLS &lt; 1.3, ungültiges Zertifikat, falscher Hostname), der Endpunkt nicht erreichbar ist oder nicht mit 2xx antwortet |
| `DurableEventQueue.BatchSender batchSender()` | Adapter für `DurableEventQueue`: ein Stapel wird als Bündel `u32 count · (u64 sequence · u32 length · payload)*` gesendet. | – | Versand-SPI der Ereigniswarteschlange | – |

## `TimeSyncNegotiator`

```text
final class TimeSyncNegotiator
```

Frame-Advantage-Ausgleich für Rollback-Netcode (`#5062`): berechnet aus den gleitenden Fenstern des lokalen und entfernten Frame-Vorsprungs die Frame-Advantage-Differenz und verlangsamt den vorauseilenden Peer minimal, um einseitige Rollbacks zu vermeiden. Beide Peers melden sich gegenseitig ihren lokalen Vorsprung (`localTick - lastRemoteTick`). Ist `(avgLocal - avgRemote) / 2` positiv, läuft der lokale Peer voraus und streckt seine Frame-Dauer leicht (bis `Config#maxSlowdownRatio()`) bzw. legt ab `Config#stallThresholdTicks()` einen Ausgleichs-Stall ein. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TimeSyncNegotiator()` | Erzeugt einen Ausgleichsregler mit Standardkonfiguration. | – | – |
| `TimeSyncNegotiator(TimeSyncNegotiator.Config config)` | Erzeugt einen Ausgleichsregler mit gegebener Konfiguration. | `config`: Konfiguration | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void recordObservation(long localTick, long lastReceivedRemoteTick, double reportedRemoteAdvantage)` | Zeichnet eine neue Beobachtung von lokalem und entferntem Frame-Vorsprung auf. | `localTick`: aktueller lokaler Simulationstick<br>`lastReceivedRemoteTick`: höchster empfangener Tick des Gegners<br>`reportedRemoteAdvantage`: vom Gegner gemeldeter lokaler Vorsprung (`remoteTick - remoteLastLocal`) | – | – |
| `double lastLocalAdvantage()` | Zuletzt berechneter lokaler Vorsprung (`localTick - lastRemoteTick`) zum Versand an den Gegner. | – | lokaler Vorsprung in Ticks | – |
| `double averageLocalAdvantage()` | Gleitender Mittelwert des lokalen Vorsprungs. | – | mittlerer lokaler Vorsprung in Ticks | – |
| `double averageRemoteAdvantage()` | Gleitender Mittelwert des gemeldeten entfernten Vorsprungs. | – | mittlerer entfernter Vorsprung in Ticks | – |
| `double frameAdvantageDiff()` | Symmetrische Frame-Advantage-Differenz `(avgLocal - avgRemote) / 2`. Positive Werte bedeuten, dass der lokale Peer dem Gegner voraus ist. | – | Frame-Advantage-Differenz in Ticks | – |
| `double recommendedTickScale()` | Empfohlener Simulationsraten-Faktor im Bereich `[1 - maxSlowdownRatio, 1.0]`. Läuft der lokale Peer voraus, wird ein Wert kleiner als `1.0` zurückgegeben. | – | Ratenfaktor | – |
| `double recommendedTickDurationMillis(double baseTickMillis)` | Empfohlene Dauer des nächsten Frames in Millisekunden (leicht verlängert, wenn der lokale Peer voraus ist). | `baseTickMillis`: normale Tickdauer in Millisekunden (`> 0`) | angepasste Tickdauer in Millisekunden | – |
| `boolean shouldStallFrame()` | Gibt an, ob der lokale Vorsprung die Stall-Schwelle erreicht hat, kein Stall-Cooldown aktiv ist und daher ein einzelner Ausgleichs-Stall sinnvoll ist. Nach Ausführung eines Stalls muss `recordStall()` aufgerufen werden, damit nicht mehrere Frames in Folge übersteuert werden. | – | `true`, wenn ein Stall empfohlen wird | – |
| `void recordStall()` | Verbucht einen ausgeführten Ausgleichs-Stall und aktiviert einen Cooldown über eine Fensterlänge, bis das gleitende Fenster und die RTT den Effekt widerspiegeln. | – | – | – |
| `long stalledFrames()` | Anzahl bisher verbuchter Ausgleichs-Stalls. | – | Anzahl Stalls | – |
| `int stallCooldownRemaining()` | Verbleibende Beobachtungen bis zum nächsten möglichen Ausgleichs-Stall. | – | verbleibender Cooldown in Ticks | – |
| `long observations()` | Gesamtzahl aufgezeichneter Beobachtungen. | – | Anzahl Beobachtungen | – |
| `long slowedFrames()` | Anzahl Frames, für die eine Verlangsamung empfohlen wurde. | – | Anzahl verlangsamter Frames | – |
| `TimeSyncNegotiator.Config config()` | Aktive Konfiguration. | – | Konfiguration | – |
| `void reset()` | Setzt Fenster und Zähler zurück. | – | – | – |

## `TimeSyncNegotiator.Config`

```text
static final record TimeSyncNegotiator.Config
```

Konfiguration des Frame-Advantage-Ausgleichs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `windowSize` | `int` | Größe des gleitenden Mittelwertfensters in Ticks (`>= 2`) |
| `deadbandTicks` | `double` | Totzone in Ticks, innerhalb derer nicht geregelt wird (`>= 0`) |
| `proportionalGain` | `double` | Regelverstärkung je Tick Vorsprung (`> 0`) |
| `maxSlowdownRatio` | `double` | maximale Verlangsamung als Anteil `(0, 0.25]` (z. B. 0,06 = 6 %) |
| `stallThresholdTicks` | `double` | Vorsprungsschwelle in Ticks für einen einzelnen Ausgleichs-Stall (`> deadband`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Config(int windowSize, double deadbandTicks, double proportionalGain, double maxSlowdownRatio, double stallThresholdTicks)` | Validiert alle Konfigurationswerte. | `windowSize`<br>`deadbandTicks`<br>`proportionalGain`<br>`maxSlowdownRatio`<br>`stallThresholdTicks` | `IllegalArgumentException`: bei ungültigen Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TimeSyncNegotiator.Config defaults()` | Standardkonfiguration: Fenster 16 Ticks, Totzone 0,25 Ticks, Verstärkung 0,04, maximale Verlangsamung 8 %, Stall-Schwelle 2,5 Ticks. | – | Standardkonfiguration | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int windowSize()` | – | – | – | – |
| `double deadbandTicks()` | – | – | – | – |
| `double proportionalGain()` | – | – | – | – |
| `double maxSlowdownRatio()` | – | – | – | – |
| `double stallThresholdTicks()` | – | – | – | – |

## `TransformQuantizer`

```text
final class TransformQuantizer
```

Quantisierung von 3D-Transformationen (`#5053`) mittels Smallest-Three-Quaternion-Kompression, positionsbezogener Gitterquantisierung und mehrstufigem Delta zur Bewegungsvorhersage. Positionen werden auf ein festes 1-mm-Gitter (`0,001 m`) gerundet, sodass der maximale euklidische Positionsfehler stets `sqrt(3) * 0,5 mm ≈ 0,866 mm < 1 mm` beträgt. Orientierungen nutzen bei großen Abweichungen Smallest-Three mit 12 Bit je Kleinkomponente (maximaler 3D-Rotationsfehler `< 0,07° < 0,1°`) und bei kleinen Vorhersage-Deltas gestaffelte Kurzformate (2, 14 oder 23 Bit), deren Fehler ebenfalls garantiert unter `0,1°` bleibt. Bei kontinuierlicher Bewegung mit linearer/angularer Vorhersage liegt der mittlere Bitbedarf deutlich unter 40 Bit pro Transformation.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_POSITION_STEP` | `double` | `0.001` | Standard-Gitterweite für Positionen: 1 mm (maximaler 3D-Fehler ≈ 0,866 mm). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TransformQuantizer()` | Erzeugt einen Quantisierer mit Standard-Gitterweite (1 mm). | – | – |
| `TransformQuantizer(double positionStep)` | Erzeugt einen Quantisierer mit konfigurierbarer Positions-Gitterweite. | `positionStep`: Gitterweite in Metern (positiv, endlich) | `IllegalArgumentException`: bei ungültiger Gitterweite |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double positionStep()` | Konfigurierte Gitterweite der Positionsquantisierung in Metern. | – | Gitterweite | – |
| `static TransformQuantizer.Transform predict(TransformQuantizer.Transform previous, TransformQuantizer.Transform current)` | Extrapoliert eine erwartete Folgetransformation aus zwei aufeinanderfolgenden Transformationen (konstante lineare und angulare Geschwindigkeit). | `previous`: vorletzte Transformation<br>`current`: letzte Transformation | vorhergesagte nächste Transformation | – |
| `void encodeAbsolute(TransformQuantizer.Transform transform, BitWriter out)` | Kodiert eine absolute Transformation (Positions-Gitterkoordinaten + Smallest-Three-Quaternion). | `transform`: zu kodierende Transformation<br>`out`: Ziel-`BitWriter` | – | – |
| `TransformQuantizer.Transform decodeAbsolute(BitReader in)` | Dekodiert eine mit `encodeAbsolute(Transform, BitWriter)` geschriebene Transformation. | `in`: Quell-`BitReader` | rekonstruierte Transformation | – |
| `void encodeDelta(TransformQuantizer.Transform actual, TransformQuantizer.Transform predicted, BitWriter out)` | Kodiert eine Transformation als Delta relativ zu einer Vorhersage `predicted`. | `actual`: tatsächliche Transformation<br>`predicted`: vorhergesagte Transformation (muss auf Sender und Empfänger übereinstimmen)<br>`out`: Ziel-`BitWriter` | – | – |
| `TransformQuantizer.Transform decodeDelta(TransformQuantizer.Transform predicted, BitReader in)` | Dekodiert eine mit `encodeDelta(Transform, Transform, BitWriter)` geschriebene Transformation. | `predicted`: dieselbe vorhergesagte Transformation wie beim Kodieren<br>`in`: Quell-`BitReader` | rekonstruierte Transformation | – |
| `static void encodeSmallestThree(Quat quaternion, BitWriter out)` | Kodiert ein Einheitsquaternion im Smallest-Three-Verfahren (2 + 3 × 12 = 38 Bit, maximaler Fehler `< 0,07°`). | `quaternion`: Orientierung<br>`out`: Ziel-`BitWriter` | – | – |
| `static Quat decodeSmallestThree(BitReader in)` | Dekodiert ein mit `encodeSmallestThree(Quat, BitWriter)` geschriebenes Einheitsquaternion. | `in`: Quell-`BitReader` | rekonstruiertes Einheitsquaternion | – |
| `static double positionErrorMeters(Vec3 a, Vec3 b)` | Euklidischer Positionsfehler in Metern zwischen zwei Positionen. | `a`: erste Position<br>`b`: zweite Position | Abstand in Metern | – |
| `static double angularErrorDegrees(Quat a, Quat b)` | Kleinster 3D-Rotationswinkel in Grad zwischen zwei Orientierungen. | `a`: erste Orientierung<br>`b`: zweite Orientierung | Winkeldifferenz in Grad `[0, 180]` | – |

## `TransformQuantizer.Transform`

```text
static final record TransformQuantizer.Transform
```

Starre 3D-Transformation aus Position (Meter) und Einheitsquaternion.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `position` | `Vec3` | Weltposition in Metern |
| `orientation` | `Quat` | Orientierung (Einheitsquaternion) |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `IDENTITY` | `TransformQuantizer.Transform` | – | Identitätstransformation am Ursprung. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Transform(Vec3 position, Quat orientation)` | Validiert Nicht-Null und Endlichkeit der Komponenten. | `position`<br>`orientation` | `IllegalArgumentException`: bei nicht endlichen Werten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vec3 position()` | – | – | – | – |
| `Quat orientation()` | – | – | – | – |

## `UdpDatagramLink`

```text
final class UdpDatagramLink implements DatagramLink
```

`DatagramLink` über einen nicht blockierenden, verbundenen `DatagramChannel` (`#5022`). `loopbackPair(int)` bindet zwei Kanäle an ephemere Ports von `127.0.0.1` und verbindet sie miteinander; es werden nie feste Ports oder externe Hosts verwendet.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UdpDatagramLink bindLoopback(int maxPacketSize)` | Öffnet einen an einen ephemeren Loopback-Port gebundenen, noch nicht verbundenen Kanal. | `maxPacketSize`: maximale Datagrammgröße | Link | `UncheckedIOException`: bei E/A-Fehlern |
| `static UdpDatagramLink[] loopbackPair(int maxPacketSize)` | Erzeugt zwei über Loopback miteinander verbundene Links mit ephemeren Ports. | `maxPacketSize`: maximale Datagrammgröße | Array der Länge 2 | `UncheckedIOException`: bei E/A-Fehlern |
| `void connect(InetSocketAddress remote)` | Verbindet den Kanal mit einer Gegenstelle. | `remote`: Adresse der Gegenstelle | – | `UncheckedIOException`: bei E/A-Fehlern |
| `InetSocketAddress localAddress()` | Lokale Adresse (inklusive vom Betriebssystem vergebenem Port). | – | Adresse | `UncheckedIOException`: bei E/A-Fehlern |
| `void send(byte[] data, int length, long nowMillis)` | – | `data`<br>`length`<br>`nowMillis` | – | – |
| `int receive(byte[] dst, long nowMillis)` | – | `dst`<br>`nowMillis` | – | – |
| `void close()` | – | – | – | – |

## `WebRtcSignalingServer`

```text
final class WebRtcSignalingServer implements AutoCloseable
```

ICE-Signalisierung für WebRTC-Datenkanäle (`#5080`) über den `LobbyService`. Textprotokoll: Der Client sendet `join <raum>` und erhält `joined host` oder `joined guest`. Sobald der Gast beitritt, erhält der Gastgeber `peer`. `signal <daten>` (SDP oder ICE-Kandidat) wird unverändert an die anderen Raummitglieder weitergereicht. Fehler: `error <Ergebnis>`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WebRtcSignalingServer(int port)` | Startet den Dienst auf dem Loopback-Interface. | `port`: Port; `0` wählt einen freien Port | `IOException`: wenn der Port nicht gebunden werden kann |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int port()` | Gebundener Port. | – | Port | – |
| `LobbyService lobby()` | Raumverwaltung des Dienstes. | – | Lobby | – |
| `void close()` | – | – | – | `IOException` |

## `WebSocketTransport`

```text
final class WebSocketTransport implements DatagramLink
```

Desktop-Seite des WebSocket-Transports für Browser-Clients (`#5079`). Eine Binärnachricht trägt genau ein Datagramm; darüber läuft unverändert `KagTransport`, dessen drei Kanäle damit dieselbe Semantik wie über UDP haben. Die Browser-Seite ist `de.swfdtf.web.online.BrowserWebSocketTransport`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void send(byte[] data, int length, long nowMillis)` | – | `data`<br>`length`<br>`nowMillis` | – | – |
| `int receive(byte[] dst, long nowMillis)` | – | `dst`<br>`nowMillis` | – | – |
| `void close()` | – | – | – | – |

## `WebSocketTransport.Host`

```text
static final class WebSocketTransport.Host implements AutoCloseable
```

Annahmestelle für Browser-Clients auf dem Loopback-Interface.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Host(int port)` | Startet die Annahmestelle. | `port`: Port; `0` wählt einen freien Port | `IOException`: wenn der Port nicht gebunden werden kann |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int port()` | Gebundener Port. | – | Port | – |
| `WebSocketTransport accept(long timeoutMillis)` | Wartet auf den nächsten Client. | `timeoutMillis`: Wartezeit | Transport oder `null` nach Ablauf | `InterruptedException`: bei Unterbrechung |
| `void close()` | – | – | – | `IOException` |

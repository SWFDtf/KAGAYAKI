# Package `de.swfdtf.net` — AGENT_CONTEXT

## Zweck des Pakets
Netzwerk-Schicht von KAGAYAKI (P0-Welle 20, `#5022`, `#5025`, `#5026`; P0-Welle 25, `#5825`; P1-Welle 19, `#5030`–`#5033`; P1-Welle 20, `#5036`, `#5040`–`#5042`, `#5046`, `#5047`):

- **Transport (`#5022`)**: `KagTransport` ist ein eigenes Protokoll über der SPI `DatagramLink` mit drei Kanälen
  (`UNRELIABLE`, `RELIABLE_ORDERED`, `RELIABLE_UNORDERED`), Paket-Kopf `u16 'KG' · u16 seq · u8 flags · u16 ack ·
  u32 ackBits` (Selective-ACK über 33 Pakete), 16-Bit-Sequenzen mit Wraparound-Vergleich (RFC 1982), Sendefenster
  von 1024 Nachrichten je Reliable-Kanal, Wiederholung nach RTO und RTT-Schätzung nach RFC 6298 (SRTT/RTTVAR,
  `RTO = SRTT + max(G, 4·RTTVAR)`, Min/Max, Backoff). Links: `UdpDatagramLink` (nicht blockierender, verbundener
  `DatagramChannel`, nur Loopback mit ephemeren Ports in Tests), `LoopbackDatagramLink` (In-Memory-Paar) und
  `SimulatedNetworkLink` (Dekorator mit deterministisch geseedetem Verlust, Latenz, Jitter/Umordnung; virtuelle Zeit).
- **Rollback-Netcode (`#5025`)**: `RollbackSession` (GGPO-artig, zwei Peers) mit konfigurierbarem Input-Delay,
  Vorhersage „letzter bestätigter Input“, Rollback über `state.RollbackStateRing`, Resimulation bis zum aktuellen
  Tick, Vorhersagefenster (Standard 8 Ticks, danach Stall) und XXH3-Hash-Abgleich endgültiger Zustände.
- **Bit-Packing (`#5026`)**: `BitWriter`/`BitReader` (bitgenau, LSB-zuerst, allokationsfrei) und `BitStreamCodec`
  (Schema-Builder → flache Instruktionstabellen; bool, feste/variable Ganzzahlen inkl. ZigZag, quantisierte Floats,
  Roh-Floats; keine Reflection, null Allokationen pro Nachricht mit wiederverwendbarer `Message`).
- **Dauerhafte Ereigniswarteschlange (`#5825`)**: `DurableEventQueue` speichert Ereignisse offline-first als
  CRC32-gesicherte Datensätze (`u8 typ · u64 seq · u32 len · payload · u32 crc`) in einem Append-only-Journal,
  sendet sie gebündelt über die SPI `DurableEventQueue.BatchSender`, schreibt erst nach Erfolg einen `ACK`-Datensatz
  (bestätigte Ereignisse werden nie erneut gesendet; Sequenznummer = Idempotenz-Schlüssel), wiederholt Fehlversuche
  mit exponentiellem Backoff und Full Jitter, kompaktiert bei ≥ 50 % bestätigtem Anteil und begrenzt das Journal hart
  (Standard 5 MB; Überlauf → `enqueue` liefert `-1`). Abgerissene Datensätze am Ende werden beim Öffnen abgeschnitten.
  Virtuelle Zeit (`nowMillis`), nicht thread-sicher.
- **Fragmentierung (`#5030`)**: `MessageFragmenter` zerlegt Nachrichten bis `maxMessageBytes` (16 MiB) in Fragmente
  (DATA `0xF1`: msgId, index, count, totalLength, fragmentSize; ACK `0xF2`: kumulative Bitmaske), Sendefenster,
  RTO-Wiederholung plus Lückenerkennung, Duplikat-Toleranz, Timeout-Verwerfen unvollständiger Nachrichten (Sender wie
  Empfänger); `setMaxPacketSize` passt die Grenze dynamisch an. Eigenes Protokoll über `DatagramLink`, unabhängig von `KagTransport`.
- **Path-MTU (`#5031`)**: `MtuProbe` (PROBE `0xF3`/ECHO `0xF4`, Binärsuche bis 1 Byte, Responder-Rolle in derselben
  Klasse, IPv4-/IPv6-Overhead) liefert `maxPacketBytes()` für `MessageFragmenter`; läuft über einen eigenen Link
  (derselbe Pfad, z. B. zweiter Port), `restart` nach Pfadwechsel.
- **Staukontrolle (`#5032`)**: `CongestionController` (BBRv1-ähnlich: Delivery-Rate-Max-Filter, `minRtt`, STARTUP/
  DRAIN/PROBE_BW/PROBE_RTT, Pacing-Guthaben + Fenster 1,25·BDP + 2 Pakete) mit strikter Kanalpriorität
  (`submit(channel, …)`/`poll(now)`), Verlusterkennung per Lücke/Timeout; keine Verbindung zu `KagTransport`/
  `MessageFragmenter` (der Aufrufer schaltet `poll` vor `DatagramLink.send`).
- **Netz-Simulator (`#5033`)**: `NetConditionSimulator` (zwei `DatagramLink`-Endpunkte, je Richtung Latenz, Jitter,
  Verlust, Duplikate, Neuordnung, Engpass mit Drop-Tail-Warteschlange, Pfad-MTU; Zähler je Richtung; Steuerung per
  Code oder Textbefehl `apply("a2b loss=0.05 …")`, ein Studio-Bedienfeld existiert noch nicht).
- **RPC (`#5036`)**: `NetRpc` – typisierte Server-/Client-/Multicast-RPCs, Zuverlässigkeit je Methode, Argument-Typen mit
  Grenzen (`Arg`: bool, Int-Bereich, Float-Bereich endlich, UTF-8-Text und Bytes mit Längengrenze), VarInt/ZigZag-Wire-Format
  `u16 Methoden-ID · Argumente`; eingehende Aufrufe werden vollständig validiert, ungültige **abgelehnt**, gezählt, als
  `Rejection` gemerkt und über `core.EngineLogger` als WARN protokolliert; Stubs per `java.lang.reflect.Proxy` (`stub(Class)`).
- **Lobby (`#5040`)**: `LobbyService` – Räume erstellen/beitreten/verlassen/auflisten (Filter), Metadaten, Passwort (Salt +
  SHA-256), Kapazität, Host-Migration (dienstältestes Mitglied), Raumzähler unter einer Sperre konsistent (thread-sicher).
- **NAT-Traversal (`#5041`)**: `NatPuncher` – STUN-Binding (RFC 5389, `XOR-MAPPED-ADDRESS`), Anmeldung beim `Coordinator`
  (Lobby-Seite), koordiniertes gleichzeitiges Hole-Punching (`PUNCH`/`PUNCH_ACK`, Token); `StunServer` als Gegenstück.
  SPI `PacketSocket` (adressierter Datagramm-Socket); `NatTestbed` = virtuelles Netz mit Full-Cone-, Restricted-,
  Port-Restricted- und Symmetric-NAT als Testumgebung.
- **Relay (`#5042`)**: `RelayTransport implements DatagramLink` – nutzt den Relay schon während des Punchings (keine
  Wartezeit), wechselt bei Erfolg auf `DIRECT`, bleibt bei Scheitern (symmetrisches NAT) auf `RELAYED`, überwacht den
  direkten Pfad (Ping/Timeout) und fällt bei Ausfall automatisch auf den Relay zurück; `RelayTransport.Server` leitet je
  Sitzung zwischen zwei Clients weiter. Darüberliegende Transporte (`KagTransport`) merken nichts.
- **Metriken (`#5046`)**: `ConnectionStats` – gleitendes Zeitfenster (Eimer-Ring): RTT-Mittel, Jitter (Std.-Abw. der RTT),
  Sende-Verlust (ACK-basiert), Empfangsverlust (Sequenzlücken mit Umordnungstoleranz), Duplikatrate, Bandbreite ein/aus.
- **Lebenszyklus (`#5047`)**: `ConnectionLifecycle` – Zustandsmaschine CONNECTING/CONNECTED/DISCONNECTING/DISCONNECTED,
  HELLO/KEEPALIVE/DISCONNECT-Protokoll über `DatagramLink`, Timeout → Grund `TIMEOUT`, Grund-Codes (`Reason`),
  Reconnect-Fenster mit derselben Sitzungs-ID.

**Einschränkungen (P1-Welle 20):** `LobbyService` ist ein In-Memory-Dienst ohne Netzprotokoll; `NatPuncher`/STUN nur IPv4 und nur über `PacketSocket` (echte UDP-Implementierung fehlt, getestet im synchronen `NatTestbed`); der Relay sieht Nutzdaten im Klartext; `NetRpc` hat keine eigene Netzanbindung (Sender-/`receive`-Callbacks); Peer-Reflexive-Kandidaten werden nicht gelernt (Symmetric ↔ Address-Restricted gelingt nur einseitig und wird vom Pfad-Monitoring auf Relay korrigiert).

**Einschränkungen (älter):** `KagTransport` selbst fragmentiert nicht (Nachricht ≤ Paketgröße − 16 Bytes; große Nachrichten über `MessageFragmenter`), keine Verbindungs-/Handshake-Logik,
keine Verschlüsselung; `RollbackSession` nur für zwei Spieler ohne Frame-Vorsprung-Zeitsynchronisation;
`BitStreamCodec` „generiert“ Instruktionstabellen statt Java-Quelltext. Das Rollenmodell `NetRole` liegt in
`de.swfdtf.core`.

## Abhängigkeiten zu anderen `de.swfdtf.*`-Paketen
- `de.swfdtf.core` (`Xxh3` in `RollbackSession`, `EngineLogger` in `NetRpc`)
- `de.swfdtf.state` (`RollbackStateRing` in `RollbackSession`)
- `de.swfdtf.math` (`SplitMix64` in `SimulatedNetworkLink`, `BitStreamCodec`)
- Externe Bibliotheken: keine (nur `java.nio`, `java.net`, `java.util`).

## Enthaltene Typen

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `DatagramLink` | `interface` | SPI: unzuverlässiger Datagramm-Kanal zu einer Gegenstelle (`send`, `receive`, `close`) (`#5022`). |
| `LoopbackDatagramLink` | `final class` | In-Memory-Paar (`pair()`) über thread-sichere Warteschlangen (`#5022`). |
| `SimulatedNetworkLink` | `final class` | Dekorator: geseedeter Paketverlust, Latenz, Jitter (Umordnung), `pump(now)` (`#5022`). |
| `UdpDatagramLink` | `final class` | `DatagramChannel`-Link (nicht blockierend, verbunden), `bindLoopback`, `loopbackPair` mit ephemeren Ports (`#5022`). |
| `KagTransport` | `final class` | Reliability-Protokoll mit drei Kanälen, Selective-ACK, Sequenz-Wraparound, RFC-6298-RTT/RTO (`#5022`). |
| `KagTransport.Channel` | `enum` | `UNRELIABLE`, `RELIABLE_ORDERED`, `RELIABLE_UNORDERED`. |
| `KagTransport.MessageHandler` | `@FunctionalInterface` | Empfänger ausgelieferter Nachrichten. |
| `KagTransport.Config` | `record` | Paketgröße, Start-Sequenz, initial/min/max RTO, Pakete je Flush; `defaults()`, `withInitialSequence`. |
| `BitWriter` | `final class` | Bitgenauer Schreiber, VarInt (7-Bit-Längenpräfix), ZigZag, quantisierte/rohe Floats, `quantize`/`dequantize` (`#5026`). |
| `BitReader` | `final class` | Bitgenauer Leser mit Überlese-Erkennung (`#5026`). |
| `BitStreamCodec` | `final class` | Schema-generierter Codec ohne Reflection, `encode`/`decode` allokationsfrei, `schemaHash` (`#5026`). |
| `BitStreamCodec.FieldKind` / `BitStreamCodec.Builder` / `BitStreamCodec.Message` | `enum` / `final class` / `final class` | Feldarten, Schema-Builder, wiederverwendbarer Nachrichtenpuffer. |
| `DurableEventQueue` | `final class` | Offline-first-Journal-Warteschlange mit Bündelversand, Backoff + Jitter, Kompaktierung, 5-MB-Grenze (`#5825`). |
| `DurableEventQueue.BatchSender` / `DurableEventQueue.Entry` / `DurableEventQueue.Config` | `@FunctionalInterface` / `record` / `record` | Versand-SPI (wirft `IOException` bei Fehlschlag), Ereignis (Sequenz, Nutzdaten), Konfiguration (Grenze, Stapelgröße, Backoff, Sync). |
| `ConnectHandshake` | `final class` | `#5028`: Drei-Wege-Handshake (REQUEST/CHALLENGE/RESPONSE/ACCEPT, auf 1200 Byte aufgefülltes REQUEST/RESPONSE, zustandsloses HMAC-Token je Adresse, Versionsprüfung, harte Schranke: Antwort nie größer als Anfrage); `Server`, `Client`, `Session` |
| `PacketCrypto` | `final class` | `#5029`: ChaCha20-Poly1305-AEAD je Verbindung, X25519 (`KeyExchange`) + HKDF-SHA256 je Richtung, Replay-Fenster 1024, Zähler `rejectedAuthentication`/`rejectedReplay`; Paket = `u64 Zähler · Chiffretext · Tag` |
| `MessageFragmenter` | `final class` | Fragmentierung/Reassembly mit Bitmasken-ACK, Fenster, Wiederholung, Timeout (`#5030`). |
| `MessageFragmenter.Config` / `SendState` / `MessageHandler` | `record` / `enum` / `@FunctionalInterface` | Paketgröße, Fenster, RTO, Timeout, Limits; `PENDING`/`DELIVERED`/`FAILED`/`UNKNOWN`; Empfänger fertiger Nachrichten. |
| `MtuProbe` | `final class` | Path-MTU-Discovery per Probe/Echo-Binärsuche, Prober und Responder (`#5031`). |
| `MtuProbe.Config` | `record` | Min/Max-MTU, Timeout, Versuche, IP-Overhead. |
| `CongestionController` | `final class` | BBR-ähnliche Bandbreitenschätzung, Pacing-/Fenster-Budget, Kanalpriorität (`#5032`). |
| `CongestionController.Config` / `Mode` / `Packet` | `record` / `enum` / `record` | Kanäle, Paketgröße, Startrate, Fenster; Phase; freigegebenes Paket. |
| `NetConditionSimulator` | `final class` | Bidirektionaler Netz-Simulator mit Latenz, Jitter, Verlust, Duplikaten, Neuordnung, Engpass, Pfad-MTU (`#5033`). |
| `NetConditionSimulator.Conditions` / `Direction` / `Stats` | `record` / `enum` / `record` | Bedingungen je Richtung (inkl. `parse`), Richtung, Zähler. |
| `NetRpc` | `final class` | `#5036`: typisierte RPCs (SERVER/CLIENT/MULTICAST), Zuverlässigkeit je Methode, Validierung + Ablehnung + Logging, Proxy-Stubs. |
| `NetRpc.Target` / `Reliability` / `Side` / `ArgKind` | `enum` | Ausführende Seite, RELIABLE/UNRELIABLE, Server/Client, Argumentarten. |
| `NetRpc.Arg` / `Rejection` | `record` | Argument mit Grenzen (`bool`, `intRange`, `floatRange`, `string`, `bytes`); abgelehnter Aufruf (Peer, Methode, Grund). |
| `NetRpc.Handler` / `NetRpc.Sender` | `@FunctionalInterface` | Ausführung eines validierten Aufrufs; ausgehender Transport je Peer. |
| `LobbyService` | `final class` | `#5040`: Raumverwaltung (create/join/leave/list), Passwort, Metadaten, Host-Migration, konsistenter Raumzähler. |
| `LobbyService.Config` / `RoomInfo` / `CreateResult` / `Result` | `record` / `record` / `record` / `enum` | Grenzen; Raum-Momentaufnahme; Ergebnis mit Raum-ID; Statuscodes. |
| `PacketSocket` | `interface` | SPI: adressierter Datagramm-Socket (`sendTo`, `receive` mit Absender, `localAddress`). |
| `PacketSocket.Datagram` | `record` | Eingegangenes Datagramm (Absender, Daten). |
| `NatTestbed` | `final class` | `#5041`/`#5042`: virtuelles Netz (öffentliche Hosts, NAT-Geräte FULL_CONE/RESTRICTED_CONE/PORT_RESTRICTED/SYMMETRIC, `dropMappings`). |
| `NatTestbed.Nat` / `NatType` | `final class` / `enum` | NAT-Gerät (privater Socket, Rebinding, Filterzähler); NAT-Typen. |
| `NatPuncher` | `final class` | `#5041`: STUN-Entdeckung, Anmeldung, koordiniertes UDP-Hole-Punching (Zustände IDLE … CONNECTED/FAILED). |
| `NatPuncher.Config` / `State` | `record` / `enum` | Zeitkonfiguration; Zustand. |
| `NatPuncher.StunServer` / `NatPuncher.Coordinator` | `final class` | STUN-Binding-Responder; Lobby-seitiger Vermittler (REGISTER, CONNECT_REQUEST → PUNCH_START). |
| `RelayTransport` | `final class` | `#5042`: `DatagramLink` mit Pfaden PUNCHING/DIRECT/RELAYED, automatischer Relay-Fallback. |
| `RelayTransport.Config` / `Path` / `PathListener` / `Server` | `record` / `enum` / `@FunctionalInterface` / `final class` | Zeiten; Datenpfad; Pfadwechsel-Empfänger; Relay-Server (2 Clients je Sitzung). |
| `ConnectionStats` | `final class` | `#5046`: gleitende RTT-/Jitter-/Verlust-/Duplikat-/Bandbreiten-Statistik. |
| `ConnectionStats.Config` | `record` | Fenster, Eimerbreite, Verlust-Timeout, Umordnungstoleranz. |
| `ConnectionLifecycle` | `final class` | `#5047`: Verbindungs-Zustandsmaschine mit Keepalive, Timeout, Trennen, Reconnect-Fenster. |
| `ConnectionLifecycle.State` / `Reason` / `Listener` / `Config` | `enum` / `enum` / `@FunctionalInterface` / `record` | Zustände; Grund-Codes (NORMAL, TIMEOUT, CONNECT_TIMEOUT, KICKED, ERROR, SHUTDOWN); Wechsel-Empfänger; Zeiten. |
| `RollbackSession` | `final class` | GGPO-artige Zwei-Peer-Session mit Input-Delay, Vorhersage, Rollback/Resimulation, Desync-Erkennung (`#5025`). |
| `RollbackSession.Game` / `RollbackSession.ChecksumListener` / `RollbackSession.Config` | `interface` / `@FunctionalInterface` / `record` | Spielvertrag (`advance`, `saveState`, `loadState`), Hash-Empfänger, Konfiguration (Delay, Vorhersage, Zustandsgröße). |
| `TelemetryTransport` | `final class` | `#5834`: Ereignisbündel GZIP-komprimiert per HTTPS-POST, ausschließlich TLS 1.3, Zertifikats-/Hostname-/Gültigkeitsprüfung, eigener Vertrauensspeicher für selbst gehostete Endpunkte, Adapter `batchSender()` für `DurableEventQueue`. |
| `ServerTimeSync` | `final class` | `#5842`: Ed25519-signierte Serverzeit mit Nonce, Anker an der monotonen Uhr, `isUnlocked` nur gegen vertrauenswürdige Zeit (fail closed), `isSystemClockTampered`, Replay-/Rückwärts-Schutz. |
| `WebSocketTransport` / `WebSocketTransport.Host` | `final class` | `DatagramLink` über WebSocket (eine Binärnachricht je Datagramm) unter `KagTransport`. |
| `WebRtcSignalingServer` | `final class` | ICE-Signalisierung über `LobbyService` (zwei Mitglieder je Raum). |
| `TransformQuantizer` | `final class` | Kapitel 21 (`#5053`): 1-mm-Positionsgitter, 12-Bit-Smallest-Three-Quaternion-Kompression und mehrstufiges Vorhersage-Delta (`Transform`, `predict`, `encodeDelta`/`decodeDelta`). |
| `AdaptiveRangeCoder` | `final class` | Kapitel 21 (`#5054`): 32-Bit-Range-/Arithmetik-Coding mit adaptiven Fenwick-Feldmodellen und automatischer Reskalierung (`AdaptiveModel`, `Encoder`, `Decoder`, `encodeRecords`/`decodeRecords`). |
| `AdaptiveInputDelay` | `final class` | Kapitel 21 (`#5061`): Dynamisches Input-Delay-Autotuning anhand asymmetrisch geglätteter RTT, Jitter-Marge, Hysterese und beobachteter Rollback-Tiefe (`Config`, `updateRtt`, `recordObservedRollback`). |
| `TimeSyncNegotiator` | `final class` | Kapitel 21 (`#5062`): Frame-Advantage-Ausgleich mit gleitendem Fenster, proportionaler Verlangsamung und Stall-Schwelle (`Config`, `recordObservation`, `frameAdvantageDiff`, `recommendedTickScale`). |
| `SpectatorBroadcaster` | `final class` | Kapitel 21 (`#5063`): Verzögerter Spectator-Broadcaster mit Einmal-Serialisierung und sequenziellem Empfänger ohne Rollbacks (`TickFrame`, `PacketSink`, `SpectatorReceiver`). |
| `MatchmakingQueue` | `final class` | Kapitel 21 (`#5065`): Skill-Matchmaking über `Glicko2Rating`, Regionen, Ping-Grenze, zeitlich wachsender Toleranz und atomarer Gruppenplatzierung (`Config`, `Ticket`, `Match`). |
| `Glicko2Rating` | `record` | Kapitel 21 (`#5066`): Glicko-2-Bewertungssystem (Rating, RD, Volatilität) mit exakten Perioden-Updates, Illinois-Verfahren und Inaktivitäts-RD-Zuwachs (`MatchResult`, `updatePeriod`). |
| `PartyService` | `final class` | Kapitel 21 (`#5067`): Gruppensystem mit Leader-Rechten, automatischer Leader-Übergabe, atomarem `LobbyService`-Beitritt und ungeteiltem `MatchmakingQueue`-Ticket (`Result`, `PartyInfo`). |
| `PresenceService` | `final class` | Kapitel 21 (`#5068`): Freundschaftsanfragen, Online-Status, Aktivität, Lobby-Einladungen und unmittelbare Push-Benachrichtigung an Freunde (`Status`, `Presence`, `LobbyInvite`). |
| `ChatService` | `final class` | Kapitel 21 (`#5069`): Lobby-, Team- und Privat-Chat mit gleitendem Rate-Limit, 30-s-Stummschaltung, Blockliste und Wortfilter (`Channel`, `SendStatus`, `Config`, `ChatMessage`, `SendResult`). |
| `HostMigrator` | `final class` | Kapitel 21 (`#5071`): Host-Ausfallerkennung, deterministische Neuwahl (`electHost`) und Übertragung des letzten bestätigten Zustands an alle verbleibenden Peers (`Phase`, `Config`, `PeerCandidate`, `ConfirmedState`, `MigrationResult`). |
| `ReconnectService` | `final class` | Kapitel 21 (`#5072`): Wiederverbindung per 128-Bit-Sitzungs-Token im Zeitfenster mit binär kodierbarem Vollsnapshot + Ereignisnachholung (`Config`, `SessionToken`, `GameEvent`, `SyncBundle`, `ReconnectStatus`, `ReconnectResult`). |

## Öffentliche API-Signaturen

### `DatagramLink`, `LoopbackDatagramLink`, `SimulatedNetworkLink`, `UdpDatagramLink`
```java
public interface DatagramLink extends AutoCloseable {
    void send(byte[] data, int length, long nowMillis); int receive(byte[] dst, long nowMillis); void close();
}
public final class LoopbackDatagramLink implements DatagramLink { public static LoopbackDatagramLink[] pair() }
public final class SimulatedNetworkLink implements DatagramLink {
    public SimulatedNetworkLink(DatagramLink inner, long seed, double lossRate, long latencyMillis, long jitterMillis)
    public void pump(long nowMillis); public long sentPackets(); public long droppedPackets(); public int inFlight()
}
public final class UdpDatagramLink implements DatagramLink {
    public static UdpDatagramLink bindLoopback(int maxPacketSize); public static UdpDatagramLink[] loopbackPair(int maxPacketSize)
    public void connect(InetSocketAddress remote); public InetSocketAddress localAddress()
}
```

### `KagTransport`
```java
public final class KagTransport implements AutoCloseable {
    public static final int PROTOCOL_ID = 0x4B47, HEADER_BYTES = 11, MESSAGE_HEADER_BYTES = 5, WINDOW = 1024;
    public static final long CLOCK_GRANULARITY_MILLIS = 1;
    public enum Channel { UNRELIABLE, RELIABLE_ORDERED, RELIABLE_UNORDERED }
    @FunctionalInterface public interface MessageHandler { void onMessage(Channel channel, byte[] payload); }
    public record Config(int maxPacketSize, int initialSequence, long initialRtoMillis, long minRtoMillis,
                         long maxRtoMillis, int maxPacketsPerFlush) { static Config defaults(); Config withInitialSequence(int) }
    public KagTransport(DatagramLink link); public KagTransport(DatagramLink link, Config config)
    public static boolean sequenceGreaterThan(int a, int b); public static int sequenceDistance(int a, int b)
    public void send(Channel channel, byte[] payload); public void poll(long nowMillis, MessageHandler handler)
    public void flush(long nowMillis); public void update(long nowMillis, MessageHandler handler)
    public int pendingReliable(); public int maxPayloadBytes(); public double srttMillis(); public double rttVarMillis()
    public long rtoMillis(); public long rttSamples(); public long packetsSent(); public long packetsReceived()
    public long duplicatePackets(); public long retransmissions(); public int localSequence(); public void close()
}
```

### `BitWriter`, `BitReader`, `BitStreamCodec`
```java
public final class BitWriter {
    public BitWriter(int capacityBytes); public void reset(); public void reset(byte[] target)
    public void writeBits(long value, int bits); writeBoolean(boolean); writeVarUnsigned(long); writeVarSigned(long)
    public void writeQuantizedFloat(float v, float min, float max, int bits); public void writeFloat(float v)
    public int finish(); public long bitsWritten(); public byte[] buffer()
    public static long quantize(float v, float min, float max, int bits); public static float dequantize(long q, float min, float max, int bits)
}
public final class BitReader {
    public BitReader(byte[] data, int length); public void reset(byte[] data, int length)
    public long readBits(int bits); boolean readBoolean(); long readVarUnsigned(); long readVarSigned()
    public float readQuantizedFloat(float min, float max, int bits); public float readFloat(); public long remainingBits()
}
public final class BitStreamCodec {
    public enum FieldKind { BOOL, UINT, SINT, VAR_UINT, VAR_SINT, QUANTIZED_FLOAT, FLOAT32 }
    public static Builder builder(String name)
    public static final class Builder { bool(n); uint(n, bits); sint(n, bits); varUint(n); varSint(n);
        quantizedFloat(n, min, max, bits); float32(n); BitStreamCodec build() }
    public static final class Message { getLong/setLong; getBoolean/setBoolean; getFloat/setFloat; contentEquals(Message) }
    public Message newMessage(); public void encode(Message m, BitWriter out); public void decode(BitReader in, Message m)
    public float roundTripFloat(int field, float value); public String name(); public int fieldCount()
    public int fieldIndex(String name); public String fieldName(int f); public FieldKind fieldKind(int f)
    public int fieldBits(int f); public int maxBits(); public long schemaHash()
}
```

### `RollbackSession`
```java
public final class RollbackSession {
    public static final int INPUT_WINDOW = 256;
    public interface Game { void advance(long tick, int[] inputs); void saveState(ByteBuffer out); void loadState(ByteBuffer in); }
    @FunctionalInterface public interface ChecksumListener { void onConfirmed(long tick, long hash); }
    public record Config(int inputDelay, int maxPredictionTicks, int maxStateBytes) { static Config defaults(); } // 2, 8, 64 KiB
    public RollbackSession(Game game, KagTransport transport, int localPlayer, Config config)
    public void setChecksumListener(ChecksumListener listener)
    public boolean advanceFrame(int localInput, long nowMillis)   // false = Stall (Vorhersagefenster erschöpft)
    public long currentTick(); public long remoteConfirmedTicks(); public long nextUnconfirmedState()
    public int lastFrameResimulatedTicks(); public int maxResimulatedTicks(); public long totalRollbacks()
    public long totalResimulatedTicks(); public long stalledFrames(); public long checksumsCompared()
    public boolean desyncDetected(); public long desyncTick(); public Config config()
}
```

### `DurableEventQueue`
```java
public final class DurableEventQueue implements AutoCloseable {
    @FunctionalInterface public interface BatchSender { void send(List<Entry> batch) throws IOException; }
    public record Entry(long sequence, byte[] payload)
    public record Config(long maxJournalBytes, int maxBatchSize, long baseDelayMillis, long maxDelayMillis,
                         boolean syncOnWrite) { static Config defaults(); } // 5 MB, 200, 1 s, 5 min, true
    public static DurableEventQueue open(Path journal, Config config, BatchSender sender, long seed) throws IOException
    public long enqueue(byte[] payload, long nowMillis) throws IOException   // -1 = Journal-Grenze erreicht
    public int pump(long nowMillis) throws IOException                       // zugestellte Ereignisse
    public long backoffCeilingMillis(int attempt); public int pendingCount(); public long journalSizeBytes()
    public long maxObservedJournalBytes(); public long nextAttemptAtMillis(); public int failedAttempts()
    public long deliveredCount(); public long rejectedCount(); public long sendAttempts(); public long compactions()
    public long ackedThrough(); public void close() throws IOException
}
```

### `MessageFragmenter`, `MtuProbe`, `CongestionController`, `NetConditionSimulator`
```java
public final class MessageFragmenter implements AutoCloseable {
    public record Config(int maxPacketSize, int windowFragments, long retransmitMillis, long timeoutMillis,
                         int maxMessageBytes, int maxIncoming) { static Config defaults(); Config withMaxPacketSize(int) }
    public enum SendState { PENDING, DELIVERED, FAILED, UNKNOWN }
    @FunctionalInterface public interface MessageHandler { void onMessage(byte[] message); }
    public MessageFragmenter(DatagramLink link, Config config); public void setMaxPacketSize(int maxPacketSize)
    public int send(byte[] message, long nowMillis); public SendState state(int messageId)
    public void update(long nowMillis, MessageHandler handler); public void update(long nowMillis)
    public int pendingOutgoing(); public int pendingIncoming(); public long retransmissions(); public long malformedPackets()
}
public final class MtuProbe {
    public record Config(int minMtu, int maxMtu, long timeoutMillis, int attempts, int ipOverhead) { static Config defaults(); }
    public MtuProbe(DatagramLink link, Config config, IntConsumer onChange)
    public void start(long nowMillis); public void restart(long nowMillis); public void update(long nowMillis)
    public int pathMtu(); public int maxPacketBytes(); public boolean isComplete(); public long probesSent()
}
public final class CongestionController {
    public enum Mode { STARTUP, DRAIN, PROBE_BW, PROBE_RTT }
    public record Config(int channels, int maxPacketBytes, long initialRateBytesPerSec, long minRttWindowMillis,
                         long minRtoMillis) { static Config defaults(); }
    public record Packet(long sequence, int channel, byte[] payload)
    public CongestionController(Config config); public void submit(int channel, byte[] payload)
    public Packet poll(long nowMillis); public void onAck(long sequence, long nowMillis)
    public double bottleneckBytesPerSecond(); public double minRttMillis(); public double pacingRateBytesPerSecond()
    public long cwndBytes(); public long inFlightBytes(); public long lostPackets(); public Mode mode()
}
public final class NetConditionSimulator {
    public enum Direction { A_TO_B, B_TO_A }
    public record Conditions(long latencyMillis, long jitterMillis, double lossRate, double duplicateRate, double reorderRate,
                             long reorderDelayMillis, long bandwidthBitsPerSecond, int queueBytes, int pathMtu) {
        static final Conditions NONE; withDelay/withLoss/withDuplicates/withReorder/withBottleneck/withPathMtu; Conditions parse(String) }
    public record Stats(long sent, long lost, long queueDropped, long mtuExceeded, long duplicated, long reordered,
                        long delivered, long bytesAccepted)
    public NetConditionSimulator(long seed); public DatagramLink endpointA(); public DatagramLink endpointB()
    public void setConditions(Direction d, Conditions c); public void setBoth(Conditions c); public Conditions conditions(Direction d)
    public void apply(String command); public Stats stats(Direction d)
}
```

### `NetRpc`, `LobbyService`
```java
public final class NetRpc {
    public static final int SERVER_PEER = 0;
    public NetRpc(Side side, Sender sender, EngineLogger logger)
    public int register(String name, Target target, Reliability reliability, List<Arg> args, Handler handler)
    public void addPeer(int peer); public void removePeer(int peer); public long schemaHash()
    public void call(String name, Object... args)                  // Client→SERVER-Methode, Server→MULTICAST
    public void callTo(int peer, String name, Object... args)      // Server→CLIENT-Methode
    public boolean receive(int peer, byte[] data, int length)      // validieren, ausführen oder ablehnen+loggen
    public <T> T stub(Class<T> iface)                              // Proxy; CLIENT-Methoden mit führendem int-Peer
    public List<Rejection> rejections(); public long rejectedCount(); public long executedCount()
}
public final class LobbyService {
    public LobbyService(Config config)    // Config(maxRooms, maxPlayersPerRoom, maxMetadataBytes); defaults()
    public CreateResult createRoom(int clientId, String name, int maxPlayers, String password, Map<String,String> metadata)
    public Result join(int clientId, String roomId, String password); public Result leave(int clientId)
    public Result updateMetadata(int hostId, Map<String,String> metadata)
    public List<RoomInfo> list(); public List<RoomInfo> list(Predicate<RoomInfo> filter); public RoomInfo room(String id)
    public String roomOf(int clientId); public int roomCount(); public int playerCount()
    public long createdRooms(); public long removedRooms(); public long hostMigrations()
}
```

### `PacketSocket`, `NatTestbed`, `NatPuncher`, `RelayTransport`
```java
public interface PacketSocket extends AutoCloseable {
    record Datagram(InetSocketAddress source, byte[] data) {}
    void sendTo(InetSocketAddress destination, byte[] data, int length); Datagram receive(); InetSocketAddress localAddress()
}
public final class NatTestbed {
    public static InetSocketAddress address(String ip, int port)
    public PacketSocket publicSocket(String ip, int port); public Nat addNat(String publicIp, NatType type)
    public final class Nat { PacketSocket socket(String privateIp, int privatePort); void dropMappings(); long droppedInbound() }
}
public final class NatPuncher {
    public NatPuncher(PacketSocket socket, int clientId, InetSocketAddress stun, InetSocketAddress coordinator, Config config)
    public void start(long now); public void connectTo(int otherClientId, long now); public void update(long now)
    public boolean handle(PacketSocket.Datagram d, long now)
    public State state(); public InetSocketAddress publicEndpoint(); public InetSocketAddress confirmedPeer(); public String failure()
    public static final class StunServer { StunServer(PacketSocket); int pump() }
    public static final class Coordinator { Coordinator(PacketSocket); void pump(); long pairsStarted() }
}
public final class RelayTransport implements DatagramLink {
    public RelayTransport(PacketSocket socket, NatPuncher puncherOrNull, InetSocketAddress relay, long sessionId, int clientId,
                          Config config, PathListener listener)
    public Path path(); public void update(long now); public long fallbacks()
    public static final class Server { Server(PacketSocket); void pump(); long forwarded(); int sessions() }
}
```

### `ConnectionStats`, `ConnectionLifecycle`
```java
public final class ConnectionStats {
    public ConnectionStats(Config config)   // Config(windowMillis, bucketMillis, lossTimeoutMillis, reorderWindow)
    public void onSent(long seq, int bytes, long now); public void onAck(long seq, long now)
    public void onReceived(long seq, int bytes, long now); public void update(long now)
    public double rttMillis(); public double jitterMillis(); public double sendLossRate(); public double receiveLossRate()
    public double duplicateRate(); public double inBytesPerSecond(); public double outBytesPerSecond()
}
public final class ConnectionLifecycle {
    public ConnectionLifecycle(DatagramLink link, int sessionId, Config config, Listener listener)
    public void connect(long now); public void listen(long now); public void disconnect(Reason why, long now)
    public boolean canReconnect(long now); public boolean reconnect(long now)
    public void notifyActivity(long now); public void update(long now)
    public State state(); public Reason reason(); public boolean initiatedRemotely()
}
```

## Architekturentscheidungen (ADR)

- Paketgrenzen und Dokumentationspflicht: [ADR-0005](../../../../../../docs/adr/0005-paketgrenzen-kernpakete-v2-v3.md)
- UDP-Transport und Rollback-Netcode: [ADR-0003](../../../../../../docs/adr/0003-netzwerk-sync-udp-und-rollback.md)

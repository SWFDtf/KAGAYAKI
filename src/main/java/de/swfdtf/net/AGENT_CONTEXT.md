# Package `de.swfdtf.net` — AGENT_CONTEXT

## Zweck des Pakets
Netzwerk-Schicht von KAGAYAKI (P0-Welle 20, `#5022`, `#5025`, `#5026`; P0-Welle 25, `#5825`):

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

**Einschränkungen:** Keine Fragmentierung (Nachricht ≤ Paketgröße − 16 Bytes), keine Verbindungs-/Handshake-Logik,
keine Verschlüsselung; `RollbackSession` nur für zwei Spieler ohne Frame-Vorsprung-Zeitsynchronisation;
`BitStreamCodec` „generiert“ Instruktionstabellen statt Java-Quelltext. Das Rollenmodell `NetRole` liegt in
`de.swfdtf.core`.

## Abhängigkeiten zu anderen `de.swfdtf.*`-Paketen
- `de.swfdtf.core` (`Xxh3` in `RollbackSession`)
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
| `RollbackSession` | `final class` | GGPO-artige Zwei-Peer-Session mit Input-Delay, Vorhersage, Rollback/Resimulation, Desync-Erkennung (`#5025`). |
| `RollbackSession.Game` / `RollbackSession.ChecksumListener` / `RollbackSession.Config` | `interface` / `@FunctionalInterface` / `record` | Spielvertrag (`advance`, `saveState`, `loadState`), Hash-Empfänger, Konfiguration (Delay, Vorhersage, Zustandsgröße). |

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

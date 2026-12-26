# `de.swfdtf.net`

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `BitReader`

```text
final class BitReader
```

Bitgenauer Leser (`#5026`), Gegenstück zu `BitWriter`. Allokationsfrei; Überlesen wird erkannt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BitReader(byte[] data, int length)` | Erzeugt einen Leser über einem Pufferbereich. | `data`: Daten<br>`length`: gültige Länge in Bytes | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void reset(byte[] data, int length)` | Setzt den Leser auf einen (neuen) Pufferbereich zurück. | `data`: Daten<br>`length`: gültige Länge in Bytes | – | – |
| `long readBits(int bits)` | Liest `bits` Bits. | `bits`: Anzahl `[0, 64]` | Wert (vorzeichenlos in den unteren Bits) | `IllegalArgumentException`: bei ungültiger Bitanzahl<br>`IllegalStateException`: beim Lesen über das Ende hinaus |
| `boolean readBoolean()` | Liest ein Bit. | – | Wert | – |
| `long readVarUnsigned()` | Liest eine mit `BitWriter#writeVarUnsigned(long)` geschriebene Ganzzahl. | – | Wert | `IllegalStateException`: bei ungültiger Länge |
| `long readVarSigned()` | Liest eine mit `BitWriter#writeVarSigned(long)` geschriebene Ganzzahl. | – | Wert | – |
| `float readQuantizedFloat(float min, float max, int bits)` | Liest einen quantisierten Float. | `min`: Untergrenze<br>`max`: Obergrenze<br>`bits`: Bits | rekonstruierter Wert | – |
| `float readFloat()` | Liest einen 32-Bit-Rohfloat. | – | Wert | – |
| `long remainingBits()` | Anzahl noch lesbarer Bits. | – | Bits | – |

## `BitStreamCodec`

```text
final class BitStreamCodec
```

Schema-generierter Bit-Packing-Codec für Netzwerknachrichten (`#5026`). Ein `Builder` beschreibt die Felder einer Nachricht; `Builder#build()` übersetzt das Schema in flache Instruktionstabellen (Feldart, Bitbreite, Wertebereich, Quantisierungsparameter), die `encode(Message, BitWriter)` und `decode(BitReader, Message)` ohne Reflection und ohne Allokation abarbeiten. Werte liegen in einer wiederverwendbaren `Message` (primitive Arrays je Feldindex). Feldarten: `FieldKind#BOOL` (1 Bit), `FieldKind#UINT`/`FieldKind#SINT` (feste Bitbreite, Bereich wird geprüft), `FieldKind#VAR_UINT`/`FieldKind#VAR_SINT` (variable Länge: 7-Bit-Längenpräfix + signifikante Bits, ZigZag für vorzeichenbehaftete Werte), `FieldKind#QUANTIZED_FLOAT` (Bereich + Bitbreite, gerundet und geklemmt) und `FieldKind#FLOAT32` (Rohbits, verlustfrei).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static BitStreamCodec.Builder builder(String name)` | Beginnt ein neues Schema. | `name`: Nachrichtenname | Builder | – |
| `BitStreamCodec.Message newMessage()` | Erzeugt einen leeren, wiederverwendbaren Nachrichtenpuffer. | – | Nachricht | – |
| `void encode(BitStreamCodec.Message message, BitWriter out)` | Kodiert eine Nachricht (allokationsfrei). | `message`: Nachricht dieses Codecs<br>`out`: Schreiber | – | `IllegalArgumentException`: wenn ein Ganzzahlwert nicht in seine feste Bitbreite passt |
| `void decode(BitReader in, BitStreamCodec.Message message)` | Dekodiert eine Nachricht in einen vorhandenen Puffer (allokationsfrei). | `in`: Leser<br>`message`: Zielnachricht dieses Codecs | – | – |
| `float roundTripFloat(int field, float value)` | Wert, den ein Float-Feld nach einem Round-Trip annimmt (Quantisierung bzw. identisch für `FLOAT32`). | `field`: Feldindex<br>`value`: Originalwert | rekonstruierter Wert | – |
| `String name()` | Nachrichtenname. | – | Name | – |
| `int fieldCount()` | Anzahl der Felder. | – | Anzahl | – |
| `int fieldIndex(String field)` | Index eines Feldes. | `field`: Feldname | Index | `IllegalArgumentException`: bei unbekanntem Feld |
| `String fieldName(int field)` | Name eines Feldes. | `field`: Feldindex | Name | – |
| `BitStreamCodec.FieldKind fieldKind(int field)` | Art eines Feldes. | `field`: Feldindex | Art | – |
| `int fieldBits(int field)` | Bitbreite eines Feldes (für variable Längen das Maximum 71). | `field`: Feldindex | Bits | – |
| `int maxBits()` | Obere Schranke der kodierten Nachrichtengröße in Bits. | – | Bits | – |
| `long schemaHash()` | 64-Bit-Fingerabdruck des Schemas (Feldnamen, Arten, Breiten, Bereiche) zur Versionsprüfung. | – | Hash | – |
| `String toString()` | – | – | – | – |

## `BitStreamCodec.Builder`

```text
static final class BitStreamCodec.Builder
```

Schema-Builder.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `BitStreamCodec.Builder bool(String field)` | Fügt ein Bool-Feld hinzu. | `field`: Feldname | dieser Builder | – |
| `BitStreamCodec.Builder uint(String field, int width)` | Fügt eine vorzeichenlose Ganzzahl fester Breite hinzu. | `field`: Feldname<br>`width`: Bits `[1, 63]` | dieser Builder | `IllegalArgumentException`: bei ungültiger Breite |
| `BitStreamCodec.Builder sint(String field, int width)` | Fügt eine vorzeichenbehaftete Ganzzahl fester Breite hinzu. | `field`: Feldname<br>`width`: Bits `[2, 64]` | dieser Builder | `IllegalArgumentException`: bei ungültiger Breite |
| `BitStreamCodec.Builder varUint(String field)` | Fügt eine vorzeichenlose Ganzzahl variabler Länge hinzu. | `field`: Feldname | dieser Builder | – |
| `BitStreamCodec.Builder varSint(String field)` | Fügt eine vorzeichenbehaftete Ganzzahl variabler Länge hinzu. | `field`: Feldname | dieser Builder | – |
| `BitStreamCodec.Builder quantizedFloat(String field, float min, float max, int width)` | Fügt einen quantisierten Float hinzu. | `field`: Feldname<br>`min`: Untergrenze (endlich)<br>`max`: Obergrenze (endlich, größer als `min`)<br>`width`: Bits `[1, 32]` | dieser Builder | `IllegalArgumentException`: bei ungültigem Bereich oder ungültiger Breite |
| `BitStreamCodec.Builder float32(String field)` | Fügt einen verlustfreien 32-Bit-Float hinzu. | `field`: Feldname | dieser Builder | – |
| `BitStreamCodec build()` | Übersetzt das Schema in einen Codec. | – | Codec | `IllegalStateException`: bei leerem Schema |

## `BitStreamCodec.FieldKind`

```text
static final enum BitStreamCodec.FieldKind
```

Feldarten.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BOOL` | Ein Bit. |
| `UINT` | Vorzeichenlose Ganzzahl fester Breite. |
| `SINT` | Vorzeichenbehaftete Ganzzahl fester Breite (Zweierkomplement). |
| `VAR_UINT` | Vorzeichenlose Ganzzahl variabler Länge. |
| `VAR_SINT` | Vorzeichenbehaftete Ganzzahl variabler Länge (ZigZag). |
| `QUANTIZED_FLOAT` | Auf einen Bereich quantisierter Float. |
| `FLOAT32` | 32-Bit-Float (Rohbits). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static BitStreamCodec.FieldKind[] values()` | – | – | – | – |
| `static BitStreamCodec.FieldKind valueOf(String name)` | – | `name` | – | – |

## `BitStreamCodec.Message`

```text
static final class BitStreamCodec.Message
```

Wiederverwendbarer Nachrichtenpuffer eines Codecs (ein Wert je Feld).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `BitStreamCodec codec()` | Zugehöriger Codec. | – | Codec | – |
| `long getLong(int field)` | Ganzzahlwert eines Feldes. | `field`: Feldindex | Wert | – |
| `BitStreamCodec.Message setLong(int field, long value)` | Setzt den Ganzzahlwert eines Feldes. | `field`: Feldindex<br>`value`: Wert | diese Nachricht | – |
| `boolean getBoolean(int field)` | Bool-Wert eines Feldes. | `field`: Feldindex | Wert | – |
| `BitStreamCodec.Message setBoolean(int field, boolean value)` | Setzt den Bool-Wert eines Feldes. | `field`: Feldindex<br>`value`: Wert | diese Nachricht | – |
| `float getFloat(int field)` | Float-Wert eines Feldes. | `field`: Feldindex | Wert | – |
| `BitStreamCodec.Message setFloat(int field, float value)` | Setzt den Float-Wert eines Feldes. | `field`: Feldindex<br>`value`: Wert | diese Nachricht | – |
| `boolean contentEquals(BitStreamCodec.Message other)` | Prüft bitgenaue Gleichheit aller Feldwerte (Floats über Rohbits). | `other`: andere Nachricht desselben Codecs | `true`, wenn gleich | – |

## `BitWriter`

```text
final class BitWriter
```

Bitgenauer Schreiber (`#5026`) über einem wiederverwendbaren `byte[]`: Bits werden LSB-zuerst in einen 64-Bit-Akkumulator geschoben und byteweise ausgegeben. Allokationsfrei nach der Konstruktion.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BitWriter(int capacityBytes)` | Erzeugt einen Schreiber mit eigenem Puffer. | `capacityBytes`: Puffergröße in Bytes | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void reset()` | Setzt den Schreiber zurück (gleicher Puffer). | – | – | – |
| `void reset(byte[] target)` | Setzt den Schreiber auf einen anderen Puffer zurück. | `target`: Zielpuffer | – | – |
| `void writeBits(long value, int bits)` | Schreibt die unteren `bits` Bits eines Werts. | `value`: Wert<br>`bits`: Anzahl Bits `[0, 64]` | – | `IllegalArgumentException`: bei ungültiger Bitanzahl<br>`IllegalStateException`: wenn der Puffer voll ist |
| `void writeBoolean(boolean value)` | Schreibt ein Bit. | `value`: Wert | – | – |
| `void writeVarUnsigned(long value)` | Schreibt eine vorzeichenlose Ganzzahl variabler Länge: 7 Bit signifikante Länge, dann die Bits selbst. | `value`: Wert (als vorzeichenlos interpretiert) | – | – |
| `void writeVarSigned(long value)` | Schreibt eine vorzeichenbehaftete Ganzzahl variabler Länge (ZigZag-kodiert). | `value`: Wert | – | – |
| `void writeQuantizedFloat(float value, float min, float max, int bits)` | Schreibt einen auf `[min, max]` geklemmten, auf `bits` Bits quantisierten Float. | `value`: Wert<br>`min`: Untergrenze<br>`max`: Obergrenze<br>`bits`: Bits `[1, 32]` | – | – |
| `void writeFloat(float value)` | Schreibt die 32 Rohbits eines Floats (verlustfrei). | `value`: Wert | – | – |
| `int finish()` | Schreibt angefangene Bytes aus; danach liegt die Nachricht vollständig in `buffer()`. | – | Länge in Bytes | `IllegalStateException`: wenn der Puffer voll ist |
| `long bitsWritten()` | Anzahl geschriebener Bits. | – | Bits | – |
| `byte[] buffer()` | Zugrunde liegender Puffer. | – | Puffer | – |
| `static long quantize(float value, float min, float max, int bits)` | Quantisiert einen Float auf `bits` Bits über `[min, max]` (gerundet, geklemmt, NaN → min). | `value`: Wert<br>`min`: Untergrenze<br>`max`: Obergrenze<br>`bits`: Bits `[1, 32]` | quantisierter Wert | – |
| `static float dequantize(long quantized, float min, float max, int bits)` | Rekonstruiert einen quantisierten Float. | `quantized`: quantisierter Wert<br>`min`: Untergrenze<br>`max`: Obergrenze<br>`bits`: Bits `[1, 32]` | Wert | – |

## `CongestionController`

```text
final class CongestionController
```

Bandbreiten- und Staukontrolle je Verbindung (`#5032`): vergibt ein Sende-Budget mit BBR-ähnlicher Schätzung (vereinfachtes BBRv1) und priorisiert Pakete nach Kanal. Schätzung: Aus jeder Bestätigung wird eine Auslieferungsrate nach dem BBR-Verfahren abgeleitet (`Δ ausgelieferte Bytes / Δ Zeit` seit dem Sendezeitpunkt des bestätigten Pakets); der Engpass `btlBw` ist das Maximum über die letzten `{@value #BW_ROUNDS}` Round-Trips (Proben aus anwendungsbegrenzten Phasen zählen nur, wenn sie den Wert erhöhen), `minRtt` das Minimum über `Config#minRttWindowMillis()`. Phasen: `Mode#STARTUP` (Pacing-Gain 2,885, bis die Rate drei Round-Trips lang nicht mehr um 25 % wächst), `Mode#DRAIN` (Rückstau abbauen) und `Mode#PROBE_BW` (Gain-Zyklus 1,25 · 0,75 · 1 × 6, je `minRtt`; die 0,75-Phase endet erst, wenn der Rückstau abgebaut ist; alle `Config#minRttWindowMillis()` kurz `Mode#PROBE_RTT`, damit ein Standrückstau `minRtt` nicht dauerhaft verfälscht). Budget: `poll(long)` liefert nur dann ein Paket, wenn (a) das Pacing-Guthaben (`Rate = Gain · btlBw`, Burst höchstens zwei Pakete bzw. 4 ms) reicht und (b) die Bytes in der Luft unter dem Fenster `max(4 Pakete, 1,25 · btlBw · minRtt + 2 Pakete)` bleiben. Dadurch wächst die Warteschlange am Engpass nicht über etwa einen Bruchteil des Bandbreite-Verzögerungs-Produkts, Verlust bleibt klein und die Latenz stabil. Verluste werden aus Lücken der Bestätigungen (Schwelle `{@value #REORDER_THRESHOLD}` Pakete) und per Timeout erkannt, die Rate selbst reagiert (wie BBRv1) nicht auf Verlust. Priorisierung: Pakete werden je Kanal (`0` = höchste Priorität) eingereiht; `poll(long)` entnimmt strikt nach Priorität. Nicht thread-sicher; die Zeit ist die vom Aufrufer übergebene (virtuelle) Millisekundenzeit.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CongestionController(CongestionController.Config config)` | Erzeugt einen Controller. | `config`: Konfiguration | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void submit(int channel, byte[] payload)` | Reiht ein Paket in einen Kanal ein. | `channel`: Kanal `0 … channels-1` (0 = höchste Priorität)<br>`payload`: Nutzdaten (nicht kopiert) | – | `IllegalArgumentException`: bei ungültigem Kanal oder Paket größer als `Config#maxPacketBytes()` |
| `CongestionController.Packet poll(long nowMillis)` | Entnimmt das nächste Paket höchster Priorität, falls das Sende-Budget es erlaubt. | `nowMillis`: aktuelle Zeit | Paket oder `null`, wenn nichts eingereiht ist oder das Budget (Pacing/Fenster) erschöpft ist | – |
| `void onAck(long sequence, long nowMillis)` | Meldet die Bestätigung eines gesendeten Pakets. | `sequence`: Sequenznummer aus `Packet#sequence()`<br>`nowMillis`: aktuelle Zeit | – | – |
| `CongestionController.Mode mode()` | Aktuelle Phase. | – | Phase | – |
| `double bottleneckBytesPerSecond()` | Geschätzte Engpassrate in Bytes pro Sekunde (`0` vor der ersten Messung). | – | Rate | – |
| `double minRttMillis()` | Minimale gemessene Round-Trip-Zeit in Millisekunden (`0` vor der ersten Messung). | – | RTT | – |
| `double srttMillis()` | Geglättete Round-Trip-Zeit in Millisekunden. | – | SRTT | – |
| `double latestRttMillis()` | Zuletzt gemessene Round-Trip-Zeit in Millisekunden. | – | RTT | – |
| `double pacingRateBytesPerSecond()` | Aktuelle Pacing-Rate in Bytes pro Sekunde. | – | Rate | – |
| `long cwndBytes()` | Sendefenster in Bytes. | – | Fenster | – |
| `long inFlightBytes()` | Bytes in der Luft (gesendet, weder bestätigt noch als verloren erkannt). | – | Bytes | – |
| `long sentPackets()` | Anzahl freigegebener Pakete. | – | Anzahl | – |
| `long ackedPackets()` | Anzahl bestätigter Pakete. | – | Anzahl | – |
| `long lostPackets()` | Anzahl als verloren erkannter Pakete. | – | Anzahl | – |
| `int queued(int channel)` | Anzahl eingereihter, noch nicht freigegebener Pakete eines Kanals. | `channel`: Kanal | Anzahl | – |

## `CongestionController.Config`

```text
static final record CongestionController.Config
```

Konfiguration.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `channels` | `int` | Anzahl der Prioritätskanäle (0 = höchste Priorität) |
| `maxPacketBytes` | `int` | größtes Paket in Bytes (Mindestfenster = 4 Pakete) |
| `initialRateBytesPerSec` | `long` | Startrate vor der ersten Messung |
| `minRttWindowMillis` | `long` | Fenster der `minRtt`-Schätzung |
| `minRtoMillis` | `long` | Untergrenze des Timeouts für die Verlusterkennung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Config(int channels, int maxPacketBytes, long initialRateBytesPerSec, long minRttWindowMillis, long minRtoMillis)` | Validiert die Konfiguration. | `channels`<br>`maxPacketBytes`<br>`initialRateBytesPerSec`<br>`minRttWindowMillis`<br>`minRtoMillis` | `IllegalArgumentException`: bei ungültigen Werten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CongestionController.Config defaults()` | Standard: 3 Kanäle, 1200-Byte-Pakete, 16 kB/s Startrate, 10 s `minRtt`-Fenster, 200 ms Mindest-RTO. | – | Konfiguration | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int channels()` | – | – | – | – |
| `int maxPacketBytes()` | – | – | – | – |
| `long initialRateBytesPerSec()` | – | – | – | – |
| `long minRttWindowMillis()` | – | – | – | – |
| `long minRtoMillis()` | – | – | – | – |

## `CongestionController.Mode`

```text
static final enum CongestionController.Mode
```

Phase der Schätzung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `STARTUP` | Exponentielles Hochfahren der Rate. |
| `DRAIN` | Abbau des in der Startphase aufgebauten Rückstaus. |
| `PROBE_BW` | Stationäre Phase mit periodischem Sondieren. |
| `PROBE_RTT` | Kurzes Entleeren der Leitung (4 Pakete in der Luft), um `minRtt` ohne Rückstau neu zu messen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CongestionController.Mode[] values()` | – | – | – | – |
| `static CongestionController.Mode valueOf(String name)` | – | `name` | – | – |

## `CongestionController.Packet`

```text
static final record CongestionController.Packet
```

Zum Senden freigegebenes Paket.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `sequence` | `long` | Sequenznummer (für `onAck(long, long)`) |
| `channel` | `int` | Kanal |
| `payload` | `byte[]` | Nutzdaten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Packet(long sequence, int channel, byte[] payload)` | – | `sequence`<br>`channel`<br>`payload` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long sequence()` | – | – | – | – |
| `int channel()` | – | – | – | – |
| `byte[] payload()` | – | – | – | – |

## `ConnectHandshake`

```text
final class ConnectHandshake
```

Drei-Wege-Verbindungs-Handshake mit zustandslosem Server-Challenge-Token (`#5028`). Ablauf: `REQUEST` (Client, auf `MIN_REQUEST_BYTES` aufgefüllt) → `CHALLENGE` (Server, 29 Byte, enthält ein HMAC-Token über Absenderadresse, Client-Salt, Client-Schlüssel und Zeitfenster) → `RESPONSE` (Client, wieder aufgefüllt, echot das Token) → `ACCEPT` (Server, enthält den X25519-Schlüssel des Servers). Der Server hält vor dem gültigen Token keinen Zustand. Gegen IP-Spoofing und Amplification gilt: Anfragen unter `MIN_REQUEST_BYTES` werden ignoriert, und keine Antwort ist je größer als das auslösende Datagramm (harte Schranke in `Server#onDatagram`). Eine Protokollversions-Abweichung wird mit einem 3-Byte-`DENIED` beantwortet. Nach dem Handshake besitzen beide Seiten ein `PacketCrypto`. Adressen sind opake Zeichenketten (z. B. `"10.0.0.1:4000"`). Nicht thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PROTOCOL_VERSION` | `int` | `1` | Aktuelle Protokollversion. |
| `MIN_REQUEST_BYTES` | `int` | `1200` | Mindestgröße von REQUEST und RESPONSE (Auffüllung gegen Amplification). |

## `ConnectHandshake.Client`

```text
static final class ConnectHandshake.Client
```

Client-Zustandsautomat.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Client(int version, SecureRandom random)` | Erzeugt einen Client. | `version`: Protokollversion<br>`random`: Zufallsquelle für das Salz | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] connectRequest()` | Erste Nachricht des Handshakes. | – | aufgefülltes REQUEST-Datagramm | – |
| `byte[] onDatagram(byte[] data, int length)` | Verarbeitet eine Server-Nachricht. | `data`: Datagramm<br>`length`: Länge | nächstes zu sendendes Datagramm oder `null` | – |
| `boolean isConnected()` | Gibt an, ob der Handshake abgeschlossen ist. | – | `true` nach gültigem ACCEPT | – |
| `boolean isDenied()` | Gibt an, ob der Server die Verbindung abgelehnt hat. | – | `true` bei DENIED (Versionskonflikt) | – |
| `int serverVersion()` | Vom Server genannte Protokollversion bei DENIED. | – | Version oder 0 | – |
| `PacketCrypto crypto()` | Kryptokontext der Verbindung. | – | Kontext oder `null` vor Abschluss | – |

## `ConnectHandshake.Server`

```text
static final class ConnectHandshake.Server
```

Server-Zustandsautomat.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Server(int version, int maxConnections, long windowMillis, SecureRandom random)` | Erzeugt einen Server. | `version`: akzeptierte Protokollversion<br>`maxConnections`: maximale Zahl gleichzeitiger Sitzungen<br>`windowMillis`: Gültigkeitsfenster der Challenge-Token (ein Token gilt im aktuellen und im vorherigen Fenster)<br>`random`: Zufallsquelle (Geheimnis, Schlüssel, Verbindungs-IDs) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] onDatagram(String from, byte[] data, int length, long nowMillis)` | Verarbeitet ein eingehendes Datagramm. | `from`: Absenderadresse<br>`data`: Datagramm<br>`length`: Länge in Bytes<br>`nowMillis`: aktuelle Zeit in Millisekunden | Antwort (nie länger als `length`) oder `null`, wenn keine Antwort erfolgt | – |
| `ConnectHandshake.Session session(String from)` | Sitzung zu einer Adresse. | `from`: Adresse | Sitzung oder `null` | – |
| `void remove(String from)` | Entfernt die Sitzung einer Adresse (Verbindungsende). | `from`: Adresse | – | – |
| `long bytesReceived()` | Gesamtzahl empfangener Bytes. | – | Bytes | – |
| `long bytesSent()` | Gesamtzahl gesendeter Bytes. | – | Bytes | – |
| `long challengesSent()` | Gesendete Challenges. | – | Anzahl | – |
| `long acceptedConnections()` | Aufgebaute Sitzungen. | – | Anzahl | – |
| `long deniedVersion()` | Wegen Versionskonflikt abgelehnte Anfragen. | – | Anzahl | – |
| `long droppedDatagrams()` | Unbeantwortet verworfene Datagramme. | – | Anzahl | – |

## `ConnectHandshake.Session`

```text
static final class ConnectHandshake.Session
```

Server-seitige Verbindung nach erfolgreichem Handshake.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long connectionId()` | Verbindungskennung. | – | zufällige 64-Bit-ID | – |
| `PacketCrypto crypto()` | Kryptokontext der Verbindung. | – | Kontext (Server sendet mit Server→Client-Schlüssel) | – |

## `ConnectionLifecycle`

```text
final class ConnectionLifecycle
```

Verbindungs-Lebenszyklus (`#5047`): Zustandsmaschine `State#CONNECTING` → `State#CONNECTED` → `State#DISCONNECTING` → `State#DISCONNECTED` mit Keepalives, Timeout-Erkennung, sauberem Trennen mit Grund-Codes (`Reason`) und Reconnect-Fenster. Eigenes kleines Protokoll über einen `DatagramLink` (Paket = `u8 Typ · u32 Sitzungs-ID · Nutzlast`): `HELLO`/`HELLO_ACK` (Verbindungsaufbau), `KEEPALIVE`, `DISCONNECT` (mit `u8` Grund) und `DISCONNECT_ACK`. Pakete mit fremder Sitzungs-ID werden verworfen. Jedes gültige Paket zählt als Lebenszeichen; wer ohnehin Nutzdaten über einen anderen Pfad empfängt, meldet das mit `notifyActivity(long)`. Bleibt in `CONNECTED` länger als `Config#timeoutMillis()` jedes Lebenszeichen aus (Kabel gezogen), wechselt die Maschine nach `DISCONNECTED` mit Grund `Reason#TIMEOUT`. Reconnect-Fenster: Nach einem `TIMEOUT` bleibt die Sitzung `Config#reconnectWindowMillis()` lang wiederaufnehmbar: `reconnect(long)` startet den Aufbau mit derselben Sitzungs-ID neu; die Gegenstelle nimmt ein `HELLO` derselben Sitzung innerhalb des Fensters (auch aus `DISCONNECTED`) an. Danach ist die Sitzung abgelaufen. Zeit ist die vom Aufrufer übergebene (virtuelle) Millisekundenzeit; nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ConnectionLifecycle(DatagramLink link, int sessionId, ConnectionLifecycle.Config config, ConnectionLifecycle.Listener listener)` | Erzeugt eine Maschine im Zustand `State#DISCONNECTED`. | `link`: Link zur Gegenstelle (gehört der Maschine; sie liest ihn in `update(long)`)<br>`sessionId`: gemeinsame Sitzungs-ID beider Seiten (z. B. aus dem Handshake)<br>`config`: Zeitkonfiguration<br>`listener`: Empfänger der Zustandswechsel oder `null` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void connect(long nowMillis)` | Startet den Verbindungsaufbau aktiv (HELLO wird gesendet, Abbruch nach dem Aufbau-Timeout). | `nowMillis`: aktuelle Zeit | – | – |
| `void listen(long nowMillis)` | Wartet passiv auf das HELLO der Gegenstelle (kein Aufbau-Timeout). | `nowMillis`: aktuelle Zeit | – | – |
| `boolean canReconnect(long nowMillis)` | Prüft, ob die Sitzung nach einem `Reason#TIMEOUT` noch wiederaufnehmbar ist. | `nowMillis`: aktuelle Zeit | `true` innerhalb des Reconnect-Fensters | – |
| `boolean reconnect(long nowMillis)` | Nimmt die Sitzung nach einem Timeout innerhalb des Reconnect-Fensters wieder auf (aktiver Aufbau mit derselben Sitzungs-ID). | `nowMillis`: aktuelle Zeit | `true`, wenn der Aufbau gestartet wurde; `false` bei abgelaufenem Fenster | – |
| `void disconnect(ConnectionLifecycle.Reason why, long nowMillis)` | Trennt sauber: sendet DISCONNECT mit Grund und wartet auf die Bestätigung. | `why`: Grund (nicht `Reason#NONE` und nicht `Reason#TIMEOUT`)<br>`nowMillis`: aktuelle Zeit | – | – |
| `void notifyActivity(long nowMillis)` | Meldet ein Lebenszeichen der Gegenstelle, das nicht über diesen Link kam. | `nowMillis`: aktuelle Zeit | – | – |
| `void update(long nowMillis)` | Verarbeitet eingehende Pakete und Zeitgeber (Keepalive, Timeouts, Wiederholungen). | `nowMillis`: aktuelle Zeit | – | – |
| `ConnectionLifecycle.State state()` | Aktueller Zustand. | – | Zustand | – |
| `ConnectionLifecycle.Reason reason()` | Grund des letzten Verbindungsendes (`Reason#NONE`, solange nicht `DISCONNECTED`). | – | Grund | – |
| `boolean initiatedRemotely()` | Ob die letzte Trennung von der Gegenstelle ausging. | – | `true` bei `DISCONNECT` der Gegenstelle | – |
| `long stateSinceMillis()` | Zeitpunkt des letzten Zustandswechsels. | – | Zeit in ms | – |
| `long lastReceiveMillis()` | Zeitpunkt des letzten Lebenszeichens der Gegenstelle. | – | Zeit in ms | – |
| `long keepalivesSent()` | Anzahl gesendeter Keepalives. | – | Anzahl | – |
| `long keepalivesReceived()` | Anzahl empfangener Keepalives. | – | Anzahl | – |
| `long reconnects()` | Anzahl erfolgreicher Wiederaufnahmen innerhalb des Reconnect-Fensters. | – | Anzahl | – |

## `ConnectionLifecycle.Config`

```text
static final record ConnectionLifecycle.Config
```

Zeitkonfiguration.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `helloIntervalMillis` | `long` | Wiederholabstand von HELLO beim Aufbau |
| `connectTimeoutMillis` | `long` | Abbruch des Aufbaus ohne Antwort (aktive Seite) |
| `keepaliveIntervalMillis` | `long` | maximale Sendepause, bevor ein Keepalive gesendet wird |
| `timeoutMillis` | `long` | Zeit ohne Lebenszeichen bis `Reason#TIMEOUT` |
| `disconnectRetryMillis` | `long` | Wiederholabstand von DISCONNECT |
| `disconnectTimeoutMillis` | `long` | Wartezeit auf DISCONNECT\_ACK, danach gilt die Trennung als vollzogen |
| `reconnectWindowMillis` | `long` | Dauer der Wiederaufnahme-Möglichkeit nach `Reason#TIMEOUT` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Config(long helloIntervalMillis, long connectTimeoutMillis, long keepaliveIntervalMillis, long timeoutMillis, long disconnectRetryMillis, long disconnectTimeoutMillis, long reconnectWindowMillis)` | Validiert die Konfiguration. | `helloIntervalMillis`<br>`connectTimeoutMillis`<br>`keepaliveIntervalMillis`<br>`timeoutMillis`<br>`disconnectRetryMillis`<br>`disconnectTimeoutMillis`<br>`reconnectWindowMillis` | `IllegalArgumentException`: bei nicht positiven Zeiten oder Keepalive-Intervall ≥ Timeout |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ConnectionLifecycle.Config defaults()` | Standard: HELLO alle 250 ms, Aufbau-Timeout 5 s, Keepalive nach 1 s, Timeout 5 s, DISCONNECT alle 100 ms für höchstens 1 s, Reconnect-Fenster 30 s. | – | Konfiguration | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long helloIntervalMillis()` | – | – | – | – |
| `long connectTimeoutMillis()` | – | – | – | – |
| `long keepaliveIntervalMillis()` | – | – | – | – |
| `long timeoutMillis()` | – | – | – | – |
| `long disconnectRetryMillis()` | – | – | – | – |
| `long disconnectTimeoutMillis()` | – | – | – | – |
| `long reconnectWindowMillis()` | – | – | – | – |

## `ConnectionLifecycle.Listener`

```text
static interface ConnectionLifecycle.Listener
```

Empfänger von Zustandswechseln.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onStateChanged(ConnectionLifecycle.State from, ConnectionLifecycle.State to, ConnectionLifecycle.Reason reason)` | Wird bei jedem Zustandswechsel gerufen. | `from`: alter Zustand<br>`to`: neuer Zustand<br>`reason`: Grund (bei `DISCONNECTED`, sonst `Reason#NONE`) | – | – |

## `ConnectionLifecycle.Reason`

```text
static final enum ConnectionLifecycle.Reason
```

Grund eines Verbindungsendes; `code()` wird beim Trennen übertragen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | Noch kein Ende. |
| `NORMAL` | Reguläres Trennen auf Wunsch einer Seite. |
| `TIMEOUT` | Keine Lebenszeichen innerhalb des Timeouts. |
| `CONNECT_TIMEOUT` | Verbindungsaufbau blieb unbeantwortet. |
| `KICKED` | Von der Gegenstelle ausgeschlossen. |
| `ERROR` | Protokoll- oder Anwendungsfehler. |
| `SHUTDOWN` | Gegenstelle fährt herunter. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ConnectionLifecycle.Reason[] values()` | – | – | – | – |
| `static ConnectionLifecycle.Reason valueOf(String name)` | – | `name` | – | – |
| `int code()` | Numerischer Code auf der Leitung. | – | Code | – |
| `static ConnectionLifecycle.Reason fromCode(int code)` | Sucht den Grund zu einem Code. | `code`: Code | Grund; `ERROR` bei unbekanntem Code | – |

## `ConnectionLifecycle.State`

```text
static final enum ConnectionLifecycle.State
```

Zustand der Verbindung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CONNECTING` | Aufbau läuft (HELLO wird gesendet oder erwartet). |
| `CONNECTED` | Verbunden, Keepalives laufen. |
| `DISCONNECTING` | Lokales Trennen läuft, wartet auf die Bestätigung der Gegenstelle. |
| `DISCONNECTED` | Getrennt (siehe `ConnectionLifecycle#reason()`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ConnectionLifecycle.State[] values()` | – | – | – | – |
| `static ConnectionLifecycle.State valueOf(String name)` | – | `name` | – | – |

## `ConnectionStats`

```text
final class ConnectionStats
```

Verbindungsqualitäts-Metriken (`#5046`): RTT, Jitter, Paketverlust, Bandbreite und Paketduplikate einer Verbindung als gleitende Statistik über ein Zeitfenster (Ring aus Zeit-Eimern) für HUD und Telemetrie. Sendeseite: `onSent(long, int, long)` merkt sich ein Paket; `onAck(long, long)` liefert eine RTT-Probe; ein Paket ohne Bestätigung nach `Config#lossTimeoutMillis()` gilt als verloren (`update(long)` bzw. jede Abfrage löst das auf). Empfangsseite: `onReceived(long, int, long)` erkennt Duplikate über ein Sequenzfenster von 1024 Paketen und Verlust über Lücken: eine Sequenznummer gilt erst als verloren, wenn die höchste gesehene Nummer mehr als `Config#reorderWindow()` darüber liegt (Toleranz gegen Umordnung). Sequenznummern sind aufsteigende 64-Bit-Zähler (ohne Überlauf); ein Sprung um mehr als 512 setzt die Empfangsverfolgung zurück. Definitionen: RTT = Mittel der Proben im Fenster; Jitter = Standardabweichung der RTT-Proben im Fenster; Verlust = verloren / (verloren + bestätigt bzw. empfangen) der im Fenster aufgelösten Pakete; Duplikatrate = Duplikate / eindeutige Pakete; Bandbreite = Bytes im Fenster / tatsächlich abgedeckte Zeitspanne. Zeit ist die vom Aufrufer übergebene (virtuelle) Millisekundenzeit und muss nicht fallend sein. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ConnectionStats(ConnectionStats.Config config)` | Erzeugt eine Statistik. | `config`: Konfiguration | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onSent(long sequence, int bytes, long nowMillis)` | Meldet ein gesendetes Paket. | `sequence`: Sequenznummer (eindeutig je Verbindung)<br>`bytes`: Größe auf der Leitung in Bytes<br>`nowMillis`: aktuelle Zeit | – | – |
| `void onAck(long sequence, long nowMillis)` | Meldet die Bestätigung eines gesendeten Pakets (liefert eine RTT-Probe). Unbekannte oder bereits bestätigte/als verloren gewertete Sequenzen werden ignoriert. | `sequence`: bestätigte Sequenznummer<br>`nowMillis`: aktuelle Zeit | – | – |
| `void onReceived(long sequence, int bytes, long nowMillis)` | Meldet ein empfangenes Paket (auch Duplikate zählen für die Bandbreite). | `sequence`: Sequenznummer des Absenders<br>`bytes`: Größe auf der Leitung in Bytes<br>`nowMillis`: aktuelle Zeit | – | – |
| `void update(long nowMillis)` | Wertet überfällige Bestätigungen als Verlust; wird von allen Abfragen und Meldungen automatisch aufgerufen, kann aber auch zyklisch gerufen werden. | `nowMillis`: aktuelle Zeit | – | – |
| `double rttMillis()` | Mittlere Umlaufzeit im Fenster. | – | RTT in ms oder `NaN` ohne Probe | – |
| `double lastRttMillis()` | Zuletzt gemessene RTT-Probe. | – | RTT in ms oder `NaN` | – |
| `double jitterMillis()` | Jitter als Standardabweichung der RTT-Proben im Fenster. | – | Jitter in ms oder `NaN` ohne Probe | – |
| `double sendLossRate()` | Verlustrate der gesendeten Pakete (ACK-basiert). | – | Anteil `[0, 1]` oder `NaN` ohne aufgelöste Pakete | – |
| `double receiveLossRate()` | Verlustrate der empfangenen Pakete (Lücken in der Sequenz). | – | Anteil `[0, 1]` oder `NaN` ohne aufgelöste Pakete | – |
| `double duplicateRate()` | Duplikatrate der empfangenen Pakete (Duplikate je eindeutigem Paket). | – | Verhältnis oder `NaN` ohne Empfang | – |
| `double inBytesPerSecond()` | Eingehende Bandbreite im Fenster. | – | Bytes pro Sekunde | – |
| `double outBytesPerSecond()` | Ausgehende Bandbreite im Fenster. | – | Bytes pro Sekunde | – |
| `long totalSent()` | Gesamtzahl gesendeter Pakete seit Beginn. | – | Anzahl | – |
| `long totalAcked()` | Gesamtzahl bestätigter Pakete seit Beginn. | – | Anzahl | – |
| `long totalLost()` | Gesamtzahl als verloren gewerteter gesendeter Pakete seit Beginn. | – | Anzahl | – |
| `long totalReceived()` | Gesamtzahl empfangener Pakete (inkl. Duplikate) seit Beginn. | – | Anzahl | – |
| `long totalDuplicates()` | Gesamtzahl erkannter Duplikate seit Beginn. | – | Anzahl | – |
| `ConnectionStats.Config config()` | Konfiguration dieser Statistik. | – | Konfiguration | – |

## `ConnectionStats.Config`

```text
static final record ConnectionStats.Config
```

Konfiguration.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `windowMillis` | `long` | Länge des gleitenden Fensters |
| `bucketMillis` | `long` | Breite eines Zeit-Eimers (Auflösung des Fensters) |
| `lossTimeoutMillis` | `long` | Wartezeit auf eine Bestätigung, danach gilt ein gesendetes Paket als verloren |
| `reorderWindow` | `int` | Toleranz gegen Umordnung auf der Empfangsseite in Paketen (`1 … 512`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Config(long windowMillis, long bucketMillis, long lossTimeoutMillis, int reorderWindow)` | Validiert die Konfiguration. | `windowMillis`<br>`bucketMillis`<br>`lossTimeoutMillis`<br>`reorderWindow` | `IllegalArgumentException`: bei nicht positiven Werten oder einem Fenster unter zwei Eimern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ConnectionStats.Config defaults()` | Standard: Fenster 10 s in 100-ms-Eimern, Verlust nach 2 s ohne ACK, Umordnungstoleranz 64. | – | Konfiguration | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long windowMillis()` | – | – | – | – |
| `long bucketMillis()` | – | – | – | – |
| `long lossTimeoutMillis()` | – | – | – | – |
| `int reorderWindow()` | – | – | – | – |

## `DatagramLink`

```text
interface DatagramLink extends AutoCloseable
```

Paket-Transport-SPI unter `KagTransport` (`#5022`): verbindungsorientierter, unzuverlässiger Datagramm-Kanal zu genau einer Gegenstelle. Implementierungen: `UdpDatagramLink` (echter `java.nio.channels.DatagramChannel`), `LoopbackDatagramLink` (In-Memory) und `SimulatedNetworkLink` (Paketverlust/Latenz/Jitter als Dekorator).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void send(byte[] data, int length, long nowMillis)` | Sendet ein Datagramm (darf verloren gehen, dupliziert oder umgeordnet werden). | `data`: Puffer<br>`length`: Länge ab Index 0<br>`nowMillis`: aktuelle (ggf. virtuelle) Zeit in Millisekunden | – | – |
| `int receive(byte[] dst, long nowMillis)` | Empfängt höchstens ein Datagramm, ohne zu blockieren. | `dst`: Zielpuffer (ab Index 0)<br>`nowMillis`: aktuelle (ggf. virtuelle) Zeit in Millisekunden | Länge des Datagramms oder `-1`, wenn keines anliegt | – |
| `void close()` | Schließt den Link; weitere Aufrufe sind wirkungslos. | – | – | – |

## `DurableEventQueue`

```text
final class DurableEventQueue implements AutoCloseable
```

Dauerhafte, offline-first Ereigniswarteschlange mit begrenzter Journal-Datei (`#5825`). Jedes Ereignis erhält eine monoton steigende Sequenznummer und wird als CRC-gesicherter Datensatz an ein Append-only-Journal angehängt. `pump(long)` sendet unbestätigte Ereignisse gebündelt über den `BatchSender`; erst nach erfolgreichem Versand wird ein Bestätigungsdatensatz (`ACK`) geschrieben, so dass ein bestätigtes Ereignis nie erneut gesendet wird. Fehlgeschlagene Versuche werden mit exponentiellem Backoff und „Full Jitter“ (`delay = random(0, min(max, base·2^n))`) wiederholt. Das Journal wird kompaktiert, sobald bestätigte Datensätze die Hälfte belegen, und ist hart auf `Config#maxJournalBytes()` begrenzt: ein Ereignis, das die Grenze überschreiten würde, wird abgelehnt (`enqueue(byte[], long)` liefert `-1`). Beim Öffnen wird das Journal wiedergegeben; ein abgerissener letzter Datensatz (CRC- oder Längenfehler nach einem Absturz) wird abgeschnitten. Die Zeit ist virtuell (`nowMillis`), damit Tests 24 h Offline-Betrieb deterministisch simulieren können. Die Klasse ist nicht thread-sicher.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DurableEventQueue open(Path journal, DurableEventQueue.Config config, DurableEventQueue.BatchSender sender, long seed)` | Öffnet (oder erzeugt) eine Warteschlange und spielt ein vorhandenes Journal wieder ein. | `journal`: Pfad der Journal-Datei<br>`config`: Konfiguration<br>`sender`: Versand-SPI<br>`seed`: Seed des Jitter-Zufalls | geöffnete Warteschlange | `IOException`: bei Dateifehlern |
| `long enqueue(byte[] payload, long nowMillis)` | Hängt ein Ereignis dauerhaft an. | `payload`: Nutzdaten (werden kopiert)<br>`nowMillis`: aktuelle (virtuelle) Zeit | vergebene Sequenznummer oder `-1`, wenn die Journal-Grenze überschritten würde | `IOException`: bei Schreibfehlern |
| `int pump(long nowMillis)` | Versucht – sofern der Backoff es erlaubt – einen Stapel zu senden. | `nowMillis`: aktuelle (virtuelle) Zeit | Anzahl zugestellter Ereignisse (0 bei Backoff, leerer Warteschlange oder Fehler) | `IOException`: bei Journal-Schreibfehlern (nicht bei Versandfehlern) |
| `long backoffCeilingMillis(int attempt)` | Obere Grenze (ohne Jitter) des Backoffs für einen Fehlversuch. | `attempt`: Anzahl aufeinanderfolgender Fehlversuche (≥ 1) | `min(max, base·2^(attempt-1))` | – |
| `int pendingCount()` | Anzahl noch nicht zugestellter Ereignisse. | – | ausstehende Ereignisse | – |
| `long journalSizeBytes()` | Aktuelle Größe der Journal-Datei. | – | Bytes | `IOException`: bei Dateifehlern |
| `long maxObservedJournalBytes()` | Größte je beobachtete Journal-Größe seit dem Öffnen. | – | Bytes | – |
| `long nextAttemptAtMillis()` | Zeitpunkt, ab dem `pump(long)` den nächsten Versand versucht. | – | virtuelle Zeit in Millisekunden | – |
| `int failedAttempts()` | Aufeinanderfolgende Fehlversuche seit dem letzten Erfolg. | – | Fehlversuche | – |
| `long deliveredCount()` | In dieser Sitzung zugestellte Ereignisse. | – | Anzahl | – |
| `long rejectedCount()` | Wegen der Journal-Grenze abgelehnte Ereignisse. | – | Anzahl | – |
| `long sendAttempts()` | Versandversuche (erfolgreich und fehlgeschlagen) in dieser Sitzung. | – | Anzahl | – |
| `long compactions()` | Durchgeführte Kompaktierungen in dieser Sitzung. | – | Anzahl | – |
| `long ackedThrough()` | Höchste bestätigte Sequenznummer. | – | Sequenz (0 = keine) | – |
| `void close()` | Schließt die Journal-Datei. | – | – | `IOException`: bei Dateifehlern |

## `DurableEventQueue.BatchSender`

```text
static interface DurableEventQueue.BatchSender
```

SPI: liefert einen Stapel an die Gegenstelle aus.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void send(List<DurableEventQueue.Entry> batch)` | Sendet einen Stapel; kehrt nur bei vollständigem Erfolg normal zurück. | `batch`: Ereignisse in Sequenzreihenfolge | – | `IOException`: wenn der Versand fehlschlägt (z. B. offline) |

## `DurableEventQueue.Config`

```text
static final record DurableEventQueue.Config
```

Konfiguration der Warteschlange.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `maxJournalBytes` | `long` | harte Obergrenze der Journal-Datei in Bytes |
| `maxBatchSize` | `int` | maximale Ereignisse je Versand |
| `baseDelayMillis` | `long` | Basisverzögerung des Backoffs |
| `maxDelayMillis` | `long` | Obergrenze des Backoffs |
| `syncOnWrite` | `boolean` | `true` = `force` nach jedem Schreiben |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Config(long maxJournalBytes, int maxBatchSize, long baseDelayMillis, long maxDelayMillis, boolean syncOnWrite)` | Validiert die Konfiguration. | `maxJournalBytes`<br>`maxBatchSize`<br>`baseDelayMillis`<br>`maxDelayMillis`<br>`syncOnWrite` | `IllegalArgumentException`: bei ungültigen Werten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DurableEventQueue.Config defaults()` | Standardwerte: 5 MB Journal, 200 Ereignisse je Stapel, 1 s bis 5 min Backoff, Sync nach jedem Schreiben. | – | Standardkonfiguration | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long maxJournalBytes()` | – | – | – | – |
| `int maxBatchSize()` | – | – | – | – |
| `long baseDelayMillis()` | – | – | – | – |
| `long maxDelayMillis()` | – | – | – | – |
| `boolean syncOnWrite()` | – | – | – | – |

## `DurableEventQueue.Entry`

```text
static final record DurableEventQueue.Entry
```

Ein Ereignis der Warteschlange.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `sequence` | `long` | eindeutige, monoton steigende Sequenznummer (Idempotenz-Schlüssel) |
| `payload` | `byte[]` | Nutzdaten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Entry(long sequence, byte[] payload)` | – | `sequence`<br>`payload` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long sequence()` | – | – | – | – |
| `byte[] payload()` | – | – | – | – |

## `KagTransport`

```text
final class KagTransport implements AutoCloseable
```

UDP-Transportschicht mit Reliability-Kanälen (`#5022`): eigenes Protokoll über einem `DatagramLink` (produktiv `UdpDatagramLink` auf `DatagramChannel`) mit drei Kanälen – `Channel#UNRELIABLE`, `Channel#RELIABLE_ORDERED` und `Channel#RELIABLE_UNORDERED`. Paketformat (Big-Endian): `u16 protocolId 'KG' · u16 packetSeq · u8 flags · u16 ack · u32 ackBits`, danach Nachrichten `u8 channel · u16 messageSeq · u16 length · payload`. `ack` ist die neueste empfangene Paketsequenz der Gegenstelle (nur gültig, wenn Flag-Bit 0 gesetzt ist), Bit `i` von `ackBits` bestätigt `ack - 1 - i` (Selective-ACK über 33 Pakete). Alle Sequenznummern sind 16 Bit breit und werden per Wraparound-Vergleich (`sequenceGreaterThan(int, int)`) verglichen. Reliability: Jede Reliable-Nachricht bleibt im Sendefenster (`WINDOW` Nachrichten je Kanal), bis ein Paket, das sie enthielt, bestätigt wurde; unbestätigte Nachrichten werden nach Ablauf des RTO in neuen Paketen wiederholt. Pakete selbst werden nie wiederholt, daher ist jede RTT-Probe eindeutig (Karn). Die RTT-Schätzung folgt RFC 6298 (SRTT/RTTVAR mit α = 1/8, β = 1/4, `RTO = SRTT + max(G, 4·RTTVAR)`, Begrenzung auf `[minRto, maxRto]`, exponentieller Backoff bei Timeout-Wiederholungen). Nur Pakete mit Nachrichten lösen ein Bestätigungspaket aus (kein ACK-Ping-Pong). Der Empfänger dedupliziert Pakete (33-Paket-Fenster) und Nachrichten (Fenster je Kanal) und puffert geordnete Nachrichten bis zur Lücke. Nicht thread-sicher; Nachrichten müssen in ein Paket passen (keine Fragmentierung).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PROTOCOL_ID` | `int` | `19271` | Protokollkennung `'K' 'G'`. |
| `HEADER_BYTES` | `int` | `11` | Paketkopf in Bytes. |
| `MESSAGE_HEADER_BYTES` | `int` | `5` | Nachrichtenkopf in Bytes. |
| `WINDOW` | `int` | `1024` | Größe des Sende-/Empfangsfensters je Reliable-Kanal (Nachrichten). |
| `CLOCK_GRANULARITY_MILLIS` | `long` | `1` | Uhren-Granularität `G` nach RFC 6298 in Millisekunden. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `KagTransport(DatagramLink link)` | Erzeugt einen Transport mit Standardkonfiguration. | `link`: Datagramm-Link zur Gegenstelle | – |
| `KagTransport(DatagramLink link, KagTransport.Config config)` | Erzeugt einen Transport. | `link`: Datagramm-Link zur Gegenstelle<br>`config`: Konfiguration | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean sequenceGreaterThan(int a, int b)` | Prüft `a > b` für 16-Bit-Sequenzen mit Wraparound (RFC 1982). | `a`: Sequenz<br>`b`: Sequenz | `true`, wenn `a` neuer als `b` ist | – |
| `static int sequenceDistance(int a, int b)` | Vorzeichenbehafteter Abstand `a - b` zweier 16-Bit-Sequenzen im Bereich `[-32768, 32767]`. | `a`: Sequenz<br>`b`: Sequenz | Abstand | – |
| `void send(KagTransport.Channel channel, byte[] payload)` | Reiht eine Nachricht zum Senden ein (Kopie der Nutzdaten). | `channel`: Kanal<br>`payload`: Nutzdaten (höchstens `maxPayloadBytes()` Bytes) | – | `IllegalArgumentException`: wenn die Nachricht nicht in ein Paket passt |
| `void poll(long nowMillis, KagTransport.MessageHandler handler)` | Empfängt und verarbeitet alle anliegenden Pakete. | `nowMillis`: aktuelle Zeit in Millisekunden<br>`handler`: Empfänger ausgelieferter Nachrichten | – | – |
| `void flush(long nowMillis)` | Sendet fällige Nachrichten (neue und wegen RTO wiederholte) sowie ausstehende Bestätigungen. | `nowMillis`: aktuelle Zeit in Millisekunden | – | – |
| `void update(long nowMillis, KagTransport.MessageHandler handler)` | `poll(long, MessageHandler)` gefolgt von `flush(long)`. | `nowMillis`: aktuelle Zeit in Millisekunden<br>`handler`: Empfänger ausgelieferter Nachrichten | – | – |
| `int pendingReliable()` | Anzahl noch unbestätigter oder noch nicht ins Fenster aufgenommener Reliable-Nachrichten. | – | Anzahl | – |
| `int maxPayloadBytes()` | Maximale Nutzdatengröße einer Nachricht. | – | Bytes | – |
| `double srttMillis()` | Geglättete RTT (SRTT) in Millisekunden; `0` vor der ersten Probe. | – | SRTT | – |
| `double rttVarMillis()` | RTT-Varianz (RTTVAR) in Millisekunden. | – | RTTVAR | – |
| `long rtoMillis()` | Aktueller Retransmission-Timeout in Millisekunden. | – | RTO | – |
| `long rttSamples()` | Anzahl der RTT-Proben. | – | Anzahl | – |
| `long packetsSent()` | Gesendete Pakete. | – | Anzahl | – |
| `long packetsReceived()` | Angenommene (nicht doppelte) Pakete. | – | Anzahl | – |
| `long duplicatePackets()` | Verworfene doppelte oder zu alte Pakete. | – | Anzahl | – |
| `long retransmissions()` | Wiederholte Reliable-Nachrichten. | – | Anzahl | – |
| `int localSequence()` | Nächste lokale Paketsequenz. | – | Sequenz | – |
| `void close()` | – | – | – | – |

## `KagTransport.Channel`

```text
static final enum KagTransport.Channel
```

Übertragungskanäle.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNRELIABLE` | Unzuverlässig, unsortiert, keine Wiederholung. |
| `RELIABLE_ORDERED` | Zuverlässig und in Sendereihenfolge ausgeliefert. |
| `RELIABLE_UNORDERED` | Zuverlässig, Auslieferung sofort bei Ankunft (genau einmal). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static KagTransport.Channel[] values()` | – | – | – | – |
| `static KagTransport.Channel valueOf(String name)` | – | `name` | – | – |

## `KagTransport.Config`

```text
static final record KagTransport.Config
```

Konfiguration.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `maxPacketSize` | `int` | maximale Paketgröße in Bytes (inkl. Kopf) |
| `initialSequence` | `int` | Startwert aller 16-Bit-Sequenzen (zum Testen des Wraparounds) |
| `initialRtoMillis` | `long` | RTO vor der ersten RTT-Probe (RFC 6298: 1 s) |
| `minRtoMillis` | `long` | Untergrenze des RTO |
| `maxRtoMillis` | `long` | Obergrenze des RTO |
| `maxPacketsPerFlush` | `int` | maximale Pakete je `flush(long)` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Config(int maxPacketSize, int initialSequence, long initialRtoMillis, long minRtoMillis, long maxRtoMillis, int maxPacketsPerFlush)` | Validiert die Konfiguration. | `maxPacketSize`<br>`initialSequence`<br>`initialRtoMillis`<br>`minRtoMillis`<br>`maxRtoMillis`<br>`maxPacketsPerFlush` | `IllegalArgumentException`: bei ungültigen Werten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static KagTransport.Config defaults()` | Standardwerte: 1200-Byte-Pakete, Sequenzen ab 0, RTO 1 s initial, 100 ms … 60 s, 64 Pakete je Flush. | – | Konfiguration | – |
| `KagTransport.Config withInitialSequence(int sequence)` | Kopie mit anderem Sequenz-Startwert. | `sequence`: Startwert | Konfiguration | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int maxPacketSize()` | – | – | – | – |
| `int initialSequence()` | – | – | – | – |
| `long initialRtoMillis()` | – | – | – | – |
| `long minRtoMillis()` | – | – | – | – |
| `long maxRtoMillis()` | – | – | – | – |
| `int maxPacketsPerFlush()` | – | – | – | – |

## `KagTransport.MessageHandler`

```text
static interface KagTransport.MessageHandler
```

Empfänger ausgelieferter Nachrichten.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onMessage(KagTransport.Channel channel, byte[] payload)` | Wird je ausgelieferter Nachricht aufgerufen. | `channel`: Kanal<br>`payload`: Nutzdaten (gehört dem Empfänger) | – | – |

## `LobbyService`

```text
final class LobbyService
```

Lobby-Dienst mit Raumverwaltung (`#5040`): Erstellen, Beitreten, Verlassen und Auflisten von Räumen mit Metadaten, optionalem Passwortschutz und Host-Migration. Invarianten (unter einer einzigen Sperre gehalten, daher auch bei parallelen Aufrufen von tausenden Clients konsistent): jeder Client ist in höchstens einem Raum; ein Raum hat 1 bis `maxPlayers` Mitglieder und einen Host, der Mitglied ist; ein leerer Raum wird sofort entfernt; `roomCount()` entspricht stets der Zahl existierender Räume (`createdRooms()` − `removedRooms()`), `playerCount()` der Summe aller Mitglieder. Host-Migration: verlässt der Host den Raum, wird das am längsten anwesende Mitglied (Beitrittsreihenfolge) neuer Host; `hostMigrations()` zählt das. Passwörter werden nie im Klartext gehalten (Salt + SHA-256, Vergleich in konstanter Zeit). Thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LobbyService(LobbyService.Config config)` | Erzeugt einen leeren Lobby-Dienst. | `config`: Konfiguration | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `LobbyService.CreateResult createRoom(int clientId, String name, int maxPlayers, String password, Map<String, String> metadata)` | Erstellt einen Raum; der Ersteller wird Host und erstes Mitglied. | `clientId`: Ersteller<br>`name`: Anzeigename (nicht leer)<br>`maxPlayers`: Kapazität (`1 …` Konfigurationsgrenze)<br>`password`: Passwort oder `null`/leer für einen offenen Raum<br>`metadata`: Metadaten (z. B. Karte, Modus) oder `null` | Ergebnis mit Raum-ID | – |
| `LobbyService.Result join(int clientId, String roomId, String password)` | Tritt einem Raum bei. | `clientId`: Client<br>`roomId`: Raum-ID<br>`password`: Passwort (bei offenen Räumen ignoriert) | Ergebnis | – |
| `LobbyService.Result leave(int clientId)` | Verlässt den aktuellen Raum; verlässt der Host, wird das dienstälteste Mitglied Host, ein leerer Raum entfällt. | `clientId`: Client | Ergebnis | – |
| `LobbyService.Result updateMetadata(int clientId, Map<String, String> metadata)` | Ersetzt die Metadaten eines Raums (nur der Host). | `clientId`: Client (muss Host sein)<br>`metadata`: neue Metadaten | Ergebnis | – |
| `List<LobbyService.RoomInfo> list()` | Listet alle Räume (nach ID sortiert). | – | Momentaufnahmen | – |
| `List<LobbyService.RoomInfo> list(Predicate<LobbyService.RoomInfo> filter)` | Listet die Räume, die einen Filter erfüllen (z. B. nur freie Plätze oder bestimmter Modus). | `filter`: Filter | Momentaufnahmen, nach Erstellungsreihenfolge sortiert | – |
| `LobbyService.RoomInfo room(String roomId)` | Liefert einen Raum. | `roomId`: Raum-ID | Momentaufnahme oder `null` | – |
| `String roomOf(int clientId)` | Raum-ID eines Clients. | `clientId`: Client | Raum-ID oder `null` | – |
| `int roomCount()` | Raumzähler: aktuelle Zahl existierender Räume. | – | Anzahl | – |
| `int playerCount()` | Zahl aller Spieler in Räumen. | – | Anzahl | – |
| `long createdRooms()` | Zahl insgesamt erstellter Räume. | – | Anzahl | – |
| `long removedRooms()` | Zahl entfernter (leer gewordener) Räume. | – | Anzahl | – |
| `long hostMigrations()` | Zahl durchgeführter Host-Migrationen. | – | Anzahl | – |

## `LobbyService.Config`

```text
static final record LobbyService.Config
```

Konfiguration.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `maxRooms` | `int` | maximale Zahl gleichzeitiger Räume |
| `maxPlayersPerRoom` | `int` | obere Grenze für `maxPlayers` eines Raums |
| `maxMetadataBytes` | `int` | Obergrenze der Summe aller Schlüssel- und Wertlängen eines Raums |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Config(int maxRooms, int maxPlayersPerRoom, int maxMetadataBytes)` | Validiert die Konfiguration. | `maxRooms`<br>`maxPlayersPerRoom`<br>`maxMetadataBytes` | `IllegalArgumentException`: bei nicht positiven Grenzen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LobbyService.Config defaults()` | Standard: 10 000 Räume, 64 Spieler je Raum, 1 KiB Metadaten. | – | Konfiguration | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int maxRooms()` | – | – | – | – |
| `int maxPlayersPerRoom()` | – | – | – | – |
| `int maxMetadataBytes()` | – | – | – | – |

## `LobbyService.CreateResult`

```text
static final record LobbyService.CreateResult
```

Ergebnis von `createRoom`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `result` | `LobbyService.Result` | Ergebnis |
| `roomId` | `String` | ID des neuen Raums oder `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CreateResult(LobbyService.Result result, String roomId)` | – | `result`<br>`roomId` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `LobbyService.Result result()` | – | – | – | – |
| `String roomId()` | – | – | – | – |

## `LobbyService.Result`

```text
static final enum LobbyService.Result
```

Ergebnis einer Operation.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OK` | Erfolgreich. |
| `ROOM_NOT_FOUND` | Raum existiert nicht. |
| `ROOM_FULL` | Raum ist voll. |
| `WRONG_PASSWORD` | Falsches oder fehlendes Passwort. |
| `ALREADY_IN_ROOM` | Der Client ist bereits in einem Raum. |
| `NOT_IN_ROOM` | Der Client ist in keinem Raum. |
| `LIMIT_REACHED` | Die Raumgrenze des Dienstes ist erreicht. |
| `INVALID` | Ungültige Parameter. |
| `NOT_HOST` | Nur der Host darf das. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LobbyService.Result[] values()` | – | – | – | – |
| `static LobbyService.Result valueOf(String name)` | – | `name` | – | – |

## `LobbyService.RoomInfo`

```text
static final record LobbyService.RoomInfo
```

Momentaufnahme eines Raums.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Raum-ID |
| `name` | `String` | Anzeigename |
| `host` | `int` | Client-ID des Hosts |
| `members` | `List<Integer>` | Mitglieder in Beitrittsreihenfolge |
| `maxPlayers` | `int` | Kapazität |
| `passwordProtected` | `boolean` | ob ein Passwort nötig ist |
| `metadata` | `Map<String, String>` | Metadaten (sortiert, unveränderlich) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RoomInfo(String id, String name, int host, List<Integer> members, int maxPlayers, boolean passwordProtected, Map<String, String> metadata)` | – | `id`<br>`name`<br>`host`<br>`members`<br>`maxPlayers`<br>`passwordProtected`<br>`metadata` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int players()` | Aktuelle Mitgliederzahl. | – | Anzahl | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `int host()` | – | – | – | – |
| `List<Integer> members()` | – | – | – | – |
| `int maxPlayers()` | – | – | – | – |
| `boolean passwordProtected()` | – | – | – | – |
| `Map<String, String> metadata()` | – | – | – | – |

## `LoopbackDatagramLink`

```text
final class LoopbackDatagramLink implements DatagramLink
```

In-Memory-Datagramm-Link (`#5022`): zwei über `pair()` verbundene Enden tauschen Datagramme verlustfrei und in Reihenfolge über thread-sichere Warteschlangen aus. Basis für deterministische Tests (meist zusammen mit `SimulatedNetworkLink`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LoopbackDatagramLink[] pair()` | Erzeugt zwei miteinander verbundene Enden. | – | Array der Länge 2 (`[a, b]`) | – |
| `void send(byte[] data, int length, long nowMillis)` | – | `data`<br>`length`<br>`nowMillis` | – | – |
| `int receive(byte[] dst, long nowMillis)` | – | `dst`<br>`nowMillis` | – | – |
| `void close()` | – | – | – | – |

## `MessageFragmenter`

```text
final class MessageFragmenter implements AutoCloseable
```

Fragmentierung und Reassembly großer Nachrichten (`#5030`): zerlegt Nachrichten, die nicht in ein Paket (`Config#maxPacketSize()`, i. d. R. die MTU) passen, in Fragmente, überträgt sie zuverlässig mit Bitmasken-Bestätigung und setzt sie beim Empfänger wieder zusammen. Unvollständige Nachrichten werden nach `Config#timeoutMillis()` ohne Fortschritt verworfen. Paketformat (Big-Endian): `DATA = u8 0xF1 · u16 msgId · u16 index · u16 count · u32 totalLength · u16 fragmentSize · payload`, `ACK = u8 0xF2 · u16 msgId · u16 count · Bitmaske ⌈count/8⌉ Bytes` (Bit `i` gesetzt = Fragment `i` angekommen; die Maske ist kumulativ, einzelne verlorene ACKs schaden daher nicht). Die Fragmentgröße steht im Kopf, sie darf sich zwischen Nachrichten ändern (`setMaxPacketSize(int)` nach einer Pfad-MTU-Messung durch `MtuProbe`). Zuverlässigkeit: Der Sender hält höchstens `Config#windowFragments()` unbestätigte Fragmente in der Luft und wiederholt jedes nach `Config#retransmitMillis()`; zusätzlich wird ein Fragment schon früher wiederholt (mindestens eine halbe Wiederholungszeit nach dem letzten Senden), wenn die Bitmaske mindestens drei später gesendete Fragmente als angekommen meldet (Lückenerkennung). Doppelte Pakete sind unschädlich; bereits abgeschlossene Nachrichten werden beim erneuten Eintreffen nur erneut bestätigt. Die Sendegeschwindigkeit regelt das Fenster; für Staukontrolle kann der Aufrufer `CongestionController` davorschalten. Nicht thread-sicher; beide Seiten rufen regelmäßig `update(long, MessageHandler)` auf.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DATA_HEADER_BYTES` | `int` | `13` | Kopfgröße eines DATA-Pakets in Bytes. |
| `ACK_HEADER_BYTES` | `int` | `5` | Kopfgröße eines ACK-Pakets (ohne Bitmaske) in Bytes. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MessageFragmenter(DatagramLink link, MessageFragmenter.Config config)` | Erzeugt einen Fragmentierer über einem Link. | `link`: Datagramm-Link zur Gegenstelle<br>`config`: Konfiguration | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setMaxPacketSize(int maxPacketSize)` | Ändert die Paketgröße für ab jetzt gesendete Nachrichten (z. B. nach Pfad-MTU-Messung); bereits laufende Nachrichten behalten ihre Fragmentgröße. | `maxPacketSize`: neue maximale Paketgröße inkl. Kopf | – | `IllegalArgumentException`: bei ungültigem Wert |
| `int maxPacketSize()` | Aktuelle maximale Paketgröße. | – | Bytes | – |
| `int send(byte[] message, long nowMillis)` | Reiht eine Nachricht beliebiger Größe zum Senden ein (Kopie). | `message`: Nachricht<br>`nowMillis`: aktuelle Zeit | Nachrichtennummer für `state(int)` | `IllegalArgumentException`: wenn die Nachricht `Config#maxMessageBytes()` überschreitet oder mehr Fragmente benötigt, als die Bitmaske in ein Paket passt |
| `MessageFragmenter.SendState state(int messageId)` | Zustand einer gesendeten Nachricht. | `messageId`: Nummer aus `send(byte[], long)` | Zustand | – |
| `void update(long nowMillis, MessageFragmenter.MessageHandler handler)` | Verarbeitet eingehende Pakete, sendet Bestätigungen sowie neue und wiederholte Fragmente und verwirft abgelaufene Nachrichten. | `nowMillis`: aktuelle Zeit<br>`handler`: Empfänger vollständiger Nachrichten | – | – |
| `void update(long nowMillis)` | `update(long, MessageHandler)` ohne Empfang vollständiger Nachrichten (reine Sendeseite). | `nowMillis`: aktuelle Zeit | – | – |
| `int pendingOutgoing()` | Anzahl noch laufender Sendevorgänge. | – | Anzahl | – |
| `int pendingIncoming()` | Anzahl gerade zusammengesetzter Nachrichten. | – | Anzahl | – |
| `long packetsSent()` | Gesendete Pakete (DATA und ACK). | – | Anzahl | – |
| `long retransmissions()` | Wiederholte Fragmente. | – | Anzahl | – |
| `long messagesDelivered()` | Vollständig bestätigte gesendete Nachrichten. | – | Anzahl | – |
| `long messagesFailed()` | Wegen Timeout abgebrochene gesendete Nachrichten. | – | Anzahl | – |
| `long messagesReceived()` | Vollständig empfangene Nachrichten. | – | Anzahl | – |
| `long incomingExpired()` | Wegen Timeout verworfene unvollständige Nachrichten (Empfangsseite). | – | Anzahl | – |
| `long malformedPackets()` | Wegen inkonsistenter Köpfe oder Speicherschutz verworfene Pakete. | – | Anzahl | – |
| `void close()` | – | – | – | – |

## `MessageFragmenter.Config`

```text
static final record MessageFragmenter.Config
```

Konfiguration.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `maxPacketSize` | `int` | maximale Paketgröße inkl. Kopf (bei Messung: `MtuProbe#maxPacketBytes()`) |
| `windowFragments` | `int` | maximale Anzahl unbestätigter Fragmente in der Luft |
| `retransmitMillis` | `long` | Wiederholungszeit je Fragment |
| `timeoutMillis` | `long` | Verwerfen ohne Fortschritt (Sender wie Empfänger) |
| `maxMessageBytes` | `int` | größte zulässige Nachricht |
| `maxIncoming` | `int` | gleichzeitig zusammengesetzte Nachrichten (Speicherschutz) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Config(int maxPacketSize, int windowFragments, long retransmitMillis, long timeoutMillis, int maxMessageBytes, int maxIncoming)` | Validiert die Konfiguration. | `maxPacketSize`<br>`windowFragments`<br>`retransmitMillis`<br>`timeoutMillis`<br>`maxMessageBytes`<br>`maxIncoming` | `IllegalArgumentException`: bei ungültigen Werten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MessageFragmenter.Config defaults()` | Standard: 1200-Byte-Pakete, 256 Fragmente Fenster, 150 ms Wiederholung, 5 s Timeout, 16 MiB, 16 Nachrichten. | – | Konfiguration | – |
| `MessageFragmenter.Config withMaxPacketSize(int packetSize)` | Kopie mit anderer Paketgröße. | `packetSize`: Paketgröße | Konfiguration | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int maxPacketSize()` | – | – | – | – |
| `int windowFragments()` | – | – | – | – |
| `long retransmitMillis()` | – | – | – | – |
| `long timeoutMillis()` | – | – | – | – |
| `int maxMessageBytes()` | – | – | – | – |
| `int maxIncoming()` | – | – | – | – |

## `MessageFragmenter.MessageHandler`

```text
static interface MessageFragmenter.MessageHandler
```

Empfänger vollständig zusammengesetzter Nachrichten.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onMessage(byte[] message)` | Wird je vollständiger Nachricht genau einmal aufgerufen. | `message`: Nachricht (gehört dem Empfänger) | – | – |

## `MessageFragmenter.SendState`

```text
static final enum MessageFragmenter.SendState
```

Ausgang einer gesendeten Nachricht.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PENDING` | Noch nicht vollständig bestätigt. |
| `DELIVERED` | Vollständig bestätigt. |
| `FAILED` | Abgebrochen (Timeout ohne Fortschritt). |
| `UNKNOWN` | Unbekannte oder bereits vergessene Nachricht. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MessageFragmenter.SendState[] values()` | – | – | – | – |
| `static MessageFragmenter.SendState valueOf(String name)` | – | `name` | – | – |

## `MtuProbe`

```text
final class MtuProbe
```

Path-MTU-Discovery per Probe-Paketen (`#5031`): ermittelt die größte Paketgröße, die ohne IP-Fragmentierung (Don't-Fragment-Semantik) durch den Pfad passt, und meldet sie als Fragmentierungsgrenze, z. B. für `MessageFragmenter#setMaxPacketSize(int)`. Verfahren: Die Gegenstelle (dieselbe Klasse in der Responder-Rolle, jeder `update(long)`-Aufruf beantwortet eingehende Probes) schickt für jedes `PROBE`-Paket (`u8 0xF3 · u16 id`, aufgefüllt auf die Probe-Größe) ein kleines `ECHO` (`u8 0xF4 · u16 id · u16 Größe`). Der Prober testet zuerst die Obergrenze (`Config#maxMtu()`) und halbiert danach das Intervall zwischen letzter bestätigter Größe und kleinster verworfener Größe bis auf die Auflösung 1 Byte. Eine Größe gilt als zu groß, wenn `Config#attempts()` Probes hintereinander innerhalb von `Config#timeoutMillis()` unbeantwortet blieben; zufälliger Verlust kann das Ergebnis daher nur nach unten verfälschen (sicher), nie nach oben. Der Probe-Verkehr läuft über einen eigenen `DatagramLink` (derselbe Pfad wie die Nutzdaten, z. B. ein zweiter Port); `restart(long)` startet die Suche neu, etwa nach Pfadwechsel oder Blackhole-Verdacht. Nicht thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `IPV4_UDP_OVERHEAD` | `int` | `28` | IPv4-Header (20) plus UDP-Header (8) in Bytes. |
| `IPV6_UDP_OVERHEAD` | `int` | `48` | IPv6-Header (40) plus UDP-Header (8) in Bytes. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MtuProbe(DatagramLink link, MtuProbe.Config config, IntConsumer onChange)` | Erzeugt eine Probe; vor `start(long)` arbeitet sie nur als Responder. | `link`: Link zur Gegenstelle<br>`config`: Konfiguration<br>`onChange`: Empfänger der gültigen Nutzdatengröße je Änderung (`maxPacketBytes()`), darf `null` sein | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void start(long nowMillis)` | Startet die Suche (nur der Prober-Seite aufrufen). | `nowMillis`: aktuelle Zeit | – | – |
| `void restart(long nowMillis)` | Startet die Suche neu (z. B. nach Pfadwechsel); setzt das Ergebnis zunächst auf die Untergrenze zurück. | `nowMillis`: aktuelle Zeit | – | – |
| `void update(long nowMillis)` | Verarbeitet eingehende Pakete (Responder-Rolle und Echos) und treibt die Suche voran. | `nowMillis`: aktuelle Zeit | – | – |
| `int pathMtu()` | Ermittelte Pfad-MTU als IP-Größe (Untergrenze, solange die Suche läuft). | – | Bytes | – |
| `int maxPacketBytes()` | Größtes unfragmentiertes UDP-Nutzdatenpaket (`pathMtu()` minus IP-/UDP-Header), die Grenze für `MessageFragmenter.Config#maxPacketSize()`. | – | Bytes | – |
| `boolean isComplete()` | Ob die Suche abgeschlossen ist. | – | `true` nach Konvergenz (oder vor `start(long)`) | – |
| `long probesSent()` | Anzahl gesendeter Probe-Pakete (inkl. Wiederholungen). | – | Anzahl | – |
| `long echoesSent()` | Anzahl beantworteter Probes (Responder-Rolle). | – | Anzahl | – |

## `MtuProbe.Config`

```text
static final record MtuProbe.Config
```

Konfiguration.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `minMtu` | `int` | als sicher angenommene Untergrenze (IP-Größe; IPv4-Minimum 576, IPv6-Minimum 1280) |
| `maxMtu` | `int` | Obergrenze der Suche (IP-Größe, z. B. 1500 für Ethernet) |
| `timeoutMillis` | `long` | Wartezeit je Probe |
| `attempts` | `int` | Probes je Größe, bevor sie als zu groß gilt |
| `ipOverhead` | `int` | IP- plus UDP-Header in Bytes (`IPV4_UDP_OVERHEAD` bzw. `IPV6_UDP_OVERHEAD`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Config(int minMtu, int maxMtu, long timeoutMillis, int attempts, int ipOverhead)` | Validiert die Konfiguration. | `minMtu`<br>`maxMtu`<br>`timeoutMillis`<br>`attempts`<br>`ipOverhead` | `IllegalArgumentException`: bei ungültigen Werten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MtuProbe.Config defaults()` | Standard: IPv4, Suche in `[576, 1500]`, 200 ms, 3 Versuche. | – | Konfiguration | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int minMtu()` | – | – | – | – |
| `int maxMtu()` | – | – | – | – |
| `long timeoutMillis()` | – | – | – | – |
| `int attempts()` | – | – | – | – |
| `int ipOverhead()` | – | – | – | – |

## `NatPuncher`

```text
final class NatPuncher
```

NAT-Traversal per UDP-Hole-Punching (`#5041`): ermittelt den öffentlichen Endpunkt über STUN (RFC 5389 Binding-Request, `XOR-MAPPED-ADDRESS`), meldet ihn dem Lobby-Server (`Coordinator`) und punched nach dessen Anweisung gleichzeitig zur Gegenstelle. Ablauf je Client (`State`): `DISCOVERING` (STUN) → `REGISTERING` (Endpunkt beim Koordinator anmelden) → `READY` → (`connectTo(int, long)` oder `PUNCH_START` der Gegenseite) `PUNCHING` → `CONNECTED` oder `FAILED`. Beim Punching sendet jede Seite alle `Config#punchIntervalMillis()` ein `PUNCH` an den vom Koordinator genannten Endpunkt der Gegenstelle; ein empfangenes `PUNCH` wird mit `PUNCH_ACK` beantwortet, ein empfangenes `PUNCH_ACK` (nur vom Gegenstellen-Endpunkt) bestätigt den bidirektionalen Pfad. Dadurch öffnet jede Seite ihr NAT für die andere (Full Cone, Address-/Port-Restricted); bei symmetrischem NAT stimmt der per STUN ermittelte Port nicht mit dem zur Gegenstelle verwendeten überein, das Punching scheitert nach `Config#punchTimeoutMillis()` → Fallback `RelayTransport`. Der Puncher nutzt den Socket des Clients (derselbe für STUN, Koordinator und Gegenstelle, sonst änderte sich die NAT-Abbildung). Nicht thread-sicher; Zeit ist die vom Aufrufer übergebene (virtuelle) Millisekundenzeit.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NatPuncher(PacketSocket socket, int clientId, InetSocketAddress stunServer, InetSocketAddress coordinator, NatPuncher.Config config)` | Erzeugt einen Puncher. | `socket`: Socket des Clients (Besitz bleibt beim Aufrufer)<br>`clientId`: eindeutige Client-ID beim Koordinator<br>`stunServer`: STUN-Server<br>`coordinator`: Lobby-/Koordinationsserver<br>`config`: Zeitkonfiguration | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void start(long nowMillis)` | Startet die Entdeckung des öffentlichen Endpunkts und die Anmeldung. | `nowMillis`: aktuelle Zeit | – | – |
| `void connectTo(int otherClientId, long nowMillis)` | Fordert vom Koordinator eine Verbindung zu einem anderen Client an (nur im Zustand `READY`). | `otherClientId`: Ziel-Client<br>`nowMillis`: aktuelle Zeit | – | – |
| `void update(long nowMillis)` | Liest den Socket und lässt Zeitgeber laufen (für Nutzer, die keinen eigenen Empfangsweg haben). | `nowMillis`: aktuelle Zeit | – | – |
| `boolean handle(PacketSocket.Datagram datagram, long nowMillis)` | Verarbeitet ein vom Aufrufer gelesenes Datagramm. | `datagram`: Datagramm<br>`nowMillis`: aktuelle Zeit | `true`, wenn es ein Puncher-/STUN-Paket war und verbraucht wurde | – |
| `NatPuncher.State state()` | Aktueller Zustand. | – | Zustand | – |
| `InetSocketAddress publicEndpoint()` | Per STUN ermittelter öffentlicher Endpunkt. | – | Endpunkt oder `null` | – |
| `InetSocketAddress peerEndpoint()` | Beim Koordinator erfragter Endpunkt der Gegenstelle. | – | Endpunkt oder `null` | – |
| `InetSocketAddress confirmedPeer()` | Bestätigter direkter Endpunkt der Gegenstelle (nach `CONNECTED`). | – | Endpunkt oder `null` | – |
| `int peerId()` | Client-ID der Gegenstelle. | – | ID oder `-1` | – |
| `String failure()` | Grund des Scheiterns. | – | Text oder `null` | – |
| `long punchesSent()` | Zahl gesendeter PUNCH-Pakete. | – | Anzahl | – |

## `NatPuncher.Config`

```text
static final record NatPuncher.Config
```

Zeitkonfiguration.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `retryMillis` | `long` | Wiederholabstand für STUN, Anmeldung und Verbindungsanfrage |
| `discoveryTimeoutMillis` | `long` | Abbruch von STUN/Anmeldung |
| `punchIntervalMillis` | `long` | Abstand der PUNCH-Pakete |
| `punchTimeoutMillis` | `long` | Abbruch des Punchings |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Config(long retryMillis, long discoveryTimeoutMillis, long punchIntervalMillis, long punchTimeoutMillis)` | Validiert die Konfiguration. | `retryMillis`<br>`discoveryTimeoutMillis`<br>`punchIntervalMillis`<br>`punchTimeoutMillis` | `IllegalArgumentException`: bei nicht positiven Zeiten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NatPuncher.Config defaults()` | Standard: Wiederholung 200 ms, Entdeckung 3 s, PUNCH alle 50 ms, Punch-Timeout 3 s. | – | Konfiguration | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long retryMillis()` | – | – | – | – |
| `long discoveryTimeoutMillis()` | – | – | – | – |
| `long punchIntervalMillis()` | – | – | – | – |
| `long punchTimeoutMillis()` | – | – | – | – |

## `NatPuncher.Coordinator`

```text
static final class NatPuncher.Coordinator
```

Koordinationsserver (Lobby-Seite): nimmt Anmeldungen mit dem per STUN ermittelten Endpunkt entgegen und stößt bei einer Verbindungsanfrage das gleichzeitige Punching beider Seiten an.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Coordinator(PacketSocket socket)` | Erzeugt den Koordinator. | `socket`: öffentlicher Socket | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void pump()` | Verarbeitet alle anliegenden Pakete. | – | – | – |
| `long pairsStarted()` | Zahl gestarteter Verbindungsvermittlungen. | – | Anzahl | – |

## `NatPuncher.State`

```text
static final enum NatPuncher.State
```

Zustand des Clients.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `IDLE` | Noch nicht gestartet. |
| `DISCOVERING` | STUN-Anfrage läuft. |
| `REGISTERING` | Anmeldung beim Koordinator läuft. |
| `READY` | Angemeldet, bereit für Verbindungen. |
| `REQUESTING` | Verbindungsanfrage an den Koordinator gesendet. |
| `PUNCHING` | Hole-Punching läuft. |
| `CONNECTED` | Direkter Pfad steht. |
| `FAILED` | Gescheitert (siehe `NatPuncher#failure()`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NatPuncher.State[] values()` | – | – | – | – |
| `static NatPuncher.State valueOf(String name)` | – | `name` | – | – |

## `NatPuncher.StunServer`

```text
static final class NatPuncher.StunServer
```

Minimaler STUN-Server: beantwortet Binding-Requests mit der beobachteten Absenderadresse.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StunServer(PacketSocket socket)` | Erzeugt den Server. | `socket`: öffentlicher Socket | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int pump()` | Beantwortet alle anliegenden Anfragen. | – | Zahl beantworteter Anfragen | – |
| `long answered()` | Zahl beantworteter Anfragen insgesamt. | – | Anzahl | – |

## `NatTestbed`

```text
final class NatTestbed
```

Virtuelles Netz mit NAT-Geräten als Testumgebung für `NatPuncher` und `RelayTransport` (`#5041`, `#5042`): öffentliche Hosts (STUN-, Lobby-, Relay-Server) und private Hosts hinter einem NAT, jeweils als `PacketSocket`. Zustellung ist synchron und verlustfrei (kein Zeitmodell); die NAT-Typen nach RFC 4787/3489: • `NatType#FULL_CONE`: eine Abbildung je privatem Endpunkt, eingehend von jeder Quelle erlaubt; • `NatType#RESTRICTED_CONE`: wie Full Cone, eingehend nur von Adressen, an die gesendet wurde; • `NatType#PORT_RESTRICTED`: wie Restricted, aber nur von genau den Adressen:Ports; • `NatType#SYMMETRIC`: eine neue Abbildung (externer Port) je Ziel, eingehend nur von diesem Ziel. Mit `Nat#dropMappings()` lässt sich ein Rebinding (Ablauf aller Abbildungen) auslösen. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NatTestbed()` | Erzeugt ein leeres virtuelles Netz. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static InetSocketAddress address(String ip, int port)` | Baut eine IPv4-Adresse ohne Namensauflösung. | `ip`: Adresse in Punktschreibweise<br>`port`: Port | Socket-Adresse | `IllegalArgumentException`: bei ungültiger Adresse |
| `PacketSocket publicSocket(String ip, int port)` | Erzeugt einen öffentlichen Host (ohne NAT), z. B. für STUN-, Lobby- oder Relay-Server. | `ip`: öffentliche IP<br>`port`: Port | Socket | – |
| `NatTestbed.Nat addNat(String publicIp, NatTestbed.NatType type)` | Fügt ein NAT-Gerät mit öffentlicher IP hinzu. | `publicIp`: öffentliche IP des Geräts<br>`type`: NAT-Typ | Gerät | – |
| `long delivered()` | Zahl zugestellter Pakete. | – | Anzahl | – |
| `long dropped()` | Zahl verworfener Pakete (kein Ziel oder NAT-Filter). | – | Anzahl | – |

## `NatTestbed.Nat`

```text
final class NatTestbed.Nat
```

Ein NAT-Gerät mit öffentlicher IP.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `PacketSocket socket(String privateIp, int privatePort)` | Erzeugt einen privaten Host hinter diesem NAT. | `privateIp`: private IP (z. B. `"192.168.1.10"`)<br>`privatePort`: privater Port | Socket | – |
| `void dropMappings()` | Verwirft alle Abbildungen (Rebinding): bestehende externe Endpunkte werden ungültig. | – | – | – |
| `NatTestbed.NatType type()` | Typ des Geräts. | – | Typ | – |
| `InetAddress publicAddress()` | Öffentliche IP-Adresse des Geräts. | – | Adresse | – |
| `long droppedInbound()` | Zahl der von der Filterung verworfenen eingehenden Pakete. | – | Anzahl | – |

## `NatTestbed.NatType`

```text
static final enum NatTestbed.NatType
```

Verhalten eines NAT-Geräts.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FULL_CONE` | Full Cone. |
| `RESTRICTED_CONE` | Address-Restricted Cone. |
| `PORT_RESTRICTED` | Port-Restricted Cone. |
| `SYMMETRIC` | Symmetrisch (Abbildung je Ziel). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NatTestbed.NatType[] values()` | – | – | – | – |
| `static NatTestbed.NatType valueOf(String name)` | – | `name` | – | – |

## `NetConditionSimulator`

```text
final class NetConditionSimulator
```

Netzwerk-Simulator für Tests und Studio (`#5033`): ein bidirektionaler In-Memory-Pfad zwischen zwei `DatagramLink`-Endpunkten (`endpointA()`, `endpointB()`), dessen Bedingungen je Richtung (`Direction`) getrennt und jederzeit (auch aus einem anderen Thread, z. B. dem Studio) geändert werden können: Latenz, Jitter, Verlust, Duplikate und Neuordnung, zusätzlich ein Engpass (Bandbreite mit Drop-Tail-Warteschlange) und eine Pfad-MTU. Modell je gesendetem Paket (deterministisch über einen `SplitMix64`-Strom je Richtung): (1) größer als die Pfad-MTU (`Länge + 28 > pathMtu`, Don't-Fragment) → verworfen und als `Stats#mtuExceeded()` gezählt, (2) Verlust mit `lossRate`, (3) Engpass: Serialisierungszeit `Bytes·8/bandwidth` hinter dem Rückstau, Überschreiten von `queueBytes` → Drop-Tail (`Stats#queueDropped()`), (4) Laufzeit `latency + U[-jitter, +jitter]` (ganzzahlig, gleichverteilt, auf 0 begrenzt; bei `jitter ≤ latency` exakt mittelwertstreu), (5) mit `reorderRate` zusätzlich `reorderDelay` (das Paket wird von späteren überholt), (6) mit `duplicateRate` eine zweite Kopie mit eigener Laufzeit. Zeit ist die vom Aufrufer übergebene (virtuelle) Millisekundenzeit. Die Zustellung geschieht pull-basiert in `DatagramLink#receive(byte[], long)`; Konfiguration und Zähler sind thread-sicher, die Datenpfade je Richtung sind synchronisiert.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `IP_UDP_OVERHEAD` | `int` | `28` | Header-Overhead (IPv4 20 + UDP 8) zur Umrechnung zwischen Nutzdaten- und IP-Paketgröße. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NetConditionSimulator(long seed)` | Erzeugt einen Simulator ohne Störungen (`Conditions#NONE`). | `seed`: Seed des Zufallsstroms (je Richtung abgeleitet) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `DatagramLink endpointA()` | Endpunkt A (sendet in Richtung `Direction#A_TO_B`). | – | Link | – |
| `DatagramLink endpointB()` | Endpunkt B (sendet in Richtung `Direction#B_TO_A`). | – | Link | – |
| `void setConditions(NetConditionSimulator.Direction direction, NetConditionSimulator.Conditions conditions)` | Setzt die Bedingungen einer Richtung (wirkt auf alle danach gesendeten Pakete). | `direction`: Richtung<br>`conditions`: Bedingungen | – | – |
| `void setBoth(NetConditionSimulator.Conditions conditions)` | Setzt die Bedingungen beider Richtungen. | `conditions`: Bedingungen | – | – |
| `NetConditionSimulator.Conditions conditions(NetConditionSimulator.Direction direction)` | Liefert die aktuellen Bedingungen einer Richtung. | `direction`: Richtung | Bedingungen | – |
| `void apply(String command)` | Steuerung per Text (Studio-Konsole): `"a2b\|b2a\|both schlüssel=wert …"`, siehe `Conditions#parse(String)`; nicht genannte Felder bleiben unverändert. | `command`: Befehl, z. B. `"a2b latency=80 jitter=20 loss=0.05"` | – | `IllegalArgumentException`: bei unbekannter Richtung oder ungültigen Werten |
| `NetConditionSimulator.Stats stats(NetConditionSimulator.Direction direction)` | Liefert die Zähler einer Richtung. | `direction`: Richtung | Zähler (Momentaufnahme) | – |

## `NetConditionSimulator.Conditions`

```text
static final record NetConditionSimulator.Conditions
```

Netzbedingungen einer Richtung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `latencyMillis` | `long` | Einweg-Grundlaufzeit |
| `jitterMillis` | `long` | Jitter-Amplitude (gleichverteilt in `[-jitter, +jitter]`) |
| `lossRate` | `double` | Verlustwahrscheinlichkeit `[0, 1)` |
| `duplicateRate` | `double` | Wahrscheinlichkeit einer zusätzlichen Kopie `[0, 1)` |
| `reorderRate` | `double` | Wahrscheinlichkeit der Zusatzverzögerung `[0, 1)` |
| `reorderDelayMillis` | `long` | Zusatzverzögerung neugeordneter Pakete |
| `bandwidthBitsPerSecond` | `long` | Engpassrate in Bit/s (`0` = unbegrenzt) |
| `queueBytes` | `int` | Warteschlangengröße des Engpasses in Bytes |
| `pathMtu` | `int` | Pfad-MTU (IP-Größe) in Bytes (`0` = unbegrenzt) |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `NONE` | `NetConditionSimulator.Conditions` | – | Ideale Verbindung ohne Störungen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Conditions(long latencyMillis, long jitterMillis, double lossRate, double duplicateRate, double reorderRate, long reorderDelayMillis, long bandwidthBitsPerSecond, int queueBytes, int pathMtu)` | Validiert die Bedingungen. | `latencyMillis`<br>`jitterMillis`<br>`lossRate`<br>`duplicateRate`<br>`reorderRate`<br>`reorderDelayMillis`<br>`bandwidthBitsPerSecond`<br>`queueBytes`<br>`pathMtu` | `IllegalArgumentException`: bei negativen Werten, Raten außerhalb `[0, 1)` oder einem Engpass ohne Warteschlange |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `NetConditionSimulator.Conditions withDelay(long latency, long jitter)` | Kopie mit anderer Latenz und anderem Jitter. | `latency`: Latenz in ms<br>`jitter`: Jitter in ms | Bedingungen | – |
| `NetConditionSimulator.Conditions withLoss(double loss)` | Kopie mit anderer Verlustrate. | `loss`: Verlustrate | Bedingungen | – |
| `NetConditionSimulator.Conditions withDuplicates(double duplicates)` | Kopie mit anderer Duplikatrate. | `duplicates`: Duplikatrate | Bedingungen | – |
| `NetConditionSimulator.Conditions withReorder(double rate, long delayMillis)` | Kopie mit anderer Neuordnung. | `rate`: Anteil neugeordneter Pakete<br>`delayMillis`: Zusatzverzögerung | Bedingungen | – |
| `NetConditionSimulator.Conditions withBottleneck(long bitsPerSecond, int queue)` | Kopie mit Engpass. | `bitsPerSecond`: Rate in Bit/s (`0` = unbegrenzt)<br>`queue`: Warteschlange in Bytes | Bedingungen | – |
| `NetConditionSimulator.Conditions withPathMtu(int mtu)` | Kopie mit anderer Pfad-MTU. | `mtu`: IP-MTU in Bytes (`0` = unbegrenzt) | Bedingungen | – |
| `NetConditionSimulator.Conditions parse(String spec)` | Ändert Felder anhand einer Textangabe `schlüssel=wert …`. Schlüssel: `latency`, `jitter`, `loss`, `duplicate`, `reorder`, `reorderDelay`, `bandwidth` (Bit/s), `queue`, `mtu`. | `spec`: Angabe, z. B. `"latency=50 jitter=10 loss=0.05"` | geänderte Bedingungen | `IllegalArgumentException`: bei unbekanntem Schlüssel, Syntax- oder Wertfehlern |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long latencyMillis()` | – | – | – | – |
| `long jitterMillis()` | – | – | – | – |
| `double lossRate()` | – | – | – | – |
| `double duplicateRate()` | – | – | – | – |
| `double reorderRate()` | – | – | – | – |
| `long reorderDelayMillis()` | – | – | – | – |
| `long bandwidthBitsPerSecond()` | – | – | – | – |
| `int queueBytes()` | – | – | – | – |
| `int pathMtu()` | – | – | – | – |

## `NetConditionSimulator.Direction`

```text
static final enum NetConditionSimulator.Direction
```

Richtung des Pfads.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `A_TO_B` | Von Endpunkt A nach Endpunkt B. |
| `B_TO_A` | Von Endpunkt B nach Endpunkt A. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NetConditionSimulator.Direction[] values()` | – | – | – | – |
| `static NetConditionSimulator.Direction valueOf(String name)` | – | `name` | – | – |

## `NetConditionSimulator.Stats`

```text
static final record NetConditionSimulator.Stats
```

Zähler einer Richtung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `sent` | `long` | zum Senden übergebene Pakete |
| `lost` | `long` | durch Zufallsverlust verworfene Pakete |
| `queueDropped` | `long` | durch volle Engpass-Warteschlange verworfene Pakete |
| `mtuExceeded` | `long` | wegen Überschreitung der Pfad-MTU verworfene Pakete (wären IP-fragmentiert worden) |
| `duplicated` | `long` | zusätzlich erzeugte Kopien |
| `reordered` | `long` | mit Zusatzverzögerung versehene Pakete |
| `delivered` | `long` | an den Empfänger zugestellte Pakete (inkl. Kopien) |
| `bytesAccepted` | `long` | Summe der Bytes angenommener (nicht verworfener) Pakete |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Stats(long sent, long lost, long queueDropped, long mtuExceeded, long duplicated, long reordered, long delivered, long bytesAccepted)` | – | `sent`<br>`lost`<br>`queueDropped`<br>`mtuExceeded`<br>`duplicated`<br>`reordered`<br>`delivered`<br>`bytesAccepted` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long sent()` | – | – | – | – |
| `long lost()` | – | – | – | – |
| `long queueDropped()` | – | – | – | – |
| `long mtuExceeded()` | – | – | – | – |
| `long duplicated()` | – | – | – | – |
| `long reordered()` | – | – | – | – |
| `long delivered()` | – | – | – | – |
| `long bytesAccepted()` | – | – | – | – |

## `NetRpc`

```text
final class NetRpc
```

Remote-Procedure-Calls (`#5036`): typisierte Server-, Client- und Multicast-RPCs mit Zuverlässigkeitswahl je Methode, strenger Argument-Validierung und per `Proxy` generierten Stubs. Modell: Beide Seiten registrieren dieselben Methoden in derselben Reihenfolge (`register`); die laufende Nummer ist die Methoden-ID auf der Leitung, `schemaHash()` dient dem Abgleich. Jede Methode hat ein `Target` (wer sie ausführt), eine `Reliability` und eine Liste typisierter Argumente mit Wertebereich bzw. Längengrenze. Ein `Side#SERVER`-Endpunkt führt nur `Target#SERVER`-Methoden aus; ein `Side#CLIENT`-Endpunkt nur `Target#CLIENT`- und `Target#MULTICAST`-Methoden. Der Server ruft Client-Methoden gezielt (`callTo`) oder an alle Peers (`call`, Multicast) auf. Validierung: Eingehende Aufrufe werden vollständig geprüft (bekannte ID, passende Richtung, Argumentzahl, Wertebereiche, endliche Gleitkommazahlen, gültiges UTF-8, Längengrenzen, keine Restbytes). Ein ungültiger Aufruf wird abgelehnt : der Handler läuft nicht, der Vorfall wird gezählt (`rejectedCount()`), als `Rejection` gemerkt und über den `EngineLogger` als Warnung protokolliert. Beim Senden wird dieselbe Prüfung angewandt (`IllegalArgumentException`), damit lokale Fehler nicht erst beim Empfänger auffallen. Stubs: `stub(Class)` erzeugt zu einer Schnittstelle, deren Methodennamen registrierten Methoden entsprechen, ein Objekt, das Aufrufe serialisiert und über den `Sender` schickt. Parametertypen: `boolean`, `int`/`long`, `float`/`double`, `String`, `byte[]`; bei `Target#CLIENT`-Methoden steht ein führender `int`-Parameter für den Ziel-Peer. Nicht thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SERVER_PEER` | `int` | `0` | Peer-ID des Servers aus Sicht eines Clients. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NetRpc(NetRpc.Side side, NetRpc.Sender sender, EngineLogger logger)` | Erzeugt einen Endpunkt. | `side`: Rolle<br>`sender`: ausgehender Transport<br>`logger`: Logger für abgelehnte Aufrufe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int register(String name, NetRpc.Target target, NetRpc.Reliability reliability, List<NetRpc.Arg> args, NetRpc.Handler handler)` | Registriert eine Methode. Die Reihenfolge muss auf Server und Client identisch sein. | `name`: eindeutiger Name<br>`target`: ausführende Seite<br>`reliability`: Zuverlässigkeit<br>`args`: Argumente (leer erlaubt)<br>`handler`: Ausführung auf der zuständigen Seite (`null` auf der aufrufenden Seite) | Methoden-ID | `IllegalArgumentException`: bei doppeltem Namen oder mehr als 65535 Methoden |
| `long schemaHash()` | Prüfsumme des Schemas (Namen, Ziele, Zuverlässigkeit, Argumenttypen und -grenzen) zum Abgleich beider Seiten. | – | Hash | – |
| `void addPeer(int peer)` | Fügt auf dem Server einen verbundenen Peer hinzu (Empfänger von Multicasts). | `peer`: Peer-ID | – | – |
| `void removePeer(int peer)` | Entfernt einen Peer. | `peer`: Peer-ID | – | – |
| `void call(String name, Object... args)` | Ruft eine Methode auf: ein Client ruft `Target#SERVER`-Methoden, der Server `Target#MULTICAST`-Methoden (an alle Peers). | `name`: Methodenname<br>`args`: Argumente | – | `IllegalArgumentException`: bei unbekannter Methode, falscher Richtung oder ungültigen Argumenten |
| `void callTo(int peer, String name, Object... args)` | Ruft eine `Target#CLIENT`-Methode gezielt auf einem Client auf (nur Server). | `peer`: Ziel-Peer<br>`name`: Methodenname<br>`args`: Argumente | – | `IllegalArgumentException`: bei unbekannter Methode, falscher Richtung oder ungültigen Argumenten |
| `boolean receive(int peer, byte[] data, int length)` | Verarbeitet ein eingehendes RPC-Paket: validiert und führt aus oder lehnt ab und protokolliert. | `peer`: Absender<br>`data`: Paket<br>`length`: Länge | `true`, wenn der Handler ausgeführt wurde | – |
| `<T> T stub(Class<T> iface)` | Erzeugt einen Stub für eine Schnittstelle, deren Methoden registrierten RPC-Methoden entsprechen. | `iface`: Schnittstelle (nur `void`-Methoden) | Proxy, der Aufrufe über `call`/`callTo` sendet | `IllegalArgumentException`: bei unbekannten Methoden, falscher Parameterzahl oder -typen |
| `List<NetRpc.Rejection> rejections()` | Zuletzt abgelehnte Aufrufe (höchstens 256, älteste zuerst). | – | unveränderliche Kopie | – |
| `long rejectedCount()` | Anzahl abgelehnter eingehender Aufrufe. | – | Anzahl | – |
| `long executedCount()` | Anzahl ausgeführter eingehender Aufrufe. | – | Anzahl | – |
| `long handlerErrorCount()` | Anzahl Handler-Ausnahmen. | – | Anzahl | – |
| `long sentCount()` | Anzahl gesendeter Pakete (Multicast zählt je Peer). | – | Anzahl | – |

## `NetRpc.Arg`

```text
static final record NetRpc.Arg
```

Typisiertes Argument mit Grenzen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `kind` | `NetRpc.ArgKind` | Typ |
| `min` | `long` | untere Grenze (INT) bzw. `0` |
| `max` | `long` | obere Grenze (INT) bzw. maximale Länge (STRING/BYTES) |
| `minF` | `double` | untere Grenze (FLOAT) |
| `maxF` | `double` | obere Grenze (FLOAT) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Arg(String name, NetRpc.ArgKind kind, long min, long max, double minF, double maxF)` | Validiert das Argument. | `name`<br>`kind`<br>`min`<br>`max`<br>`minF`<br>`maxF` | `IllegalArgumentException`: bei leerem Namen oder vertauschten Grenzen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NetRpc.Arg bool(String name)` | Wahrheitswert. | `name`: Name | Argument | – |
| `static NetRpc.Arg intRange(String name, long min, long max)` | Ganzzahl im Bereich `[min, max]`. | `name`: Name<br>`min`: Minimum<br>`max`: Maximum | Argument | – |
| `static NetRpc.Arg floatRange(String name, double min, double max)` | Gleitkommazahl im Bereich `[min, max]`. | `name`: Name<br>`min`: Minimum<br>`max`: Maximum | Argument | – |
| `static NetRpc.Arg string(String name, int maxBytes)` | UTF-8-Text mit höchstens `maxBytes` Bytes. | `name`: Name<br>`maxBytes`: Längengrenze | Argument | – |
| `static NetRpc.Arg bytes(String name, int maxBytes)` | Bytefolge mit höchstens `maxBytes` Bytes. | `name`: Name<br>`maxBytes`: Längengrenze | Argument | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `NetRpc.ArgKind kind()` | – | – | – | – |
| `long min()` | – | – | – | – |
| `long max()` | – | – | – | – |
| `double minF()` | – | – | – | – |
| `double maxF()` | – | – | – | – |

## `NetRpc.ArgKind`

```text
static final enum NetRpc.ArgKind
```

Typ eines Arguments.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BOOL` | Wahrheitswert. |
| `INT` | Ganzzahl mit Wertebereich. |
| `FLOAT` | Gleitkommazahl (32 Bit, endlich) mit Wertebereich. |
| `STRING` | UTF-8-Text mit Längengrenze in Bytes. |
| `BYTES` | Bytefolge mit Längengrenze. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NetRpc.ArgKind[] values()` | – | – | – | – |
| `static NetRpc.ArgKind valueOf(String name)` | – | `name` | – | – |

## `NetRpc.Handler`

```text
static interface NetRpc.Handler
```

Ausführung einer RPC-Methode.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void invoke(int peer, Object[] args)` | Führt den (bereits validierten) Aufruf aus. | `peer`: Absender (auf dem Server die Peer-ID des Clients, auf dem Client `SERVER_PEER`)<br>`args`: Argumente: `Boolean`, `Long`, `Float`, `String`, `byte[]` | – | – |

## `NetRpc.Rejection`

```text
static final record NetRpc.Rejection
```

Abgelehnter eingehender Aufruf.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `peer` | `int` | Absender |
| `method` | `String` | Methodenname oder `"?"` bei unbekannter ID |
| `reason` | `String` | Begründung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Rejection(int peer, String method, String reason)` | – | `peer`<br>`method`<br>`reason` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int peer()` | – | – | – | – |
| `String method()` | – | – | – | – |
| `String reason()` | – | – | – | – |

## `NetRpc.Reliability`

```text
static final enum NetRpc.Reliability
```

Zuverlässigkeit der Übertragung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RELIABLE` | Zugestellt und in Reihenfolge. |
| `UNRELIABLE` | Darf verloren gehen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NetRpc.Reliability[] values()` | – | – | – | – |
| `static NetRpc.Reliability valueOf(String name)` | – | `name` | – | – |

## `NetRpc.Sender`

```text
static interface NetRpc.Sender
```

Ausgehender Transport (z. B. `KagTransport` je Peer).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void send(int peer, NetRpc.Reliability reliability, byte[] data)` | Sendet ein serialisiertes RPC-Paket. | `peer`: Ziel-Peer<br>`reliability`: gewünschte Zuverlässigkeit<br>`data`: Paket (Kopie, darf behalten werden) | – | – |

## `NetRpc.Side`

```text
static final enum NetRpc.Side
```

Rolle eines Endpunkts.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SERVER` | Autoritativer Server. |
| `CLIENT` | Client. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NetRpc.Side[] values()` | – | – | – | – |
| `static NetRpc.Side valueOf(String name)` | – | `name` | – | – |

## `NetRpc.Target`

```text
static final enum NetRpc.Target
```

Welche Seite eine Methode ausführt.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SERVER` | Der Client ruft, der Server führt aus. |
| `CLIENT` | Der Server ruft gezielt einen Client, dieser führt aus. |
| `MULTICAST` | Der Server ruft alle Clients, jeder führt aus. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NetRpc.Target[] values()` | – | – | – | – |
| `static NetRpc.Target valueOf(String name)` | – | `name` | – | – |

## `PacketCrypto`

```text
final class PacketCrypto
```

Verschlüsselung und Authentifizierung von Paketen (`#5029`): ChaCha20-Poly1305-AEAD pro Verbindung, X25519-Schlüsselaustausch (HKDF-SHA256 je Richtung getrennt) und Replay-Schutz über ein Nonce-Fenster. Paketformat: `u64 Zähler (big-endian) · Chiffretext · 16 Byte Poly1305-Tag`. Der Zähler ist zugleich Nonce (12 Byte: 4 Nullbytes + Zähler) und zusätzliche authentifizierte Daten. Der Empfänger prüft zuerst das Fenster (1024 Zähler), danach das Tag; erst ein authentisches Paket markiert seinen Zähler als gesehen. Manipulierte Pakete zählen in `rejectedAuthentication()`, wiederholte oder zu alte in `rejectedReplay()`. Es gibt keine Server-Identitätsprüfung (anonymer Schlüsselaustausch); Schutz gegen aktive Man-in-the-Middle-Angriffe erfordert eine zusätzliche Zertifizierung. Nicht thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `OVERHEAD` | `int` | `24` | Zusätzliche Bytes je Paket (Zähler + Tag). |
| `REPLAY_WINDOW` | `int` | `1024` | Größe des Replay-Fensters in Paketen. |
| `KEY_BYTES` | `int` | `32` | Länge der rohen X25519-Schlüssel in Bytes. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PacketCrypto fromKeys(byte[] sendKey, byte[] receiveKey)` | Erzeugt eine Verbindung aus zwei vorhandenen 32-Byte-Schlüsseln. | `sendKey`: Schlüssel für ausgehende Pakete<br>`receiveKey`: Schlüssel für eingehende Pakete | Verbindungskontext | – |
| `byte[] seal(byte[] plain, int len)` | Verschlüsselt und authentifiziert ein Paket. | `plain`: Nutzdaten<br>`len`: Länge der Nutzdaten | Paket (`len + OVERHEAD` Byte) | – |
| `byte[] open(byte[] packet, int len)` | Prüft und entschlüsselt ein Paket. Manipulierte, wiederholte und zu alte Pakete werden verworfen und gezählt. | `packet`: empfangenes Paket<br>`len`: Länge in Bytes | Klartext oder `null`, wenn das Paket verworfen wurde | – |
| `long accepted()` | Erfolgreich entschlüsselte Pakete. | – | Anzahl | – |
| `long rejectedAuthentication()` | Wegen fehlerhaftem Tag (Manipulation, falscher Schlüssel, zu kurz) verworfene Pakete. | – | Anzahl | – |
| `long rejectedReplay()` | Wegen Wiederholung oder zu altem Zähler verworfene Pakete. | – | Anzahl | – |
| `long nextSendCounter()` | Nächster Sendezähler (zum Testen von Zählerständen). | – | Zähler | – |

## `PacketCrypto.KeyExchange`

```text
static final class PacketCrypto.KeyExchange
```

Ein X25519-Schlüsselpaar mit Ableitung der Sitzungsschlüssel.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PacketCrypto.KeyExchange generate()` | Erzeugt ein zufälliges Schlüsselpaar. | – | Schlüsselaustausch | – |
| `static PacketCrypto.KeyExchange fromPrivateKey(byte[] scalar)` | Erzeugt ein Schlüsselpaar aus einem rohen 32-Byte-Skalar (RFC 7748), z. B. für Testvektoren. | `scalar`: privater Schlüssel (32 Byte) | Schlüsselaustausch | – |
| `byte[] publicKey()` | Roher öffentlicher Schlüssel (u-Koordinate, little-endian, 32 Byte). | – | Kopie des öffentlichen Schlüssels | – |
| `byte[] sharedSecret(byte[] peerPublic)` | Gemeinsames X25519-Geheimnis. | `peerPublic`: öffentlicher Schlüssel der Gegenstelle (32 Byte) | 32 Byte Geheimnis | `IllegalArgumentException`: bei ungültigem oder niedrig-geordnetem Schlüssel |
| `PacketCrypto deriveClient(byte[] serverPublic)` | Leitet die Sitzungsschlüssel auf Client-Seite ab. | `serverPublic`: öffentlicher Schlüssel des Servers | Verbindungskontext (sendet mit dem Client→Server-Schlüssel) | – |
| `PacketCrypto deriveServer(byte[] clientPublic)` | Leitet die Sitzungsschlüssel auf Server-Seite ab. | `clientPublic`: öffentlicher Schlüssel des Clients | Verbindungskontext (sendet mit dem Server→Client-Schlüssel) | – |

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

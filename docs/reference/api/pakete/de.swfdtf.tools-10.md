# `de.swfdtf.tools`: ZstdFrameCodec bis ZstdFrameCodec

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `ZstdFrameCodec`

```text
final class ZstdFrameCodec implements VpakFrameCodec
```

Zstandard-Frame-Codec (RFC 8878) in reinem Java für `.vpak`-v3-Einträge (`#2824`). Abgegrenzte Teilmenge: Der Encoder schreibt spezifikationskonforme Zstd-Frames (Magic `0xFD2FB528`, Single-Segment, Frame-Content-Size, Content-Checksum = XXH64) aus `Raw`- und `RLE`-Blöcken; diese Frames dekodiert jedes Zstd-Werkzeug. Der Decoder liest Frames aus `Raw`-/`RLE`-Blöcken beliebiger Herkunft; entropiekodierte `Compressed`-Blöcke (FSE/Huffman) sind nicht implementiert und erfordern einen nativen Codec, der sich über `VpakFrameCodec` unter `ID` registriert. Für echte Kompression in reinem Java steht `DeflateFrameCodec` bereit.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ID` | `int` | `1` | Codec-Kennung im Inhaltsverzeichnis. |
| `FRAME_MAGIC` | `int` | `-47205080` | Zstd-Frame-Magic (Little Endian). |
| `MAX_BLOCK_SIZE` | `int` | `131072` | Maximale Blockgröße laut Spezifikation. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ZstdFrameCodec()` | Erzeugt den Codec (zustandslos, threadsicher). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int id()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `byte[] encodeFrame(byte[] src, int off, int len)` | – | `src`<br>`off`<br>`len` | – | – |
| `int decodeFrame(byte[] frame, int off, int len, byte[] dst, int dstOff, int expected)` | – | `frame`<br>`off`<br>`len`<br>`dst`<br>`dstOff`<br>`expected` | – | `IOException` |
| `static long xxh64(byte[] data, int off, int len, long seed)` | Berechnet XXH64 (wie von Zstd für Content-Checksum und Seek-Table verwendet). | `data`: Daten<br>`off`: Startindex<br>`len`: Länge<br>`seed`: Seed | 64-Bit-Hash | – |

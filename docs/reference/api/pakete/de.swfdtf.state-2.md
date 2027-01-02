# `de.swfdtf.state`: InputTape.ReplayResult bis QuestGraph.Builder

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `InputTape.ReplayResult`

```text
static final record InputTape.ReplayResult
```

Ergebnis eines Replays.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `ticks` | `long` | abgespielte Ticks |
| `snapshots` | `int` | geprüfte Snapshots |
| `firstMismatch` | `long` | Tick des ersten abweichenden Snapshots oder `-1` |
| `finalState` | `float[]` | Bewegungszustand nach dem letzten Tick |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReplayResult(long ticks, int snapshots, long firstMismatch, float[] finalState)` | – | `ticks`<br>`snapshots`<br>`firstMismatch`<br>`finalState` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean bitExact()` | Prüft auf exakte Bit-Gleichheit aller Snapshots. | – | `true`, wenn keine Abweichung auftrat | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long ticks()` | – | – | – | – |
| `int snapshots()` | – | – | – | – |
| `long firstMismatch()` | – | – | – | – |
| `float[] finalState()` | – | – | – | – |

## `InputTape.Simulation`

```text
static interface InputTape.Simulation
```

Headless-Simulation, die vom Tape gespeist wird.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void step(long tick, long mask)` | Simuliert einen festen Tick. | `tick`: Tick-Index<br>`mask`: Eingabebitmaske dieses Ticks | – | – |
| `void capture(float[] out)` | Schreibt den Bewegungszustand (z. B. `x, y, vx, vy`) in `out`. | `out`: Zielpuffer der Länge `InputTape#snapshotWidth()` | – | – |

## `InterestGrid`

```text
final class InterestGrid
```

Relevanz- und Interest-Management (`#5051`): Ein gleichmäßiges räumliches Gitter bestimmt pro Client (Betrachter mit Position, Radius und Sichtbarkeitsgruppen-Maske) die sichtbaren Entitäten. Unter einem Bandbreitenbudget wählt eine Prioritätsakkumulation je (Client, Entität) die zu sendenden Entitäten: Der Akkumulator wächst jeden Tick um `Priorität / (1 + Distanz / Zellgröße)`, gesendete Entitäten werden zurückgesetzt, daher verhungert keine relevante Entität.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InterestGrid(float cellSize)` | Erzeugt ein Gitter. | `cellSize`: Kantenlänge einer Zelle in Weltraumeinheiten | `IllegalArgumentException`: bei nicht positiver Zellgröße |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void put(int id, float x, float y, int groupMask, float priority, byte[] payload)` | Fügt eine Entität ein oder verschiebt/aktualisiert sie. | `id`: Entitäts-ID<br>`x`: Position X<br>`y`: Position Y<br>`groupMask`: Sichtbarkeitsgruppen<br>`priority`: Basispriorität (größer = häufiger)<br>`payload`: Nutzdaten | – | – |
| `void remove(int id)` | Entfernt eine Entität. | `id`: Entitäts-ID | – | – |
| `void setViewer(int clientId, float x, float y, float radius, int groupMask)` | Setzt oder aktualisiert den Betrachter eines Clients. | `clientId`: Client<br>`x`: Position X<br>`y`: Position Y<br>`radius`: Sichtradius<br>`groupMask`: sichtbare Gruppen (Bitmaske) | – | – |
| `void removeViewer(int clientId)` | Entfernt einen Client samt Akkumulatoren. | `clientId`: Client | – | – |
| `int[] relevant(int clientId)` | Relevante Entitäten eines Clients: innerhalb des Radius (Kreis) und mit gemeinsamer Sichtbarkeitsgruppe. | `clientId`: Client | aufsteigend sortierte Entitäts-IDs | `IllegalArgumentException`: bei unbekanntem Client |
| `InterestGrid.Selection select(int clientId, int budgetBytes)` | Wählt für einen Tick die zu sendenden Entitäten unter einem Byte-Budget (Prioritätsakkumulation). | `clientId`: Client<br>`budgetBytes`: Budget der serialisierten Aktualisierung in Bytes | Auswahl; gewählte Entitäten werden zurückgesetzt, übrige akkumulieren weiter | – |
| `byte[] encode(int[] entityIds)` | Serialisiert eine Aktualisierung (Anzahl, je Entität ID, Position und Nutzdaten). | `entityIds`: Entitäten | Bytes | – |
| `Map<Integer, InterestGrid.Entry> entries()` | Alle Entitäten in ID-Reihenfolge (zum Vergleich mit einem Brute-Force-Orakel). | – | Kopie der Einträge | – |
| `int size()` | Anzahl der Entitäten. | – | Anzahl | – |

## `InterestGrid.Entry`

```text
static final record InterestGrid.Entry
```

Zustand einer Entität im Gitter.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `int` | Entitäts-ID |
| `x` | `float` | Position X |
| `y` | `float` | Position Y |
| `groupMask` | `int` | Sichtbarkeitsgruppen (Bitmaske) |
| `priority` | `float` | Basispriorität |
| `payload` | `byte[]` | Nutzdaten der Replikation |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Entry(int id, float x, float y, int groupMask, float priority, byte[] payload)` | – | `id`<br>`x`<br>`y`<br>`groupMask`<br>`priority`<br>`payload` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int id()` | – | – | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `int groupMask()` | – | – | – | – |
| `float priority()` | – | – | – | – |
| `byte[] payload()` | – | – | – | – |

## `InterestGrid.Selection`

```text
static final record InterestGrid.Selection
```

Ergebnis einer Auswahl.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `entityIds` | `int[]` | gewählte Entitäten (absteigend nach Akkumulator) |
| `bytes` | `int` | serialisierte Größe der Aktualisierung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Selection(int[] entityIds, int bytes)` | – | `entityIds`<br>`bytes` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int[] entityIds()` | – | – | – | – |
| `int bytes()` | – | – | – | – |

## `InterpolationBuffer`

```text
final class InterpolationBuffer
```

Snapshot-Interpolation für Fremd-Entitäten (`#5038`): rendert eine entfernte Größe (Vektor aus `double`) mit adaptivem Interpolationsverzug zwischen zwei Snapshots und extrapoliert bei Lücken. Der Verzug passt sich an Snapshot-Intervall und gemessenen Ankunfts-Jitter an (`2 × Intervall + 4 × Jitter`), sodass ein einzelner verlorener Snapshot überbrückt wird. Die Renderzeit läuft stetig (Anpassung höchstens `{@value #MAX_SLEW}` je Frame-Zeit), Verzugsänderungen erzeugen also keine Sprünge. Bei Datenmangel wird mit der letzten Geschwindigkeit höchstens `MAX_EXTRAPOLATION_SECONDS` extrapoliert; beim Wechsel zurück zur Interpolation wird eine entstandene Abweichung über wenige Frames ausgeblendet. Zeiten sind Sekunden; `sample` muss mit nicht abnehmender lokaler Zeit aufgerufen werden. Nicht thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_SLEW` | `double` | `0.05` | Maximaler relativer Anteil, um den die Renderzeit je Frame von der Echtzeit abweichen darf. |
| `MAX_EXTRAPOLATION_SECONDS` | `double` | `0.25` | Maximale Extrapolationsdauer in Sekunden; danach wird der letzte Wert gehalten. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InterpolationBuffer(int dimensions, double initialInterval)` | Erzeugt den Puffer. | `dimensions`: Anzahl der Werte je Snapshot<br>`initialInterval`: erwartetes Snapshot-Intervall in Sekunden (z. B. 0,05 bei 20 Hz) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void add(double serverTime, double receiveTime, double[] values)` | Nimmt einen empfangenen Snapshot auf; doppelte und ältere Zeitstempel innerhalb des Verlaufs werden ersetzt bzw. einsortiert. | `serverTime`: Zeitstempel des Servers in Sekunden<br>`receiveTime`: lokale Empfangszeit in Sekunden<br>`values`: Werte (Länge = Dimensionen) | – | – |
| `double currentDelay()` | Aktueller adaptiver Interpolationsverzug. | – | Verzug in Sekunden | – |
| `boolean isExtrapolating()` | Gibt an, ob der letzte `sample`-Aufruf extrapoliert hat. | – | `true` bei Extrapolation | – |
| `long extrapolatedFrames()` | Anzahl der Frames, in denen extrapoliert wurde. | – | Frame-Zähler | – |
| `double[] sample(double localTime)` | Berechnet den darzustellenden Wert für die lokale Zeit. | `localTime`: lokale Zeit in Sekunden (nicht abnehmend) | darzustellende Werte oder `null`, solange noch kein Snapshot vorliegt | – |

## `KeyDerivationVault`

```text
final class KeyDerivationVault implements AutoCloseable
```

Lokaler Schlüsseltresor (`#2240`): leitet Master-Schlüssel per `Argon2id` aus einer Passphrase ab oder bindet sie an den Plattform-Schlüsselbund (macOS Keychain, Windows DPAPI, Linux Secret Service). Ableitungen laufen immer auf dem eigenen Worker-Thread `{@value #WORKER_THREAD_NAME}`, nie auf dem Render-Thread; `deriveBlocking(char[], byte[])` verweigert den mit `bindRenderThread(Thread)` registrierten Thread. Im Headless-CI (`CI`, `GITHUB_ACTIONS`, `KAGAYAKI_TEST_KEYRING`) oder ohne verfügbaren OS-Schlüsselbund wählt `detectKeyring` den flüchtigen `TestKeyring`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_PARAMS` | `Argon2id.Params` | – | Standardkosten laut Ziel: `t=3, m=65536 KiB, p=1`, 32-Byte-Schlüssel. |
| `SERVICE` | `String` | `"KAGAYAKI"` | Dienstname im Schlüsselbund. |
| `WORKER_THREAD_NAME` | `String` | `"kagayaki-kdf"` | Name des Ableitungs-Threads. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `KeyDerivationVault(KeyDerivationVault.Keyring keyring, Argon2id.Params params)` | Erzeugt einen Tresor. | `keyring`: Schlüsselbund-Backend<br>`params`: Argon2id-Kosten | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static KeyDerivationVault createDefault()` | Tresor mit `DEFAULT_PARAMS` und automatisch gewähltem Schlüsselbund der laufenden Umgebung. | – | Tresor | – |
| `static KeyDerivationVault.Keyring detectKeyring(Map<String, String> env, String osName, Predicate<String> commandAvailable)` | Wählt das Schlüsselbund-Backend: Headless-CI → `TestKeyring`; sonst der OS-Schlüsselbund, sofern das Werkzeug (und unter Linux eine D-Bus-Sitzung) verfügbar ist; andernfalls ebenfalls `TestKeyring`. | `env`: Umgebungsvariablen<br>`osName`: Wert von `os.name`<br>`commandAvailable`: prüft, ob ein Kommando im `PATH` liegt | gewähltes Backend | – |
| `KeyDerivationVault.Keyring keyring()` | Aktives Schlüsselbund-Backend. | – | Backend | – |
| `Argon2id.Params params()` | Argon2id-Kosten dieses Tresors. | – | Parameter | – |
| `void bindRenderThread(Thread thread)` | Registriert den Render-Thread, auf dem keine Ableitung laufen darf. | `thread`: Render-Thread | – | – |
| `CompletableFuture<byte[]> deriveFromPassphrase(char[] passphrase, byte[] salt)` | Leitet asynchron auf dem Worker-Thread einen Schlüssel aus einer Passphrase ab. Die Passphrase wird kopiert; der Aufrufer darf sein Array danach löschen. | `passphrase`: Passphrase<br>`salt`: Salt (≥ 8 Bytes) | Zukunft mit dem 32-Byte-Schlüssel (bzw. `params.tagLength()`) | – |
| `byte[] deriveBlocking(char[] passphrase, byte[] salt)` | Synchrone Ableitung für Worker-/Lade-Threads. | `passphrase`: Passphrase<br>`salt`: Salt | Schlüssel | `IllegalStateException`: auf dem registrierten Render-Thread |
| `CompletableFuture<byte[]> platformMasterKey(String account)` | Lädt asynchron den plattformgebundenen Master-Schlüssel eines Kontos aus dem Schlüsselbund oder legt einen neuen 32-Byte-Zufallsschlüssel an. | `account`: Konto (z. B. Profil-ID) | Zukunft mit dem Master-Schlüssel | – |
| `void close()` | Beendet den Worker-Thread. | – | – | – |

## `KeyDerivationVault.Keyring`

```text
static interface KeyDerivationVault.Keyring
```

Speicher für Master-Schlüssel.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Name des Backends (Diagnose). | – | Backend-Name | – |
| `boolean isTestKeyring()` | Ob es sich um den flüchtigen Test-Schlüsselbund handelt. | – | `true` für `TestKeyring` | – |
| `Optional<byte[]> load(String service, String account)` | Lädt ein Geheimnis. | `service`: Dienst<br>`account`: Konto | Geheimnis, falls vorhanden | `IOException`: bei Backend-Fehlern |
| `void store(String service, String account, byte[] secret)` | Speichert (oder ersetzt) ein Geheimnis. | `service`: Dienst<br>`account`: Konto<br>`secret`: Geheimnis | – | `IOException`: bei Backend-Fehlern |

## `KeyDerivationVault.OsKeyring`

```text
static final class KeyDerivationVault.OsKeyring implements KeyDerivationVault.Keyring
```

Schlüsselbund des Betriebssystems über dessen Kommandozeilenwerkzeug. Geheimnisse werden Base64-kodiert übertragen; unter macOS steht das Geheimnis kurz in der Argumentliste von `security`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OsKeyring(KeyDerivationVault.Platform platform, Path dpapiDirectory)` | Erzeugt das Backend. | `platform`: Plattform<br>`dpapiDirectory`: Ablageverzeichnis der DPAPI-Blobs (nur Windows, sonst ignoriert) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `KeyDerivationVault.Platform platform()` | Plattform dieses Backends. | – | Plattform | – |
| `String name()` | – | – | – | – |
| `List<String> loadCommand(String service, String account)` | Kommandozeile zum Lesen eines Geheimnisses. | `service`: Dienst<br>`account`: Konto | Kommando und Argumente | – |
| `List<String> storeCommand(String service, String account, String secretBase64)` | Kommandozeile zum Speichern eines Geheimnisses (unter Linux/Windows kommt das Geheimnis über stdin). | `service`: Dienst<br>`account`: Konto<br>`secretBase64`: Base64-Geheimnis (nur macOS in der Argumentliste) | Kommando und Argumente | – |
| `Optional<byte[]> load(String service, String account)` | – | `service`<br>`account` | – | `IOException` |
| `void store(String service, String account, byte[] secret)` | – | `service`<br>`account`<br>`secret` | – | `IOException` |

## `KeyDerivationVault.Platform`

```text
static final enum KeyDerivationVault.Platform
```

Unterstützte Plattform-Schlüsselbunde.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MACOS` | macOS Keychain über `security`. |
| `WINDOWS` | Windows DPAPI (`CurrentUser`) über PowerShell, Blob im Benutzerprofil. |
| `LINUX` | Linux Secret Service über `secret-tool`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static KeyDerivationVault.Platform[] values()` | – | – | – | – |
| `static KeyDerivationVault.Platform valueOf(String name)` | – | `name` | – | – |

## `KeyDerivationVault.TestKeyring`

```text
static final class KeyDerivationVault.TestKeyring implements KeyDerivationVault.Keyring
```

Flüchtiger In-Memory-Schlüsselbund für Headless-CI und Tests.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TestKeyring(String reason)` | Erzeugt einen leeren Test-Schlüsselbund. | `reason`: Grund der Auswahl (Diagnose) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String reason()` | Grund, aus dem dieser Schlüsselbund gewählt wurde. | – | Grund | – |
| `String name()` | – | – | – | – |
| `boolean isTestKeyring()` | – | – | – | – |
| `Optional<byte[]> load(String service, String account)` | – | `service`<br>`account` | – | – |
| `void store(String service, String account, byte[] secret)` | – | `service`<br>`account`<br>`secret` | – | – |

## `KeyedListReconciler`

```text
final class KeyedListReconciler<T, K, N>
```

Schlüsselbasierter Listen-Reconciler (`#1857`): gleicht eine Liste mit ihren Knoten ab. Knoten mit bekanntem Schlüssel bleiben dieselbe Instanz (Fokus und Animation bleiben erhalten); die längste aufsteigende Teilfolge der alten Positionen bleibt stehen, nur der Rest wird verschoben.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `KeyedListReconciler(Function<? super T, ? extends K> key, Function<? super T, ? extends N> factory, BiConsumer<? super N, ? super T> updater)` | Erzeugt den Reconciler. | `key`: Schlüssel eines Elements<br>`factory`: erzeugt den Knoten eines neuen Elements<br>`updater`: aktualisiert den Knoten eines vorhandenen Elements | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<N> reconcile(List<? extends T> items, KeyedListReconciler.Host<N> host)` | Gleicht den Host mit `items` ab. | `items`: neue Liste<br>`host`: Container mit dem Stand des letzten Aufrufs | Knoten in neuer Reihenfolge | `IllegalArgumentException`: bei doppeltem Schlüssel |

## `KeyedListReconciler.Host`

```text
static interface KeyedListReconciler.Host<N>
```

Container, der die Änderungen ausführt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void insertBefore(N node, N before)` | Fügt einen neuen Knoten ein oder verschiebt einen vorhandenen. | `node`: Knoten<br>`before`: Nachfolger oder `null` für das Ende | – | – |
| `void remove(N node)` | Entfernt einen Knoten. | `node`: Knoten | – | – |

## `KeyedSaveContainer`

```text
final class KeyedSaveContainer
```

Verschlüsselter Save-Container mit `keyId` im Header (`#2243`), damit mehrere Schlüsselversionen gleichzeitig aktiv sein können. Format: `"KRSV" | Version 1 | int keyId | 12-Byte-Nonce | ChaCha20-Poly1305(Klartext)`; der komplette Header ist AAD, eine geänderte `keyId` scheitert daher an der Authentifizierung.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `HEADER_LENGTH` | `int` | `21` | Headerlänge in Bytes. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] seal(int keyId, byte[] key, byte[] plaintext, SecureRandom random)` | Versiegelt einen Klartext. | `keyId`: Schlüsselversion<br>`key`: 32-Byte-Schlüssel dieser Version<br>`plaintext`: Klartext<br>`random`: Zufallsquelle für die Nonce | Container | `GeneralSecurityException`: bei Kryptofehlern |
| `static int keyId(byte[] container)` | Liest die Schlüsselversion aus dem Header. | `container`: Container | `keyId` | `GeneralSecurityException`: bei fehlendem oder fremdem Header |
| `static byte[] open(byte[] container, IntFunction<byte[]> keys)` | Öffnet einen Container mit dem Schlüssel seiner `keyId`. | `container`: Container<br>`keys`: liefert den Schlüssel zu einer `keyId` oder `null` | Klartext | `GeneralSecurityException`: bei unbekannter Version, falschem Schlüssel oder Manipulation |

## `KeyRotationMigrator`

```text
final class KeyRotationMigrator
```

Unterbrechungssichere Umschlüsselung von Bestands-Saves (`#2243`). Jeder Slot ist ein `KeyedSaveContainer`. Die Rotation arbeitet je Slot per Copy-Verify-Swap: Klartext mit dem alten Schlüssel öffnen, mit dem neuen in `<slot>.rot.tmp` versiegeln und `fsync`en, die Temp-Datei zurücklesen und gegen den Klartext prüfen, dann per atomarem `rename` über den Slot legen. Ein Abbruch an beliebiger Stelle lässt den Slot daher entweder unverändert (alter Schlüssel) oder vollständig umgeschlüsselt (neuer Schlüssel); halbe Temp-Dateien werden beim nächsten Lauf entfernt. Solange alte `keyId`s aktiv bleiben, ist jeder Slot lesbar.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TEMP_SUFFIX` | `String` | `".rot.tmp"` | Suffix der Temp-Datei während des Umschlüsselns. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `KeyRotationMigrator(Map<Integer, byte[]> activeKeys, SecureRandom random)` | Erzeugt einen Migrator. | `activeKeys`: aktive Schlüssel je `keyId` (alte und neue Version)<br>`random`: Zufallsquelle für Nonces | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] read(Path slot)` | Liest einen Slot mit dem Schlüssel seiner Header-`keyId`. | `slot`: Slot-Datei | Klartext | `IOException`: bei Lesefehlern<br>`GeneralSecurityException`: bei unbekannter `keyId` oder Manipulation |
| `void write(Path slot, int keyId, byte[] plaintext)` | Schreibt einen Slot atomar mit der angegebenen Schlüsselversion. | `slot`: Slot-Datei<br>`keyId`: Schlüsselversion<br>`plaintext`: Klartext | – | `IOException`: bei Schreibfehlern<br>`GeneralSecurityException`: bei unbekannter `keyId` |
| `KeyRotationMigrator.Report rotate(List<Path> slots, int newKeyId)` | Schlüsselt alle Slots auf `newKeyId` um. | `slots`: Slot-Dateien<br>`newKeyId`: Ziel-Schlüsselversion | Bericht | `IOException`: bei Ein-/Ausgabefehlern<br>`GeneralSecurityException`: bei unbekannten Schlüsseln oder fehlgeschlagener Verifikation |
| `KeyRotationMigrator.Report rotate(List<Path> slots, int newKeyId, KeyRotationMigrator.ProgressHook hook)` | Schlüsselt alle Slots auf `newKeyId` um und meldet jede Phase an `hook`. | `slots`: Slot-Dateien<br>`newKeyId`: Ziel-Schlüsselversion<br>`hook`: Fortschritts-/Fehlerinjektions-Rückruf | Bericht | `IOException`: bei Ein-/Ausgabefehlern oder Abbruch durch `hook`<br>`GeneralSecurityException`: bei unbekannten Schlüsseln oder fehlgeschlagener Verifikation |
| `static Path tempFile(Path slot)` | Pfad der Temp-Datei eines Slots. | `slot`: Slot-Datei | `<slot>.rot.tmp` | – |

## `KeyRotationMigrator.Phase`

```text
static final enum KeyRotationMigrator.Phase
```

Phase innerhalb eines Slots (für Fortschritt und Fehlerinjektion).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `READ` | Slot gelesen und mit dem alten Schlüssel geöffnet. |
| `TEMP_WRITTEN` | Neuer Container in die Temp-Datei geschrieben und synchronisiert. |
| `VERIFIED` | Temp-Datei zurückgelesen und verifiziert. |
| `SWAPPED` | Temp-Datei atomar über den Slot gelegt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static KeyRotationMigrator.Phase[] values()` | – | – | – | – |
| `static KeyRotationMigrator.Phase valueOf(String name)` | – | `name` | – | – |

## `KeyRotationMigrator.ProgressHook`

```text
static interface KeyRotationMigrator.ProgressHook
```

Rückruf nach jeder Phase; eine Ausnahme bricht die Rotation ab.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void after(int slotIndex, Path slot, KeyRotationMigrator.Phase phase)` | Wird nach Abschluss einer Phase aufgerufen. | `slotIndex`: Index des Slots in der Rotationsliste<br>`slot`: Slot-Datei<br>`phase`: abgeschlossene Phase | – | `IOException`: bricht die Rotation ab |

## `KeyRotationMigrator.Report`

```text
static final record KeyRotationMigrator.Report
```

Ergebnis einer Rotation.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `rotated` | `int` | umgeschlüsselte Slots |
| `alreadyCurrent` | `int` | Slots, die schon die Ziel-`keyId` trugen |
| `staleTempFilesRemoved` | `int` | entfernte Reste eines abgebrochenen Laufs |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(int rotated, int alreadyCurrent, int staleTempFilesRemoved)` | – | `rotated`<br>`alreadyCurrent`<br>`staleTempFilesRemoved` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int rotated()` | – | – | – | – |
| `int alreadyCurrent()` | – | – | – | – |
| `int staleTempFilesRemoved()` | – | – | – | – |

## `KStateV2Codec`

```text
final class KStateV2Codec
```

Binäres `KStateV2`-Containerformat für Produktions-Snapshots (`#2222`). Layout (alle Ganzzahlen Little-Endian, Gesamtlänge ein Vielfaches von 64 Byte): Header (64 Byte): 0 "KST2" Magic 4 u16 formatVersion = 2 6 u16 flags = 0 8 u64 schemaFingerprint FNV-1a-64 über sortierte Schlüssel + Werttypen (oder vom Aufrufer) 16 u32 entryCount 20 u32 payloadLength 24 u32 payloadCrc32c 28 32 Byte reserviert = 0 60 u32 headerCrc32c CRC32C über die Bytes 0..59 Payload (ab Offset 64): je Eintrag LEB128-Schlüssellänge, UTF-8-Schlüssel, Typ-Tag, Wert (Ganzzahlen als ZigZag-LEB128, Gleitkomma als IEEE-754-Bits, Strings/Bytes mit LEB128-Länge), danach Null-Padding auf 64-Byte-Grenze. Schlüssel werden sortiert geschrieben, wodurch die Kodierung deterministisch ist (Voraussetzung für die Payload-Deduplizierung im `MerkleTimelineDag`). Hinweis: Das Ziel nennt `MemorySegment`; `java.lang.foreign` ist in Java 21 Preview-API, daher arbeitet die Referenz-Implementierung auf einem 64-Byte-alignierten `byte[]`-Layout mit identischem Header. Unterstützte Werttypen: `null`, `Boolean`, `Integer`, `Long`, `Float`, `Double`, `String` und `byte[]`. Instanzen sind nicht thread-sicher (wiederverwendeter Schreibpuffer).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `HEADER_SIZE` | `int` | `64` | Header-Länge und Alignment in Byte. |
| `FORMAT_VERSION` | `int` | `2` | Formatversion im Header. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `KStateV2Codec()` | Erzeugt einen Codec mit leerem Schreibpuffer. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] encode(Map<String, ?> state)` | Kodiert einen State mit automatisch berechnetem Schema-Fingerprint. | `state`: Schlüssel-Wert-Paare | 64-Byte-aligniertes `KST2`-Abbild | – |
| `byte[] encode(Map<String, ?> state, long schemaFingerprint)` | Kodiert einen State mit vorgegebenem Schema-Fingerprint. | `state`: Schlüssel-Wert-Paare<br>`schemaFingerprint`: Fingerprint des Aufrufer-Schemas | 64-Byte-aligniertes `KST2`-Abbild | – |
| `KStateV2Codec.Snapshot decode(byte[] data)` | Dekodiert und validiert ein `KST2`-Abbild. | `data`: Abbild | Fingerprint und Werte | `CorruptSaveHeaderException`: bei manipuliertem Header, falschen Längen oder Prüfsummen |
| `static byte[] leb128(long value)` | Kodiert einen vorzeichenlosen Wert als LEB128. | `value`: Wert (als vorzeichenlos interpretiert) | LEB128-Bytes | – |

## `KStateV2Codec.Snapshot`

```text
static final record KStateV2Codec.Snapshot
```

Ergebnis einer Dekodierung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `schemaFingerprint` | `long` | Schema-Fingerprint aus dem Header |
| `values` | `Map<String, Object>` | Werte in sortierter Schlüsselreihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Snapshot(long schemaFingerprint, Map<String, Object> values)` | – | `schemaFingerprint`<br>`values` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long schemaFingerprint()` | – | – | – | – |
| `Map<String, Object> values()` | – | – | – | – |

## `LocalizationAdvancedServices`

```text
final class LocalizationAdvancedServices
```

Chapter 9 localization resolution services: regional locale fallback chains, culture-specific date/number formatting, drop-in `tl/<lang>/` language packs, localized asset swaps, idempotent context-annotated key extraction, deterministic hash IDs, Windows-1252/BOM decode recovery, glossary consistency checking, pronoun macros, and localized metadata lookups (`#0696`, `#0697`, `#0700`, `#0702`, `#0704`, `#0708`, `#0710`, `#0712`, `#0715`, `#0719`, `#0725`, `#0727`, `#0734`, `#0737`, `#0741`, `#0743`, `#0745`, `#0748`, `#0750`, `#0755`, `#0758`, `#0760`, `#0763`).

## `LocalizationAdvancedServices.DropInLanguagePackManager`

```text
static final class LocalizationAdvancedServices.DropInLanguagePackManager
```

Scans drop-in fan translation folders `tl/<lang>/`, validates `tl_version` hints, resolves localized image swaps (`assets/images/tl/<lang>/...`), and performs zero-loss live reloads (`#0700`, `#0702`, `#0743`, `#0755`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DropInLanguagePackManager()` | Creates a `DropInLanguagePackManager`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<LocalizationAdvancedServices.DropInLanguagePackManager.LanguagePackInfo> scanDropInLanguagePacks(Path projectRoot, String engineVersion)` | Scans `projectRoot/tl/` for external fan translation folders (`#0700`, `#0755`). | `projectRoot`: project directory<br>`engineVersion`: current engine version prefix (e.g. `"1.0"`) | list of discovered `LanguagePackInfo` entries | `IOException`: if directory scanning fails |
| `static String resolveLocalizedImageAsset(Path projectRoot, String language, String relativeImage)` | Resolves localized image asset override under `assets/images/tl/<lang>/<relPath>` falling back cleanly to base `assets/images/<relPath>` if missing (`#0702`). | `projectRoot`: project directory<br>`language`: active language<br>`relativeImage`: relative image path under `assets/images/` | relative asset path pointing to localized swap or base asset | – |

## `LocalizationAdvancedServices.DropInLanguagePackManager.LanguagePackInfo`

```text
static final record LocalizationAdvancedServices.DropInLanguagePackManager.LanguagePackInfo
```

Discovery report for a drop-in language directory (`#0700`, `#0755`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `language` | `String` | directory language name |
| `versionTag` | `String` | declared `tl_version` string |
| `versionWarning` | `String` | optional warning if pack targets an older engine release |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LanguagePackInfo(String language, String versionTag, String versionWarning)` | – | `language`<br>`versionTag`<br>`versionWarning` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String language()` | – | – | – | – |
| `String versionTag()` | – | – | – | – |
| `String versionWarning()` | – | – | – | – |

## `LocalizationAdvancedServices.RegionalLocaleResolver`

```text
static final class LocalizationAdvancedServices.RegionalLocaleResolver
```

Resolves regional language tag fallback chains (`de_AT -> de -> default`), suggests initial OS language at first boot, and formats dates/numbers strictly using explicit game `Locale` rather than OS defaults (`#0697`, `#0719`, `#0734`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RegionalLocaleResolver()` | Creates a `RegionalLocaleResolver`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Locale toJavaLocale(String languageCode)` | Maps KAGAYAKI language code to Java `Locale`. | `languageCode`: game language code (e.g. `"deutsch"`, `"de_AT"`, `"en_GB"`) | matching `Locale` | – |
| `static String resolveBestLanguageMatch(String requestedTag, Set<String> availableLanguages, String fallbackDefault)` | Resolves most specific translation candidate along chain `region_code -> lang -> default` (`#0734`). | `requestedTag`: requested language tag (e.g. `"de_AT"`)<br>`availableLanguages`: languages with loaded translation bundles<br>`fallbackDefault`: project fallback default | best matching language identifier | – |
| `static String suggestFirstLaunchLanguage(Locale osLocale, Set<String> available, String defaultLang)` | Suggests first-boot language given OS system locale and project default (`#0719`). | `osLocale`: detected OS system locale<br>`available`: available project languages<br>`defaultLang`: default base language code | suggested startup language identifier | – |
| `static String formatTimestamp(Instant instant, String languageCode, ZoneId zoneId)` | Formats an instant strictly according to the explicit active game language (`#0697`). | `instant`: UTC timestamp<br>`languageCode`: game language identifier<br>`zoneId`: display time zone | localized date/time string | – |

## `LocalizationAdvancedServices.TranslationKeyAndMacroServices`

```text
static final class LocalizationAdvancedServices.TranslationKeyAndMacroServices
```

Provides deterministic hash IDs for duplicate phrases across scenes, idempotent context extraction, obsolete entry pruning, BOM/Windows-1252 encoding recovery, arbitrary-order variable templates, undefined placeholder checks, pronoun macros, and localized metadata lookups.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TranslationKeyAndMacroServices()` | Creates a `TranslationKeyAndMacroServices` helper. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String generateDeterministicLineId(String label, int sequence, String sourceText)` | Generates collision-free ID combining label, sequence ordinal, and SHA-256 text hash (`#0737`). | `label`: script label name<br>`sequence`: statement ordinal within label<br>`sourceText`: original line text | unique deterministic translation entry ID | – |
| `static List<TranslationEntry> mergeIdempotentEntries(Map<String, String> existingById, List<LocalizationAdvancedServices.TranslationKeyAndMacroServices.ExtractedSourceEntry> discoveredSources)` | Merges discovered project lines with existing translations idempotently without duplicating existing entries, preserving speaker/label translator context (`#0696`). | `existingById`: existing translations keyed by ID<br>`discoveredSources`: extracted source statements | merged ordered list of `TranslationEntry` | – |
| `static List<String> findObsoleteTranslationKeys(Set<String> existingIds, Set<String> activeIds)` | Identifies orphaned translation IDs whose source lines no longer exist (`#0712`). | `existingIds`: existing keys inside `tl/<lang>/`<br>`activeIds`: current active source keys | list of obsolete translation keys safe to archive/prune | – |
| `static String decodeTranslationBytesSafely(byte[] rawBytes)` | Decodes translation bytes gracefully: strips UTF-8 BOM if present, validates UTF-8 strictly, and falls back cleanly to Windows-1252 when a translator saved ANSI bytes (`#0745`). | `rawBytes`: file bytes | clean decoded UTF-8 string | – |
| `static String interpolateTemplate(String template, Map<String, Object> variables)` | Interpolates `[var]` placeholders regardless of target-language word ordering (`#0715`) and checks for undefined placeholder names (`#0741`). | `template`: localized template string<br>`variables`: state variable map | interpolated output string | – |
| `static List<String> findUndefinedPlaceholders(String translatedText, Set<String> validKeys)` | Lists placeholder variable names appearing in translated text that do not exist in `validKeys` (`#0741`). | `translatedText`: candidate translation text<br>`validKeys`: known state variable keys | list of undefined placeholder variable names | – |
| `static String applyPronounMacros(String text, String pronounProfile)` | Applies pronoun/honorific macro substitutions from `$pronoun` profile (`#0763`). | `text`: localized sentence containing `[subj]`, `[obj]`, `[poss]`<br>`pronounProfile`: `"he"`, `"she"`, or `"they"` | resolved text with grammatical pronouns | – |
| `static String resolveReadTrackingKey(String lineId, String activeLanguage, boolean sharedAcrossLanguages)` | Computes canonical seen-line tracking key respecting `PreferencesState` cross-language sharing (`#0760`). | `lineId`: stable dialogue line ID<br>`activeLanguage`: active language code<br>`sharedAcrossLanguages`: whether read history carries across languages | canonical persistent key | – |
| `static List<LocalizationAdvancedServices.TranslationKeyAndMacroServices.GlossaryViolation> auditGlossaryAndBrandNames(List<TranslationEntry> entries, Map<String, String> mandatoryTerms, Set<String> protectedBrandNames)` | Audits glossary term consistency (e.g. `Zauberspiegel -> Magic Mirror`) and brand name stopwords (`KAGAYAKI`, `Schneewittchen`, `Lena`) across translations (`#0727`, `#0758`). | `entries`: target language translation entries<br>`mandatoryTerms`: map of source term to required target translation<br>`protectedBrandNames`: brand names that must remain untranslated/unaltered | immutable list of `GlossaryViolation` warnings | – |

## `LocalizationAdvancedServices.TranslationKeyAndMacroServices.ExtractedSourceEntry`

```text
static final record LocalizationAdvancedServices.TranslationKeyAndMacroServices.ExtractedSourceEntry
```

Source entry used during idempotent translation export (`#0696`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | canonical entry ID |
| `sourceText` | `String` | original dialogue/UI text |
| `speakerId` | `String` | optional speaking character ID |
| `labelName` | `String` | enclosing script label name |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ExtractedSourceEntry(String id, String sourceText, String speakerId, String labelName)` | – | `id`<br>`sourceText`<br>`speakerId`<br>`labelName` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String sourceText()` | – | – | – | – |
| `String speakerId()` | – | – | – | – |
| `String labelName()` | – | – | – | – |

## `LocalizationAdvancedServices.TranslationKeyAndMacroServices.GlossaryViolation`

```text
static final record LocalizationAdvancedServices.TranslationKeyAndMacroServices.GlossaryViolation
```

Glossary consistency violation (`#0727`, `#0758`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `entryId` | `String` | failing translation entry ID |
| `term` | `String` | expected source term or protected brand stopword |
| `expectedTarget` | `String` | expected translated term |
| `message` | `String` | diagnostic LQA warning |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlossaryViolation(String entryId, String term, String expectedTarget, String message)` | – | `entryId`<br>`term`<br>`expectedTarget`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String entryId()` | – | – | – | – |
| `String term()` | – | – | – | – |
| `String expectedTarget()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `LocalizationAdvancedServices.TranslationKeyAndMacroServices.LocalizedMetadataRegistry`

```text
static final class LocalizationAdvancedServices.TranslationKeyAndMacroServices.LocalizedMetadataRegistry
```

Multi-language metadata lookup supporting character names (`#0708`), multi-line codex entries &amp; language-specific search tags (`#0704`, `#0710`, `#0750`), chapter titles in saves (`#0725`), and localized About/Credits formatting (`#0748`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LocalizedMetadataRegistry()` | Creates an empty `LocalizedMetadataRegistry`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void register(String language, String key, String text)` | Registers a localized metadata string (e.g. `char.snow`, `chapter.1`, `codex.mirror`). | `language`: language code<br>`key`: metadata key<br>`text`: localized text (supports multi-line paragraphs) | – | – |
| `void registerCodexTags(String language, String codexId, List<String> tags)` | Registers language-specific codex search tags / synonyms (`#0750`). | `language`: language code<br>`codexId`: codex entry ID<br>`tags`: synonym search tags | – | – |
| `String resolve(String language, String key, String defaultValue)` | Resolves localized character name, chapter title, or multi-line codex text with fallback (`#0704`, `#0708`, `#0725`). | `language`: active language<br>`key`: metadata key<br>`defaultValue`: fallback text | translated string or `defaultValue` | – |
| `List<String> searchCodexIds(String language, String query)` | Searches codex titles, descriptions, and per-language synonym tags (`#0710`, `#0750`). | `language`: active language<br>`query`: search query string | matching codex IDs | – |
| `String formatAboutScreenText(String language, String engineVersion)` | Builds localized About/Credits text always embedding engine version (`#0748`). | `language`: active language<br>`engineVersion`: engine version string | formatted localized About text | – |

## `LocalizationManager`

```text
class LocalizationManager
```

Manages live runtime language switching, AST-free `TranslationBlock` / `TranslationEntry` indexing and lookup, and `tl/<lang>/` localized asset resolution. Thread-safe for concurrent access across script execution, UI screen layout, and asset loading. Language switching notifies registered listeners immediately without requiring an engine restart.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LocalizationManager()` | Creates a `LocalizationManager` initialized to the KAGAYAKI default language (`"deutsch"`). | – | – |
| `LocalizationManager(String defaultLanguage)` | Creates a `LocalizationManager` with an explicit default language identifier. | `defaultLanguage`: initial default language identifier (defaults to `"deutsch"` if null or blank) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setLanguage(String language)` | Switches the active runtime language immediately and notifies registered listeners if the language changed. | `language`: target language identifier (must not be null or blank) | – | `NullPointerException`: if `language` is `null`<br>`IllegalArgumentException`: if `language` is blank |
| `String getCurrentLanguage()` | Returns the currently active language identifier. | – | current language identifier | – |
| `String getDefaultLanguage()` | Returns the configured project default language identifier. | – | default language identifier | – |
| `void addLanguageChangeListener(Consumer<String> listener)` | Registers a listener notified whenever `setLanguage(String)` switches to a new language. | `listener`: consumer receiving the newly active language identifier | – | `NullPointerException`: if `listener` is `null` |
| `void removeLanguageChangeListener(Consumer<String> listener)` | Unregisters a previously added language change listener. | `listener`: listener to remove | – | – |
| `void indexTranslationBlocks(String projectDefaultLanguage, Collection<LocalizationManager.TranslationBlock> blocks)` | Indexes all `TranslationBlock` entries by both `(language, id)` and `(language, sourceText)`. Replaces any previously indexed project translations while preserving manually registered translations via `registerTranslation(String, String, String)` or `registerTranslation(String, TranslationEntry)`. Empty translation values (such as unedited template stubs) are skipped so dialogue and UI fall back cleanly to their original text. | `projectDefaultLanguage`: optional project default language identifier (nullable/blank to keep current)<br>`blocks`: collection of `TranslationBlock` entries to index | – | `NullPointerException`: if `blocks` is `null` |
| `void indexTranslations(String projectDefaultLanguage, Map<String, List<TranslationEntry>> entriesByLanguage)` | Indexes translation entries grouped by language identifier. Groups entries per language by `TranslationEntry#id()` into `TranslationBlock` instances and delegates to `indexTranslationBlocks(String, Collection)`. | `projectDefaultLanguage`: optional project default language identifier (nullable/blank to keep current)<br>`entriesByLanguage`: mapping from language identifier to ordered `TranslationEntry` list | – | `NullPointerException`: if `entriesByLanguage` is `null` |
| `void registerTranslation(String language, String keyOrOriginal, String translatedText)` | Registers or overrides a single translation entry for the specified language. | `language`: target language identifier<br>`keyOrOriginal`: dialogue line ID, UI key, or original source text<br>`translatedText`: translated text (passing `null` or empty string removes the override) | – | `NullPointerException`: if `language` or `keyOrOriginal` is `null`<br>`IllegalArgumentException`: if `language` is blank |
| `void registerTranslation(String language, TranslationEntry entry)` | Registers or removes a manual translation override from an AST-free `TranslationEntry`. Registers under `TranslationEntry#id()` (when non-blank and not `"strings"`) and `TranslationEntry#sourceText()` (when non-null). Passing a `null` or empty `TranslationEntry#translatedText()` removes matching overrides without polluting `getAvailableLanguages()`. | `language`: target language identifier (must not be null or blank)<br>`entry`: translation entry describing key/source and target text (must not be null) | – | `NullPointerException`: if `language` or `entry` is `null`<br>`IllegalArgumentException`: if `language` is blank |
| `String translateDialogue(String lineId, String originalText)` | Translates a dialogue line for the active language. Performs a fast O(1) fallback to `originalText` when the default language is active and no override translations have been registered for it. Otherwise checks registered and project-indexed translations by trimmed `lineId` first, then by `originalText`. | `lineId`: canonical dialogue line identifier (nullable)<br>`originalText`: original script dialogue text | translated text for the active language, or `originalText` if unavailable | – |
| `String translateDialogueTo(String language, String lineId, String originalText)` | Translates a dialogue line for any language, independent of the active one (`#2080`). | `language`: target language<br>`lineId`: canonical dialogue line identifier (nullable)<br>`originalText`: original script dialogue text | translated text, or `originalText` if unavailable | – |
| `String translateUi(String key, String fallbackText)` | Translates a UI string or menu label for the active language. Checks registered and project-indexed translations by `key` first, then by `fallbackText`, before falling back to `fallbackText`. | `key`: UI translation key or source string (nullable)<br>`fallbackText`: default text returned when no translation is registered | translated UI text, or `fallbackText` | – |
| `String resolveLocalizedAsset(Path projectRoot, String assetPath)` | Resolves a localized asset path under `tl/<lang>/` if a matching file exists on disk, otherwise returning the original `assetPath`. For example, given `"assets/images/title.png"` and active language `"en"`, checks `tl/en/assets/images/title.png` and `tl/en/images/title.png` in order before falling back to `"assets/images/title.png"`. | `projectRoot`: project root directory containing `assets/` and optional `tl/`<br>`assetPath`: relative original asset path | resolved localized relative path if present, otherwise original `assetPath` | – |
| `Set<String> getAvailableLanguages()` | Returns an immutable ordered set of all available languages (default language plus any languages discovered in indexed `TranslationBlock`s or manual registrations). | – | immutable set of language identifiers | – |

## `LocalizationManager.TranslationBlock`

```text
static final record LocalizationManager.TranslationBlock
```

AST-free translation block grouping entries for a language and optional block identifier.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `language` | `String` | target language identifier (must not be `null`) |
| `id` | `String` | block identifier (e.g., dialogue block ID or `"strings"`, nullable) |
| `entries` | `List<TranslationEntry>` | ordered list of translation entries in this block |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TranslationBlock(String language, String id, List<TranslationEntry> entries)` | Validates non-null `language` and defensively copies `entries`. | `language`<br>`id`<br>`entries` | `NullPointerException`: if `language` is `null` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String language()` | – | – | – | – |
| `String id()` | – | – | – | – |
| `List<TranslationEntry> entries()` | – | – | – | – |

## `LwwElementSet`

```text
final class LwwElementSet<K, V>
```

Last-Writer-Wins-Element-Set für Multi-User-Co-Editing von `$`-Variablen (`#1221`). Jeder Eintrag trägt einen Zeitstempel aus Lamport-Zähler und Replik-Kennung; der größere Stempel gewinnt, Löschungen sind Grabsteine mit ebenfalls einem Stempel. Lokale Änderungen werden als Delta gesammelt und können an andere Repliken übertragen werden; das Einspielen ist idempotent und unabhängig von der Reihenfolge.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LwwElementSet(String replica)` | Erstellt ein leeres Set für eine Replik. | `replica`: eindeutige Replik-Kennung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void put(K key, V value)` | Setzt einen Wert lokal. | `key`: Schlüssel<br>`value`: Wert (nicht `null`) | – | – |
| `void remove(K key)` | Entfernt einen Schlüssel lokal (Grabstein). | `key`: Schlüssel | – | – |
| `Optional<V> get(K key)` | Liest den aktuellen Wert eines Schlüssels. | `key`: Schlüssel | Wert oder leer bei fehlendem Eintrag oder Grabstein | – |
| `List<LwwElementSet.Change<K, V>> drainChanges()` | Liefert alle lokal seit dem letzten Aufruf geschriebenen Änderungen und leert das Delta. | – | Änderungen in Schreibreihenfolge | – |
| `void apply(List<LwwElementSet.Change<K, V>> changes)` | Spielt Änderungen einer anderen Replik ein. Ein Eintrag wird nur überschrieben, wenn sein Stempel größer ist. | `changes`: Änderungen | – | – |
| `Map<K, V> view()` | Liefert alle sichtbaren Einträge (ohne Grabsteine). | – | unveränderliche Sicht auf Schlüssel und Werte | – |

## `LwwElementSet.Change`

```text
static final record LwwElementSet.Change<K, V>
```

Änderung eines Schlüssels für den Austausch zwischen Repliken.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `key` | `K` | Schlüssel |
| `entry` | `LwwElementSet.Entry<V>` | neuer Zustand |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Change(K key, LwwElementSet.Entry<V> entry)` | – | `key`<br>`entry` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `K key()` | – | – | – | – |
| `LwwElementSet.Entry<V> entry()` | – | – | – | – |

## `LwwElementSet.Entry`

```text
static final record LwwElementSet.Entry<V>
```

Zustand eines Schlüssels; `value` ist `null` bei einem Grabstein.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `value` | `V` | Wert oder `null` |
| `stamp` | `LwwElementSet.Stamp` | Zeitstempel der letzten Änderung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Entry(V value, LwwElementSet.Stamp stamp)` | – | `value`<br>`stamp` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `V value()` | – | – | – | – |
| `LwwElementSet.Stamp stamp()` | – | – | – | – |

## `LwwElementSet.Stamp`

```text
static final record LwwElementSet.Stamp implements Comparable<LwwElementSet.Stamp>
```

Zeitstempel eines Eintrags: Lamport-Zähler, bei Gleichstand Replik-Kennung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `counter` | `long` | Lamport-Zähler |
| `replica` | `String` | Replik-Kennung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Stamp(long counter, String replica)` | – | `counter`<br>`replica` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int compareTo(LwwElementSet.Stamp other)` | – | `other` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long counter()` | – | – | – | – |
| `String replica()` | – | – | – | – |

## `MergePolicy`

```text
@interface MergePolicy
```

Deklariert die Konfliktregel eines Zustandsfelds (`#2236`), Java-Gegenstück zur vJava-Zeile `@MergePolicy(SET_UNION) default entdeckte_cgs = ...`. Registrierung über `FieldMergePolicyRegistry#registerAnnotated(Class)`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `FieldMergePolicy value()` | Konfliktregel. | – | Regel | – |
| `String variable() default ""` | Variablenname; leer bedeutet Feldname. | – | Variablenname (mit oder ohne `$`) | – |

## `MerkleSyncClient`

```text
final class MerkleSyncClient
```

Inkrementelles Merkle-Sync-Protokoll für Save-Archive in Chunks von höchstens 64 KiB (`#2238`). Ein Save wird inhaltsdefiniert (Gear-Rolling-Hash, 16–64 KiB) in Chunks zerlegt; jeder Chunk ist per `BLAKE3` adressiert, die Merkle-Wurzel ist der Hash über alle Chunk-Hashes. Ein Upload läuft in vier Schritten: (1) Wurzelvergleich – identisch ⇒ nichts zu tun; (2) Aushandeln der fehlenden Chunk-Hashes; (3) Übertragung nur der fehlenden Chunks, wobei ein geänderter Chunk als Binär-Delta (Copy/Literal-Ops auf 32-Byte-Blockbasis) gegen einen Vorgänger-Chunk gesendet wird, den die Cloud nachweislich besitzt (Wurzel entspricht dem letzten eigenen Sync); (4) Commit des neuen Manifests. Die Cloud rekonstruiert jeden Delta-Chunk und prüft seinen Hash. Inhaltsdefinierte Schnitte sorgen dafür, dass Einfügungen nur benachbarte Chunks verändern.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MIN_CHUNK` | `int` | `16384` | Minimale Chunkgröße. |
| `MAX_CHUNK` | `int` | `65536` | Maximale Chunkgröße (Transfer-Einheit). |
| `DELTA_BLOCK` | `int` | `32` | Blockgröße der Delta-Kodierung. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MerkleSyncClient(MerkleSyncClient.CloudEndpoint cloud)` | Erzeugt einen Client. | `cloud`: Gegenstelle | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MerkleSyncClient.Manifest manifest(String saveName, byte[] data)` | Zerlegt Daten inhaltsdefiniert in Chunks von `MIN_CHUNK` bis `MAX_CHUNK` Byte. | `saveName`: Save-Name<br>`data`: Save-Bytes | Manifest | – |
| `MerkleSyncClient.UploadReport upload(String saveName, byte[] save)` | Lädt einen Save inkrementell hoch. | `saveName`: Save-Name<br>`save`: vollständige Save-Bytes | Upload-Statistik | – |
| `static byte[] encodeDelta(byte[] base, byte[] target)` | Kodiert `target` als Copy/Literal-Delta gegen `base`. | `base`: Basis-Bytes<br>`target`: Ziel-Bytes | Delta | – |
| `static byte[] applyDelta(byte[] base, byte[] delta)` | Wendet ein Delta auf eine Basis an. | `base`: Basis-Bytes<br>`delta`: Delta aus `encodeDelta` | rekonstruierte Ziel-Bytes | – |

## `MerkleSyncClient.ChunkRef`

```text
static final record MerkleSyncClient.ChunkRef
```

Referenz auf einen Chunk im Save.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `hash` | `ContentHash` | Inhaltsadresse |
| `offset` | `long` | Startposition |
| `length` | `int` | Länge in Byte |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ChunkRef(ContentHash hash, long offset, int length)` | – | `hash`<br>`offset`<br>`length` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `ContentHash hash()` | – | – | – | – |
| `long offset()` | – | – | – | – |
| `int length()` | – | – | – | – |

## `MerkleSyncClient.CloudEndpoint`

```text
static interface MerkleSyncClient.CloudEndpoint
```

Cloud-Gegenstelle des Protokolls.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Optional<ContentHash> root(String saveName)` | Aktuelle Wurzel eines Saves. | `saveName`: Save-Name | Wurzel, falls vorhanden | – |
| `Set<ContentHash> missing(List<ContentHash> hashes)` | Aushandlung: welche der Hashes fehlen in der Cloud. | `hashes`: angebotene Chunk-Hashes | fehlende Hashes | – |
| `void putChunk(ContentHash hash, byte[] data)` | Speichert einen vollständigen Chunk. | `hash`: Inhaltsadresse<br>`data`: Chunk-Bytes | – | – |
| `void putDelta(ContentHash hash, ContentHash base, byte[] delta)` | Speichert einen Chunk als Delta gegen einen vorhandenen Basis-Chunk. | `hash`: Inhaltsadresse des Ziel-Chunks<br>`base`: vorhandener Basis-Chunk<br>`delta`: Delta-Bytes (`encodeDelta`) | – | – |
| `void commit(MerkleSyncClient.Manifest manifest)` | Übernimmt ein Manifest, dessen Chunks vollständig vorliegen. | `manifest`: Manifest | – | – |

## `MerkleSyncClient.InMemoryCloud`

```text
static final class MerkleSyncClient.InMemoryCloud implements MerkleSyncClient.CloudEndpoint
```

In-Memory-Cloud (Referenz-Server und Testgegenstelle). Alle Methoden sind `synchronized`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InMemoryCloud()` | Erzeugt eine leere Cloud. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Optional<ContentHash> root(String saveName)` | – | `saveName` | – | – |
| `Set<ContentHash> missing(List<ContentHash> hashes)` | – | `hashes` | – | – |
| `void putChunk(ContentHash hash, byte[] data)` | – | `hash`<br>`data` | – | – |
| `void putDelta(ContentHash hash, ContentHash base, byte[] delta)` | – | `hash`<br>`base`<br>`delta` | – | – |
| `void commit(MerkleSyncClient.Manifest manifest)` | – | `manifest` | – | – |
| `byte[] download(String saveName)` | Setzt einen Save aus den gespeicherten Chunks zusammen. | `saveName`: Save-Name | Save-Bytes | – |
| `long receivedPayloadBytes()` | Summe aller empfangenen Nutzdaten. | – | Bytes | – |

## `MerkleSyncClient.Manifest`

```text
static final record MerkleSyncClient.Manifest
```

Chunk-Manifest eines Saves.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `saveName` | `String` | Save-Name |
| `root` | `ContentHash` | Merkle-Wurzel |
| `chunks` | `List<MerkleSyncClient.ChunkRef>` | Chunks in Reihenfolge |
| `totalBytes` | `long` | Gesamtgröße |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Manifest(String saveName, ContentHash root, List<MerkleSyncClient.ChunkRef> chunks, long totalBytes)` | Kopiert die Chunk-Liste. | `saveName`: Save-Name<br>`root`: Wurzel<br>`chunks`: Chunks<br>`totalBytes`: Größe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String saveName()` | – | – | – | – |
| `ContentHash root()` | – | – | – | – |
| `List<MerkleSyncClient.ChunkRef> chunks()` | – | – | – | – |
| `long totalBytes()` | – | – | – | – |

## `MerkleSyncClient.UploadReport`

```text
static final record MerkleSyncClient.UploadReport
```

Statistik eines Uploads.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `totalChunks` | `int` | Chunks des Saves |
| `uploadedChunks` | `int` | übertragene Chunks |
| `deltaChunks` | `int` | davon als Delta übertragen |
| `payloadBytes` | `long` | hochgeladene Nutzdaten (Chunk- und Delta-Bytes) |
| `protocolBytes` | `long` | Protokoll-Overhead (Hash-Aushandlung, Manifest) in beide Richtungen |
| `root` | `ContentHash` | neue Merkle-Wurzel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UploadReport(int totalChunks, int uploadedChunks, int deltaChunks, long payloadBytes, long protocolBytes, ContentHash root)` | – | `totalChunks`<br>`uploadedChunks`<br>`deltaChunks`<br>`payloadBytes`<br>`protocolBytes`<br>`root` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int totalChunks()` | – | – | – | – |
| `int uploadedChunks()` | – | – | – | – |
| `int deltaChunks()` | – | – | – | – |
| `long payloadBytes()` | – | – | – | – |
| `long protocolBytes()` | – | – | – | – |
| `ContentHash root()` | – | – | – | – |

## `MerkleTimelineDag`

```text
final class MerkleTimelineDag
```

Inhaltsadressierter Merkle-DAG für verzweigte Timeline-Save-Bäume (`#2224`). Jeder Story-Checkpoint ist ein unveränderlicher `TimelineNode`; Spielzustände werden als Payload unter ihrem `BLAKE3`-Hash genau einmal gespeichert. Konvergieren zwei Äste in einen identischen Zustand, teilen sich ihre Knoten automatisch denselben Payload. Zwei DAGs lassen sich per `importFrom(MerkleTimelineDag)` verlustfrei vereinigen (Grundlage des `ThreeWayMergeEngine`). Alle Methoden sind `synchronized`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MerkleTimelineDag()` | Erzeugt einen leeren DAG. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TimelineNode commit(byte[] payload, List<ContentHash> parents, TimelineNode.ChoiceEdge edge)` | Speichert einen Checkpoint mit beliebigem Payload. | `payload`: Zustands-Bytes (werden kopiert und dedupliziert)<br>`parents`: vorhandene Eltern-Knoten<br>`edge`: Choice-Kante | gespeicherter (oder bereits vorhandener, inhaltsgleicher) Knoten | – |
| `TimelineNode commitState(Map<String, ?> state, List<ContentHash> parents, TimelineNode.ChoiceEdge edge)` | Kodiert einen State deterministisch per `KStateV2Codec` und speichert ihn als Checkpoint. | `state`: Spielzustand<br>`parents`: vorhandene Eltern-Knoten<br>`edge`: Choice-Kante | gespeicherter Knoten | – |
| `Optional<TimelineNode> node(ContentHash id)` | Liefert einen Knoten. | `id`: Knoten-ID | Knoten, falls vorhanden | – |
| `Optional<byte[]> payload(ContentHash payloadHash)` | Liefert eine Kopie eines Payloads. | `payloadHash`: Payload-Hash | Payload-Bytes, falls vorhanden | – |
| `Map<String, Object> state(ContentHash nodeId)` | Dekodiert den Zustand eines Knotens (Payload muss im `KST2`-Format vorliegen). | `nodeId`: Knoten-ID | Zustand in sortierter Schlüsselreihenfolge | – |
| `int nodeCount()` | Anzahl gespeicherter Knoten. | – | Knotenzahl | – |
| `int payloadCount()` | Anzahl eindeutiger Payloads (nach Deduplizierung). | – | Payload-Zahl | – |
| `int generation(ContentHash nodeId)` | Generation eines Knotens (Wurzel = 0, sonst längster Pfad zur Wurzel). | `nodeId`: Knoten-ID | Generation | – |
| `Set<ContentHash> ancestors(ContentHash nodeId)` | Liefert alle Vorfahren inklusive des Knotens selbst. | `nodeId`: Knoten-ID | unveränderliche Vorfahrenmenge | – |
| `Optional<ContentHash> lowestCommonAncestor(ContentHash a, ContentHash b)` | Bestimmt den niedrigsten gemeinsamen Vorfahren (`LCA`) zweier Knoten. Bei mehreren besten gemeinsamen Vorfahren (Criss-Cross-Merges) gewinnt deterministisch die höchste Generation, danach der kleinste Hash. | `a`: erster Knoten<br>`b`: zweiter Knoten | LCA, falls die Knoten eine gemeinsame Historie haben | – |
| `int importFrom(MerkleTimelineDag other)` | Übernimmt alle Knoten und Payloads eines anderen DAGs (inhaltsadressierte Vereinigung). | `other`: Quell-DAG | Anzahl neu übernommener Knoten | – |
| `boolean verify()` | Prüft alle Payload- und Knoten-Hashes erneut. | – | `true`, wenn der DAG integer ist | – |
| `List<TimelineNode> nodesInTopologicalOrder()` | Liefert alle Knoten in Einfügereihenfolge; Eltern stehen stets vor ihren Kindern (topologisch sortiert). | – | unveränderliche Knotenliste | – |

## `Migrate`

```text
@interface Migrate
```

Markiert einen Migrations-Hook für ein versioniertes Struct/Enum (`#1039`), Gegenstück zu `@migrate(from=1, to=2)`. Die annotierte Methode hat die Signatur `Map<String, Object> name(Map<String, Object> fields)`: Sie erhält die Felder einer Instanz im Schema `from()` (veränderbare Kopie) und liefert die Felder im Schema `to()`. Registrierung über `StructSchemaRegistry#registerMigrations(Object)`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String type()` | Name des Structs/Enums. | – | Typname | – |
| `int from()` | Quellversion. | – | Version, aus der migriert wird | – |
| `int to()` | Zielversion. | – | Version, in die migriert wird (`> from`) | – |

## `ModuleStateScopes`

```text
final class ModuleStateScopes
```

Isolierte State-Namespaces pro Modul (`#1110`): globale Kampagnenvariablen liegen im Namespace `GLOBAL`, kapitel- oder minispielspezifischer Zustand in eigenen Namespaces. `resetScope(String)` löscht ausschließlich den genannten Namespace.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `GLOBAL` | `String` | `"main"` | Name des globalen Hauptstory-Namespace; er kann nicht zurückgesetzt werden. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ModuleStateScopes()` | Erstellt einen leeren Speicher ohne Namespaces. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void set(String scope, String key, Object value)` | Schreibt einen Wert in einen Namespace. | `scope`: Namespace-Name (`[a-z][a-z0-9_]*`)<br>`key`: Schlüssel<br>`value`: Wert (nicht `null`) | – | – |
| `Optional<Object> get(String scope, String key)` | Liest einen Wert aus einem Namespace. | `scope`: Namespace-Name<br>`key`: Schlüssel | Wert oder leer | – |
| `void remove(String scope, String key)` | Entfernt einen Schlüssel aus einem Namespace. | `scope`: Namespace-Name<br>`key`: Schlüssel | – | – |
| `void resetScope(String scope)` | Setzt einen Namespace zurück und entfernt alle seine Schlüssel. Andere Namespaces bleiben unverändert. | `scope`: Namespace-Name | – | `IllegalArgumentException`: wenn der Hauptstory-Namespace (`GLOBAL`) gemeint ist |
| `Set<String> keys(String scope)` | Liefert die Schlüssel eines Namespace, sortiert. | `scope`: Namespace-Name | Schlüsselmenge (leer, falls unbekannt) | – |
| `Set<String> scopes()` | Liefert alle Namespaces mit mindestens einem Schlüssel, sortiert. | – | Namespace-Namen | – |

## `MoveCommandLog`

```text
final class MoveCommandLog
```

Event-sourced Befehlslog für 2D-Bewegungen in Puzzles (`#1109`): pro Spielzug werden nur die tatsächlich geänderten Positionen als Delta gespeichert. `undo()` setzt die Deltas in umgekehrter Reihenfolge zurück.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MoveCommandLog(int[] xs, int[] ys)` | Erstellt den Log über einer Startbelegung; die Arrays werden übernommen. | `xs`: X-Positionen aller Entitäten<br>`ys`: Y-Positionen aller Entitäten | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void move(int entity, int dx, int dy)` | Verschiebt eine Entität um einen Schritt innerhalb des aktuellen Zugs. | `entity`: Index der Entität<br>`dx`: Verschiebung in X<br>`dy`: Verschiebung in Y | – | – |
| `void endTurn()` | Schließt den aktuellen Zug ab; leere Züge werden nicht gespeichert. | – | – | – |
| `boolean undo()` | Macht den letzten abgeschlossenen Zug rückgängig. | – | `true`, wenn ein Zug zurückgenommen wurde | – |
| `int turnCount()` | Liefert die Anzahl abgeschlossener, rücknehmbarer Züge. | – | Zuganzahl | – |
| `int x(int entity)` | Liefert die aktuelle X-Position einer Entität. | `entity`: Index der Entität | X-Position | – |
| `int y(int entity)` | Liefert die aktuelle Y-Position einer Entität. | `entity`: Index der Entität | Y-Position | – |

## `MoveCommandLog.Delta`

```text
static final record MoveCommandLog.Delta
```

Änderung der Position einer Entität in einem Zug.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `entity` | `int` | Index der Entität (Block oder Spieler) |
| `fromX` | `int` | X-Position vor dem Zug |
| `fromY` | `int` | Y-Position vor dem Zug |
| `toX` | `int` | X-Position nach dem Zug |
| `toY` | `int` | Y-Position nach dem Zug |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Delta(int entity, int fromX, int fromY, int toX, int toY)` | – | `entity`<br>`fromX`<br>`fromY`<br>`toX`<br>`toY` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int entity()` | – | – | – | – |
| `int fromX()` | – | – | – | – |
| `int fromY()` | – | – | – | – |
| `int toX()` | – | – | – | – |
| `int toY()` | – | – | – | – |

## `NavPath`

```text
final class NavPath
```

Geschlossener Wegpunktpfad eines NPC mit Bogenlängen-Parametrisierung (`#1108`). Die Position wird über die zurückgelegte Bogenlänge bestimmt, nicht über den Wegpunktindex, sodass der Fortschritt über Szenenwechsel hinweg eindeutig bleibt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NavPath(float[] xs, float[] ys)` | Erstellt einen geschlossenen Pfad aus mindestens zwei Wegpunkten. | `xs`: X-Koordinaten der Wegpunkte<br>`ys`: Y-Koordinaten der Wegpunkte (gleiche Länge wie `xs`) | `IllegalArgumentException`: bei weniger als zwei Punkten oder ungleichen Arrays |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double length()` | Liefert die Gesamtlänge des geschlossenen Pfads. | – | Länge in Pixeln | – |
| `float[] pointAt(double arcLength)` | Liefert die Position bei einer Bogenlänge; Werte außerhalb werden modulo der Pfadlänge abgebildet. | `arcLength`: zurückgelegte Bogenlänge | Position als `{x, y}` | – |

## `NetEntityRegistry`

```text
final class NetEntityRegistry
```

Netzwerk-Entitäts-Spawning und -IDs (`#5048`): Jede Autorität (Peer) vergibt netzwerkweit eindeutige 64-Bit-IDs (`peerId << 32 | laufende Nummer`), spawnt Entitäten mit einer Prefab-Referenz und einem initialen Zustand als Bytes und serialisiert Spawn und Despawn als Nachrichten. Empfänger wenden die Nachrichten mit `apply(byte[])` an und erhalten damit identische IDs, Prefabs und Zustände.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NetEntityRegistry(int peerId, Set<String> knownPrefabs)` | Erzeugt eine Registry. | `peerId`: eindeutige Peer-Kennung dieser Autorität (Teil jeder vergebenen ID)<br>`knownPrefabs`: zulässige Prefab-Referenzen (leer = keine Prüfung) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `NetEntityRegistry.NetEntity spawn(String prefab, byte[] initialState)` | Spawnt lokal eine Entität mit neuer eindeutiger ID. | `prefab`: Prefab-Referenz<br>`initialState`: initialer Zustand | die neue Entität | `IllegalArgumentException`: bei unbekanntem Prefab |
| `boolean despawn(long id)` | Entfernt eine Entität lokal. | `id`: ID | `true`, wenn sie existierte | – |
| `static byte[] encodeSpawn(NetEntityRegistry.NetEntity entity)` | Serialisiert die Spawn-Nachricht einer Entität. | `entity`: Entität | Nachricht | – |
| `static byte[] encodeDespawn(long id)` | Serialisiert die Despawn-Nachricht einer Entität. | `id`: ID | Nachricht | – |
| `void apply(byte[] message)` | Wendet eine empfangene Spawn- oder Despawn-Nachricht an. Ein wiederholter identischer Spawn ist idempotent. | `message`: Nachricht | – | `IllegalArgumentException`: bei unbekanntem Nachrichtentyp, Prefab oder widersprüchlicher ID |
| `List<byte[]> snapshotMessages()` | Spawn-Nachrichten aller lebenden Entitäten in ID-Reihenfolge (für späte Beitritte). | – | Nachrichten | – |
| `NetEntityRegistry.NetEntity get(long id)` | Eine Entität nachschlagen. | `id`: ID | Entität oder `null` | – |
| `Map<Long, NetEntityRegistry.NetEntity> entities()` | Alle lebenden Entitäten in aufsteigender ID-Reihenfolge. | – | Kopie als unveränderliche Map | – |
| `int size()` | Anzahl lebender Entitäten. | – | Anzahl | – |

## `NetEntityRegistry.NetEntity`

```text
static final record NetEntityRegistry.NetEntity
```

Eine synchronisierte Entität.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `long` | netzwerkweit eindeutige ID |
| `prefab` | `String` | Prefab-Referenz |
| `initialState` | `byte[]` | initialer Zustand (defensiv kopiert) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NetEntity(long id, String prefab, byte[] initialState)` | Kopiert den Zustand. | `id`: ID<br>`prefab`: Prefab<br>`initialState`: Zustand | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] initialState()` | Liefert eine Kopie des initialen Zustands. | – | Kopie des Zustands | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long id()` | – | – | – | – |
| `String prefab()` | – | – | – | – |

## `NpcNavProgress`

```text
final record NpcNavProgress
```

Persistierter Patrouillenfortschritt eines NPC (`#1108`): Wegpunktindex, Bogenlänge und verbleibende Pausenzeit.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `npcId` | `long` | stabile NPC-Kennung |
| `waypointIndex` | `int` | Index des zuletzt passierten Wegpunkts |
| `arcLength` | `double` | zurückgelegte Bogenlänge auf dem `NavPath` |
| `pauseRemaining` | `int` | verbleibende Pausenzeit in Ticks |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAGIC` | `int` | `1263423537` | Format-Magic des Binärformats (`"KNP1"`). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NpcNavProgress(long npcId, int waypointIndex, double arcLength, int pauseRemaining)` | – | `npcId`<br>`waypointIndex`<br>`arcLength`<br>`pauseRemaining` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] encodeAll(List<NpcNavProgress> progress)` | Kodiert eine Liste von Fortschritten. | `progress`: Fortschritte aller NPCs einer Szene | kodierte Bytes (Magic, Anzahl, je Eintrag fester Satz) | – |
| `static List<NpcNavProgress> decodeAll(byte[] data)` | Dekodiert eine mit `encodeAll(List)` erzeugte Liste. | `data`: kodierte Bytes | Fortschritte in gespeicherter Reihenfolge | `IllegalArgumentException`: bei falschem Magic |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long npcId()` | – | – | – | – |
| `int waypointIndex()` | – | – | – | – |
| `double arcLength()` | – | – | – | – |
| `int pauseRemaining()` | – | – | – | – |

## `ObjectiveTrigger`

```text
sealed interface ObjectiveTrigger
```

Reaktive Bindung eines Quest-Ziels an ein Eingangsereignis des `QuestEventBus` (`#4043`). Ein Trigger liefert je passendem Ereignis das Fortschritts-Inkrement (`0` = passt nicht). Dieselben Trigger dienen als Fehlschlag-Auslöser (`QuestDefinition.Objective#failTrigger()`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Class<? extends QuestEvent> eventType()` | Liefert den gebundenen Ereignistyp. | – | Ereignistyp | – |
| `int increment(QuestEvent event)` | Liefert das Inkrement für ein Ereignis. | `event`: Ereignis | Inkrement (`0`, wenn das Ereignis nicht passt) | – |

## `ObjectiveTrigger.DialogueFlagObjective`

```text
static final record ObjectiveTrigger.DialogueFlagObjective implements ObjectiveTrigger
```

Erfüllt, wenn ein Dialog-Flag auf `true` gesetzt wird.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `flag` | `String` | Flag-Name |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DialogueFlagObjective(String flag)` | Prüft die Komponenten. | `flag` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Class<? extends QuestEvent> eventType()` | – | – | – | – |
| `int increment(QuestEvent event)` | – | `event` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String flag()` | – | – | – | – |

## `ObjectiveTrigger.ItemObjective`

```text
static final record ObjectiveTrigger.ItemObjective implements ObjectiveTrigger
```

Zählt erhaltene Gegenstände.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `itemId` | `String` | Gegenstands-ID |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ItemObjective(String itemId)` | Prüft die Komponenten. | `itemId` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Class<? extends QuestEvent> eventType()` | – | – | – | – |
| `int increment(QuestEvent event)` | – | `event` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String itemId()` | – | – | – | – |

## `ObjectiveTrigger.KillObjective`

```text
static final record ObjectiveTrigger.KillObjective implements ObjectiveTrigger
```

Zählt besiegte Entitäten, deren Typ oder ID `target` entspricht.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `target` | `String` | Entitätstyp oder -ID |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `KillObjective(String target)` | Prüft die Komponenten. | `target` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Class<? extends QuestEvent> eventType()` | – | – | – | – |
| `int increment(QuestEvent event)` | – | `event` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String target()` | – | – | – | – |

## `ObjectiveTrigger.LocationObjective`

```text
static final record ObjectiveTrigger.LocationObjective implements ObjectiveTrigger
```

Erfüllt beim Betreten eines Ortes.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `locationId` | `String` | Orts-ID |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LocationObjective(String locationId)` | Prüft die Komponenten. | `locationId` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Class<? extends QuestEvent> eventType()` | – | – | – | – |
| `int increment(QuestEvent event)` | – | `event` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String locationId()` | – | – | – | – |

## `ObservableFilteredList`

```text
final class ObservableFilteredList<K, E> extends AbstractList<E>
```

Gefilterte und sortierte Sicht auf eine Liste (`#1860`). Eine Einzeländerung findet alte und neue Position per binärer Suche (`O(log n)` Vergleiche) statt neu zu sortieren. Elemente sind unveränderlich zu behandeln: Änderungen kommen als neue Instanz mit gleichem Schlüssel.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ObservableFilteredList(Function<? super E, ? extends K> key, Predicate<? super E> filter, Comparator<? super E> comparator)` | Erzeugt eine leere Sicht. | `key`: stabiler Schlüssel eines Elements<br>`filter`: Prädikat<br>`comparator`: Sortierung; Gleichstände behalten die Einfügereihenfolge | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addListener(ObservableFilteredList.Listener listener)` | Registriert einen Beobachter. | `listener`: Beobachter | – | – |
| `void upsert(E item)` | Fügt ein Element ein oder ersetzt das mit gleichem Schlüssel. | `item`: Element | – | – |
| `void removeKey(K itemKey)` | Entfernt ein Element. | `itemKey`: Schlüssel | – | – |
| `void sync(Collection<? extends E> source)` | Gleicht mit dem Stand der Quellliste ab; nur geänderte Elemente werden umsortiert. | `source`: Quellliste | – | – |
| `void sync(StateStore store, String path, Class<E> type)` | Gleicht mit einer Liste im `StateStore` ab; fehlt sie, wird die Sicht leer. | `store`: Variablen<br>`path`: Name der Listen-Variable<br>`type`: Elementtyp | – | – |
| `E get(int index)` | – | `index` | – | – |
| `int size()` | – | – | – | – |

## `ObservableFilteredList.Listener`

```text
static interface ObservableFilteredList.Listener
```

Beobachter einzelner Änderungen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void changed(int oldIndex, int newIndex)` | Ein Element hat die Sicht verlassen, betreten oder die Position gewechselt. | `oldIndex`: alte Position oder `-1`<br>`newIndex`: neue Position oder `-1` | – | – |

## `PersistentAccess`

```text
interface PersistentAccess
```

Contract for global cross-save persistent storage exposed as `persistent` inside `@->{ ... }<<` Java script blocks. Stores custom persistent variables, seen dialogue line hashes (for unread/read Skip), unlocked CG gallery entries, music tracks, reached story endings, and unlocked achievements.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void set(String key, Object value)` | Stores a global persistent variable. | `key`: property key<br>`value`: property value | – | – |
| `Object get(String key)` | Retrieves a global persistent variable or `null`. | `key`: property key | stored value or `null` | – |
| `Object getOrDefault(String key, Object defaultValue)` | Retrieves a global persistent variable or `defaultValue`. | `key`: property key<br>`defaultValue`: fallback value | stored or fallback value | – |
| `boolean has(String key)` | Returns whether `key` is defined in persistent storage. | `key`: property key | `true` if present | – |
| `void markLineRead(String lineId)` | Marks a dialogue line identifier as read across all save files. | `lineId`: canonical line identifier | – | – |
| `boolean isLineRead(String lineId)` | Returns whether a dialogue line identifier was previously read. | `lineId`: canonical line identifier | `true` if read | – |
| `void unlockCg(String cgId)` | Unlocks a CG gallery entry by ID. | `cgId`: CG identifier | – | – |
| `boolean isCgUnlocked(String cgId)` | Returns whether a CG gallery entry is unlocked. | `cgId`: CG identifier | `true` if unlocked | – |
| `void unlockTrack(String trackId)` | Unlocks a music room track by ID/path. | `trackId`: track identifier | – | – |
| `boolean isTrackUnlocked(String trackId)` | Returns whether a music room track is unlocked. | `trackId`: track identifier | `true` if unlocked | – |
| `void unlockEnding(String endingId)` | Records a reached story ending by ID. | `endingId`: ending identifier | – | – |
| `boolean isEndingUnlocked(String endingId)` | Returns whether a story ending has been reached. | `endingId`: ending identifier | `true` if reached | – |
| `void unlockAchievement(String achievementId)` | Unlocks an achievement by ID. | `achievementId`: achievement identifier | – | – |
| `boolean isAchievementUnlocked(String achievementId)` | Returns whether an achievement is unlocked. | `achievementId`: achievement identifier | `true` if unlocked | – |
| `Set<String> getUnlockedCgs()` | Returns an immutable view of unlocked CG IDs. | – | immutable view of unlocked CG IDs | – |
| `Set<String> getUnlockedTracks()` | Returns an immutable view of unlocked track IDs. | – | immutable view of unlocked track IDs | – |
| `Set<String> getUnlockedEndings()` | Returns an immutable view of unlocked ending IDs. | – | immutable view of unlocked ending IDs | – |
| `Set<String> getUnlockedAchievements()` | Returns an immutable view of unlocked achievement IDs. | – | immutable view of unlocked achievement IDs | – |

## `PersistentState`

```text
final class PersistentState implements PersistentAccess
```

Tier 3 cross-save persistent storage implementing `PersistentAccess` and backed by GZIP-compressed JSON at `saves/persistent.dat`. Persists global custom properties, read dialogue line IDs, unlocked CGs, music room tracks, reached endings, and unlocked achievements atomically across save slots and game sessions.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FILE_NAME` | `String` | `"persistent.dat"` | Standard persistent storage file name inside the saves directory. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PersistentState()` | Creates an empty `PersistentState`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PersistentState load(Path savesDir)` | Loads persistent data from `savesDir/persistent.dat`, returning a fresh instance if the file does not exist yet. | `savesDir`: saves directory path (must not be `null`) | loaded or fresh `PersistentState` | `IOException`: if the file exists but cannot be read, decompressed, or parsed |
| `static PersistentState load(Path savesDir, ClassLoader optionalUserClassLoader)` | Loads persistent data from `savesDir/persistent.dat` with an optional user classloader for custom serialized classes, returning a fresh instance if the file does not exist yet. | `savesDir`: saves directory path (must not be `null`)<br>`optionalUserClassLoader`: optional classloader for `__vjavaClass` objects (nullable) | loaded or fresh `PersistentState` | `IOException`: if the file exists but cannot be read, decompressed, or parsed |
| `void bindSavesDir(Path savesDir)` | Binds this `PersistentState` to `savesDir` so critical unlocks and flags flush immediately to disk without requiring an explicit save call. | `savesDir`: saves directory path (nullable to disable auto-flush) | – | – |
| `Path getBoundSavesDir()` | Returns the bound saves directory used for immediate unlock flushing, if any. | – | bound saves directory path, or `null` | – |
| `void save(Path savesDir)` | Atomically writes all persistent data as GZIP-compressed JSON to `savesDir/persistent.dat`. | `savesDir`: saves directory path (must not be `null`) | – | `IOException`: if creating directories or writing/moving the file fails |
| `void set(String key, Object value)` | – | `key`<br>`value` | – | – |
| `Object get(String key)` | – | `key` | – | – |
| `Object getOrDefault(String key, Object defaultValue)` | – | `key`<br>`defaultValue` | – | – |
| `boolean has(String key)` | – | `key` | – | – |
| `void markLineRead(String lineId)` | – | `lineId` | – | – |
| `boolean isLineRead(String lineId)` | – | `lineId` | – | – |
| `void unlockCg(String cgId)` | – | `cgId` | – | – |
| `boolean isCgUnlocked(String cgId)` | – | `cgId` | – | – |
| `void unlockTrack(String trackId)` | – | `trackId` | – | – |
| `boolean isTrackUnlocked(String trackId)` | – | `trackId` | – | – |
| `void unlockEnding(String endingId)` | – | `endingId` | – | – |
| `boolean isEndingUnlocked(String endingId)` | – | `endingId` | – | – |
| `void unlockAchievement(String achievementId)` | – | `achievementId` | – | – |
| `boolean isAchievementUnlocked(String achievementId)` | – | `achievementId` | – | – |
| `Set<String> getUnlockedCgs()` | – | – | – | – |
| `Set<String> getUnlockedTracks()` | – | – | – | – |
| `Set<String> getUnlockedEndings()` | – | – | – | – |
| `Set<String> getUnlockedAchievements()` | – | – | – | – |
| `Set<String> getReadLines()` | Returns an immutable view of all read dialogue line identifiers. | – | immutable view of all read dialogue line identifiers | – |
| `Map<String, Object> getDataSnapshot()` | Returns an immutable copy of all custom persistent key-value pairs. | – | immutable copy of all custom persistent key-value pairs | – |
| `void clear()` | Clears all stored persistent variables, read line records, and unlocks in memory. | – | – | – |

## `PersistentStateTrie`

```text
final class PersistentStateTrie
```

Persistenter, unveränderlicher State-Graph als 32-Wege-Hash-Array-Mapped-Trie (HAMT) mit Copy-on-Write und Structural-Sharing (`#2223`). Jeder innere Knoten trägt eine 32-Bit-Bitmap und ein dicht gepacktes Kind-Array (Popcount-Indizierung). Eine Mutation kopiert nur den Pfad von der Wurzel zum geänderten Blatt (≤ 7 Knoten); alle übrigen Knoten werden geteilt. `fork()` ist O(1) und kopiert nichts. Instanzen sind unveränderlich und damit thread-sicher. Schlüssel dürfen nicht `null` sein, Werte schon.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PersistentStateTrie empty()` | Leerer Trie. | – | leerer Trie | – |
| `static PersistentStateTrie of(Map<String, ?> values)` | Baut einen Trie aus einer Map. | `values`: Ausgangswerte | Trie mit allen Einträgen | – |
| `PersistentStateTrie put(String key, Object value)` | Liefert eine neue Version mit gesetztem Wert (Pfad-Kopie, Rest geteilt). | `key`: Schlüssel<br>`value`: Wert (darf `null` sein) | neue Version, oder `this`, falls der Wert bereits identisch gesetzt ist | – |
| `PersistentStateTrie remove(String key)` | Liefert eine neue Version ohne den Schlüssel. | `key`: Schlüssel | neue Version, oder `this`, falls der Schlüssel fehlt | – |
| `Object get(String key)` | Liest einen Wert. | `key`: Schlüssel | Wert oder `null` | – |
| `boolean containsKey(String key)` | Prüft, ob ein Schlüssel vorhanden ist. | `key`: Schlüssel | `true`, falls vorhanden | – |
| `int size()` | Anzahl der Einträge. | – | Eintragszahl | – |
| `PersistentStateTrie fork()` | O(1)-Snapshot-Fork: eine neue Handle-Instanz, die dieselbe Wurzel teilt (keine Tiefenkopie). | – | Fork mit identischer Wurzel | – |
| `boolean sharesRootWith(PersistentStateTrie other)` | Prüft, ob zwei Versionen exakt dieselbe Wurzel teilen. | `other`: andere Version | `true` bei identischer Wurzel | – |
| `void forEach(BiConsumer<String, Object> action)` | Iteriert alle Einträge (Reihenfolge durch die Hash-Struktur bestimmt, aber deterministisch). | `action`: Callback | – | – |
| `int nodeCount()` | Anzahl aller Knoten (innere Knoten und Blätter) dieser Version. | – | Knotenzahl | – |
| `static double sharedNodeRatio(PersistentStateTrie previous, PersistentStateTrie next)` | Anteil der Knoten von `next`, die identisch (per Referenz) aus `previous` übernommen wurden. | `previous`: ältere Version<br>`next`: neuere Version | geteilter Anteil in `[0, 1]` | – |

## `PredictionReconciler`

```text
final class PredictionReconciler<S, I>
```

Client-seitige Vorhersage mit Server-Reconciliation (`#5037`): Der Client simuliert eigene Eingaben sofort (`predict`), puffert sie mit fortlaufender Sequenznummer und spielt nach einer Server-Korrektur (`reconcile`) alle noch unbestätigten Eingaben auf dem autoritativen Zustand neu ab. Der `Simulator` muss deterministisch und derselbe wie auf dem Server sein; die Korrektur ist der mit `distance` gemessene Abstand zwischen dem bisher angezeigten und dem neu berechneten Zustand. Nicht thread-sicher (gehört dem Simulations-Thread).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PredictionReconciler(S initial, PredictionReconciler.Simulator<S, I> simulator, ToDoubleBiFunction<S, S> distance)` | Erzeugt den Reconciler. | `initial`: Anfangszustand<br>`simulator`: deterministischer Simulationsschritt<br>`distance`: Abstandsmaß zwischen zwei Zuständen (z. B. Meter) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int predict(I input)` | Wendet eine Eingabe sofort lokal an und puffert sie bis zur Bestätigung. | `input`: Eingabe | Sequenznummer (ab 1), die zusammen mit der Eingabe an den Server gesendet wird | – |
| `double reconcile(int acknowledgedSequence, S authoritative)` | Verarbeitet einen autoritativen Zustand: Bestätigte Eingaben werden verworfen, die unbestätigten auf dem Serverzustand neu abgespielt. | `acknowledgedSequence`: höchste vom Server verarbeitete Sequenznummer<br>`authoritative`: Serverzustand nach dieser Eingabe | Korrekturdistanz zwischen bisherigem und neuem vorhergesagtem Zustand (0 = keine Abweichung) | – |
| `S state()` | Aktuell angezeigter (vorhergesagter) Zustand. | – | vorhergesagter Zustand | – |
| `int pendingInputs()` | Anzahl der noch unbestätigten Eingaben. | – | Länge des Eingabepuffers | – |
| `double maxCorrection()` | Größte bisher aufgetretene Korrektur. | – | maximale Korrekturdistanz | – |
| `long replayedInputs()` | Gesamtzahl der bei Korrekturen neu abgespielten Eingaben. | – | Anzahl Wiederholungen | – |

## `PredictionReconciler.Simulator`

```text
static interface PredictionReconciler.Simulator<S, I>
```

Ein deterministischer Simulationsschritt (feste Schrittweite).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `S step(S state, I input)` | Berechnet den Folgezustand. | `state`: Zustand vor dem Schritt<br>`input`: Eingabe dieses Schritts | Zustand nach dem Schritt | – |

## `PreferencesState`

```text
final class PreferencesState
```

Tier 4 cross-save user preferences persisted as human-readable JSON in `saves/preferences.json`. Stores audio channel volumes, typewriter and auto-forward timing, skip behavior, display/render mode, language, dialogue presentation mode, and accessibility options.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FILE_NAME` | `String` | `"preferences.json"` | Standard preferences file name inside the saves directory. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PreferencesState()` | Creates a `PreferencesState` initialized with engine defaults. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PreferencesState load(Path savesDir)` | Loads user preferences from `savesDir/preferences.json`, returning a fresh instance with default values if the file does not exist yet. | `savesDir`: saves directory path (must not be `null`) | loaded and normalized `PreferencesState` | `IOException`: if the file exists but cannot be read or parsed |
| `void save(Path savesDir)` | Saves user preferences atomically (temp write + move) to `savesDir/preferences.json`. | `savesDir`: saves directory path (must not be `null`) | – | `IOException`: if creating directories or writing the file fails |
| `void normalizeDefaults()` | Normalizes out-of-range or missing configuration fields to safe defaults. | – | – | – |
| `void resetToDefaults()` | Resets all user preferences back to clean engine factory defaults (`#0552`). | – | – | – |
| `void resetToDefaults(Path savesDir)` | Resets all user preferences to defaults and atomically persists them to `savesDir`. | `savesDir`: saves directory where `preferences.json` is written | – | `IOException`: if writing the reset file fails |
| `float getMasterVolume()` | Returns the master volume. | – | master volume in `[0, 1]` | – |
| `void setMasterVolume(float masterVolume)` | Sets the master volume. | `masterVolume`: master volume in `[0, 1]` | – | – |
| `float getMusicVolume()` | Returns the music volume. | – | music volume in `[0, 1]` | – |
| `void setMusicVolume(float musicVolume)` | Sets the music volume. | `musicVolume`: music volume in `[0, 1]` | – | – |
| `float getSoundVolume()` | Returns the sound effect volume. | – | sound effect volume in `[0, 1]` | – |
| `void setSoundVolume(float soundVolume)` | Sets the sound effect volume. | `soundVolume`: sound effect volume in `[0, 1]` | – | – |
| `float getVoiceVolume()` | Returns the voice volume. | – | voice volume in `[0, 1]` | – |
| `void setVoiceVolume(float voiceVolume)` | Sets the voice volume. | `voiceVolume`: voice volume in `[0, 1]` | – | – |
| `float getAmbientVolume()` | Returns the ambient audio volume. | – | ambient audio volume in `[0, 1]` | – |
| `void setAmbientVolume(float ambientVolume)` | Sets the ambient audio volume. | `ambientVolume`: ambient audio volume in `[0, 1]` | – | – |
| `float getTextSpeedCps()` | Returns the typewriter text speed. | – | typewriter speed in characters per second (`0` for instant) | – |
| `void setTextSpeedCps(float textSpeedCps)` | Sets the typewriter text speed. | `textSpeedCps`: typewriter speed in characters per second | – | – |
| `float getAutoForwardDelaySeconds()` | Returns the auto-forward delay in seconds. | – | auto-forward delay in seconds | – |
| `void setAutoForwardDelaySeconds(float autoForwardDelaySeconds)` | Sets the auto-forward delay in seconds. | `autoForwardDelaySeconds`: auto-forward delay in seconds | – | – |
| `boolean isSkipUnread()` | Returns whether unread lines may be skipped. | – | whether unread lines may be skipped | – |
| `void setSkipUnread(boolean skipUnread)` | Sets whether unread lines may be skipped. | `skipUnread`: whether unread lines may be skipped | – | – |
| `boolean isSkipAfterChoices()` | Returns whether skip continues after menu choices. | – | whether skip continues automatically after player menu choices | – |
| `void setSkipAfterChoices(boolean skipAfterChoices)` | Sets whether skip continues after menu choices. | `skipAfterChoices`: whether skip continues after choices | – | – |
| `boolean isFullscreen()` | Returns whether fullscreen display is enabled. | – | whether fullscreen display is enabled | – |
| `void setFullscreen(boolean fullscreen)` | Sets whether fullscreen display is enabled. | `fullscreen`: fullscreen display flag | – | – |
| `String getRenderMode()` | Returns the render backend mode. | – | render backend mode (`"2D"` or `"3D"`) | – |
| `void setRenderMode(String renderMode)` | Sets the render backend mode. | `renderMode`: render backend mode (`"2D"` or `"3D"`) | – | – |
| `String getLanguage()` | Returns the active translation language identifier. | – | active translation language identifier | – |
| `void setLanguage(String language)` | Sets the active translation language identifier. | `language`: translation language identifier | – | – |
| `String getDialogueMode()` | Returns the preferred dialogue presentation mode. | – | preferred dialogue presentation mode (`"ADV"`, `"NVL"`, `"BUBBLE"`) | – |
| `void setDialogueMode(String dialogueMode)` | Sets the preferred dialogue presentation mode. | `dialogueMode`: preferred dialogue presentation mode | – | – |
| `boolean isSelfVoicing()` | Returns whether self-voicing TTS mode is enabled. | – | whether TTS / self-voicing accessibility mode is enabled | – |
| `void setSelfVoicing(boolean selfVoicing)` | Sets whether self-voicing TTS mode is enabled. | `selfVoicing`: self-voicing accessibility flag | – | – |
| `String getColorVision()` | Farbfehlsichtigkeit für die Korrektur (`#1834`). | – | `none`, `protanopia`, `deuteranopia` oder `tritanopia` | – |
| `void setColorVision(String value)` | Setzt die Farbfehlsichtigkeit; Unbekanntes wird zu `none`. | `value`: Wert | – | – |
| `boolean isHighContrastDyslexiaFont()` | Returns whether high-contrast and dyslexia-friendly font mode is enabled. | – | whether high-contrast &amp; dyslexia-friendly font mode is enabled | – |
| `void setHighContrastDyslexiaFont(boolean highContrastDyslexiaFont)` | Sets whether high-contrast and dyslexia-friendly font mode is enabled. | `highContrastDyslexiaFont`: dyslexia/high-contrast accessibility flag | – | – |
| `float getUiTextScale()` | Returns the UI accessibility text scale multiplier. | – | UI accessibility text scale multiplier | – |
| `void setUiTextScale(float uiTextScale)` | Sets the UI accessibility text scale multiplier. | `uiTextScale`: UI accessibility text scale multiplier (`> 0`) | – | – |
| `float getGamepadDeadzone()` | Returns the configured analog gamepad deadzone threshold. | – | deadzone threshold in `[0.0, 0.95]` | – |
| `void setGamepadDeadzone(float gamepadDeadzone)` | Sets the analog gamepad deadzone threshold. | `gamepadDeadzone`: deadzone threshold in `[0.0, 0.95]` | – | – |
| `float getTextboxOpacity()` | Returns dialogue textbox background opacity in `[0.0, 1.0]`. | – | textbox opacity | – |
| `void setTextboxOpacity(float textboxOpacity)` | Sets dialogue textbox background opacity in `[0.0, 1.0]`. | `textboxOpacity`: opacity in `[0.0, 1.0]` | – | – |
| `int getDoubleClickMs()` | Liefert: Doppelklick-Fenster in ms (150 bis 800, 0 = Standard, #1996). | – | Wert | – |
| `void setDoubleClickMs(int value)` | Setzt: Doppelklick-Fenster in ms (150 bis 800, 0 = Standard, #1996). | `value`: Wert | – | – |
| `int getKeyRepeatDelayMs()` | Liefert: Verzögerung der Tastenwiederholung in ms (0 = System, #1996). | – | Wert | – |
| `void setKeyRepeatDelayMs(int value)` | Setzt: Verzögerung der Tastenwiederholung in ms (0 = System, #1996). | `value`: Wert | – | – |
| `int getKeyRepeatRate()` | Liefert: Tastenwiederholungen je Sekunde (0 = System, #1996). | – | Wert | – |
| `void setKeyRepeatRate(int value)` | Setzt: Tastenwiederholungen je Sekunde (0 = System, #1996). | `value`: Wert | – | – |
| `int getLongPressMs()` | Liefert: Long-Press-Dauer in ms (0 = Standard, #1996). | – | Wert | – |
| `void setLongPressMs(int value)` | Setzt: Long-Press-Dauer in ms (0 = Standard, #1996). | `value`: Wert | – | – |
| `boolean isStaticStatusVignette()` | Liefert: Status-Randfärbung steht still statt zu pulsieren (#1995). | – | Wert | – |
| `void setStaticStatusVignette(boolean value)` | Setzt: Status-Randfärbung steht still statt zu pulsieren (#1995). | `value`: Wert | – | – |
| `boolean isPauseOnFocusLoss()` | Liefert: Spiel hält bei Fokusverlust an (#2000). | – | Wert | – |
| `void setPauseOnFocusLoss(boolean value)` | Setzt: Spiel hält bei Fokusverlust an (#2000). | `value`: Wert | – | – |
| `boolean isResumeOnClick()` | Liefert: nach Fokusverlust erst auf Klick fortsetzen (#2000). | – | Wert | – |
| `void setResumeOnClick(boolean value)` | Setzt: nach Fokusverlust erst auf Klick fortsetzen (#2000). | `value`: Wert | – | – |
| `boolean isReduceMotion()` | Returns whether reduced-motion accessibility mode is enabled. | – | `true` when reduced motion is active | – |
| `void setReduceMotion(boolean reduceMotion)` | Sets reduced-motion accessibility mode. | `reduceMotion`: `true` to suppress flashes/shakes and snap UI hovers | – | – |
| `int getSafezoneMarginPx()` | Returns edge HUD safezone margin in pixels `[0..64]`. | – | safezone margin in pixels | – |
| `void setSafezoneMarginPx(int safezoneMarginPx)` | Sets edge HUD safezone margin in pixels clamped to `[0..64]`. | `safezoneMarginPx`: safezone margin in pixels | – | – |
| `String getAccessibilityCursorStyle()` | Returns accessibility cursor style (`DEFAULT`, `LARGE_YELLOW`, `INVERTED`). | – | cursor style identifier | – |
| `void setAccessibilityCursorStyle(String accessibilityCursorStyle)` | Sets accessibility cursor style (`DEFAULT`, `LARGE_YELLOW`, `INVERTED`). | `accessibilityCursorStyle`: cursor style identifier | – | – |
| `String getTextBackdropMode()` | Returns dialogue text backdrop mode (`BOX`, `DARK_STRIP`, `NONE`). | – | text backdrop mode | – |
| `void setTextBackdropMode(String textBackdropMode)` | Sets dialogue text backdrop mode (`BOX`, `DARK_STRIP`, `NONE`). | `textBackdropMode`: backdrop mode name | – | – |
| `boolean isSafeLetterboxUltrawide()` | Returns whether ultrawide safe-letterbox expansion is enabled. | – | `true` when 21:9 expansion is permitted | – |
| `void setSafeLetterboxUltrawide(boolean safeLetterboxUltrawide)` | Sets ultrawide safe-letterbox expansion toggle. | `safeLetterboxUltrawide`: expansion flag | – | – |
| `boolean isChoiceNumberHotkeysEnabled()` | Returns whether 1..9 numeric hotkeys are enabled in choice menus. | – | `true` when numeric choice hotkeys are enabled | – |
| `void setChoiceNumberHotkeysEnabled(boolean choiceNumberHotkeysEnabled)` | Sets whether 1..9 numeric hotkeys are enabled in choice menus. | `choiceNumberHotkeysEnabled`: numeric hotkeys toggle | – | – |
| `static float toPerceptualGain(float linear)` | Converts a normalized linear volume slider value `[0, 1]` to a perceptual gain curve (`v^2`) for smooth low-volume control (`#0442`). | `linear`: linear slider value in `[0, 1]` | perceptual gain multiplier in `[0, 1]` | – |
| `float getUiVolume()` | Returns UI sound effect volume in `[0, 1]`. | – | UI SFX volume | – |
| `void setUiVolume(float uiVolume)` | Sets UI sound effect volume in `[0, 1]`. | `uiVolume`: UI SFX volume | – | – |
| `boolean isMuteOnFocusLoss()` | Returns whether audio mutes smoothly when the window loses focus. | – | `true` if focus-loss mute is enabled | – |
| `void setMuteOnFocusLoss(boolean muteOnFocusLoss)` | Enables or disables smooth muting when the window loses focus. | `muteOnFocusLoss`: focus-loss mute flag | – | – |
| `boolean isStopVoiceOnAdvance()` | Returns whether active voice clips stop when advancing dialogue. | – | `true` to interrupt active voice on advance | – |
| `void setStopVoiceOnAdvance(boolean stopVoiceOnAdvance)` | Configures whether active voice clips stop when advancing dialogue. | `stopVoiceOnAdvance`: interrupt flag | – | – |
| `boolean isMonoAudio()` | Returns whether stereo audio is folded down to mono for accessibility. | – | `true` when mono downmix is active | – |
| `void setMonoAudio(boolean monoAudio)` | Enables or disables accessibility mono audio downmix. | `monoAudio`: mono downmix flag | – | – |
| `boolean isAccessibilityAudioCues()` | Returns whether accessibility screen-reader navigation sound cues are enabled. | – | `true` when accessibility audio cues are enabled | – |
| `void setAccessibilityAudioCues(boolean accessibilityAudioCues)` | Enables or disables accessibility screen-reader navigation sound cues. | `accessibilityAudioCues`: accessibility audio cue flag | – | – |
| `boolean isAutosaveOnQuit()` | Returns whether automatic saving on quit / close is enabled (`#0526`). | – | `true` if autosave-on-quit is enabled | – |
| `void setAutosaveOnQuit(boolean autosaveOnQuit)` | Enables or disables automatic saving on normal game exit. | `autosaveOnQuit`: autosave-on-quit toggle | – | – |
| `double getAutoReadVoiceWaitSeconds()` | Returns extra auto-read wait time in seconds after a voice clip finishes (`#0553`). | – | post-voice wait seconds in `[0, 10]` | – |
| `void setAutoReadVoiceWaitSeconds(double autoReadVoiceWaitSeconds)` | Sets extra auto-read wait time in seconds after a voice clip finishes. | `autoReadVoiceWaitSeconds`: wait duration clamped to `[0, 10]` | – | – |
| `String getSaveSlotSortMode()` | Returns save-slot sorting mode (`"LAST_SAVED"` or `"SLOT_NUMBER"`) (`#0580`). | – | save-slot sort mode | – |
| `void setSaveSlotSortMode(String saveSlotSortMode)` | Sets save-slot sorting mode (`"LAST_SAVED"` or `"SLOT_NUMBER"`). | `saveSlotSortMode`: sort mode identifier | – | – |
| `boolean isInvertCameraY()` | Returns whether camera Y axis is inverted for 3D / pan controls (`#0622`). | – | `true` if Y axis is inverted | – |
| `void setInvertCameraY(boolean invertCameraY)` | Sets whether camera Y axis is inverted for 3D / pan controls. | `invertCameraY`: invert Y flag | – | – |
| `float getCameraSensitivity()` | Returns camera mouse/stick sensitivity multiplier in `[0.2, 3.0]` (`#0623`). | – | sensitivity multiplier | – |
| `void setCameraSensitivity(float cameraSensitivity)` | Sets camera mouse/stick sensitivity multiplier clamped to `[0.2, 3.0]`. | `cameraSensitivity`: sensitivity multiplier | – | – |
| `boolean isScrollWheelRollbackEnabled()` | Returns whether scroll-wheel up triggers rollback (`#0602`). | – | `true` when mouse wheel rollback is enabled | – |
| `void setScrollWheelRollbackEnabled(boolean scrollWheelRollbackEnabled)` | Enables or disables scroll-wheel rollback/roll-forward. | `scrollWheelRollbackEnabled`: toggle flag | – | – |
| `String getRightClickBehavior()` | Returns right-click behavior (`"MENU"` or `"ROLLBACK"`) (`#0638`). | – | right-click mode | – |
| `void setRightClickBehavior(String rightClickBehavior)` | Sets right-click behavior (`"MENU"` or `"ROLLBACK"`). | `rightClickBehavior`: mode string | – | – |
| `boolean isTouchControlsEnabled()` | Returns whether optional on-screen touch controls overlay is enabled (`#0607`). | – | `true` if enabled | – |
| `void setTouchControlsEnabled(boolean touchControlsEnabled)` | Enables or disables optional on-screen touch controls overlay. | `touchControlsEnabled`: touch controls flag | – | – |
| `boolean isSimplifyHoldInputs()` | Returns whether mash inputs are replaced with accessibility hold actions (`#0609`). | – | `true` if simplified hold mode is enabled | – |
| `void setSimplifyHoldInputs(boolean simplifyHoldInputs)` | Enables or disables simplified accessibility hold mode for timed mash prompts. | `simplifyHoldInputs`: hold accessibility flag | – | – |
| `boolean isToggleSkipSprintMode()` | Returns whether skip/sprint uses toggle mode instead of holding keys (`#0627`). | – | `true` for toggle mode | – |
| `void setToggleSkipSprintMode(boolean toggleSkipSprintMode)` | Sets toggle vs hold mode for skip and sprint inputs. | `toggleSkipSprintMode`: toggle flag | – | – |
| `boolean isHideCursorOnGamepad()` | Returns whether the cursor hides automatically when using gamepad navigation (`#0614`). | – | `true` to hide cursor on gamepad inactivity | – |
| `void setHideCursorOnGamepad(boolean hideCursorOnGamepad)` | Enables or disables cursor hiding after mouse inactivity on gamepad input. | `hideCursorOnGamepad`: hide flag | – | – |
| `int getMinClickIntervalMs()` | Returns mouse switch debounce interval in milliseconds `[0, 80]` (`#0628`). | – | minimum interval between clicks in milliseconds | – |
| `void setMinClickIntervalMs(int minClickIntervalMs)` | Sets mouse switch debounce interval clamped to `[0, 80]` ms. | `minClickIntervalMs`: minimum click interval ms | – | – |
| `boolean isDisableBackspaceTrigger()` | Returns whether Backspace rollback trigger is disabled to prevent accidental triggers (`#0676`). | – | `true` if Backspace trigger is disabled | – |
| `void setDisableBackspaceTrigger(boolean disableBackspaceTrigger)` | Enables or disables disabling Backspace rollback trigger. | `disableBackspaceTrigger`: disable flag | – | – |
| `float getLineSpacing()` | Returns typography line-height multiplier in `[1.0, 2.2]` (`#0693`). | – | line spacing factor | – |
| `void setLineSpacing(float lineSpacing)` | Sets typography line-height multiplier clamped to `[1.0, 2.2]`. | `lineSpacing`: line spacing factor | – | – |
| `float getLetterSpacing()` | Returns extra per-character horizontal tracking in pixels `[0.0, 8.0]` (`#0693`). | – | letter spacing in px | – |
| `void setLetterSpacing(float letterSpacing)` | Sets extra per-character horizontal tracking clamped to `[0.0, 8.0]` pixels. | `letterSpacing`: letter spacing in px | – | – |
| `boolean isTextCharFadeInEnabled()` | Returns whether smooth 80 ms per-character typewriter fade-in is enabled (`#0744`). | – | `true` if character fade-in is enabled | – |
| `void setTextCharFadeInEnabled(boolean textCharFadeInEnabled)` | Enables or disables smooth per-character typewriter fade-in. | `textCharFadeInEnabled`: fade-in toggle | – | – |
| `boolean isSharedReadLinesAcrossLanguages()` | Returns whether seen dialogue line history is shared across language switches (`#0760`). | – | `true` when shared via stable `lineId` | – |
| `void setSharedReadLinesAcrossLanguages(boolean sharedReadLinesAcrossLanguages)` | Sets whether seen dialogue history is shared across languages or separated per language. | `sharedReadLinesAcrossLanguages`: share toggle | – | – |
| `float getDisplayGamma()` | Returns calibrated display gamma in `[0.5, 2.2]` (`#1007`). | – | calibrated display gamma | – |
| `void setDisplayGamma(float displayGamma)` | Sets calibrated display gamma clamped to `[0.5, 2.2]` (`#1007`). | `displayGamma`: display gamma value | – | – |
| `boolean equals(Object obj)` | – | `obj` | – | – |
| `int hashCode()` | – | – | – | – |
| `boolean isChoiceStatHints()` | Stat-Hinweise an Entscheidungen (#1900). | – | `true`, wenn aktiv | – |
| `void setChoiceStatHints(boolean choiceStatHints)` | Schaltet: Stat-Hinweise an Entscheidungen (#1900). | `choiceStatHints`: aktiv | – | – |
| `double getSwitchScanSeconds()` | Taktintervall der Ein-Tasten-Bedienung (`#1881`). | – | Sekunden; `0` = ausgeschaltet | – |
| `void setSwitchScanSeconds(double seconds)` | Schaltet die Ein-Tasten-Bedienung (`#1881`). | `seconds`: Taktintervall, höchstens `10`; `0` oder ungültig schaltet aus | – | – |
| `boolean isFlashProtection()` | Blitzschutz (`#1882`): dämpft schnelle Helligkeitswechsel in Bühne und Oberfläche. | – | `true`, wenn aktiv (Voreinstellung) | – |
| `void setFlashProtection(boolean flashProtection)` | Schaltet den Blitzschutz (`#1882`). | `flashProtection`: aktiv | – | – |
| `float getUiScale()` | UI-Skalierung des Layouts (`#1960`). | – | Faktor von 0,75 bis 1,75 | – |
| `void setUiScale(float uiScale)` | Setzt die UI-Skalierung (`#1960`). | `uiScale`: Faktor, wird auf 0,75 bis 1,75 geklemmt | – | – |
| `double getDwellClickSeconds()` | Verweildauer des Verweil-Klicks (`#1954`). | – | Sekunden, `0` bedeutet aus | – |
| `void setDwellClickSeconds(double seconds)` | Setzt die Verweildauer (`#1954`). | `seconds`: Sekunden von 0,3 bis 2,0; `0` schaltet ab | – | – |
| `boolean isWireframeSkin()` | Kontur-Skin ohne Texturen (`#1956`). | – | `true`, wenn aktiv | – |
| `void setWireframeSkin(boolean wireframeSkin)` | Schaltet den Kontur-Skin (`#1956`). | `wireframeSkin`: aktiv | – | – |
| `String getDeviceProfile()` | Gerätevoreinstellung für Ränder und Skalierung (`#1958`). | – | Profilname, `auto` erkennt nach Auflösung | – |
| `void setDeviceProfile(String deviceProfile)` | Wählt die Gerätevoreinstellung (`#1958`). | `deviceProfile`: Profilname | – | – |
| `boolean isMotionStageShake()` | Bühnen-Erschütterung (#1911). | – | `true`, wenn aktiv | – |
| `void setMotionStageShake(boolean motionStageShake)` | Schaltet: Bühnen-Erschütterung (#1911). | `motionStageShake`: aktiv | – | – |
| `boolean isMotionUiParallax()` | UI-Parallaxe (#1911). | – | `true`, wenn aktiv | – |
| `void setMotionUiParallax(boolean motionUiParallax)` | Schaltet: UI-Parallaxe (#1911). | `motionUiParallax`: aktiv | – | – |
| `boolean isMotionAutoScroll()` | Auto-Scrollen (#1911). | – | `true`, wenn aktiv | – |
| `void setMotionAutoScroll(boolean motionAutoScroll)` | Schaltet: Auto-Scrollen (#1911). | `motionAutoScroll`: aktiv | – | – |
| `boolean isMotionSpringOvershoot()` | Feder-Überschwingen (#1911). | – | `true`, wenn aktiv | – |
| `void setMotionSpringOvershoot(boolean motionSpringOvershoot)` | Schaltet: Feder-Überschwingen (#1911). | `motionSpringOvershoot`: aktiv | – | – |
| `String getCaptionPreset()` | Untertitel-Vorgabe (`#1987`). | – | Name aus `CaptionStylePresetsBar.Preset`; leer ohne Wahl | – |
| `void setCaptionPreset(String value)` | Setzt die Untertitel-Vorgabe. | `value`: Name oder leer | – | – |
| `float getCaptionScale()` | Untertitelgröße (`#2753`). | – | Faktor | – |
| `void setCaptionScale(float value)` | Setzt die Untertitelgröße. | `value`: Faktor von 0,75 bis 2 | – | – |
| `float getCaptionOpacity()` | Deckkraft der Untertitel-Box (`#2753`). | – | 0 bis 1; negativ folgt der Vorgabe | – |
| `void setCaptionOpacity(float value)` | Setzt die Deckkraft der Untertitel-Box. | `value`: 0 bis 1; negativ folgt der Vorgabe | – | – |
| `boolean isCaptionSpeakerPrefix()` | Sprechername vor dem Untertitel (`#2753`). | – | an oder aus | – |
| `void setCaptionSpeakerPrefix(boolean value)` | Schaltet den Sprechernamen vor Untertiteln. | `value`: an oder aus | – | – |
| `boolean isClickRipples()` | Ringe um Mausklicks (`#1979`). | – | an oder aus | – |
| `void setClickRipples(boolean value)` | Schaltet die Klick-Ringe. | `value`: an oder aus | – | – |
| `boolean isBionicReading()` | Lesehilfe: Wortanfänge fett (`#2773`). | – | `true`, wenn eingeschaltet | – |
| `void setBionicReading(boolean value)` | Schaltet die Lesehilfe. | `value`: `true` für fette Wortanfänge | – | – |
| `boolean isStreamerMode()` | Maskiert Pfade und Namen für Aufnahmen (`#1966`). | – | ob der Streamer-Modus läuft | – |
| `void setStreamerMode(boolean value)` | Schaltet den Streamer-Modus. | `value`: an oder aus | – | – |
| `boolean isUiRumble()` | Barrierefreiheit: Rumble-Impulse der Oberfläche (`#1975`). | – | ob sie erlaubt sind | – |
| `void setUiRumble(boolean value)` | Erlaubt oder sperrt Rumble-Impulse der Oberfläche. | `value`: an oder aus | – | – |
| `Map<String, String> getHudLayout()` | Vom Spieler angeordnete HUD-Elemente (`#1967`): Kennung auf `"ankerX,ankerY,größe,sichtbar"`. | – | Kopie | – |
| `void setHudLayout(Map<String, String> value)` | Ersetzt die HUD-Anordnung. | `value`: Einträge | – | – |
| `String getSecondSubtitleLanguage()` | Language of the second subtitle line (`#2080`). | – | language name, `original` for the script text, or empty when off | – |
| `void setSecondSubtitleLanguage(String value)` | Sets the language of the second subtitle line. | `value`: language name, `original`, or empty to switch it off | – | – |
| `float getSecondSubtitleSize()` | Font size of the second line. | – | size in logical pixels, `14..48` | – |
| `void setSecondSubtitleSize(float value)` | Sets the font size of the second line. | `value`: size in logical pixels | – | – |
| `String getSecondSubtitleColor()` | Color of the second line. | – | `#rrggbb` | – |
| `void setSecondSubtitleColor(String value)` | Sets the color of the second line. | `value`: `#rrggbb` | – | – |
| `boolean isSecondSubtitleAbove()` | Position of the second line. | – | `true` above the primary line, otherwise below | – |
| `void setSecondSubtitleAbove(boolean value)` | Sets the position of the second line. | `value`: `true` above the primary line | – | – |
| `int getAvOffsetMillis()` | Audio/video offset from the calibration assistant (`#2109`). | – | milliseconds in `[-300, 300]`; positive means the audio is heard late | – |
| `void setAvOffsetMillis(int millis)` | Stores the audio/video offset. | `millis`: milliseconds, clamped to `[-300, 300]` | – | – |
| `boolean isAudioDescription()` | Whether the audio description track plays (`#2199`). | – | `true` when switched on | – |
| `void setAudioDescription(boolean value)` | Switches the audio description track. | `value`: `true` to play it | – | – |
| `boolean isAccessibilitySdhCaptions()` | Returns whether sound and music cues are captioned for deaf and hard-of-hearing players (`#2692`). | – | `true` when switched on | – |
| `void setAccessibilitySdhCaptions(boolean value)` | Switches the SDH cues. | `value`: `true` to caption them as `[cue]` | – | – |

## `QuestCondition`

```text
sealed interface QuestCondition
```

Kombinierte Ziel-Bedingung einer `QuestDefinition.Transition` (`#4041`): `Done` (ein Ziel abgeschlossen), `AllOf` (UND), `AnyOf` (ODER) und `AtLeastN` (mindestens `n` Terme).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean test(Predicate<String> done)` | Wertet die Bedingung aus. | `done`: liefert, ob ein Ziel abgeschlossen ist | `true`, wenn erfüllt | – |
| `void collectObjectives(Set<String> out)` | Sammelt alle referenzierten Ziel-IDs. | `out`: Zielmenge | – | – |
| `static QuestCondition done(String objectiveId)` | Kurzform für `Done`. | `objectiveId`: Ziel | Bedingung | – |
| `static QuestCondition allOf(String... objectiveIds)` | Kurzform für `AllOf` über abgeschlossene Ziele. | `objectiveIds`: Ziele | Bedingung | – |
| `static QuestCondition anyOf(String... objectiveIds)` | Kurzform für `AnyOf` über abgeschlossene Ziele. | `objectiveIds`: Ziele | Bedingung | – |
| `static QuestCondition atLeast(int n, String... objectiveIds)` | Kurzform für `AtLeastN` über abgeschlossene Ziele. | `n`: Mindestanzahl<br>`objectiveIds`: Ziele | Bedingung | – |

## `QuestCondition.AllOf`

```text
static final record QuestCondition.AllOf implements QuestCondition
```

Alle Terme erfüllt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `terms` | `List<QuestCondition>` | Terme |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AllOf(List<QuestCondition> terms)` | Kopiert die Terme. | `terms` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean test(Predicate<String> done)` | – | `done` | – | – |
| `void collectObjectives(Set<String> out)` | – | `out` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<QuestCondition> terms()` | – | – | – | – |

## `QuestCondition.AnyOf`

```text
static final record QuestCondition.AnyOf implements QuestCondition
```

Mindestens ein Term erfüllt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `terms` | `List<QuestCondition>` | Terme |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AnyOf(List<QuestCondition> terms)` | Kopiert die Terme. | `terms` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean test(Predicate<String> done)` | – | `done` | – | – |
| `void collectObjectives(Set<String> out)` | – | `out` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<QuestCondition> terms()` | – | – | – | – |

## `QuestCondition.AtLeastN`

```text
static final record QuestCondition.AtLeastN implements QuestCondition
```

Mindestens `n` Terme erfüllt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `n` | `int` | Mindestanzahl (`0..terms.size()`) |
| `terms` | `List<QuestCondition>` | Terme |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AtLeastN(int n, List<QuestCondition> terms)` | Prüft und kopiert die Komponenten. | `n`<br>`terms` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean test(Predicate<String> done)` | – | `done` | – | – |
| `void collectObjectives(Set<String> out)` | – | `out` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int n()` | – | – | – | – |
| `List<QuestCondition> terms()` | – | – | – | – |

## `QuestCondition.Done`

```text
static final record QuestCondition.Done implements QuestCondition
```

Ein einzelnes Ziel ist abgeschlossen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `objectiveId` | `String` | Ziel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Done(String objectiveId)` | Prüft die Komponenten. | `objectiveId` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean test(Predicate<String> done)` | – | `done` | – | – |
| `void collectObjectives(Set<String> out)` | – | `out` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String objectiveId()` | – | – | – | – |

## `QuestDefinition`

```text
final class QuestDefinition
```

Unveränderliche Definition einer phasenbasierten Quest (`#4041`, `#4042`): Phasen bilden einen zyklenfreien Graphen, verbunden über `Transition`s mit kombinierten `QuestCondition`s (`AllOf`/`AnyOf`/`AtLeastN`); `FailTransition`s schalten beim Scheitern eines Ziels alternative Folge-Quests frei. Ziele sind `ObjectiveKind#REQUIRED` oder nicht-blockierend `ObjectiveKind#OPTIONAL` (mit eigener Bonus-Belohnung) und können verborgen sein. Laufzeit: `QuestJournal`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static QuestDefinition.Builder builder(String questId)` | Erzeugt einen Builder. | `questId`: Quest-ID | Builder | – |
| `String id()` | Liefert die Quest-ID. | – | ID | – |
| `String startPhase()` | Liefert die Startphase. | – | Phasen-ID | – |
| `List<String> phaseIds()` | Liefert alle Phasen-IDs in Deklarationsreihenfolge (die erste ist die Startphase). | – | Phasen-IDs | – |
| `QuestDefinition.Phase phase(String phaseId)` | Liefert eine Phase. | `phaseId`: Phasen-ID | Phase | – |
| `QuestDefinition.Objective objective(String objectiveId)` | Liefert ein Ziel. | `objectiveId`: Ziel-ID | Ziel | – |
| `List<QuestDefinition.FailTransition> failTransitions()` | Liefert die Fehlschlag-Kanten. | – | Kanten | – |
| `List<String> unlockOnSuccess()` | Liefert die bei Erfolg freigeschalteten Folge-Quests. | – | Quest-IDs | – |
| `String reward()` | Liefert die Haupt-Belohnung. | – | Belohnung oder `null` | – |
| `List<QuestDefinition.Transition> transitions(String phaseId)` | Liefert die effektiven Übergänge einer Phase (leer definiert = alle Pflichtziele schließen die Quest ab). | `phaseId`: Phase | Übergänge | – |

## `QuestDefinition.Builder`

```text
static final class QuestDefinition.Builder
```

Builder mit Validierung beim `build()`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `QuestDefinition.Builder objective(QuestDefinition.Objective objective)` | Fügt ein Ziel hinzu. | `objective`: Ziel | dieser Builder | – |
| `QuestDefinition.Builder phase(QuestDefinition.Phase phase)` | Fügt eine Phase hinzu (die erste ist die Startphase). | `phase`: Phase | dieser Builder | – |
| `QuestDefinition.Builder onFail(String objectiveId, String... unlockQuests)` | Fügt eine Fehlschlag-Kante hinzu. | `objectiveId`: Ziel<br>`unlockQuests`: Folge-Quests | dieser Builder | – |
| `QuestDefinition.Builder onSuccess(String... questIds)` | Setzt die bei Erfolg freigeschalteten Folge-Quests. | `questIds`: Quest-IDs | dieser Builder | – |
| `QuestDefinition.Builder reward(String rewardId)` | Setzt die Haupt-Belohnung. | `rewardId`: Belohnung | dieser Builder | – |
| `QuestDefinition build()` | Validiert und baut: mindestens eine Phase, bekannte Ziele/Phasen in Phasen, Bedingungen und Fehlschlag-Kanten, jedes Ziel in genau einer Phase, zyklenfreier Phasengraph. | – | Definition | `IllegalArgumentException`: bei Strukturfehlern<br>`IllegalStateException`: bei Zyklen |

## `QuestDefinition.FailTransition`

```text
static final record QuestDefinition.FailTransition
```

Fehlschlag-Kante: scheitert `objectiveId`, wechselt die Quest nach `QuestJournal.Status#FAILED` und die Folge-Quests werden aktiviert.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `objectiveId` | `String` | Ziel |
| `unlockQuests` | `List<String>` | Folge-Quests |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FailTransition(String objectiveId, List<String> unlockQuests)` | Prüft und kopiert die Komponenten. | `objectiveId`<br>`unlockQuests` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String objectiveId()` | – | – | – | – |
| `List<String> unlockQuests()` | – | – | – | – |

## `QuestDefinition.Objective`

```text
static final record QuestDefinition.Objective
```

Quest-Ziel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | ID |
| `title` | `String` | Journal-Titel |
| `kind` | `QuestDefinition.ObjectiveKind` | Pflicht oder optional |
| `hidden` | `boolean` | erst bei Fortschritt im Journal sichtbar |
| `trigger` | `ObjectiveTrigger` | Fortschritts-Trigger |
| `target` | `int` | Zielwert (`>= 1`) |
| `failTrigger` | `ObjectiveTrigger` | Fehlschlag-Trigger oder `null` |
| `bonusReward` | `String` | Bonus-Belohnung (nur optionale Ziele) oder `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Objective(String id, String title, QuestDefinition.ObjectiveKind kind, boolean hidden, ObjectiveTrigger trigger, int target, ObjectiveTrigger failTrigger, String bonusReward)` | Prüft die Komponenten. | `id`<br>`title`<br>`kind`<br>`hidden`<br>`trigger`<br>`target`<br>`failTrigger`<br>`bonusReward` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static QuestDefinition.Objective required(String id, ObjectiveTrigger trigger, int target)` | Pflichtziel. | `id`: ID<br>`trigger`: Trigger<br>`target`: Zielwert | Ziel | – |
| `static QuestDefinition.Objective optional(String id, ObjectiveTrigger trigger, int target, String bonusReward)` | Optionales Ziel mit Bonus-Belohnung. | `id`: ID<br>`trigger`: Trigger<br>`target`: Zielwert<br>`bonusReward`: Bonus-Belohnung | Ziel | – |
| `QuestDefinition.Objective asHidden()` | Liefert eine verborgene Kopie. | – | Ziel | – |
| `QuestDefinition.Objective failingOn(ObjectiveTrigger fail)` | Liefert eine Kopie mit Fehlschlag-Trigger. | `fail`: Trigger | Ziel | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String title()` | – | – | – | – |
| `QuestDefinition.ObjectiveKind kind()` | – | – | – | – |
| `boolean hidden()` | – | – | – | – |
| `ObjectiveTrigger trigger()` | – | – | – | – |
| `int target()` | – | – | – | – |
| `ObjectiveTrigger failTrigger()` | – | – | – | – |
| `String bonusReward()` | – | – | – | – |

## `QuestDefinition.ObjectiveKind`

```text
static final enum QuestDefinition.ObjectiveKind
```

Art eines Ziels.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `REQUIRED` | Pflichtziel; sein Scheitern lässt die Quest scheitern. |
| `OPTIONAL` | Nicht-blockierendes optionales Ziel (`OptionalObjective`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static QuestDefinition.ObjectiveKind[] values()` | – | – | – | – |
| `static QuestDefinition.ObjectiveKind valueOf(String name)` | – | `name` | – | – |

## `QuestDefinition.Phase`

```text
static final record QuestDefinition.Phase
```

Phase.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | ID |
| `objectives` | `List<String>` | Ziele der Phase |
| `transitions` | `List<QuestDefinition.Transition>` | Übergänge; leer = `AllOf(Pflichtziele)` schließt die Quest ab |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Phase(String id, List<String> objectives, List<QuestDefinition.Transition> transitions)` | Prüft und kopiert die Komponenten. | `id`<br>`objectives`<br>`transitions` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `List<String> objectives()` | – | – | – | – |
| `List<QuestDefinition.Transition> transitions()` | – | – | – | – |

## `QuestDefinition.Transition`

```text
static final record QuestDefinition.Transition
```

Phasenübergang; die erste erfüllte Transition der aktiven Phase gewinnt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `when` | `QuestCondition` | Bedingung |
| `toPhase` | `String` | Zielphase oder `null` = Quest abgeschlossen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Transition(QuestCondition when, String toPhase)` | Prüft die Komponenten. | `when`<br>`toPhase` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `QuestCondition when()` | – | – | – | – |
| `String toPhase()` | – | – | – | – |

## `QuestEvent`

```text
sealed interface QuestEvent
```

Spiel- und Quest-Ereignisse des `QuestEventBus` (`#4043`). Eingangsereignisse (`EntityKilled`, `ItemAcquired`, `LocationEntered`, `DialogueFlagSet`) treiben Quest-Ziele reaktiv an; Ausgangsereignisse (`ObjectiveProgressed`, `ObjectiveCompleted`, `ObjectiveFailed`, `QuestStatusChanged`, `PhaseChanged`, `RewardGranted`) meldet das `QuestJournal`.

## `QuestEvent.DialogueFlagSet`

```text
static final record QuestEvent.DialogueFlagSet implements QuestEvent
```

Ein Dialog-Flag wurde gesetzt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `flag` | `String` | Flag-Name |
| `value` | `boolean` | neuer Wert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DialogueFlagSet(String flag, boolean value)` | Prüft die Komponenten. | `flag`<br>`value` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String flag()` | – | – | – | – |
| `boolean value()` | – | – | – | – |

## `QuestEvent.EntityKilled`

```text
static final record QuestEvent.EntityKilled implements QuestEvent
```

Eine Entität wurde besiegt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `entityType` | `String` | Gegnertyp (z. B. `wolf`) |
| `entityId` | `String` | Instanz-ID |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EntityKilled(String entityType, String entityId)` | Prüft die Komponenten. | `entityType`<br>`entityId` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String entityType()` | – | – | – | – |
| `String entityId()` | – | – | – | – |

## `QuestEvent.ItemAcquired`

```text
static final record QuestEvent.ItemAcquired implements QuestEvent
```

Gegenstände wurden erhalten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `itemId` | `String` | Gegenstands-ID |
| `count` | `int` | Anzahl (`>= 1`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ItemAcquired(String itemId, int count)` | Prüft die Komponenten. | `itemId`<br>`count` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String itemId()` | – | – | – | – |
| `int count()` | – | – | – | – |

## `QuestEvent.LocationEntered`

```text
static final record QuestEvent.LocationEntered implements QuestEvent
```

Ein Ort wurde betreten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `locationId` | `String` | Orts-ID |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LocationEntered(String locationId)` | Prüft die Komponenten. | `locationId` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String locationId()` | – | – | – | – |

## `QuestEvent.ObjectiveCompleted`

```text
static final record QuestEvent.ObjectiveCompleted implements QuestEvent
```

Ein Quest-Ziel wurde abgeschlossen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `questId` | `String` | Quest |
| `objectiveId` | `String` | Ziel |
| `optional` | `boolean` | `true` bei optionalem Ziel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ObjectiveCompleted(String questId, String objectiveId, boolean optional)` | – | `questId`<br>`objectiveId`<br>`optional` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String questId()` | – | – | – | – |
| `String objectiveId()` | – | – | – | – |
| `boolean optional()` | – | – | – | – |

## `QuestEvent.ObjectiveFailed`

```text
static final record QuestEvent.ObjectiveFailed implements QuestEvent
```

Ein Quest-Ziel ist gescheitert.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `questId` | `String` | Quest |
| `objectiveId` | `String` | Ziel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ObjectiveFailed(String questId, String objectiveId)` | – | `questId`<br>`objectiveId` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String questId()` | – | – | – | – |
| `String objectiveId()` | – | – | – | – |

## `QuestEvent.ObjectiveProgressed`

```text
static final record QuestEvent.ObjectiveProgressed implements QuestEvent
```

Fortschritt eines zählenden Quest-Ziels (ein Ereignis je Inkrement).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `questId` | `String` | Quest |
| `objectiveId` | `String` | Ziel |
| `progress` | `int` | neuer Zählerstand |
| `target` | `int` | Zielwert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ObjectiveProgressed(String questId, String objectiveId, int progress, int target)` | – | `questId`<br>`objectiveId`<br>`progress`<br>`target` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String questId()` | – | – | – | – |
| `String objectiveId()` | – | – | – | – |
| `int progress()` | – | – | – | – |
| `int target()` | – | – | – | – |

## `QuestEvent.PhaseChanged`

```text
static final record QuestEvent.PhaseChanged implements QuestEvent
```

Eine aktive Quest ist in eine neue Phase gewechselt (`#4044`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `questId` | `String` | Quest |
| `from` | `String` | alte Phase |
| `to` | `String` | neue Phase |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PhaseChanged(String questId, String from, String to)` | – | `questId`<br>`from`<br>`to` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String questId()` | – | – | – | – |
| `String from()` | – | – | – | – |
| `String to()` | – | – | – | – |

## `QuestEvent.QuestStatusChanged`

```text
static final record QuestEvent.QuestStatusChanged implements QuestEvent
```

Statuswechsel einer Quest.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `questId` | `String` | Quest |
| `from` | `QuestJournal.Status` | alter Status |
| `to` | `QuestJournal.Status` | neuer Status |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QuestStatusChanged(String questId, QuestJournal.Status from, QuestJournal.Status to)` | – | `questId`<br>`from`<br>`to` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String questId()` | – | – | – | – |
| `QuestJournal.Status from()` | – | – | – | – |
| `QuestJournal.Status to()` | – | – | – | – |

## `QuestEvent.RewardGranted`

```text
static final record QuestEvent.RewardGranted implements QuestEvent
```

Eine Belohnung wurde ausgeschüttet.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `questId` | `String` | Quest |
| `rewardId` | `String` | Belohnung |
| `bonus` | `boolean` | `true` bei Bonus-Belohnung eines optionalen Ziels |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RewardGranted(String questId, String rewardId, boolean bonus)` | – | `questId`<br>`rewardId`<br>`bonus` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String questId()` | – | – | – | – |
| `String rewardId()` | – | – | – | – |
| `boolean bonus()` | – | – | – | – |

## `QuestEventBus`

```text
final class QuestEventBus
```

Synchroner, typisierter Ereignis-Bus für `QuestEvent`s (`#4043`). Abonnenten werden exakt nach Ereignistyp indiziert; `publish(QuestEvent)` ruft nur die passenden Abonnenten in Registrierungsreihenfolge auf. Verschachteltes Veröffentlichen aus einem Abonnenten heraus wird sofort zugestellt. Lebt bewusst in `state`, da das Paket nicht von `core` abhängen darf; ein Adapter kann Engine-Ereignisse hierher weiterreichen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QuestEventBus()` | Erzeugt einen Bus ohne Abonnenten. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `<T extends QuestEvent> Runnable subscribe(Class<T> type, Consumer<? super T> listener)` | Abonniert einen Ereignistyp. | `type`: exakter Ereignistyp<br>`listener`: Abonnent | Handle, dessen `Runnable#run()` das Abonnement beendet | – |
| `void publish(QuestEvent event)` | Stellt ein Ereignis synchron allen Abonnenten seines Typs zu. | `event`: Ereignis | – | – |
| `int listenerCount(Class<? extends QuestEvent> type)` | Liefert die Zahl der Abonnenten eines Typs. | `type`: Ereignistyp | Anzahl | – |

## `QuestGraph`

```text
final class QuestGraph
```

Unveränderlicher, validierter Quest-/Missions-DAG (`#4026`): ein `NodeKind#START`-Knoten, verzweigende `NodeKind#OBJECTIVE`-Knoten und ein oder mehrere `NodeKind#ENDING`s, verbunden über `Edge`s mit `QuestPrecondition`-Gates. Der Validator (`Builder#build()`) läuft beim Laden und lehnt Zyklen mit `IllegalStateException` (inklusive Zykluspfad) ab. Textformat (`parse(String)`), eine Anweisung je Zeile, `#` leitet Kommentare ein: quest rescue start intro Die Prinzessin ist verschwunden objective find\_map Karte finden ending good Gerettet intro -&gt; find\_map find\_map -&gt; good when has\_map &amp;&amp; !alarm

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static QuestGraph.Builder builder(String questId)` | Erzeugt einen Builder. | `questId`: Quest-ID | Builder | – |
| `static QuestGraph parse(String text)` | Lädt und validiert einen Graphen aus dem Textformat. | `text`: Quelltext | validierter Graph | `IllegalArgumentException`: bei Syntax- oder Strukturfehlern<br>`IllegalStateException`: bei Zyklen |
| `String id()` | Liefert die Quest-ID. | – | ID | – |
| `String startId()` | Liefert den Startknoten. | – | Knoten-ID | – |
| `QuestGraph.Node node(String nodeId)` | Liefert einen Knoten. | `nodeId`: Knoten-ID | Knoten | `IllegalArgumentException`: wenn unbekannt |
| `List<QuestGraph.Node> nodes()` | Liefert alle Knoten in Deklarationsreihenfolge. | – | Knoten | – |
| `List<QuestGraph.Edge> edges()` | Liefert alle Kanten in Deklarationsreihenfolge. | – | Kanten | – |
| `List<QuestGraph.Edge> outgoing(String nodeId)` | Liefert die ausgehenden Kanten eines Knotens in Deklarationsreihenfolge (Priorität). | `nodeId`: Knoten-ID | Kanten | – |
| `List<String> endings()` | Liefert alle Enden. | – | Knoten-IDs | – |

## `QuestGraph.Builder`

```text
static final class QuestGraph.Builder
```

Builder mit Validierung beim `build()`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `QuestGraph.Builder node(String nodeId, QuestGraph.NodeKind kind, String title)` | Fügt einen Knoten hinzu. | `nodeId`: Knoten-ID<br>`kind`: Art<br>`title`: Titel | dieser Builder | – |
| `QuestGraph.Builder edge(String from, String to, QuestPrecondition gate)` | Fügt eine Kante hinzu. | `from`: Quelle<br>`to`: Ziel<br>`gate`: Bedingung (`null` = immer) | dieser Builder | – |
| `QuestGraph build()` | Validiert und baut den Graphen: bekannte Kantenenden, genau ein Start, mindestens ein Ende, Enden ohne ausgehende Kanten, keine Kanten in den Start, alle Knoten vom Start erreichbar, zyklenfrei. | – | Graph | `IllegalArgumentException`: bei Strukturfehlern<br>`IllegalStateException`: bei Zyklen (Meldung enthält den Zykluspfad) |

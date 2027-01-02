# `de.swfdtf.core.api`

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `IsolatedPlugin`

```text
interface IsolatedPlugin
```

Einstiegspunkt eines in einem eigenen `ModuleLayer` isolierten Plugins (`#2822`). Das Paket `de.swfdtf.core.api` ist die einzige Engine-Oberfläche, die Plugins sehen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void start(PluginContext context)` | Startet das Plugin. | `context`: Host-Kontext mit Capability-geprüften Diensten | – | – |
| `String invoke(String command)` | Führt einen Plugin-Befehl aus und liefert dessen Ergebnis als Text. | `command`: Befehl (plugin-spezifisch) | Ergebnis | – |
| `void stop()` | Stoppt das Plugin; Standard: nichts zu tun. | – | – | – |

## `NonNull`

```text
@interface NonNull
```

Markiert Parameter, Rückgabewerte, Felder oder lokale Variablen, die niemals `null` sein dürfen (`#3243`). Wird von NullAway über den einfachen Annotationsnamen `NonNull` ohne zusätzliche Bibliothek erkannt.

## `Nullable`

```text
@interface Nullable
```

Markiert Parameter, Rückgabewerte, Felder oder lokale Variablen, die `null` sein dürfen (`#3243`). Wird von NullAway über den einfachen Annotationsnamen `Nullable` ohne zusätzliche Bibliothek erkannt.

## `PluginCapability`

```text
final enum PluginCapability
```

Manifest-Capability, die ein isoliertes Plugin anfordern muss, bevor es auf eine geschützte Ressource zugreifen darf (`#2823`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FS_READ` | Lesender Dateisystemzugriff. |
| `FS_WRITE` | Schreibender Dateisystemzugriff (Anlegen, Schreiben, Löschen, Verschieben). |
| `NET_HTTP` | Netzwerkzugriff (Sockets, HTTP, URL-Verbindungen). |
| `AUDIO_CAPTURE` | Audio-Aufnahme (Mikrofon). |
| `FFI_NATIVE` | Native Bibliotheken, Foreign-Function-API, `Unsafe` und Prozessstart. |
| `NET_RAW` | Rohe Netzwerk-Sockets ohne Protokollrahmen; nur für vertrauenswürdige Signer (`#2850`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PluginCapability[] values()` | – | – | – | – |
| `static PluginCapability valueOf(String name)` | – | `name` | – | – |
| `String id()` | Liefert die Manifest-Kennung, z. B. `fs.read`. | – | Manifest-Kennung | – |
| `static PluginCapability fromId(String id)` | Sucht eine Capability anhand ihrer Manifest-Kennung. | `id`: Manifest-Kennung, z. B. `net.http` | passende Capability | `IllegalArgumentException`: wenn die Kennung unbekannt ist |

## `PluginContext`

```text
interface PluginContext
```

Host-Kontext, den ein isoliertes Plugin beim Start erhält (`#2822`/`#2823`). Dienste werden ausschließlich als Capability-geprüfte Proxys herausgegeben.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String pluginId()` | Liefert die Kennung des Plugins laut Manifest. | – | Plugin-Kennung | – |
| `Set<PluginCapability> grantedCapabilities()` | Liefert die im Manifest gewährten Capabilities. | – | unveränderliche Capability-Menge | – |
| `<T> T service(Class<T> serviceType)` | Liefert einen Host-Dienst als Capability-Proxy. | `serviceType`: Dienst-Interface | Proxy, der `RequiresCapability` bei jedem Aufruf prüft | `IllegalArgumentException`: wenn der Host keinen solchen Dienst anbietet |
| `void log(String message)` | Schreibt eine Diagnosemeldung in das Host-Log. | `message`: Meldung | – | – |

## `PluginEventBus`

```text
interface PluginEventBus
```

Typisierter, vom Core vermittelter IPC-Ereignisbus zwischen isolierten Plugins (`#2848`). Ereignisse sind Records aus Primitiven, Wrappern, `String`, Enums, `java.util.List`s und verschachtelten Records. Der Bus serialisiert jedes Ereignis in einen neutralen Wertbaum (nur `java.lang`/`java.util`) und rekonstruiert es pro Empfänger im Klassenlader des Empfängers; Plugins referenzieren einander dadurch nie direkt. Plugins erhalten den Bus über `PluginContext#service(Class)`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int publish(Record event)` | Veröffentlicht ein Ereignis synchron an alle passenden `PluginEventListener`-Methoden. | `event`: Ereignis-Record | Anzahl erfolgreicher Zustellungen | `IllegalArgumentException`: wenn das Ereignis nicht serialisierbare Komponenten enthält |
| `int subscribe(Object listener)` | Registriert alle `PluginEventListener`-Methoden eines Objekts. | `listener`: Objekt mit annotierten öffentlichen Methoden | Anzahl registrierter Methoden | `IllegalArgumentException`: wenn eine annotierte Methode ungültig ist |
| `int unsubscribe(Object listener)` | Entfernt alle Registrierungen eines Objekts. | `listener`: zuvor registriertes Objekt | Anzahl entfernter Methoden | – |

## `PluginEventListener`

```text
@interface PluginEventListener
```

Markiert eine öffentliche Methode mit genau einem Record-Parameter als Empfänger von IPC-Ereignissen des `PluginEventBus` (`#2848`). Das Thema ist der einfache Name des Parameter-Records (z. B. `QuestCompletedEvent`); Sender und Empfänger brauchen keine gemeinsame Klasse, nur gleich benannte Records mit kompatiblen Komponenten.

## `PluginFileService`

```text
interface PluginFileService
```

Host-Dateidienst für Plugins (`#2823`). Plugins erhalten ihn ausschließlich als Capability-Proxy; direkte Aufrufe von `java.nio.file.Files` blockiert der Bytecode-Verifier ohne `fs.read`/`fs.write`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] read(String path)` | Liest eine Datei relativ zum Daten-Verzeichnis des Plugins. | `path`: relativer Pfad | Dateiinhalt | – |
| `void write(String path, byte[] data)` | Schreibt eine Datei relativ zum Daten-Verzeichnis des Plugins. | `path`: relativer Pfad<br>`data`: Inhalt | – | – |
| `String root()` | Liefert den Namen des Daten-Verzeichnisses (ohne Capability frei zugänglich). | – | Verzeichnisname | – |

## `PluginSecurityException`

```text
final class PluginSecurityException extends RuntimeException
```

Wird ausgelöst, wenn ein Plugin eine nicht im Manifest gewährte Capability nutzt — beim Laden durch den Bytecode-Verifier oder zur Laufzeit durch einen Capability-Proxy (`#2823`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PluginSecurityException(String pluginId, PluginCapability missingCapability, String message)` | Erzeugt die Ausnahme. | `pluginId`: Kennung des betroffenen Plugins<br>`missingCapability`: fehlende Capability oder `null`, wenn der Zugriff grundsätzlich verboten ist<br>`message`: Beschreibung des Verstoßes | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String pluginId()` | Liefert die Kennung des betroffenen Plugins. | – | Plugin-Kennung | – |
| `PluginCapability missingCapability()` | Liefert die fehlende Capability. | – | fehlende Capability oder `null` | – |

## `RequiresCapability`

```text
@interface RequiresCapability
```

Markiert eine Methode eines Host-Dienst-Interfaces als geschützt: Der Capability-Proxy lässt den Aufruf nur zu, wenn das Plugin-Manifest alle genannten Capabilities gewährt (`#2823`). Steht die Annotation am Interface, gilt sie für alle Methoden.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `PluginCapability[] value()` | Benötigte Capabilities (alle müssen gewährt sein). | – | benötigte Capabilities | – |

# Package `de.swfdtf.core.api` — AGENT_CONTEXT

## Zweck des Pakets
Öffentliche, stabile Plugin-Oberfläche der Engine (P0-Welle 21, `#2822`/`#2823`): Das einzige Host-Paket, das in
einem eigenen `ModuleLayer` isolierte Plugins sehen (`core.PluginModuleLayerLoader` macht ausschließlich dieses Paket
über den Eltern-Lader der Plugin-Schicht sichtbar). Enthält den Einstiegsvertrag `IsolatedPlugin`, den Host-Kontext
`PluginContext`, die Manifest-Capabilities `PluginCapability`, die Annotation `RequiresCapability` für
Capability-geschützte Host-Dienste, den Beispieldienst `PluginFileService` und `PluginSecurityException`.

## Abhängigkeiten zu anderen `de.swfdtf.*`-Paketen
- keine (nur `java.base`); Plugins kompilieren ausschließlich gegen dieses Paket.

## Enthaltene Typen

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `IsolatedPlugin` | `interface` | Einstiegspunkt eines isolierten Plugins (`start`, `invoke`, `stop`). |
| `PluginContext` | `interface` | Host-Kontext: Plugin-ID, gewährte Capabilities, Dienste nur als Capability-Proxy, Log. |
| `PluginCapability` | `enum` | Manifest-Capabilities `fs.read`, `fs.write`, `net.http`, `audio.capture`, `ffi.native`, `net.raw` (`#2850`). |
| `RequiresCapability` | `@interface` | Markiert Methoden/Interfaces von Host-Diensten als Capability-geschützt. |
| `PluginFileService` | `interface` | Host-Dateidienst (`read` erfordert `fs.read`, `write` erfordert `fs.write`). |
| `PluginEventBus` | `interface` | P1-Welle 4 (`#2848`): Core-vermittelter IPC-Bus (`publish(Record)`, `subscribe`, `unsubscribe`); Implementierung `core.PluginIpcEventBus`, Bezug über `PluginContext.service`. |
| `PluginEventListener` | `@interface` | P1-Welle 4 (`#2848`): markiert öffentliche Instanzmethoden mit genau einem Record-Parameter als Ereignisempfänger (Thema = einfacher Record-Name). |
| `PluginSecurityException` | `final class` | Verstoß gegen Manifest-Capabilities (beim Laden durch den Verifier oder zur Laufzeit durch Proxys); `missingCapability` ist `@Nullable` (`#3243`). |
| `Nullable` | `@interface` | NullAway-kompatible `@Nullable`-Annotation (`CLASS`-Retention, ohne Fremdbibliothek, `#3243`). |
| `NonNull` | `@interface` | NullAway-kompatible `@NonNull`-Annotation (`CLASS`-Retention, ohne Fremdbibliothek, `#3243`). |

## Öffentliche API-Signaturen

### `IsolatedPlugin`, `PluginContext`, `PluginFileService`
```java
public interface IsolatedPlugin { void start(PluginContext context); String invoke(String command); default void stop() }
public interface PluginContext {
    String pluginId(); Set<PluginCapability> grantedCapabilities(); <T> T service(Class<T> serviceType); void log(String message)
}
public interface PluginFileService {
    @RequiresCapability(PluginCapability.FS_READ) byte[] read(String path)
    @RequiresCapability(PluginCapability.FS_WRITE) void write(String path, byte[] data)
    String root()
}
```

### `PluginCapability`, `RequiresCapability`, `PluginSecurityException`
```java
public enum PluginCapability { FS_READ, FS_WRITE, NET_HTTP, AUDIO_CAPTURE, FFI_NATIVE, NET_RAW; String id(); static PluginCapability fromId(String id) }
public @interface RequiresCapability { PluginCapability[] value() }   // RUNTIME, METHOD/TYPE
public final class PluginSecurityException extends RuntimeException {
    public PluginSecurityException(String pluginId, PluginCapability missingCapability, String message)
    public String pluginId(); public PluginCapability missingCapability()
}
```

### `PluginEventBus`, `PluginEventListener` (P1-Welle 4, #2848)
```java
public interface PluginEventBus { int publish(Record event); int subscribe(Object listener); int unsubscribe(Object listener) }
public @interface PluginEventListener { }   // RUNTIME, METHOD; Methode: public void on(EventRecord e)
```

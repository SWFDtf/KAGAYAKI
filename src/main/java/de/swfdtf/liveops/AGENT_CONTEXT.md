# Package `de.swfdtf.liveops` — AGENT_CONTEXT

## Zweck des Pakets
LiveOps-Schicht von KAGAYAKI (P0-Welle 25, `#5822`–`#5824`, `#5826`, `#5827`; die dauerhafte Ereigniswarteschlange
`#5825` liegt als `DurableEventQueue` in `de.swfdtf.net`):

- **Einwilligung nach DSGVO (`#5822`)**: `ConsentManager` verwaltet getrennte Opt-ins (`ConsentCategory`:
  `TELEMETRY`, `CRASH_REPORTS`, `ANNOUNCEMENTS`), standardmäßig alle abgelehnt, gebunden an die
  Richtlinienversion (Versionswechsel ⇒ Zustimmungen verfallen), Persistenz als Properties-Datei, Listener.
  `ConsentGatedTransport` prüft vor **jeder** Anfrage die Zustimmung zur Kategorie der `LiveOpsRequest` und ruft den
  Transport (SPI `LiveOpsTransport`, Referenz `HttpLiveOpsTransport` auf `java.net.http.HttpClient`) sonst nicht auf.
- **Telemetrie-Schema (`#5823`)**: `TelemetryEvent`-Records mit `@TelemetrySchema(name, version)`;
  `TelemetrySchemaValidator` erlaubt nur Whitelist-Feldnamen und strukturierte Typen (Zahlen, `boolean`, Enums) und
  weist Freitext (`String`, `char[]` …) sowie unbekannte Felder ab; `encode` erzeugt versioniertes JSON. Das
  Build-Gate `TelemetrySchemaGateTest` validiert alle kompilierten Ereignistypen (bricht `./gradlew check`).
  Eingebaute Ereignisse: `TelemetryEvents`.
- **Absturzerfassung (`#5824`)**: `CrashReporter` (Handler für unbehandelte Ausnahmen, Sitzungsdatei,
  Sauber-beendet-Marke, Start des Wächters, Upload nur mit Zustimmung) und `CrashWatchdog` (eigene JVM, wartet per
  `ProcessHandle.onExit` auf das Prozessende und sichert den Bericht aus dem hs_err-Protokoll: Signal, Fehlerzeile,
  Thread, Protokoll). `CrashReport` ist der vollständige, als Properties gespeicherte Bericht.
- **Mods (`#5826`)**: `ModManifest` parst die TOML-Teilmenge von `mod.toml` (ID, Version, `[dependencies]`,
  `[conflicts]`, Versionsbereiche `*`, `=`, `>=`, `>`, `<=`, `<`, `^`, `~`); `ModResolver` meldet doppelte IDs,
  fehlende/unverträgliche Abhängigkeiten, Konflikte und Zyklen als verständliche Meldungen und liefert sonst eine
  deterministische topologische Ladereihenfolge (Kahn).
- **Ferneinstellungen (`#5827`)**: `RemoteConfig` prüft Ed25519-signierte JSON-Dokumente (JDK-Provider
  `Ed25519`), Schlüssel-ID, Gültigkeitszeitraum und Rollback-Schutz und fällt bei jedem Fehler auf eingebaute
  Standardwerte zurück.

- **Absturz-Kontext, Symbolisierung, Gruppierung, Dialog (P1-45, `#5830`–`#5833`)**: `CrashReport` führt den
  vJava-Aufrufstapel (`scriptStack`, über `CrashReporter.attachScriptStack` von außen eingespeist, damit `liveops`
  nicht von `parser` abhängt) und bis zu 200 bereinigte Logzeilen (`logTail`, `CrashReporter.attachLogger`).
  `SymbolMappingStore` deobfuskiert Stacktraces pro Build-ID, `CrashGrouping` gruppiert per Fingerabdruck,
  `CrashDialogModel` zeigt die exakten Übertragungsbytes und sendet nur bei `SEND` über die Einwilligungs-Schranke.

**Einschränkungen:** Keine echten Server-Endpunkte (Tests gegen Loopback-`HttpServer`/Mocks); der Wächter wird mit dem
Klassenpfad der laufenden JVM gestartet (in jlink-/jpackage-Bundles ggf. anzupassen); das hs_err-Protokoll landet nur
mit `-XX:ErrorFile=…` (`CrashReporter.errorFileJvmOption`) sicher im Absturzverzeichnis; nichts davon ist bereits in
`EngineApplication`/`Main` verdrahtet.

## Abhängigkeiten zu anderen `de.swfdtf.*`-Paketen
- `de.swfdtf.core` (`EngineVersion` in `CrashReporter`; `VirtualFileSystem`, `DirectoryVfsSource` in `ModOverlay`)
- `de.swfdtf.parser` (`ModScriptRunner`)
- Externe Bibliotheken: Gson (`RemoteConfig`); sonst nur JDK (`java.net.http`, `java.security`, `java.nio`).

## Enthaltene Typen

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `ConsentCategory` | `enum` | Getrennte Opt-in-Kategorien `TELEMETRY`, `CRASH_REPORTS`, `ANNOUNCEMENTS` (`#5822`). |
| `ConsentManager` | `final class` | Einwilligungsverwaltung: grant/revoke, Richtlinienversion, Persistenz, Listener (`#5822`). |
| `LiveOpsRequest` | `record` | Ausgehende Anfrage mit Kategorie, Pfad, Nutzdaten (`#5822`). |
| `LiveOpsTransport` | `interface` | Netzwerk-SPI `exchange(LiveOpsRequest)` (`#5822`). |
| `HttpLiveOpsTransport` | `final class` | `HttpClient`-POST an `baseUri + path` (`#5822`). |
| `ConsentGatedTransport` | `final class` | Schranke: ohne aktive Zustimmung kein Transportaufruf (`#5822`). |
| `TelemetryEvent` | `interface` | Marker für Telemetrie-Records (`#5823`). |
| `TelemetrySchema` | `@interface` | Ereignisname und Schemaversion (`#5823`). |
| `TelemetryEvents` | `final class` | Eingebaute Ereignisse und `BUILT_IN`-Liste (`#5823`). |
| `TelemetryEvents.Platform` | `enum` | Grobe Plattformklasse. |
| `TelemetryEvents.SessionStart` / `TelemetryEvents.ChapterReached` / `TelemetryEvents.FrameStats` / `TelemetryEvents.SessionEnd` | `record` | Eingebaute Ereignisse (Version 1). |
| `TelemetrySchemaValidator` | `final class` | Whitelist-/Typprüfung, Eindeutigkeit (Name, Version), JSON-Encoder (`#5823`). |
| `CrashReport` | `record` | Vollständiger Absturzbericht, Properties-Serialisierung, `isComplete`; `scriptStack` und `logTail` (`#5824`, `#5830`). |
| `CrashGrouping` | `final class` | Stacktrace-Fingerabdruck (SHA-256, 16 Hex) ohne Zeilennummern und Bibliotheksframes, Gruppierung (`#5832`). |
| `SymbolMappingStore` | `final class` | ProGuard-Mapping pro Build-ID speichern und Stacktraces deobfuskieren (`#5831`). |
| `CrashDialogModel` | `final class` | Absturzdialog-Zustand: Datenvorschau (Übertragungsbytes), Kommentar, Wahl `SEND`/`DISCARD` (`#5833`). |
| `CrashDialogModel.Choice` | `enum` | Nutzerwahl `SEND` (überträgt) oder `DISCARD` (überträgt nichts) (`#5833`). |
| `CrashReport.Kind` | `enum` | `UNCAUGHT_EXCEPTION`, `JVM_FATAL_ERROR`, `NATIVE_SIGNAL`, `UNKNOWN_TERMINATION`. |
| `CrashReporter` | `final class` | In-Prozess-Handler, Sitzungsdatei, Wächterstart, direkte `ScriptRuntime`-Anbindung (`attachScriptRuntime`), Sammeln/Upload ausstehender Berichte (`#5824`, `#5830`). |
| `CrashWatchdog` | `final class` | Wächterprozess (`main`), Auswertung nach Prozessende, hs_err-Parser (`#5824`). |
| `ModManifest` | `record` | `mod.toml`-Parser (TOML-Teilmenge) (`#5826`). |
| `ModManifest.Version` / `ModManifest.VersionRange` | `record` / `record` | SemVer `x.y.z`, Versionsbereich als Konjunktion von Bedingungen. |
| `ModManifestException` | `final class` | Geprüfte Ausnahme mit Datei:Zeile-Meldung (`#5826`). |
| `ModResolver` | `final class` | Abhängigkeitsprüfung und topologische Ladereihenfolge (`#5826`). |
| `ModResolver.Resolution` | `record` | Ladereihenfolge oder verständliche Probleme. |
| `VerifiedClock` | `final class` | Verifizierte Zeit aus Zeitstempel plus monotoner Uhr (`#5841`). |
| `LiveEventSchedule` / `LiveEventSchedule.Event` | `final class` / `record` | Ereigniskalender mit Start, Ende, Zeitzone (`#5841`). |
| `ModCapability` / `ModCapabilityException` | `enum` / `final class` | Deklarierte Mod-Fähigkeiten und Laufzeitfehler ohne sie (`#5843`). |
| `ModScriptRunner` / `ModScriptRunner.NetAccess` / `ModScriptRunner.FileAccess` | `final class` | vJava-Mods ohne Java-Blöcke mit fähigkeitsgeprüftem `net`/`fs` (`#5843`). |
| `InstalledMod` / `ModLibrary` | `record` / `final class` | Installierte Mods, Aktivierungszustand, Ladereihenfolge (`order`/`setOrder` als Wunsch, Abhängigkeiten gehen vor), Abgleich mit Anbietern. |
| `ModOverlay` | `final class` | Mods als VFS-Ebenen, Pfad-Umleitung für `TextureManager`, Änderungs-Listener für sofortige Aktualisierung (`#5844`). |
| `ModConflicts` / `ModConflicts.Conflict` / `ModConflicts.Kind` | `final class` / `record` / `enum` | Gleiche Datei oder gleicher Hook, gewinnende Ebene (`#5845`). |
| `ModProvider` / `ModListing` / `ModInstaller` | `interface` / `record` / `final class` | Gemeinsame Anbieter-Schnittstelle und gehärtete Paketinstallation (`#5847`, `#5848`). |
| `WorkshopUgc` / `SteamWorkshopProvider` | `interface` / `final class` | Steam-Workshop über UGC-SPI; kein nativer Adapter enthalten (`#5847`). |
| `ModIoProvider` | `final class` | mod.io-REST-Anbindung, nur gegen Loopback getestet (`#5848`). |
| `RemoteConfig` | `final class` | Ed25519-signierte Ferneinstellungen mit Rückfall auf Standardwerte (`#5827`). |
| `RemoteConfig.Status` / `RemoteConfig.Source` | `enum` / `@FunctionalInterface` | Ladeergebnis, Dokumentquelle-SPI. |
| `InstallationId` | `final class` | Rotierbare pseudonyme Installations-ID (zufällige UUID v4, persistiert, `reset()` ersetzt sie) (`#5828`). |
| `PrivacyRequests` | `final class` | Datenschutzanfragen über die Ingest-API: Export (Art. 15) und Löschung (Art. 17), beide direkt über `LiveOpsTransport`, bewusst ohne Einwilligungs-Schranke, nur für die eigene ID (`#5829`). |
| `TelemetryRecorder` | `final class` | Sendet Telemetrie nur über `ConsentGatedTransport` (Kategorie `TELEMETRY`), validiert per Schema, als NDJSON; optional mit pseudonymer `InstallationId` im Umschlag (außer `ChoiceSelected`) (`#5829`, `#5836`, `#5838`). |
| `TelemetryEvents.ChapterStep` | `enum` | Kapitelschritt `START`, `COMPLETE`, `ENDING` (`#5836`). |
| `TelemetryEvents.ChapterProgress` | `record` | Kapitelfortschritt für den Funnel, Version 1 (`#5836`). |
| `TelemetryEvents.ChoiceSelected` | `record` | Auswahl in einem Menü, nur `menuId` und `choiceIndex`, ohne Sitzungs- oder Installations-ID (`#5837`). |
| `TelemetryEvents.SessionPause` | `record` | Dauer einer Sitzungspause in Millisekunden (`#5838`). |
| `SessionTimer` | `final class` | Sitzungsdauer und Pausen über einen monotonen Takt, ohne Uhrzeit oder Ortszeit; `sessionMillis` zählt nur aktive Zeit (`#5838`). |
| `FrameHistogram` | `final class` | Lokales Frame-Zeit-Histogramm mit 24 Zweierpotenz-Buckets, Paket `frame_histogram` (`#5839`). |
| `SceneFrameTimes` | `final class` | Sammelt Histogramme je Szene und liefert nur deren Aggregat-Pakete (`#5839`). |
| `EventStore` | `interface` | Speicher für validierte Ingest-Zeilen mit Abfrage und Löschung nach `installationId` (`#5829`, `#5835`). |
| `EventStore.MemoryStore` / `EventStore.FileStore` | `final class` | Speicher im Arbeitsspeicher bzw. Datei mit atomarer Löschung nach ID (`#5829`, `#5835`). |
| `IngestPipeline` | `final class` | Validiert NDJSON-Ereignisse gegen die eingebauten Schemata (Name, Version, exakte Felder, Typen, Enum-Werte), speichert gültige Zeilen, pflegt das Dashboard-Aggregat und bedient Export/Löschung nach `installationId` (`#5829`, `#5835`, `#5837`, `#5838`). |
| `IngestPipeline.Result` | `record` | Anzahl gespeicherter und verworfener Zeilen (`#5835`). |
| `IngestServer` | `final class` | Selbst hostbarer Referenz-Ingest-Server nur auf Loopback mit `POST /v1/events`, `POST /v1/histograms`, `POST /privacy/export`, `POST /privacy/delete` und `GET /v1/dashboard`; Anfragekörper höchstens 64 KiB, ein Arbeitsthread (`#5829`, `#5835`). |
| `RemoteFlags` | `final class` | Verbindet `RemoteConfig` mit `flag("name")` der vJava-DSL; unbekannte Namen sind aus (`#5840`). |
| `ModCatalogEntry` | `record` | Mod-Browser-Eintrag: Installationsangebot (`ModListing`), Name, Bewertung 0–5, Größe, Kurztext (`#5849`). |
| `ModCatalog` | `interface` | Angebotsquelle des Mod-Browsers, austauschbar; öffnet selbst keine Verbindung (`#5849`). |
| `ModBrowser` | `final class` | Katalog, Installationsstatus und Installation, die danach die `ModOverlay` neu aufbaut, ohne Neustart (`#5849`). |
| `NewsItem` | `record` | Bereinigte Ankündigung aus dem Feed: Titel, Datum, Fließtext ohne Markup oder Verweise (`#5851`). |
| `NewsFeed` | `final class` | Ed25519-signierter Neuigkeiten-Feed mit Cache der signierten Hülle; Abruf über `ANNOUNCEMENTS`-Schranke, keine Bilder, keine Tracking-Pixel (`#5851`). |
| `ChapterProgressTracker` | `final class` | Bindet `ChapterProgress`-Ereignisse (`START`, `COMPLETE`, `ENDING`) an Labelwechsel und Skriptende der `ScriptRuntime` (`#5836`). |
| `ConsentAuditLog` / `ConsentAuditLog.Entry` | `final class` / `record` | Lokales Einwilligungsprotokoll mit Zeitstempel, Kategorie, Entscheidung und Datenschutztext-Version; erkennt notwendige Neueinwilligung bei Versionswechsel (`#5853`). |
| `AgeGateProfile` / `AgeGateProfile.CommunityFeature` | `final class` / `enum` | Altersabfrage mit konfigurierbarem Mindestalter und Jugendschutzprofil; sperrt optionale Datenübertragungen und Community-Funktionen unterhalb der Altersgrenze (`#5854`). |
| `ClientMetricsAggregator` | `final class` | Clientseitige Datenminimierung: verdichtet Zähler und Histogramme lokal in Minuten-Zeitfenstern (`60_000 ms`) ohne Sub-Minuten-Zeitstempel (`#5856`). |

## Öffentliche API-Signaturen

### `ConsentManager`, `ConsentGatedTransport`, `LiveOpsTransport`, `HttpLiveOpsTransport`
```java
public final class ConsentManager {
    public ConsentManager(int policyVersion)
    public synchronized void grant(ConsentCategory category, long nowMillis); public synchronized void revoke(ConsentCategory c)
    public synchronized void revokeAll(); public boolean isGranted(ConsentCategory c); public long grantedAtMillis(ConsentCategory c)
    public int policyVersion(); public void addListener(BiConsumer<ConsentCategory, Boolean> listener)
    public void save(Path file) throws IOException; public static ConsentManager load(Path file, int policyVersion)
}
public record LiveOpsRequest(ConsentCategory category, String path, byte[] body)
public interface LiveOpsTransport { byte[] exchange(LiveOpsRequest request) throws IOException; }
public final class HttpLiveOpsTransport implements LiveOpsTransport { public HttpLiveOpsTransport(URI baseUri, Duration timeout) }
public final class ConsentGatedTransport {
    public ConsentGatedTransport(ConsentManager consent, LiveOpsTransport delegate)
    public Optional<byte[]> exchange(LiveOpsRequest request) throws IOException   // leer = keine Zustimmung
    public long blockedRequests(); public long forwardedRequests()
}
```

### `TelemetrySchemaValidator`, `TelemetryEvents`
```java
public @interface TelemetrySchema { String name(); int version(); }
public final class TelemetrySchemaValidator {
    public static final Set<String> ALLOWED_FIELDS;
    public static List<String> validate(Class<?> type); public static List<String> validateAll(Collection<? extends Class<?>> types)
    public static byte[] encode(TelemetryEvent event)   // IllegalArgumentException bei Schemaverstoß
}
public final class TelemetryEvents { public static final List<Class<? extends TelemetryEvent>> BUILT_IN; }
```

### `CrashReporter`, `CrashWatchdog`, `CrashReport`
```java
public final class CrashReporter implements Thread.UncaughtExceptionHandler, AutoCloseable {
    public static final String REPORT_SUFFIX = ".report";
    public CrashReporter(Path crashDir); public static String errorFileJvmOption(Path crashDir)
    public synchronized void install() throws IOException; public Process startWatchdog() throws IOException
    public void uncaughtException(Thread thread, Throwable error); public CrashReport reportFor(Thread t, Throwable e)
    public Path writeReport(CrashReport report) throws IOException
    public synchronized void markCleanShutdown() throws IOException; public void close() throws IOException
    public static List<CrashReport> collectPendingReports(Path crashDir) throws IOException
    public static int uploadPending(Path crashDir, ConsentGatedTransport gate) throws IOException
    public long pid(); public Path crashDir()
}
public final class CrashWatchdog {
    public static void main(String[] args) throws Exception   // <pid> <crashDir> <workingDir>
    public static Optional<Path> afterExit(long pid, Path crashDir, Path workingDir) throws IOException
    public static CrashReport buildReport(long pid, Properties session, String errorLog)
}
public record CrashReport(long pid, Kind kind, String signal, long timestampMillis, String engineVersion,
        String javaVersion, String osName, String osArch, String threadName, String detail, String stackTrace) {
    public boolean isComplete(); public void writeTo(Path file) throws IOException
    public static CrashReport readFrom(Path file) throws IOException
}
```

### `ModManifest`, `ModResolver`
```java
public record ModManifest(String id, Version version, String name, Map<String, VersionRange> dependencies,
        Map<String, VersionRange> conflicts) {
    public static ModManifest parse(String source, String toml) throws ModManifestException
}
public final class ModResolver {
    public static final String MANIFEST_FILE = "mod.toml";
    public record Resolution(List<ModManifest> loadOrder, List<String> problems) { boolean ok(); }
    public static Resolution resolve(Collection<ModManifest> mods); public static Resolution resolveDirectory(Path modsRoot)
}
```

### `RemoteConfig`
```java
public final class RemoteConfig {
    public enum Status { DEFAULTS, APPLIED, MALFORMED, UNKNOWN_KEY, SIGNATURE_INVALID, NOT_YET_VALID, EXPIRED, ROLLBACK, FETCH_FAILED }
    @FunctionalInterface public interface Source { byte[] fetch() throws IOException; }
    public RemoteConfig(Map<String, PublicKey> trustedKeys, Map<String, Object> defaults)
    public synchronized Status load(byte[] document, long nowMillis); public Status loadFrom(Source source, long nowMillis)
    public Status status(); public boolean usingDefaults(); public Map<String, Object> snapshot()
    public int getInt(String k); public long getLong(String k); public double getDouble(String k)
    public boolean getBoolean(String k); public String getString(String k)
    public static byte[] signDocument(String payloadJson, String keyId, PrivateKey privateKey) throws GeneralSecurityException
    public static PublicKey publicKeyFromRaw(byte[] raw) throws GeneralSecurityException
}
```

## Architekturentscheidungen (ADR)

- Paketgrenzen und Dokumentationspflicht: [ADR-0005](../../../../../../docs/adr/0005-paketgrenzen-kernpakete-v2-v3.md)

# Package `de.swfdtf.lsp` — AGENT_CONTEXT

## Zweck des Pakets
Sprachserver-Infrastruktur für vJava (P0-Welle 7, `#5222`, `#5225`): ein eigenständiger LSP-3.17-Server
(`VJavaLanguageServer`) über JSON-RPC 2.0 mit LSP-Basisprotokoll-Framing (`JsonRpcConnection`, `Content-Length`)
und austauschbarem Transport (`LspTransport`: stdio, TCP-Socket, beliebige Streams). Statt LSP4J (wäre eine neue
Abhängigkeit) wird das Protokoll mit reinem Java plus dem vorhandenen Gson umgesetzt. Analysen laufen über die
Salsa-artige `AnalysisDatabase`: Dateitexte sind revisionierte Eingaben, abgeleitete Abfragen (Parse, Modulindex,
Modulschnittstelle, Symbole, Typen, Diagnosen) werden memoisiert, ihre Abhängigkeiten automatisch aufgezeichnet und
bei Änderungen lazy mit „Early Cutoff“ (Zurückdatieren unveränderter Ergebnisse) invalidiert; jeder Zugriff landet
im Query-Trace. Typabfragen einer Datei prüfen nur gegen die *Schnittstellen* ihrer Importe — eine Rumpfänderung
invalidiert daher keine Typabfragen anderer Dateien.

Start: `java -cp … de.swfdtf.lsp.VJavaLanguageServer [--stdio | --socket <port> | --connect <host>:<port>]`.

## Abhängigkeiten zu anderen `de.swfdtf.*`-Paketen
- `de.swfdtf.parser` (`VJavaAst`, `VJavaCoreAst`, `VJavaCoreParser`, `VJavaCstNodes`, `VJavaCstParser`, `VJavaDiagnostic`, `VJavaModuleSystem`, `VJavaParseException`, `VJavaParser`, `VJavaSyntaxTree`, `VJavaTypeChecker`)
- Externe Bibliotheken: Gson (bereits vorhanden) für JSON; JDK `java.net` für den Socket-Transport.

## Enthaltene Typen

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `VJavaLanguageServer` | `final class` | LSP-3.17-Server: Lebenszyklus (`initialize`/`initialized`/`shutdown`/`exit`, `-32002` vor Init, `-32600` nach Shutdown, Exit-Code 0/1), Capability-Aushandlung (UTF-16, Workspace-Folder, hierarchische Symbole, versionierte Diagnosen), inkrementelle Textsynchronisation, `publishDiagnostics`, `documentSymbol`, Workspace-Folder-Verwaltung inkl. Indizierung (`#5222`). |
| `VJavaLanguageServer.State` | `enum` | `UNINITIALIZED`, `RUNNING`, `SHUTDOWN`, `EXITED`. |
| `VJavaLanguageServer.WorkspaceFolder` | `record` | Workspace-Folder (`uri`, `name`). |
| `JsonRpcConnection` | `final class` | JSON-RPC-2.0 mit `Content-Length`-Framing über Byte-Streams: `read`, `write`, `request`, `notify`, `respond`, `error`, Fehlercodes. |
| `JsonRpcConnection.Message` | `record` | Gelesene Nachricht (`json` oder `parseError`). |
| `LspTransport` | `interface` | Transport-SPI (`input`, `output`, `close`) mit Fabriken `of`, `stdio`, `socket`, `connect`, `accept`. |
| `LspTransport.StreamTransport` | `final class` | Stream-basierte Referenz-Implementierung (optional mit Socket). |
| `AnalysisDatabase` | `final class` | Salsa-artige Query-Engine: `setFileText`, `applyEdit` (inkrementeller CST), `removeFile`, Abfragen `parse`, `moduleIndex`, `moduleInterface`, `symbols`, `types`, `diagnostics`, Query-Trace (`trace`, `traceSince`, `clearTrace`) (`#5225`). |
| `AnalysisDatabase.QueryKind` | `enum` | `TEXT`, `FILE_SET` (Eingaben), `PARSE`, `MODULE_INDEX`, `MODULE_INTERFACE`, `SYMBOLS`, `TYPES`, `DIAGNOSTICS`. |
| `AnalysisDatabase.EventKind` | `enum` | Trace-Ereignis: `CACHED`, `VALIDATED`, `BACKDATED`, `EXECUTED`. |
| `AnalysisDatabase.QueryKey` | `record` | Abfrageschlüssel (`kind`, `file`). |
| `AnalysisDatabase.QueryEvent` | `record` | Trace-Eintrag (`revision`, `key`, `kind`). |
| `AnalysisDatabase.Severity` | `enum` | `ERROR`, `WARNING`. |
| `AnalysisDatabase.Diagnostic` | `record` | Diagnose (`severity`, `code`, `message`, 1-basiert `line`/`column`). |
| `AnalysisDatabase.ParsedFile` | `record` | CST (`VJavaSyntaxTree`), Kern-AST oder `null`, Syntaxdiagnosen. |
| `AnalysisDatabase.ModuleInterface` | `record` | Schnittstelle einer Datei (Modul, Importe, positionsfreier Fingerabdruck, Stellvertreter-Einheit); Gleichheit ohne Stellvertreter. |
| `AnalysisDatabase.Symbol` | `record` | Dokumentsymbol (`name`, `kind`, `line`, `column`). |
| `AnalysisDatabase.TypeInfo` | `record` | Typen der Top-Level-Namen und Typdiagnosen einer Datei. |

## Öffentliche API-Signaturen

### `VJavaLanguageServer`
```java
public final class VJavaLanguageServer {
    public static final String NAME; public static final String VERSION;
    public enum State { UNINITIALIZED, RUNNING, SHUTDOWN, EXITED }
    public record WorkspaceFolder(String uri, String name)
    public VJavaLanguageServer()
    public VJavaLanguageServer(AnalysisDatabase db)
    public static void main(String[] args) throws IOException
    public AnalysisDatabase database()
    public synchronized State state()
    public synchronized List<WorkspaceFolder> workspaceFolders()
    public synchronized boolean initializedNotified()
    public synchronized JsonObject serverCapabilities()
    public int run(LspTransport transport) throws IOException
}
```

### `JsonRpcConnection`
```java
public final class JsonRpcConnection implements AutoCloseable {
    public static final int PARSE_ERROR, INVALID_REQUEST, METHOD_NOT_FOUND, INVALID_PARAMS, INTERNAL_ERROR, SERVER_NOT_INITIALIZED;
    public record Message(JsonObject json, String parseError)
    public JsonRpcConnection(InputStream in, OutputStream out)
    public Message read() throws IOException
    public synchronized void write(JsonObject message) throws IOException
    public void request(int id, String method, JsonElement params) throws IOException
    public void notify(String method, JsonElement params) throws IOException
    public void respond(JsonElement id, JsonElement result) throws IOException
    public void error(JsonElement id, int code, String message) throws IOException
    public void close() throws IOException
}
```

### `LspTransport`
```java
public interface LspTransport extends AutoCloseable {
    InputStream input(); OutputStream output(); void close() throws IOException;
    static LspTransport of(InputStream in, OutputStream out)
    static LspTransport stdio()
    static LspTransport socket(Socket socket) throws IOException
    static LspTransport connect(String host, int port) throws IOException
    static LspTransport accept(ServerSocket server) throws IOException
}
```

### `AnalysisDatabase`
```java
public final class AnalysisDatabase {
    public enum QueryKind { TEXT, FILE_SET, PARSE, MODULE_INDEX, MODULE_INTERFACE, SYMBOLS, TYPES, DIAGNOSTICS }
    public enum EventKind { CACHED, VALIDATED, BACKDATED, EXECUTED }
    public enum Severity { ERROR, WARNING }
    public record QueryKey(QueryKind kind, String file)
    public record QueryEvent(long revision, QueryKey key, EventKind kind)
    public record Diagnostic(Severity severity, String code, String message, int line, int column)
    public record ParsedFile(String file, VJavaSyntaxTree syntax, VJavaCoreAst.ModuleUnit unit, List<Diagnostic> diagnostics)
    public record ModuleInterface(String module, List<String> imports, String fingerprint, VJavaCoreAst.ModuleUnit stub)
    public record Symbol(String name, String kind, int line, int column)
    public record TypeInfo(String module, Map<String, String> types, List<Diagnostic> diagnostics)
    public AnalysisDatabase()
    public synchronized boolean setFileText(String file, String text)
    public synchronized void applyEdit(String file, VJavaSyntaxTree.Edit edit)
    public synchronized void removeFile(String file)
    public synchronized String fileText(String file)
    public synchronized Set<String> files()
    public synchronized long revision()
    public synchronized ParsedFile parse(String file)
    public synchronized Map<String, String> moduleIndex()
    public synchronized ModuleInterface moduleInterface(String file)
    public synchronized List<Symbol> symbols(String file)
    public synchronized TypeInfo types(String file)
    public synchronized List<Diagnostic> diagnostics(String file)
    public synchronized List<QueryEvent> trace()
    public synchronized List<QueryEvent> traceSince(int mark)
    public synchronized void clearTrace()
}
```

package de.swfdtf.lsp;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import java.io.ByteArrayOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * JSON-RPC-2.0-Verbindung mit LSP-Basisprotokoll-Framing ({@code Content-Length}-Header, {@code \r\n\r\n},
 * UTF-8-JSON-Rumpf) über beliebige Byte-Streams ({@code #5222}).
 *
 * <p>Reines Java plus Gson; Schreiben ist synchronisiert, Lesen erfolgt von genau einem Thread.</p>
 */
public final class JsonRpcConnection implements AutoCloseable {

    /** JSON-RPC: ungültiges JSON. */
    public static final int PARSE_ERROR = -32700;
    /** JSON-RPC: ungültige Anfrage. */
    public static final int INVALID_REQUEST = -32600;
    /** JSON-RPC: unbekannte Methode. */
    public static final int METHOD_NOT_FOUND = -32601;
    /** JSON-RPC: ungültige Parameter. */
    public static final int INVALID_PARAMS = -32602;
    /** JSON-RPC: interner Fehler. */
    public static final int INTERNAL_ERROR = -32603;
    /** LSP: Server noch nicht initialisiert. */
    public static final int SERVER_NOT_INITIALIZED = -32002;
    /** LSP: Anfrage per {@code $/cancelRequest} abgebrochen ({@code #5261}). */
    public static final int REQUEST_CANCELLED = -32800;

    private static final Gson GSON = new GsonBuilder().serializeNulls().disableHtmlEscaping().create();

    private final InputStream in;
    private final OutputStream out;

    /**
     * Gelesene Nachricht.
     *
     * @param json       Nachrichtenobjekt oder {@code null} bei Parse-Fehler
     * @param parseError Fehlermeldung bei ungültigem JSON, sonst {@code null}
     */
    public record Message(JsonObject json, String parseError) {
    }

    /**
     * Erzeugt eine Verbindung.
     *
     * @param in  Eingabestrom
     * @param out Ausgabestrom
     */
    public JsonRpcConnection(InputStream in, OutputStream out) {
        this.in = in;
        this.out = out;
    }

    /**
     * Liest die nächste Nachricht.
     *
     * @return Nachricht oder {@code null} am Stromende
     * @throws IOException bei Lesefehlern oder fehlerhaftem Header
     */
    public Message read() throws IOException {
        int length = -1;
        while (true) {
            String header = readHeaderLine();
            if (header == null) {
                return null;
            }
            if (header.isEmpty()) {
                if (length >= 0) {
                    break;
                }
                continue;
            }
            int colon = header.indexOf(':');
            if (colon > 0 && header.substring(0, colon).trim().toLowerCase(Locale.ROOT).equals("content-length")) {
                try {
                    length = Integer.parseInt(header.substring(colon + 1).trim());
                } catch (NumberFormatException e) {
                    throw new IOException("Ungültiger Content-Length-Header: " + header, e);
                }
            }
        }
        byte[] body = in.readNBytes(length);
        if (body.length < length) {
            throw new EOFException("Nachricht abgeschnitten");
        }
        String text = new String(body, StandardCharsets.UTF_8);
        try {
            JsonElement e = JsonParser.parseString(text);
            if (!e.isJsonObject()) {
                return new Message(null, "JSON-Objekt erwartet");
            }
            return new Message(e.getAsJsonObject(), null);
        } catch (JsonParseException e) {
            return new Message(null, String.valueOf(e.getMessage()));
        }
    }

    private String readHeaderLine() throws IOException {
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        while (true) {
            int b = in.read();
            if (b < 0) {
                return buf.size() == 0 ? null : buf.toString(StandardCharsets.US_ASCII);
            }
            if (b == '\n') {
                String line = buf.toString(StandardCharsets.US_ASCII);
                return line.endsWith("\r") ? line.substring(0, line.length() - 1) : line;
            }
            buf.write(b);
        }
    }

    /**
     * Schreibt eine Nachricht mit {@code Content-Length}-Header.
     *
     * @param message Nachrichtenobjekt (ohne {@code jsonrpc} wird {@code "2.0"} ergänzt)
     * @throws IOException bei Schreibfehlern
     */
    public synchronized void write(JsonObject message) throws IOException {
        if (!message.has("jsonrpc")) {
            message.addProperty("jsonrpc", "2.0");
        }
        byte[] body = GSON.toJson(message).getBytes(StandardCharsets.UTF_8);
        out.write(("Content-Length: " + body.length + "\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
        out.write(body);
        out.flush();
    }

    /**
     * Sendet eine Anfrage.
     *
     * @param id     Anfrage-ID
     * @param method Methode
     * @param params Parameter oder {@code null}
     * @throws IOException bei Schreibfehlern
     */
    public void request(int id, String method, JsonElement params) throws IOException {
        JsonObject m = new JsonObject();
        m.addProperty("jsonrpc", "2.0");
        m.addProperty("id", id);
        m.addProperty("method", method);
        if (params != null) {
            m.add("params", params);
        }
        write(m);
    }

    /**
     * Sendet eine Benachrichtigung.
     *
     * @param method Methode
     * @param params Parameter oder {@code null}
     * @throws IOException bei Schreibfehlern
     */
    public void notify(String method, JsonElement params) throws IOException {
        JsonObject m = new JsonObject();
        m.addProperty("jsonrpc", "2.0");
        m.addProperty("method", method);
        if (params != null) {
            m.add("params", params);
        }
        write(m);
    }

    /**
     * Sendet eine Erfolgsantwort.
     *
     * @param id     Anfrage-ID
     * @param result Ergebnis ({@code null} wird als JSON-{@code null} gesendet)
     * @throws IOException bei Schreibfehlern
     */
    public void respond(JsonElement id, JsonElement result) throws IOException {
        JsonObject m = new JsonObject();
        m.addProperty("jsonrpc", "2.0");
        m.add("id", id);
        m.add("result", result == null ? JsonNull.INSTANCE : result);
        write(m);
    }

    /**
     * Sendet eine Fehlerantwort.
     *
     * @param id      Anfrage-ID ({@code null} → JSON-{@code null})
     * @param code    Fehlercode
     * @param message Meldung
     * @throws IOException bei Schreibfehlern
     */
    public void error(JsonElement id, int code, String message) throws IOException {
        JsonObject m = new JsonObject();
        m.addProperty("jsonrpc", "2.0");
        m.add("id", id == null ? JsonNull.INSTANCE : id);
        JsonObject err = new JsonObject();
        err.addProperty("code", code);
        err.addProperty("message", message);
        m.add("error", err);
        write(m);
    }

    @Override
    public void close() throws IOException {
        try {
            in.close();
        } finally {
            out.close();
        }
    }
}

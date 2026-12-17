package de.swfdtf.liveops;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.GeneralSecurityException;
import java.security.PublicKey;
import java.security.Signature;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Signierter Neuigkeiten-Feed mit lokalem Cache ({@code #5851}).
 *
 * <p>Das Dokument hat dieselbe Hülle wie {@link RemoteConfig}: {@code {"keyId", "payload", "signature"}} mit
 * Ed25519 über die Nutzlast-Bytes. Nur ein gültig signiertes Dokument wird angezeigt. Der Cache speichert die
 * signierte Hülle und prüft sie beim Laden erneut, sodass eine manipulierte Cache-Datei nicht angezeigt wird. Ein
 * ungültiges Dokument überschreibt einen gültigen Cache nicht.</p>
 *
 * <p>Der Feed lädt keine Bilder und folgt keinen Verweisen, damit es keine Tracking-Pixel gibt. Die Abfrage läuft
 * über {@link ConsentGatedTransport} mit der Kategorie {@link ConsentCategory#ANNOUNCEMENTS}; ohne Zustimmung wird
 * nur der Cache gelesen.</p>
 */
public final class NewsFeed {

    /** Größenlimit des signierten Dokuments in Bytes. */
    public static final int MAX_ENVELOPE_BYTES = 256 * 1024;
    /** Höchstzahl übernommener Einträge. */
    public static final int MAX_ITEMS = 50;
    /** Höchstlänge einer Überschrift in Zeichen. */
    public static final int MAX_TITLE_CHARS = 200;
    /** Höchstlänge eines Fließtextes in Zeichen. */
    public static final int MAX_BODY_CHARS = 2000;

    private static final int MAX_ID_CHARS = 64;
    private static final int MAX_DATE_CHARS = 40;
    private static final String FEED_FILE = "news-feed.json";

    private final Map<String, PublicKey> trustedKeys;
    private final Path cacheFile;

    /**
     * Erzeugt den Feed.
     *
     * @param trustedKeys vertrauenswürdige Ed25519-Schlüssel nach Schlüssel-ID
     * @param cacheDirectory Verzeichnis für den lokalen Cache
     */
    public NewsFeed(Map<String, PublicKey> trustedKeys, Path cacheDirectory) {
        this.trustedKeys = Map.copyOf(Objects.requireNonNull(trustedKeys, "trustedKeys"));
        this.cacheFile = Objects.requireNonNull(cacheDirectory, "cacheDirectory").resolve(FEED_FILE);
    }

    /**
     * Prüft ein signiertes Dokument und liefert die bereinigten Einträge. Jeder Fehler ergibt leer.
     *
     * @param envelope signiertes Dokument
     * @return Einträge, wenn Signatur und Format gültig sind; sonst leer
     */
    public Optional<List<NewsItem>> parse(byte[] envelope) {
        if (envelope == null || envelope.length == 0 || envelope.length > MAX_ENVELOPE_BYTES) {
            return Optional.empty();
        }
        try {
            JsonObject document = JsonParser.parseString(new String(envelope, StandardCharsets.UTF_8))
                    .getAsJsonObject();
            PublicKey key = trustedKeys.get(document.get("keyId").getAsString());
            byte[] payload = Base64.getDecoder().decode(document.get("payload").getAsString());
            byte[] signature = Base64.getDecoder().decode(document.get("signature").getAsString());
            if (key == null || !verify(key, payload, signature)) {
                return Optional.empty();
            }
            return Optional.of(items(payload));
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    /**
     * Liest den Cache und prüft die Signatur erneut.
     *
     * @return Einträge des Caches, leer wenn kein gültiger Cache vorliegt
     * @throws IOException bei Lesefehlern
     */
    public List<NewsItem> loadCached() throws IOException {
        if (!Files.isRegularFile(cacheFile) || Files.size(cacheFile) > MAX_ENVELOPE_BYTES) {
            return List.of();
        }
        return parse(Files.readAllBytes(cacheFile)).orElse(List.of());
    }

    /**
     * Holt den Feed über die Einwilligungs-Schranke. Ist ein neues Dokument gültig, wird es zwischengespeichert und
     * angezeigt; sonst bleibt der bisherige Cache erhalten.
     *
     * @param gate Einwilligungs-Schranke für {@link ConsentCategory#ANNOUNCEMENTS}
     * @param path Feed-Pfad am Dienst
     * @return angezeigte Einträge
     * @throws IOException bei Netz- oder Schreibfehlern
     */
    public synchronized List<NewsItem> refresh(ConsentGatedTransport gate, String path) throws IOException {
        Optional<byte[]> response = gate.exchange(new LiveOpsRequest(ConsentCategory.ANNOUNCEMENTS, path,
                new byte[0]));
        if (response.isPresent()) {
            Optional<List<NewsItem>> items = parse(response.get());
            if (items.isPresent()) {
                writeCache(response.get());
                return items.get();
            }
        }
        return loadCached();
    }

    private void writeCache(byte[] envelope) throws IOException {
        Path parent = cacheFile.toAbsolutePath().getParent();
        Files.createDirectories(parent);
        Path temp = Files.createTempFile(parent, "news-", ".tmp");
        try {
            Files.write(temp, envelope);
            Files.move(temp, cacheFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    private static boolean verify(PublicKey key, byte[] payload, byte[] signature) {
        try {
            Signature sig = Signature.getInstance("Ed25519");
            sig.initVerify(key);
            sig.update(payload);
            return sig.verify(signature);
        } catch (GeneralSecurityException e) {
            return false;
        }
    }

    private static List<NewsItem> items(byte[] payload) {
        JsonObject body = JsonParser.parseString(new String(payload, StandardCharsets.UTF_8)).getAsJsonObject();
        JsonArray array = body.getAsJsonArray("items");
        List<NewsItem> result = new ArrayList<>();
        for (JsonElement element : array) {
            if (result.size() >= MAX_ITEMS) {
                break;
            }
            JsonObject item = element.getAsJsonObject();
            String id = plain(text(item, "id"), MAX_ID_CHARS);
            String title = plain(text(item, "title"), MAX_TITLE_CHARS);
            if (id.isEmpty() || title.isEmpty()) {
                continue;
            }
            result.add(new NewsItem(id, title, plain(text(item, "date"), MAX_DATE_CHARS),
                    plain(text(item, "body"), MAX_BODY_CHARS)));
        }
        return List.copyOf(result);
    }

    private static String text(JsonObject object, String key) {
        JsonElement value = object.get(key);
        return value != null && value.isJsonPrimitive() ? value.getAsString() : "";
    }

    /**
     * Entfernt Markup (auch unvollständiges wie {@code <img src=...}) und Verweise, normalisiert Leerraum und kürzt.
     *
     * @param raw Rohtext
     * @param maxChars Höchstlänge
     * @return Klartext
     */
    static String plain(String raw, int maxChars) {
        String cleaned = raw.replaceAll("<[^>]*>?", " ")
                .replaceAll("(?i)(?:[a-z][a-z0-9+.-]*:)?//\\S*|www\\.\\S*", " ")
                .replaceAll("\\s+", " ")
                .trim();
        return cleaned.length() > maxChars ? cleaned.substring(0, maxChars) : cleaned;
    }
}

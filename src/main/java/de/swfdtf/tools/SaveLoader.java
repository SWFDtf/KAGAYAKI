package de.swfdtf.tools;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.google.gson.Strictness;
import com.google.gson.reflect.TypeToken;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import de.swfdtf.core.SaveCorruptionException;
import de.swfdtf.state.HistoryLog;
import de.swfdtf.state.KStateV2Codec;
import de.swfdtf.state.SaveManager;
import de.swfdtf.state.SaveSlotData;
import de.swfdtf.state.SaveValueCodec;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.zip.GZIPInputStream;

/**
 * Gehärteter Spielstand-Lader ({@code #3263}), der korrupte Binär- ({@code KST2}) und GZIP-JSON-Spielstände
 * ({@code .ksav}) mit Größen-, Tiefen-, Format- und Zahlenbereichsprüfungen lädt und bei jedem Defekt
 * kontrolliert eine {@link SaveCorruptionException} wirft.
 */
public final class SaveLoader {

    /** Maximale Rohgröße eines {@code .ksav}-Spielstands in Byte. */
    public static final int MAX_RAW_BYTES = 16 * 1024 * 1024;

    /** Maximale entpackte JSON-Größe eines {@code .ksav}-Spielstands in Byte (Zip-Bomb-Schutz). */
    public static final int MAX_DECOMPRESSED_BYTES = 32 * 1024 * 1024;

    /** Maximale Verschachtelungstiefe von JSON-Objekten/-Arrays. */
    public static final int MAX_JSON_DEPTH = 64;

    /** Maximale Größe eines binären {@code KST2}-Containers in Byte. */
    public static final int MAX_BINARY_BYTES = 32 * 1024 * 1024;

    private static final int EXPECTED_FORMAT_VERSION = 1;
    private static final Type HISTORY_LIST_TYPE = new TypeToken<List<HistoryLog.HistoryEntry>>() { }.getType();
    private static final Type SAVED_MOD_LIST_TYPE = new TypeToken<List<SaveSlotData.SavedMod>>() { }.getType();
    private static final Gson GSON = SaveValueCodec.createGson(false);

    private SaveLoader() {
    }

    /**
     * Lädt einen GZIP-JSON-Spielstand ({@code .ksav}) aus einem Byte-Array.
     *
     * @param rawBytes komprimierte Spielstand-Bytes
     * @return dekodierter Spielstand
     * @throws SaveCorruptionException bei leerem, abgeschnittenem, manipuliertem oder ungültigem Spielstand
     */
    public static SaveSlotData loadKsav(byte[] rawBytes) {
        return loadKsav(rawBytes, null);
    }

    /**
     * Lädt einen GZIP-JSON-Spielstand ({@code .ksav}) aus einem Byte-Array mit optionalem Benutzer-ClassLoader.
     *
     * @param rawBytes                komprimierte Spielstand-Bytes
     * @param optionalUserClassLoader optionaler ClassLoader für benutzerdefinierte Typen (darf {@code null} sein)
     * @return dekodierter Spielstand
     * @throws SaveCorruptionException bei leerem, abgeschnittenem, manipuliertem oder ungültigem Spielstand
     */
    public static SaveSlotData loadKsav(byte[] rawBytes, ClassLoader optionalUserClassLoader) {
        if (rawBytes == null || rawBytes.length == 0) {
            throw new SaveCorruptionException("Spielstand ist leer");
        }
        if (rawBytes.length > MAX_RAW_BYTES) {
            throw new SaveCorruptionException("Spielstand überschreitet Größenlimit: " + rawBytes.length);
        }
        if (rawBytes.length < 2 || (rawBytes[0] & 0xFF) != 0x1F || (rawBytes[1] & 0xFF) != 0x8B) {
            throw new SaveCorruptionException("Ungültiger GZIP-Header im Spielstand");
        }
        String json = decompressBounded(rawBytes);
        return parseKsavJson(json, optionalUserClassLoader);
    }

    /**
     * Lädt einen GZIP-JSON-Spielstand ({@code .ksav}) aus einer Datei.
     *
     * @param file Pfad zur {@code .ksav}-Datei
     * @return dekodierter Spielstand
     * @throws SaveCorruptionException bei fehlender, unlesbarer oder korrupter Datei
     */
    public static SaveSlotData loadKsav(Path file) {
        return loadKsav(file, null);
    }

    /**
     * Lädt einen GZIP-JSON-Spielstand ({@code .ksav}) aus einer Datei mit optionalem Benutzer-ClassLoader.
     *
     * @param file                    Pfad zur {@code .ksav}-Datei
     * @param optionalUserClassLoader optionaler ClassLoader für benutzerdefinierte Typen (darf {@code null} sein)
     * @return dekodierter Spielstand
     * @throws SaveCorruptionException bei fehlender, unlesbarer oder korrupter Datei
     */
    public static SaveSlotData loadKsav(Path file, ClassLoader optionalUserClassLoader) {
        if (file == null) {
            throw new SaveCorruptionException("Spielstandpfad ist null");
        }
        try {
            long size = Files.size(file);
            if (size <= 0 || size > MAX_RAW_BYTES) {
                throw new SaveCorruptionException("Ungültige Dateigröße: " + size);
            }
            return loadKsav(Files.readAllBytes(file), optionalUserClassLoader);
        } catch (SaveCorruptionException ex) {
            throw ex;
        } catch (IOException | RuntimeException ex) {
            throw new SaveCorruptionException("Spielstand nicht lesbar: " + ex.getMessage(), ex);
        }
    }

    /**
     * Lädt einen Spielstand über {@link SaveManager} und prüft dabei auch eine vorhandene {@code .bak}-Sicherung.
     *
     * @param manager                 SaveManager mit Speicherverzeichnis
     * @param slotId                  Slot-Kennung
     * @param optionalUserClassLoader optionaler ClassLoader für benutzerdefinierte Typen (darf {@code null} sein)
     * @return dekodierter Spielstand
     * @throws SaveCorruptionException wenn Slot-ID ungültig oder Primär- und Sicherungsdatei korrupt sind
     */
    public static SaveSlotData loadSlot(
            SaveManager manager,
            String slotId,
            ClassLoader optionalUserClassLoader
    ) {
        Objects.requireNonNull(manager, "manager must not be null");
        if (slotId == null || slotId.isBlank() || slotId.contains("..")
                || slotId.contains("/") || slotId.contains("\\")) {
            throw new SaveCorruptionException("Ungültige Slot-ID: " + slotId);
        }
        Path primary = manager.getSavesDir().resolve(slotId.trim() + SaveManager.SAVE_EXTENSION).normalize();
        Path backup = primary.resolveSibling(primary.getFileName() + SaveManager.BACKUP_EXTENSION);
        if (!primary.getParent().equals(manager.getSavesDir())) {
            throw new SaveCorruptionException("Slot-ID verlässt das Save-Verzeichnis: " + slotId);
        }
        try {
            return loadKsav(primary, optionalUserClassLoader);
        } catch (SaveCorruptionException primaryEx) {
            if (Files.isRegularFile(backup)) {
                try {
                    return loadKsav(backup, optionalUserClassLoader);
                } catch (SaveCorruptionException backupEx) {
                    primaryEx.addSuppressed(backupEx);
                }
            }
            throw primaryEx;
        }
    }

    /**
     * Parst und validiert ein rohes {@code .ksav}-JSON-Dokument (z. B. aus Fuzzing-Tests).
     *
     * @param json                    UTF-8-JSON-String
     * @param optionalUserClassLoader optionaler ClassLoader für benutzerdefinierte Typen (darf {@code null} sein)
     * @return dekodierter Spielstand
     * @throws SaveCorruptionException bei Syntax-, Tiefen-, Typ- oder Zahlenbereichsfehlern
     */
    public static SaveSlotData parseKsavJson(String json, ClassLoader optionalUserClassLoader) {
        if (json == null || json.isBlank()) {
            throw new SaveCorruptionException("JSON-Spielstand ist leer");
        }
        if (json.length() > MAX_DECOMPRESSED_BYTES) {
            throw new SaveCorruptionException("JSON-Spielstand überschreitet Größenlimit: " + json.length());
        }
        JsonElement rootElement = parseStrictBoundedJson(json);
        if (!rootElement.isJsonObject()) {
            throw new SaveCorruptionException("Spielstand-Wurzel muss ein JSON-Objekt sein");
        }
        JsonObject root = rootElement.getAsJsonObject();
        validateFormatVersion(root);
        validateFiniteNumbers(root, 0);

        try {
            SaveSlotData.SaveMetadata metadata = null;
            if (root.has("metadata") && !root.get("metadata").isJsonNull()) {
                if (!root.get("metadata").isJsonObject()) {
                    throw new SaveCorruptionException("metadata muss ein JSON-Objekt sein");
                }
                metadata = GSON.fromJson(root.get("metadata"), SaveSlotData.SaveMetadata.class);
                validateMetadata(metadata);
            }

            Map<String, Object> variables = Map.of();
            if (root.has("variables") && !root.get("variables").isJsonNull()) {
                if (!root.get("variables").isJsonObject()) {
                    throw new SaveCorruptionException("variables muss ein JSON-Objekt sein");
                }
                variables = SaveValueCodec.decodeMap(root.getAsJsonObject("variables"), optionalUserClassLoader);
            }

            SaveSlotData.SavedScriptPosition scriptPos = null;
            if (root.has("scriptPosition") && !root.get("scriptPosition").isJsonNull()) {
                if (!root.get("scriptPosition").isJsonObject()) {
                    throw new SaveCorruptionException("scriptPosition muss ein JSON-Objekt sein");
                }
                scriptPos = GSON.fromJson(root.get("scriptPosition"), SaveSlotData.SavedScriptPosition.class);
                if (scriptPos != null && scriptPos.statementIndex() < 0) {
                    throw new SaveCorruptionException("statementIndex darf nicht negativ sein");
                }
            }

            List<HistoryLog.HistoryEntry> history = List.of();
            if (root.has("historyEntries") && !root.get("historyEntries").isJsonNull()) {
                if (!root.get("historyEntries").isJsonArray()) {
                    throw new SaveCorruptionException("historyEntries muss ein JSON-Array sein");
                }
                history = GSON.fromJson(root.get("historyEntries"), HISTORY_LIST_TYPE);
            }

            SaveSlotData.SavedVoiceBookmark voiceBookmark = null;
            if (root.has("voiceBookmark") && !root.get("voiceBookmark").isJsonNull()) {
                if (!root.get("voiceBookmark").isJsonObject()) {
                    throw new SaveCorruptionException("voiceBookmark muss ein JSON-Objekt sein");
                }
                voiceBookmark = GSON.fromJson(root.get("voiceBookmark"), SaveSlotData.SavedVoiceBookmark.class);
            }

            List<SaveSlotData.SavedMod> activeMods = List.of();
            if (root.has("activeMods") && !root.get("activeMods").isJsonNull()) {
                if (!root.get("activeMods").isJsonArray()) {
                    throw new SaveCorruptionException("activeMods muss ein JSON-Array sein");
                }
                activeMods = GSON.fromJson(root.get("activeMods"), SAVED_MOD_LIST_TYPE);
            }

            String journal = "";
            if (root.has("journal") && !root.get("journal").isJsonNull()) {
                if (!root.get("journal").isJsonPrimitive()
                        || !root.getAsJsonPrimitive("journal").isString()) {
                    throw new SaveCorruptionException("journal muss ein String sein");
                }
                journal = root.get("journal").getAsString();
            }

            return new SaveSlotData(metadata, variables, scriptPos, history, voiceBookmark, activeMods, journal);
        } catch (SaveCorruptionException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new SaveCorruptionException("Korrupter JSON-Spielstand: " + ex.getMessage(), ex);
        }
    }

    /**
     * Dekodiert einen binären {@code KST2}-Container über {@link KStateV2Codec} und wandelt jeden Header- oder
     * Payload-Fehler in eine {@link SaveCorruptionException} um.
     *
     * @param rawBytes binärer {@code KST2}-Container
     * @return dekodierter Snapshot
     * @throws SaveCorruptionException bei leerem, abgeschnittenem, manipuliertem oder zu großem Container
     */
    public static KStateV2Codec.Snapshot loadBinaryKStateV2(byte[] rawBytes) {
        if (rawBytes == null || rawBytes.length == 0) {
            throw new SaveCorruptionException("Binärer Spielstand ist leer");
        }
        if (rawBytes.length > MAX_BINARY_BYTES) {
            throw new SaveCorruptionException("Binärer Spielstand überschreitet Größenlimit: " + rawBytes.length);
        }
        try {
            return new KStateV2Codec().decode(rawBytes);
        } catch (RuntimeException ex) {
            throw new SaveCorruptionException("Korrupter KST2-Spielstand: " + ex.getMessage(), ex);
        }
    }

    private static String decompressBounded(byte[] rawBytes) {
        try (InputStream gzip = new GZIPInputStream(new ByteArrayInputStream(rawBytes));
                ByteArrayOutputStream out = new ByteArrayOutputStream(Math.min(rawBytes.length * 2, 65536))) {
            byte[] buf = new byte[8192];
            int total = 0;
            int read;
            while ((read = gzip.read(buf)) >= 0) {
                total += read;
                if (total > MAX_DECOMPRESSED_BYTES) {
                    throw new SaveCorruptionException(
                            "Entpackter Spielstand überschreitet Limit von " + MAX_DECOMPRESSED_BYTES + " Bytes");
                }
                out.write(buf, 0, read);
            }
            return out.toString(StandardCharsets.UTF_8);
        } catch (SaveCorruptionException ex) {
            throw ex;
        } catch (IOException | RuntimeException ex) {
            throw new SaveCorruptionException("Korrupter GZIP-Stream: " + ex.getMessage(), ex);
        }
    }

    private static JsonElement parseStrictBoundedJson(String json) {
        validateJsonDepth(json);
        try (JsonReader reader = new JsonReader(new StringReader(json))) {
            reader.setStrictness(Strictness.STRICT);
            JsonElement elem = JsonParser.parseReader(reader);
            if (reader.peek() != JsonToken.END_DOCUMENT) {
                throw new SaveCorruptionException("Unerwartete Nachfolge-Daten nach JSON-Wurzel");
            }
            if (elem == null || elem.isJsonNull()) {
                throw new SaveCorruptionException("JSON-Wurzel ist null");
            }
            return elem;
        } catch (SaveCorruptionException ex) {
            throw ex;
        } catch (IOException | JsonParseException | IllegalStateException | NumberFormatException ex) {
            throw new SaveCorruptionException("Ungültiges JSON: " + ex.getMessage(), ex);
        }
    }

    private static void validateJsonDepth(String json) {
        int depth = 0;
        boolean inString = false;
        boolean escaped = false;
        for (int i = 0; i < json.length(); i++) {
            char c = json.charAt(i);
            if (inString) {
                if (escaped) {
                    escaped = false;
                } else if (c == '\\') {
                    escaped = true;
                } else if (c == '"') {
                    inString = false;
                }
                continue;
            }
            if (c == '"') {
                inString = true;
            } else if (c == '{' || c == '[') {
                depth++;
                if (depth > MAX_JSON_DEPTH) {
                    throw new SaveCorruptionException("JSON-Verschachtelung zu tief (> " + MAX_JSON_DEPTH + ")");
                }
            } else if (c == '}' || c == ']') {
                depth = Math.max(0, depth - 1);
            }
        }
    }

    private static void validateFormatVersion(JsonObject root) {
        if (!root.has("formatVersion")) {
            throw new SaveCorruptionException("Pflichtfeld formatVersion fehlt");
        }
        JsonElement ver = root.get("formatVersion");
        if (!ver.isJsonPrimitive() || !ver.getAsJsonPrimitive().isNumber()) {
            throw new SaveCorruptionException("formatVersion muss eine Zahl sein");
        }
        double d = ver.getAsDouble();
        if (!Double.isFinite(d) || d != Math.rint(d) || (int) d != EXPECTED_FORMAT_VERSION) {
            throw new SaveCorruptionException("Nicht unterstützte formatVersion: " + ver);
        }
    }

    private static void validateMetadata(SaveSlotData.SaveMetadata metadata) {
        if (metadata == null) {
            return;
        }
        if (!Double.isFinite(metadata.playtimeSeconds()) || metadata.playtimeSeconds() < 0.0) {
            throw new SaveCorruptionException("Ungültige Spielzeit in metadata: " + metadata.playtimeSeconds());
        }
        if (metadata.thumbnailWidth() < 0 || metadata.thumbnailHeight() < 0) {
            throw new SaveCorruptionException("Negative Thumbnail-Maße in metadata");
        }
    }

    private static void validateFiniteNumbers(JsonElement element, int depth) {
        if (depth > MAX_JSON_DEPTH) {
            throw new SaveCorruptionException("JSON-Verschachtelung zu tief (> " + MAX_JSON_DEPTH + ")");
        }
        if (element.isJsonPrimitive()) {
            JsonPrimitive prim = element.getAsJsonPrimitive();
            if (prim.isNumber()) {
                String raw = prim.getAsString();
                boolean integerLike = raw.indexOf('.') < 0 && raw.indexOf('e') < 0 && raw.indexOf('E') < 0;
                if (integerLike) {
                    try {
                        Long.parseLong(raw);
                    } catch (NumberFormatException ex) {
                        throw new SaveCorruptionException("Ganzzahl außerhalb des Long-Bereichs: " + raw, ex);
                    }
                    return;
                }
                double d;
                try {
                    d = Double.parseDouble(raw);
                } catch (NumberFormatException ex) {
                    throw new SaveCorruptionException("Ungültiger Zahlenwert: " + raw, ex);
                }
                if (!Double.isFinite(d)) {
                    throw new SaveCorruptionException("Nicht-endlicher Zahlenwert: " + raw);
                }
            }
        } else if (element.isJsonArray()) {
            for (JsonElement item : element.getAsJsonArray()) {
                validateFiniteNumbers(item, depth + 1);
            }
        } else if (element.isJsonObject()) {
            for (Map.Entry<String, JsonElement> entry : element.getAsJsonObject().entrySet()) {
                validateFiniteNumbers(entry.getValue(), depth + 1);
            }
        }
    }
}

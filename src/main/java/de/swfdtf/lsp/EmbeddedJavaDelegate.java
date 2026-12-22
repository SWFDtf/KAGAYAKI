package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Vervollständigung innerhalb eingebetteter Java-Blöcke {@code @->{ … }<<} ({@code #5269}). Vorgeschlagen werden die
 * öffentlichen Methoden der konfigurierten Engine-API ({@link #engineApi(Class)}). Die Liste entsteht per Reflection
 * ohne externen Language-Server; eine Weiterleitung an JDT-LS mit Positionsabbildung fehlt noch.
 */
final class EmbeddedJavaDelegate {

    private static final String OPEN = "@->{";
    private static final String CLOSE = "}<<";
    private static final Pattern WORD = Pattern.compile("(\\w*)$");

    private Class<?> api;

    /**
     * Setzt die Engine-API, deren Methoden vorgeschlagen werden.
     *
     * @param api API-Klasse oder {@code null}, um keine Methoden anzubieten
     */
    void engineApi(Class<?> api) {
        this.api = api;
    }

    /**
     * Prüft, ob eine Position innerhalb eines Java-Blocks liegt.
     *
     * @param text      Dokumenttext
     * @param line      0-basierte Zeile
     * @param character UTF-16-Spalte
     * @return {@code true}, wenn die Position zwischen {@code @->{} und {@code }<<} liegt
     */
    static boolean isInside(String text, int line, int character) {
        int off = LspPositions.offset(text, line, character);
        int start = text.lastIndexOf(OPEN, off - 1);
        if (start < 0) {
            return false;
        }
        int end = text.indexOf(CLOSE, start + OPEN.length());
        return end < 0 || off <= end;
    }

    /**
     * Liefert die Methodenvorschläge der Engine-API, gefiltert nach dem Wortanfang vor dem Cursor.
     *
     * @param text      Dokumenttext
     * @param line      0-basierte Zeile
     * @param character UTF-16-Spalte
     * @return CompletionItem-Array; leer ohne konfigurierte API oder außerhalb eines Java-Blocks
     */
    JsonArray items(String text, int line, int character) {
        JsonArray out = new JsonArray();
        if (api == null || !isInside(text, line, character)) {
            return out;
        }
        int off = LspPositions.offset(text, line, character);
        int lineStart = text.lastIndexOf('\n', off - 1) + 1;
        Matcher m = WORD.matcher(text.substring(lineStart, off));
        String prefix = m.find() ? m.group(1) : "";
        for (String name : methodNames(api)) {
            if (name.startsWith(prefix)) {
                JsonObject item = new JsonObject();
                item.addProperty("label", name);
                item.addProperty("kind", 2);
                item.addProperty("detail", "Engine-API " + api.getSimpleName());
                out.add(item);
            }
        }
        return out;
    }

    /**
     * Liefert die sortierten, eindeutigen Namen der öffentlichen Methoden einer Klasse ohne die von {@code Object}.
     *
     * @param type Klasse
     * @return Methodennamen
     */
    static Set<String> methodNames(Class<?> type) {
        Set<String> names = new TreeSet<>();
        for (Method m : type.getMethods()) {
            if (m.getDeclaringClass() != Object.class && Modifier.isPublic(m.getModifiers())) {
                names.add(m.getName());
            }
        }
        return names;
    }
}

package de.swfdtf.platform;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Kapitelweises Streaming ({@code #5520}): hält nur die Assets des aktuellen und des nächsten Kapitels. Das aktuelle
 * Kapitel wird sofort geladen, das nächste danach im Hintergrund, Datei für Datei. Plattformneutral und
 * einfädig: alle Rückrufe der {@link Source} müssen auf demselben Thread ankommen.
 */
public final class ChapterStreamLoader {

    /** Asynchrone Datenquelle (im Browser {@code fetch}). */
    @FunctionalInterface
    public interface Source {
        /**
         * Fordert eine Datei an; genau einer der Rückrufe wird später aufgerufen.
         *
         * @param url   Adresse der Datei
         * @param data  Empfänger des Inhalts
         * @param error Empfänger der Fehlermeldung
         */
        void fetch(String url, Consumer<byte[]> data, Consumer<String> error);
    }

    private final List<List<String>> chapters;
    private final Source source;
    private final Map<String, byte[]> loaded = new HashMap<>();
    private final Set<String> pending = new HashSet<>();
    private int current = -1;
    private Runnable ready;
    private Consumer<String> failed;

    /**
     * Erzeugt den Lader; lädt noch nichts.
     *
     * @param chapters je Kapitel die Adressen seiner Assets, in Spielreihenfolge
     * @param source   Datenquelle
     */
    public ChapterStreamLoader(List<List<String>> chapters, Source source) {
        this.chapters = chapters.stream().map(List::copyOf).toList();
        this.source = source;
    }

    /**
     * Wechselt das Kapitel: verwirft alles außer diesem und dem folgenden, lädt Fehlendes und beginnt danach den
     * Prefetch des folgenden Kapitels. Ein noch offener früherer Wechsel wird nicht mehr gemeldet.
     *
     * @param index   Kapitelindex ab 0
     * @param onReady läuft, sobald alle Assets des Kapitels vorliegen (ggf. sofort)
     * @param onError läuft, wenn ein Asset dieses Kapitels nicht geladen werden kann
     * @throws IndexOutOfBoundsException bei unbekanntem Kapitel
     */
    public void enter(int index, Runnable onReady, Consumer<String> onError) {
        List<String> assets = chapters.get(index);
        current = index;
        ready = onReady;
        failed = onError;
        loaded.keySet().retainAll(wanted());
        for (String url : assets) {
            request(url);
        }
        advance();
    }

    /**
     * Inhalt eines geladenen Assets.
     *
     * @param url Adresse
     * @return Inhalt oder {@code null}, wenn (noch) nicht geladen
     */
    public byte[] data(String url) {
        return loaded.get(url);
    }

    /**
     * Liegen alle Assets eines Kapitels vor?
     *
     * @param index Kapitelindex ab 0
     * @return {@code true}, wenn nichts fehlt
     */
    public boolean isLoaded(int index) {
        return loaded.keySet().containsAll(chapters.get(index));
    }

    /**
     * Belegter Speicher.
     *
     * @return Summe der gehaltenen Asset-Bytes
     */
    public long residentBytes() {
        long sum = 0;
        for (byte[] bytes : loaded.values()) {
            sum += bytes.length;
        }
        return sum;
    }

    private Set<String> wanted() {
        Set<String> wanted = new HashSet<>(chapters.get(current));
        if (current + 1 < chapters.size()) {
            wanted.addAll(chapters.get(current + 1));
        }
        return wanted;
    }

    private void request(String url) {
        if (loaded.containsKey(url) || !pending.add(url)) {
            return;
        }
        source.fetch(url, bytes -> {
            pending.remove(url);
            if (wanted().contains(url)) {
                loaded.put(url, bytes);
            }
            advance();
        }, message -> {
            pending.remove(url);
            if (chapters.get(current).contains(url) && failed != null) {
                Consumer<String> report = failed;
                failed = null;
                ready = null;
                report.accept(url + ": " + message);
            }
        });
    }

    // Meldet das fertige Kapitel und holt danach genau eine Datei des nächsten.
    private void advance() {
        if (!isLoaded(current)) {
            return;
        }
        if (ready != null) {
            Runnable report = ready;
            ready = null;
            report.run();
        }
        if (current + 1 >= chapters.size() || !pending.isEmpty()) {
            return;
        }
        for (String url : new ArrayList<>(chapters.get(current + 1))) {
            if (!loaded.containsKey(url)) {
                request(url);
                return;
            }
        }
    }
}

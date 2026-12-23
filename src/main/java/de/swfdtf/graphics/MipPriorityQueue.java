package de.swfdtf.graphics;

import java.util.Optional;
import java.util.PriorityQueue;

/**
 * Textur-Streaming-Priorisierung ({@code #1600}): sortiert Textur-Anforderungen so, dass sichtbare
 * Vordergrund-Charaktere vor Story-Vorschauen und vor entfernten Hintergrund-Tiles bedient werden. Vordergrund-
 * Anforderungen erhalten immer die höchste Mip-Stufe (Stufe 0, volle Auflösung). Die Warteschlange arbeitet rein
 * auf CPU-Seite und hat keine GPU-Abhängigkeit.
 */
public final class MipPriorityQueue {

    /** Größte ausgegebene Mip-Stufe für entfernte Tiles. */
    public static final int MAX_MIP_LEVEL = 8;

    private final PriorityQueue<Entry> queue = new PriorityQueue<>(MipPriorityQueue::compareEntries);
    private long sequence;

    /**
     * Eine Textur-Anforderung.
     *
     * @param id eindeutige Textur- oder Tile-Kennung
     * @param distance Abstand zur Kamera in Welteinheiten (>= 0)
     * @param screenArea belegte Bildschirmfläche in Pixeln (>= 0)
     * @param foreground true für sichtbare Vordergrund-Charaktere
     * @param storyPreview true für Vorschauen auf kommende Story-Knoten
     */
    public record Request(String id, double distance, double screenArea, boolean foreground, boolean storyPreview) {

        /**
         * Prüft die Eingaben der Anforderung.
         *
         * @throws IllegalArgumentException bei leerer Kennung oder negativen Abständen/Flächen
         */
        public Request {
            if (id == null || id.isEmpty()) {
                throw new IllegalArgumentException("Kennung darf nicht leer sein");
            }
            if (!(distance >= 0) || !(screenArea >= 0)) {
                throw new IllegalArgumentException("Abstand und Fläche müssen >= 0 sein");
            }
        }
    }

    private record Entry(Request request, long sequence) {
    }

    /**
     * Erstellt eine leere Warteschlange.
     */
    public MipPriorityQueue() {
        // Keine Initialisierung nötig, Felder haben Standardwerte.
    }

    /**
     * Reiht eine Anforderung ein.
     *
     * @param request Anforderung, darf nicht null sein
     * @throws NullPointerException bei null
     */
    public void offer(Request request) {
        if (request == null) {
            throw new NullPointerException("request");
        }
        queue.add(new Entry(request, sequence++));
    }

    /**
     * Entnimmt die Anforderung mit der höchsten Priorität.
     *
     * @return höchstpriorisierte Anforderung oder leer, wenn die Warteschlange leer ist
     */
    public Optional<Request> poll() {
        Entry entry = queue.poll();
        return entry == null ? Optional.empty() : Optional.of(entry.request());
    }

    /**
     * Anzahl wartender Anforderungen.
     *
     * @return Anzahl der Einträge
     */
    public int size() {
        return queue.size();
    }

    /**
     * Liefert die Mip-Stufe für eine Anforderung. Vordergrund-Charaktere erhalten Stufe 0. Andere Tiles werden mit
     * dem Abstand gröber, Stufe {@code floor(log2(max(1, Abstand)))} bis {@link #MAX_MIP_LEVEL}.
     *
     * @param request Anforderung
     * @return Mip-Stufe, 0 = volle Auflösung
     */
    public static int mipLevelFor(Request request) {
        if (request.foreground()) {
            return 0;
        }
        int level = (int) Math.floor(Math.log(Math.max(1.0, request.distance())) / Math.log(2.0));
        return Math.min(MAX_MIP_LEVEL, level);
    }

    private static int compareEntries(Entry a, Entry b) {
        int byForeground = Boolean.compare(b.request().foreground(), a.request().foreground());
        if (byForeground != 0) {
            return byForeground;
        }
        int byPreview = Boolean.compare(b.request().storyPreview(), a.request().storyPreview());
        if (byPreview != 0) {
            return byPreview;
        }
        int byArea = Double.compare(b.request().screenArea(), a.request().screenArea());
        if (byArea != 0) {
            return byArea;
        }
        int byDistance = Double.compare(a.request().distance(), b.request().distance());
        if (byDistance != 0) {
            return byDistance;
        }
        return Long.compare(a.sequence(), b.sequence());
    }
}

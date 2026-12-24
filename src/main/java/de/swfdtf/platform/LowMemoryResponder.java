package de.swfdtf.platform;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Reagiert auf Speicherdruck des Betriebssystems ({@code #5478}) mit gestaffelter Räumung der Textur-, Audio- und
 * Skript-Caches.
 *
 * <p>Die Stufen wirken kumulativ von der günstigsten Räumung bis zur vollständigen Leerung:</p>
 * <ul>
 *   <li>{@link Level#MODERATE}: Skript-Caches vollständig, Audio-Caches zur Hälfte.</li>
 *   <li>{@link Level#LOW}: zusätzlich Textur-Caches zur Hälfte, Audio-Caches vollständig.</li>
 *   <li>{@link Level#CRITICAL}: alle Caches vollständig.</li>
 * </ul>
 *
 * <p>Ein fehlschlagender Cache bricht die übrigen Räumungen nicht ab; er wird im {@link Report} gezählt.</p>
 *
 * <p>Die OS-Anbindung ist hier als reine Übersetzung umgesetzt: {@link #fromAndroidTrimLevel(int)} bildet die
 * {@code onTrimMemory}-Stufen explizit ab, weil die Android-Konstanten nicht nach Schwere geordnet sind
 * ({@code UI_HIDDEN} = 20 ist milder als {@code RUNNING_CRITICAL} = 15). {@link #fromIosMemoryWarning()} gilt für
 * {@code didReceiveMemoryWarning}, das keine Stufe liefert. Die WebView-Hüllen rufen beides im Web-Build auf; dort
 * ist bisher nur der Audio-Cache registriert. Eine Senkung des gesamten Engine-Speichers um 40 % ist nicht belegt.</p>
 */
public final class LowMemoryResponder {

    /** Android-Konstante {@code TRIM_MEMORY_RUNNING_MODERATE}. */
    static final int ANDROID_RUNNING_MODERATE = 5;
    /** Android-Konstante {@code TRIM_MEMORY_RUNNING_LOW}. */
    static final int ANDROID_RUNNING_LOW = 10;
    /** Android-Konstante {@code TRIM_MEMORY_RUNNING_CRITICAL}. */
    static final int ANDROID_RUNNING_CRITICAL = 15;
    /** Android-Konstante {@code TRIM_MEMORY_UI_HIDDEN}. */
    static final int ANDROID_UI_HIDDEN = 20;
    /** Android-Konstante {@code TRIM_MEMORY_BACKGROUND}. */
    static final int ANDROID_BACKGROUND = 40;
    /** Android-Konstante {@code TRIM_MEMORY_MODERATE}. */
    static final int ANDROID_MODERATE = 60;
    /** Android-Konstante {@code TRIM_MEMORY_COMPLETE}. */
    static final int ANDROID_COMPLETE = 80;

    /** Speicherdruck-Stufe, aufsteigend nach Schwere. */
    public enum Level {
        /** Leichter Druck: günstige Räumung. */
        MODERATE,
        /** Mittlerer Druck: auch Texturen werden halbiert. */
        LOW,
        /** Kritischer Druck: alle registrierten Caches werden geleert. */
        CRITICAL
    }

    /** Kategorie eines registrierten Caches. */
    public enum Category {
        /** Textur- und Bild-Caches. */
        TEXTURE,
        /** Audio-Puffer-Caches. */
        AUDIO,
        /** Skript- und Parser-Caches. */
        SCRIPT
    }

    /** Ein Cache, der Speicher auf Anforderung freigeben kann. */
    public interface ReclaimableCache {

        /**
         * Kategorie für die gestaffelte Räumung.
         *
         * @return Kategorie
         */
        Category category();

        /**
         * Aktuell belegter, freigebbarer Speicher.
         *
         * @return Bytes
         */
        long residentBytes();

        /**
         * Gibt einen Anteil des belegten Speichers frei.
         *
         * @param fraction Anteil zwischen {@code 0.0} (nichts) und {@code 1.0} (alles)
         * @return tatsächlich freigegebene Bytes
         */
        long trim(double fraction);
    }

    /**
     * Ergebnis einer Reaktion auf Speicherdruck.
     *
     * @param level          angewendete Stufe
     * @param residentBefore freigebbarer Speicher aller Caches vor der Räumung
     * @param residentAfter  freigebbarer Speicher aller Caches nach der Räumung
     * @param failedCaches   Anzahl Caches, deren Räumung eine Ausnahme warf
     */
    public record Report(Level level, long residentBefore, long residentAfter, int failedCaches) {
    }

    private final List<ReclaimableCache> caches = new ArrayList<>();

    /** Erzeugt einen Responder ohne registrierte Caches. */
    public LowMemoryResponder() {
    }

    /**
     * Registriert einen Cache.
     *
     * @param cache zu räumender Cache
     */
    public synchronized void register(ReclaimableCache cache) {
        caches.add(Objects.requireNonNull(cache, "cache"));
    }

    /**
     * Wendet die Stufe an: jeder Cache wird mit dem Anteil seiner Kategorie geräumt.
     *
     * @param level Speicherdruck-Stufe
     * @return Bilanz der Räumung
     */
    public synchronized Report respond(Level level) {
        Objects.requireNonNull(level, "level");
        long before = residentBytes();
        int failures = 0;
        for (ReclaimableCache cache : caches) {
            double fraction = fraction(level, cache.category());
            if (fraction <= 0.0) {
                continue;
            }
            try {
                cache.trim(fraction);
            } catch (RuntimeException ex) {
                failures++;
            }
        }
        return new Report(level, before, residentBytes(), failures);
    }

    /**
     * Übersetzt eine Android-{@code onTrimMemory}-Stufe in eine Stufe dieser Klasse.
     *
     * @param trimLevel Android-Konstante, z. B. {@code 20} für {@code TRIM_MEMORY_UI_HIDDEN}
     * @return Stufe
     * @throws IllegalArgumentException bei unbekannter Konstante
     */
    public static Level fromAndroidTrimLevel(int trimLevel) {
        return switch (trimLevel) {
            case ANDROID_RUNNING_MODERATE, ANDROID_UI_HIDDEN -> Level.MODERATE;
            case ANDROID_RUNNING_LOW, ANDROID_BACKGROUND -> Level.LOW;
            case ANDROID_RUNNING_CRITICAL, ANDROID_MODERATE, ANDROID_COMPLETE -> Level.CRITICAL;
            default -> throw new IllegalArgumentException("unbekannte onTrimMemory-Stufe: " + trimLevel);
        };
    }

    /**
     * Stufe für {@code didReceiveMemoryWarning}. iOS liefert keine Schwere; die Warnung gilt als mittlerer Druck.
     *
     * @return {@link Level#LOW}
     */
    public static Level fromIosMemoryWarning() {
        return Level.LOW;
    }

    /**
     * Anteil, den eine Stufe von einer Kategorie räumt.
     *
     * @param level    Stufe
     * @param category Kategorie
     * @return Anteil zwischen {@code 0.0} und {@code 1.0}
     */
    static double fraction(Level level, Category category) {
        if (level == Level.CRITICAL) {
            return 1.0;
        }
        if (level == Level.LOW) {
            return category == Category.TEXTURE ? 0.5 : 1.0;
        }
        if (category == Category.SCRIPT) {
            return 1.0;
        }
        return category == Category.AUDIO ? 0.5 : 0.0;
    }

    private long residentBytes() {
        long total = 0L;
        for (ReclaimableCache cache : caches) {
            total += cache.residentBytes();
        }
        return total;
    }
}

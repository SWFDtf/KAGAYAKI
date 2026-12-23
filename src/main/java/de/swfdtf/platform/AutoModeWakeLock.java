package de.swfdtf.platform;

import java.util.Objects;

/**
 * Hält das Display während des Auto-Modus wach ({@code #5579}).
 *
 * <p>Beim Start des Auto-Modus wird genau eine Halteanforderung gestellt, beim Pausieren wieder freigegeben.
 * Die Web-Anbindung über {@code navigator.wakeLock} liegt im Web-Quellset und ist hier nicht enthalten.
 */
public final class AutoModeWakeLock {

    /** Plattformseitige Halteanforderung für den Bildschirm. */
    public interface WakeLockSink {

        /**
         * Fordert an, dass das Display aktiv bleibt.
         *
         * @return Halteanforderung, die beim Freigeben aufgelöst wird
         */
        Hold request();
    }

    /** Eine offene Halteanforderung. */
    public interface Hold {

        /** Gibt die Anforderung frei. */
        void release();
    }

    private final WakeLockSink sink;
    private Hold hold;

    /**
     * Erzeugt den Wake-Lock-Halter.
     *
     * @param sink plattformseitige Anforderung
     */
    public AutoModeWakeLock(WakeLockSink sink) {
        this.sink = Objects.requireNonNull(sink, "sink");
    }

    /** Wird beim Start des Auto-Modus aufgerufen; stellt die Anforderung nur, wenn keine offen ist. */
    public synchronized void autoModeStarted() {
        if (hold == null) {
            hold = sink.request();
        }
    }

    /** Wird beim Pausieren aufgerufen; gibt eine offene Anforderung frei und ist sonst wirkungslos. */
    public synchronized void paused() {
        if (hold != null) {
            Hold current = hold;
            hold = null;
            current.release();
        }
    }

    /**
     * Gibt an, ob gerade eine Anforderung offen ist.
     *
     * @return {@code true} bei offener Anforderung
     */
    public synchronized boolean isHeld() {
        return hold != null;
    }
}

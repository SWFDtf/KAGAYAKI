package de.swfdtf.platform;

import java.net.URI;
import java.util.Collection;
import java.util.Objects;
import java.util.Optional;

/**
 * Aktion „Kapitel fortsetzen“ für Kurzbefehle und Siri ({@code #5577}).
 *
 * <p>Ermittelt den letzten Spielstand und übergibt dessen Deep-Link an eine Startfunktion. Die
 * App-Intent-Registrierung unter iOS (Swift, Xcode) ist nicht Teil dieser Klasse.
 */
public final class ResumeAppIntent {

    /** Anzeigename der Aktion. */
    public static final String TITLE = "Kapitel fortsetzen";

    /** Startfunktion, die einen Deep-Link öffnet. */
    public interface Launcher {

        /**
         * Öffnet den Deep-Link.
         *
         * @param link Deep-Link zum Lesestand
         */
        void open(URI link);
    }

    private final Launcher launcher;

    /**
     * Erzeugt die Aktion.
     *
     * @param launcher Startfunktion
     */
    public ResumeAppIntent(Launcher launcher) {
        this.launcher = Objects.requireNonNull(launcher, "launcher");
    }

    /**
     * Führt die Aktion aus.
     *
     * @param saves Spielstände
     * @return {@code true}, wenn ein Spielstand geöffnet wurde; {@code false} ohne Spielstand
     */
    public boolean perform(Collection<ResumePoint> saves) {
        Optional<ResumePoint> last = ResumePoint.latest(saves);
        last.ifPresent(p -> launcher.open(ResumeDeepLink.encode(p)));
        return last.isPresent();
    }
}

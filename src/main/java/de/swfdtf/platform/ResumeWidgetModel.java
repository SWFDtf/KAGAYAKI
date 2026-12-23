package de.swfdtf.platform;

import java.net.URI;
import java.util.Objects;
import java.util.Optional;

/**
 * Inhalt des Android-Startbildschirm-Widgets {@code ResumeWidget} ({@code #5576}).
 *
 * <p>Zeigt Kapitel und Titel des letzten Spielstands und liefert den Tipp-Link. Das Vorschaubild und das
 * Widget selbst (Android-Widget-Provider) fehlen, weil dafür das Android-SDK nötig ist.
 *
 * @param title Anzeigetext, z. B. Kapitel-ID und Titel oder ein Hinweis ohne Spielstand
 * @param tapTarget Deep-Link beim Antippen, leer ohne Spielstand
 */
public record ResumeWidgetModel(String title, Optional<URI> tapTarget) {

    /** Anzeigetext ohne vorhandenen Spielstand. */
    public static final String EMPTY_TITLE = "Kein Spielstand";

    /**
     * Prüft die Werte.
     *
     * @throws NullPointerException bei fehlendem Text oder fehlender Option
     */
    public ResumeWidgetModel {
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(tapTarget, "tapTarget");
    }

    /**
     * Erzeugt das Modell aus dem letzten Spielstand.
     *
     * @param last letzter Spielstand, leer wenn keiner existiert
     * @return Widget-Modell
     */
    public static ResumeWidgetModel of(Optional<ResumePoint> last) {
        return last
                .map(p -> new ResumeWidgetModel(p.chapterId() + ": " + p.title(),
                        Optional.of(ResumeDeepLink.encode(p))))
                .orElseGet(() -> new ResumeWidgetModel(EMPTY_TITLE, Optional.empty()));
    }
}

package de.swfdtf.core;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;

/**
 * Entkopplungsschnittstelle für den Startbildschirm ({@code #5621d}): {@link EngineApplication} treibt ihn ab dem
 * ersten gerenderten Frame nach der Fenstererzeugung an, ohne von der Implementierung im Paket {@code tools}
 * abzuhängen. Der Startbildschirm blockiert weder Simulation noch Eingabe.
 */
public interface StartupOverlay {

    /**
     * Schreitet Zeit und Animation voran und wertet die Überspringen-Taste aus.
     *
     * @param dtSeconds verstrichene Wanduhrzeit in Sekunden
     * @param input     Eingabe-Manager für die Überspringen-Taste (darf {@code null} sein)
     */
    void update(double dtSeconds, InputManager input);

    /**
     * Zeichnet den Startbildschirm über den aktuellen Frame in logischen Koordinaten der Pipeline.
     *
     * @param pipeline     initialisierte 2D-Pipeline, deren Frame gerade offen ist
     * @param fontManager  Schrift-Manager (darf {@code null} sein: eingebauter Fallback)
     * @param textures     Textur-Manager für Logo und Hintergrundbild (darf {@code null} sein)
     */
    void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textures);

    /**
     * Liefert, ob der Startbildschirm noch sichtbar ist (inklusive Ausblendung).
     *
     * @return {@code true}, solange gezeichnet werden muss
     */
    boolean isActive();

    /**
     * Meldet den Ladefortschritt.
     *
     * @param fraction Fortschritt in {@code [0, 1]}
     */
    void reportProgress(float fraction);

    /** Meldet, dass das Laden abgeschlossen ist; der Startbildschirm darf nach der Mindestdauer ausblenden. */
    void markLoadingComplete();
}

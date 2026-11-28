package de.swfdtf.platform;

import java.util.Optional;

/**
 * Text-Zwischenablage der Plattform ({@code #5422}).
 */
public interface PlatformClipboard {

    /**
     * Liest den aktuellen Text.
     *
     * @return Text oder leer, wenn die Ablage keinen Text enthält
     */
    Optional<String> getText();

    /**
     * Setzt den Text.
     *
     * @param text neuer Inhalt (nicht {@code null})
     */
    void setText(String text);
}

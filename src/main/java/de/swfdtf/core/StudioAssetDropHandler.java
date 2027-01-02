package de.swfdtf.core;

import org.joml.Vector2f;

import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;

/**
 * Nimmt vom Betriebssystem abgelegte Dateien entgegen und reicht Pfad und Position in der Vorschau weiter
 * ({@code #2499}).
 */
public final class StudioAssetDropHandler {

    private final BiConsumer<Path, Vector2f> target;

    /**
     * Erzeugt die Instanz.
     *
     * @param target Empfänger von Pfad und Vorschau-Koordinate
     */
    public StudioAssetDropHandler(BiConsumer<Path, Vector2f> target) {
        this.target = Objects.requireNonNull(target, "target");
    }

    /**
     * Verarbeitet den Drop-Callback.
     *
     * @param paths abgelegte Dateien
     * @param x     Zeiger X im Vorschaufenster
     * @param y     Zeiger Y im Vorschaufenster
     */
    public void drop(List<String> paths, float x, float y) {
        for (String path : paths) {
            target.accept(Path.of(path), new Vector2f(x, y));
        }
    }
}

package de.swfdtf.graphics.stage3d.render;

import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.stage3d.Gl3;
import de.swfdtf.graphics.stage3d.Stage3D;
import de.swfdtf.graphics.stage3d.Stage3DAssets;

import java.util.function.Consumer;
import java.util.function.Supplier;

/** Haengt die Buehne hinter die 2D-Ebenen. Der Renderer entsteht erst beim ersten Bild mit aktiver Buehne. */
public final class Stage3DBackdrop implements RenderPipeline2D.Backdrop {

    private static final long CHECK_NANOS = 500_000_000L;

    private final Supplier<Stage3D> stage;
    private final Supplier<Gl3> gl;
    private final Stage3DAssets assets;
    private final Consumer<String> warnings;
    private Stage3DRenderer renderer;
    private boolean failed;
    private boolean hotReload;
    private long lastCheck;
    private Stage3DQuality quality;
    private long lastFrame;

    /**
     * Erzeugt die Kulisse.
     *
     * @param stage    aktuelle Buehne, je Bild abgefragt (sie wechselt beim Neuladen)
     * @param gl       Grafikschnittstelle, erst bei Bedarf erzeugt
     * @param assets   Dateiquelle
     * @param warnings Empfaenger fuer Meldungen
     */
    public Stage3DBackdrop(Supplier<Stage3D> stage, Supplier<Gl3> gl, Stage3DAssets assets,
                           Consumer<String> warnings) {
        this.stage = stage;
        this.gl = gl;
        this.assets = assets;
        this.warnings = warnings;
    }

    /**
     * Entwicklungsmodus: geaenderte Modelle und Texturen beim Zeichnen bemerken und neu laden.
     *
     * @param value an oder aus
     */
    public void setHotReload(boolean value) {
        hotReload = value;
    }

    /**
     * Regelt Aufloesung und Schatten nach der Bildzeit (Handys); ohne Regler bleibt alles in voller Aufloesung.
     *
     * @param value Regler oder {@code null}
     */
    public void setQuality(Stage3DQuality value) {
        quality = value;
    }

    @Override
    public boolean active() {
        return !failed && stage.get().active();
    }

    @Override
    public void draw() {
        if (renderer == null) {
            renderer = new Stage3DRenderer(gl.get(), assets, warnings);
        }
        // Hier und nicht im Update: nur beim Zeichnen ist sicher der richtige GL-Kontext aktiv.
        if (hotReload && System.nanoTime() - lastCheck >= CHECK_NANOS) {
            lastCheck = System.nanoTime();
            if (assets.changed()) {
                renderer.reloadAssets();
            }
        }
        if (quality != null) {
            long now = System.nanoTime();
            quality.frame(lastFrame == 0 ? 0 : (now - lastFrame) / 1e9f);
            lastFrame = now;
            renderer.setQuality(quality.scale(), quality.shadowSize());
        }
        try {
            renderer.render(stage.get());
        } catch (IllegalStateException e) {
            // Shader oder Ziele gehen auf diesem Geraet nicht: einmal melden, das 2D-Spiel laeuft weiter.
            failed = true;
            warnings.accept("3D abgeschaltet: " + e.getMessage());
        }
    }

    /**
     * Ob schon ein Renderer (und damit GL-Objekte) entstanden ist.
     *
     * @return {@code true} nach dem ersten gezeichneten Bild
     */
    public boolean started() {
        return renderer != null;
    }

    /** Gibt die GL-Objekte frei. */
    public void dispose() {
        if (renderer != null) {
            renderer.dispose();
            renderer = null;
        }
    }
}

package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Welt-Tipps zum Durchblättern während des Ladens ({@code #1992}). Geladen wird auf einem eigenen Thread; Blättern und
 * Fortschrittsbalken laufen im Spiel-Thread weiter. Es gibt keinen automatischen Textwechsel.
 */
public final class LoadingLoreCarouselWidget extends UiNode {

    private static final float CARD_WIDTH = 900.0f;

    /**
     * Ein Welt-Tipp.
     *
     * @param image Bildpfad im Projekt oder leer
     * @param text  Text
     */
    public record Tip(String image, String text) {
    }

    private final List<Tip> tips;
    private final SnapCarouselWidget carousel;
    private final Bar progress = new Bar(0.0f, 1.0f);
    private final AtomicInteger done = new AtomicInteger();
    private volatile boolean finished;
    private Thread loader;
    private int jobCount;
    private boolean paged;

    /**
     * Erzeugt das Karussell.
     *
     * @param tips Tipps, mindestens einer
     */
    public LoadingLoreCarouselWidget(List<Tip> tips) {
        this.tips = List.copyOf(tips);
        this.carousel = new SnapCarouselWidget(tips.size(), CARD_WIDTH, 40.0f, this::card);
        addChild(carousel);
        addChild(progress);
    }

    private UiNode card(int index) {
        Tip tip = tips.get(index);
        Frame card = new Frame();
        UiMediaSupport.styleElevatedCard(card);
        VBox box = new VBox();
        box.setSpacing(16.0f);
        box.setAlignCenterX(true);
        if (!tip.image().isBlank()) {
            box.addChild(new Picture(tip.image()));
        }
        TextWidget text = new TextWidget(tip.text());
        text.setFontSize(24.0f).setColorHex(ThemePalette.TEXT_PRIMARY);
        box.addChild(text);
        card.addChild(box);
        return card;
    }

    /**
     * Startet das Laden.
     *
     * @param jobs Arbeitsschritte, laufen nacheinander auf dem Lade-Thread
     */
    public void start(List<Runnable> jobs) {
        List<Runnable> work = List.copyOf(Objects.requireNonNull(jobs, "jobs"));
        jobCount = work.size();
        done.set(0);
        finished = false;
        paged = false;
        loader = new Thread(() -> {
            for (Runnable job : work) {
                try {
                    job.run();
                } catch (RuntimeException ex) {
                    // Ein kaputtes Asset hält das Laden nicht an; es meldet sich beim Benutzen.
                    System.getLogger("loading").log(System.Logger.Level.WARNING, String.valueOf(ex.getMessage()));
                }
                done.incrementAndGet();
            }
            finished = true;
        }, "kagayaki-loading");
        loader.setDaemon(true);
        loader.start();
    }

    /**
     * Blättert um Seiten.
     *
     * @param delta {@code -1} zurück, {@code 1} weiter
     */
    public void page(int delta) {
        paged = true;
        carousel.showPage(Math.clamp(carousel.currentPage() + delta, 0, tips.size() - 1));
    }

    /**
     * Aktuelle Seite.
     *
     * @return Index
     */
    public int currentPage() {
        return carousel.currentPage();
    }

    /**
     * Ob der Spieler geblättert hat.
     *
     * @return {@code true} nach dem ersten Blättern
     */
    public boolean paged() {
        return paged;
    }

    /**
     * Fortschritt.
     *
     * @return {@code [0, 1]}
     */
    public float progress() {
        return progress.getValue();
    }

    /**
     * Ob alles geladen ist.
     *
     * @return {@code true} am Ende
     */
    public boolean finished() {
        return finished;
    }

    /**
     * Lade-Thread.
     *
     * @return Thread oder {@code null} vor {@link #start}
     */
    Thread loader() {
        return loader;
    }

    @Override
    public void update(double dt) {
        progress.setValue(finished || jobCount == 0 ? (finished ? 1.0f : 0.0f) : (float) done.get() / jobCount);
        super.update(dt);
    }

    @Override
    public void layout(Rect2f resolved) {
        setBounds(resolved);
        carousel.layout(new Rect2f(resolved.x(), resolved.y(), resolved.width(), resolved.height() - 60.0f));
        progress.layout(new Rect2f(resolved.x(), resolved.bottom() - 30.0f, resolved.width(), 18.0f));
    }

    @Override
    public boolean dispatchKeyPressed(int key, int mods) {
        if (key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_RIGHT) {
            page(key == GLFW.GLFW_KEY_LEFT ? -1 : 1);
            return true;
        }
        return false;
    }

    static final class Picture extends UiNode {
        private final String path;

        Picture(String path) {
            this.path = path;
            setPreferredSize(640.0f, 320.0f);
        }

        @Override
        protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                double elapsedSeconds) {
            if (UiRenderSupport.isPipelineReady(pipeline) && textureManager != null) {
                Rect2f b = getBounds();
                pipeline.drawTexturedQuad(textureManager.loadTexture(path).getTextureId(), b.x(), b.y(), b.width(),
                        b.height());
            }
        }
    }
}

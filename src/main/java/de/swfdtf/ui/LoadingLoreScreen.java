package de.swfdtf.ui;

import de.swfdtf.graphics.SceneLayer;

import java.util.List;
import java.util.Objects;

/**
 * Ladebildschirm mit {@link LoadingLoreCarouselWidget} ({@code #1992}). Fertig geladen geht es von selbst weiter; wer
 * gerade blättert, bestätigt mit „Weiter“.
 */
public final class LoadingLoreScreen extends Screen {

    /** Name in der Screen-Registry. */
    public static final String SCREEN_NAME = "loading_lore";

    private final ScreenManager screens;
    private final LoadingLoreCarouselWidget carousel;
    private final TextButton proceed;
    private Runnable onDone = () -> { };

    /**
     * Erzeugt den Screen.
     *
     * @param tips    Tipps
     * @param screens Screen-Stack
     */
    public LoadingLoreScreen(List<LoadingLoreCarouselWidget.Tip> tips, ScreenManager screens) {
        super(SCREEN_NAME, SceneLayer.Z_MODAL + 95, true);
        this.screens = Objects.requireNonNull(screens, "screens");
        this.carousel = new LoadingLoreCarouselWidget(tips);
        this.proceed = UiMediaSupport.createActionButton("Weiter", 200.0f, 44.0f, this::finish);
        TextButton back = UiMediaSupport.createActionButton("◀", 80.0f, 44.0f, () -> carousel.page(-1));
        TextButton next = UiMediaSupport.createActionButton("▶", 80.0f, 44.0f, () -> carousel.page(1));
        Fixed root = new Fixed();
        root.setBackgroundColorHex(ThemePalette.CANVAS_BG);
        root.addChildAt(carousel, 310.0f, 140.0f, 1300.0f, 700.0f);
        root.addChildAt(back, 760.0f, 880.0f, 80.0f, 44.0f);
        root.addChildAt(proceed, 860.0f, 880.0f, 200.0f, 44.0f);
        root.addChildAt(next, 1080.0f, 880.0f, 80.0f, 44.0f);
        setRoot(root);
        setVisible(false);
    }

    /**
     * Zeigt den Screen und lädt.
     *
     * @param jobs Arbeitsschritte für den Lade-Thread
     * @param done läuft im Spiel-Thread nach dem Laden
     */
    public void load(List<Runnable> jobs, Runnable done) {
        this.onDone = done;
        proceed.setVisible(false);
        carousel.start(jobs);
        screens.showScreen(this);
    }

    /**
     * Das Karussell.
     *
     * @return Widget
     */
    public LoadingLoreCarouselWidget carousel() {
        return carousel;
    }

    TextButton proceedButton() {
        return proceed;
    }

    @Override
    public void update(double dt) {
        super.update(dt);
        if (carousel.finished()) {
            if (carousel.paged()) {
                proceed.setVisible(true);
            } else {
                finish();
            }
        }
    }

    private void finish() {
        screens.hideScreenImmediate(SCREEN_NAME);
        Runnable done = onDone;
        onDone = () -> { };
        done.run();
    }
}

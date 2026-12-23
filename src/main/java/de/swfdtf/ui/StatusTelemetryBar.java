package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Statusleiste mit kompakten Telemetrie-Badges und Detail-Popups ({@code #1306}): Git, Linter, FPS/VRAM,
 * Hot-Swap und Indexierung. Das Linter-Badge führt direkt zum obersten Fehler.
 */
public final class StatusTelemetryBar extends HBox {

    /** Badge-Art. */
    public enum Badge {
        /** Git-Status. */
        GIT,
        /** Linter-Zähler. */
        LINTER,
        /** Bildrate und Grafikspeicher. */
        PERFORMANCE,
        /** Hot-Swap-Status. */
        HOT_SWAP,
        /** Indexierungs-Fortschritt. */
        INDEXING
    }

    /**
     * Linter-Meldung.
     *
     * @param error   Fehler (sonst Warnung)
     * @param file    Datei
     * @param line    Zeile
     * @param message Text
     */
    public record Problem(boolean error, String file, int line, String message) {
    }

    /** Problem-Panel: Fehler zuerst, je nach Datei und Zeile. */
    public static final class ProblemPanel extends UiNode {
        private static final float ROW = 20.0f;
        private List<Problem> problems = List.of();
        private int selected = -1;

        /** Erzeugt ein geschlossenes Panel. */
        public ProblemPanel() {
            setVisible(false);
            setFocusable(true);
        }

        /**
         * Setzt die Meldungen.
         *
         * @param values Meldungen
         */
        public void setProblems(List<Problem> values) {
            problems = values.stream().sorted(Comparator.comparing((Problem p) -> !p.error)
                    .thenComparing(Problem::file).thenComparingInt(Problem::line)).toList();
            selected = -1;
        }

        /** Öffnet bzw. fokussiert das Panel und wählt den obersten Fehler. */
        public void focusTop() {
            setVisible(true);
            setFocused(true);
            selected = problems.isEmpty() ? -1 : 0;
        }

        /**
         * Liefert die gewählte Meldung.
         *
         * @return Meldung oder {@code null}
         */
        public Problem selected() {
            return selected < 0 ? null : problems.get(selected);
        }

        @Override
        protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                                  double elapsedSeconds) {
            if (!UiRenderSupport.isPipelineReady(pipeline)) {
                return;
            }
            Rect2f b = getBounds();
            for (int i = 0; i < problems.size(); i++) {
                Problem p = problems.get(i);
                if (i == selected) {
                    UiRenderSupport.drawRect(pipeline, b.x(), b.y() + i * ROW, b.width(), ROW,
                            ThemePalette.ACTIVE_SELECTED, 0.6f);
                }
                StudioWidgetPaint.text(pipeline, fontManager, textureManager,
                        p.file + ":" + p.line + "  " + p.message, b.x() + 6, b.y() + i * ROW + 2, 14.0f,
                        p.error ? ThemePalette.ERROR : ThemePalette.WARNING, false);
            }
        }
    }

    private final Map<Badge, TextButton> buttons = new LinkedHashMap<>();
    private final Map<Badge, List<String>> details = new LinkedHashMap<>();
    private final ProblemPanel problemPanel;
    private Badge popup;

    /**
     * Erzeugt die Leiste.
     *
     * @param problemPanel Ziel des Linter-Badges
     */
    public StatusTelemetryBar(ProblemPanel problemPanel) {
        this.problemPanel = problemPanel;
        for (Badge badge : Badge.values()) {
            TextButton button = new TextButton("–", () -> click(badge));
            button.setId("status." + badge.name().toLowerCase(Locale.ROOT));
            button.setPreferredSize(190.0f, 26.0f);
            buttons.put(badge, button);
            addChild(button);
        }
    }

    private void click(Badge badge) {
        popup = popup == badge ? null : badge;
        if (badge == Badge.LINTER) {
            problemPanel.focusTop();
        }
    }

    private void set(Badge badge, String label, List<String> lines) {
        buttons.get(badge).setText(label);
        details.put(badge, lines);
    }

    /**
     * Setzt den Git-Status.
     *
     * @param branch Zweig
     * @param dirty  geänderte Dateien
     */
    public void setGit(String branch, List<String> dirty) {
        set(Badge.GIT, branch + (dirty.isEmpty() ? "" : " *" + dirty.size()), List.copyOf(dirty));
    }

    /**
     * Setzt die Linter-Meldungen.
     *
     * @param problems Meldungen
     */
    public void setProblems(List<Problem> problems) {
        problemPanel.setProblems(problems);
        long errors = problems.stream().filter(Problem::error).count();
        set(Badge.LINTER, errors + " Fehler, " + (problems.size() - errors) + " Warn.",
                problems.stream().map(Problem::message).toList());
    }

    /**
     * Setzt Leistungswerte.
     *
     * @param fps       Bilder pro Sekunde
     * @param vramBytes belegter Grafikspeicher
     */
    public void setPerformance(double fps, long vramBytes) {
        String label = String.format(Locale.ROOT, "%.0f FPS, %d MiB", fps, vramBytes >> 20);
        set(Badge.PERFORMANCE, label, List.of(label, String.format(Locale.ROOT, "%.2f ms/Frame", 1000 / fps)));
    }

    /**
     * Setzt den Hot-Swap-Status.
     *
     * @param status Text
     */
    public void setHotSwap(String status) {
        set(Badge.HOT_SWAP, "Swap: " + status, List.of(status));
    }

    /**
     * Setzt den Indexierungs-Fortschritt.
     *
     * @param done  fertige Dateien
     * @param total Dateien insgesamt
     */
    public void setIndexing(int done, int total) {
        String label = total == 0 || done >= total ? "Index bereit" : "Index " + 100 * done / total + " %";
        set(Badge.INDEXING, label, List.of(done + " / " + total + " Dateien"));
    }

    /**
     * Liefert die Zeilen des offenen Popups.
     *
     * @return Zeilen, leer ohne Popup
     */
    public List<String> popupLines() {
        return popup == null ? List.of() : new ArrayList<>(details.getOrDefault(popup, List.of()));
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                              double elapsedSeconds) {
        super.renderSelf(pipeline, fontManager, textureManager, elapsedSeconds);
        List<String> lines = popupLines();
        if (lines.isEmpty() || !UiRenderSupport.isPipelineReady(pipeline)) {
            return;
        }
        Rect2f anchor = buttons.get(popup).getBounds();
        float y = anchor.y() - lines.size() * 18.0f - 8;
        UiRenderSupport.drawRect(pipeline, anchor.x(), y, 320, lines.size() * 18.0f + 6, ThemePalette.ELEVATED, 1.0f);
        for (String line : lines) {
            StudioWidgetPaint.text(pipeline, fontManager, textureManager, line, anchor.x() + 6, y + 3, 13.0f,
                    ThemePalette.TEXT_PRIMARY, false);
            y += 18.0f;
        }
    }
}

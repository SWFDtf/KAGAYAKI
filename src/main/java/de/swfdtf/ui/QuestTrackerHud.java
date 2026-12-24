package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.function.Function;

/**
 * Zusammenklappbarer Quest-Tracker ({@code #1870}). Zeigt je Quest (erste = Haupt-, weitere = Nebenquests) die
 * Teilziele der aktuellen Phase mit Häkchen und Distanz. Ein Abschluss spielt zuerst die Häkchen-Transition, dann
 * gleitet das Ziel ans Ende seiner Quest. Während Dialogen blendet sich das HUD aus. Klick auf die Kopfzeile
 * klappt es zu.
 */
public final class QuestTrackerHud extends UiNode {

    /** Dauer der Häkchen-Transition in Sekunden. */
    public static final double CHECK_SECONDS = 0.35;

    private static final float ROW = 28.0f;
    private static final double FADE_SECONDS = 0.2;

    private static final class Row {
        private final String questId;
        private String title;
        private boolean header;
        private boolean done;
        private boolean settled;
        private double check;
        private int order;
        private String objectiveId;
        private final UiMotion.Value y = new UiMotion.Value(0.0, 1.0, 0.4);
        private boolean placed;

        Row(String questId) {
            this.questId = questId;
        }
    }

    private final Map<String, Row> rows = new LinkedHashMap<>();
    private Function<String, OptionalDouble> distance = id -> OptionalDouble.empty();
    private boolean collapsed;
    private boolean dialogueActive;
    private boolean reduceMotion;
    private double visibility = 1.0;

    /** Erzeugt das Widget ohne Inhalt. */
    public QuestTrackerHud() {
    }

    /**
     * Verbindet das HUD mit dem Journal und übernimmt jede Änderung.
     *
     * @param model Journal-ViewModel
     */
    public void bind(QuestJournalViewModel model) {
        model.addChangeListener(() -> show(model.quests(QuestJournalViewModel.Category.ACTIVE)));
        show(model.quests(QuestJournalViewModel.Category.ACTIVE));
    }

    /**
     * Übernimmt eine Momentaufnahme.
     *
     * @param quests aktive Quests, die Hauptquest zuerst
     */
    public void show(List<QuestJournalViewModel.QuestView> quests) {
        Map<String, Row> next = new LinkedHashMap<>();
        int order = 0;
        for (QuestJournalViewModel.QuestView quest : quests) {
            Row head = rows.getOrDefault(quest.questId(), new Row(quest.questId()));
            head.header = true;
            head.title = (order == 0 ? "Hauptquest: " : "Nebenquest: ") + quest.questId();
            head.order = order++;
            next.put(quest.questId(), head);
            // Erledigte Ziele früherer Phasen bleiben als abgehakt erhalten.
            for (int p = quest.phases().size() - 1; p >= 0; p--) {
                for (QuestJournalViewModel.ObjectiveView objective : quest.phases().get(p).objectives()) {
                    if (p > 0 && !objective.checked()) {
                        continue;
                    }
                    String key = quest.questId() + '/' + objective.objectiveId();
                    Row row = rows.get(key);
                    if (row == null) {
                        row = new Row(quest.questId());
                        row.done = objective.checked();
                        row.settled = objective.checked();
                        row.check = objective.checked() ? 1.0 : 0.0;
                    }
                    row.done = objective.checked();
                    row.objectiveId = objective.objectiveId();
                    row.title = objective.title() + (objective.target() > 1
                            ? " (" + objective.progress() + "/" + objective.target() + ")" : "");
                    row.order = order++;
                    next.put(key, row);
                }
            }
        }
        rows.clear();
        rows.putAll(next);
        arrange();
    }

    private void arrange() {
        List<Row> sorted = new ArrayList<>(rows.values());
        Map<String, Integer> questOrder = new LinkedHashMap<>();
        for (Row row : sorted) {
            questOrder.putIfAbsent(row.questId, questOrder.size());
        }
        sorted.sort(Comparator.<Row>comparingInt(r -> questOrder.get(r.questId))
                .thenComparingInt(r -> r.header ? 0 : r.settled ? 2 : 1)
                .thenComparingInt(r -> r.order));
        float y = ROW;
        for (Row row : sorted) {
            row.y.target(y);
            if (!row.placed || reduceMotion) {
                row.y.snap(y);
                row.placed = true;
            }
            y += ROW;
        }
    }

    /**
     * Setzt die Distanzquelle je Teilziel-ID.
     *
     * @param provider Meter, leer = keine Anzeige
     */
    public void setDistanceProvider(Function<String, OptionalDouble> provider) {
        this.distance = provider;
    }

    /**
     * Meldet, ob ein Dialog läuft; das HUD blendet sich dann aus.
     *
     * @param active {@code true} während des Dialogs
     */
    public void setDialogueActive(boolean active) {
        this.dialogueActive = active;
    }

    /**
     * Klappt das HUD auf oder zu.
     *
     * @param value {@code true} = nur Kopfzeile
     */
    public void setCollapsed(boolean value) {
        this.collapsed = value;
    }

    /**
     * Ist das HUD zugeklappt?
     *
     * @return Zustand
     */
    public boolean isCollapsed() {
        return collapsed;
    }

    /**
     * Schaltet „Bewegung reduzieren“: Ziele springen statt zu gleiten.
     *
     * @param reduce {@code true} für keine Bewegung
     */
    public void setReduceMotion(boolean reduce) {
        this.reduceMotion = reduce;
    }

    /**
     * Sichtbarkeit (Dialog-Ausblendung).
     *
     * @return {@code [0, 1]}
     */
    public double visibility() {
        return visibility;
    }

    /**
     * Angezeigte y-Position eines Teilziels relativ zur Oberkante.
     *
     * @param questId     Quest
     * @param objectiveId Teilziel
     * @return y
     */
    public double rowY(String questId, String objectiveId) {
        return rows.get(questId + '/' + objectiveId).y.get();
    }

    /**
     * Fortschritt der Häkchen-Transition.
     *
     * @param questId     Quest
     * @param objectiveId Teilziel
     * @return {@code [0, 1]}
     */
    public double checkProgress(String questId, String objectiveId) {
        return rows.get(questId + '/' + objectiveId).check;
    }

    @Override
    public void update(double dt) {
        super.update(dt);
        double goal = dialogueActive ? 0.0 : 1.0;
        double step = dt / FADE_SECONDS;
        visibility = visibility < goal ? Math.min(goal, visibility + step) : Math.max(goal, visibility - step);
        boolean moved = false;
        for (Row row : rows.values()) {
            // Die Transition läuft erst, wenn das HUD sichtbar ist.
            if (!row.header && row.done && !row.settled && visibility > 0.0) {
                row.check = Math.min(1.0, row.check + dt / CHECK_SECONDS);
                if (row.check >= 1.0) {
                    row.settled = true;
                    moved = true;
                }
            }
        }
        if (moved) {
            arrange();
        }
        for (Row row : rows.values()) {
            row.y.advance(dt);
        }
    }

    @Override
    protected boolean isInteractive() {
        return true;
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        if (button == 0 && ly < getBounds().y() + ROW && visibility > 0.0) {
            collapsed = !collapsed;
            return true;
        }
        return false;
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                              double elapsedSeconds) {
        float alpha = (float) (getAlpha() * visibility);
        if (alpha <= 0.0f) {
            return;
        }
        Rect2f b = getBounds();
        float height = collapsed ? ROW : ROW * (rows.size() + 1);
        UiRenderSupport.drawRoundedRect(pipeline, b.x(), b.y(), b.width(), height, 12.0f,
                ThemePalette.PANEL_SURFACE, 0.0f, null, alpha * 0.85f);
        HudPaint.text(pipeline, fontManager, textureManager, elapsedSeconds, collapsed ? "Quests +" : "Quests -",
                new Rect2f(b.x() + 10, b.y() + 4, b.width() - 20, ROW), 18, ThemePalette.TEXT_PRIMARY, alpha);
        if (collapsed) {
            return;
        }
        for (Row row : rows.values()) {
            float y = b.y() + (float) row.y.get();
            float x = b.x() + 10;
            if (!row.header) {
                UiRenderSupport.drawRoundedRect(pipeline, x, y + 5, 16, 16, 3.0f, null, 2.0f,
                        ThemePalette.ACCENT_IDLE, alpha);
                float first = (float) Math.min(1.0, row.check * 2.0);
                float second = (float) Math.max(0.0, row.check * 2.0 - 1.0);
                if (first > 0.0f) {
                    HudPaint.line(pipeline, x + 3, y + 13, x + 3 + 4 * first, y + 13 + 4 * first, 2,
                            ThemePalette.SUCCESS, alpha);
                }
                if (second > 0.0f) {
                    HudPaint.line(pipeline, x + 7, y + 17, x + 7 + 7 * second, y + 17 - 8 * second, 2,
                            ThemePalette.SUCCESS, alpha);
                }
                x += 24;
            }
            String text = row.title;
            if (!row.header) {
                OptionalDouble meters = distance.apply(row.objectiveId);
                if (meters.isPresent() && !row.done) {
                    text += "  " + Math.round(meters.getAsDouble()) + " m";
                }
            }
            HudPaint.text(pipeline, fontManager, textureManager, elapsedSeconds, text,
                    new Rect2f(x, y + 3, b.width() - (x - b.x()), ROW), 16,
                    row.done ? ThemePalette.TEXT_MUTED : ThemePalette.TEXT_PRIMARY, alpha);
        }
    }
}

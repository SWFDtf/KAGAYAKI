package de.swfdtf.tools;

import de.swfdtf.ui.Bar;
import de.swfdtf.ui.TextButton;
import de.swfdtf.ui.TextWidget;
import de.swfdtf.ui.UiNode;
import de.swfdtf.ui.VBox;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Studio-Panel „GI-Bake“ ({@code #4642}): Knöpfe Starten, Pausieren/Weiter und Abbrechen steuern einen
 * {@link GiBakeJob} im Hintergrund, je Lightmap-Atlas zeigt ein Fortschrittsbalken ({@link Bar}) mit Statuszeile
 * den Stand. „Starten“ erzeugt über die Fabrik einen neuen Job; nach einem Abbruch setzt er dank Manifest am
 * ersten unfertigen Atlas fort.
 *
 * <p>Das Panel liest den Job in {@link #update(double)}; es ist noch nicht in das {@code StudioWindowController}-
 * Layout eingehängt.</p>
 */
public final class GiBakeJobPanel extends UiNode {

    private static final float ROW_HEIGHT = 28.0f;

    private final Supplier<GiBakeJob> jobFactory;
    private final VBox content = new VBox().setSpacing(4.0f);
    private final TextButton start = new TextButton("Starten", this::startJob);
    private final TextButton pause = new TextButton("Pausieren", this::togglePause);
    private final TextButton cancel = new TextButton("Abbrechen", this::cancelJob);
    private final TextWidget summary = new TextWidget("Kein Job");
    private final List<Bar> bars = new ArrayList<>();
    private final List<TextWidget> labels = new ArrayList<>();
    private GiBakeJob job;

    /**
     * Erzeugt das Panel.
     *
     * @param jobFactory erzeugt bei „Starten“ einen frischen Job (jeweils mit Ausgabeverzeichnis des Projekts)
     */
    public GiBakeJobPanel(Supplier<GiBakeJob> jobFactory) {
        this.jobFactory = Objects.requireNonNull(jobFactory, "jobFactory");
        summary.setFontSize(16.0f);
        content.addChild(start);
        content.addChild(pause);
        content.addChild(cancel);
        content.addChild(summary);
        addChild(content);
        refreshButtons();
    }

    /**
     * Liefert den laufenden oder zuletzt gestarteten Job.
     *
     * @return Job oder {@code null}
     */
    public GiBakeJob job() {
        return job;
    }

    /**
     * Knopf „Starten“.
     *
     * @return Knopf
     */
    public TextButton startButton() {
        return start;
    }

    /**
     * Knopf „Pausieren“ bzw. „Weiter“.
     *
     * @return Knopf
     */
    public TextButton pauseButton() {
        return pause;
    }

    /**
     * Knopf „Abbrechen“.
     *
     * @return Knopf
     */
    public TextButton cancelButton() {
        return cancel;
    }

    /**
     * Liefert die Fortschrittsbalken (einer je Atlas).
     *
     * @return Balken
     */
    public List<Bar> atlasBars() {
        return List.copyOf(bars);
    }

    /**
     * Liefert die Statuszeilen (eine je Atlas).
     *
     * @return Texte
     */
    public List<String> atlasLabels() {
        List<String> out = new ArrayList<>();
        for (TextWidget label : labels) {
            out.add(label.getSourceText());
        }
        return out;
    }

    /**
     * Liefert die Zusammenfassung.
     *
     * @return Text
     */
    public String summaryText() {
        return summary.getSourceText();
    }

    @Override
    public void update(double dt) {
        super.update(dt);
        refresh();
    }

    /** Liest Zustand und Fortschritt aus dem Job und aktualisiert Balken, Zeilen und Knöpfe. */
    public void refresh() {
        if (job != null) {
            for (int i = 0; i < bars.size(); i++) {
                bars.get(i).setValue((float) job.atlasProgress(i));
                labels.get(i).setText(job.atlases().get(i).name() + ": " + job.atlasState(i) + " "
                        + Math.round(job.atlasProgress(i) * 100) + " %");
            }
            summary.setText("Job: " + job.state() + ", gesamt " + Math.round(job.overallProgress() * 100) + " %");
        }
        refreshButtons();
    }

    private void startJob() {
        if (job != null && (job.state() == GiBakeJob.State.RUNNING || job.state() == GiBakeJob.State.PAUSED)) {
            return;
        }
        job = jobFactory.get();
        content.clearChildren();
        content.addChild(start);
        content.addChild(pause);
        content.addChild(cancel);
        content.addChild(summary);
        bars.clear();
        labels.clear();
        for (GiBakeJob.AtlasSpec atlas : job.atlases()) {
            TextWidget label = new TextWidget(atlas.name());
            label.setFontSize(16.0f);
            label.setPreferredSize(0.0f, ROW_HEIGHT);
            Bar bar = new Bar(0.0f, 1.0f);
            bar.setPreferredSize(Bar.DEFAULT_WIDTH, ROW_HEIGHT);
            labels.add(label);
            bars.add(bar);
            content.addChild(label);
            content.addChild(bar);
        }
        job.start();
        refresh();
        layout(getBounds());
    }

    private void togglePause() {
        if (job == null) {
            return;
        }
        if (job.state() == GiBakeJob.State.PAUSED) {
            job.resume();
        } else {
            job.pause();
        }
        refresh();
    }

    private void cancelJob() {
        if (job != null) {
            job.cancel();
        }
        refresh();
    }

    private void refreshButtons() {
        GiBakeJob.State state = job == null ? GiBakeJob.State.IDLE : job.state();
        boolean active = state == GiBakeJob.State.RUNNING || state == GiBakeJob.State.PAUSED;
        start.setEnabled(!active);
        pause.setEnabled(active);
        cancel.setEnabled(active);
        pause.setText(state == GiBakeJob.State.PAUSED ? "Weiter" : "Pausieren");
    }
}

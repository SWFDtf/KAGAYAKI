package de.swfdtf.ui;

import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Kompakte Leiste über Fenster B bei minimiertem Studio ({@code #1354}): Play/Pause, Variablen-Watch und Hot-Reload.
 * Während der Pause ist sie modal, damit Eingaben das Spiel nicht weiterschalten.
 */
public class MiniInspectorScreen extends Screen {

    /** Screen-Name. */
    public static final String SCREEN_NAME = "mini_inspector";

    private static final int MAX_WATCH = 8;

    private final BooleanSupplier paused;
    private final Supplier<Map<String, Object>> variables;
    private final TextButton playPause;
    private final TextButton reload;
    private final TextWidget watch;

    /**
     * Erzeugt die Leiste.
     *
     * @param paused    aktueller Pausenzustand
     * @param pause     setzt die Pause
     * @param variables Momentaufnahme der Spielvariablen
     * @param hotReload lädt die Skripte neu
     */
    public MiniInspectorScreen(BooleanSupplier paused, Consumer<Boolean> pause,
            Supplier<Map<String, Object>> variables, Runnable hotReload) {
        super(SCREEN_NAME, 15_000, false);
        this.paused = Objects.requireNonNull(paused, "paused");
        this.variables = Objects.requireNonNull(variables, "variables");
        this.playPause = new TextButton("Pause", () -> {
            pause.accept(!paused.getAsBoolean());
            sync();
        });
        this.reload = new TextButton("Hot-Reload", hotReload);
        this.watch = new TextWidget("");
        watch.setFontSize(16.0f).setColorHex(ThemePalette.TEXT_PRIMARY);
        playPause.setPreferredSize(120.0f, 44.0f);
        reload.setPreferredSize(140.0f, 44.0f);
        VBox column = new VBox();
        column.setSpacing(6.0f);
        HBox row = new HBox();
        row.setSpacing(8.0f);
        row.setPreferredSize(280.0f, 44.0f);
        row.addChild(playPause);
        row.addChild(reload);
        column.addChild(row);
        column.addChild(watch);
        column.setPreferredSize(360.0f, 260.0f);
        column.setPadding(8.0f);
        column.setBackgroundColorHex(ThemePalette.PANEL_GLASS);
        Fixed root = new Fixed();
        root.addChild(column);
        setRoot(root);
        sync();
    }

    private void sync() {
        boolean isPaused = paused.getAsBoolean();
        playPause.setText(isPaused ? "Play" : "Pause");
        setModal(isPaused);
        // Fokussierbar nur in der Pause, sonst nähme die Leiste dem Spielmenü die Tastaturnavigation weg.
        playPause.setFocusable(isPaused);
        reload.setFocusable(isPaused);
        StringBuilder text = new StringBuilder();
        new TreeMap<>(variables.get()).entrySet().stream().limit(MAX_WATCH)
                .forEach(e -> text.append(e.getKey()).append(" = ").append(e.getValue()).append('\n'));
        watch.setText(text.toString().stripTrailing());
    }

    @Override
    public void update(double dt) {
        sync();
        super.update(dt);
    }

    /**
     * Liefert die Play/Pause-Schaltfläche.
     *
     * @return Schaltfläche
     */
    public TextButton playPauseButton() {
        return playPause;
    }

    /**
     * Liefert die Hot-Reload-Schaltfläche.
     *
     * @return Schaltfläche
     */
    public TextButton reloadButton() {
        return reload;
    }

    /**
     * Liefert den angezeigten Watch-Text.
     *
     * @return Zeilen {@code name = wert}
     */
    public String watchText() {
        return watch.getText();
    }
}

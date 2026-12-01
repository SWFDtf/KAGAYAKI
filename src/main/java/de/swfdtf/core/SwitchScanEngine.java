package de.swfdtf.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Switch-Scanning-Steuerungsmaschine für fokussierbare UI-Graphen ({@code #2438}).
 *
 * <p>Unterstützt sowohl Ein-Taster-Auto-Scan ({@link ScanMode#SINGLE_SWITCH_AUTO}) als auch
 * Zwei-Taster-Step/Select ({@link ScanMode#TWO_SWITCH_STEP_SELECT}) mit linearem oder
 * Zeilen-Spalten-Matrix-Scanning ({@link ScanStrategy}), konfigurierbarem Loop-Limit und Pause-Slot.</p>
 */
@Deterministic
public final class SwitchScanEngine {

    /**
     * Bedienmodus der Switch-Steuerung.
     */
    public enum ScanMode {
        /** Ein binärer Taster: automatisches Weiterwandern per Timer, Taster löst Auswahl aus. */
        SINGLE_SWITCH_AUTO,
        /** Zwei binäre Taster: Step bewegt den Fokus weiter, Select löst Auswahl aus. */
        TWO_SWITCH_STEP_SELECT
    }

    /**
     * Traversierungsstrategie über den fokussierbaren UI-Graphen.
     */
    public enum ScanStrategy {
        /** Flaches, zeilenweises Durchlaufen aller aktivierten Ziele. */
        LINEAR,
        /** Hierarchisches Zeilen-Spalten-Matrix-Scanning. */
        ROW_COLUMN_MATRIX
    }

    /**
     * Aktueller Zustand der Scanning-Maschine.
     */
    public enum State {
        /** Kein Graph gesetzt oder Loop-Limit auf oberster Ebene erreicht (Ruhezustand). */
        IDLE,
        /** Auto-/Step-Scan über Zeilen im Matrix-Modus. */
        SCANNING_ROWS,
        /** Auto-/Step-Scan über Elemente einer ausgewählten Zeile (bzw. lineare Liste). */
        SCANNING_ITEMS,
        /** Durch den Pause-Slot pausiert; ein Tastendruck setzt den Scan fort. */
        PAUSED
    }

    /**
     * Ein fokussierbares Ziel innerhalb des UI-Graphen.
     *
     * @param id         eindeutige Ziel-ID
     * @param label      Anzeigename
     * @param row        Zeilenindex
     * @param column     Spaltenindex
     * @param enabled    ob das Ziel aktivierbar ist (deaktivierte Ziele werden übersprungen)
     * @param onActivate Callback bei Aktivierung (kann {@code null} sein)
     */
    public record ScanTarget(String id, String label, int row, int column, boolean enabled, Runnable onActivate) {

        /**
         * Validiert ID und Indizes.
         *
         * @param id         Ziel-ID
         * @param label      Anzeigename
         * @param row        Zeile
         * @param column     Spalte
         * @param enabled    aktiviert
         * @param onActivate Callback
         */
        public ScanTarget {
            Objects.requireNonNull(id, "id");
            label = label == null ? "" : label;
            if (row < 0 || column < 0) {
                throw new IllegalArgumentException("row und column müssen >= 0 sein");
            }
        }
    }

    /**
     * Eine Zeile fokussierbarer Ziele im Matrix-Graphen.
     *
     * @param id    Zeilen-ID
     * @param items enthaltene Ziele
     */
    public record ScanRow(String id, List<ScanTarget> items) {

        /**
         * Kopiert die Ziele unveränderlich.
         *
         * @param id    Zeilen-ID
         * @param items Ziele
         */
        public ScanRow {
            Objects.requireNonNull(id, "id");
            items = List.copyOf(items);
        }
    }

    /**
     * Positioniertes UI-Element zum automatischen Aufbau einer Zeilen-Spalten-Matrix.
     *
     * @param id         Ziel-ID
     * @param label      Anzeigename
     * @param x          logische X-Position
     * @param y          logische Y-Position
     * @param enabled    ob aktivierbar
     * @param onActivate Callback bei Aktivierung
     */
    public record PositionedTarget(String id, String label, float x, float y, boolean enabled, Runnable onActivate) {

        /**
         * Validiert die ID.
         *
         * @param id         Ziel-ID
         * @param label      Anzeigename
         * @param x          X-Koordinate
         * @param y          Y-Koordinate
         * @param enabled    aktiviert
         * @param onActivate Callback
         */
        public PositionedTarget {
            Objects.requireNonNull(id, "id");
            label = label == null ? "" : label;
        }
    }

    /**
     * Strukturierter UI-Fokus-Graph für die Switch-Steuerung.
     *
     * @param rows Zeilen des Graphen
     */
    public record FocusGraph(List<ScanRow> rows) {

        /**
         * Kopiert die Zeilen unveränderlich.
         *
         * @param rows Zeilen
         */
        public FocusGraph {
            rows = List.copyOf(rows);
        }

        /**
         * Erzeugt einen einzeiligen linearen Graphen.
         *
         * @param items Ziele in Scan-Reihenfolge
         * @return Fokus-Graph
         */
        public static FocusGraph linear(List<ScanTarget> items) {
            return new FocusGraph(List.of(new ScanRow("row-0", items)));
        }

        /**
         * Erzeugt einen Matrix-Graphen aus expliziten Zeilen.
         *
         * @param rows Zeilen
         * @return Fokus-Graph
         */
        public static FocusGraph matrix(List<ScanRow> rows) {
            return new FocusGraph(rows);
        }

        /**
         * Gruppiert positionierte UI-Widgets anhand ihrer Y-Koordinate in Zeilen und sortiert jede Zeile nach X.
         *
         * @param targets        positionierte Ziele
         * @param rowTolerancePx maximaler Y-Abstand derselben Zeile in logischen Pixeln
         * @return Matrix-Graph
         */
        public static FocusGraph fromPositioned(List<PositionedTarget> targets, float rowTolerancePx) {
            if (rowTolerancePx < 0.0f) {
                throw new IllegalArgumentException("rowTolerancePx muss >= 0 sein");
            }
            List<PositionedTarget> sorted = new ArrayList<>(targets);
            sorted.sort(Comparator.comparingDouble(PositionedTarget::y)
                    .thenComparingDouble(PositionedTarget::x));

            List<List<PositionedTarget>> grouped = new ArrayList<>();
            List<Float> rowAnchors = new ArrayList<>();
            for (PositionedTarget target : sorted) {
                if (!target.enabled()) {
                    continue;
                }
                int matchRow = -1;
                for (int r = 0; r < rowAnchors.size(); r++) {
                    if (StrictMath.abs(target.y() - rowAnchors.get(r)) <= rowTolerancePx) {
                        matchRow = r;
                        break;
                    }
                }
                if (matchRow < 0) {
                    grouped.add(new ArrayList<>(List.of(target)));
                    rowAnchors.add(target.y());
                } else {
                    grouped.get(matchRow).add(target);
                }
            }

            List<ScanRow> rows = new ArrayList<>(grouped.size());
            for (int r = 0; r < grouped.size(); r++) {
                List<PositionedTarget> rowTargets = grouped.get(r);
                rowTargets.sort(Comparator.comparingDouble(PositionedTarget::x));
                List<ScanTarget> items = new ArrayList<>(rowTargets.size());
                for (int c = 0; c < rowTargets.size(); c++) {
                    PositionedTarget pt = rowTargets.get(c);
                    items.add(new ScanTarget(pt.id(), pt.label(), r, c, true, pt.onActivate()));
                }
                rows.add(new ScanRow("row-" + r, items));
            }
            return new FocusGraph(rows);
        }
    }

    /**
     * Konfiguration der {@link SwitchScanEngine}.
     *
     * @param mode                Ein- oder Zwei-Taster-Modus
     * @param strategy            lineare oder Matrix-Strategie
     * @param scanIntervalSeconds Verweilzeit pro Schritt im Auto-Scan (Sekunden, {@code > 0})
     * @param loopLimit           maximale Durchläufe bevor Ruhezustand/Rücksprung ({@code 0} = unbegrenzt)
     * @param pauseSlotEnabled    ob am Ende jedes Durchlaufs ein Pause-/Zurück-Slot eingefügt wird
     * @param debounceSeconds     Entprellzeit zwischen zwei Tasterflanken (Sekunden, {@code >= 0})
     */
    public record Config(ScanMode mode, ScanStrategy strategy, double scanIntervalSeconds, int loopLimit,
                         boolean pauseSlotEnabled, double debounceSeconds) {

        /**
         * Validiert die Konfigurationswerte.
         *
         * @param mode                Bedienmodus
         * @param strategy            Scan-Strategie
         * @param scanIntervalSeconds Verweilzeit
         * @param loopLimit           Loop-Limit
         * @param pauseSlotEnabled    Pause-Slot aktiv
         * @param debounceSeconds     Entprellzeit
         */
        public Config {
            Objects.requireNonNull(mode, "mode");
            Objects.requireNonNull(strategy, "strategy");
            if (!(scanIntervalSeconds > 0.0) || loopLimit < 0 || debounceSeconds < 0.0) {
                throw new IllegalArgumentException("Ungültige SwitchScanEngine-Konfiguration");
            }
        }

        /**
         * Standardkonfiguration: Ein-Taster-Auto-Scan, Matrix-Strategie, 0,6 s Intervall, Loop-Limit 3, Pause-Slot.
         *
         * @return Standardkonfiguration
         */
        public static Config defaults() {
            return new Config(ScanMode.SINGLE_SWITCH_AUTO, ScanStrategy.ROW_COLUMN_MATRIX, 0.6, 3, true, 0.02);
        }

        /**
         * Startet einen Builder mit Standardwerten.
         *
         * @return Builder
         */
        public static Builder builder() {
            return new Builder();
        }

        /**
         * Fluent-Builder für {@link Config}.
         */
        public static final class Builder {

            private ScanMode mode = ScanMode.SINGLE_SWITCH_AUTO;
            private ScanStrategy strategy = ScanStrategy.ROW_COLUMN_MATRIX;
            private double scanIntervalSeconds = 0.6;
            private int loopLimit = 3;
            private boolean pauseSlotEnabled = true;
            private double debounceSeconds = 0.02;

            private Builder() {
            }

            /**
             * Setzt den Bedienmodus.
             *
             * @param value Modus
             * @return dieser Builder
             */
            public Builder mode(ScanMode value) {
                this.mode = value;
                return this;
            }

            /**
             * Setzt die Scan-Strategie.
             *
             * @param value Strategie
             * @return dieser Builder
             */
            public Builder strategy(ScanStrategy value) {
                this.strategy = value;
                return this;
            }

            /**
             * Setzt das Auto-Scan-Intervall in Sekunden.
             *
             * @param value Intervall in Sekunden
             * @return dieser Builder
             */
            public Builder scanIntervalSeconds(double value) {
                this.scanIntervalSeconds = value;
                return this;
            }

            /**
             * Setzt das Loop-Limit ({@code 0} = unbegrenzt).
             *
             * @param value Durchläufe
             * @return dieser Builder
             */
            public Builder loopLimit(int value) {
                this.loopLimit = value;
                return this;
            }

            /**
             * Aktiviert oder deaktiviert den Pause-/Zurück-Slot am Durchlaufende.
             *
             * @param value {@code true} für Pause-Slot
             * @return dieser Builder
             */
            public Builder pauseSlotEnabled(boolean value) {
                this.pauseSlotEnabled = value;
                return this;
            }

            /**
             * Setzt die Taster-Entprellzeit in Sekunden.
             *
             * @param value Entprellzeit in Sekunden
             * @return dieser Builder
             */
            public Builder debounceSeconds(double value) {
                this.debounceSeconds = value;
                return this;
            }

            /**
             * Erzeugt die Konfiguration.
             *
             * @return Konfiguration
             */
            public Config build() {
                return new Config(mode, strategy, scanIntervalSeconds, loopLimit, pauseSlotEnabled, debounceSeconds);
            }
        }
    }

    /**
     * Momentaufnahme nach einem Update-/Steuerungsschritt.
     *
     * @param state             aktueller Zustand
     * @param onPauseSlot       ob der Fokus aktuell auf dem Pause-/Zurück-Slot steht
     * @param highlightedRow    hervorgehobene Zeile oder {@code null}
     * @param highlightedTarget hervorgehobenes Einzelziel oder {@code null}
     * @param activatedTarget   in diesem Schritt aktiviertes Ziel oder {@code null}
     */
    public record ScanStepResult(State state, boolean onPauseSlot, ScanRow highlightedRow,
                                 ScanTarget highlightedTarget, ScanTarget activatedTarget) {
    }

    private final Config config;
    private final List<ScanRow> activeRows = new ArrayList<>();
    private final List<ScanTarget> linearItems = new ArrayList<>();

    private State state = State.IDLE;
    private int rowIndex;
    private int itemIndex;
    private int completedLoops;
    private double scanElapsed;
    private double totalTime;
    private double lastPrimaryPressTime = -1e9;
    private double lastStepPressTime = -1e9;
    private double lastSelectPressTime = -1e9;
    private boolean prevPrimaryPressed;
    private boolean prevStepPressed;
    private boolean prevSelectPressed;
    private int graphVersion;

    /**
     * Erzeugt eine Engine mit Standardkonfiguration.
     */
    public SwitchScanEngine() {
        this(Config.defaults());
    }

    /**
     * Erzeugt eine Engine mit eigener Konfiguration.
     *
     * @param config Konfiguration
     */
    public SwitchScanEngine(Config config) {
        this.config = Objects.requireNonNull(config, "config");
    }

    /**
     * Aktuelle Konfiguration.
     *
     * @return Konfiguration
     */
    public Config config() {
        return config;
    }

    /**
     * Aktueller Zustand.
     *
     * @return Zustand
     */
    public State state() {
        return state;
    }

    /**
     * Abgeschlossene Durchläufe auf der aktuellen Scan-Ebene.
     *
     * @return Durchlaufzähler
     */
    public int completedLoops() {
        return completedLoops;
    }

    /**
     * Lädt einen neuen fokussierbaren UI-Graphen (deaktivierte Ziele werden ausgefiltert) und startet den Scan.
     *
     * @param graph neuer Fokus-Graph
     */
    public void setGraph(FocusGraph graph) {
        Objects.requireNonNull(graph, "graph");
        graphVersion++;
        activeRows.clear();
        linearItems.clear();
        for (ScanRow row : graph.rows()) {
            List<ScanTarget> enabledItems = new ArrayList<>();
            for (ScanTarget item : row.items()) {
                if (item.enabled()) {
                    enabledItems.add(item);
                    linearItems.add(item);
                }
            }
            if (!enabledItems.isEmpty()) {
                activeRows.add(new ScanRow(row.id(), enabledItems));
            }
        }
        resetCursorToRoot();
    }

    /**
     * Aktualisiert die Maschine im Ein-Taster-Betrieb mit genau einem binären Switch-Signal.
     *
     * @param dtSeconds            vergangene Frame-Zeit in Sekunden
     * @param primarySwitchPressed aktueller Zustand des binären Schalters
     * @return Ergebniszustand dieses Schritts
     */
    public ScanStepResult update(double dtSeconds, boolean primarySwitchPressed) {
        if (dtSeconds < 0.0) {
            throw new IllegalArgumentException("dtSeconds muss >= 0 sein");
        }
        totalTime += dtSeconds;
        boolean rising = primarySwitchPressed && !prevPrimaryPressed;
        prevPrimaryPressed = primarySwitchPressed;

        ScanTarget activated = null;
        if (rising && (totalTime - lastPrimaryPressTime) >= config.debounceSeconds()) {
            lastPrimaryPressTime = totalTime;
            if (config.mode() == ScanMode.SINGLE_SWITCH_AUTO) {
                activated = handleSelectInternal();
            } else {
                advanceInternal();
            }
        } else if (config.mode() == ScanMode.SINGLE_SWITCH_AUTO) {
            advanceTimer(dtSeconds);
        }
        return snapshot(activated);
    }

    /**
     * Aktualisiert die Maschine im Zwei-Taster-Betrieb (Step- und Select-Signal).
     *
     * @param dtSeconds           vergangene Frame-Zeit in Sekunden
     * @param stepSwitchPressed   Zustand des Step-Tasters
     * @param selectSwitchPressed Zustand des Select-Tasters
     * @return Ergebniszustand dieses Schritts
     */
    public ScanStepResult update(double dtSeconds, boolean stepSwitchPressed, boolean selectSwitchPressed) {
        if (dtSeconds < 0.0) {
            throw new IllegalArgumentException("dtSeconds muss >= 0 sein");
        }
        totalTime += dtSeconds;
        boolean stepRising = stepSwitchPressed && !prevStepPressed;
        boolean selectRising = selectSwitchPressed && !prevSelectPressed;
        prevStepPressed = stepSwitchPressed;
        prevSelectPressed = selectSwitchPressed;

        if (config.mode() == ScanMode.SINGLE_SWITCH_AUTO) {
            advanceTimer(dtSeconds);
        }
        if (stepRising && (totalTime - lastStepPressTime) >= config.debounceSeconds()) {
            lastStepPressTime = totalTime;
            advanceInternal();
        }
        ScanTarget activated = null;
        if (selectRising && (totalTime - lastSelectPressTime) >= config.debounceSeconds()) {
            lastSelectPressTime = totalTime;
            activated = handleSelectInternal();
        }
        return snapshot(activated);
    }

    /**
     * Löst direkt einen Step-Impuls aus.
     *
     * @return aktueller Zustand
     */
    public ScanStepResult pressStep() {
        advanceInternal();
        return snapshot(null);
    }

    /**
     * Löst direkt einen Select-Impuls aus.
     *
     * @return aktueller Zustand inklusive eventuell aktiviertem Ziel
     */
    public ScanStepResult pressSelect() {
        return snapshot(handleSelectInternal());
    }

    /**
     * Schreitet im Auto-Scan um {@code dtSeconds} ohne Tasterbetätigung voran.
     *
     * @param dtSeconds vergangene Zeit in Sekunden
     * @return aktueller Zustand
     */
    public ScanStepResult advanceTime(double dtSeconds) {
        if (dtSeconds < 0.0) {
            throw new IllegalArgumentException("dtSeconds muss >= 0 sein");
        }
        totalTime += dtSeconds;
        if (config.mode() == ScanMode.SINGLE_SWITCH_AUTO) {
            advanceTimer(dtSeconds);
        }
        return snapshot(null);
    }

    /**
     * Aktuell hervorgehobenes Einzelziel oder {@code null} (z. B. während Zeilen-Scan oder auf dem Pause-Slot).
     *
     * @return hervorgehobenes Ziel oder {@code null}
     */
    public ScanTarget highlightedTarget() {
        if (state != State.SCANNING_ITEMS) {
            return null;
        }
        List<ScanTarget> list = currentItemsList();
        return itemIndex >= 0 && itemIndex < list.size() ? list.get(itemIndex) : null;
    }

    /**
     * Aktuell hervorgehobene Zeile oder {@code null}.
     *
     * @return hervorgehobene Zeile oder {@code null}
     */
    public ScanRow highlightedRow() {
        if (state == State.IDLE || state == State.PAUSED) {
            return null;
        }
        if (config.strategy() == ScanStrategy.LINEAR) {
            return activeRows.isEmpty() ? null : activeRows.get(0);
        }
        return rowIndex >= 0 && rowIndex < activeRows.size() ? activeRows.get(rowIndex) : null;
    }

    /**
     * Ob der Fokus aktuell auf dem Pause-/Zurück-Slot steht.
     *
     * @return {@code true} auf Pause-Slot
     */
    public boolean isOnPauseSlot() {
        if (!config.pauseSlotEnabled()) {
            return false;
        }
        if (state == State.SCANNING_ROWS) {
            return rowIndex == activeRows.size();
        }
        if (state == State.SCANNING_ITEMS) {
            return itemIndex == currentItemsList().size();
        }
        return false;
    }

    private void resetCursorToRoot() {
        rowIndex = 0;
        itemIndex = 0;
        completedLoops = 0;
        scanElapsed = 0.0;
        if (linearItems.isEmpty()) {
            state = State.IDLE;
        } else if (config.strategy() == ScanStrategy.ROW_COLUMN_MATRIX) {
            state = State.SCANNING_ROWS;
        } else {
            state = State.SCANNING_ITEMS;
        }
    }

    private void advanceTimer(double dtSeconds) {
        if (state != State.SCANNING_ROWS && state != State.SCANNING_ITEMS) {
            return;
        }
        scanElapsed += dtSeconds;
        while (scanElapsed + 1e-9 >= config.scanIntervalSeconds()
                && (state == State.SCANNING_ROWS || state == State.SCANNING_ITEMS)) {
            scanElapsed -= config.scanIntervalSeconds();
            advanceInternal();
        }
    }

    private void advanceInternal() {
        if (linearItems.isEmpty()) {
            state = State.IDLE;
            return;
        }
        if (state == State.IDLE || state == State.PAUSED) {
            resetCursorToRoot();
            return;
        }
        scanElapsed = 0.0;
        int extra = config.pauseSlotEnabled() ? 1 : 0;
        if (state == State.SCANNING_ROWS) {
            int slots = activeRows.size() + extra;
            rowIndex++;
            if (rowIndex >= slots) {
                rowIndex = 0;
                completedLoops++;
                if (config.loopLimit() > 0 && completedLoops >= config.loopLimit()) {
                    state = State.IDLE;
                }
            }
        } else if (state == State.SCANNING_ITEMS) {
            List<ScanTarget> items = currentItemsList();
            int slots = items.size() + extra;
            itemIndex++;
            if (itemIndex >= slots) {
                itemIndex = 0;
                completedLoops++;
                if (config.loopLimit() > 0 && completedLoops >= config.loopLimit()) {
                    if (config.strategy() == ScanStrategy.ROW_COLUMN_MATRIX) {
                        state = State.SCANNING_ROWS;
                        completedLoops = 0;
                    } else {
                        state = State.IDLE;
                    }
                }
            }
        }
    }

    private ScanTarget handleSelectInternal() {
        if (linearItems.isEmpty()) {
            state = State.IDLE;
            return null;
        }
        if (state == State.IDLE || state == State.PAUSED) {
            resetCursorToRoot();
            return null;
        }
        if (state == State.SCANNING_ROWS) {
            if (isOnPauseSlot()) {
                state = State.PAUSED;
                scanElapsed = 0.0;
                return null;
            }
            ScanRow selectedRow = activeRows.get(rowIndex);
            if (selectedRow.items().size() == 1) {
                return activateTarget(selectedRow.items().get(0));
            }
            state = State.SCANNING_ITEMS;
            itemIndex = 0;
            completedLoops = 0;
            scanElapsed = 0.0;
            return null;
        }
        if (state == State.SCANNING_ITEMS) {
            if (isOnPauseSlot()) {
                if (config.strategy() == ScanStrategy.ROW_COLUMN_MATRIX) {
                    state = State.SCANNING_ROWS;
                    itemIndex = 0;
                    completedLoops = 0;
                    scanElapsed = 0.0;
                } else {
                    state = State.PAUSED;
                    scanElapsed = 0.0;
                }
                return null;
            }
            ScanTarget target = currentItemsList().get(itemIndex);
            return activateTarget(target);
        }
        return null;
    }

    private ScanTarget activateTarget(ScanTarget target) {
        int versionBefore = graphVersion;
        if (target.onActivate() != null) {
            target.onActivate().run();
        }
        if (graphVersion == versionBefore) {
            resetCursorToRoot();
        }
        return target;
    }

    private List<ScanTarget> currentItemsList() {
        if (config.strategy() == ScanStrategy.LINEAR) {
            return linearItems;
        }
        if (rowIndex >= 0 && rowIndex < activeRows.size()) {
            return activeRows.get(rowIndex).items();
        }
        return List.of();
    }

    private ScanStepResult snapshot(ScanTarget activated) {
        return new ScanStepResult(state, isOnPauseSlot(), highlightedRow(), highlightedTarget(), activated);
    }
}

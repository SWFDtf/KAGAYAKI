package de.swfdtf.tools;

import de.swfdtf.ui.TextWidget;
import de.swfdtf.ui.UiNode;
import de.swfdtf.ui.VBox;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Studio-Panel „Import-Protokoll“ ({@code #5641}): zeigt je sichtbarer Zeile des {@link ImportProtocolModel} ein
 * {@link TextWidget} mit Schweregrad, Pfad, Importdauer, Artefaktgröße und Befund. Ein Doppelklick (zwei linke
 * Klicks auf dieselbe Zeile innerhalb von {@link #DOUBLE_CLICK_MILLIS}) auf eine Warnungs- oder Fehlerzeile
 * sendet eine {@link ImportProtocolModel.InspectorRequest} an den Asset-Inspector.
 *
 * <p>Das Panel ist noch nicht in das {@code StudioWindowController}-Layout eingehängt; der Aufrufer muss die
 * Inspector-Anbindung übergeben und {@link #refresh()} nach neuen Importen aufrufen.</p>
 */
public final class ImportProtocolPanel extends UiNode {

    /** Maximaler Abstand zweier Klicks eines Doppelklicks in Millisekunden. */
    public static final long DOUBLE_CLICK_MILLIS = 400L;

    private static final float ROW_FONT_SIZE = 14.0f;

    private final ImportProtocolModel model;
    private final Consumer<ImportProtocolModel.InspectorRequest> inspector;
    private final VBox rowBox = new VBox().setSpacing(2.0f);
    private final List<TextWidget> rowWidgets = new ArrayList<>();
    private int lastClickRow = -1;
    private long lastClickMillis;

    /**
     * Erzeugt das Panel und baut die Zeilen aus dem aktuellen Modellzustand auf.
     *
     * @param model Protokollmodell
     * @param inspector Empfänger der Inspector-Anfragen
     */
    public ImportProtocolPanel(ImportProtocolModel model, Consumer<ImportProtocolModel.InspectorRequest> inspector) {
        this.model = Objects.requireNonNull(model, "model");
        this.inspector = Objects.requireNonNull(inspector, "inspector");
        addChild(rowBox);
        refresh();
    }

    /**
     * Baut die Zeilen-Widgets nach dem aktuellen Stand des Modells neu auf.
     */
    public void refresh() {
        for (TextWidget widget : rowWidgets) {
            rowBox.removeChild(widget);
        }
        rowWidgets.clear();
        lastClickRow = -1;
        for (ImportProtocolModel.Row row : model.visibleRows()) {
            TextWidget widget = new TextWidget(format(row)).setFontSize(ROW_FONT_SIZE);
            rowWidgets.add(widget);
            rowBox.addChild(widget);
        }
    }

    /**
     * Liefert die Anzahl der aktuell angezeigten Zeilen.
     *
     * @return Zeilenanzahl
     */
    public int rowCount() {
        return rowWidgets.size();
    }

    /**
     * Liefert den Quelltext einer angezeigten Zeile.
     *
     * @param index Zeilenindex
     * @return Text der Zeile
     * @throws IndexOutOfBoundsException bei ungültigem Index
     */
    public String rowText(int index) {
        return rowWidgets.get(index).getSourceText();
    }

    /**
     * Aktiviert eine Zeile: Warnungs- und Fehlerzeilen öffnen die betroffene Datei im Asset-Inspector.
     *
     * @param index Zeilenindex
     * @return die gesendete Anfrage oder leer
     * @throws IndexOutOfBoundsException bei ungültigem Index
     */
    public Optional<ImportProtocolModel.InspectorRequest> activateRow(int index) {
        Optional<ImportProtocolModel.InspectorRequest> request = model.activate(index);
        request.ifPresent(inspector);
        return request;
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        return button == 0 && handleClick(lx, ly, System.currentTimeMillis());
    }

    /**
     * Verarbeitet einen linken Klick: Ein zweiter Klick auf dieselbe Zeile innerhalb von
     * {@link #DOUBLE_CLICK_MILLIS} aktiviert sie.
     *
     * @param lx x-Koordinate im Koordinatensystem der Bounds
     * @param ly y-Koordinate im Koordinatensystem der Bounds
     * @param nowMillis Zeitpunkt des Klicks in Millisekunden
     * @return {@code true}, wenn der Klick auf eine Zeile fiel
     */
    boolean handleClick(float lx, float ly, long nowMillis) {
        for (int i = 0; i < rowWidgets.size(); i++) {
            if (!rowWidgets.get(i).getBounds().contains(lx, ly)) {
                continue;
            }
            boolean doubleClick = i == lastClickRow && nowMillis - lastClickMillis <= DOUBLE_CLICK_MILLIS;
            lastClickRow = doubleClick ? -1 : i;
            lastClickMillis = nowMillis;
            if (doubleClick) {
                activateRow(i);
            }
            return true;
        }
        return false;
    }

    private static String format(ImportProtocolModel.Row row) {
        return String.format(Locale.ROOT, "[%s] %s  %.1f ms  %d B  %s", row.severity(), row.path(),
                row.durationNanos() / 1_000_000.0, row.artifactBytes(), row.message());
    }
}

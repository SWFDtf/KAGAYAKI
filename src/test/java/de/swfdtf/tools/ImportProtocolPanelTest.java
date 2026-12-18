package de.swfdtf.tools;

import de.swfdtf.math.Rect2f;
import de.swfdtf.ui.UiNode;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt {@code #5641}: Filter und Pfadsuche im Protokoll, sowie ein Doppelklick auf eine Warnungszeile im
 * gelayouteten Panel öffnet die betroffene Datei im Asset-Inspector.
 */
class ImportProtocolPanelTest {

    private static final long MILLISECOND = 1_000_000L;

    @Test
    void filtersAndActivationOfWarningRowsRequestTheSourceFile() {
        ImportProtocolModel model = protocol();

        assertEquals(3, model.visibleRows().size());
        model.setFilter(ImportProtocolModel.Filter.WARNINGS);
        assertEquals(1, model.visibleRows().size());
        model.setFilter(ImportProtocolModel.Filter.ERRORS);
        assertEquals(1, model.visibleRows().size());
        model.setFilter(ImportProtocolModel.Filter.ALL);
        model.setPathFilter("MODELS/");
        assertEquals(List.of("models/warn.gltf"), model.visibleRows().stream()
                .map(ImportProtocolModel.Row::path).distinct().toList());

        model.setPathFilter(null);
        int warningRow = indexOf(model, ImportProtocolModel.Severity.WARNING);
        Optional<ImportProtocolModel.InspectorRequest> request = model.activate(warningRow);
        assertEquals("models/warn.gltf", request.orElseThrow().path());
        assertEquals(ImportProtocolModel.Severity.WARNING, request.orElseThrow().severity());
        assertTrue(model.activate(indexOf(model, ImportProtocolModel.Severity.OK)).isEmpty());
    }

    @Test
    void doubleClickOnWarningRowOpensSourceInInspectorInLayoutedPanel() {
        List<ImportProtocolModel.InspectorRequest> opened = new ArrayList<>();
        ImportProtocolPanel panel = new ImportProtocolPanel(protocol(), opened::add);
        panel.layout(new Rect2f(0, 0, 800, 600));

        assertEquals(3, panel.rowCount());
        assertTrue(panel.rowText(0).contains("[OK]"), panel.rowText(0));
        assertTrue(panel.rowText(1).contains("[ERROR]"), panel.rowText(1));
        assertTrue(panel.rowText(2).contains("[WARNING]"), panel.rowText(2));

        UiNode warningWidget = panel.getChildren().get(0).getChildren().get(2);
        float x = warningWidget.getBounds().x() + 5.0f;
        float y = warningWidget.getBounds().y() + 5.0f;
        assertTrue(panel.dispatchMouseDown(x, y, 0));
        assertTrue(opened.isEmpty(), "Ein einzelner Klick darf nichts öffnen");
        assertTrue(panel.dispatchMouseDown(x, y, 0));

        assertEquals(1, opened.size());
        assertEquals("models/warn.gltf", opened.get(0).path());
        assertEquals(ImportProtocolModel.Severity.WARNING, opened.get(0).severity());
    }

    @Test
    void slowSecondClickIsNotADoubleClick() {
        List<ImportProtocolModel.InspectorRequest> opened = new ArrayList<>();
        ImportProtocolPanel panel = new ImportProtocolPanel(protocol(), opened::add);
        panel.layout(new Rect2f(0, 0, 800, 600));
        UiNode errorWidget = panel.getChildren().get(0).getChildren().get(1);
        float x = errorWidget.getBounds().x() + 5.0f;
        float y = errorWidget.getBounds().y() + 5.0f;

        assertTrue(panel.handleClick(x, y, 0));
        assertTrue(panel.handleClick(x, y, ImportProtocolPanel.DOUBLE_CLICK_MILLIS + 1));
        assertTrue(opened.isEmpty());
        assertTrue(panel.handleClick(x, y, ImportProtocolPanel.DOUBLE_CLICK_MILLIS + 2));
        assertEquals(1, opened.size());
        assertEquals(ImportProtocolModel.Severity.ERROR, opened.get(0).severity());
        assertFalse(panel.handleClick(-1.0f, -1.0f, 0));
    }

    @Test
    void panelRefreshFollowsFilterChanges() {
        ImportProtocolModel model = protocol();
        ImportProtocolPanel panel = new ImportProtocolPanel(model, request -> { });
        panel.layout(new Rect2f(0, 0, 800, 600));
        assertEquals(3, panel.rowCount());

        model.setFilter(ImportProtocolModel.Filter.ERRORS);
        panel.refresh();
        panel.layout(new Rect2f(0, 0, 800, 600));
        assertEquals(1, panel.rowCount());
        assertTrue(panel.rowText(0).contains("[ERROR]"), panel.rowText(0));
    }

    private static ImportProtocolModel protocol() {
        ImportProtocolModel model = new ImportProtocolModel();
        model.record(new ImportProtocolModel.Entry("textures/ok.png", "kagayaki.texture.png", 2 * MILLISECOND,
                1024, List.of(), List.of()));
        model.record(new ImportProtocolModel.Entry("textures/bad.png", "kagayaki.texture.png", 3 * MILLISECOND,
                0, List.of(), List.of("Defektes PNG: Signatur fehlt")));
        model.record(new ImportProtocolModel.Entry("models/warn.gltf", "kagayaki.model.gltf", 4 * MILLISECOND,
                512, List.of("MISSING_REF path=missing.bin"), List.of()));
        return model;
    }

    private static int indexOf(ImportProtocolModel model, ImportProtocolModel.Severity severity) {
        List<ImportProtocolModel.Row> rows = model.visibleRows();
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i).severity() == severity) {
                return i;
            }
        }
        throw new AssertionError("Keine Zeile mit " + severity);
    }
}

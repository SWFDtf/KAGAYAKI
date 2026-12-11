package de.swfdtf.ui;

import de.swfdtf.core.InputManager;
import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.lwjgl.glfw.GLFW;

import java.lang.management.ManagementFactory;
import java.util.List;
import java.util.Random;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Datentabelle {@code #1840}. */
@Timeout(value = 60, unit = TimeUnit.SECONDS)
class DataTableWidgetTest {

    private static final int ROWS = 50_000;

    private static DataTableWidget table(int rows) {
        Random random = new Random(1840L);
        double[] level = new double[rows];
        double[] score = new double[rows];
        String[] name = new String[rows];
        for (int i = 0; i < rows; i++) {
            level[i] = random.nextInt(100);
            score[i] = random.nextInt(1_000_000);
            name[i] = "item-" + random.nextInt(1_000_000);
        }
        DataTableWidget.Model model = new DataTableWidget.Model() {
            @Override
            public int rowCount() {
                return rows;
            }

            @Override
            public double number(int row, int column) {
                return column == 0 ? level[row] : score[row];
            }

            @Override
            public String text(int row, int column) {
                return name[row];
            }
        };
        return new DataTableWidget(model, List.of(
                new DataTableWidget.Column("Level", DataTableWidget.ColumnType.NUMBER, 100.0f),
                new DataTableWidget.Column("Score", DataTableWidget.ColumnType.NUMBER, 100.0f),
                new DataTableWidget.Column("Name", DataTableWidget.ColumnType.TEXT, 200.0f)));
    }

    @Test
    void sortsFiftyThousandRowsOnTwoColumnsUnder25Millis() {
        DataTableWidget table = table(ROWS);
        for (int secondary : new int[] {1, 2}) {
            List<DataTableWidget.SortKey> keys = List.of(
                    new DataTableWidget.SortKey(0, true), new DataTableWidget.SortKey(secondary, false));
            long first = 0;
            long best = Long.MAX_VALUE;
            for (int run = 0; run < 15; run++) {
                // Jeder Lauf sortiert von der unsortierten Modellreihenfolge aus.
                long start = System.nanoTime();
                table.sortBy(keys);
                long took = System.nanoTime() - start;
                first = run == 0 ? took : first;
                best = Math.min(best, took);
            }
            int cores = Runtime.getRuntime().availableProcessors();
            double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
            boolean hard = cores >= 8 && load >= 0 && load < 0.5 * cores;
            System.out.printf("#1840 sort 50k secondary=%d first=%.2f ms best=%.2f ms cores=%d load=%.1f hard=%b%n",
                    secondary, first / 1e6, best / 1e6, cores, load, hard);
            if (hard) {
                assertTrue(best < 25_000_000L, "best=" + best);
            }
        }
    }

    @Test
    void primaryAndSecondaryOrderIsCorrectAndStable() {
        DataTableWidget table = table(ROWS);
        table.sortBy(List.of(new DataTableWidget.SortKey(0, true), new DataTableWidget.SortKey(1, false)));
        Random random = new Random(1840L);
        double[] level = new double[ROWS];
        double[] score = new double[ROWS];
        for (int i = 0; i < ROWS; i++) {
            level[i] = random.nextInt(100);
            score[i] = random.nextInt(1_000_000);
            random.nextInt(1_000_000);
        }
        for (int i = 1; i < ROWS; i++) {
            int a = table.modelRowAt(i - 1);
            int b = table.modelRowAt(i);
            assertTrue(level[a] < level[b] || level[a] == level[b] && (score[a] > score[b]
                    || score[a] == score[b] && a < b), "Zeile " + i);
        }
    }

    @Test
    void headerStaysStickyResizesSortsAndShiftSelectsViaRealInput() {
        DataTableWidget table = table(1000);
        Fixed root = new Fixed();
        root.addChildAt(table, 0.0f, 0.0f, 400.0f, 268.0f);
        Screen screen = new Screen("table", 10, true);
        screen.setRoot(root);
        ScreenManager manager = new ScreenManager();
        manager.showScreen(screen);
        InputManager input = new InputManager();
        input.updateLetterboxViewport(1920, 1080);
        manager.update(0.016, input);

        Rect2f header = table.getHeaderBounds();
        table.getBody().scrollToRow(500);
        manager.update(0.016, input);
        assertEquals(header, table.getHeaderBounds());
        assertEquals(500, table.getBody().getFirstVisibleRow());
        assertTrue(table.getBody().getPoolSize() <= 12, "virtualisiert");
        table.getBody().scrollToRow(0);

        press(manager, input, 100.0, 10.0);
        move(manager, input, 160.0, 10.0);
        release(manager, input);
        assertEquals(160.0f, table.getColumnWidth(0), 0.01f);
        move(manager, input, 250.0, 10.0);
        assertEquals(160.0f, table.getColumnWidth(0), 0.01f, "nach dem Loslassen kein Ziehen mehr");
        assertTrue(table.getSortKeys().isEmpty());

        click(manager, input, 50.0, 10.0);
        shift(input, true);
        click(manager, input, 200.0, 10.0);
        shift(input, false);
        assertEquals(List.of(new DataTableWidget.SortKey(0, true), new DataTableWidget.SortKey(1, true)),
                table.getSortKeys());

        click(manager, input, 50.0, 28.0 + 24.0 * 1 + 5.0);
        shift(input, true);
        click(manager, input, 50.0, 28.0 + 24.0 * 4 + 5.0);
        shift(input, false);
        List<Integer> selected = table.getSelectedModelRows();
        assertEquals(4, selected.size());
        for (int view = 1; view <= 4; view++) {
            assertTrue(selected.contains(table.modelRowAt(view)));
        }
    }

    private static void shift(InputManager input, boolean down) {
        input.onKey(GLFW.GLFW_KEY_LEFT_SHIFT, 0, down ? GLFW.GLFW_PRESS : GLFW.GLFW_RELEASE, 0);
    }

    private static void click(ScreenManager manager, InputManager input, double x, double y) {
        press(manager, input, x, y);
        release(manager, input);
    }

    private static void press(ScreenManager manager, InputManager input, double x, double y) {
        input.onCursorPos(x, y);
        input.onMouseButton(GLFW.GLFW_MOUSE_BUTTON_LEFT, GLFW.GLFW_PRESS, 0);
        manager.update(0.016, input);
        input.endFrame();
    }

    private static void move(ScreenManager manager, InputManager input, double x, double y) {
        input.onCursorPos(x, y);
        manager.update(0.016, input);
        input.endFrame();
    }

    private static void release(ScreenManager manager, InputManager input) {
        input.onMouseButton(GLFW.GLFW_MOUSE_BUTTON_LEFT, GLFW.GLFW_RELEASE, 0);
        manager.update(0.016, input);
        input.endFrame();
    }
}

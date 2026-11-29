package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.parser.VJavaParser;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #1823}: CSS-Grid-Layout-Engine. */
class GridLayoutSolverTest {

    private static final float NAN = Float.NaN;
    private final GridLayoutSolver solver = new GridLayoutSolver();

    private static GridLayoutSolver.Item item(float w, float h) {
        return new GridLayoutSolver.Item().content(w, h);
    }

    @Test
    void frTracksAndAutoRows() {
        GridLayoutSolver.Template t = new GridLayoutSolver.Template().columns("200px 1fr 1fr");
        GridLayoutSolver.Result r = solver.solve(t, 600, NAN, List.of(item(0, 50), item(0, 30), item(0, 40)));
        assertArrayEquals(new float[] {200, 200, 200}, r.columnSizes());
        assertEquals(List.of(new Rect2f(0, 0, 200, 50), new Rect2f(200, 0, 200, 50), new Rect2f(400, 0, 200, 50)),
                r.items());
        assertEquals(50.0f, r.height());
    }

    @Test
    void templateAreasWithGaps() {
        GridLayoutSolver.Template t = new GridLayoutSolver.Template()
                .columns("150px 1fr").rows("60px 1fr 40px")
                .areas("head head", "side main", "foot foot")
                .gap(10, 10);
        GridLayoutSolver.Result r = solver.solve(t, 800, 600, List.of(
                new GridLayoutSolver.Item().area("head"),
                new GridLayoutSolver.Item().area("side"),
                new GridLayoutSolver.Item().area("main"),
                new GridLayoutSolver.Item().area("foot")));
        assertEquals(new Rect2f(0, 0, 800, 60), r.items().get(0));
        assertEquals(new Rect2f(0, 70, 150, 480), r.items().get(1));
        assertEquals(new Rect2f(160, 70, 640, 480), r.items().get(2));
        assertEquals(new Rect2f(0, 560, 800, 40), r.items().get(3));
    }

    @Test
    void minmaxIsMaximizedBeforeFlexibleTracks() {
        GridLayoutSolver.Template t = new GridLayoutSolver.Template().columns("minmax(100px, 200px) 1fr");
        GridLayoutSolver.Result r = solver.solve(t, 500, NAN, List.of(item(0, 10), item(0, 10)));
        assertArrayEquals(new float[] {200, 300}, r.columnSizes());
    }

    @Test
    void repeatAutoFillAndImplicitRows() {
        GridLayoutSolver.Template t = new GridLayoutSolver.Template()
                .columns("repeat(auto-fill, 100px)").gap(10, 10);
        List<GridLayoutSolver.Item> items = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            items.add(item(0, 20));
        }
        GridLayoutSolver.Result r = solver.solve(t, 350, NAN, items);
        assertEquals(3, r.columnSizes().length);
        assertEquals(2, r.rowSizes().length);
        assertEquals(new Rect2f(0, 30, 100, 20), r.items().get(3));
        assertEquals(new Rect2f(110, 30, 100, 20), r.items().get(4));
    }

    @Test
    void columnAndRowSpansWithAutoPlacement() {
        GridLayoutSolver.Template t = new GridLayoutSolver.Template().columns("repeat(4, 1fr)");
        GridLayoutSolver.Result r = solver.solve(t, 400, NAN, List.of(
                new GridLayoutSolver.Item().column("1 / span 2").row("1").content(0, 30),
                new GridLayoutSolver.Item().column("3 / span 2").row("1 / span 2").content(0, 100),
                item(0, 40),
                item(0, 10)));
        assertEquals(new Rect2f(0, 0, 200, 45), r.items().get(0));
        assertEquals(new Rect2f(200, 0, 200, 100), r.items().get(1));
        assertEquals(new Rect2f(0, 45, 100, 55), r.items().get(2));
        assertEquals(new Rect2f(100, 45, 100, 55), r.items().get(3));
    }

    @Test
    void implicitColumnsUseGridAutoColumns() {
        GridLayoutSolver.Template t = new GridLayoutSolver.Template().columns("100px").autoTracks("50px", "auto");
        GridLayoutSolver.Result r = solver.solve(t, 400, NAN, List.of(
                new GridLayoutSolver.Item().column("3").row("1").content(0, 20)));
        assertEquals(3, r.columnSizes().length);
        assertEquals(new Rect2f(150, 0, 50, 20), r.items().get(0));
    }

    @Test
    void rowsAreSizedAfterColumnsForHeightForWidthContent() {
        GridLayoutSolver.Template t = new GridLayoutSolver.Template().columns("1fr 1fr");
        GridLayoutSolver.Result r = solver.solve(t, 400, NAN, List.of(
                new GridLayoutSolver.Item().heightForWidth(w -> 8000.0 / w),
                item(0, 10)));
        assertArrayEquals(new float[] {40}, r.rowSizes());
    }

    @Test
    void autoTracksStretchIntoFreeSpace() {
        GridLayoutSolver.Template t = new GridLayoutSolver.Template().columns("auto 100px");
        GridLayoutSolver.Result r = solver.solve(t, 400, NAN, List.of(item(50, 10), item(0, 10)));
        assertArrayEquals(new float[] {300, 100}, r.columnSizes());
    }

    @Test
    void invalidTemplatesAreRejected() {
        GridLayoutSolver.Template t = new GridLayoutSolver.Template();
        assertThrows(IllegalArgumentException.class, () -> t.areas("a b", "b a"));
        assertThrows(IllegalArgumentException.class, () -> t.areas("a b", "c"));
        assertThrows(IllegalArgumentException.class, () -> GridLayoutSolver.parseSingleTrack("12xy"));
    }

    private record Spec(GridLayoutSolver.Template template, float width, float height,
                        List<GridLayoutSolver.Item> items) {
    }

    private static List<Spec> complexSpecs() {
        String[] columns = {
            "200px 1fr 2fr",
            "repeat(auto-fill, minmax(80px, 120px))",
            "minmax(100px, 1fr) repeat(3, 1fr) 15%",
            "auto 1fr auto",
            "repeat(2, 60px 1fr) minmax(50px, auto)",
            "120px repeat(auto-fill, 90px) 120px"
        };
        String[] rows = {"", "60px 1fr", "auto auto 1fr", "repeat(3, minmax(40px, auto))", "10% 1fr 2fr"};
        Random random = new Random(1823);
        List<Spec> specs = new ArrayList<>();
        for (int s = 0; s < 50; s++) {
            GridLayoutSolver.Template t = new GridLayoutSolver.Template()
                    .columns(columns[s % columns.length])
                    .rows(rows[s % rows.length])
                    .autoTracks("minmax(30px, auto)", s % 2 == 0 ? "auto" : "48px")
                    .gap(random.nextInt(12), random.nextInt(12));
            List<GridLayoutSolver.Item> items = new ArrayList<>();
            if (s % 3 == 0) {
                t.areas("head head head", "nav main side", "foot foot foot");
                items.add(new GridLayoutSolver.Item().area("head").content(0, 40));
                items.add(new GridLayoutSolver.Item().area("nav").content(90, 0));
                items.add(new GridLayoutSolver.Item().area("main").heightForWidth(w -> 50_000.0 / Math.max(1, w)));
                items.add(new GridLayoutSolver.Item().area("side").content(60, 120));
                items.add(new GridLayoutSolver.Item().area("foot").content(0, 30));
            }
            int count = 20 + random.nextInt(25);
            for (int i = 0; i < count; i++) {
                GridLayoutSolver.Item it = new GridLayoutSolver.Item()
                        .content(random.nextInt(140), 10 + random.nextInt(90));
                int kind = random.nextInt(6);
                if (kind == 0) {
                    it.column("span " + (1 + random.nextInt(2)));
                } else if (kind == 1) {
                    it.row((4 + random.nextInt(6)) + " / span 2");
                } else if (kind == 2) {
                    it.column((1 + random.nextInt(3)) + " / span " + (1 + random.nextInt(2)))
                            .row(Integer.toString(5 + random.nextInt(8)));
                } else if (kind == 3) {
                    it.heightForWidth(w -> 4000.0 / Math.max(1.0, w));
                }
                items.add(it);
            }
            float height = s % 4 == 0 ? Float.NaN : 1600 + random.nextInt(800);
            specs.add(new Spec(t, 900 + random.nextInt(900), height, items));
        }
        return specs;
    }

    @Test
    void fiftyComplexSpecsAreDeterministicAndFasterThanBudget() {
        List<Spec> specs = complexSpecs();
        assertEquals(50, specs.size());
        List<GridLayoutSolver.Result> first = new ArrayList<>();
        for (Spec s : specs) {
            first.add(solver.solve(s.template(), s.width(), s.height(), s.items()));
        }
        // Determinismus: frischer Solver, umgekehrte Reihenfolge, identische Bounds (bitgenau).
        GridLayoutSolver other = new GridLayoutSolver();
        for (int i = specs.size() - 1; i >= 0; i--) {
            Spec s = specs.get(i);
            assertEquals(first.get(i), other.solve(s.template(), s.width(), s.height(), s.items()),
                    "Spezifikation " + i);
            for (Rect2f r : first.get(i).items()) {
                assertTrue(Float.isFinite(r.x()) && Float.isFinite(r.y())
                        && r.width() >= 0 && r.height() >= 0, "Spezifikation " + i + ": " + r);
            }
        }
        // Aufwärmen.
        for (int round = 0; round < 200; round++) {
            for (Spec s : specs) {
                solver.solve(s.template(), s.width(), s.height(), s.items());
            }
        }
        int runs = 51;
        double worstMedianMs = 0.0;
        for (Spec s : specs) {
            long[] samples = new long[runs];
            for (int k = 0; k < runs; k++) {
                long t0 = System.nanoTime();
                solver.solve(s.template(), s.width(), s.height(), s.items());
                samples[k] = System.nanoTime() - t0;
            }
            Arrays.sort(samples);
            worstMedianMs = Math.max(worstMedianMs, samples[runs / 2] / 1.0e6);
        }
        System.out.printf("GridLayoutSolver: schlechtester Median je Layout-Pass = %.4f ms%n", worstMedianMs);
        assertTrue(worstMedianMs < 0.3, "Layout-Pass zu langsam: " + worstMedianMs + " ms");
    }

    @Test
    void cssGridIsBuiltFromVJavaWithTemplateAreas() {
        String script = """
                screen hud():
                    cssgrid columns "150px 1fr" rows "60px 1fr" areas "head head | side main" gap 10:
                        xsize 800
                        ysize 400
                        text "Titel" grid_area "head"
                        textbutton "Menü" grid_area "side"
                        textbutton "Inhalt" grid_area "main"
                """;
        VJavaAst.ScriptFileAst ast = VJavaParser.parse(Path.of("hud.vjava"), script);
        Screen screen = ScreenAstBuilder.build(ast.screens().get(0), null, ignored -> {
        });
        CssGridBox grid = assertInstanceOf(CssGridBox.class, screen.getRoot().getChildren().get(0));
        grid.layout(new Rect2f(0, 0, 800, 400));
        assertEquals(new Rect2f(0, 0, 800, 60), grid.getChildren().get(0).getBounds());
        assertEquals(new Rect2f(0, 70, 150, 330), grid.getChildren().get(1).getBounds());
        assertEquals(new Rect2f(160, 70, 640, 330), grid.getChildren().get(2).getBounds());
    }
}

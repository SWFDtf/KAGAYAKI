package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.parser.VJavaParser;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleUnaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code #1822}: WPT-artige Flexbox-Layout-Assertions im Stil von {@code check-layout-th.js}.
 *
 * <p>Jede Assertion prüft ein Element (Offset x/y, Breite, Höhe) mit höchstens {@code 0.5 px} Abweichung, wie es
 * {@code checkLayout()} mit {@code data-offset-x}/{@code data-offset-y}/{@code data-expected-width}/
 * {@code data-expected-height} tut. Die 60 Grundfälle sind den Themen der WPT-Verzeichnisse
 * {@code css/css-flexbox} nachgebildet (justify-content, flex-grow/-shrink/-basis, min/max-Klemmung,
 * align-items/-self/-content, wrap/wrap-reverse, row/column-reverse, gap, intrinsische Größe, Margins) und werden
 * zusätzlich transponiert (Zeile ↔ Spalte, entspricht den vertikalen WPT-Varianten) geprüft: 120 Assertions.</p>
 */
class FlexLayoutSolverTest {

    private static final float A = FlexLayoutSolver.AUTO;
    private static final float TOLERANCE = 0.5f;

    /** Testseitige, transponierbare Element-Beschreibung. */
    private static final class It {
        private float grow;
        private float shrink = 1.0f;
        private float basis = A;
        private float w = A;
        private float h = A;
        private float minW = A;
        private float minH = A;
        private float maxW = A;
        private float maxH = A;
        private float cw;
        private float ch;
        private float ml;
        private float mt;
        private float mr;
        private float mb;
        private FlexLayoutSolver.Align self = FlexLayoutSolver.Align.AUTO;
        private DoubleUnaryOperator crossFn;

        It size(float width, float height) {
            this.w = width;
            this.h = height;
            return this;
        }

        It flex(float g, float s, float b) {
            this.grow = g;
            this.shrink = s;
            this.basis = b;
            return this;
        }

        It shrink(float s) {
            this.shrink = s;
            return this;
        }

        It basis(float b) {
            this.basis = b;
            return this;
        }

        It min(float width, float height) {
            this.minW = width;
            this.minH = height;
            return this;
        }

        It max(float width, float height) {
            this.maxW = width;
            this.maxH = height;
            return this;
        }

        It content(float width, float height) {
            this.cw = width;
            this.ch = height;
            return this;
        }

        It margin(float l, float t, float r, float b) {
            this.ml = l;
            this.mt = t;
            this.mr = r;
            this.mb = b;
            return this;
        }

        It self(FlexLayoutSolver.Align a) {
            this.self = a;
            return this;
        }

        It cross(DoubleUnaryOperator f) {
            this.crossFn = f;
            return this;
        }

        FlexLayoutSolver.ItemStyle style(boolean t) {
            return new FlexLayoutSolver.ItemStyle()
                    .flex(grow, shrink, basis)
                    .size(t ? h : w, t ? w : h)
                    .minSize(t ? minH : minW, t ? minW : minH)
                    .maxSize(t ? maxH : maxW, t ? maxW : maxH)
                    .contentSize(t ? ch : cw, t ? cw : ch)
                    .margin(t ? mt : ml, t ? ml : mt, t ? mb : mr, t ? mr : mb)
                    .alignSelf(self)
                    .crossSizeForMain(crossFn);
        }
    }

    private record Case(
            String name,
            FlexLayoutSolver.Direction direction,
            FlexLayoutSolver.Wrap wrap,
            FlexLayoutSolver.Justify justify,
            FlexLayoutSolver.Align alignItems,
            FlexLayoutSolver.AlignContent alignContent,
            float width,
            float height,
            float rowGap,
            float columnGap,
            List<It> items,
            List<float[]> expected,
            float[] expectedContainer
    ) {
    }

    private static final class CaseBuilder {
        private final String name;
        private FlexLayoutSolver.Direction direction = FlexLayoutSolver.Direction.ROW;
        private FlexLayoutSolver.Wrap wrap = FlexLayoutSolver.Wrap.NOWRAP;
        private FlexLayoutSolver.Justify justify = FlexLayoutSolver.Justify.FLEX_START;
        private FlexLayoutSolver.Align alignItems = FlexLayoutSolver.Align.STRETCH;
        private FlexLayoutSolver.AlignContent alignContent = FlexLayoutSolver.AlignContent.STRETCH;
        private float width = 300.0f;
        private float height = 100.0f;
        private float rowGap;
        private float columnGap;
        private final List<It> items = new ArrayList<>();
        private final List<float[]> expected = new ArrayList<>();
        private float[] container;

        CaseBuilder(String name) {
            this.name = name;
        }

        CaseBuilder dir(FlexLayoutSolver.Direction d) {
            this.direction = d;
            return this;
        }

        CaseBuilder wrap(FlexLayoutSolver.Wrap w) {
            this.wrap = w;
            return this;
        }

        CaseBuilder justify(FlexLayoutSolver.Justify j) {
            this.justify = j;
            return this;
        }

        CaseBuilder items(FlexLayoutSolver.Align a) {
            this.alignItems = a;
            return this;
        }

        CaseBuilder content(FlexLayoutSolver.AlignContent a) {
            this.alignContent = a;
            return this;
        }

        CaseBuilder box(float w, float h) {
            this.width = w;
            this.height = h;
            return this;
        }

        CaseBuilder gap(float row, float column) {
            this.rowGap = row;
            this.columnGap = column;
            return this;
        }

        CaseBuilder item(It it, float x, float y, float w, float h) {
            items.add(it);
            expected.add(new float[] {x, y, w, h});
            return this;
        }

        CaseBuilder expectContainer(float w, float h) {
            this.container = new float[] {0.0f, 0.0f, w, h};
            return this;
        }

        Case build() {
            return new Case(name, direction, wrap, justify, alignItems, alignContent, width, height,
                    rowGap, columnGap, List.copyOf(items), List.copyOf(expected), container);
        }
    }

    private static It it() {
        return new It();
    }

    private static CaseBuilder c(String name) {
        return new CaseBuilder(name);
    }

    private static List<Case> baseCases() {
        FlexLayoutSolver.Align fs = FlexLayoutSolver.Align.FLEX_START;
        List<Case> cases = new ArrayList<>();
        cases.add(c("justify-content-center").justify(FlexLayoutSolver.Justify.CENTER).items(fs)
                .item(it().size(50, 20), 75, 0, 50, 20)
                .item(it().size(50, 20), 125, 0, 50, 20)
                .item(it().size(50, 20), 175, 0, 50, 20).build());
        cases.add(c("justify-content-space-between").justify(FlexLayoutSolver.Justify.SPACE_BETWEEN).items(fs)
                .item(it().size(50, 20), 0, 0, 50, 20)
                .item(it().size(50, 20), 125, 0, 50, 20)
                .item(it().size(50, 20), 250, 0, 50, 20).build());
        cases.add(c("flex-grow-ratios")
                .item(it().flex(1, 1, 0), 0, 0, 50, 100)
                .item(it().flex(2, 1, 0), 50, 0, 100, 100)
                .item(it().flex(3, 1, 0), 150, 0, 150, 100).build());
        cases.add(c("flex-shrink-weighted-by-basis").items(fs)
                .item(it().size(200, 20), 0, 0, 166.6667f, 20)
                .item(it().size(200, 20).shrink(2), 166.6667f, 0, 133.3333f, 20).build());
        cases.add(c("flex-grow-max-width-freeze").items(fs)
                .item(it().flex(1, 1, 0).size(A, 20).max(50, A), 0, 0, 50, 20)
                .item(it().flex(1, 1, 0).size(A, 20), 50, 0, 125, 20)
                .item(it().flex(1, 1, 0).size(A, 20), 175, 0, 125, 20).build());
        cases.add(c("flex-shrink-min-width-freeze").items(fs)
                .item(it().size(150, 20).min(140, A), 0, 0, 140, 20)
                .item(it().size(150, 20), 140, 0, 80, 20)
                .item(it().size(150, 20), 220, 0, 80, 20).build());
        cases.add(c("flex-basis-precedence").items(fs)
                .item(it().basis(100).size(50, 20), 0, 0, 100, 20)
                .item(it().size(80, 20), 100, 0, 80, 20)
                .item(it().size(A, 20).content(30, 0), 180, 0, 30, 20).build());
        cases.add(c("flex-direction-row-reverse").dir(FlexLayoutSolver.Direction.ROW_REVERSE).items(fs)
                .item(it().size(50, 20), 250, 0, 50, 20)
                .item(it().size(50, 20), 200, 0, 50, 20)
                .item(it().size(50, 20), 150, 0, 50, 20).build());
        cases.add(c("align-self-variants")
                .item(it().size(50, 20).self(fs), 0, 0, 50, 20)
                .item(it().size(50, 20).self(FlexLayoutSolver.Align.CENTER), 50, 40, 50, 20)
                .item(it().size(50, 20).self(FlexLayoutSolver.Align.FLEX_END), 100, 80, 50, 20)
                .item(it().size(50, A).self(FlexLayoutSolver.Align.STRETCH), 150, 0, 50, 100).build());
        cases.add(c("flex-wrap-lines").wrap(FlexLayoutSolver.Wrap.WRAP).box(300, 200).items(fs)
                .content(FlexLayoutSolver.AlignContent.FLEX_START)
                .item(it().size(120, 30), 0, 0, 120, 30)
                .item(it().size(120, 30), 120, 0, 120, 30)
                .item(it().size(120, 30), 0, 30, 120, 30)
                .item(it().size(120, 30), 120, 30, 120, 30).build());
        cases.add(c("align-content-center").wrap(FlexLayoutSolver.Wrap.WRAP).box(300, 200).items(fs)
                .content(FlexLayoutSolver.AlignContent.CENTER)
                .item(it().size(120, 30), 0, 70, 120, 30)
                .item(it().size(120, 30), 120, 70, 120, 30)
                .item(it().size(120, 30), 0, 100, 120, 30).build());
        cases.add(c("align-content-stretch").wrap(FlexLayoutSolver.Wrap.WRAP).box(300, 200)
                .item(it().size(120, A).content(0, 30), 0, 0, 120, 100)
                .item(it().size(120, A).content(0, 30), 120, 0, 120, 100)
                .item(it().size(120, A).content(0, 30), 0, 100, 120, 100).build());
        cases.add(c("flex-wrap-reverse").wrap(FlexLayoutSolver.Wrap.WRAP_REVERSE).box(300, 200).items(fs)
                .content(FlexLayoutSolver.AlignContent.FLEX_START)
                .item(it().size(120, 30), 0, 170, 120, 30)
                .item(it().size(120, 30), 120, 170, 120, 30)
                .item(it().size(120, 30), 0, 140, 120, 30).build());
        cases.add(c("column-justify-flex-end").dir(FlexLayoutSolver.Direction.COLUMN).box(100, 300)
                .justify(FlexLayoutSolver.Justify.FLEX_END)
                .item(it().size(A, 50), 0, 200, 100, 50)
                .item(it().size(A, 50), 0, 250, 100, 50).build());
        cases.add(c("column-reverse-align-center").dir(FlexLayoutSolver.Direction.COLUMN_REVERSE).box(100, 300)
                .items(FlexLayoutSolver.Align.CENTER)
                .item(it().size(40, 50), 30, 250, 40, 50)
                .item(it().size(40, 50), 30, 200, 40, 50).build());
        cases.add(c("column-gap-with-grow").gap(0, 10).items(fs)
                .item(it().flex(1, 1, 0).size(A, 20), 0, 0, 93.3333f, 20)
                .item(it().flex(1, 1, 0).size(A, 20), 103.3333f, 0, 93.3333f, 20)
                .item(it().flex(1, 1, 0).size(A, 20), 206.6667f, 0, 93.3333f, 20).build());
        cases.add(c("intrinsic-container-size").box(A, A)
                .item(it().size(40, A).content(0, 20), 0, 0, 40, 30)
                .item(it().size(60, 30), 40, 0, 60, 30)
                .expectContainer(100, 30).build());
        cases.add(c("two-pass-cross-size-for-main").box(300, A).items(fs)
                .item(it().flex(1, 1, 0).cross(w -> 6000.0 / w), 0, 0, 150, 40)
                .item(it().flex(1, 1, 0).cross(w -> 6000.0 / w), 150, 0, 150, 40)
                .expectContainer(300, 40).build());
        cases.add(c("margins").items(fs)
                .item(it().size(50, 20).margin(10, 5, 20, 0), 10, 5, 50, 20)
                .item(it().size(50, 20), 80, 0, 50, 20).build());
        cases.add(c("flex-shrink-zero").items(fs)
                .item(it().size(200, 20).shrink(0), 0, 0, 200, 20)
                .item(it().size(200, 20), 200, 0, 100, 20).build());
        cases.add(c("flex-grow-sum-below-one").items(fs)
                .item(it().flex(0.25f, 1, 0).size(A, 20), 0, 0, 75, 20)
                .item(it().flex(0.25f, 1, 0).size(A, 20), 75, 0, 75, 20).build());
        cases.add(c("stretch-clamped-by-max-height")
                .item(it().size(50, A).max(A, 60), 0, 0, 50, 60).build());
        return cases;
    }

    private static FlexLayoutSolver.Direction transpose(FlexLayoutSolver.Direction d) {
        return switch (d) {
            case ROW -> FlexLayoutSolver.Direction.COLUMN;
            case ROW_REVERSE -> FlexLayoutSolver.Direction.COLUMN_REVERSE;
            case COLUMN -> FlexLayoutSolver.Direction.ROW;
            case COLUMN_REVERSE -> FlexLayoutSolver.Direction.ROW_REVERSE;
        };
    }

    private static int runCase(Case k, boolean t, List<String> failures) {
        FlexLayoutSolver.ContainerStyle style = new FlexLayoutSolver.ContainerStyle()
                .direction(t ? transpose(k.direction()) : k.direction())
                .wrap(k.wrap())
                .justifyContent(k.justify())
                .alignItems(k.alignItems())
                .alignContent(k.alignContent())
                .size(t ? k.height() : k.width(), t ? k.width() : k.height())
                .gap(t ? k.columnGap() : k.rowGap(), t ? k.rowGap() : k.columnGap());
        List<FlexLayoutSolver.ItemStyle> styles = new ArrayList<>();
        for (It i : k.items()) {
            styles.add(i.style(t));
        }
        FlexLayoutSolver.Result result = new FlexLayoutSolver().solve(style, styles);
        int checked = 0;
        String label = k.name() + (t ? " [transponiert]" : "");
        for (int i = 0; i < k.expected().size(); i++) {
            float[] e = k.expected().get(i);
            float[] exp = t ? new float[] {e[1], e[0], e[3], e[2]} : e;
            check(label + " item " + i, exp, result.items().get(i), failures);
            checked++;
        }
        if (k.expectedContainer() != null) {
            float[] e = k.expectedContainer();
            float[] exp = t ? new float[] {e[1], e[0], e[3], e[2]} : e;
            check(label + " container", exp, new Rect2f(0, 0, result.width(), result.height()), failures);
            checked++;
        }
        return checked;
    }

    private static void check(String label, float[] exp, Rect2f actual, List<String> failures) {
        float[] act = {actual.x(), actual.y(), actual.width(), actual.height()};
        String[] names = {"offset-x", "offset-y", "width", "height"};
        for (int j = 0; j < 4; j++) {
            if (Math.abs(exp[j] - act[j]) > TOLERANCE) {
                failures.add(label + ": " + names[j] + " erwartet " + exp[j] + ", ist " + act[j]);
            }
        }
    }

    @Test
    void allPortedWptFlexboxAssertionsPassWithinHalfPixel() {
        List<String> failures = new ArrayList<>();
        int assertions = 0;
        for (Case k : baseCases()) {
            assertions += runCase(k, false, failures);
            assertions += runCase(k, true, failures);
        }
        assertEquals(120, assertions, "Anzahl der Layout-Assertions");
        assertTrue(failures.isEmpty(), String.join("\n", failures));
    }

    @Test
    void flexBoxContainerLaysOutChildrenAndIsBuiltFromVJava() {
        String script = """
                screen toolbar():
                    flexbox direction "row" justify "space-between" align_items "center" gap 10:
                        xsize 400
                        ysize 60
                        textbutton "A" xsize 80 ysize 30
                        textbutton "B" flex_grow 1 ysize 30
                        textbutton "C" xsize 80 ysize 30
                """;
        VJavaAst.ScriptFileAst ast = VJavaParser.parse(Path.of("toolbar.vjava"), script);
        Screen screen = ScreenAstBuilder.build(ast.screens().get(0), null, ignored -> {
        });
        UiNode box = screen.getRoot().getChildren().get(0);
        FlexBox flex = assertInstanceOf(FlexBox.class, box);
        flex.layout(new Rect2f(0, 0, 400, 60));
        List<UiNode> kids = flex.getChildren();
        assertEquals(new Rect2f(0, 15, 80, 30), kids.get(0).getBounds());
        assertEquals(90.0f, kids.get(1).getBounds().x(), TOLERANCE);
        assertEquals(220.0f, kids.get(1).getBounds().width(), TOLERANCE);
        assertEquals(new Rect2f(320, 15, 80, 30), kids.get(2).getBounds());
    }
}

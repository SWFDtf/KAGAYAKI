/*
 * Die erwarteten Zahlenwerte dieser Datei stammen aus den web-platform-tests (https://github.com/web-platform-tests/wpt),
 * Verzeichnis css/css-flexbox. Die WPT-Sammlung steht unter der 3-Klausel-BSD-Lizenz:
 *
 * Copyright (c) web-platform-tests contributors. All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without modification, are permitted provided that the
 * following conditions are met:
 * 1. Redistributions of source code must retain the above copyright notice, this list of conditions and the
 *    following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice, this list of conditions and the
 *    following disclaimer in the documentation and/or other materials provided with the distribution.
 * 3. Neither the name of the copyright holder nor the names of its contributors may be used to endorse or promote
 *    products derived from this software without specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND ANY EXPRESS OR IMPLIED WARRANTIES,
 * INCLUDING, BUT NOT LIMITED TO, THE IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL,
 * SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR
 * SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY,
 * WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE
 * OF THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 *
 * Die drei Quelldateien selbst tragen zusätzlich den Vermerk „Any copyright is dedicated to the Public Domain“ (CC0).
 * Übernommen wurden ausschließlich die data-expected-width/-height- und data-offset-x/-y-Werte; kein WPT-Code.
 */

package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code #1822}: 120 wörtlich aus WPT {@code css/css-flexbox} portierte {@code checkLayout()}-Assertions.
 *
 * <p>Jede Assertion entspricht einem von {@code checkLayout('.flexbox div')} geprüften Flex-Element und vergleicht
 * {@code data-offset-x}/{@code data-offset-y} (relativ zum Dokument, {@code body}-Margin 8 px) sowie
 * {@code data-expected-width}/{@code data-expected-height} mit höchstens {@code 0.5 px} Abweichung. Quellen:</p>
 * <ul>
 *   <li>{@code css/css-flexbox/align-content-horiz-001a.html} — 54 Elemente (vollständig)</li>
 *   <li>{@code css/css-flexbox/align-content-vert-001a.html} — 54 Elemente (vollständig)</li>
 *   <li>{@code css/css-flexbox/align-content-horiz-002.html} — 12 Elemente (Gruppen „default“ und
 *       {@code flex-start}, die ersten sechs Container)</li>
 * </ul>
 * <p>Die verschachtelten {@code .fixedSizeChild}-Elemente werden nicht gezählt; sie liegen nicht im Flex-Layout,
 * sondern bestimmen nur die Inhaltsgröße von {@code .b} (hier {@code contentSize}). Die Container-Herkunft folgt
 * dem Dokumentfluss der Quelldatei: horizontale Dateien {@code float: left} mit 20 px Breite und 2 px Außenabstand
 * rechts, vertikale Dateien Blockfluss mit 10 px Höhe und 2 px Außenabstand unten.</p>
 */
class WptFlexboxAlignContentPortTest {

    private static final float TOLERANCE = 0.5f;
    private static final float BODY_MARGIN = 8.0f;

    /** {@code align-content-horiz-001a.html}: Zeilen-Container 20×200, {@code flex-wrap: wrap}. */
    private static final Source HORIZ_001A = new Source("align-content-horiz-001a.html", true, false);
    /** {@code align-content-vert-001a.html}: Spalten-Container 200×10, {@code flex-wrap: wrap}. */
    private static final Source VERT_001A = new Source("align-content-vert-001a.html", false, false);
    /** {@code align-content-horiz-002.html}: Zeilen-Container 20×200, {@code flex-wrap: wrap-reverse}. */
    private static final Source HORIZ_002 = new Source("align-content-horiz-002.html", true, true);

    private record Source(String file, boolean horizontal, boolean wrapReverse) {
    }

    private record Expected(char cls, float width, float height, float offsetX, float offsetY) {
    }

    private record Box(Source source, int index, String alignContent, List<Expected> items) {
    }

    private static Expected item(char cls, float width, float height, float offsetX, float offsetY) {
        return new Expected(cls, width, height, offsetX, offsetY);
    }

    private static Box box(Source source, int index, String alignContent, Expected... items) {
        return new Box(source, index, alignContent, List.of(items));
    }

    private static List<Box> boxes() {
        return List.of(
                box(HORIZ_001A, 0, "normal", item('a', 20, 10, 8, 8)),
                box(HORIZ_001A, 1, "normal", item('a', 20, 10, 30, 8), item('b', 20, 110, 30, 98)),
                box(HORIZ_001A, 2, "normal", item('a', 20, 10, 52, 8),
                        item('b', 20, 70, 52, 58),
                        item('c', 20, 40, 52, 128)),
                box(HORIZ_001A, 3, "flex-start", item('a', 20, 10, 74, 8)),
                box(HORIZ_001A, 4, "flex-start", item('a', 20, 10, 96, 8), item('b', 20, 30, 96, 18)),
                box(HORIZ_001A, 5, "flex-start", item('a', 20, 10, 118, 8),
                        item('b', 20, 30, 118, 18),
                        item('c', 20, 40, 118, 48)),
                box(HORIZ_001A, 6, "flex-end", item('a', 20, 10, 140, 198)),
                box(HORIZ_001A, 7, "flex-end", item('a', 20, 10, 162, 168), item('b', 20, 30, 162, 178)),
                box(HORIZ_001A, 8, "flex-end", item('a', 20, 10, 184, 128),
                        item('b', 20, 30, 184, 138),
                        item('c', 20, 40, 184, 168)),
                box(HORIZ_001A, 9, "center", item('a', 20, 10, 206, 103)),
                box(HORIZ_001A, 10, "center", item('a', 20, 10, 228, 88), item('b', 20, 30, 228, 98)),
                box(HORIZ_001A, 11, "center", item('a', 20, 10, 250, 68),
                        item('b', 20, 30, 250, 78),
                        item('c', 20, 40, 250, 108)),
                box(HORIZ_001A, 12, "space-between", item('a', 20, 10, 272, 8)),
                box(HORIZ_001A, 13, "space-between", item('a', 20, 10, 294, 8), item('b', 20, 30, 294, 178)),
                box(HORIZ_001A, 14, "space-between", item('a', 20, 10, 316, 8),
                        item('b', 20, 30, 316, 78),
                        item('c', 20, 40, 316, 168)),
                box(HORIZ_001A, 15, "space-around", item('a', 20, 10, 338, 103)),
                box(HORIZ_001A, 16, "space-around", item('a', 20, 10, 360, 48), item('b', 20, 30, 360, 138)),
                box(HORIZ_001A, 17, "space-around", item('a', 20, 10, 382, 28),
                        item('b', 20, 30, 382, 78),
                        item('c', 20, 40, 382, 148)),
                box(HORIZ_001A, 18, "space-evenly", item('a', 20, 10, 404, 103)),
                box(HORIZ_001A, 19, "space-evenly", item('a', 20, 10, 426, 61), item('b', 20, 30, 426, 125)),
                box(HORIZ_001A, 20, "space-evenly", item('a', 20, 10, 448, 38),
                        item('b', 20, 30, 448, 78),
                        item('c', 20, 40, 448, 138)),
                box(HORIZ_001A, 21, "start", item('a', 20, 10, 470, 8)),
                box(HORIZ_001A, 22, "start", item('a', 20, 10, 492, 8), item('b', 20, 30, 492, 18)),
                box(HORIZ_001A, 23, "start", item('a', 20, 10, 514, 8),
                        item('b', 20, 30, 514, 18),
                        item('c', 20, 40, 514, 48)),
                box(HORIZ_001A, 24, "end", item('a', 20, 10, 536, 198)),
                box(HORIZ_001A, 25, "end", item('a', 20, 10, 558, 168), item('b', 20, 30, 558, 178)),
                box(HORIZ_001A, 26, "end", item('a', 20, 10, 580, 128),
                        item('b', 20, 30, 580, 138),
                        item('c', 20, 40, 580, 168)),
                box(VERT_001A, 0, "normal", item('a', 10, 10, 8, 8)),
                box(VERT_001A, 1, "normal", item('a', 10, 10, 8, 20), item('b', 110, 10, 98, 20)),
                box(VERT_001A, 2, "normal", item('a', 10, 10, 8, 32),
                        item('b', 70, 10, 58, 32),
                        item('c', 40, 10, 128, 32)),
                box(VERT_001A, 3, "flex-start", item('a', 10, 10, 8, 44)),
                box(VERT_001A, 4, "flex-start", item('a', 10, 10, 8, 56), item('b', 30, 10, 18, 56)),
                box(VERT_001A, 5, "flex-start", item('a', 10, 10, 8, 68),
                        item('b', 30, 10, 18, 68),
                        item('c', 40, 10, 48, 68)),
                box(VERT_001A, 6, "flex-end", item('a', 10, 10, 198, 80)),
                box(VERT_001A, 7, "flex-end", item('a', 10, 10, 168, 92), item('b', 30, 10, 178, 92)),
                box(VERT_001A, 8, "flex-end", item('a', 10, 10, 128, 104),
                        item('b', 30, 10, 138, 104),
                        item('c', 40, 10, 168, 104)),
                box(VERT_001A, 9, "center", item('a', 10, 10, 103, 116)),
                box(VERT_001A, 10, "center", item('a', 10, 10, 88, 128), item('b', 30, 10, 98, 128)),
                box(VERT_001A, 11, "center", item('a', 10, 10, 68, 140),
                        item('b', 30, 10, 78, 140),
                        item('c', 40, 10, 108, 140)),
                box(VERT_001A, 12, "space-between", item('a', 10, 10, 8, 152)),
                box(VERT_001A, 13, "space-between", item('a', 10, 10, 8, 164), item('b', 30, 10, 178, 164)),
                box(VERT_001A, 14, "space-between", item('a', 10, 10, 8, 176),
                        item('b', 30, 10, 78, 176),
                        item('c', 40, 10, 168, 176)),
                box(VERT_001A, 15, "space-around", item('a', 10, 10, 103, 188)),
                box(VERT_001A, 16, "space-around", item('a', 10, 10, 48, 200), item('b', 30, 10, 138, 200)),
                box(VERT_001A, 17, "space-around", item('a', 10, 10, 28, 212),
                        item('b', 30, 10, 78, 212),
                        item('c', 40, 10, 148, 212)),
                box(VERT_001A, 18, "space-evenly", item('a', 10, 10, 103, 224)),
                box(VERT_001A, 19, "space-evenly", item('a', 10, 10, 61, 236), item('b', 30, 10, 125, 236)),
                box(VERT_001A, 20, "space-evenly", item('a', 10, 10, 38, 248),
                        item('b', 30, 10, 78, 248),
                        item('c', 40, 10, 138, 248)),
                box(VERT_001A, 21, "start", item('a', 10, 10, 8, 260)),
                box(VERT_001A, 22, "start", item('a', 10, 10, 8, 272), item('b', 30, 10, 18, 272)),
                box(VERT_001A, 23, "start", item('a', 10, 10, 8, 284),
                        item('b', 30, 10, 18, 284),
                        item('c', 40, 10, 48, 284)),
                box(VERT_001A, 24, "end", item('a', 10, 10, 198, 296)),
                box(VERT_001A, 25, "end", item('a', 10, 10, 168, 308), item('b', 30, 10, 178, 308)),
                box(VERT_001A, 26, "end", item('a', 10, 10, 128, 320),
                        item('b', 30, 10, 138, 320),
                        item('c', 40, 10, 168, 320)),
                box(HORIZ_002, 0, "normal", item('a', 20, 10, 8, 198)),
                box(HORIZ_002, 1, "normal", item('a', 20, 10, 30, 198), item('b', 20, 110, 30, 8)),
                box(HORIZ_002, 2, "normal", item('a', 20, 10, 52, 198),
                        item('b', 20, 70, 52, 88),
                        item('c', 20, 40, 52, 48)),
                box(HORIZ_002, 3, "flex-start", item('a', 20, 10, 74, 198)),
                box(HORIZ_002, 4, "flex-start", item('a', 20, 10, 96, 198), item('b', 20, 30, 96, 168)),
                box(HORIZ_002, 5, "flex-start", item('a', 20, 10, 118, 198),
                        item('b', 20, 30, 118, 168),
                        item('c', 20, 40, 118, 128))
        );
    }

    /**
     * Prüft alle 120 portierten Elemente gegen den {@link FlexLayoutSolver}.
     */
    @Test
    void allPortedWptAlignContentAssertionsPassWithinHalfPixel() {
        FlexLayoutSolver solver = new FlexLayoutSolver();
        List<String> failures = new ArrayList<>();
        int checked = 0;
        for (Box box : boxes()) {
            FlexLayoutSolver.Result result = solver.solve(container(box), itemStyles(box));
            float originX = box.source().horizontal() ? BODY_MARGIN + box.index() * 22.0f : BODY_MARGIN;
            float originY = box.source().horizontal() ? BODY_MARGIN : BODY_MARGIN + box.index() * 12.0f;
            for (int i = 0; i < box.items().size(); i++) {
                Expected e = box.items().get(i);
                Rect2f r = result.items().get(i);
                checked++;
                if (Math.abs(originX + r.x() - e.offsetX()) > TOLERANCE
                        || Math.abs(originY + r.y() - e.offsetY()) > TOLERANCE
                        || Math.abs(r.width() - e.width()) > TOLERANCE
                        || Math.abs(r.height() - e.height()) > TOLERANCE) {
                    failures.add(box.source().file() + " #" + box.index() + " (" + box.alignContent() + ") ."
                            + e.cls() + "[" + i + "]: erwartet " + e + ", erhalten x=" + (originX + r.x()) + " y="
                            + (originY + r.y()) + " w=" + r.width() + " h=" + r.height());
                }
            }
        }
        assertEquals(120, checked, "genau 120 portierte WPT-Assertions");
        assertTrue(failures.isEmpty(), failures.size() + " Abweichungen:\n" + String.join("\n", failures));
    }

    private static FlexLayoutSolver.ContainerStyle container(Box box) {
        FlexLayoutSolver.ContainerStyle style = new FlexLayoutSolver.ContainerStyle()
                .wrap(box.source().wrapReverse() ? FlexLayoutSolver.Wrap.WRAP_REVERSE : FlexLayoutSolver.Wrap.WRAP)
                .alignContent(alignContent(box.alignContent(), box.source().wrapReverse()));
        if (box.source().horizontal()) {
            return style.direction(FlexLayoutSolver.Direction.ROW).size(20.0f, 200.0f);
        }
        return style.direction(FlexLayoutSolver.Direction.COLUMN).size(200.0f, 10.0f);
    }

    /**
     * Bildet den CSS-Wert auf den Solver ab. {@code normal} verhält sich im Flex-Container wie {@code stretch};
     * {@code start}/{@code end} beziehen sich auf die Blockrichtung des Containers und fallen bei
     * {@code wrap-reverse} mit {@code flex-end}/{@code flex-start} zusammen.
     */
    private static FlexLayoutSolver.AlignContent alignContent(String css, boolean wrapReverse) {
        return switch (css) {
            case "normal" -> FlexLayoutSolver.AlignContent.STRETCH;
            case "flex-start" -> FlexLayoutSolver.AlignContent.FLEX_START;
            case "flex-end" -> FlexLayoutSolver.AlignContent.FLEX_END;
            case "start" -> wrapReverse ? FlexLayoutSolver.AlignContent.FLEX_END
                    : FlexLayoutSolver.AlignContent.FLEX_START;
            case "end" -> wrapReverse ? FlexLayoutSolver.AlignContent.FLEX_START
                    : FlexLayoutSolver.AlignContent.FLEX_END;
            case "center" -> FlexLayoutSolver.AlignContent.CENTER;
            case "space-between" -> FlexLayoutSolver.AlignContent.SPACE_BETWEEN;
            case "space-around" -> FlexLayoutSolver.AlignContent.SPACE_AROUND;
            case "space-evenly" -> FlexLayoutSolver.AlignContent.SPACE_EVENLY;
            default -> throw new IllegalArgumentException(css);
        };
    }

    /** Übersetzt die Klassen {@code .a}/{@code .b}/{@code .c} der Quelldatei (alle {@code flex: none}). */
    private static List<FlexLayoutSolver.ItemStyle> itemStyles(Box box) {
        List<FlexLayoutSolver.ItemStyle> styles = new ArrayList<>();
        boolean horizontal = box.source().horizontal();
        for (Expected e : box.items()) {
            FlexLayoutSolver.ItemStyle s = new FlexLayoutSolver.ItemStyle().flex(0.0f, 0.0f, FlexLayoutSolver.AUTO);
            switch (e.cls()) {
                case 'a' -> s.size(horizontal ? 20.0f : 10.0f, 10.0f);
                case 'b' -> s.size(horizontal ? 20.0f : FlexLayoutSolver.AUTO,
                                horizontal ? FlexLayoutSolver.AUTO : 10.0f)
                        .contentSize(horizontal ? 10.0f : 30.0f, horizontal ? 30.0f : 5.0f);
                case 'c' -> s.size(horizontal ? 20.0f : 40.0f, horizontal ? 40.0f : 10.0f);
                default -> throw new IllegalArgumentException(String.valueOf(e.cls()));
            }
            styles.add(s);
        }
        return styles;
    }
}

package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ziele {@code #1853} und {@code #1854}. */
class StickyAndMasonryTest {

    private static Frame box(float height) {
        Frame frame = new Frame();
        frame.setPreferredSize(0.0f, height);
        return frame;
    }

    @Test
    void nextSectionPushesThePreviousHeaderPixelExactWithoutJitter() {
        StickyScrollContainer view = new StickyScrollContainer();
        Frame first = box(30);
        Frame second = box(30);
        view.addSection(first);
        for (int i = 0; i < 5; i++) {
            view.addRow(box(40));
        }
        view.addSection(second);
        for (int i = 0; i < 20; i++) {
            view.addRow(box(40));
        }
        view.layout(new Rect2f(10, 100, 300, 200));
        float previous = Float.MAX_VALUE;
        for (double scroll = 0.0; scroll <= 400.0; scroll += 0.37) {
            view.setScroll(0, scroll);
            float a = first.getBounds().y();
            float b = second.getBounds().y();
            assertEquals(Math.rint(a), a, 0.0f, "ganze Pixel");
            assertTrue(a <= previous, "kein Zittern bei " + scroll);
            previous = a;
            assertEquals(Math.max(100.0f + 230 - Math.round(scroll), 100.0f), b, 0.0f);
            float natural = 100.0f + 230 - Math.round(scroll);
            assertEquals(Math.min(100.0f, natural - 30.0f), a, 0.0f, "Vorgänger folgt pixelgenau bei " + scroll);
            assertTrue(a + 30.0f <= Math.max(b, 130.0f), "keine Überdeckung bei " + scroll);
            if (natural >= 100.0f && natural <= 130.0f) {
                assertEquals(b, a + 30.0f, 0.0f, "Kanten berühren sich bei " + scroll);
            }
        }
    }

    @Test
    void firstColumnSticksDuringHorizontalScrolling() {
        StickyScrollContainer view = new StickyScrollContainer();
        view.setColumnWidths(80, 600);
        Frame name = box(30);
        Frame cells = box(30);
        view.addRow(name, cells);
        view.layout(new Rect2f(0, 0, 300, 100));
        view.setScroll(137.4, 0);
        assertEquals(0.0f, name.getBounds().x());
        assertEquals(80.0f - 137.0f, cells.getBounds().x());
        assertEquals(cells, view.paintOrder().get(0), "erste Spalte liegt über den Zellen");
        view.setScroll(9999, 0);
        assertEquals(300.0, view.getScrollX(), 1e-9);
    }

    @Test
    void hundredRandomCardsStayBalancedForEverySeed() {
        double worst = 0.0;
        for (int seed = 0; seed < 2000; seed++) {
            Random random = new Random(seed);
            int columns = 2 + seed % 5;
            MasonryLayoutContainer masonry = new MasonryLayoutContainer().setColumns(columns, 8);
            List<Frame> cards = new ArrayList<>();
            double sum = 0.0;
            for (int i = 0; i < 100; i++) {
                Frame card = box(40 + random.nextFloat() * 460);
                sum += card.getPreferredHeight();
                cards.add(card);
                masonry.addChild(card);
            }
            masonry.layout(new Rect2f(0, 0, 1200, 800));
            float low = Float.MAX_VALUE;
            float high = 0.0f;
            for (float h : masonry.columnHeights()) {
                low = Math.min(low, h);
                high = Math.max(high, h);
            }
            worst = Math.max(worst, (high - low) / (sum / 100));
            // Keine Überlappung je Spalte.
            for (int i = 1; i < cards.size(); i++) {
                for (int j = 0; j < i; j++) {
                    assertTrue(!cards.get(i).getBounds().intersects(cards.get(j).getBounds()));
                }
            }
        }
        System.out.println("#1854 größte Spaltendifferenz / mittlere Kartenhöhe: " + worst);
        assertTrue(worst < 1.2, "Differenz " + worst);
    }

    @Test
    void cardsGoIntoTheShortestColumn() {
        MasonryLayoutContainer masonry = new MasonryLayoutContainer().setColumns(2, 0);
        Frame tall = box(200);
        Frame small = box(50);
        Frame next = box(60);
        masonry.addChild(tall);
        masonry.addChild(small);
        masonry.addChild(next);
        masonry.layout(new Rect2f(0, 0, 200, 500));
        assertEquals(new Rect2f(100, 50, 100, 60), next.getBounds());
        assertEquals(200.0f, masonry.measure(200, 0).y());
    }
}

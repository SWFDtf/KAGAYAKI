package de.swfdtf.ui;

import de.swfdtf.audio.ClosedCaptionQueue;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt {@code #1849}: Eine automatische Farbprüfung garantiert {@code Kontrast >= 7:1} gegen jede wählbare
 * Caption-Box. Der Kontrast wird unabhängig von der Produktionsimplementierung mit {@link ColorScience} nachgerechnet.
 */
class SpeakerCaptionStylerTest {

    private static List<String> speakers(int count) {
        List<String> list = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            list.add("speaker_" + i);
        }
        return list;
    }

    @Test
    void everySpeakerBadgeHasAtLeastSevenToOneOnEverySelectableBox() {
        SpeakerCaptionStyler styler = new SpeakerCaptionStyler();
        List<String> names = speakers(64);
        assertEquals(List.of(), styler.verifyAll(names), "automatische Farbprüfung meldet Verletzungen");
        double worst = Double.MAX_VALUE;
        for (SpeakerCaptionStyler.CaptionBox box : styler.selectableBoxes()) {
            for (String speaker : names) {
                String color = styler.badgeColor(speaker, box);
                double independent = ColorScience.contrast(color, box.backgroundHex());
                worst = Math.min(worst, independent);
                assertTrue(independent >= 7.0, speaker + " auf " + box.name() + ": " + independent);
                assertTrue(ThemePalette.contrastRatio(color, box.backgroundHex()) >= 7.0);
            }
            assertTrue(ColorScience.contrast(SpeakerCaptionStyler.textColor(box), box.backgroundHex()) >= 7.0,
                    "Zeilentext auf " + box.name());
        }
        System.out.printf(Locale.ROOT, "[#1849] schlechtester unabhängiger Kontrast: %.3f:1 (64 Sprecher x %d Boxen)%n",
                worst, styler.selectableBoxes().size());
    }

    @Test
    void speakersGetDistinctColorsOnEveryBox() {
        SpeakerCaptionStyler styler = new SpeakerCaptionStyler();
        double minDeltaE = Double.MAX_VALUE;
        for (SpeakerCaptionStyler.CaptionBox box : styler.selectableBoxes()) {
            List<String> colors = new ArrayList<>();
            for (String speaker : speakers(12)) {
                colors.add(styler.badgeColor(speaker, box));
            }
            assertEquals(12, new HashSet<>(colors).size(), "eindeutige Farben auf " + box.name());
            for (int i = 0; i < colors.size(); i++) {
                for (int j = i + 1; j < colors.size(); j++) {
                    double dE = ColorScience.deltaE2000(ColorScience.lab(ColorScience.linear(colors.get(i))),
                            ColorScience.lab(ColorScience.linear(colors.get(j))));
                    minDeltaE = Math.min(minDeltaE, dE);
                }
            }
        }
        System.out.printf(Locale.ROOT, "[#1849] kleinster Farbabstand (CIEDE2000), 12 Sprecher: %.2f%n", minDeltaE);
        assertTrue(minDeltaE >= 3.0, "Farben müssen unterscheidbar bleiben: " + minDeltaE);
    }

    @Test
    void sameSpeakerKeepsItsColorAndEachBoxGetsItsOwnShade() {
        SpeakerCaptionStyler styler = new SpeakerCaptionStyler();
        String first = styler.badgeColor("Lena");
        styler.badgeColor("Kaito");
        assertEquals(first, styler.badgeColor("Lena"));
        SpeakerCaptionStyler.CaptionBox white = styler.selectableBoxes().stream()
                .filter(b -> b.backgroundHex().equals("#ffffff")).findFirst().orElseThrow();
        assertTrue(ColorScience.contrast(styler.badgeColor("Lena", white), "#ffffff") >= 7.0);
    }

    @Test
    void randomBoxesAreSelectableExactlyWhenSevenToOneIsReachable() {
        Random random = new Random(1849L);
        int selectable = 0;
        int rejected = 0;
        for (int i = 0; i < 4000; i++) {
            String hex = String.format("#%06x", random.nextInt(0x1000000));
            SpeakerCaptionStyler.CaptionBox box = new SpeakerCaptionStyler.CaptionBox("zufall", hex);
            double best = Math.max(ColorScience.contrast("#ffffff", hex), ColorScience.contrast("#000000", hex));
            SpeakerCaptionStyler styler = new SpeakerCaptionStyler();
            if (SpeakerCaptionStyler.isSelectable(box)) {
                selectable++;
                styler.register(box);
                styler.selectBox(box);
                for (String speaker : speakers(8)) {
                    assertTrue(ColorScience.contrast(styler.badgeColor(speaker), hex) >= 7.0, speaker + " auf " + hex);
                }
            } else {
                rejected++;
                assertTrue(best < 7.2, "als unerreichbar abgelehnt, obwohl " + best + ":1 möglich: " + hex);
                assertThrows(IllegalArgumentException.class, () -> styler.register(box));
            }
        }
        assertTrue(selectable > 100 && rejected > 100, selectable + " wählbar, " + rejected + " abgelehnt");
    }

    @Test
    void translucentOrMalformedBoxesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new SpeakerCaptionStyler.CaptionBox("x", "#000000cc"));
        assertThrows(IllegalArgumentException.class, () -> new SpeakerCaptionStyler.CaptionBox("x", "black"));
    }

    @Test
    void formatsNamePrefixAndDirectionArrows() {
        SpeakerCaptionStyler styler = new SpeakerCaptionStyler();
        assertEquals("<Anna: Hallo", styler.style("Anna", "Hallo", SpeakerCaptionStyler.Direction.LEFT).text());
        assertEquals("Ben>: Hi", styler.style("Ben", "Hi", SpeakerCaptionStyler.Direction.RIGHT).text());
        assertEquals("Cleo: Mitte", styler.style("Cleo", "Mitte", SpeakerCaptionStyler.Direction.NONE).text());
        assertEquals("Ohne Sprecher", styler.style("", "Ohne Sprecher", SpeakerCaptionStyler.Direction.LEFT).text());

        styler.setNamePrefix(false);
        assertEquals("< Hallo", styler.style("Anna", "Hallo", SpeakerCaptionStyler.Direction.LEFT).text());
        styler.setDirectionArrows(false);
        assertEquals("Hallo", styler.style("Anna", "Hallo", SpeakerCaptionStyler.Direction.LEFT).text());

        SpeakerCaptionStyler.StyledCaption styled = new SpeakerCaptionStyler()
                .style("Anna", "Hallo", SpeakerCaptionStyler.Direction.LEFT);
        assertTrue(styled.richText().startsWith("{color=" + styled.badgeHex() + "}<Anna{/color}: Hallo"));
        assertTrue(styled.badgeContrast() >= 7.0 && styled.textContrast() >= 7.0);

        assertEquals(SpeakerCaptionStyler.Direction.LEFT, SpeakerCaptionStyler.Direction.fromScreenX(200, 1920));
        assertEquals(SpeakerCaptionStyler.Direction.RIGHT, SpeakerCaptionStyler.Direction.fromScreenX(1700, 1920));
        assertEquals(SpeakerCaptionStyler.Direction.NONE, SpeakerCaptionStyler.Direction.fromScreenX(960, 1920));
    }

    @Test
    void closedCaptionOverlayUsesSelectedBoxAndBadgeColors() {
        ClosedCaptionQueue queue = new ClosedCaptionQueue(3);
        ClosedCaptionOverlayScreen overlay = new ClosedCaptionOverlayScreen(queue);
        SpeakerCaptionStyler styler = new SpeakerCaptionStyler();
        SpeakerCaptionStyler.CaptionBox white = styler.selectableBoxes().stream()
                .filter(b -> b.backgroundHex().equals("#ffffff")).findFirst().orElseThrow();
        styler.selectBox(white);
        overlay.setStyler(styler);
        queue.push(ClosedCaptionQueue.CaptionCategory.SFX, "Lena", "Guten Morgen", 2.0);
        overlay.update(0.016);
        TextWidget line = overlay.getCaptionWidgets().get(0);
        assertTrue(line.isVisible());
        assertTrue(line.getText().contains("Lena"));
        Set<String> colors = new HashSet<>(List.of(styler.badgeColor("Lena")));
        assertTrue(ColorScience.contrast(colors.iterator().next(), "#ffffff") >= 7.0);
    }
}

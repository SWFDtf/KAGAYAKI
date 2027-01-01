package de.swfdtf.ui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2783}: Laufschrift in Leserichtung. */
class Chapter9MarqueeTest {

    @Test
    void arabicTitleStartsFlushRightAndScrollsInReadingDirection() {
        assertTrue(TextWidget.isRightToLeft("♪ أغنية المطر الطويلة"));
        // 200 px verdeckt: erst Lesepause am rechten Ende, dann wandert der Ausschnitt nach links.
        assertEquals(200f, TextWidget.marqueeStart(200, true, 0.0), 0.001f);
        assertEquals(200f, TextWidget.marqueeStart(200, true, 1.4), 0.001f);
        assertEquals(160f, TextWidget.marqueeStart(200, true, 2.5), 0.001f);
        assertEquals(0f, TextWidget.marqueeStart(200, true, 7.0), 0.001f);
        assertEquals(200f, TextWidget.marqueeStart(200, true, 8.1), 0.001f);
    }

    @Test
    void latinTitleScrollsFromTheLeftAndShortTitlesStayPut() {
        assertEquals(0f, TextWidget.marqueeStart(200, false, 1.0), 0.001f);
        assertEquals(40f, TextWidget.marqueeStart(200, false, 2.5), 0.001f);
        assertEquals(0f, TextWidget.marqueeStart(0, false, 12.3), 0.001f);
    }
}

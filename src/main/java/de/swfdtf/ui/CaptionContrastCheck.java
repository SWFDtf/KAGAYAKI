package de.swfdtf.ui;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Kontrastprüfung für Untertitel über beliebigen Spielhintergründen ({@code #2108}, WCAG 2.1): Die halbdurchsichtige
 * Box wird über helle, mittlere und dunkle Testfarben gelegt, maßgeblich ist der schlechteste Fall.
 */
public final class CaptionContrastCheck {

    /** Testhintergründe: Weiß, Mittelgrau, Schwarz sowie die Farben eines blinkenden Hintergrunds. */
    public static final List<String> BACKGROUNDS = List.of("#ffffff", "#808080", "#000000", "#ffff00", "#0000ff");

    private CaptionContrastCheck() {
    }

    /**
     * Schlechtestes Kontrastverhältnis über alle Testhintergründe.
     *
     * @param textHex    Textfarbe {@code #rrggbb}
     * @param boxHex     Boxfarbe {@code #rrggbb}
     * @param boxOpacity Deckkraft der Box, {@code 0..1}
     * @return Verhältnis, 1 bis 21
     */
    public static double worstRatio(String textHex, String boxHex, double boxOpacity) {
        double worst = 21.0;
        for (String background : BACKGROUNDS) {
            worst = Math.min(worst, ThemeContrastChecker.ratio(textHex, blend(boxHex, background, boxOpacity)));
        }
        return worst;
    }

    /**
     * Prüft eine Untertitelgestaltung.
     *
     * @param textHex    Textfarbe {@code #rrggbb}
     * @param boxHex     Boxfarbe {@code #rrggbb}
     * @param boxOpacity Deckkraft der Box, {@code 0..1}
     * @return Warnung, falls der schlechteste Fall unter 4,5:1 liegt
     */
    public static Optional<String> warning(String textHex, String boxHex, double boxOpacity) {
        double ratio = worstRatio(textHex, boxHex, boxOpacity);
        if (ratio >= ThemeContrastChecker.MINIMUM_RATIO) {
            return Optional.empty();
        }
        return Optional.of(String.format(Locale.GERMANY,
                "Untertitel-Kontrast %.1f:1 bei %.0f %% Box-Deckkraft, mindestens 4,5:1 nötig.",
                ratio, boxOpacity * 100));
    }

    private static String blend(String top, String bottom, double opacity) {
        StringBuilder mixed = new StringBuilder("#");
        for (int i = 1; i < 7; i += 2) {
            int a = Integer.parseInt(top.substring(i, i + 2), 16);
            int b = Integer.parseInt(bottom.substring(i, i + 2), 16);
            mixed.append(String.format(Locale.ROOT, "%02x", Math.round(a * opacity + b * (1 - opacity))));
        }
        return mixed.toString();
    }
}

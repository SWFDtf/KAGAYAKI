package de.swfdtf.ui;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Sprecher-farbcodierte Barrierefreiheits-Captions ({@code #1849}): ordnet Sprechern eindeutige, WCAG-geprüfte
 * Badge-Farben, optionale Namenspräfixe und Richtungspfeile ({@code <Links}, {@code Rechts>}) zu.
 *
 * <p>Die Badge-Farbe ist die Schriftfarbe des Sprecherkürzels auf der gewählten {@link CaptionBox}. Sie wird für jede
 * Box so erzeugt, dass {@link #MIN_CONTRAST} ({@code 7:1}, WCAG AAA) nach der Rundung auf {@code #RRGGBB} erreicht ist.
 * Eine {@code CaptionBox} ist nur wählbar, wenn dieser Kontrast überhaupt erreichbar ist: bei Boxen mit
 * Leuchtdichte zwischen {@code 0.093} und {@code 0.30} gibt es weder hell noch dunkel eine Farbe mit {@code 7:1};
 * {@link #register(CaptionBox)} lehnt sie ab. Boxen sind deckend ({@code #RRGGBB}), da ein transparenter Hintergrund
 * keinen Kontrast garantieren kann.</p>
 */
public final class SpeakerCaptionStyler {

    /** Geforderter Mindestkontrast (WCAG 2.1 AAA, normaler Text). */
    public static final double MIN_CONTRAST = 7.0;

    /** Sicherheitsabstand gegen Rundung und Abweichungen der Linearisierungsschwelle (0.03928 vs. 0.04045). */
    private static final double TARGET_CONTRAST = 7.1;

    private static final double GOLDEN_ANGLE_DEGREES = 137.50776405003785;
    private static final double SATURATION = 0.78;

    /** Anzeige der Sprecherrichtung. */
    public enum Direction {
        /** Sprecher links im Bild: {@code <Name}. */
        LEFT,
        /** Sprecher rechts im Bild: {@code Name>}. */
        RIGHT,
        /** Mittig oder unbekannt: kein Pfeil. */
        NONE;

        /**
         * Leitet die Richtung aus der horizontalen Position des Sprechers ab.
         *
         * @param speakerX    Mitte des Sprechers in Bildkoordinaten
         * @param screenWidth Bildbreite
         * @return {@link #LEFT} im linken, {@link #RIGHT} im rechten Drittel, sonst {@link #NONE}
         */
        public static Direction fromScreenX(float speakerX, float screenWidth) {
            if (!(screenWidth > 0.0f) || Float.isNaN(speakerX)) {
                return NONE;
            }
            float t = speakerX / screenWidth;
            return t < 1.0f / 3.0f ? LEFT : t > 2.0f / 3.0f ? RIGHT : NONE;
        }
    }

    /**
     * Wählbare, deckende Caption-Box.
     *
     * @param name          Anzeigename
     * @param backgroundHex Hintergrund als {@code #RRGGBB}
     */
    public record CaptionBox(String name, String backgroundHex) {

        /** Prüft Name und Farbformat. */
        public CaptionBox {
            Objects.requireNonNull(name, "name");
            if (backgroundHex == null || !backgroundHex.matches("#[0-9a-fA-F]{6}")) {
                throw new IllegalArgumentException("Caption-Box braucht deckendes #RRGGBB: " + backgroundHex);
            }
            backgroundHex = backgroundHex.toLowerCase(Locale.ROOT);
        }
    }

    /**
     * Fertig gestylte Caption-Zeile.
     *
     * @param label         Präfix aus Namen und Pfeil (leer ohne Präfix)
     * @param body          gesprochener Text
     * @param badgeHex      Farbe des Sprecher-Badges
     * @param textHex       Farbe des Zeilentextes
     * @param boxHex        Farbe der Caption-Box
     * @param direction     Richtung
     * @param badgeContrast Kontrast Badge zu Box
     * @param textContrast  Kontrast Text zu Box
     */
    public record StyledCaption(String label, String body, String badgeHex, String textHex, String boxHex,
            Direction direction, double badgeContrast, double textContrast) {

        /**
         * Liefert den Anzeigetext inklusive Präfix und Pfeil.
         *
         * @return Text ohne Auszeichnung
         */
        public String text() {
            return label.isEmpty() ? body : label + separator() + body;
        }

        /**
         * Liefert den Text mit eingefärbtem Sprecher-Badge ({@code {color=…}}-Tag des Rich-Text-Parsers).
         *
         * @return Text mit Auszeichnung
         */
        public String richText() {
            return label.isEmpty() ? body : "{color=" + badgeHex + "}" + label + "{/color}" + separator() + body;
        }

        private String separator() {
            return label.equals("<") || label.equals(">") ? " " : ": ";
        }
    }

    /** Vorgegebene wählbare Boxen (alle erfüllen {@link #MIN_CONTRAST} mit Farbe, Text und Pfeil). */
    public static final List<CaptionBox> DEFAULT_BOXES = List.of(
            new CaptionBox("Schwarz", "#000000"),
            new CaptionBox("Dark Slate", "#0d0e15"),
            new CaptionBox("Nachtblau", "#10182c"),
            new CaptionBox("Dunkelgrün", "#0f2418"),
            new CaptionBox("Weiß", "#ffffff"),
            new CaptionBox("Papier", "#f6f1e3"),
            new CaptionBox("Hellgrau", "#e8e8e8"));

    private final List<CaptionBox> boxes = new ArrayList<>(DEFAULT_BOXES);
    private final Map<String, Integer> speakerIndex = new LinkedHashMap<>();
    private CaptionBox selected = DEFAULT_BOXES.get(1);
    private boolean namePrefix = true;
    private boolean directionArrows = true;

    /** Erzeugt einen Styler mit {@link #DEFAULT_BOXES} und der Box {@code Dark Slate}. */
    public SpeakerCaptionStyler() {
    }

    /**
     * Prüft, ob für die Box Farben mit {@link #MIN_CONTRAST} existieren.
     *
     * @param box Box
     * @return {@code true}, wenn sie wählbar ist
     */
    public static boolean isSelectable(CaptionBox box) {
        double luminance = ThemePalette.relativeLuminance(box.backgroundHex());
        return luminance <= (1.05 / TARGET_CONTRAST) - 0.05 || luminance >= TARGET_CONTRAST * 0.05 - 0.05;
    }

    /**
     * Nimmt eine zusätzliche Box in die Auswahl auf.
     *
     * @param box Box
     * @throws IllegalArgumentException wenn {@code 7:1} nicht erreichbar ist
     */
    public void register(CaptionBox box) {
        if (!isSelectable(box)) {
            throw new IllegalArgumentException("Kein Kontrast >= 7:1 erreichbar auf " + box.backgroundHex());
        }
        if (!boxes.contains(box)) {
            boxes.add(box);
        }
    }

    /**
     * Liefert alle wählbaren Boxen.
     *
     * @return unveränderliche Liste
     */
    public List<CaptionBox> selectableBoxes() {
        return List.copyOf(boxes);
    }

    /**
     * Wählt die aktive Box.
     *
     * @param box Box (muss registriert sein)
     */
    public void selectBox(CaptionBox box) {
        if (!boxes.contains(Objects.requireNonNull(box, "box"))) {
            throw new IllegalArgumentException("Box nicht wählbar: " + box);
        }
        this.selected = box;
    }

    /**
     * Liefert die aktive Box.
     *
     * @return Box
     */
    public CaptionBox selectedBox() {
        return selected;
    }

    /**
     * Schaltet den Namenspräfix ein oder aus.
     *
     * @param enabled {@code true} für {@code Name:}
     */
    public void setNamePrefix(boolean enabled) {
        this.namePrefix = enabled;
    }

    /**
     * Schaltet die Richtungspfeile ein oder aus.
     *
     * @param enabled {@code true} für {@code <} und {@code >}
     */
    public void setDirectionArrows(boolean enabled) {
        this.directionArrows = enabled;
    }

    /**
     * Liefert die Badge-Farbe eines Sprechers auf der aktiven Box. Sprecher erhalten in Reihenfolge ihres ersten
     * Auftretens verschiedene Farbtöne (Goldener Winkel).
     *
     * @param speaker Sprecher-ID
     * @return {@code #RRGGBB} mit Kontrast {@code >= 7:1} zur aktiven Box
     */
    public String badgeColor(String speaker) {
        return badgeColor(speaker, selected);
    }

    /**
     * Liefert die Badge-Farbe eines Sprechers auf einer beliebigen wählbaren Box.
     *
     * @param speaker Sprecher-ID
     * @param box     Box (nach {@link #isSelectable(CaptionBox)})
     * @return {@code #RRGGBB} mit Kontrast {@code >= 7:1} zur Box
     */
    public String badgeColor(String speaker, CaptionBox box) {
        Objects.requireNonNull(speaker, "speaker");
        if (!isSelectable(box)) {
            throw new IllegalArgumentException("Box nicht wählbar: " + box);
        }
        int index = speakerIndex.computeIfAbsent(speaker, ignored -> speakerIndex.size());
        return colorFor(index, box);
    }

    /**
     * Liefert die Textfarbe der Zeile auf der Box (Schwarz oder Weiß, je nach größerem Kontrast).
     *
     * @param box Box
     * @return {@code #000000} oder {@code #ffffff}
     */
    public static String textColor(CaptionBox box) {
        return ThemePalette.contrastRatio("#ffffff", box.backgroundHex())
                >= ThemePalette.contrastRatio("#000000", box.backgroundHex()) ? "#ffffff" : "#000000";
    }

    /**
     * Stylt eine Caption-Zeile.
     *
     * @param speaker   Sprecher-ID (leer: keine Sprecheranzeige)
     * @param text      gesprochener Text
     * @param direction Richtung
     * @return gestylte Zeile
     */
    public StyledCaption style(String speaker, String text, Direction direction) {
        Objects.requireNonNull(text, "text");
        Direction dir = direction != null ? direction : Direction.NONE;
        boolean named = speaker != null && !speaker.isBlank();
        String badge = named ? badgeColor(speaker) : textColor(selected);
        String label = "";
        if (named) {
            label = namePrefix ? speaker : "";
            if (directionArrows && dir == Direction.LEFT) {
                label = "<" + label;
            } else if (directionArrows && dir == Direction.RIGHT) {
                label = label + ">";
            }
        }
        String textHex = textColor(selected);
        return new StyledCaption(label, text, badge, textHex, selected.backgroundHex(), dir,
                ThemePalette.contrastRatio(badge, selected.backgroundHex()),
                ThemePalette.contrastRatio(textHex, selected.backgroundHex()));
    }

    /**
     * Automatische Farbprüfung: erzeugt für alle gegebenen Sprecher auf jeder wählbaren Box die Badge-Farbe und
     * liefert alle Verletzungen von {@link #MIN_CONTRAST} oder der Eindeutigkeit.
     *
     * @param speakers Sprecher-IDs
     * @return Fehlermeldungen; leer, wenn alles in Ordnung ist
     */
    public List<String> verifyAll(List<String> speakers) {
        List<String> problems = new ArrayList<>();
        for (CaptionBox box : boxes) {
            Map<String, String> seen = new LinkedHashMap<>();
            for (String speaker : speakers) {
                String color = badgeColor(speaker, box);
                double ratio = ThemePalette.contrastRatio(color, box.backgroundHex());
                if (ratio < MIN_CONTRAST) {
                    problems.add(String.format(Locale.ROOT, "%s auf %s: %.2f:1", speaker, box.name(), ratio));
                }
                String clash = seen.putIfAbsent(color, speaker);
                if (clash != null && !clash.equals(speaker)) {
                    problems.add(speaker + " und " + clash + " teilen " + color + " auf " + box.name());
                }
            }
            double text = ThemePalette.contrastRatio(textColor(box), box.backgroundHex());
            if (text < MIN_CONTRAST) {
                problems.add("Text auf " + box.name() + ": " + text);
            }
        }
        return problems;
    }

    private static String colorFor(int index, CaptionBox box) {
        boolean lightBadge = ThemePalette.relativeLuminance(box.backgroundHex()) < 0.18;
        double hue = (index * GOLDEN_ANGLE_DEGREES) % 360.0;
        // Aus der Mitte zum jeweiligen Extrem laufen: kleinste Abweichung, die den Kontrast erreicht.
        double lightness = lightBadge ? 0.62 : 0.34;
        double step = lightBadge ? 0.004 : -0.004;
        String hex = hsl(hue, SATURATION, lightness);
        for (int i = 0; i < 400 && ThemePalette.contrastRatio(hex, box.backgroundHex()) < TARGET_CONTRAST; i++) {
            lightness = Math.clamp(lightness + step, 0.0, 1.0);
            hex = hsl(hue, SATURATION, lightness);
        }
        return hex;
    }

    private static String hsl(double hueDegrees, double saturation, double lightness) {
        double c = (1.0 - Math.abs(2.0 * lightness - 1.0)) * saturation;
        double h = hueDegrees / 60.0;
        double x = c * (1.0 - Math.abs(h % 2.0 - 1.0));
        double[] rgb = switch ((int) Math.floor(h) % 6) {
            case 0 -> new double[]{c, x, 0};
            case 1 -> new double[]{x, c, 0};
            case 2 -> new double[]{0, c, x};
            case 3 -> new double[]{0, x, c};
            case 4 -> new double[]{x, 0, c};
            default -> new double[]{c, 0, x};
        };
        double m = lightness - c / 2.0;
        return String.format(Locale.ROOT, "#%02x%02x%02x",
                channel(rgb[0] + m), channel(rgb[1] + m), channel(rgb[2] + m));
    }

    private static int channel(double v) {
        return (int) Math.clamp(Math.round(v * 255.0), 0L, 255L);
    }
}

package de.swfdtf.tools;

import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Multi-Profil-Pseudolokalisierung ({@code #2643}).
 *
 * <p>Erzeugt aus einem Quelltext vier gezielte Test-Locales:
 * <ul>
 *   <li>{@code de-PSEUDO}: reine ASCII-Buchstaben, Länge +35 % (Expansions-Simulation),</li>
 *   <li>{@code acc-PSEUDO}: Diakritika auf jedem Buchstaben, Länge +20 % (Diakritika-Stress),</li>
 *   <li>{@code ja-PSEUDO}: ASCII-Zeichen als CJK-Vollbreite (U+FF01–U+FF5E), Länge +30 %,</li>
 *   <li>{@code ar-PSEUDO}: RTL-Simulation mit Bidi-Umschluss (RLE/PDF) und isoliertem Platzhalter
 *       ({@code LRI/PDI}), Länge +30 %.</li>
 * </ul>
 *
 * <p>Platzhalter {@code {tags}} und {@code [vars]} bleiben zeichengenau und in unveränderter Reihenfolge
 * erhalten. Die Längenerhöhung ist deterministisch: Für {@code v} sichtbare Codepunkte (ohne Platzhalter
 * und Präfix) werden {@code ceil(v * (Prozent - 100) / 100)} Füllzeichen angehängt. Jeder Ausgabe ist
 * ein eindeutiger Segment-Präfix {@code <Kürzel>:<Segment-ID> } vorangestellt.
 */
public final class PseudoLocEngine {

    /** Platzhalter, die unverändert bleiben: {@code {tag}} oder {@code [var]} ohne Verschachtelung. */
    private static final Pattern PROTECTED = Pattern.compile("\\{[^{}]*\\}|\\[[^\\[\\]]*\\]");
    private static final Pattern SEGMENT_ID = Pattern.compile("[A-Za-z0-9_.\\-]{1,64}");
    private static final String PLAIN = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final String ACCENTED = "àbçdèfgħìjkłmnòpqřştùvwxÿžÀBÇDÈFGĦÌJKŁMNÒPQŘŞTÙVWXŸŽ";
    private static final int RLE = 0x202B;
    private static final int PDF = 0x202C;
    private static final int LRI = 0x2066;
    private static final int PDI = 0x2069;

    static {
        if (PLAIN.length() != ACCENTED.length()) {
            throw new IllegalStateException("Accent table must map each plain letter exactly once");
        }
    }

    /**
     * Pseudolokalisierungs-Profil mit Locale-Kennung, Präfix-Kürzel, Längenfaktor in Prozent und Füllzeichen.
     */
    public enum Profile {
        /** Expansions-Simulation: {@code de-PSEUDO}, +35 %. */
        DE_EXPANSION("de-PSEUDO", "DE", 135, '~'),
        /** Diakritika-Stress: {@code acc-PSEUDO}, +20 %. */
        ACCENTED("acc-PSEUDO", "ACC", 120, '~'),
        /** CJK-Vollbreite: {@code ja-PSEUDO}, +30 %. */
        CJK_FULLWIDTH("ja-PSEUDO", "JA", 130, '＿'),
        /** RTL-Simulation: {@code ar-PSEUDO}, +30 %. */
        RTL_MIRROR("ar-PSEUDO", "AR", 130, 'ـ');

        private final String localeTag;
        private final String prefixCode;
        private final int expansionPercent;
        private final char padChar;

        Profile(String localeTag, String prefixCode, int expansionPercent, char padChar) {
            this.localeTag = localeTag;
            this.prefixCode = prefixCode;
            this.expansionPercent = expansionPercent;
            this.padChar = padChar;
        }

        /**
         * Liefert die Locale-Kennung des Profils.
         *
         * @return z. B. {@code de-PSEUDO}
         */
        public String localeTag() {
            return localeTag;
        }

        /**
         * Liefert das kurze Präfix-Kürzel des Profils.
         *
         * @return z. B. {@code DE}
         */
        public String prefixCode() {
            return prefixCode;
        }

        /**
         * Liefert den Längenfaktor in Prozent (135 entspricht +35 %).
         *
         * @return Längenfaktor in Prozent
         */
        public int expansionPercent() {
            return expansionPercent;
        }

        /**
         * Liefert das Füllzeichen, mit dem die Längenerhöhung aufgefüllt wird.
         *
         * @return Füllzeichen
         */
        public char padChar() {
            return padChar;
        }
    }

    /**
     * Erstellt eine {@code PseudoLocEngine}; die Klasse besitzt nur statische Methoden.
     */
    public PseudoLocEngine() {
    }

    /**
     * Erzeugt die pseudolokalisierte Fassung eines Quelltexts für ein Profil.
     *
     * @param sourceText Quelltext mit optionalen {@code {tags}} und {@code [vars]}
     * @param profile Ziel-Profil
     * @param segmentId eindeutige Segment-ID (nur {@code A-Z a-z 0-9 _ . -}, max. 64 Zeichen)
     * @return pseudolokalisierter Text mit Segment-Präfix
     * @throws NullPointerException wenn ein Argument {@code null} ist
     * @throws IllegalArgumentException wenn die Segment-ID ungültig ist
     */
    public static String transform(String sourceText, Profile profile, String segmentId) {
        Objects.requireNonNull(sourceText, "sourceText");
        Objects.requireNonNull(profile, "profile");
        Objects.requireNonNull(segmentId, "segmentId");
        if (!SEGMENT_ID.matcher(segmentId).matches()) {
            throw new IllegalArgumentException("Ungültige Segment-ID: " + segmentId);
        }
        StringBuilder body = new StringBuilder();
        Matcher matcher = PROTECTED.matcher(sourceText);
        int last = 0;
        while (matcher.find()) {
            appendVisible(body, sourceText.substring(last, matcher.start()), profile);
            String token = matcher.group();
            if (profile == Profile.RTL_MIRROR) {
                body.appendCodePoint(LRI).append(token).appendCodePoint(PDI);
            } else {
                body.append(token);
            }
            last = matcher.end();
        }
        appendVisible(body, sourceText.substring(last), profile);
        int pad = expectedPadCodePoints(visibleCodePointCount(sourceText), profile);
        body.append(String.valueOf(profile.padChar()).repeat(pad));

        StringBuilder out = new StringBuilder();
        out.append(profile.prefixCode()).append(':').append(segmentId).append(' ');
        if (profile == Profile.RTL_MIRROR) {
            out.appendCodePoint(RLE).append(body).appendCodePoint(PDF);
        } else {
            out.append(body);
        }
        return out.toString();
    }

    /**
     * Zählt die sichtbaren Codepunkte eines Quelltexts ohne {@code {tags}} und {@code [vars]}.
     *
     * @param sourceText Quelltext
     * @return Anzahl sichtbarer Codepunkte
     * @throws NullPointerException wenn {@code sourceText} {@code null} ist
     */
    public static int visibleCodePointCount(String sourceText) {
        Objects.requireNonNull(sourceText, "sourceText");
        String visible = PROTECTED.matcher(sourceText).replaceAll("");
        return visible.codePointCount(0, visible.length());
    }

    /**
     * Berechnet die Anzahl der Füllzeichen für eine Quelllänge und ein Profil (aufgerundet, ganzzahlig).
     *
     * @param visibleCodePoints sichtbare Codepunkte des Quelltexts
     * @param profile Ziel-Profil
     * @return Anzahl anzuhängender Füllzeichen
     * @throws NullPointerException wenn {@code profile} {@code null} ist
     */
    public static int expectedPadCodePoints(int visibleCodePoints, Profile profile) {
        Objects.requireNonNull(profile, "profile");
        int growth = profile.expansionPercent() - 100;
        return (visibleCodePoints * growth + 99) / 100;
    }

    private static void appendVisible(StringBuilder out, String text, Profile profile) {
        for (int i = 0; i < text.length(); ) {
            int cp = text.codePointAt(i);
            i += Character.charCount(cp);
            out.appendCodePoint(mapCodePoint(cp, profile));
        }
    }

    private static int mapCodePoint(int cp, Profile profile) {
        if (cp >= 0x80) {
            return cp;
        }
        return switch (profile) {
            case DE_EXPANSION, RTL_MIRROR -> cp;
            case ACCENTED -> {
                int idx = PLAIN.indexOf(cp);
                yield idx >= 0 ? ACCENTED.codePointAt(idx) : cp;
            }
            case CJK_FULLWIDTH -> cp >= 0x21 && cp <= 0x7E ? cp - 0x21 + 0xFF01 : cp;
        };
    }
}

package de.swfdtf.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Durchsuchbare Palette typografischer und phonetischer Zeichen ({@code #2775}): Suchfeld und Trefferknöpfe,
 * Enter setzt den ersten Treffer ein.
 */
public final class GlyphPickerPopup extends Fixed {

    /** Höhe der Palette in logischen Pixeln. */
    public static final float HEIGHT = 176.0f;

    private static final int HITS = 3;

    /**
     * Ein Eintrag.
     *
     * @param text Zeichen
     * @param names Suchwörter
     */
    public record Glyph(String text, String names) {

        /**
         * Anzeige mit Codepoint.
         *
         * @return z. B. {@code —  U+2014  Gedankenstrich}
         */
        public String label() {
            return text + "   " + text.codePoints().mapToObj(c -> String.format(Locale.ROOT, "U+%04X", c))
                    .collect(java.util.stream.Collectors.joining(" ")) + "   " + names;
        }
    }

    private static final List<Glyph> GLYPHS = List.of(
            new Glyph("—", "Gedankenstrich lang em dash"), new Glyph("–", "Gedankenstrich Halbgeviert bis en dash"),
            new Glyph("…", "Auslassungspunkte Ellipse"), new Glyph("„“", "Anführungszeichen deutsch"),
            new Glyph("‚‘", "Anführungszeichen einfach"), new Glyph("“”", "Anführungszeichen englisch quotes"),
            new Glyph("«»", "Guillemets französisch"), new Glyph("「」", "Klammern japanisch Kagi"),
            new Glyph("『』", "Klammern japanisch doppelt"), new Glyph("※", "Reisstern Kome Hinweis"),
            new Glyph("•", "Aufzählungspunkt bullet"), new Glyph("·", "Mittelpunkt"), new Glyph("×", "mal Kreuz"),
            new Glyph("°", "Grad"), new Glyph("′″", "Prime Minuten Sekunden"), new Glyph("½", "Bruch halb"),
            new Glyph("→", "Pfeil rechts"), new Glyph("ß", "Eszett"), new Glyph("ẞ", "Eszett groß"),
            new Glyph("ə", "IPA Schwa"), new Glyph("ʃ", "IPA sch"), new Glyph("ʒ", "IPA stimmhaftes sch"),
            new Glyph("ŋ", "IPA ng"), new Glyph("θ", "IPA th stimmlos"), new Glyph("ð", "IPA th stimmhaft"),
            new Glyph("ç", "IPA ich-Laut"), new Glyph("ʔ", "IPA Knacklaut"), new Glyph("ː", "IPA Länge"),
            new Glyph("ˈ", "IPA Betonung"), new Glyph("\u00A0", "geschütztes Leerzeichen NBSP"));

    private final TextInput search = new TextInput("", null);
    private final List<TextButton> buttons = new ArrayList<>();
    private final Consumer<String> target;
    private List<Glyph> found = List.of();

    /**
     * Erzeugt die Palette, zunächst verborgen.
     *
     * @param width Breite
     * @param target nimmt das gewählte Zeichen
     */
    public GlyphPickerPopup(float width, Consumer<String> target) {
        this.target = target;
        setBackgroundColorHex(ThemePalette.ACTIVE_SELECTED);
        search.setPlaceholder("Zeichen suchen, z. B. gedanken");
        search.setOnChanged(ignored -> refresh());
        search.setOnSubmit(ignored -> pick(0));
        addChildAt(search, 0, 0, width, 44);
        for (int i = 0; i < HITS; i++) {
            int index = i;
            TextButton button = UiMediaSupport.createActionButton("", width, 40.0f, () -> pick(index));
            buttons.add(button);
            addChildAt(button, 0, 48 + i * 42, width, 40);
        }
        setVisible(false);
    }

    /**
     * Öffnet oder schließt die Palette.
     *
     * @param visible sichtbar
     */
    public void show(boolean visible) {
        setVisible(visible);
        search.setFocused(visible);
        search.setText("");
        if (visible) {
            refresh();
        }
    }

    /** Suchfeld.
     * @return Suchfeld */
    public TextInput search() {
        return search;
    }

    /**
     * Setzt den Suchtext wie beim Tippen.
     *
     * @param query Suchtext
     */
    public void searchFor(String query) {
        search.setText(query);
        refresh();
    }

    /**
     * Setzt einen Treffer ein und schließt die Palette.
     *
     * @param index Trefferzeile
     */
    public void pick(int index) {
        if (index < found.size()) {
            String text = found.get(index).text();
            show(false);
            target.accept(text);
        }
    }

    private void refresh() {
        found = matches(search.getText());
        for (int i = 0; i < buttons.size(); i++) {
            buttons.get(i).setVisible(i < found.size());
            if (i < found.size()) {
                buttons.get(i).setText(found.get(i).label());
            }
        }
    }

    /**
     * Sucht in Namen, Zeichen und Codepoint.
     *
     * @param query Suchtext
     * @return Treffer in Listenreihenfolge
     */
    public static List<Glyph> matches(String query) {
        String wanted = query.strip().toLowerCase(Locale.ROOT);
        return GLYPHS.stream().filter(g -> g.label().toLowerCase(Locale.ROOT).contains(wanted)).toList();
    }
}

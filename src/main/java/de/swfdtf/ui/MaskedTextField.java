package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Maskiertes Eingabefeld ({@code #1891}). Platzhalter: {@code 0} Ziffer, {@code H} Hex (groß), {@code A} Buchstabe
 * (groß), {@code *} Buchstabe oder Ziffer (groß); alle anderen Zeichen sind Literale und werden übersprungen.
 */
public class MaskedTextField extends UiNode {

    /** Datum {@code TT.MM.JJJJ}. */
    public static final String DATE_MASK = "00.00.0000";
    /** Hex-Farbe. */
    public static final String HEX_COLOR_MASK = "#HHHHHH";
    /** Netzwerk-Port. */
    public static final String PORT_MASK = "00000";
    /** Speicher-Code. */
    public static final String SAVE_CODE_MASK = "****-****-****";

    private final String mask;
    private final StringBuilder raw = new StringBuilder();
    private Supplier<String> clipboard = () -> "";

    /**
     * Erzeugt ein Feld.
     *
     * @param mask Eingabemaske
     */
    public MaskedTextField(String mask) {
        this.mask = Objects.requireNonNull(mask, "mask");
        setFocusable(true);
        setPreferredSize(260.0f, 40.0f);
    }

    /**
     * Setzt die Quelle für {@code Strg/Cmd+V}.
     *
     * @param reader Zwischenablage
     * @return {@code this}
     */
    public MaskedTextField setClipboard(Supplier<String> reader) {
        this.clipboard = Objects.requireNonNull(reader, "reader");
        return this;
    }

    private static boolean isSlot(char m) {
        return m == '0' || m == 'H' || m == 'A' || m == '*';
    }

    private static boolean accepts(char slot, char c) {
        boolean digit = c >= '0' && c <= '9';
        boolean letter = c < 128 && Character.isLetter(c);
        return switch (slot) {
            case '0' -> digit;
            case 'H' -> digit || (Character.digit(c, 16) >= 0 && letter);
            case 'A' -> letter;
            default -> digit || letter;
        };
    }

    /**
     * Fügt Text ein (Tippen wie Einfügen); Literale werden übersprungen, unpassende Zeichen verworfen. Füllt der
     * Text allein die ganze Maske, ersetzt er den bisherigen Inhalt.
     *
     * @param input Eingabe
     */
    public void insert(String input) {
        if (input == null) {
            return;
        }
        StringBuilder alone = new StringBuilder();
        append(alone, input);
        if (alone.length() == slotCount()) {
            raw.setLength(0);
            raw.append(alone);
        } else {
            append(raw, input);
        }
    }

    private void append(StringBuilder into, String input) {
        int position = 0;
        int filled = 0;
        while (position < mask.length() && (!isSlot(mask.charAt(position)) || filled < into.length())) {
            if (isSlot(mask.charAt(position))) {
                filled++;
            }
            position++;
        }
        int literalStart = position;
        while (literalStart > 0 && !isSlot(mask.charAt(literalStart - 1))) {
            literalStart--;
        }
        int next = literalStart;
        for (char c : input.toCharArray()) {
            while (next < mask.length() && !isSlot(mask.charAt(next)) && mask.charAt(next) != c) {
                next++;
            }
            if (next >= mask.length()) {
                return;
            }
            char m = mask.charAt(next);
            if (!isSlot(m)) {
                next++;
            } else if (accepts(m, c)) {
                into.append(m == '0' ? String.valueOf(c) : String.valueOf(c).toUpperCase(Locale.ROOT));
                next++;
            }
        }
    }

    private int slotCount() {
        return (int) mask.chars().filter(c -> isSlot((char) c)).count();
    }

    /**
     * Angezeigter Text samt Literalen.
     *
     * @return formatierter Text, leer ohne Eingabe
     */
    public String getText() {
        if (raw.isEmpty()) {
            return "";
        }
        StringBuilder out = new StringBuilder();
        int filled = 0;
        for (int i = 0; i < mask.length(); i++) {
            char m = mask.charAt(i);
            if (!isSlot(m)) {
                out.append(m);
            } else if (filled < raw.length()) {
                out.append(raw.charAt(filled++));
            } else {
                break;
            }
        }
        return out.toString();
    }

    /**
     * Ob alle Platzhalter gefüllt sind.
     *
     * @return {@code true} bei vollständiger Eingabe
     */
    public boolean isComplete() {
        return raw.length() == slotCount();
    }

    /** Leert das Feld. */
    public void clear() {
        raw.setLength(0);
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        setFocused(true);
        return true;
    }

    @Override
    protected boolean onCharTyped(char ch) {
        if (!isFocused()) {
            return false;
        }
        insert(String.valueOf(ch));
        return true;
    }

    @Override
    protected boolean onKeyPressed(int key, int mods) {
        if (!isFocused()) {
            return false;
        }
        if (key == GLFW.GLFW_KEY_BACKSPACE) {
            if (!raw.isEmpty()) {
                raw.setLength(raw.length() - 1);
            }
            return true;
        }
        if (key == GLFW.GLFW_KEY_V && (mods & (GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_SUPER)) != 0) {
            insert(clipboard.get());
            return true;
        }
        return false;
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                              double elapsedSeconds) {
        OverlayPaint.fill(pipeline, getBounds(),
                isFocused() ? ThemePalette.ELEVATED : ThemePalette.PANEL_SURFACE, 1.0f);
        OverlayPaint.label(pipeline, fontManager, textureManager, raw.isEmpty() ? mask : getText(),
                getBounds().x() + 10.0f, getBounds().y() + 10.0f, 18.0f);
    }
}

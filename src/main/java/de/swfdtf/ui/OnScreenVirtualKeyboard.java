package de.swfdtf.ui;

import de.swfdtf.core.InputManager;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import de.swfdtf.state.LocalizationManager;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Bildschirmtastatur für Gamepad und Touch ({@code #1921}) in QWERTZ, QWERTY oder Kana. Touch/Maus: ein Tipp je
 * Zeichen. Gamepad: Daisywheel: Stick wählt eines von acht Blütenblättern, eine der vier Aktionstasten das Zeichen;
 * Shift, Seite und Löschen liegen auf eigenen Tasten. Doppelter Shift rastet ein, langes Löschen entfernt Wörter.
 */
public final class OnScreenVirtualKeyboard extends UiNode {

    private static final int PETALS = 8;
    private static final int PER_PETAL = 4;
    private static final float KEY = 48.0f;
    private static final float DEADZONE = 0.5f;
    private static final double REPEAT_DELAY = 0.45;
    private static final double REPEAT_PERIOD = 0.09;

    /** Belegung. */
    public enum Layout {
        /** Deutsch. */
        QWERTZ,
        /** Englisch. */
        QWERTY,
        /** Hiragana. */
        KANA
    }

    /** Eingabeart mit Controller. */
    public enum InputMode {
        /** Tastenraster (Touch, Maus, Steuerkreuz). */
        GRID,
        /** Zwei-Stick-Daisywheel. */
        DAISYWHEEL
    }

    /** Umschaltzustand. */
    public enum Shift {
        /** Klein. */
        OFF,
        /** Nur nächstes Zeichen groß. */
        ONCE,
        /** Feststellen. */
        LOCK
    }

    private final TextInput target;
    private final Layout layout;
    private LocalizationManager localization;
    private InputMode mode = InputMode.GRID;
    private Shift shift = Shift.OFF;
    private int page;
    private int petal = -1;
    private int column;
    private int row;
    private boolean deleting;
    private double held;
    private int repeats;
    private String pressedKey;
    private Runnable onDone;
    private final boolean[] heldButtons = new boolean[GLFW.GLFW_GAMEPAD_BUTTON_LAST + 1];
    private boolean armed;

    /**
     * Erzeugt die Tastatur.
     *
     * @param target Eingabefeld
     * @param layout Belegung
     */
    public OnScreenVirtualKeyboard(TextInput target, Layout layout) {
        this.target = target;
        this.layout = layout;
        setFocusable(true);
        setPreferredSize(KEY * 12, KEY * 5);
    }

    /**
     * Wird mit der Start-Taste aufgerufen, um die Tastatur zu schließen.
     *
     * @param action Aktion
     */
    public void setOnDone(Runnable action) {
        this.onDone = action;
    }

    /**
     * Bedient die Tastatur per Gamepad ({@code #1921}). Rechter Stick wählt das Blütenblatt, A/B/X/Y das Zeichen, LB
     * Umschalt, RB nächste Seite, Steuerkreuz links Löschen (gehalten wiederholt), rechts Leertaste, Start fertig.
     * Beim Öffnen gehaltene Tasten zählen erst nach dem Loslassen.
     *
     * @param input Eingaben
     */
    public void gamepad(InputManager input) {
        mode = InputMode.DAISYWHEEL;
        float x = input.getGamepadAxis(GLFW.GLFW_GAMEPAD_AXIS_RIGHT_X);
        float y = input.getGamepadAxis(GLFW.GLFW_GAMEPAD_AXIS_RIGHT_Y);
        boolean out = Math.hypot(x, y) >= DEADZONE;
        if (out) {
            stick(x, y);
        }
        for (int button = 0; button < heldButtons.length; button++) {
            boolean down = input.isGamepadButtonDown(button);
            boolean pressed = armed && down && !heldButtons[button];
            boolean released = !down && heldButtons[button];
            heldButtons[button] = down;
            if (released && button == GLFW.GLFW_GAMEPAD_BUTTON_DPAD_LEFT) {
                releaseDelete();
            }
            if (!pressed) {
                continue;
            }
            switch (button) {
                case GLFW.GLFW_GAMEPAD_BUTTON_A -> face(0);
                case GLFW.GLFW_GAMEPAD_BUTTON_B -> face(1);
                case GLFW.GLFW_GAMEPAD_BUTTON_X -> face(2);
                case GLFW.GLFW_GAMEPAD_BUTTON_Y -> face(3);
                case GLFW.GLFW_GAMEPAD_BUTTON_LEFT_BUMPER -> pressShift();
                case GLFW.GLFW_GAMEPAD_BUTTON_RIGHT_BUMPER -> nextPage();
                case GLFW.GLFW_GAMEPAD_BUTTON_DPAD_LEFT -> pressDelete();
                case GLFW.GLFW_GAMEPAD_BUTTON_DPAD_RIGHT -> type(' ');
                case GLFW.GLFW_GAMEPAD_BUTTON_START -> {
                    if (onDone != null) {
                        onDone.run();
                    }
                }
                default -> {
                }
            }
        }
        armed = true;
    }

    /** Vergisst gehaltene Tasten, wenn die Tastatur neu geöffnet wird. */
    public void rearm() {
        armed = false;
    }

    /**
     * Übliche Belegung einer Sprache.
     *
     * @param language Sprachcode, z. B. {@code de}
     * @return Belegung
     */
    public static Layout layoutFor(String language) {
        String code = language == null ? "" : language.toLowerCase(Locale.ROOT);
        if (code.startsWith("ja")) {
            return Layout.KANA;
        }
        return code.startsWith("de") ? Layout.QWERTZ : Layout.QWERTY;
    }

    /**
     * Übersetzt die Beschriftungen der Sondertasten.
     *
     * @param manager Lokalisierung
     */
    public void setLocalization(LocalizationManager manager) {
        this.localization = manager;
    }

    /**
     * Wählt die Eingabeart.
     *
     * @param value Art
     */
    public void setInputMode(InputMode value) {
        this.mode = value;
    }

    /**
     * Umschaltzustand.
     *
     * @return Zustand
     */
    public Shift shift() {
        return shift;
    }

    /**
     * Seitenzahl der Belegung.
     *
     * @return Anzahl
     */
    public int pageCount() {
        return pages().size();
    }

    /**
     * Aktuelle Seite.
     *
     * @return Index
     */
    public int page() {
        return page;
    }

    private List<String[]> pages() {
        String symbols = "1234567890-_.,!?'&()+#:/";
        List<String[]> out = new ArrayList<>();
        switch (layout) {
            case QWERTZ -> out.add(new String[] {"qwertzuiopü", "asdfghjklöä", "yxcvbnmß "});
            case QWERTY -> out.add(new String[] {"qwertyuiop", "asdfghjkl", "zxcvbnm "});
            case KANA -> {
                out.add(new String[] {"あいうえおかきくけこ", "さしすせそたちつてと", "なにぬねのはひふへほ"});
                out.add(new String[] {"まみむめもやゆよらり", "るれろわをんゃゅょっ", "がぎぐげござじずぜぞ"});
                out.add(new String[] {"だぢづでどばびぶべぼ", "ぱぴぷぺぽぁぃぅぇぉ", "ー、。 "});
            }
        }
        out.add(new String[] {symbols.substring(0, 10), symbols.substring(10, 20), symbols.substring(20) + " "});
        return out;
    }

    /**
     * Zeichen der aktuellen Seite in Blütenblatt-Reihenfolge.
     *
     * @return Zeichen (höchstens 32)
     */
    public String wheelCharacters() {
        String all = String.join("", pages().get(page));
        return all.substring(0, Math.min(all.length(), PETALS * PER_PETAL));
    }

    /** Umschalttaste: aus, einmalig, fest, aus. */
    public void pressShift() {
        shift = switch (shift) {
            case OFF -> Shift.ONCE;
            case ONCE -> Shift.LOCK;
            case LOCK -> Shift.OFF;
        };
    }

    /** Nächste Seite (Zeichen, Kana). */
    public void nextPage() {
        page = (page + 1) % pageCount();
        petal = -1;
        row = 0;
        column = 0;
    }

    /** Vorige Seite. */
    public void previousPage() {
        page = (page + pageCount() - 1) % pageCount();
        petal = -1;
        row = 0;
        column = 0;
    }

    /**
     * Schreibt ein Zeichen mit dem aktuellen Umschaltzustand.
     *
     * @param ch Zeichen
     */
    public void type(char ch) {
        char out = shift == Shift.OFF ? ch : Character.toUpperCase(ch);
        target.setFocused(true);
        target.dispatchCharTyped(out);
        if (shift == Shift.ONCE) {
            shift = Shift.OFF;
        }
    }

    /** Löscht ein Zeichen. */
    public void backspace() {
        target.setFocused(true);
        target.dispatchKeyPressed(GLFW.GLFW_KEY_BACKSPACE, 0);
    }

    /** Löschtaste gedrückt: löscht sofort und wiederholt beim Halten. */
    public void pressDelete() {
        deleting = true;
        held = 0.0;
        repeats = 0;
        backspace();
    }

    /** Löschtaste losgelassen. */
    public void releaseDelete() {
        deleting = false;
    }

    /**
     * Rechter Stick (Daisywheel): wählt ein Blütenblatt; in der Totzone bleibt die Wahl.
     *
     * @param x Achse
     * @param y Achse (positiv nach unten)
     */
    public void stick(float x, float y) {
        if (Math.hypot(x, y) < DEADZONE) {
            return;
        }
        double a = Math.atan2(x, -y);
        petal = (int) Math.floorMod(Math.round(a / (Math.PI / 4.0)), (long) PETALS);
    }

    /**
     * Aktionstaste (0 = A, 1 = B, 2 = X, 3 = Y) schreibt das Zeichen des gewählten Blütenblatts.
     *
     * @param index 0 bis 3
     * @return {@code true}, wenn ein Zeichen geschrieben wurde
     */
    public boolean face(int index) {
        String chars = wheelCharacters();
        int at = petal * PER_PETAL + index;
        if (petal < 0 || index < 0 || index >= PER_PETAL || at >= chars.length()) {
            return false;
        }
        type(chars.charAt(at));
        return true;
    }

    /**
     * Steuerkreuz im Raster.
     *
     * @param dx Spalten
     * @param dy Zeilen
     */
    public void move(int dx, int dy) {
        String[] rows = pages().get(page);
        row = Math.floorMod(row + dy, rows.length);
        column = Math.floorMod(column + dx, rows[row].length());
    }

    /** Bestätigt die Rasterauswahl. */
    public void activate() {
        String[] rows = pages().get(page);
        type(rows[row].charAt(Math.min(column, rows[row].length() - 1)));
    }

    private Rect2f specialKey(int index) {
        Rect2f b = getBounds();
        float w = b.width() / 4.0f;
        return new Rect2f(b.x() + index * w, b.y() + KEY * 3 + 8.0f, w - 4.0f, KEY);
    }

    /**
     * Fläche einer Zeichentaste der aktuellen Seite.
     *
     * @param ch Zeichen
     * @return Rechteck oder {@code null}
     */
    public Rect2f keyBounds(char ch) {
        String[] rows = pages().get(page);
        for (int r = 0; r < rows.length; r++) {
            int c = rows[r].indexOf(ch);
            if (c >= 0) {
                Rect2f b = getBounds();
                float w = b.width() / rows[r].length();
                return new Rect2f(b.x() + c * w, b.y() + r * KEY, w - 2.0f, KEY - 2.0f);
            }
        }
        return null;
    }

    @Override
    protected boolean isInteractive() {
        return true;
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        Rect2f b = getBounds();
        if (!b.contains(lx, ly)) {
            return false;
        }
        for (int i = 0; i < 4; i++) {
            if (specialKey(i).contains(lx, ly)) {
                switch (i) {
                    case 0 -> pressShift();
                    case 1 -> nextPage();
                    case 2 -> type(' ');
                    default -> pressDelete();
                }
                return true;
            }
        }
        String[] rows = pages().get(page);
        int r = (int) ((ly - b.y()) / KEY);
        if (r >= 0 && r < rows.length) {
            int c = Math.min(rows[r].length() - 1, (int) ((lx - b.x()) / (b.width() / rows[r].length())));
            pressedKey = String.valueOf(rows[r].charAt(c));
            type(rows[r].charAt(c));
        }
        return true;
    }

    @Override
    protected boolean onMouseUp(float lx, float ly, int button) {
        releaseDelete();
        pressedKey = null;
        return false;
    }

    @Override
    public void update(double dt) {
        if (deleting) {
            held += dt;
            while (held >= REPEAT_DELAY + repeats * REPEAT_PERIOD) {
                repeats++;
                // Ab dem achten Wiederholschritt wortweise löschen
                if (repeats > 8) {
                    String text = target.getText().stripTrailing();
                    target.setText(text.substring(0, text.lastIndexOf(' ') + 1));
                } else {
                    backspace();
                }
            }
        }
        super.update(dt);
    }

    private String label(String key, String fallback) {
        return UiTranslations.resolve(localization, key, fallback);
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                              double elapsedSeconds) {
        Rect2f b = getBounds();
        String[] rows = pages().get(page);
        if (mode == InputMode.DAISYWHEEL) {
            String chars = wheelCharacters();
            float cx = b.x() + b.width() / 2.0f;
            float cy = b.y() + KEY * 1.5f;
            for (int p = 0; p < PETALS && p * PER_PETAL < chars.length(); p++) {
                double a = p * Math.PI / 4.0;
                float x = cx + (float) Math.sin(a) * KEY * 3.2f;
                float y = cy - (float) Math.cos(a) * KEY * 1.2f;
                key(pipeline, fontManager, textureManager, elapsedSeconds,
                        new Rect2f(x - 44.0f, y - 16.0f, 88.0f, 32.0f),
                        chars.substring(p * PER_PETAL, Math.min(chars.length(), (p + 1) * PER_PETAL)), p == petal);
            }
        } else {
            for (int r = 0; r < rows.length; r++) {
                for (int c = 0; c < rows[r].length(); c++) {
                    char ch = rows[r].charAt(c);
                    String text = shift == Shift.OFF ? String.valueOf(ch)
                            : String.valueOf(Character.toUpperCase(ch));
                    key(pipeline, fontManager, textureManager, elapsedSeconds, keyBounds(ch), text,
                            String.valueOf(ch).equals(pressedKey) || r == row && c == column);
                }
            }
        }
        String[] special = {
            label("keyboard.shift", "Shift") + (shift == Shift.LOCK ? " \u25cf" : ""),
            label("keyboard.symbols", "123"),
            label("keyboard.space", "Leertaste"),
            label("keyboard.delete", "Löschen")};
        for (int i = 0; i < special.length; i++) {
            key(pipeline, fontManager, textureManager, elapsedSeconds, specialKey(i), special[i],
                    i == 0 && shift != Shift.OFF || i == 3 && deleting);
        }
    }

    private void key(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                     double elapsedSeconds, Rect2f r, String text, boolean active) {
        UiRenderSupport.drawRoundedRect(pipeline, r.x(), r.y(), r.width(), r.height(), 6.0f,
                active ? ThemePalette.ACCENT_IDLE : ThemePalette.ELEVATED, 1.0f, ThemePalette.BORDER, getAlpha());
        HudPaint.text(pipeline, fontManager, textureManager, elapsedSeconds, text,
                new Rect2f(r.x() + 4.0f, r.y() + r.height() / 2.0f - 10.0f, r.width() - 8.0f, 20.0f), 16.0f,
                ThemePalette.TEXT_PRIMARY, getAlpha());
    }
}

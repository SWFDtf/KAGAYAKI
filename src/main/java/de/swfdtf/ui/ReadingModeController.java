package de.swfdtf.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lesemodus für {@code .vjava}-Editoren mit reiner Ansichtswirkung ({@code #1372}).
 *
 * <p>Der Modus schaltet nur Wortumbruch und Farb-Spans um; Text, Cursor, Auswahl und Zeilennummern des
 * {@link RichCodeTextArea} bleiben unverändert. Kontrollfluss-Schlüsselwörter werden gedämpft dargestellt.
 * Die Schlüsselwortliste folgt den reservierten Wörtern des Parsers, ist aber lokal definiert, weil der Parser
 * keine öffentliche Liste exportiert.</p>
 */
public final class ReadingModeController {

    /** Gewählte Schriftprofile des Lesemodus. */
    public enum Typeface {
        /** Serifenschrift für Fließtext. */
        SERIF,
        /** Dyslexie-freundliche Schrift. */
        DYSLEXIC,
        /** Serifenlose Schrift mit weiterem Zeilenabstand. */
        SPACED
    }

    /** Reservierte Kontrollfluss-Wörter, die im Lesemodus gedämpft werden. */
    public static final Set<String> CONTROL_FLOW = Set.of(
            "label", "menu", "if", "elif", "else", "jump", "call", "return", "for", "while");

    private static final Pattern WORD = Pattern.compile("[A-Za-z_][A-Za-z0-9_]*");
    private static final String DIM_COLOR = "#8b949e";

    private boolean enabled;
    private Typeface typeface = Typeface.SERIF;
    private List<RichCodeTextArea.Span> savedSpans = List.of();
    private boolean savedWrap;

    /** Erzeugt einen ausgeschalteten Lesemodus mit Serifenprofil. */
    public ReadingModeController() {
        // Standardzustand: ausgeschaltet, Serifenprofil.
    }

    /**
     * Liefert, ob der Lesemodus aktiv ist.
     *
     * @return {@code true} wenn aktiv
     */
    public boolean isEnabled() {
        return enabled;
    }

    /**
     * Liefert das gewählte Schriftprofil.
     *
     * @return Schriftprofil
     */
    public Typeface typeface() {
        return typeface;
    }

    /**
     * Wählt das Schriftprofil für den Lesemodus.
     *
     * @param value Profil
     */
    public void setTypeface(Typeface value) {
        this.typeface = Objects.requireNonNull(value, "value");
    }

    /**
     * Schaltet den Lesemodus um und wendet ihn auf den Editor an.
     *
     * @param area Editor, dessen Text und Caret unverändert bleiben
     * @param on   {@code true} zum Aktivieren
     */
    public void setEnabled(RichCodeTextArea area, boolean on) {
        Objects.requireNonNull(area, "area");
        if (on == enabled) {
            return;
        }
        if (on) {
            savedSpans = area.spans();
            savedWrap = area.isWordWrap();
            area.setWordWrap(true);
            area.setSpans(dimControlFlow(area.getText()));
        } else {
            area.setSpans(savedSpans);
            area.setWordWrap(savedWrap);
        }
        enabled = on;
    }

    /**
     * Ermittelt die gedämpften Spans der Kontrollfluss-Wörter in einem Text.
     *
     * @param text Quelltext
     * @return Spans nach Startposition sortiert
     */
    public static List<RichCodeTextArea.Span> dimControlFlow(String text) {
        List<RichCodeTextArea.Span> spans = new ArrayList<>();
        Matcher m = WORD.matcher(text);
        while (m.find()) {
            if (CONTROL_FLOW.contains(m.group())) {
                spans.add(new RichCodeTextArea.Span(m.start(), m.end(), DIM_COLOR));
            }
        }
        return spans;
    }
}

package de.swfdtf.tools;

import de.swfdtf.math.Rect2f;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.ui.TextWidget;
import de.swfdtf.ui.UiNode;

import java.util.Objects;

/**
 * Gekoppelte Quell- und Zielsprachen-Vorschau mit zwei Viewports ({@code #1329}).
 *
 * <p>Zwei Sitzungen desselben Projekts laufen im Gleichschritt: jede Eingabe wird im selben Aufruf auf beide
 * angewendet; gekoppelt wird über den Choice-Index, nie über übersetzten Text. Ein Dialog, der mehr als
 * {@code maxChars} Zeichen hat, gilt als Überlauf der Dialogbox.</p>
 */
public final class SplitLanguagePreview extends UiNode {

    private final ScriptSession source;
    private final ScriptSession target;
    private final int maxChars;
    private final TextWidget sourceView = new TextWidget("");
    private final TextWidget targetView = new TextWidget("");

    /**
     * Erzeugt die Vorschau und startet beide Sitzungen.
     *
     * @param source   Sitzung in der Quellsprache
     * @param target   Sitzung in der Zielsprache (Sprache bereits gesetzt)
     * @param maxChars Zeichen, die in die Dialogbox passen
     */
    public SplitLanguagePreview(ScriptSession source, ScriptSession target, int maxChars) {
        this.source = Objects.requireNonNull(source, "source");
        this.target = Objects.requireNonNull(target, "target");
        this.maxChars = maxChars;
        addChild(sourceView);
        addChild(targetView);
        source.start();
        target.start();
        refresh();
    }

    /** Geht in beiden Viewports eine Zeile weiter. */
    public void advance() {
        source.advance();
        target.advance();
        refresh();
    }

    /**
     * Wählt in beiden Viewports dieselbe Choice.
     *
     * @param index Choice-Index
     */
    public void choose(int index) {
        source.choose(index);
        target.choose(index);
        refresh();
    }

    /**
     * Meldet, ob beide Sitzungen an derselben Stelle stehen.
     *
     * @return {@code true} bei gleichem Status, Label und Anweisungsindex
     */
    public boolean inSync() {
        ScriptRuntime a = source.getRuntime();
        ScriptRuntime b = target.getRuntime();
        return a.getStatus() == b.getStatus() && Objects.equals(a.getCurrentLabel(), b.getCurrentLabel())
                && a.getStatementIndex() == b.getStatementIndex();
    }

    /**
     * Liefert den Text des Quell-Viewports.
     *
     * @return Dialog oder Choice-Liste
     */
    public String sourceText() {
        return sourceView.getSourceText();
    }

    /**
     * Liefert den Text des Übersetzungs-Viewports.
     *
     * @return Dialog oder Choice-Liste
     */
    public String targetText() {
        return targetView.getSourceText();
    }

    /**
     * Meldet einen Textüberlauf in der Übersetzung.
     *
     * @return {@code true}, wenn der Dialog nicht in die Box passt
     */
    public boolean targetOverflows() {
        ScriptRuntime.DialoguePrompt prompt = target.getRuntime().getActiveDialogue();
        return target.getRuntime().getStatus() == ScriptRuntime.Status.WAITING_DIALOGUE
                && prompt.interpolatedText().length() > maxChars;
    }

    private void refresh() {
        sourceView.setText(describe(source.getRuntime()));
        targetView.setText(describe(target.getRuntime()));
    }

    private static String describe(ScriptRuntime runtime) {
        return switch (runtime.getStatus()) {
            case WAITING_DIALOGUE -> runtime.getActiveDialogue().interpolatedText();
            case WAITING_MENU -> runtime.getActiveMenu().options().stream()
                    .map(ScriptRuntime.ChoiceOption::text)
                    .collect(java.util.stream.Collectors.joining("\n"));
            default -> "";
        };
    }

    @Override
    public void layout(Rect2f resolvedBounds) {
        super.layout(resolvedBounds);
        Rect2f area = getContentBounds();
        float half = area.width() * 0.5f;
        sourceView.layout(new Rect2f(area.x(), area.y(), half, area.height()));
        targetView.layout(new Rect2f(area.x() + half, area.y(), half, area.height()));
    }
}

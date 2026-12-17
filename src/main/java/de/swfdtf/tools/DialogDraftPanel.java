package de.swfdtf.tools;

import de.swfdtf.ai.DialogDraftProposal;
import de.swfdtf.ui.TextButton;
import de.swfdtf.ui.TextWidget;
import de.swfdtf.ui.UiNode;
import de.swfdtf.ui.VBox;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Studio-Panel des Dialog-Entwurfsassistenten ({@code #6036}): zeigt einen Vorschlag als Diff; die Datei ändert
 * sich erst durch den Knopf „Übernehmen“.
 */
public final class DialogDraftPanel extends UiNode {

    private static final float ROW_HEIGHT = 40.0f;

    private final VBox content = new VBox().setSpacing(4.0f);
    private final TextButton accept = new TextButton("Übernehmen", this::accept);
    private final TextButton reject = new TextButton("Verwerfen", this::next);
    private final List<String> rows = new ArrayList<>();
    private List<DialogDraftProposal> proposals = List.of();
    private int index;
    private String status = "";

    /** Erzeugt ein leeres Panel. */
    public DialogDraftPanel() {
        addChild(content);
        rebuild();
    }

    /**
     * Zeigt neue Vorschläge an.
     *
     * @param newProposals Vorschläge
     */
    public void show(List<DialogDraftProposal> newProposals) {
        proposals = List.copyOf(newProposals);
        index = 0;
        status = "";
        rebuild();
    }

    /**
     * Angezeigte Diff-Zeilen.
     *
     * @return Zeilen im Klartext
     */
    public List<String> diffRows() {
        return List.copyOf(rows);
    }

    /**
     * Knopf „Übernehmen“.
     *
     * @return Knopf
     */
    public TextButton acceptButton() {
        return accept;
    }

    /**
     * Knopf „Verwerfen“ (zeigt den nächsten Vorschlag).
     *
     * @return Knopf
     */
    public TextButton rejectButton() {
        return reject;
    }

    /**
     * Rückmeldung nach dem letzten Knopfdruck.
     *
     * @return Text, eventuell leer
     */
    public String status() {
        return status;
    }

    private void accept() {
        if (index >= proposals.size()) {
            return;
        }
        try {
            proposals.get(index).confirm();
            status = "Übernommen";
            proposals = List.of();
        } catch (IOException e) {
            status = e.getMessage();
        }
        rebuild();
    }

    private void next() {
        index++;
        status = "Verworfen";
        rebuild();
    }

    private void rebuild() {
        content.clearChildren();
        rows.clear();
        boolean open = index < proposals.size();
        if (open) {
            for (String row : proposals.get(index).diff()) {
                rows.add(row);
                TextWidget widget = new TextWidget(row.replace("{", "{{").replace("[", "[["));
                widget.setFontSize(18.0f);
                widget.setColorHex(row.startsWith("+") ? "#3fb950" : row.startsWith("-") ? "#f85149" : "#c9d1d9");
                widget.setPreferredSize(0.0f, ROW_HEIGHT);
                content.addChild(widget);
            }
        }
        accept.setEnabled(open);
        reject.setEnabled(open);
        content.addChild(accept);
        content.addChild(reject);
        content.addChild(new TextWidget(status).setFontSize(16.0f));
        layout(getBounds());
    }
}

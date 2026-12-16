package de.swfdtf.ui;

import java.util.Objects;

/**
 * Widget zum {@link QuestJournalViewModel} ({@code #4044}): zeigt die Quests einer Kategorie mit Pin-Schalter,
 * darunter je Phase (neueste zuerst) die Log-Einträge und die Ziel-Häkchen. Baut sich bei jeder Änderung neu auf.
 */
public final class QuestJournalPanel extends VBox {

    private static final float ROW_HEIGHT = 32.0f;

    private final QuestJournalViewModel model;
    private QuestJournalViewModel.Category category = QuestJournalViewModel.Category.ACTIVE;

    /**
     * Erzeugt das Panel für die Kategorie {@code ACTIVE}.
     *
     * @param model ViewModel
     */
    public QuestJournalPanel(QuestJournalViewModel model) {
        this.model = Objects.requireNonNull(model, "model");
        setFillWidth(true);
        model.addChangeListener(this::rebuild);
        rebuild();
    }

    /**
     * Wechselt die angezeigte Kategorie.
     *
     * @param category Kategorie
     */
    public void showCategory(QuestJournalViewModel.Category category) {
        this.category = Objects.requireNonNull(category, "category");
        rebuild();
    }

    private void rebuild() {
        clearChildren();
        for (QuestJournalViewModel.QuestView quest : model.quests(category)) {
            TextButton pin = new TextButton((quest.pinned() ? "[Pin] " : "") + quest.questId(),
                    () -> model.togglePin(quest.questId()));
            pin.setSelected(quest.pinned());
            add(pin);
            for (QuestJournalViewModel.PhaseView phase : quest.phases()) {
                phase.log().forEach(entry -> add(new TextWidget(entry)));
                for (QuestJournalViewModel.ObjectiveView objective : phase.objectives()) {
                    Checkbox box = new Checkbox(objective.title()).setChecked(objective.checked());
                    box.setEnabled(false);
                    add(box);
                }
            }
        }
        if (getBounds() != null) {
            layout(getBounds());
        }
    }

    private void add(UiNode node) {
        node.setPreferredHeight(ROW_HEIGHT);
        addChild(node);
    }
}

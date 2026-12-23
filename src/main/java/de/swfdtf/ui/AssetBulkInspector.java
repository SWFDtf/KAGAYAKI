package de.swfdtf.ui;

import de.swfdtf.core.CommandStack;
import de.swfdtf.core.EngineCommand;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.UnaryOperator;

/**
 * Bulk-Inspector des Asset-Browsers ({@code #1311}): gemeinsame Tags, Kompressionsprofil und Budget-Schwelle
 * für alle markierten Assets; jede Änderung ist genau ein Undo-Schritt.
 */
public final class AssetBulkInspector extends VBox {

    /**
     * Metadaten eines Assets.
     *
     * @param tags        Tags
     * @param compression Kompressionsprofil
     * @param budgetBytes Budget-Schwelle, 0 = keine
     */
    public record AssetSettings(Set<String> tags, String compression, long budgetBytes) {
        /** Kopiert die Tags. */
        public AssetSettings {
            tags = Set.copyOf(tags);
        }
    }

    private static final AssetSettings EMPTY = new AssetSettings(Set.of(), "default", 0);

    private final Map<String, AssetSettings> settings = new HashMap<>();
    private final Set<String> selection = new LinkedHashSet<>();
    private final CommandStack undo;

    /**
     * Erzeugt den Inspektor samt Eingabefeldern (Tag, Profil, Budget).
     *
     * @param undo Undo-Stapel des Studios
     */
    public AssetBulkInspector(CommandStack undo) {
        this.undo = undo;
        addChild(field("bulk.tag", this::addTag));
        addChild(field("bulk.compression", this::setCompression));
        addChild(field("bulk.budget", value -> {
            if (value.matches("\\d{1,15}")) {
                setBudget(Long.parseLong(value));
            }
        }));
    }

    private static TextInput field(String id, java.util.function.Consumer<String> submit) {
        TextInput input = new TextInput("", submit);
        input.setId(id);
        return input;
    }

    /**
     * Setzt die Mehrfachauswahl.
     *
     * @param assets Asset-Pfade
     */
    public void select(Iterable<String> assets) {
        selection.clear();
        assets.forEach(selection::add);
    }

    /**
     * Liefert die Metadaten eines Assets.
     *
     * @param asset Pfad
     * @return Metadaten
     */
    public AssetSettings settingsOf(String asset) {
        return settings.getOrDefault(asset, EMPTY);
    }

    /**
     * Liefert die Tags, die alle markierten Assets tragen.
     *
     * @return gemeinsame Tags
     */
    public Set<String> commonTags() {
        Set<String> common = null;
        for (String asset : selection) {
            if (common == null) {
                common = new TreeSet<>(settingsOf(asset).tags);
            } else {
                common.retainAll(settingsOf(asset).tags);
            }
        }
        return common == null ? Set.of() : common;
    }

    /**
     * Ergänzt ein Tag.
     *
     * @param tag Tag
     */
    public void addTag(String tag) {
        if (!tag.isBlank()) {
            apply("Tag " + tag, old -> {
                Set<String> tags = new TreeSet<>(old.tags);
                tags.add(tag.strip());
                return new AssetSettings(tags, old.compression, old.budgetBytes);
            });
        }
    }

    /**
     * Setzt das Kompressionsprofil.
     *
     * @param profile Profilname
     */
    public void setCompression(String profile) {
        apply("Kompression " + profile, old -> new AssetSettings(old.tags, profile, old.budgetBytes));
    }

    /**
     * Setzt die Budget-Schwelle.
     *
     * @param bytes Bytes
     */
    public void setBudget(long bytes) {
        apply("Budget " + bytes, old -> new AssetSettings(old.tags, old.compression, bytes));
    }

    private void apply(String description, UnaryOperator<AssetSettings> change) {
        Map<String, AssetSettings> before = new LinkedHashMap<>();
        Map<String, AssetSettings> after = new LinkedHashMap<>();
        for (String asset : selection) {
            before.put(asset, settingsOf(asset));
            after.put(asset, change.apply(settingsOf(asset)));
        }
        if (before.equals(after)) {
            return;
        }
        undo.execute(new EngineCommand() {
            @Override
            public String description() {
                return description + " (" + after.size() + " Assets)";
            }

            @Override
            public void execute() {
                settings.putAll(after);
            }

            @Override
            public void undo() {
                settings.putAll(before);
            }
        });
    }
}

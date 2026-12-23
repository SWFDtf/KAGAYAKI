package de.swfdtf.tools;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

/**
 * Lizenz- und Provenienz-Register für Assets ({@code #1346}): je Asset Urheber, SPDX-Kennung, Herkunfts-URL und
 * Fremd-Kennzeichen. Der Release-Check meldet genutzte Assets ohne vollständigen Eintrag; {@link #creditsText()}
 * erzeugt daraus den Inhalt von {@code CREDITS.txt} mit allen genutzten Fremdassets.
 */
public final class AssetLicenseRegister {

    /**
     * Ein Registereintrag.
     *
     * @param assetPath Projektpfad des Assets
     * @param author    Urheber
     * @param spdx      SPDX-Lizenzkennung, z. B. {@code CC-BY-4.0}
     * @param sourceUrl Herkunfts-URL
     * @param foreign   {@code true} für Fremdassets, die in {@code CREDITS.txt} erscheinen
     */
    public record Entry(String assetPath, String author, String spdx, String sourceUrl, boolean foreign) {
        /** Prüft die Pflichtfelder. */
        public Entry {
            Objects.requireNonNull(assetPath, "assetPath");
            Objects.requireNonNull(author, "author");
            Objects.requireNonNull(spdx, "spdx");
            Objects.requireNonNull(sourceUrl, "sourceUrl");
        }
    }

    private final Map<String, Entry> entries = new LinkedHashMap<>();
    private final Set<String> used = new TreeSet<>();

    /** Erzeugt ein leeres Register. */
    public AssetLicenseRegister() {
    }

    /**
     * Trägt ein Asset ein oder ersetzt den Eintrag.
     *
     * @param entry Eintrag
     */
    public void register(Entry entry) {
        entries.put(Objects.requireNonNull(entry, "entry").assetPath(), entry);
    }

    /**
     * Markiert ein Asset als im Projekt genutzt.
     *
     * @param assetPath Projektpfad
     */
    public void markUsed(String assetPath) {
        used.add(Objects.requireNonNull(assetPath, "assetPath"));
    }

    /**
     * Release-Check: genutzte Assets ohne Eintrag oder ohne SPDX-Kennung, sortiert nach Pfad.
     *
     * @return Pfade der beanstandeten Assets
     */
    public List<String> releaseViolations() {
        List<String> violations = new ArrayList<>();
        for (String path : used) {
            Entry entry = entries.get(path);
            if (entry == null || entry.spdx().isBlank()) {
                violations.add(path);
            }
        }
        return List.copyOf(violations);
    }

    /**
     * Erzeugt den Inhalt von {@code CREDITS.txt}: alle genutzten Fremdassets, sortiert nach Pfad.
     *
     * @return Textinhalt mit Zeilenumbrüchen {@code \n}
     */
    public String creditsText() {
        StringBuilder out = new StringBuilder("Credits\n=======\n");
        used.stream()
                .map(entries::get)
                .filter(entry -> entry != null && entry.foreign())
                .sorted(Comparator.comparing(Entry::assetPath))
                .forEach(entry -> out.append('\n')
                        .append(entry.assetPath()).append('\n')
                        .append("  Urheber: ").append(entry.author()).append('\n')
                        .append("  Lizenz: ").append(entry.spdx()).append('\n')
                        .append("  Quelle: ").append(entry.sourceUrl()).append('\n'));
        return out.toString();
    }
}

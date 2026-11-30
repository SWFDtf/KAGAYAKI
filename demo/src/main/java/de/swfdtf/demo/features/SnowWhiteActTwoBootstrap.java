package de.swfdtf.demo.features;

import de.swfdtf.state.SaveManager;
import de.swfdtf.state.SaveSlotData;
import de.swfdtf.tools.VJavaLinter;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

/**
 * Schneewittchen-v2-Kapitel-Brücke ({@code #3025}): migriert einen v1-Spielstand, der Kapitel 7 abgeschlossen hat
 * („Clear-Save“), verlustfrei in die erweiterte Akt-2-Kampagne ({@code demo/akt2}: Zwergenmine,
 * Spiegel-Bosskampf, Epilog-Matrix).
 *
 * <p>Regeln der Migration: Alle v1-Variablen werden unverändert übernommen; Akt-2-Variablen werden nur ergänzt,
 * wenn sie fehlen ({@code akt2_freigeschaltet} wird immer auf {@code true} gesetzt); die Skriptposition springt auf
 * {@link #ACT_TWO_ENTRY_LABEL}; die Metadaten erhalten die Spielversion {@link #ACT_TWO_VERSION} und vermerken die
 * Herkunftsversion in {@code v1_import_version}.</p>
 */
public final class SnowWhiteActTwoBootstrap {

    /** Einstiegslabel der Akt-2-Kampagne. */
    public static final String ACT_TWO_ENTRY_LABEL = "akt2_start";
    /** Letztes Label der v1-Kampagne (Kapitel 7). */
    public static final String V1_FINAL_LABEL = "kapitel_7_hochzeit_und_ende";
    /** Spielversion migrierter Stände. */
    public static final String ACT_TWO_VERSION = "2.0.0";
    /** Akt-2-Variablen mit Startwerten (nur ergänzt, falls nicht vorhanden). */
    public static final Map<String, Object> ACT_TWO_DEFAULTS = defaults();

    private final Path actTwoProjectDir;

    /**
     * Ergebnis einer Migration.
     *
     * @param migrated  neuer Akt-2-Spielstand
     * @param preserved unverändert übernommene v1-Variablen
     * @param added     neu ergänzte Akt-2-Variablen
     */
    public record Migration(SaveSlotData migrated, Set<String> preserved, Set<String> added) {

        /** Kopiert die Mengen unveränderlich. */
        public Migration {
            preserved = Collections.unmodifiableSet(new TreeSet<>(preserved));
            added = Collections.unmodifiableSet(new TreeSet<>(added));
        }
    }

    /**
     * Erzeugt die Brücke.
     *
     * @param actTwoProjectDir Verzeichnis des Akt-2-Projekts ({@code demo/akt2})
     */
    public SnowWhiteActTwoBootstrap(Path actTwoProjectDir) {
        this.actTwoProjectDir = Objects.requireNonNull(actTwoProjectDir, "actTwoProjectDir");
    }

    /**
     * Sucht das Akt-2-Projekt ausgehend vom Arbeitsverzeichnis ({@code akt2} oder {@code demo/akt2}).
     *
     * @param workingDir Arbeitsverzeichnis
     * @return Projektverzeichnis
     * @throws IllegalStateException wenn kein Akt-2-Projekt gefunden wird
     */
    public static Path locateActTwoProject(Path workingDir) {
        for (Path candidate : List.of(workingDir.resolve("akt2"), workingDir.resolve("demo").resolve("akt2"))) {
            if (Files.isRegularFile(candidate.resolve("project.vjava.json"))) {
                return candidate;
            }
        }
        throw new IllegalStateException("Akt-2-Projekt nicht gefunden unter " + workingDir.toAbsolutePath());
    }

    /**
     * Prüft, ob ein Spielstand ein v1-Clear-Save ist (Version 1.x und Kapitel 7 abgeschlossen bzw. erreicht).
     *
     * @param save Spielstand
     * @return {@code true}, wenn Akt 2 freigeschaltet werden darf
     */
    public static boolean isClearSave(SaveSlotData save) {
        if (save == null || save.metadata() == null) {
            return false;
        }
        String version = save.metadata().gameVersion();
        if (version == null || !version.startsWith("1.")) {
            return false;
        }
        boolean finalLabel = V1_FINAL_LABEL.equals(save.metadata().currentLabel())
                || (save.scriptPosition() != null && V1_FINAL_LABEL.equals(save.scriptPosition().currentLabel()));
        Object progress = save.variables().get("fortschritt");
        boolean chapterSeven = progress instanceof Number n && n.intValue() >= 7;
        return finalLabel && chapterSeven;
    }

    /**
     * Migriert einen v1-Clear-Save in einen Akt-2-Spielstand.
     *
     * @param v1 geladener v1-Spielstand
     * @return Migration
     * @throws IllegalStateException wenn der Stand kein v1-Clear-Save ist
     */
    public Migration migrate(SaveSlotData v1) {
        if (!isClearSave(v1)) {
            throw new IllegalStateException("Akt 2 erfordert einen v1-Spielstand nach Kapitel 7, gefunden: "
                    + (v1 == null || v1.metadata() == null ? "kein Stand"
                    : v1.metadata().gameVersion() + " @ " + v1.metadata().currentLabel()));
        }
        Map<String, Object> variables = new LinkedHashMap<>(v1.variables());
        Set<String> added = new TreeSet<>();
        for (Map.Entry<String, Object> e : ACT_TWO_DEFAULTS.entrySet()) {
            if (!variables.containsKey(e.getKey())) {
                variables.put(e.getKey(), e.getValue());
                added.add(e.getKey());
            }
        }
        variables.put("akt2_freigeschaltet", true);
        added.add("akt2_freigeschaltet");
        if (!variables.containsKey("v1_import_version")) {
            variables.put("v1_import_version", v1.metadata().gameVersion());
            added.add("v1_import_version");
        }
        SaveSlotData.SaveMetadata old = v1.metadata();
        SaveSlotData.SaveMetadata meta = new SaveSlotData.SaveMetadata(old.slotId(), "Akt 2: Die Zwergenmine",
                old.savedAt() != null ? old.savedAt() : Instant.EPOCH, ACT_TWO_ENTRY_LABEL,
                "Der älteste Zwerg ruft Schneewittchen zurück in die Berge.", old.playtimeSeconds(),
                ACT_TWO_VERSION, old.thumbnailWidth(), old.thumbnailHeight(), old.thumbnailPng());
        SaveSlotData.SavedScriptPosition position = new SaveSlotData.SavedScriptPosition(ACT_TWO_ENTRY_LABEL, 0,
                List.of(), "READY", null, null, null, false, List.of(), null, null);
        Set<String> preserved = new TreeSet<>(v1.variables().keySet());
        return new Migration(new SaveSlotData(meta, variables, position, v1.historyEntries(), null),
                preserved, added);
    }

    /**
     * Prüft die Akt-2-Skripte mit {@link VJavaLinter}.
     *
     * @return Lint-Bericht
     */
    public VJavaLinter.LintReport lintActTwo() {
        return VJavaLinter.lint(actTwoProjectDir);
    }

    /**
     * Schaltet Akt 2 für einen gespeicherten v1-Stand frei: laden, migrieren, Akt-2-Skripte linten und als neuen
     * Slot speichern.
     *
     * @param saves      Save-Manager
     * @param v1SlotId   Slot des v1-Clear-Saves
     * @param akt2SlotId Ziel-Slot des Akt-2-Stands
     * @return Migration
     * @throws IOException           bei Lade-/Speicherfehlern
     * @throws IllegalStateException wenn der Stand nicht berechtigt ist oder die Akt-2-Skripte Lint-Fehler haben
     */
    public Migration unlock(SaveManager saves, String v1SlotId, String akt2SlotId) throws IOException {
        SaveSlotData v1 = saves.loadSlot(v1SlotId);
        Migration migration = migrate(v1);
        VJavaLinter.LintReport lint = lintActTwo();
        if (lint.hasErrors()) {
            throw new IllegalStateException("Akt-2-Skripte enthalten Lint-Fehler: " + lint.issues());
        }
        saves.saveSlot(akt2SlotId, migration.migrated());
        return migration;
    }

    /**
     * Liefert das Akt-2-Projektverzeichnis.
     *
     * @return Verzeichnis
     */
    public Path actTwoProjectDir() {
        return actTwoProjectDir;
    }

    private static Map<String, Object> defaults() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("akt", 2);
        map.put("akt2_freigeschaltet", true);
        map.put("minen_tiefe", 0);
        map.put("kristalle", 0);
        map.put("spiegel_hp", 3);
        map.put("spiegel_besiegt_mit", "keine");
        map.put("epilog_ende", "offen");
        return Collections.unmodifiableMap(map);
    }
}

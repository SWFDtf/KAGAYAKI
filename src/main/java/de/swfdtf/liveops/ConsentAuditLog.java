package de.swfdtf.liveops;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.LongSupplier;

/**
 * Lokales Einwilligungsprotokoll mit Datenschutztext-Version ({@code #5853}).
 *
 * <p>Protokolliert für jede Zustimmung oder jeden Widerruf Zeitpunkt, {@link ConsentCategory}, Entscheidung und
 * Version des angezeigten Datenschutztexts. Ändert sich die Version des Datenschutztexts, meldet
 * {@link #requiresReconsent(String)} {@code true}, sodass eine erneute Einwilligung eingeholt wird.
 */
public final class ConsentAuditLog {

    /**
     * Ein unveränderlicher Protokolleintrag.
     *
     * @param timestampMillis   Zeitpunkt der Entscheidung in Millisekunden seit Epoch
     * @param category          betroffene Kategorie
     * @param granted           {@code true} = zugestimmt, {@code false} = abgelehnt/widerrufen
     * @param policyTextVersion Kennung der Datenschutztext-Version (z. B. {@code "2026-01-v1"})
     */
    public record Entry(long timestampMillis, ConsentCategory category, boolean granted, String policyTextVersion) {
        /** Prüft Pflichtfelder. */
        public Entry {
            Objects.requireNonNull(category, "category");
            Objects.requireNonNull(policyTextVersion, "policyTextVersion");
            if (policyTextVersion.isBlank() || policyTextVersion.indexOf('\t') >= 0
                    || policyTextVersion.indexOf('\n') >= 0 || policyTextVersion.indexOf('\r') >= 0) {
                throw new IllegalArgumentException("Ungültige Datenschutztext-Version: " + policyTextVersion);
            }
        }
    }

    private final List<Entry> entries = new ArrayList<>();

    /**
     * Erstellt ein leeres Protokoll.
     */
    public ConsentAuditLog() {
    }

    /**
     * Hängt eine Einwilligungsentscheidung an das Protokoll an.
     *
     * @param category          betroffene Kategorie
     * @param granted           {@code true} bei Zustimmung, {@code false} bei Widerruf
     * @param policyTextVersion Version des Datenschutztexts
     * @param timestampMillis   Zeitpunkt in Millisekunden
     * @return erzeugter Eintrag
     */
    public synchronized Entry record(
            ConsentCategory category,
            boolean granted,
            String policyTextVersion,
            long timestampMillis
    ) {
        Entry entry = new Entry(timestampMillis, category, granted, policyTextVersion);
        entries.add(entry);
        return entry;
    }

    /**
     * Bindet das Protokoll an einen {@link ConsentManager}, sodass jede Änderung automatisch mit Zeitstempel und
     * Datenschutztext-Version vermerkt (und optional sofort gespeichert) wird.
     *
     * @param manager           Einwilligungsverwaltung
     * @param policyTextVersion aktuelle Version des Datenschutztexts
     * @param clockMillis       Zeitquelle
     * @param persistFile       optionale Speicherdatei (darf {@code null} sein)
     */
    public void attachTo(
            ConsentManager manager,
            String policyTextVersion,
            LongSupplier clockMillis,
            Path persistFile
    ) {
        Objects.requireNonNull(manager, "manager");
        Objects.requireNonNull(policyTextVersion, "policyTextVersion");
        Objects.requireNonNull(clockMillis, "clockMillis");
        manager.addListener((category, granted) -> {
            record(category, granted, policyTextVersion, clockMillis.getAsLong());
            if (persistFile != null) {
                try {
                    save(persistFile);
                } catch (IOException ignored) {
                    // Schreibfehler im Listener darf Einwilligungsänderung nicht blockieren.
                }
            }
        });
    }

    /**
     * Liefert alle protokollierten Einträge in zeitlicher Aufzeichnungsreihenfolge.
     *
     * @return unveränderliche Kopie der Einträge
     */
    public synchronized List<Entry> entries() {
        return List.copyOf(entries);
    }

    /**
     * Liefert den jüngsten Eintrag für eine Kategorie.
     *
     * @param category Kategorie
     * @return jüngster Eintrag oder leer
     */
    public synchronized Optional<Entry> latestFor(ConsentCategory category) {
        Objects.requireNonNull(category, "category");
        for (int i = entries.size() - 1; i >= 0; i--) {
            Entry e = entries.get(i);
            if (e.category() == category) {
                return Optional.of(e);
            }
        }
        return Optional.empty();
    }

    /**
     * Prüft, ob für die angegebene Datenschutztext-Version erneut zur Zustimmung aufgefordert werden muss.
     *
     * @param currentPolicyTextVersion aktuelle Version des Datenschutztexts
     * @return {@code true}, wenn kein Eintrag vorliegt oder der jüngste Eintrag zu einer anderen Textversion gehört
     */
    public synchronized boolean requiresReconsent(String currentPolicyTextVersion) {
        Objects.requireNonNull(currentPolicyTextVersion, "currentPolicyTextVersion");
        if (entries.isEmpty()) {
            return true;
        }
        Entry latest = entries.get(entries.size() - 1);
        return !currentPolicyTextVersion.equals(latest.policyTextVersion());
    }

    /**
     * Prüft für eine einzelne Kategorie, ob eine gültige Entscheidung zur aktuellen Textversion vorliegt.
     *
     * @param category                 Kategorie
     * @param currentPolicyTextVersion aktuelle Datenschutztext-Version
     * @return {@code true}, wenn die Kategorie für diese Textversion erneut bestätigt werden muss
     */
    public synchronized boolean requiresReconsent(ConsentCategory category, String currentPolicyTextVersion) {
        Objects.requireNonNull(currentPolicyTextVersion, "currentPolicyTextVersion");
        return latestFor(category)
                .map(entry -> !currentPolicyTextVersion.equals(entry.policyTextVersion()))
                .orElse(true);
    }

    /**
     * Speichert das Protokoll atomar als UTF-8-Datei.
     *
     * @param file Zieldatei
     * @throws IOException bei Schreibfehlern
     */
    public synchronized void save(Path file) throws IOException {
        Objects.requireNonNull(file, "file");
        Path parent = file.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        List<String> lines = new ArrayList<>(entries.size());
        for (Entry e : entries) {
            lines.add(e.timestampMillis() + "\t" + e.category().name() + "\t"
                    + e.granted() + "\t" + e.policyTextVersion());
        }
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.write(tmp, lines, StandardCharsets.UTF_8);
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    /**
     * Lädt ein lokal gespeichertes Protokoll; bei fehlender Datei entsteht ein leeres Protokoll.
     *
     * @param file Quelldatei
     * @return geladenes Protokoll
     * @throws IOException bei Lesefehlern
     */
    public static ConsentAuditLog load(Path file) throws IOException {
        Objects.requireNonNull(file, "file");
        ConsentAuditLog log = new ConsentAuditLog();
        if (!Files.isRegularFile(file)) {
            return log;
        }
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            if (line.isBlank()) {
                continue;
            }
            String[] parts = line.split("\t", 4);
            if (parts.length != 4) {
                continue;
            }
            try {
                long ts = Long.parseLong(parts[0]);
                ConsentCategory cat = ConsentCategory.valueOf(parts[1]);
                boolean granted = Boolean.parseBoolean(parts[2]);
                log.record(cat, granted, parts[3], ts);
            } catch (IllegalArgumentException ignored) {
                // Beschädigte Zeile wird ignoriert.
            }
        }
        return log;
    }
}

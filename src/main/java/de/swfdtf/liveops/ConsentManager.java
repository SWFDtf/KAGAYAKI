package de.swfdtf.liveops;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;

/**
 * Einwilligungsverwaltung nach DSGVO ({@code #5822}).
 *
 * <p>Jede {@link ConsentCategory} ist ein eigenes Opt-in und standardmäßig <b>abgelehnt</b>. Zustimmungen gelten nur
 * für die beim Erteilen gültige Datenschutz-Richtlinienversion; ändert sich die Version, verfallen alle Zustimmungen
 * beim Laden. Abfragen sind lock-frei ({@code volatile}-Schnappschuss), so dass ein Widerruf beim nächsten
 * {@link #isGranted(ConsentCategory)} sofort wirkt. Listener werden synchron nach jeder Änderung benachrichtigt
 * (z. B. um bei Widerruf lokal gepufferte Daten zu löschen).
 */
public final class ConsentManager {

    private final int policyVersion;
    private volatile Map<ConsentCategory, Long> granted = Map.of();
    private final List<BiConsumer<ConsentCategory, Boolean>> listeners = new CopyOnWriteArrayList<>();

    /**
     * Erzeugt eine Verwaltung ohne erteilte Zustimmungen.
     *
     * @param policyVersion aktuelle Version der Datenschutzerklärung (≥ 1)
     * @throws IllegalArgumentException bei {@code policyVersion < 1}
     */
    public ConsentManager(int policyVersion) {
        if (policyVersion < 1) {
            throw new IllegalArgumentException("policyVersion muss ≥ 1 sein");
        }
        this.policyVersion = policyVersion;
    }

    /**
     * Erteilt die Zustimmung für eine Kategorie.
     *
     * @param category Kategorie
     * @param nowMillis Zeitpunkt der Zustimmung (Nachweis nach Art. 7 Abs. 1 DSGVO)
     */
    public synchronized void grant(ConsentCategory category, long nowMillis) {
        EnumMap<ConsentCategory, Long> next = copy();
        boolean changed = next.put(category, nowMillis) == null;
        granted = Map.copyOf(next);
        if (changed) {
            notifyListeners(category, true);
        }
    }

    /**
     * Widerruft die Zustimmung für eine Kategorie; wirkt sofort.
     *
     * @param category Kategorie
     */
    public synchronized void revoke(ConsentCategory category) {
        EnumMap<ConsentCategory, Long> next = copy();
        boolean changed = next.remove(category) != null;
        granted = Map.copyOf(next);
        if (changed) {
            notifyListeners(category, false);
        }
    }

    /**
     * Widerruft alle Zustimmungen.
     */
    public synchronized void revokeAll() {
        for (ConsentCategory c : ConsentCategory.values()) {
            revoke(c);
        }
    }

    /**
     * Prüft, ob für eine Kategorie eine aktive Zustimmung vorliegt.
     *
     * @param category Kategorie
     * @return {@code true} nur bei ausdrücklicher Zustimmung
     */
    public boolean isGranted(ConsentCategory category) {
        return granted.containsKey(category);
    }

    /**
     * Zeitpunkt der Zustimmung.
     *
     * @param category Kategorie
     * @return Millisekunden oder {@code -1}, wenn nicht erteilt
     */
    public long grantedAtMillis(ConsentCategory category) {
        Long at = granted.get(category);
        return at == null ? -1 : at;
    }

    /**
     * Version der Datenschutzerklärung, auf die sich die Zustimmungen beziehen.
     *
     * @return Richtlinienversion
     */
    public int policyVersion() {
        return policyVersion;
    }

    /**
     * Registriert einen Listener für Änderungen ({@code true} = erteilt, {@code false} = widerrufen).
     *
     * @param listener Listener
     */
    public void addListener(BiConsumer<ConsentCategory, Boolean> listener) {
        listeners.add(listener);
    }

    /**
     * Speichert die Zustimmungen atomar als Properties-Datei.
     *
     * @param file Zieldatei
     * @throws IOException bei Schreibfehlern
     */
    public void save(Path file) throws IOException {
        Properties props = new Properties();
        props.setProperty("policyVersion", Integer.toString(policyVersion));
        for (Map.Entry<ConsentCategory, Long> e : granted.entrySet()) {
            props.setProperty("granted." + e.getKey().name(), Long.toString(e.getValue()));
        }
        Path parent = file.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        try (Writer w = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
            props.store(w, "KAGAYAKI consent");
        }
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    /**
     * Lädt Zustimmungen; bei fehlender Datei, Lesefehler oder abweichender Richtlinienversion bleibt alles abgelehnt.
     *
     * @param file Quelldatei
     * @param policyVersion aktuelle Version der Datenschutzerklärung
     * @return Verwaltung mit den gültigen Zustimmungen
     */
    public static ConsentManager load(Path file, int policyVersion) {
        ConsentManager manager = new ConsentManager(policyVersion);
        if (!Files.isRegularFile(file)) {
            return manager;
        }
        Properties props = new Properties();
        try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            props.load(r);
        } catch (IOException | IllegalArgumentException e) {
            return manager;
        }
        if (!Integer.toString(policyVersion).equals(props.getProperty("policyVersion"))) {
            return manager;
        }
        EnumMap<ConsentCategory, Long> map = new EnumMap<>(ConsentCategory.class);
        for (ConsentCategory c : ConsentCategory.values()) {
            String v = props.getProperty("granted." + c.name());
            if (v != null) {
                try {
                    map.put(c, Long.parseLong(v.trim()));
                } catch (NumberFormatException ignored) {
                    // Ungültiger Eintrag gilt als nicht erteilt.
                }
            }
        }
        manager.granted = Map.copyOf(map);
        return manager;
    }

    private EnumMap<ConsentCategory, Long> copy() {
        EnumMap<ConsentCategory, Long> next = new EnumMap<>(ConsentCategory.class);
        next.putAll(granted);
        return next;
    }

    private void notifyListeners(ConsentCategory category, boolean nowGranted) {
        for (BiConsumer<ConsentCategory, Boolean> l : listeners) {
            l.accept(category, nowGranted);
        }
    }
}

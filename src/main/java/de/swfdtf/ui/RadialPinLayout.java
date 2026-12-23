package de.swfdtf.ui;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Speichert, welche Befehls-Aktionen auf Toolbar-Slots und auf die Sektoren kontextbezogener Radialmenüs gepinnt
 * sind ({@code #1370}).
 *
 * <p>Nur Aktionen aus der übergebenen Menge bekannter Befehle lassen sich pinnen. Jedes Radialmenü-Profil
 * umfasst genau {@link ContextRadialMenu#SECTOR_COUNT} Sektoren, leere Sektoren werden mit {@code null}
 * gehalten.</p>
 */
public final class RadialPinLayout {

    private final Set<String> knownActions;
    private final Map<Integer, String> toolbar = new LinkedHashMap<>();
    private final Map<String, String[]> radialProfiles = new LinkedHashMap<>();

    /**
     * Erzeugt ein leeres Pin-Layout.
     *
     * @param knownActions Befehls-Ids der Command-Palette, die gepinnt werden dürfen
     */
    public RadialPinLayout(Set<String> knownActions) {
        this.knownActions = Set.copyOf(Objects.requireNonNull(knownActions, "knownActions"));
    }

    /**
     * Pinnt eine Aktion auf einen Toolbar-Slot und ersetzt einen vorhandenen Pin dort.
     *
     * @param slot   Slot-Index, nicht negativ
     * @param action bekannte Befehls-Id
     */
    public void pinToolbar(int slot, String action) {
        requireKnown(action);
        if (slot < 0) {
            throw new IllegalArgumentException("slot muss >= 0 sein: " + slot);
        }
        toolbar.put(slot, action);
    }

    /**
     * Entfernt den Pin eines Toolbar-Slots.
     *
     * @param slot Slot-Index
     */
    public void unpinToolbar(int slot) {
        toolbar.remove(slot);
    }

    /**
     * Liefert die gepinnte Aktion eines Toolbar-Slots.
     *
     * @param slot Slot-Index
     * @return Befehls-Id oder leer
     */
    public Optional<String> toolbarAction(int slot) {
        return Optional.ofNullable(toolbar.get(slot));
    }

    /**
     * Legt ein Radialmenü-Profil für einen Kontext an, alle Sektoren zunächst leer.
     *
     * @param context Kontextname, z. B. {@code "scene"} oder {@code "script"}
     */
    public void defineRadialProfile(String context) {
        Objects.requireNonNull(context, "context");
        radialProfiles.putIfAbsent(context, new String[ContextRadialMenu.SECTOR_COUNT]);
    }

    /**
     * Pinnt eine Aktion auf einen Sektor eines Kontext-Profils.
     *
     * @param context Kontextname, muss vorher definiert sein
     * @param sector  Sektor {@code 0} bis {@code SECTOR_COUNT - 1}
     * @param action  bekannte Befehls-Id
     */
    public void pinRadial(String context, int sector, String action) {
        requireKnown(action);
        String[] profile = radialProfiles.get(context);
        if (profile == null) {
            throw new IllegalArgumentException("unbekannter Kontext: " + context);
        }
        if (sector < 0 || sector >= profile.length) {
            throw new IllegalArgumentException("Sektor außerhalb 0.." + (profile.length - 1) + ": " + sector);
        }
        profile[sector] = action;
    }

    /**
     * Liefert die gepinnten Aktionen eines Kontexts in Sektorreihenfolge.
     *
     * @param context Kontextname
     * @return Liste mit acht Einträgen, leere Sektoren als {@code null}
     */
    public List<String> radialActions(String context) {
        String[] profile = radialProfiles.get(context);
        if (profile == null) {
            throw new IllegalArgumentException("unbekannter Kontext: " + context);
        }
        List<String> actions = new ArrayList<>(profile.length);
        for (String action : profile) {
            actions.add(action);
        }
        return actions;
    }

    private void requireKnown(String action) {
        Objects.requireNonNull(action, "action");
        if (!knownActions.contains(action)) {
            throw new IllegalArgumentException("unbekannte Aktion: " + action);
        }
    }
}

package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;

import java.util.List;
import java.util.Objects;

/**
 * Unveränderlicher Schnappschuss eines Knotens im Accessibility-Tree ({@code #1827}).
 *
 * @param id         sitzungsweit stabile ID
 * @param parentId   ID des Elternknotens ({@code -1} für Fenster)
 * @param role       Rolle
 * @param name       zugänglicher Name (Beschriftung)
 * @param value      Wert als Text (Slider, Eingabe, Checkbox {@code "1"}/{@code "0"}, sonst leer)
 * @param focused    fokussiert
 * @param enabled    aktiv
 * @param bounds     Bildschirmrechteck in logischen Pixeln
 * @param liveRegion Live-Region-Höflichkeit oder {@code null}
 * @param childIds   IDs der Kinder in Dokumentreihenfolge
 */
public record AccessibilityNode(
        int id,
        int parentId,
        AccessibilityRole role,
        String name,
        String value,
        boolean focused,
        boolean enabled,
        Rect2f bounds,
        PlatformAccessibilityBridge.Politeness liveRegion,
        List<Integer> childIds
) {
    /** Validiert Pflichtfelder und kopiert die Kinderliste. */
    public AccessibilityNode {
        Objects.requireNonNull(role, "role");
        name = name == null ? "" : name;
        value = value == null ? "" : value;
        bounds = bounds == null ? new Rect2f(0.0f, 0.0f, 0.0f, 0.0f) : bounds;
        childIds = List.copyOf(childIds);
    }
}

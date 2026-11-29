package de.swfdtf.ui;

/**
 * SPI für eine native Barrierefreiheits-Schnittstelle ({@code #1827}): NSAccessibility (VoiceOver/macOS),
 * UI Automation (NVDA/Narrator/Windows) oder AT-SPI2 (Orca/Linux). {@link PlatformAccessibilityBridge} ruft die
 * Methoden mit bereits berechneten Baum-Differenzen auf dem UI-Thread auf.
 */
public interface AccessibilityBackend {

    /**
     * Liefert den Plattformnamen.
     *
     * @return z. B. {@code "macos"}
     */
    String platform();

    /**
     * Ein Knoten ist neu im Baum (Eltern werden vor Kindern gemeldet).
     *
     * @param node Knoten
     */
    void nodeCreated(AccessibilityNode node);

    /**
     * Ein Knoten hat sich geändert.
     *
     * @param before alter Zustand
     * @param after  neuer Zustand
     */
    void nodeUpdated(AccessibilityNode before, AccessibilityNode after);

    /**
     * Ein Knoten wurde entfernt (Kinder vor Eltern).
     *
     * @param id ID
     */
    void nodeRemoved(int id);

    /**
     * Der Tastaturfokus wechselte.
     *
     * @param node neu fokussierter Knoten
     */
    void focusChanged(AccessibilityNode node);

    /**
     * Sprachansage (Live-Region oder explizite Ansage).
     *
     * @param sourceId   ID des auslösenden Knotens oder {@code -1}
     * @param text       anzusagender Text
     * @param politeness Dringlichkeit
     */
    void announce(int sourceId, String text, PlatformAccessibilityBridge.Politeness politeness);
}

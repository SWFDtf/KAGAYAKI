package de.swfdtf.ui;

/**
 * Plattformneutrale Barrierefreiheits-Rolle eines {@link UiNode} ({@code #1827}); die Backends von
 * {@link NativeAccessibilityBackends} übersetzen sie in {@code AXRole}, UIA-{@code ControlType} bzw.
 * AT-SPI-Rollen.
 */
public enum AccessibilityRole {
    /** Fenster bzw. Screen. */
    WINDOW,
    /** Gruppierender Container. */
    GROUP,
    /** Schaltfläche. */
    BUTTON,
    /** Ankreuzfeld oder Kippschalter. */
    CHECKBOX,
    /** Schieberegler. */
    SLIDER,
    /** Texteingabefeld. */
    TEXT_FIELD,
    /** Statischer Text. */
    STATIC_TEXT,
    /** Fortschrittsanzeige. */
    PROGRESS,
    /** Auswahlliste. */
    LIST,
    /** Listeneintrag. */
    LIST_ITEM,
    /** Aufklappliste. */
    COMBO_BOX,
    /** Reiter-Container. */
    TAB_LIST,
    /** Bild bzw. Bildschaltfläche ohne Text. */
    IMAGE
}

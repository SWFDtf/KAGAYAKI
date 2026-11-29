package de.swfdtf.ui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Plattform-Backends der Accessibility-Brücke ({@code #1827}) für macOS (NSAccessibility), Windows (UI Automation)
 * und Linux (AT-SPI2).
 *
 * <p>Jedes Backend übersetzt den plattformneutralen Baum in das Vokabular seiner Plattform (Rollen, Attribut-
 * namen, Ereignis-IDs, Live-Region-Prioritäten), hält einen gespiegelten Plattform-Baum (Knoten → Attribute) und
 * reicht jedes Ereignis an einen {@link NativeSink} weiter. Der eigentliche native Aufruf (JNI bzw. FFM auf
 * {@code NSAccessibilityPostNotification}, {@code UiaRaiseAutomationEvent}, D-Bus {@code org.a11y.atspi.Event})
 * ist bewusst nicht Teil dieses Moduls: Java 21 ohne Preview bietet kein stabiles FFM, und das Projekt nimmt
 * keine nativen Abhängigkeiten auf. Der Standard-Sink ist headless und zeichnet die Ereignisse auf.</p>
 */
public final class NativeAccessibilityBackends {

    private NativeAccessibilityBackends() {
    }

    /**
     * Ein an die Plattform gemeldetes Ereignis.
     *
     * @param platform   Plattform
     * @param event      plattformspezifischer Ereignisname bzw. -ID
     * @param nodeId     Knoten-ID ({@code -1} für Ansagen ohne Quelle)
     * @param attributes Ereignis- bzw. Knotenattribute im Plattform-Vokabular
     */
    public record PlatformEvent(String platform, String event, int nodeId, Map<String, String> attributes) {
        /** Kopiert die Attribute defensiv. */
        public PlatformEvent {
            attributes = Collections.unmodifiableMap(new LinkedHashMap<>(attributes));
        }
    }

    /** Austauschpunkt für die native Anbindung. */
    @FunctionalInterface
    public interface NativeSink {
        /**
         * Übergibt ein Ereignis an die native Plattform-API.
         *
         * @param event Ereignis
         */
        void post(PlatformEvent event);
    }

    /** Headless-Sink, der alle Ereignisse aufzeichnet. */
    public static final class RecordingSink implements NativeSink {
        private final List<PlatformEvent> events = new ArrayList<>();

        /** Erzeugt einen leeren Recorder. */
        public RecordingSink() {
        }

        @Override
        public synchronized void post(PlatformEvent event) {
            events.add(event);
        }

        /**
         * Liefert alle aufgezeichneten Ereignisse.
         *
         * @return Kopie der Ereignisliste
         */
        public synchronized List<PlatformEvent> events() {
            return List.copyOf(events);
        }

        /**
         * Liefert die Ereignisse eines Typs.
         *
         * @param event Ereignisname
         * @return passende Ereignisse
         */
        public synchronized List<PlatformEvent> events(String event) {
            List<PlatformEvent> out = new ArrayList<>();
            for (PlatformEvent e : events) {
                if (e.event().equals(event)) {
                    out.add(e);
                }
            }
            return out;
        }

        /** Verwirft alle Ereignisse. */
        public synchronized void clear() {
            events.clear();
        }
    }

    /** Gemeinsame Basis: Rollen-/Attribut-Abbildung und gespiegelter Plattform-Baum. */
    public abstract static class MappedBackend implements AccessibilityBackend {
        private final String platform;
        private final NativeSink sink;
        private final Map<AccessibilityRole, String> roles;
        private final Map<Integer, Map<String, String>> tree = new LinkedHashMap<>();
        private final String roleAttribute;
        private final String nameAttribute;
        private final String valueAttribute;
        private final String focusEvent;
        private final String valueChangedEvent;
        private final String liveRegionEvent;
        private final String announcementEvent;

        /**
         * Erzeugt ein Backend.
         *
         * @param platform          Plattform
         * @param sink              nativer Sink
         * @param roles             Rollen-Abbildung (vollständig)
         * @param roleAttribute     Attributname der Rolle
         * @param nameAttribute     Attributname des Namens
         * @param valueAttribute    Attributname des Werts
         * @param focusEvent        Ereignis für Fokuswechsel
         * @param valueChangedEvent Ereignis für Wertänderung
         * @param liveRegionEvent   Ereignis für Änderungen in Live-Regionen
         * @param announcementEvent Ereignis für explizite Ansagen
         */
        protected MappedBackend(
                String platform, NativeSink sink, Map<AccessibilityRole, String> roles,
                String roleAttribute, String nameAttribute, String valueAttribute,
                String focusEvent, String valueChangedEvent, String liveRegionEvent, String announcementEvent
        ) {
            this.platform = platform;
            this.sink = Objects.requireNonNull(sink, "sink");
            this.roles = new EnumMap<>(roles);
            for (AccessibilityRole r : AccessibilityRole.values()) {
                if (!this.roles.containsKey(r)) {
                    throw new IllegalArgumentException(platform + ": keine Abbildung für Rolle " + r);
                }
            }
            this.roleAttribute = roleAttribute;
            this.nameAttribute = nameAttribute;
            this.valueAttribute = valueAttribute;
            this.focusEvent = focusEvent;
            this.valueChangedEvent = valueChangedEvent;
            this.liveRegionEvent = liveRegionEvent;
            this.announcementEvent = announcementEvent;
        }

        @Override
        public String platform() {
            return platform;
        }

        /**
         * Liefert den Rollennamen der Plattform.
         *
         * @param role neutrale Rolle
         * @return Plattformrolle
         */
        public String platformRole(AccessibilityRole role) {
            return roles.get(role);
        }

        /**
         * Liefert ein Attribut des gespiegelten Plattform-Baums.
         *
         * @param nodeId    Knoten
         * @param attribute Attributname im Plattform-Vokabular
         * @return Wert oder {@code null}
         */
        public String attribute(int nodeId, String attribute) {
            Map<String, String> attrs = tree.get(nodeId);
            return attrs != null ? attrs.get(attribute) : null;
        }

        /**
         * Liefert die Anzahl der Knoten im gespiegelten Plattform-Baum.
         *
         * @return Knotenanzahl
         */
        public int nodeCount() {
            return tree.size();
        }

        /**
         * Liefert den Attributnamen der Rolle.
         *
         * @return z. B. {@code "AXRole"}
         */
        public String roleAttribute() {
            return roleAttribute;
        }

        /**
         * Liefert den Attributnamen des Werts.
         *
         * @return z. B. {@code "AXValue"}
         */
        public String valueAttribute() {
            return valueAttribute;
        }

        /**
         * Liefert den Attributnamen des Namens.
         *
         * @return z. B. {@code "AXTitle"}
         */
        public String nameAttribute() {
            return nameAttribute;
        }

        /**
         * Liefert den Ereignisnamen für Fokuswechsel.
         *
         * @return Ereignis
         */
        public String focusEvent() {
            return focusEvent;
        }

        /**
         * Liefert den Ereignisnamen für Wertänderungen.
         *
         * @return Ereignis
         */
        public String valueChangedEvent() {
            return valueChangedEvent;
        }

        /**
         * Liefert den Ereignisnamen für Live-Region-Änderungen.
         *
         * @return Ereignis
         */
        public String liveRegionEvent() {
            return liveRegionEvent;
        }

        /**
         * Liefert den Ereignisnamen für explizite Ansagen.
         *
         * @return Ereignis
         */
        public String announcementEvent() {
            return announcementEvent;
        }

        /**
         * Liefert den Plattformwert der Live-Region-Priorität.
         *
         * @param politeness Höflichkeit
         * @return Plattformwert
         */
        public abstract String politenessValue(PlatformAccessibilityBridge.Politeness politeness);

        /**
         * Liefert den Attributnamen der Live-Region-Priorität.
         *
         * @return Attributname
         */
        public abstract String politenessAttribute();

        @Override
        public void nodeCreated(AccessibilityNode node) {
            tree.put(node.id(), attributesOf(node));
            post("created", node.id(), tree.get(node.id()));
        }

        @Override
        public void nodeUpdated(AccessibilityNode before, AccessibilityNode after) {
            tree.put(after.id(), attributesOf(after));
            if (!before.value().equals(after.value())) {
                post(valueChangedEvent, after.id(), Map.of(valueAttribute, after.value()));
            }
        }

        @Override
        public void nodeRemoved(int id) {
            tree.remove(id);
            post("removed", id, Map.of());
        }

        @Override
        public void focusChanged(AccessibilityNode node) {
            tree.put(node.id(), attributesOf(node));
            Map<String, String> attrs = new LinkedHashMap<>();
            attrs.put(roleAttribute, roles.get(node.role()));
            attrs.put(nameAttribute, node.name());
            post(focusEvent, node.id(), attrs);
        }

        @Override
        public void announce(int sourceId, String text, PlatformAccessibilityBridge.Politeness politeness) {
            Map<String, String> attrs = new LinkedHashMap<>();
            attrs.put("text", text);
            attrs.put(politenessAttribute(), politenessValue(politeness));
            post(sourceId >= 0 ? liveRegionEvent : announcementEvent, sourceId, attrs);
        }

        private Map<String, String> attributesOf(AccessibilityNode node) {
            Map<String, String> attrs = new LinkedHashMap<>();
            attrs.put(roleAttribute, roles.get(node.role()));
            attrs.put(nameAttribute, node.name());
            attrs.put(valueAttribute, node.value());
            attrs.put("focused", Boolean.toString(node.focused()));
            attrs.put("enabled", Boolean.toString(node.enabled()));
            if (node.liveRegion() != null) {
                attrs.put(politenessAttribute(), politenessValue(node.liveRegion()));
            }
            return attrs;
        }

        private void post(String event, int nodeId, Map<String, String> attrs) {
            sink.post(new PlatformEvent(platform, event, nodeId, attrs));
        }
    }

    /** macOS NSAccessibility (VoiceOver). */
    public static final class MacOsBackend extends MappedBackend {
        /**
         * Erzeugt das Backend.
         *
         * @param sink nativer Sink
         */
        public MacOsBackend(NativeSink sink) {
            super("macos", sink, roleMap(
                    "AXWindow", "AXGroup", "AXButton", "AXCheckBox", "AXSlider", "AXTextField", "AXStaticText",
                    "AXProgressIndicator", "AXList", "AXRow", "AXPopUpButton", "AXTabGroup", "AXImage"),
                    "AXRole", "AXTitle", "AXValue",
                    "AXFocusedUIElementChanged", "AXValueChanged", "AXLiveRegionChanged", "AXAnnouncementRequested");
        }

        @Override
        public String politenessAttribute() {
            return "AXPriority";
        }

        @Override
        public String politenessValue(PlatformAccessibilityBridge.Politeness politeness) {
            // NSAccessibilityPriorityMedium = 50, NSAccessibilityPriorityHigh = 90
            return politeness == PlatformAccessibilityBridge.Politeness.ASSERTIVE ? "90" : "50";
        }
    }

    /** Windows UI Automation (NVDA, Narrator). Rollen sind UIA-{@code ControlType}-IDs. */
    public static final class WindowsUiaBackend extends MappedBackend {
        /**
         * Erzeugt das Backend.
         *
         * @param sink nativer Sink
         */
        public WindowsUiaBackend(NativeSink sink) {
            super("windows", sink, roleMap(
                    "50032", "50026", "50000", "50002", "50015", "50004", "50020",
                    "50012", "50008", "50007", "50003", "50018", "50006"),
                    "ControlType", "Name", "Value",
                    "20005", "20004:Value", "20024", "20035");
        }

        @Override
        public String politenessAttribute() {
            return "LiveSetting";
        }

        @Override
        public String politenessValue(PlatformAccessibilityBridge.Politeness politeness) {
            // LiveSetting: Polite = 1, Assertive = 2
            return politeness == PlatformAccessibilityBridge.Politeness.ASSERTIVE ? "2" : "1";
        }
    }

    /** Linux AT-SPI2 (Orca). */
    public static final class LinuxAtSpiBackend extends MappedBackend {
        /**
         * Erzeugt das Backend.
         *
         * @param sink nativer Sink
         */
        public LinuxAtSpiBackend(NativeSink sink) {
            super("linux", sink, roleMap(
                    "frame", "panel", "push button", "check box", "slider", "entry", "label",
                    "progress bar", "list", "list item", "combo box", "page tab list", "image"),
                    "role", "name", "value",
                    "object:state-changed:focused", "object:property-change:accessible-value",
                    "object:announcement", "object:announcement");
        }

        @Override
        public String politenessAttribute() {
            return "container-live";
        }

        @Override
        public String politenessValue(PlatformAccessibilityBridge.Politeness politeness) {
            return politeness == PlatformAccessibilityBridge.Politeness.ASSERTIVE ? "assertive" : "polite";
        }
    }

    /**
     * Wählt das Backend für das laufende Betriebssystem ({@code os.name}).
     *
     * @param sink nativer Sink
     * @return Backend für macOS, Windows oder (sonst) Linux
     */
    public static MappedBackend forCurrentOs(NativeSink sink) {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        if (os.contains("mac")) {
            return new MacOsBackend(sink);
        }
        if (os.contains("win")) {
            return new WindowsUiaBackend(sink);
        }
        return new LinuxAtSpiBackend(sink);
    }

    private static Map<AccessibilityRole, String> roleMap(String... names) {
        AccessibilityRole[] all = AccessibilityRole.values();
        if (names.length != all.length) {
            throw new IllegalArgumentException("Rollenliste unvollständig");
        }
        Map<AccessibilityRole, String> map = new EnumMap<>(AccessibilityRole.class);
        for (int i = 0; i < all.length; i++) {
            map.put(all[i], names[i]);
        }
        return map;
    }
}

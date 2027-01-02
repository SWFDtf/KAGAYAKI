package de.swfdtf.tools;

import de.swfdtf.vfx.EmitterAsset;
import de.swfdtf.vfx.VfxModule;
import de.swfdtf.vfx.VfxModuleType;
import de.swfdtf.vfx.VfxParam;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Struktureller Versionsvergleich (Diff) zweier {@link EmitterAsset}-Versionen ({@code .kagvfx}) ({@code #4956}).
 *
 * <p>Erkennt Änderungen an Kopfdaten, hinzugefügte oder entfernte Module sowie geänderte Modulparameter mit
 * explizitem altem und neuem Wert.</p>
 */
public final class VfxAssetDiff {

    /**
     * Art einer festgestellten Änderung.
     */
    public enum ChangeKind {
        /** Kopfdatenfeld geändert. */
        HEADER_CHANGED,
        /** Modul hinzugefügt. */
        MODULE_ADDED,
        /** Modul entfernt. */
        MODULE_REMOVED,
        /** Parameterwert innerhalb eines Moduls geändert. */
        PARAM_CHANGED
    }

    /**
     * Einzelner Diff-Eintrag.
     *
     * @param kind Änderungsart
     * @param location betroffenes Feld oder {@code MODUL.parameter}
     * @param oldValue alter Wert (oder {@code null} bei Ergänzung)
     * @param newValue neuer Wert (oder {@code null} bei Entfernung)
     */
    public record Change(ChangeKind kind, String location, String oldValue, String newValue) {
        @Override
        public String toString() {
            return switch (kind) {
                case MODULE_ADDED -> "+ " + location;
                case MODULE_REMOVED -> "- " + location;
                case HEADER_CHANGED, PARAM_CHANGED -> "~ " + location + ": " + oldValue + " -> " + newValue;
            };
        }
    }

    /**
     * Ergebnis eines {@link EmitterAsset}-Vergleichs.
     *
     * @param changes geordnete Liste aller Unterschiede
     */
    public record DiffReport(List<Change> changes) {
        /**
         * Kopiert die Änderungsliste unveränderlich.
         *
         * @param changes Änderungsliste
         */
        public DiffReport {
            changes = List.copyOf(changes);
        }

        /**
         * Prüft, ob beide Versionen identisch sind.
         *
         * @return {@code true} ohne Änderungen
         */
        public boolean isIdentical() {
            return changes.isEmpty();
        }

        /**
         * Erzeugt eine menschenlesbare Zusammenfassung aller Diff-Zeilen.
         *
         * @return mehrzeilige Ausgabe
         */
        public String formatSummary() {
            StringBuilder sb = new StringBuilder();
            for (Change change : changes) {
                sb.append(change).append('\n');
            }
            return sb.toString();
        }
    }

    /**
     * Erzeugt einen neuen VFX-Asset-Diff.
     */
    public VfxAssetDiff() {
    }

    /**
     * Vergleicht zwei Versionen eines {@link EmitterAsset}.
     *
     * @param before ältere Version
     * @param after neuere Version
     * @return strukturierter Diff-Bericht
     */
    public DiffReport diff(EmitterAsset before, EmitterAsset after) {
        Objects.requireNonNull(before, "before");
        Objects.requireNonNull(after, "after");
        List<Change> changes = new ArrayList<>();

        compareHeader(changes, "name", before.name(), after.name());
        compareHeader(changes, "simulation", before.simulation(), after.simulation());
        compareHeader(changes, "priority", before.priority(), after.priority());
        compareHeader(changes, "maxParticles", before.maxParticles(), after.maxParticles());
        compareHeader(changes, "duration", before.duration(), after.duration());
        compareHeader(changes, "looping", before.looping(), after.looping());

        Map<VfxModuleType, VfxModule> oldMods = new EnumMap<>(VfxModuleType.class);
        Map<VfxModuleType, VfxModule> newMods = new EnumMap<>(VfxModuleType.class);
        for (VfxModule m : before.modules()) {
            oldMods.put(m.type(), m);
        }
        for (VfxModule m : after.modules()) {
            newMods.put(m.type(), m);
        }

        for (VfxModuleType type : VfxModuleType.values()) {
            VfxModule oldM = oldMods.get(type);
            VfxModule newM = newMods.get(type);
            if (oldM == null && newM != null) {
                changes.add(new Change(ChangeKind.MODULE_ADDED, type.name(), null, type.name()));
            } else if (oldM != null && newM == null) {
                changes.add(new Change(ChangeKind.MODULE_REMOVED, type.name(), type.name(), null));
            } else if (oldM != null) {
                for (Map.Entry<String, VfxParam> entry : oldM.params().entrySet()) {
                    String param = entry.getKey();
                    VfxParam oldVal = entry.getValue();
                    VfxParam newVal = newM.params().get(param);
                    if (!Objects.equals(oldVal, newVal)) {
                        changes.add(new Change(
                                ChangeKind.PARAM_CHANGED,
                                type.name() + "." + param,
                                formatParam(oldVal),
                                formatParam(newVal)));
                    }
                }
            }
        }
        return new DiffReport(changes);
    }

    private static String formatParam(VfxParam value) {
        if (value == null) {
            return "null";
        }
        return switch (value) {
            case VfxParam.FloatValue f -> Float.toString(f.value());
            case VfxParam.IntValue i -> Integer.toString(i.value());
            case VfxParam.BoolValue b -> Boolean.toString(b.value());
            case VfxParam.TextValue t -> "\"" + t.value() + "\"";
            case VfxParam.Vec3Value v -> "(" + v.x() + ", " + v.y() + ", " + v.z() + ")";
            case VfxParam.ColorValue c -> "[" + c.r() + ", " + c.g() + ", " + c.b() + ", " + c.a() + "]";
        };
    }

    private static void compareHeader(List<Change> changes, String field, Object oldVal, Object newVal) {
        if (!Objects.equals(oldVal, newVal)) {
            changes.add(new Change(ChangeKind.HEADER_CHANGED, field,
                    String.valueOf(oldVal), String.valueOf(newVal)));
        }
    }
}

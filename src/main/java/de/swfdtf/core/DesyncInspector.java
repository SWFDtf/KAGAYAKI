package de.swfdtf.core;

import de.swfdtf.graphics.TransientVisual;

import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.InaccessibleObjectException;
import java.lang.reflect.Modifier;
import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeSet;

/**
 * Desync-Diff-Analyse ({@code #5044}): vergleicht zwei Simulationszustände feldweise und benennt die erste
 * abweichende Komponente samt dem System, das sie zuletzt geschrieben hat, und dessen Callstack.
 *
 * <p><b>Vergleich</b> ({@link #firstDifference(Object, Object)}): deterministische Tiefensuche über Records
 * (Komponentenreihenfolge), Arrays und Listen (Index), Maps (sortierte Schlüssel, sonst Einfügereihenfolge) und
 * sonstige Objekte (Instanzfelder in Deklarationsreihenfolge, Oberklassen zuerst). Gleitkommazahlen werden
 * bitgenau verglichen ({@code -0.0 ≠ 0.0}), da genau das Desyncs verursacht. Pfade haben die Form
 * {@code entities[2].health} bzw. {@code score[alice]}.</p>
 *
 * <p><b>Schreib-Protokoll</b> ({@link WriteLog}): Systeme melden Schreibzugriffe mit Systemname und Feldpfad; im
 * Debug-Modus wird der Callstack erfasst. {@link #inspect(Object, WriteLog, Object, WriteLog)} ordnet dem
 * abweichenden Feld den letzten Schreiber über die längste Pfad-Präfix-Übereinstimmung zu (ein Schreibzugriff auf
 * {@code entities[2]} deckt {@code entities[2].health} ab).</p>
 */
public final class DesyncInspector {

    private DesyncInspector() {
    }

    /**
     * Erste Abweichung zwischen zwei Zuständen.
     *
     * @param path        Feldpfad (leer = Wurzel)
     * @param localValue  lokaler Wert (bei Container-Abweichungen Größe/Klasse)
     * @param remoteValue entfernter Wert
     */
    public record FieldDiff(String path, Object localValue, Object remoteValue) {
    }

    /**
     * Ein protokollierter Schreibzugriff.
     *
     * @param systemName Name des schreibenden Systems
     * @param path       geschriebener Feldpfad
     * @param tick       Simulations-Tick
     * @param callstack  Callstack des Schreibzugriffs (leer ohne Stack-Capture)
     */
    public record WriteRecord(String systemName, String path, long tick, List<StackTraceElement> callstack) {
        /**
         * Kanonischer Konstruktor.
         *
         * @param systemName System
         * @param path       Pfad
         * @param tick       Tick
         * @param callstack  Callstack
         */
        public WriteRecord {
            Objects.requireNonNull(systemName, "systemName");
            Objects.requireNonNull(path, "path");
            callstack = List.copyOf(callstack);
        }
    }

    /**
     * Ergebnis der Desync-Analyse.
     *
     * @param diff         erstes abweichendes Feld
     * @param localWriter  letzter lokaler Schreiber (oder {@code null})
     * @param remoteWriter letzter entfernter Schreiber (oder {@code null})
     */
    public record DesyncReport(FieldDiff diff, WriteRecord localWriter, WriteRecord remoteWriter) {

        /**
         * Verantwortlicher Systemname: lokaler Schreiber, sonst entfernter, sonst {@code "<unbekannt>"}.
         *
         * @return Systemname
         */
        public String systemName() {
            if (localWriter != null) {
                return localWriter.systemName();
            }
            return remoteWriter != null ? remoteWriter.systemName() : "<unbekannt>";
        }

        /**
         * Formatiert den Report für Konsole/Overlay.
         *
         * @return Text
         */
        public String format() {
            StringBuilder sb = new StringBuilder("DESYNC bei '").append(diff.path()).append("': lokal=")
                    .append(diff.localValue()).append(", remote=").append(diff.remoteValue())
                    .append(", System=").append(systemName()).append('\n');
            appendWriter(sb, "lokal", localWriter);
            appendWriter(sb, "remote", remoteWriter);
            return sb.toString();
        }

        private static void appendWriter(StringBuilder sb, String side, WriteRecord w) {
            if (w == null) {
                return;
            }
            sb.append("  ").append(side).append(": ").append(w.systemName()).append(" schrieb '").append(w.path())
                    .append("' in Tick ").append(w.tick()).append('\n');
            for (StackTraceElement e : w.callstack()) {
                sb.append("    at ").append(e).append('\n');
            }
        }
    }

    /** Protokoll der Schreibzugriffe einer Simulation (letzter Schreiber je Pfad). Nicht thread-sicher. */
    public static final class WriteLog {
        private static final StackWalker WALKER = StackWalker.getInstance();
        private final boolean captureStacks;
        private final Map<String, WriteRecord> lastWrites = new HashMap<>();

        /**
         * Erzeugt ein Protokoll.
         *
         * @param captureStacks Callstacks erfassen (Debug; kostet Zeit)
         */
        public WriteLog(boolean captureStacks) {
            this.captureStacks = captureStacks;
        }

        /**
         * Meldet einen Schreibzugriff.
         *
         * @param systemName Name des Systems
         * @param path       Feldpfad im Format von {@link #firstDifference(Object, Object)}
         * @param tick       Simulations-Tick
         */
        public void record(String systemName, String path, long tick) {
            List<StackTraceElement> stack = captureStacks ? WALKER.walk(frames -> frames
                    .dropWhile(f -> isInternal(f.getClassName()))
                    .map(StackWalker.StackFrame::toStackTraceElement).toList()) : List.of();
            lastWrites.put(path, new WriteRecord(systemName, path, tick, stack));
        }

        /**
         * Liefert den letzten Schreiber eines Feldes (längste Präfix-Übereinstimmung auf Segmentgrenzen).
         *
         * @param fieldPath Feldpfad
         * @return Schreibzugriff, falls bekannt
         */
        public Optional<WriteRecord> lastWriterOf(String fieldPath) {
            String p = fieldPath;
            while (true) {
                WriteRecord r = lastWrites.get(p);
                if (r != null) {
                    return Optional.of(r);
                }
                if (p.isEmpty()) {
                    return Optional.empty();
                }
                int cut = Math.max(p.lastIndexOf('.'), p.lastIndexOf('['));
                p = cut < 0 ? "" : p.substring(0, cut);
            }
        }

        private static boolean isInternal(String className) {
            String self = DesyncInspector.class.getName();
            return className.equals(self) || className.startsWith(self + "$");
        }

        /** Leert das Protokoll (z. B. je bestätigtem Tick). */
        public void clear() {
            lastWrites.clear();
        }

        /**
         * Anzahl protokollierter Pfade.
         *
         * @return Anzahl
         */
        public int size() {
            return lastWrites.size();
        }
    }

    /**
     * Sucht die erste Abweichung und ordnet ihr die Schreiber zu.
     *
     * @param local     lokaler Zustand
     * @param localLog  lokales Schreibprotokoll (darf {@code null} sein)
     * @param remote    entfernter Zustand
     * @param remoteLog entferntes Schreibprotokoll (darf {@code null} sein)
     * @return Report oder leer, wenn identisch
     */
    public static Optional<DesyncReport> inspect(Object local, WriteLog localLog, Object remote, WriteLog remoteLog) {
        return firstDifference(local, remote).map(d -> new DesyncReport(d,
                localLog == null ? null : localLog.lastWriterOf(d.path()).orElse(null),
                remoteLog == null ? null : remoteLog.lastWriterOf(d.path()).orElse(null)));
    }

    /**
     * Vergleicht zwei Zustände feldweise.
     *
     * @param local  lokaler Zustand
     * @param remote entfernter Zustand
     * @return erste Abweichung oder leer
     */
    public static Optional<FieldDiff> firstDifference(Object local, Object remote) {
        return Optional.ofNullable(compare("", local, remote, new IdentityHashMap<>()));
    }

    private static FieldDiff compare(String path, Object a, Object b, IdentityHashMap<Object, Object> visited) {
        if (a == b) {
            return null;
        }
        if (a == null || b == null || a.getClass() != b.getClass()) {
            return new FieldDiff(path, a, b);
        }
        Class<?> type = a.getClass();
        if (isLeaf(type)) {
            return leafEquals(a, b) ? null : new FieldDiff(path, a, b);
        }
        if (visited.get(a) == b) {
            return null;
        }
        visited.put(a, b);
        if (type.isArray()) {
            int n = Array.getLength(a);
            int m = Array.getLength(b);
            if (n != m) {
                return new FieldDiff(path + ".length", n, m);
            }
            for (int i = 0; i < n; i++) {
                FieldDiff d = compare(path + "[" + i + "]", Array.get(a, i), Array.get(b, i), visited);
                if (d != null) {
                    return d;
                }
            }
            return null;
        }
        if (a instanceof List<?> la) {
            List<?> lb = (List<?>) b;
            if (la.size() != lb.size()) {
                return new FieldDiff(path + ".size", la.size(), lb.size());
            }
            for (int i = 0; i < la.size(); i++) {
                FieldDiff d = compare(path + "[" + i + "]", la.get(i), lb.get(i), visited);
                if (d != null) {
                    return d;
                }
            }
            return null;
        }
        if (a instanceof Map<?, ?> ma) {
            return compareMaps(path, ma, (Map<?, ?>) b, visited);
        }
        if (type.isRecord()) {
            for (RecordComponent c : type.getRecordComponents()) {
                try {
                    c.getAccessor().setAccessible(true);
                    FieldDiff d = compare(child(path, c.getName()), c.getAccessor().invoke(a),
                            c.getAccessor().invoke(b), visited);
                    if (d != null) {
                        return d;
                    }
                } catch (ReflectiveOperationException | InaccessibleObjectException e) {
                    return Objects.equals(a, b) ? null : new FieldDiff(path, a, b);
                }
            }
            return null;
        }
        if (type.getName().startsWith("java.")) {
            return Objects.equals(a, b) ? null : new FieldDiff(path, a, b);
        }
        for (Field f : instanceFields(type)) {
            try {
                f.setAccessible(true);
                FieldDiff d = compare(child(path, f.getName()), f.get(a), f.get(b), visited);
                if (d != null) {
                    return d;
                }
            } catch (IllegalAccessException | InaccessibleObjectException e) {
                return Objects.equals(a, b) ? null : new FieldDiff(path, a, b);
            }
        }
        return null;
    }

    private static FieldDiff compareMaps(String path, Map<?, ?> a, Map<?, ?> b,
                                         IdentityHashMap<Object, Object> visited) {
        List<Object> keys = new ArrayList<>(a.keySet());
        for (Object k : b.keySet()) {
            if (!a.containsKey(k)) {
                keys.add(k);
            }
        }
        if (keys.stream().allMatch(k -> k instanceof Comparable<?>)) {
            try {
                keys = new ArrayList<>(new TreeSet<>(keys));
            } catch (ClassCastException e) {
                // gemischte Schlüsseltypen: Einfügereihenfolge beibehalten
            }
        }
        for (Object k : keys) {
            String p = path + "[" + k + "]";
            if (!a.containsKey(k) || !b.containsKey(k)) {
                return new FieldDiff(p, a.containsKey(k) ? a.get(k) : "<fehlt>", b.containsKey(k) ? b.get(k)
                        : "<fehlt>");
            }
            FieldDiff d = compare(p, a.get(k), b.get(k), visited);
            if (d != null) {
                return d;
            }
        }
        return null;
    }

    private static List<Field> instanceFields(Class<?> type) {
        List<Class<?>> chain = new ArrayList<>();
        for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
            chain.add(0, c);
        }
        List<Field> fields = new ArrayList<>();
        for (Class<?> c : chain) {
            for (Field f : c.getDeclaredFields()) {
                int mod = f.getModifiers();
                if (!Modifier.isStatic(mod) && !Modifier.isTransient(mod) && !f.isSynthetic()
                        && !(f.isAnnotationPresent(TransientVisual.class) && !c.isRecord())) {
                    fields.add(f);
                }
            }
        }
        return fields;
    }

    private static String child(String path, String name) {
        return path.isEmpty() ? name : path + "." + name;
    }

    private static boolean isLeaf(Class<?> type) {
        boolean jdkNumber = Number.class.isAssignableFrom(type) && type.getName().startsWith("java.");
        return type.isPrimitive() || type.isEnum() || type == String.class || type == Boolean.class
                || type == Character.class || jdkNumber;
    }

    private static boolean leafEquals(Object a, Object b) {
        if (a instanceof Double da) {
            return Double.doubleToLongBits(da) == Double.doubleToLongBits((Double) b);
        }
        if (a instanceof Float fa) {
            return Float.floatToIntBits(fa) == Float.floatToIntBits((Float) b);
        }
        return a.equals(b);
    }
}

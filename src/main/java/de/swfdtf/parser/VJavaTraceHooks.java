package de.swfdtf.parser;

import java.util.ArrayList;
import java.util.List;

/**
 * Laufzeit-Hooks für {@code @trace}-Funktionen ({@code #1170}). Der Bytecode-Emitter ruft {@link #enter(String)}
 * nur auf, wenn Tracing beim Übersetzen eingeschaltet war; im Release-Profil ohne Trace-Flag existiert der Aufruf
 * nicht im erzeugten Bytecode.
 */
public final class VJavaTraceHooks {

    private static final List<String> EVENTS = new ArrayList<>();

    private VJavaTraceHooks() {
    }

    /**
     * Protokolliert den Eintritt in eine {@code @trace}-Funktion als JSON-Ereignis.
     *
     * @param function Funktionsname (Bezeichner, daher ohne Escaping)
     */
    public static void enter(String function) {
        String event = "{\"event\":\"enter\",\"function\":\"" + function + "\"}";
        synchronized (EVENTS) {
            EVENTS.add(event);
        }
    }

    /**
     * Liefert und leert die protokollierten JSON-Ereignisse in Aufrufreihenfolge.
     *
     * @return Ereignisse
     */
    public static List<String> drain() {
        synchronized (EVENTS) {
            List<String> copy = List.copyOf(EVENTS);
            EVENTS.clear();
            return copy;
        }
    }
}

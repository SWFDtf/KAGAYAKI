package de.swfdtf.graphics;

import de.swfdtf.core.EngineLogger;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Router für {@code VK_EXT_debug_utils}-Meldungen ({@code #4631}): leitet jede Meldung nach Schweregrad in das
 * {@link EngineLogger Engine-Log} und ab {@linkplain #VkDebugMessenger Mindest-Schweregrad} als
 * {@link ProblemEntry} in das Studio-Problems-Panel ({@link ProblemsSink}) — mit Objektnamen
 * ({@code vkSetDebugUtilsObjectNameEXT}, siehe {@link #setObjectName}) und einem Hash des Java-Callstacks.
 * Wiederholungen derselben Meldung zum selben Objekt vom selben Aufrufort erzeugen keinen zweiten Eintrag, sondern
 * erhöhen {@link ProblemEntry#occurrences()}.
 *
 * <p>{@link #onMessage(Message)} entspricht dem {@code PFN_vkDebugUtilsMessengerCallbackEXT}; ein natives Backend
 * ruft es aus dem Callback auf.</p>
 */
public final class VkDebugMessenger {

    /** {@code VkDebugUtilsMessageSeverityFlagBitsEXT}, aufsteigend nach Schwere. */
    public enum Severity {
        /** Ausführliche Diagnose. */
        VERBOSE,
        /** Information. */
        INFO,
        /** Warnung (möglicher Fehler, Performance). */
        WARNING,
        /** Fehler (Verstoß gegen die Spezifikation). */
        ERROR
    }

    /** {@code VkDebugUtilsMessageTypeFlagBitsEXT}. */
    public enum MessageType {
        /** Allgemein. */
        GENERAL,
        /** Validation. */
        VALIDATION,
        /** Performance. */
        PERFORMANCE
    }

    /**
     * Ein betroffenes Vulkan-Objekt ({@code VkDebugUtilsObjectNameInfoEXT}).
     *
     * @param type   Objekttyp
     * @param handle Handle
     */
    public record ObjectRef(VulkanObjectType type, long handle) {
    }

    /**
     * Eingehende Meldung ({@code VkDebugUtilsMessengerCallbackDataEXT}).
     *
     * @param severity      Schweregrad
     * @param type          Meldungsart
     * @param messageIdName {@code pMessageIdName}, z. B. eine VUID
     * @param text          {@code pMessage}
     * @param objects       betroffene Objekte
     */
    public record Message(Severity severity, MessageType type, String messageIdName, String text,
                          List<ObjectRef> objects) {

        /**
         * Validiert und kopiert die Werte.
         *
         * @param severity      Schweregrad
         * @param type          Meldungsart
         * @param messageIdName Meldungs-ID
         * @param text          Text
         * @param objects       Objekte
         */
        public Message {
            Objects.requireNonNull(severity, "severity");
            Objects.requireNonNull(type, "type");
            Objects.requireNonNull(messageIdName, "messageIdName");
            Objects.requireNonNull(text, "text");
            objects = List.copyOf(objects);
        }
    }

    /**
     * Eintrag im Problems-Panel.
     *
     * @param severity      Schweregrad
     * @param messageId     Meldungs-ID
     * @param text          Meldungstext
     * @param objectNames   Namen der betroffenen Objekte (unbenannte als {@code TYP@0xHandle})
     * @param callstackHash Hash des Java-Callstacks am Auslöser
     * @param occurrences   Anzahl identischer Meldungen (mindestens 1)
     */
    public record ProblemEntry(Severity severity, String messageId, String text, List<String> objectNames,
                               int callstackHash, int occurrences) {
    }

    /** Senke des Studio-Problems-Panels. */
    @FunctionalInterface
    public interface ProblemsSink {

        /**
         * Nimmt einen neuen Problems-Eintrag entgegen (einmal je eindeutiger Meldung).
         *
         * @param entry Eintrag mit {@code occurrences == 1}
         */
        void report(ProblemEntry entry);
    }

    private static final String CATEGORY = "Vulkan";

    private final EngineLogger log;
    private final ProblemsSink sink;
    private final Severity minProblemSeverity;
    private final Map<Long, String> names = new ConcurrentHashMap<>();
    private final Map<String, Integer> indexByKey = new LinkedHashMap<>();
    private final List<ProblemEntry> problems = new ArrayList<>();

    /**
     * Erzeugt den Router.
     *
     * @param log                Engine-Log
     * @param sink               Problems-Panel
     * @param minProblemSeverity kleinster Schweregrad, der im Problems-Panel landet (üblich: {@link Severity#WARNING})
     */
    public VkDebugMessenger(EngineLogger log, ProblemsSink sink, Severity minProblemSeverity) {
        this.log = Objects.requireNonNull(log, "log");
        this.sink = Objects.requireNonNull(sink, "sink");
        this.minProblemSeverity = Objects.requireNonNull(minProblemSeverity, "minProblemSeverity");
    }

    /**
     * Vergibt einen Debug-Namen ({@code vkSetDebugUtilsObjectNameEXT}).
     *
     * @param handle Objekt-Handle
     * @param name   Name
     */
    public void setObjectName(long handle, String name) {
        names.put(handle, Objects.requireNonNull(name, "name"));
    }

    /**
     * Entfernt den Namen eines zerstörten Objekts.
     *
     * @param handle Objekt-Handle
     */
    public void clearObjectName(long handle) {
        names.remove(handle);
    }

    /**
     * Verarbeitet eine Meldung; der Callstack-Hash wird aus dem aktuellen Java-Callstack gebildet.
     *
     * @param message Meldung
     */
    public void onMessage(Message message) {
        onMessage(message, callstackHash());
    }

    /**
     * Verarbeitet eine Meldung mit vorgegebenem Callstack-Hash (z. B. von einem Aufzeichnungs-Thread).
     *
     * @param message       Meldung
     * @param callstackHash Hash
     */
    public void onMessage(Message message, int callstackHash) {
        List<String> objectNames = new ArrayList<>();
        for (ObjectRef o : message.objects()) {
            objectNames.add(names.getOrDefault(o.handle(), o.type() + "@0x" + Long.toHexString(o.handle())));
        }
        String line = message.messageIdName() + ": " + message.text()
                + (objectNames.isEmpty() ? "" : " [" + String.join(", ", objectNames) + "]");
        switch (message.severity()) {
            case VERBOSE -> log.log(EngineLogger.Level.DEBUG, CATEGORY, line);
            case INFO -> log.log(EngineLogger.Level.INFO, CATEGORY, line);
            case WARNING -> log.log(EngineLogger.Level.WARN, CATEGORY, line);
            case ERROR -> log.log(EngineLogger.Level.ERROR, CATEGORY, line);
            default -> throw new IllegalStateException();
        }
        if (message.severity().compareTo(minProblemSeverity) < 0) {
            return;
        }
        String key = message.severity() + "|" + message.messageIdName() + "|" + objectNames + "|" + callstackHash;
        ProblemEntry fresh = null;
        synchronized (this) {
            Integer at = indexByKey.get(key);
            if (at != null) {
                ProblemEntry old = problems.get(at);
                problems.set(at, new ProblemEntry(old.severity(), old.messageId(), old.text(), old.objectNames(),
                        old.callstackHash(), old.occurrences() + 1));
            } else {
                fresh = new ProblemEntry(message.severity(), message.messageIdName(), message.text(),
                        List.copyOf(objectNames), callstackHash, 1);
                indexByKey.put(key, problems.size());
                problems.add(fresh);
            }
        }
        if (fresh != null) {
            sink.report(fresh);
        }
    }

    /**
     * Momentaufnahme der Problems-Einträge samt Wiederholungszähler.
     *
     * @return Einträge in Eintreffensreihenfolge
     */
    public synchronized List<ProblemEntry> problems() {
        return List.copyOf(problems);
    }

    /**
     * Hash des aktuellen Java-Callstacks ohne die Frames dieser Klasse (Klasse, Methode, Zeile je Frame).
     *
     * @return Hash
     */
    static int callstackHash() {
        return StackWalker.getInstance().walk(frames -> {
            int h = 17;
            for (StackWalker.StackFrame f : (Iterable<StackWalker.StackFrame>) frames
                    .filter(fr -> !fr.getClassName().equals(VkDebugMessenger.class.getName()))
                    .limit(24)::iterator) {
                h = 31 * h + (f.getClassName() + '.' + f.getMethodName() + ':' + f.getLineNumber()).hashCode();
            }
            return h;
        });
    }
}

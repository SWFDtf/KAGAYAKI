package de.swfdtf.core;

import org.lwjgl.openal.AL10;
import org.lwjgl.opengl.GL11;
import org.lwjgl.system.Configuration;
import org.lwjgl.system.MemoryUtil;

import java.lang.StackWalker.StackFrame;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Detektor für nicht freigegebene LWJGL-Native-Memory-Allokationen, Direct-{@link ByteBuffer} sowie
 * OpenGL-/OpenAL-Handles ({@code #3234}).
 *
 * <p>Kann über {@link #beginScope(String)} / {@link #endScope(Scope)} pro JUnit-Testlauf aktiviert werden,
 * stellt instrumentierte Wrapper für {@link MemoryUtil} und {@link GL11}/{@link AL10} sowie einen
 * {@link TrackingMemoryAllocator} bereit und protokolliert verbleibende Ressourcen beim Shutdown über
 * {@link #reportOnShutdown(EngineLogger)}.</p>
 */
public final class NativeResourceLeakDetector {

    private static final NativeResourceLeakDetector GLOBAL = new NativeResourceLeakDetector();
    private static final StackWalker STACK_WALKER = StackWalker.getInstance();
    private static final int MAX_STACK_FRAMES = 10;

    /**
     * Kategorie einer überwachten nativen Ressource.
     */
    public enum ResourceKind {
        /** Nativer {@link ByteBuffer} oder über {@link MemoryUtil} allozierter Speicherblock. */
        DIRECT_BYTE_BUFFER,
        /** OpenGL-2D-Textur-Handle ({@code glGenTextures}). */
        GL_TEXTURE,
        /** Sonstiges OpenGL-Objekt-Handle (VBO, VAO, FBO, Shader, Query). */
        GL_HANDLE,
        /** OpenAL-Objekt-Handle (Buffer oder Source). */
        AL_HANDLE
    }

    /**
     * Datensatz einer nicht freigegebenen Ressource inklusive Allokations-Stacktrace.
     *
     * @param kind       Ressourcenkategorie
     * @param subType    Untertyp (z. B. {@code "ByteBuffer"}, {@code "GL_TEXTURE_2D"}, {@code "AL_SOURCE"})
     * @param handle     nativer Zeiger bzw. GL-/AL-Objekt-ID
     * @param bytes      Größe in Bytes ({@code 0} bei reinen GL-/AL-Handles)
     * @param label      optionale Diagnosebezeichnung
     * @param threadName Name des allozierenden Threads
     * @param stackTrace gekürzter Allokations-Stacktrace
     */
    public record ResourceLeak(
            ResourceKind kind,
            String subType,
            long handle,
            long bytes,
            String label,
            String threadName,
            List<String> stackTrace
    ) {

        /**
         * Formatiert das Leak einzeilig inklusive erstem relevanten Stack-Frame.
         *
         * @return Diagnosezeile
         */
        public String formatLine() {
            String origin = stackTrace.isEmpty() ? "<unbekannt>" : stackTrace.get(0);
            String desc = label == null || label.isEmpty() ? "" : " [" + label + "]";
            String sizePart = bytes > 0 ? " (" + bytes + " B)" : "";
            return kind + " " + subType + " handle=" + handle + sizePart + desc
                    + " thread=" + threadName + " @ " + origin;
        }
    }

    /**
     * Abschlussbericht eines Überwachungs-Scopes oder Shutdown-Checks.
     *
     * @param scopeName Name des geprüften Scopes
     * @param leaks     unveränderliche Liste aller nicht freigegebenen Ressourcen
     */
    public record LeakReport(String scopeName, List<ResourceLeak> leaks) {

        /**
         * Normalisiert die Leak-Liste.
         *
         * @param scopeName Scope-Name
         * @param leaks     gefundene Leaks
         */
        public LeakReport {
            Objects.requireNonNull(scopeName, "scopeName");
            leaks = leaks == null ? List.of() : List.copyOf(leaks);
        }

        /**
         * Prüft, ob mindestens ein Leak vorliegt.
         *
         * @return {@code true} bei mindestens einer nicht freigegebenen Ressource
         */
        public boolean hasLeaks() {
            return !leaks.isEmpty();
        }

        /**
         * Gesamtanzahl nicht freigegebener Ressourcen.
         *
         * @return Leak-Anzahl
         */
        public int totalLeaks() {
            return leaks.size();
        }

        /**
         * Anzahl nicht freigegebener {@link ByteBuffer}/Native-Memory-Blöcke.
         *
         * @return Anzahl geleakter Buffer
         */
        public long leakedByteBufferCount() {
            return leaks.stream().filter(l -> l.kind() == ResourceKind.DIRECT_BYTE_BUFFER).count();
        }

        /**
         * Anzahl nicht freigegebener OpenGL-Textur-IDs.
         *
         * @return Anzahl geleakter GL-Texturen
         */
        public long leakedGlTextureCount() {
            return leaks.stream().filter(l -> l.kind() == ResourceKind.GL_TEXTURE).count();
        }

        /**
         * Anzahl sonstiger nicht freigegebener OpenGL-Handles.
         *
         * @return Anzahl geleakter GL-Handles
         */
        public long leakedGlHandleCount() {
            return leaks.stream().filter(l -> l.kind() == ResourceKind.GL_HANDLE).count();
        }

        /**
         * Anzahl nicht freigegebener OpenAL-Handles.
         *
         * @return Anzahl geleakter AL-Handles
         */
        public long leakedAlHandleCount() {
            return leaks.stream().filter(l -> l.kind() == ResourceKind.AL_HANDLE).count();
        }

        /**
         * Erstellt einen mehrzeiligen Menschen-lesbaren Diagnosebericht.
         *
         * @return Berichtstext
         */
        public String formatReport() {
            if (leaks.isEmpty()) {
                return "NativeResourceLeakDetector[" + scopeName + "]: 0 unfreigegebene Ressourcen.";
            }
            StringBuilder sb = new StringBuilder();
            sb.append("NativeResourceLeakDetector[").append(scopeName).append("]: ")
                    .append(leaks.size()).append(" unfreigegebene Ressource(n):")
                    .append(System.lineSeparator());
            for (ResourceLeak leak : leaks) {
                sb.append("  - ").append(leak.formatLine()).append(System.lineSeparator());
                for (int i = 1; i < Math.min(4, leak.stackTrace().size()); i++) {
                    sb.append("      at ").append(leak.stackTrace().get(i)).append(System.lineSeparator());
                }
            }
            return sb.toString();
        }
    }

    /**
     * Geöffneter Überwachungs-Scope, der beim Schließen {@link #endScope(Scope)} ausführt.
     */
    public final class Scope implements AutoCloseable {

        private final long id;
        private final String name;
        private final AtomicBoolean closed = new AtomicBoolean(false);
        private LeakReport lastReport;

        private Scope(long id, String name) {
            this.id = id;
            this.name = name;
        }

        /**
         * Scope-Bezeichnung.
         *
         * @return Name
         */
        public String name() {
            return name;
        }

        /**
         * Liefert den beim Beenden erzeugten Bericht (oder den aktuellen Stand bei noch offenem Scope).
         *
         * @return aktueller bzw. finaler {@link LeakReport}
         */
        public LeakReport report() {
            return lastReport != null ? lastReport : snapshotScope(id, name);
        }

        @Override
        public void close() {
            if (closed.compareAndSet(false, true)) {
                lastReport = endScope(this);
            }
        }
    }

    /**
     * Instrumentierter {@link MemoryUtil.MemoryAllocator}, der jede {@code malloc}/{@code calloc}/
     * {@code realloc}/{@code aligned_alloc}-Allokation im zugehörigen {@link NativeResourceLeakDetector} erfasst.
     */
    public static final class TrackingMemoryAllocator implements MemoryUtil.MemoryAllocator {

        private final MemoryUtil.MemoryAllocator delegate;
        private final NativeResourceLeakDetector detector;

        /**
         * Erzeugt einen Tracking-Allocator auf Basis des Standard-LWJGL-Allocators.
         *
         * @param detector Ziel-Detektor
         */
        public TrackingMemoryAllocator(NativeResourceLeakDetector detector) {
            this(MemoryUtil.getAllocator(false), detector);
        }

        /**
         * Erzeugt einen Tracking-Allocator mit explizitem Ziel-Allocator.
         *
         * @param delegate zugrundeliegender Allocator
         * @param detector Ziel-Detektor
         */
        public TrackingMemoryAllocator(MemoryUtil.MemoryAllocator delegate, NativeResourceLeakDetector detector) {
            this.delegate = Objects.requireNonNull(delegate, "delegate");
            this.detector = Objects.requireNonNull(detector, "detector");
        }

        @Override
        public long getMalloc() {
            return delegate.getMalloc();
        }

        @Override
        public long getCalloc() {
            return delegate.getCalloc();
        }

        @Override
        public long getRealloc() {
            return delegate.getRealloc();
        }

        @Override
        public long getFree() {
            return delegate.getFree();
        }

        @Override
        public long getAlignedAlloc() {
            return delegate.getAlignedAlloc();
        }

        @Override
        public long getAlignedFree() {
            return delegate.getAlignedFree();
        }

        @Override
        public long malloc(long size) {
            long ptr = delegate.malloc(size);
            if (ptr != MemoryUtil.NULL) {
                detector.recordAllocation(
                        ResourceKind.DIRECT_BYTE_BUFFER, "MemoryAllocator.malloc", ptr, size, "malloc");
            }
            return ptr;
        }

        @Override
        public long calloc(long num, long size) {
            long ptr = delegate.calloc(num, size);
            if (ptr != MemoryUtil.NULL) {
                detector.recordAllocation(
                        ResourceKind.DIRECT_BYTE_BUFFER, "MemoryAllocator.calloc", ptr, num * size, "calloc");
            }
            return ptr;
        }

        @Override
        public long realloc(long ptr, long size) {
            if (ptr != MemoryUtil.NULL) {
                detector.releaseEntry(ResourceKind.DIRECT_BYTE_BUFFER, "MemoryAllocator", ptr);
            }
            long next = delegate.realloc(ptr, size);
            if (next != MemoryUtil.NULL) {
                detector.recordAllocation(
                        ResourceKind.DIRECT_BYTE_BUFFER, "MemoryAllocator.realloc", next, size, "realloc");
            }
            return next;
        }

        @Override
        public void free(long ptr) {
            if (ptr != MemoryUtil.NULL) {
                detector.releaseEntry(ResourceKind.DIRECT_BYTE_BUFFER, "MemoryAllocator", ptr);
            }
            delegate.free(ptr);
        }

        @Override
        public long aligned_alloc(long alignment, long size) {
            long ptr = delegate.aligned_alloc(alignment, size);
            if (ptr != MemoryUtil.NULL) {
                detector.recordAllocation(
                        ResourceKind.DIRECT_BYTE_BUFFER, "MemoryAllocator.aligned_alloc", ptr, size, "aligned_alloc");
            }
            return ptr;
        }

        @Override
        public void aligned_free(long ptr) {
            if (ptr != MemoryUtil.NULL) {
                detector.releaseEntry(ResourceKind.DIRECT_BYTE_BUFFER, "MemoryAllocator", ptr);
            }
            delegate.aligned_free(ptr);
        }
    }

    private record EntryKey(ResourceKind kind, String keyDomain, long handle) {
    }

    private record TrackedEntry(
            long scopeId,
            ResourceKind kind,
            String subType,
            long handle,
            long bytes,
            String label,
            String threadName,
            List<String> stackTrace
    ) {
        ResourceLeak toLeak() {
            return new ResourceLeak(kind, subType, handle, bytes, label, threadName, stackTrace);
        }
    }

    private final Map<EntryKey, TrackedEntry> activeEntries = new ConcurrentHashMap<>();
    private final AtomicInteger activeScopeCount = new AtomicInteger(0);
    private final AtomicBoolean globalTrackingEnabled = new AtomicBoolean(false);
    private final AtomicLong scopeIdSequence = new AtomicLong(0);
    private final AtomicLong currentScopeId = new AtomicLong(0);

    /**
     * Erzeugt eine isolierte Detektor-Instanz (z. B. für dedizierte Allocator-Tests).
     */
    public NativeResourceLeakDetector() {
    }

    /**
     * Liefert die globale Detektor-Instanz für Engine- und JUnit-Integration.
     *
     * @return globale Instanz
     */
    public static NativeResourceLeakDetector global() {
        return GLOBAL;
    }

    /**
     * Aktiviert oder deaktiviert die globale Erfassung auch außerhalb expliziter Test-Scopes.
     *
     * @param enabled {@code true} für dauerhafte Shutdown-Überwachung
     */
    public void setGlobalTrackingEnabled(boolean enabled) {
        globalTrackingEnabled.set(enabled);
    }

    /**
     * Prüft, ob aktuell mindestens ein Scope aktiv ist oder globale Erfassung eingeschaltet wurde.
     *
     * @return {@code true}, wenn Ressourcen verfolgt werden
     */
    public boolean isTrackingEnabled() {
        return activeScopeCount.get() > 0 || globalTrackingEnabled.get();
    }

    /**
     * Öffnet einen neuen Überwachungs-Scope und aktiviert die Ressourcenverfolgung.
     *
     * @param name Name des Scopes (z. B. Testmethodenname)
     * @return geöffneter {@link Scope}
     */
    public Scope beginScope(String name) {
        Objects.requireNonNull(name, "name");
        long id = scopeIdSequence.incrementAndGet();
        currentScopeId.set(id);
        activeScopeCount.incrementAndGet();
        return new Scope(id, name);
    }

    /**
     * Beendet einen Scope, entfernt alle ihm zugeordneten Einträge aus dem aktiven Bestand und liefert den Bericht.
     *
     * @param scope zu schließender Scope
     * @return Bericht über alle noch offenen Ressourcen dieses Scopes
     */
    public LeakReport endScope(Scope scope) {
        Objects.requireNonNull(scope, "scope");
        List<ResourceLeak> found = new ArrayList<>();
        var it = activeEntries.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<EntryKey, TrackedEntry> entry = it.next();
            if (entry.getValue().scopeId() == scope.id) {
                found.add(entry.getValue().toLeak());
                it.remove();
            }
        }
        found.sort(Comparator.comparing(ResourceLeak::kind).thenComparingLong(ResourceLeak::handle));
        activeScopeCount.updateAndGet(c -> Math.max(0, c - 1));
        return new LeakReport(scope.name(), found);
    }

    /**
     * Alloziert einen verfolgten nativen {@link ByteBuffer} über {@link MemoryUtil#memAlloc(int)}.
     *
     * @param capacity Größe in Bytes ({@code >= 0})
     * @param label    Diagnosebezeichnung
     * @return direkt alloziierter {@link ByteBuffer}
     */
    public ByteBuffer allocByteBuffer(int capacity, String label) {
        ByteBuffer buffer = MemoryUtil.memAlloc(capacity);
        trackDirectBuffer(buffer, label);
        return buffer;
    }

    /**
     * Alloziert einen genullten, verfolgten nativen {@link ByteBuffer} über {@link MemoryUtil#memCalloc(int, int)}.
     *
     * @param num   Elementanzahl
     * @param size  Elementgröße in Bytes
     * @param label Diagnosebezeichnung
     * @return direkt alloziierter {@link ByteBuffer}
     */
    public ByteBuffer callocByteBuffer(int num, int size, String label) {
        ByteBuffer buffer = MemoryUtil.memCalloc(num, size);
        trackDirectBuffer(buffer, label);
        return buffer;
    }

    /**
     * Trägt die Freigabe aus und gibt den Puffer über {@link MemoryUtil#memFree(Buffer)} frei.
     *
     * @param buffer freizugebender Direct-Buffer (darf {@code null} sein)
     */
    public void free(Buffer buffer) {
        if (buffer != null) {
            releaseDirectBuffer(buffer);
            MemoryUtil.memFree(buffer);
        }
    }

    /**
     * Registriert einen bereits alloziierten Direct-{@link ByteBuffer} zur Überwachung.
     *
     * @param buffer Direct-Buffer
     * @param label  Diagnosebezeichnung
     */
    public void trackDirectBuffer(ByteBuffer buffer, String label) {
        if (buffer == null || !isTrackingEnabled() || !buffer.isDirect()) {
            return;
        }
        long address = MemoryUtil.memAddress0(buffer);
        recordAllocation(ResourceKind.DIRECT_BYTE_BUFFER, "ByteBuffer", address, buffer.capacity(), label);
    }

    /**
     * Markiert einen überwachten Direct-{@link Buffer} als freigegeben.
     *
     * @param buffer freigegebener Buffer
     */
    public void releaseDirectBuffer(Buffer buffer) {
        if (buffer == null || !buffer.isDirect() || activeEntries.isEmpty()) {
            return;
        }
        long address = MemoryUtil.memAddress0(buffer);
        releaseEntry(ResourceKind.DIRECT_BYTE_BUFFER, "ByteBuffer", address);
    }

    /**
     * Erzeugt eine OpenGL-Textur via {@link GL11#glGenTextures()} und registriert deren ID.
     *
     * @param label Diagnosebezeichnung
     * @return erzeugte OpenGL-Textur-ID
     */
    public int glGenTexture(String label) {
        int id = GL11.glGenTextures();
        if (id != 0) {
            trackGlTexture(id, label);
        }
        return id;
    }

    /**
     * Entfernt die Überwachung und löscht die OpenGL-Textur via {@link GL11#glDeleteTextures(int)}.
     *
     * @param textureId Textur-ID
     */
    public void glDeleteTexture(int textureId) {
        if (textureId != 0) {
            releaseGlTexture(textureId);
            GL11.glDeleteTextures(textureId);
        }
    }

    /**
     * Registriert eine OpenGL-Textur-ID zur Leak-Überwachung.
     *
     * @param textureId Textur-ID ({@code > 0})
     * @param label     Diagnosebezeichnung
     */
    public void trackGlTexture(int textureId, String label) {
        if (textureId <= 0 || !isTrackingEnabled()) {
            return;
        }
        recordAllocation(ResourceKind.GL_TEXTURE, "GL_TEXTURE_2D", textureId, 0L, label);
    }

    /**
     * Markiert eine OpenGL-Textur-ID als freigegeben.
     *
     * @param textureId Textur-ID
     */
    public void releaseGlTexture(int textureId) {
        if (textureId <= 0 || activeEntries.isEmpty()) {
            return;
        }
        releaseEntry(ResourceKind.GL_TEXTURE, "GL_TEXTURE_2D", textureId);
    }

    /**
     * Registriert ein allgemeines OpenGL-Handle (z. B. VBO, VAO, FBO, Shader).
     *
     * @param subType Typbezeichnung
     * @param handle  GL-Objekt-ID ({@code > 0})
     * @param label   Diagnosebezeichnung
     */
    public void trackGlHandle(String subType, int handle, String label) {
        if (handle <= 0 || !isTrackingEnabled()) {
            return;
        }
        recordAllocation(ResourceKind.GL_HANDLE, Objects.requireNonNull(subType, "subType"), handle, 0L, label);
    }

    /**
     * Markiert ein allgemeines OpenGL-Handle als freigegeben.
     *
     * @param subType Typbezeichnung
     * @param handle  GL-Objekt-ID
     */
    public void releaseGlHandle(String subType, int handle) {
        if (handle <= 0 || activeEntries.isEmpty()) {
            return;
        }
        releaseEntry(ResourceKind.GL_HANDLE, Objects.requireNonNull(subType, "subType"), handle);
    }

    /**
     * Erzeugt einen OpenAL-Buffer via {@link AL10#alGenBuffers()} und registriert ihn.
     *
     * @param label Diagnosebezeichnung
     * @return OpenAL-Buffer-ID
     */
    public int alGenBuffer(String label) {
        int id = AL10.alGenBuffers();
        if (id != 0) {
            trackAlBuffer(id, label);
        }
        return id;
    }

    /**
     * Löscht einen OpenAL-Buffer via {@link AL10#alDeleteBuffers(int)} und gibt die Überwachung frei.
     *
     * @param bufferId OpenAL-Buffer-ID
     */
    public void alDeleteBuffer(int bufferId) {
        if (bufferId != 0) {
            releaseAlBuffer(bufferId);
            AL10.alDeleteBuffers(bufferId);
        }
    }

    /**
     * Registriert ein OpenAL-Buffer-Handle.
     *
     * @param bufferId OpenAL-Buffer-ID
     * @param label    Diagnosebezeichnung
     */
    public void trackAlBuffer(int bufferId, String label) {
        if (bufferId <= 0 || !isTrackingEnabled()) {
            return;
        }
        recordAllocation(ResourceKind.AL_HANDLE, "AL_BUFFER", bufferId, 0L, label);
    }

    /**
     * Markiert ein OpenAL-Buffer-Handle als freigegeben.
     *
     * @param bufferId OpenAL-Buffer-ID
     */
    public void releaseAlBuffer(int bufferId) {
        if (bufferId <= 0 || activeEntries.isEmpty()) {
            return;
        }
        releaseEntry(ResourceKind.AL_HANDLE, "AL_BUFFER", bufferId);
    }

    /**
     * Registriert ein OpenAL-Source-Handle.
     *
     * @param sourceId OpenAL-Source-ID
     * @param label    Diagnosebezeichnung
     */
    public void trackAlSource(int sourceId, String label) {
        if (sourceId <= 0 || !isTrackingEnabled()) {
            return;
        }
        recordAllocation(ResourceKind.AL_HANDLE, "AL_SOURCE", sourceId, 0L, label);
    }

    /**
     * Markiert ein OpenAL-Source-Handle als freigegeben.
     *
     * @param sourceId OpenAL-Source-ID
     */
    public void releaseAlSource(int sourceId) {
        if (sourceId <= 0 || activeEntries.isEmpty()) {
            return;
        }
        releaseEntry(ResourceKind.AL_HANDLE, "AL_SOURCE", sourceId);
    }

    /**
     * Liest optional aktive LWJGL-DebugAllocator-Leaks per {@link MemoryUtil#memReport}, sofern
     * {@code Configuration.DEBUG_MEMORY_ALLOCATOR} aktiv ist.
     *
     * @return gefundene LWJGL-Debug-Leaks (leer, wenn Debug-Allocator deaktiviert)
     */
    public static List<ResourceLeak> collectLwjglDebugAllocatorLeaks() {
        if (!Boolean.TRUE.equals(Configuration.DEBUG_MEMORY_ALLOCATOR.get(false))) {
            return List.of();
        }
        List<ResourceLeak> leaks = Collections.synchronizedList(new ArrayList<>());
        MemoryUtil.memReport((address, memory, threadId, threadName, stacktrace) -> {
            List<String> frames = new ArrayList<>();
            if (stacktrace != null) {
                for (StackTraceElement el : stacktrace) {
                    frames.add(el.toString());
                    if (frames.size() >= MAX_STACK_FRAMES) {
                        break;
                    }
                }
            }
            leaks.add(new ResourceLeak(
                    ResourceKind.DIRECT_BYTE_BUFFER,
                    "LWJGL_DEBUG_ALLOCATOR",
                    address,
                    memory,
                    "debugAllocator",
                    threadName != null ? threadName : ("thread-" + threadId),
                    List.copyOf(frames)
            ));
        });
        return List.copyOf(leaks);
    }

    /**
     * Erzeugt einen Schnappschuss aller aktuell nicht freigegebenen Ressourcen dieses Detektors.
     *
     * @return aktueller {@link LeakReport}
     */
    public LeakReport snapshotAllLeaks() {
        List<ResourceLeak> leaks = new ArrayList<>(activeEntries.size());
        for (TrackedEntry entry : activeEntries.values()) {
            leaks.add(entry.toLeak());
        }
        leaks.sort(Comparator.comparing(ResourceLeak::kind).thenComparingLong(ResourceLeak::handle));
        return new LeakReport("shutdown", leaks);
    }

    /**
     * Protokolliert alle verbliebenen Ressourcen beim Shutdown über {@link EngineLogger} und liefert den Bericht.
     *
     * @param logger Ziel-Logger (darf {@code null} sein, dann Ausgabe nur über Rückgabewert)
     * @return Shutdown-{@link LeakReport}
     */
    public LeakReport reportOnShutdown(EngineLogger logger) {
        LeakReport report = snapshotAllLeaks();
        if (logger != null) {
            if (report.hasLeaks()) {
                logger.warn("NativeLeakDetector", report.formatReport());
            } else {
                logger.info("NativeLeakDetector", report.formatReport());
            }
        }
        return report;
    }

    /**
     * Registriert einen JVM-Shutdown-Hook zur automatischen Protokollierung nicht freigegebener nativer Ressourcen.
     *
     * @param logger Logger für die Shutdown-Ausgabe
     * @return erzeugter Shutdown-Thread (noch registriert)
     */
    public Thread installShutdownHook(EngineLogger logger) {
        Objects.requireNonNull(logger, "logger");
        Thread hook = new Thread(() -> reportOnShutdown(logger), "kagayaki-native-leak-shutdown");
        Runtime.getRuntime().addShutdownHook(hook);
        return hook;
    }

    /**
     * Leert alle internen Tracking-Einträge (nur für isolierte Test-Bereinigung).
     */
    public void clearTrackedEntries() {
        activeEntries.clear();
    }

    private LeakReport snapshotScope(long scopeId, String scopeName) {
        List<ResourceLeak> found = new ArrayList<>();
        for (TrackedEntry entry : activeEntries.values()) {
            if (entry.scopeId() == scopeId) {
                found.add(entry.toLeak());
            }
        }
        found.sort(Comparator.comparing(ResourceLeak::kind).thenComparingLong(ResourceLeak::handle));
        return new LeakReport(scopeName, found);
    }

    private void recordAllocation(ResourceKind kind, String subType, long handle, long bytes, String label) {
        if (!isTrackingEnabled()) {
            return;
        }
        String domain = domainFor(kind, subType);
        EntryKey key = new EntryKey(kind, domain, handle);
        List<String> frames = captureStackTrace();
        TrackedEntry entry = new TrackedEntry(
                currentScopeId.get(),
                kind,
                subType,
                handle,
                bytes,
                label,
                Thread.currentThread().getName(),
                frames
        );
        activeEntries.put(key, entry);
    }

    private void releaseEntry(ResourceKind kind, String subType, long handle) {
        activeEntries.remove(new EntryKey(kind, domainFor(kind, subType), handle));
    }

    private static String domainFor(ResourceKind kind, String subType) {
        return switch (kind) {
            case DIRECT_BYTE_BUFFER -> subType.startsWith("MemoryAllocator") ? "MemoryAllocator" : "ByteBuffer";
            case GL_TEXTURE -> "GL_TEXTURE_2D";
            case GL_HANDLE, AL_HANDLE -> subType;
        };
    }

    private static List<String> captureStackTrace() {
        return STACK_WALKER.walk(stream -> stream
                .filter(f -> !f.getClassName().equals(NativeResourceLeakDetector.class.getName())
                        && !f.getClassName().equals(TrackingMemoryAllocator.class.getName()))
                .limit(MAX_STACK_FRAMES)
                .map(StackFrame::toString)
                .toList());
    }
}

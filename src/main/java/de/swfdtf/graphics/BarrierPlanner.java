package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Automatische Sync2-Barrierengenerierung ({@code #4634}): leitet aus den Ressourcenzuständen eines Render-Graphen
 * minimale {@code VkImageMemoryBarrier2}-Batches inklusive Layout-Transitionen und Split-Barrieren ab.
 *
 * <p>Je Image wird die Zugriffsfolge der Pässe (Reihenfolge = Ausführungsreihenfolge) in <em>Epochen</em>
 * zerlegt: ein Schreibzugriff beginnt eine Epoche, alle folgenden Lesezugriffe im gleichen Layout teilen sich
 * <em>eine</em> Barriere, deren Ziel-Stages/-Zugriffe die Vereinigung aller Leser der Epoche sind
 * (Look-ahead). Lese-nach-Lese im gleichen Layout braucht keine Barriere. Liegt zwischen Erzeuger und Verbraucher
 * mindestens ein unbeteiligter Pass, wird die Barriere als Split-Barriere ({@code vkCmdSetEvent2} nach dem
 * Erzeuger, {@code vkCmdWaitEvents2} vor dem Verbraucher) ausgegeben; sonst als gebündeltes
 * {@code vkCmdPipelineBarrier2}. Die Barrieren eines Verbrauchers landen in einem Batch.</p>
 *
 * <p>{@link #validate(List, Map, Plan)} ist ein davon unabhängiger Wiedergabe-Prüfer (Sync-Hazard-Check wie die
 * Synchronization-Validation der Khronos-Layer): er meldet fehlende oder zu schwache Abhängigkeiten (RAW, WAR, WAW),
 * falsche {@code oldLayout}s und Layout-Transitionen ohne Abhängigkeit zum vorigen Zugriff.</p>
 *
 * <p>Annahme: alle Images beginnen als {@link Layout#UNDEFINED} (transiente Ressourcen des Frames); der Inhalt vor
 * dem ersten Zugriff wird verworfen.</p>
 */
public final class BarrierPlanner {

    /** {@code VK_PIPELINE_STAGE_2_ALL_COMMANDS_BIT}. */
    public static final long STAGE_ALL_COMMANDS = 0x10000L;
    /** {@code VK_PIPELINE_STAGE_2_FRAGMENT_SHADER_BIT}. */
    public static final long STAGE_FRAGMENT_SHADER = 0x80L;
    /** {@code VK_PIPELINE_STAGE_2_EARLY_FRAGMENT_TESTS_BIT | LATE_FRAGMENT_TESTS_BIT}. */
    public static final long STAGE_FRAGMENT_TESTS = 0x300L;
    /** {@code VK_PIPELINE_STAGE_2_COLOR_ATTACHMENT_OUTPUT_BIT}. */
    public static final long STAGE_COLOR_OUTPUT = 0x400L;
    /** {@code VK_PIPELINE_STAGE_2_COMPUTE_SHADER_BIT}. */
    public static final long STAGE_COMPUTE_SHADER = 0x800L;
    /** {@code VK_PIPELINE_STAGE_2_ALL_TRANSFER_BIT}. */
    public static final long STAGE_TRANSFER = 0x1000L;

    private static final long ACCESS_COLOR_READ = 0x80L;
    private static final long ACCESS_COLOR_WRITE = 0x100L;
    private static final long ACCESS_DEPTH_READ = 0x200L;
    private static final long ACCESS_DEPTH_WRITE = 0x400L;
    private static final long ACCESS_TRANSFER_READ = 0x800L;
    private static final long ACCESS_TRANSFER_WRITE = 0x1000L;
    private static final long ACCESS_SAMPLED_READ = 0x100000000L;
    private static final long ACCESS_STORAGE_READ = 0x200000000L;
    private static final long ACCESS_STORAGE_WRITE = 0x400000000L;

    /** Image-Layout ({@code VkImageLayout}). */
    public enum Layout {
        /** {@code VK_IMAGE_LAYOUT_UNDEFINED}. */
        UNDEFINED,
        /** {@code VK_IMAGE_LAYOUT_GENERAL}. */
        GENERAL,
        /** {@code VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL}. */
        COLOR_ATTACHMENT,
        /** {@code VK_IMAGE_LAYOUT_DEPTH_ATTACHMENT_OPTIMAL}. */
        DEPTH_ATTACHMENT,
        /** {@code VK_IMAGE_LAYOUT_DEPTH_READ_ONLY_OPTIMAL}. */
        DEPTH_READ_ONLY,
        /** {@code VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL}. */
        SHADER_READ_ONLY,
        /** {@code VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL}. */
        TRANSFER_SRC,
        /** {@code VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL}. */
        TRANSFER_DST,
        /** {@code VK_IMAGE_LAYOUT_PRESENT_SRC_KHR}. */
        PRESENT_SRC
    }

    /** Art, wie ein Pass ein Image benutzt: Stage, Zugriff und benötigtes Layout. */
    public enum Usage {
        /** Kopieren in das Image. */
        TRANSFER_WRITE(STAGE_TRANSFER, ACCESS_TRANSFER_WRITE, Layout.TRANSFER_DST, true),
        /** Kopieren aus dem Image. */
        TRANSFER_READ(STAGE_TRANSFER, ACCESS_TRANSFER_READ, Layout.TRANSFER_SRC, false),
        /** Color-Attachment beschreiben (inklusive Blending). */
        COLOR_WRITE(STAGE_COLOR_OUTPUT, ACCESS_COLOR_READ | ACCESS_COLOR_WRITE, Layout.COLOR_ATTACHMENT, true),
        /** Depth-Attachment beschreiben. */
        DEPTH_WRITE(STAGE_FRAGMENT_TESTS, ACCESS_DEPTH_READ | ACCESS_DEPTH_WRITE, Layout.DEPTH_ATTACHMENT, true),
        /** Depth-Attachment nur testen. */
        DEPTH_READ(STAGE_FRAGMENT_TESTS, ACCESS_DEPTH_READ, Layout.DEPTH_READ_ONLY, false),
        /** Im Fragment-Shader samplen. */
        FRAGMENT_SAMPLE(STAGE_FRAGMENT_SHADER, ACCESS_SAMPLED_READ, Layout.SHADER_READ_ONLY, false),
        /** Im Compute-Shader samplen. */
        COMPUTE_SAMPLE(STAGE_COMPUTE_SHADER, ACCESS_SAMPLED_READ, Layout.SHADER_READ_ONLY, false),
        /** Im Fragment-Shader als Storage lesen. */
        FRAGMENT_STORAGE_READ(STAGE_FRAGMENT_SHADER, ACCESS_STORAGE_READ, Layout.GENERAL, false),
        /** Im Compute-Shader als Storage lesen. */
        COMPUTE_STORAGE_READ(STAGE_COMPUTE_SHADER, ACCESS_STORAGE_READ, Layout.GENERAL, false),
        /** Im Compute-Shader als Storage lesen und schreiben. */
        COMPUTE_STORAGE_WRITE(STAGE_COMPUTE_SHADER, ACCESS_STORAGE_READ | ACCESS_STORAGE_WRITE, Layout.GENERAL, true),
        /** Zur Präsentation übergeben (nur als Endzustand sinnvoll). */
        PRESENT(0L, 0L, Layout.PRESENT_SRC, false);

        private final long stage;
        private final long access;
        private final Layout layout;
        private final boolean write;

        Usage(long stage, long access, Layout layout, boolean write) {
            this.stage = stage;
            this.access = access;
            this.layout = layout;
            this.write = write;
        }

        /**
         * Pipeline-Stage ({@code VkPipelineStageFlags2}).
         *
         * @return Stage-Maske
         */
        public long stage() {
            return stage;
        }

        /**
         * Zugriff ({@code VkAccessFlags2}).
         *
         * @return Zugriffsmaske
         */
        public long access() {
            return access;
        }

        /**
         * Benötigtes Layout.
         *
         * @return Layout
         */
        public Layout layout() {
            return layout;
        }

        /**
         * Gibt an, ob die Nutzung schreibt.
         *
         * @return {@code true} bei Schreibzugriff
         */
        public boolean writes() {
            return write;
        }
    }

    /**
     * Ressourcennutzung eines Passes.
     *
     * @param resource Name des Images
     * @param usage    Art der Nutzung
     */
    public record Use(String resource, Usage usage) {

        /**
         * Prüft die Felder.
         *
         * @param resource Name des Images
         * @param usage    Art der Nutzung
         */
        public Use {
            Objects.requireNonNull(resource, "resource");
            Objects.requireNonNull(usage, "usage");
        }
    }

    /**
     * Render-Pass des Graphen in Ausführungsreihenfolge.
     *
     * @param name Name
     * @param uses Image-Nutzungen (je Image höchstens eine)
     */
    public record Pass(String name, List<Use> uses) {

        /**
         * Kopiert die Nutzungsliste.
         *
         * @param name Name
         * @param uses Nutzungen
         */
        public Pass {
            Objects.requireNonNull(name, "name");
            uses = List.copyOf(uses);
        }

        /**
         * Kurzschreibweise.
         *
         * @param name Name
         * @param uses Nutzungen
         * @return Pass
         */
        public static Pass of(String name, Use... uses) {
            return new Pass(name, List.of(uses));
        }
    }

    /**
     * Ein {@code VkImageMemoryBarrier2}.
     *
     * @param resource  Image
     * @param srcStage  {@code srcStageMask}
     * @param srcAccess {@code srcAccessMask}
     * @param dstStage  {@code dstStageMask}
     * @param dstAccess {@code dstAccessMask}
     * @param oldLayout altes Layout
     * @param newLayout neues Layout
     */
    public record ImageBarrier(String resource, long srcStage, long srcAccess, long dstStage, long dstAccess,
                               Layout oldLayout, Layout newLayout) {

        /**
         * Gibt an, ob die Barriere das Layout wechselt.
         *
         * @return {@code true} bei Layout-Transition
         */
        public boolean transition() {
            return oldLayout != newLayout;
        }
    }

    /** Art eines Barrieren-Befehls. */
    public enum Kind {
        /** {@code vkCmdPipelineBarrier2}. */
        PIPELINE_BARRIER,
        /** {@code vkCmdSetEvent2} (Erzeuger-Hälfte einer Split-Barriere). */
        SET_EVENT,
        /** {@code vkCmdWaitEvents2} (Verbraucher-Hälfte einer Split-Barriere). */
        WAIT_EVENTS
    }

    /**
     * Ein Barrieren-Befehl vor einem Pass.
     *
     * @param kind       Art
     * @param beforePass Index des Passes, vor dem der Befehl aufgezeichnet wird ({@code passes.size()} = nach dem
     *                   letzten Pass)
     * @param event      Event-Nummer (nur bei {@code SET_EVENT}/{@code WAIT_EVENTS}, sonst {@code -1})
     * @param barriers   zugehörige Barrieren
     */
    public record Command(Kind kind, int beforePass, int event, List<ImageBarrier> barriers) {

        /**
         * Kopiert die Barrierenliste.
         *
         * @param kind       Art
         * @param beforePass Pass-Index
         * @param event      Event
         * @param barriers   Barrieren
         */
        public Command {
            Objects.requireNonNull(kind, "kind");
            barriers = List.copyOf(barriers);
        }
    }

    /**
     * Ergebnis der Planung: Befehle in Aufzeichnungsreihenfolge.
     *
     * @param commands Befehle sortiert nach {@code beforePass}; je Position erst {@code SET_EVENT}, dann
     *                 {@code WAIT_EVENTS}, dann {@code PIPELINE_BARRIER}
     */
    public record Plan(List<Command> commands) {

        /**
         * Kopiert die Befehlsliste.
         *
         * @param commands Befehle
         */
        public Plan {
            commands = List.copyOf(commands);
        }

        /**
         * Anzahl verschiedener {@code VkImageMemoryBarrier2} (eine Split-Barriere zählt einmal).
         *
         * @return Barrierenzahl
         */
        public int barrierCount() {
            int n = 0;
            for (Command c : commands) {
                if (c.kind() != Kind.WAIT_EVENTS) {
                    n += c.barriers().size();
                }
            }
            return n;
        }

        /**
         * Anzahl der Befehle ({@code vkCmd*}-Aufrufe).
         *
         * @return Befehlszahl
         */
        public int commandCount() {
            return commands.size();
        }

        /**
         * Anzahl der Split-Barrieren.
         *
         * @return Zahl der {@code SET_EVENT}-Befehle
         */
        public int splitCount() {
            return (int) commands.stream().filter(c -> c.kind() == Kind.SET_EVENT).count();
        }
    }

    private record Event(int pass, Usage usage) {
    }

    private record Pending(int producer, int consumer, ImageBarrier barrier) {
    }

    private BarrierPlanner() {
    }

    /**
     * Plant die Barrieren eines Passes-Graphen.
     *
     * @param passes      Pässe in Ausführungsreihenfolge
     * @param finalUsages Endzustand einzelner Images nach dem letzten Pass (z. B. {@link Usage#PRESENT})
     * @return Plan
     * @throws IllegalArgumentException wenn ein Pass dasselbe Image mehrfach benutzt
     */
    public static Plan plan(List<Pass> passes, Map<String, Usage> finalUsages) {
        Map<String, List<Event>> timelines = new LinkedHashMap<>();
        for (int i = 0; i < passes.size(); i++) {
            Set<String> seen = new HashSet<>();
            for (Use u : passes.get(i).uses()) {
                if (!seen.add(u.resource())) {
                    throw new IllegalArgumentException("Pass " + passes.get(i).name() + " nutzt " + u.resource()
                            + " mehrfach");
                }
                timelines.computeIfAbsent(u.resource(), k -> new ArrayList<>()).add(new Event(i, u.usage()));
            }
        }
        finalUsages.forEach((resource, usage) ->
                timelines.computeIfAbsent(resource, k -> new ArrayList<>()).add(new Event(passes.size(), usage)));

        List<Pending> splits = new ArrayList<>();
        Map<Integer, List<ImageBarrier>> immediate = new TreeMap<>();
        for (Map.Entry<String, List<Event>> e : timelines.entrySet()) {
            planResource(e.getKey(), e.getValue(), splits, immediate);
        }
        return assemble(splits, immediate);
    }

    private static void planResource(String resource, List<Event> events, List<Pending> splits,
                                     Map<Integer, List<ImageBarrier>> immediate) {
        Layout layout = Layout.UNDEFINED;
        long writerStage = 0;
        long writerAccess = 0;
        long readerStages = 0;
        long visibleStage = 0;
        long visibleAccess = 0;
        int producer = -1;
        for (int i = 0; i < events.size(); i++) {
            Event ev = events.get(i);
            Usage u = ev.usage();
            boolean needsLayout = u.layout() != layout;
            boolean covered = !u.writes() && !needsLayout && contains(visibleStage, u.stage())
                    && contains(visibleAccess, u.access());
            boolean needsBarrier = u.writes() || needsLayout || !covered;
            if (needsBarrier) {
                long dstStage = u.stage();
                long dstAccess = u.access();
                if (!u.writes()) {
                    for (int j = i + 1; j < events.size() && !events.get(j).usage().writes()
                            && events.get(j).usage().layout() == u.layout(); j++) {
                        dstStage |= events.get(j).usage().stage();
                        dstAccess |= events.get(j).usage().access();
                    }
                }
                ImageBarrier barrier = new ImageBarrier(resource, writerStage | readerStages, writerAccess,
                        dstStage, dstAccess, layout, u.layout());
                if (producer >= 0 && ev.pass() - producer >= 2) {
                    splits.add(new Pending(producer, ev.pass(), barrier));
                } else {
                    immediate.computeIfAbsent(ev.pass(), k -> new ArrayList<>()).add(barrier);
                }
                visibleStage = dstStage;
                visibleAccess = dstAccess;
            }
            if (u.writes()) {
                writerStage = u.stage();
                writerAccess = u.access();
                readerStages = 0;
                visibleStage = 0;
                visibleAccess = 0;
            } else {
                readerStages |= u.stage();
            }
            layout = u.layout();
            producer = ev.pass();
        }
    }

    private static boolean contains(long mask, long bits) {
        return (mask & bits) == bits;
    }

    /** Stage-Masken: {@code ALL_COMMANDS} deckt jede Stage ab. */
    private static boolean stageCovered(long mask, long bits) {
        return (mask & STAGE_ALL_COMMANDS) != 0 || contains(mask, bits);
    }

    private static Plan assemble(List<Pending> splits, Map<Integer, List<ImageBarrier>> immediate) {
        Map<Long, List<Pending>> groups = new TreeMap<>();
        for (Pending p : splits) {
            groups.computeIfAbsent(((long) p.producer() << 32) | p.consumer(), k -> new ArrayList<>()).add(p);
        }
        Map<Integer, List<Command>> sets = new TreeMap<>();
        Map<Integer, List<Command>> waits = new TreeMap<>();
        int event = 0;
        for (List<Pending> group : groups.values()) {
            List<ImageBarrier> barriers = group.stream().map(Pending::barrier).toList();
            sets.computeIfAbsent(group.get(0).producer() + 1, k -> new ArrayList<>())
                    .add(new Command(Kind.SET_EVENT, group.get(0).producer() + 1, event, barriers));
            waits.computeIfAbsent(group.get(0).consumer(), k -> new ArrayList<>())
                    .add(new Command(Kind.WAIT_EVENTS, group.get(0).consumer(), event, barriers));
            event++;
        }
        Set<Integer> positions = new TreeSet<>();
        positions.addAll(sets.keySet());
        positions.addAll(waits.keySet());
        positions.addAll(immediate.keySet());
        List<Command> commands = new ArrayList<>();
        for (int pos : positions) {
            commands.addAll(sets.getOrDefault(pos, List.of()));
            commands.addAll(waits.getOrDefault(pos, List.of()));
            if (immediate.containsKey(pos)) {
                commands.add(new Command(Kind.PIPELINE_BARRIER, pos, -1, immediate.get(pos)));
            }
        }
        return new Plan(commands);
    }

    // ---------------------------------------------------------------------------------------------------------
    // Sync-Hazard-Prüfung
    // ---------------------------------------------------------------------------------------------------------

    /** Offener Zugriff eines Images, gegen den spätere Zugriffe synchronisiert sein müssen. */
    private static final class Record {
        final long stage;
        final long access;
        final boolean write;
        final String origin;
        long coveredStages;
        long visibleAccess;

        Record(long stage, long access, boolean write, String origin) {
            this.stage = stage;
            this.access = access;
            this.write = write;
            this.origin = origin;
        }
    }

    /** Wiedergabezustand eines Images. */
    private static final class ImageState {
        Layout layout = Layout.UNDEFINED;
        List<Record> records = new ArrayList<>();
    }

    /**
     * Spielt Pässe und Plan nach und meldet Synchronisationsfehler (RAW/WAR/WAW-Hazards, falsche {@code oldLayout},
     * Layout-Transitionen ohne Abhängigkeit zum vorigen Zugriff, falsches Layout beim Zugriff, {@code WAIT_EVENTS}
     * ohne vorheriges {@code SET_EVENT}).
     *
     * @param passes      Pässe
     * @param finalUsages Endzustände
     * @param plan        zu prüfender Plan (geplant oder handgeschrieben)
     * @return Fehlermeldungen; leer = keine Validierungsfehler
     */
    public static List<String> validate(List<Pass> passes, Map<String, Usage> finalUsages, Plan plan) {
        List<String> errors = new ArrayList<>();
        Map<String, ImageState> images = new HashMap<>();
        Map<Integer, Map<String, List<Record>>> events = new HashMap<>();
        for (int pos = 0; pos <= passes.size(); pos++) {
            for (Command c : plan.commands()) {
                if (c.beforePass() != pos) {
                    continue;
                }
                switch (c.kind()) {
                    case PIPELINE_BARRIER -> {
                        for (ImageBarrier b : c.barriers()) {
                            applyBarrier(images, b, null, "vor Pass " + pos, errors);
                        }
                    }
                    case SET_EVENT -> {
                        Map<String, List<Record>> snapshot = new HashMap<>();
                        for (ImageBarrier b : c.barriers()) {
                            snapshot.put(b.resource(), new ArrayList<>(
                                    images.computeIfAbsent(b.resource(), k -> new ImageState()).records));
                        }
                        events.put(c.event(), snapshot);
                    }
                    case WAIT_EVENTS -> {
                        Map<String, List<Record>> snapshot = events.get(c.event());
                        if (snapshot == null) {
                            errors.add("WAIT_EVENTS " + c.event() + " vor Pass " + pos + " ohne SET_EVENT");
                            continue;
                        }
                        for (ImageBarrier b : c.barriers()) {
                            applyBarrier(images, b, snapshot.get(b.resource()), "vor Pass " + pos, errors);
                        }
                    }
                    default -> throw new IllegalStateException(String.valueOf(c.kind()));
                }
            }
            if (pos < passes.size()) {
                for (Use u : passes.get(pos).uses()) {
                    access(images.computeIfAbsent(u.resource(), k -> new ImageState()), u.resource(), u.usage(),
                            passes.get(pos).name(), errors);
                }
            } else {
                finalUsages.forEach((resource, usage) ->
                        access(images.computeIfAbsent(resource, k -> new ImageState()), resource, usage, "Ende",
                                errors));
            }
        }
        return errors;
    }

    private static void applyBarrier(Map<String, ImageState> images, ImageBarrier b, List<Record> scope,
                                     String where, List<String> errors) {
        ImageState state = images.computeIfAbsent(b.resource(), k -> new ImageState());
        if (b.oldLayout() != Layout.UNDEFINED && b.oldLayout() != state.layout) {
            errors.add(b.resource() + " " + where + ": oldLayout " + b.oldLayout() + ", tatsächlich " + state.layout);
        }
        List<Record> covered = scope == null ? state.records : scope;
        boolean srcAll = (b.srcStage() & STAGE_ALL_COMMANDS) != 0;
        for (Record r : covered) {
            boolean stageOk = srcAll || contains(b.srcStage(), r.stage);
            boolean accessOk = !r.write || contains(b.srcAccess(), r.access) || r.access == 0;
            if (stageOk && accessOk) {
                r.coveredStages |= b.dstStage();
                r.visibleAccess |= b.dstAccess();
            } else if (b.transition()) {
                errors.add(b.resource() + " " + where + ": Layout-Transition " + b.oldLayout() + " -> "
                        + b.newLayout() + " ohne Abhängigkeit zu " + r.origin);
            }
        }
        if (b.transition()) {
            state.records = new ArrayList<>();
            Record t = new Record(b.dstStage(), 0L, true, "Transition " + where);
            t.coveredStages = b.dstStage();
            t.visibleAccess = b.dstAccess();
            state.records.add(t);
            state.layout = b.newLayout();
        }
    }

    private static void access(ImageState state, String resource, Usage usage, String pass, List<String> errors) {
        if (state.layout != usage.layout()) {
            errors.add(resource + " in " + pass + ": Layout " + state.layout + ", benötigt " + usage.layout());
        }
        for (Record r : state.records) {
            boolean hazard;
            if (r.write) {
                hazard = !stageCovered(r.coveredStages, usage.stage())
                        || !contains(r.visibleAccess, usage.access());
            } else {
                hazard = usage.writes() && !stageCovered(r.coveredStages, usage.stage());
            }
            if (hazard) {
                errors.add(resource + " in " + pass + ": " + (r.write ? (usage.writes() ? "WAW" : "RAW") : "WAR")
                        + "-Hazard gegen " + r.origin);
            }
        }
        if (usage.writes()) {
            state.records = new ArrayList<>();
        }
        Record rec = new Record(usage.stage(), usage.access(), usage.writes(), pass);
        state.records.add(rec);
    }
}

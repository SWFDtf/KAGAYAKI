package de.swfdtf.tools;

import de.swfdtf.graphics.BarrierPlanner;
import de.swfdtf.graphics.BarrierPlanner.Command;
import de.swfdtf.graphics.BarrierPlanner.ImageBarrier;
import de.swfdtf.graphics.BarrierPlanner.Kind;
import de.swfdtf.graphics.BarrierPlanner.Layout;
import de.swfdtf.graphics.BarrierPlanner.Pass;
import de.swfdtf.graphics.BarrierPlanner.Plan;
import de.swfdtf.graphics.BarrierPlanner.Use;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Barrier- und Hazard-Visualisierung für Render-Graph-Frames ({@code #4757}).
 *
 * <p>Stellt alle {@link BarrierPlanner}-Barrieren eines Frames als chronologische Zeitleiste samt
 * Pipeline-Stage-Masks und Layout-Transitionen dar und markiert überflüssige (doppelte, ohne zwischenliegende
 * Ressourcennutzung oder reine No-Op-Barrieren) sowie zu breit gesetzte Barrieren
 * ({@link BarrierPlanner#STAGE_ALL_COMMANDS}).</p>
 */
public final class SyncHazardTimeline {

    /** Kategorie einer Barrieren-Diagnose. */
    public enum DiagnosticKind {
        /** Doppelte oder durch eine unmittelbar vorherige Barriere bereits abgedeckte Barriere. */
        REDUNDANT_DUPLICATE,
        /** Barriere ohne Layoutwechsel und ohne relevante Stage-/Access-Masken. */
        NO_OP_BARRIER,
        /** Zu breite Pipeline-Stage-Maske (z. B. {@code ALL_COMMANDS}). */
        OVERLY_BROAD_STAGE
    }

    /**
     * Diagnose an einer einzelnen Barriere in der Zeitleiste.
     *
     * @param kind         Art des Befunds
     * @param commandIndex Index des auslösenden {@link Command} im Plan
     * @param beforePass   Pass-Index, vor dem die Barriere steht
     * @param resource     betroffene Ressource
     * @param message      verständliche Diagnosemeldung
     */
    public record Diagnostic(
            DiagnosticKind kind,
            int commandIndex,
            int beforePass,
            String resource,
            String message
    ) {
        /** Prüft Pflichtfelder. */
        public Diagnostic {
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(resource, "resource");
            Objects.requireNonNull(message, "message");
        }
    }

    /**
     * Einzelner Zeitleisten-Eintrag einer Image-Barriere im Frame.
     *
     * @param commandIndex Index des {@link Command} im Plan
     * @param beforePass   Pass-Index
     * @param passName     Name des Zielpasses (oder {@code "<frame-end>"})
     * @param kind         Barrieren-Befehlsart
     * @param barrier      zugrunde liegende {@link ImageBarrier}
     * @param diagnostics  an dieser Barriere erkannte Diagnosen
     */
    public record TimelineEntry(
            int commandIndex,
            int beforePass,
            String passName,
            Kind kind,
            ImageBarrier barrier,
            List<Diagnostic> diagnostics
    ) {
        /** Prüft Felder und kopiert die Diagnoseliste defensiv. */
        public TimelineEntry {
            Objects.requireNonNull(passName, "passName");
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(barrier, "barrier");
            diagnostics = List.copyOf(Objects.requireNonNull(diagnostics, "diagnostics"));
        }

        /**
         * Meldet, ob diese Barriere als überflüssig markiert wurde.
         *
         * @return {@code true} bei doppelter oder wirkungsloser Barriere
         */
        public boolean isRedundant() {
            for (Diagnostic d : diagnostics) {
                if (d.kind() == DiagnosticKind.REDUNDANT_DUPLICATE || d.kind() == DiagnosticKind.NO_OP_BARRIER) {
                    return true;
                }
            }
            return false;
        }

        /**
         * Meldet, ob diese Barriere eine zu breite Stage-Maske verwendet.
         *
         * @return {@code true} bei {@link DiagnosticKind#OVERLY_BROAD_STAGE}
         */
        public boolean isOverlyBroad() {
            for (Diagnostic d : diagnostics) {
                if (d.kind() == DiagnosticKind.OVERLY_BROAD_STAGE) {
                    return true;
                }
            }
            return false;
        }
    }

    private record ResourceSyncState(
            int lastPassAccessed,
            int lastBarrierCommand,
            long coveredSrcStage,
            long coveredSrcAccess,
            long coveredDstStage,
            long coveredDstAccess,
            Layout currentLayout,
            boolean hadBarrierSinceLastUse
    ) {
    }

    private final List<String> passNames;
    private final List<TimelineEntry> entries;
    private final List<Diagnostic> diagnostics;

    private SyncHazardTimeline(
            List<String> passNames,
            List<TimelineEntry> entries,
            List<Diagnostic> diagnostics
    ) {
        this.passNames = List.copyOf(passNames);
        this.entries = List.copyOf(entries);
        this.diagnostics = List.copyOf(diagnostics);
    }

    /**
     * Analysiert einen {@link BarrierPlanner.Plan} über die zugehörigen Render-Pässe und erzeugt eine
     * Zeitleiste inklusive Redundanz- und Stage-Breiten-Diagnosen.
     *
     * @param passes Render-Pässe in Ausführungsreihenfolge
     * @param plan   geplanter (oder manuell erweiterter) Barrieren-Plan
     * @return analysierte Zeitleiste
     */
    public static SyncHazardTimeline analyze(List<Pass> passes, Plan plan) {
        Objects.requireNonNull(passes, "passes");
        Objects.requireNonNull(plan, "plan");

        List<String> names = new ArrayList<>(passes.size());
        for (Pass p : passes) {
            names.add(p.name());
        }

        // Befehle nach beforePass gruppieren (Reihenfolge im Plan beibehalten).
        Map<Integer, List<Integer>> commandsByPass = new HashMap<>();
        List<Command> commands = plan.commands();
        for (int ci = 0; ci < commands.size(); ci++) {
            int bp = commands.get(ci).beforePass();
            commandsByPass.computeIfAbsent(bp, k -> new ArrayList<>()).add(ci);
        }

        Map<String, ResourceSyncState> stateByResource = new HashMap<>();
        List<TimelineEntry> timeline = new ArrayList<>();
        List<Diagnostic> allDiagnostics = new ArrayList<>();

        for (int passIdx = 0; passIdx <= passes.size(); passIdx++) {
            String passName = passIdx < passes.size() ? passes.get(passIdx).name() : "<frame-end>";
            List<Integer> cmdIndices = commandsByPass.getOrDefault(passIdx, List.of());

            for (int ci : cmdIndices) {
                Command cmd = commands.get(ci);
                // WAIT_EVENTS ist lediglich die Empfangshälfte eines SET_EVENT, keine neue Barriere.
                boolean isWaitHalf = cmd.kind() == Kind.WAIT_EVENTS;

                for (ImageBarrier barrier : cmd.barriers()) {
                    List<Diagnostic> entryDiags = new ArrayList<>();
                    ResourceSyncState prev = stateByResource.get(barrier.resource());

                    if (!isWaitHalf) {
                        boolean noOp = !barrier.transition()
                                && barrier.srcStage() == 0L
                                && barrier.dstStage() == 0L
                                && barrier.srcAccess() == 0L
                                && barrier.dstAccess() == 0L;
                        if (noOp) {
                            Diagnostic d = new Diagnostic(
                                    DiagnosticKind.NO_OP_BARRIER,
                                    ci,
                                    passIdx,
                                    barrier.resource(),
                                    "Wirkungslose Barriere ohne Stage-/Access-Masken oder Layoutwechsel für "
                                            + barrier.resource());
                            entryDiags.add(d);
                            allDiagnostics.add(d);
                        } else if (prev != null && prev.hadBarrierSinceLastUse()
                                && !barrier.transition()
                                && (barrier.srcStage() & ~prev.coveredSrcStage()) == 0L
                                && (barrier.srcAccess() & ~prev.coveredSrcAccess()) == 0L
                                && (barrier.dstStage() & ~prev.coveredDstStage()) == 0L
                                && (barrier.dstAccess() & ~prev.coveredDstAccess()) == 0L) {
                            Diagnostic d = new Diagnostic(
                                    DiagnosticKind.REDUNDANT_DUPLICATE,
                                    ci,
                                    passIdx,
                                    barrier.resource(),
                                    "Überflüssige doppelte Barriere für " + barrier.resource()
                                            + " vor Pass '" + passName + "' (bereits durch Befehl #"
                                            + prev.lastBarrierCommand() + " abgedeckt)");
                            entryDiags.add(d);
                            allDiagnostics.add(d);
                        } else if (prev != null && prev.hadBarrierSinceLastUse()
                                && barrier.oldLayout() == prev.currentLayout()
                                && barrier.newLayout() == prev.currentLayout()
                                && barrier.srcStage() == prev.coveredSrcStage()
                                && barrier.dstStage() == prev.coveredDstStage()) {
                            Diagnostic d = new Diagnostic(
                                    DiagnosticKind.REDUNDANT_DUPLICATE,
                                    ci,
                                    passIdx,
                                    barrier.resource(),
                                    "Doppelte Barriere ohne zwischenliegende Nutzung für " + barrier.resource()
                                            + " vor Pass '" + passName + "'");
                            entryDiags.add(d);
                            allDiagnostics.add(d);
                        }

                        if ((barrier.srcStage() & BarrierPlanner.STAGE_ALL_COMMANDS) != 0L
                                || (barrier.dstStage() & BarrierPlanner.STAGE_ALL_COMMANDS) != 0L) {
                            Diagnostic d = new Diagnostic(
                                    DiagnosticKind.OVERLY_BROAD_STAGE,
                                    ci,
                                    passIdx,
                                    barrier.resource(),
                                    "Zu breite Pipeline-Stage STAGE_ALL_COMMANDS bei Barriere für "
                                            + barrier.resource() + " vor Pass '" + passName + "'");
                            entryDiags.add(d);
                            allDiagnostics.add(d);
                        }

                        long nextSrcStage = prev != null && prev.hadBarrierSinceLastUse()
                                ? prev.coveredSrcStage() | barrier.srcStage() : barrier.srcStage();
                        long nextSrcAccess = prev != null && prev.hadBarrierSinceLastUse()
                                ? prev.coveredSrcAccess() | barrier.srcAccess() : barrier.srcAccess();
                        long nextDstStage = prev != null && prev.hadBarrierSinceLastUse()
                                ? prev.coveredDstStage() | barrier.dstStage() : barrier.dstStage();
                        long nextDstAccess = prev != null && prev.hadBarrierSinceLastUse()
                                ? prev.coveredDstAccess() | barrier.dstAccess() : barrier.dstAccess();
                        stateByResource.put(barrier.resource(), new ResourceSyncState(
                                prev == null ? -1 : prev.lastPassAccessed(),
                                ci,
                                nextSrcStage,
                                nextSrcAccess,
                                nextDstStage,
                                nextDstAccess,
                                barrier.newLayout(),
                                true));
                    }

                    timeline.add(new TimelineEntry(ci, passIdx, passName, cmd.kind(), barrier, entryDiags));
                }
            }

            if (passIdx < passes.size()) {
                for (Use use : passes.get(passIdx).uses()) {
                    ResourceSyncState prev = stateByResource.get(use.resource());
                    Layout layout = prev != null ? prev.currentLayout() : use.usage().layout();
                    stateByResource.put(use.resource(), new ResourceSyncState(
                            passIdx,
                            prev == null ? -1 : prev.lastBarrierCommand(),
                            0L, 0L, 0L, 0L,
                            layout,
                            false));
                }
            }
        }

        return new SyncHazardTimeline(names, timeline, allDiagnostics);
    }

    /**
     * Liefert die Namen aller analysierten Render-Pässe.
     *
     * @return Pass-Namen
     */
    public List<String> passNames() {
        return passNames;
    }

    /**
     * Liefert alle Zeitleisten-Einträge in Frame-Reihenfolge.
     *
     * @return unveränderliche Zeitleistenliste
     */
    public List<TimelineEntry> entries() {
        return entries;
    }

    /**
     * Liefert alle erkannten Barrieren-Diagnosen.
     *
     * @return unveränderliche Diagnoseliste
     */
    public List<Diagnostic> diagnostics() {
        return diagnostics;
    }

    /**
     * Liefert die Anzahl der als überflüssig erkannten Barrieren.
     *
     * @return Anzahl überflüssiger Barrieren
     */
    public int redundantCount() {
        int count = 0;
        for (Diagnostic d : diagnostics) {
            if (d.kind() == DiagnosticKind.REDUNDANT_DUPLICATE || d.kind() == DiagnosticKind.NO_OP_BARRIER) {
                count++;
            }
        }
        return count;
    }

    /**
     * Liefert die Anzahl der Barrieren mit zu breiter Stage-Maske.
     *
     * @return Anzahl zu breiter Barrieren
     */
    public int overlyBroadCount() {
        int count = 0;
        for (Diagnostic d : diagnostics) {
            if (d.kind() == DiagnosticKind.OVERLY_BROAD_STAGE) {
                count++;
            }
        }
        return count;
    }

    /**
     * Formatiert die Barrieren-Zeitleiste als lesbaren Studio-Text mit Stage-Masks und Warnmarkierungen.
     *
     * @return formatierte Zeitleiste
     */
    public String toTimelineText() {
        StringBuilder sb = new StringBuilder(512);
        sb.append("SyncHazardTimeline (").append(passNames.size()).append(" Pässe, ")
                .append(entries.size()).append(" Einträge, ")
                .append(redundantCount()).append(" überflüssig, ")
                .append(overlyBroadCount()).append(" zu breit)\n");
        for (TimelineEntry e : entries) {
            ImageBarrier b = e.barrier();
            sb.append("  [Pass ").append(e.beforePass()).append(':').append(e.passName())
                    .append("] ").append(e.kind()).append(' ').append(b.resource())
                    .append(" src=").append(formatStage(b.srcStage()))
                    .append(" -> dst=").append(formatStage(b.dstStage()))
                    .append(" (").append(b.oldLayout()).append(" -> ").append(b.newLayout()).append(')');
            if (e.isRedundant()) {
                sb.append(" [REDUNDANT]");
            }
            if (e.isOverlyBroad()) {
                sb.append(" [BROAD]");
            }
            sb.append('\n');
        }
        return sb.toString();
    }

    /**
     * Formatiert eine 64-Bit-Stage-Maske lesbar für die Studio-Anzeige.
     *
     * @param stageMask {@code VkPipelineStageFlags2}
     * @return lesbare Stage-Bezeichnung
     */
    public static String formatStage(long stageMask) {
        if (stageMask == 0L) {
            return "NONE";
        }
        List<String> parts = new ArrayList<>();
        if ((stageMask & BarrierPlanner.STAGE_ALL_COMMANDS) != 0L) {
            parts.add("ALL_COMMANDS");
        }
        if ((stageMask & BarrierPlanner.STAGE_FRAGMENT_SHADER) != 0L) {
            parts.add("FRAGMENT");
        }
        if ((stageMask & BarrierPlanner.STAGE_FRAGMENT_TESTS) != 0L) {
            parts.add("DEPTH_TESTS");
        }
        if ((stageMask & BarrierPlanner.STAGE_COLOR_OUTPUT) != 0L) {
            parts.add("COLOR_OUT");
        }
        if ((stageMask & BarrierPlanner.STAGE_COMPUTE_SHADER) != 0L) {
            parts.add("COMPUTE");
        }
        if ((stageMask & BarrierPlanner.STAGE_TRANSFER) != 0L) {
            parts.add("TRANSFER");
        }
        return parts.isEmpty() ? "0x" + Long.toHexString(stageMask) : String.join("|", parts);
    }
}

package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Render-Graph-Ressourcen-Lebenszeit-Visualisierung ({@code #4659}).
 *
 * <p>Extrahiert aus einem kompilierten {@link FrameGraph2D.Compiled} oder {@link FrameGraph3D.Compiled} die
 * Lebensdauer aller aktiven transienten Ressourcen (erster bis letzter nutzender Pass), gruppiert sie nach
 * physischer Textur (Aliasing-Gruppen), ermittelt sämtliche Aliasing-Paare samt ihrer Byte-Einsparung und
 * exportiert die Daten als Studio-taugliches Gantt-Diagramm (Text und JSON).</p>
 */
public final class ResourceLifetimeView {

    /**
     * Lebensdauer-Balken einer einzelnen transienten Ressource im Gantt-Diagramm.
     *
     * @param name          virtueller Ressourcenname
     * @param physicalIndex zugewiesener physischer Texturindex
     * @param firstPass     Index des ersten Passes in der Ausführungsreihenfolge (inklusiv)
     * @param lastPass      Index des letzten Passes in der Ausführungsreihenfolge (inklusiv)
     * @param width         Breite in Pixeln
     * @param height        Höhe in Pixeln
     * @param format        ausgehandeltes Texturformat
     * @param bytes         Speicherbedarf der virtuellen Ressource in Byte
     */
    public record ResourceSpan(
            String name,
            int physicalIndex,
            int firstPass,
            int lastPass,
            int width,
            int height,
            GpuTextureFormat format,
            long bytes
    ) {
        /** Prüft die Eingaben auf Gültigkeit. */
        public ResourceSpan {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(format, "format");
            if (physicalIndex < 0) {
                throw new IllegalArgumentException("physicalIndex muss >= 0 sein: " + physicalIndex);
            }
            if (firstPass < 0 || lastPass < firstPass) {
                throw new IllegalArgumentException("ungültige Lebensdauer: [" + firstPass + ", " + lastPass + "]");
            }
            if (width <= 0 || height <= 0 || bytes <= 0L) {
                throw new IllegalArgumentException("Abmessungen und Bytes müssen > 0 sein");
            }
        }
    }

    /**
     * Paar zweier transienter Ressourcen, die sich eine physische Textur teilen.
     *
     * @param firstResource  frühere Ressource in Pass-Reihenfolge
     * @param secondResource spätere Ressource in Pass-Reihenfolge
     * @param physicalIndex  gemeinsamer physischer Texturindex
     * @param savedBytes     durch dieses Aliasing-Paar eingesparte Bytes (Größe der geteilten Textur)
     */
    public record AliasingPair(
            String firstResource,
            String secondResource,
            int physicalIndex,
            long savedBytes
    ) {
        /** Prüft die Eingaben auf Gültigkeit. */
        public AliasingPair {
            Objects.requireNonNull(firstResource, "firstResource");
            Objects.requireNonNull(secondResource, "secondResource");
            if (physicalIndex < 0 || savedBytes <= 0L) {
                throw new IllegalArgumentException("ungültiges Aliasing-Paar");
            }
        }
    }

    /**
     * Physische Textur-Bahn (Lane) im Gantt-Diagramm mit allen darauf aliasierten Ressourcen.
     *
     * @param physicalIndex physischer Texturindex
     * @param width         Breite in Pixeln
     * @param height        Höhe in Pixeln
     * @param format        Texturformat
     * @param physicalBytes tatsächlicher Speicherbedarf der physischen Textur in Byte
     * @param savedBytes    eingesparte Bytes dieser Gruppe ({@code sum(virtuell) - physicalBytes})
     * @param resources     zeitlich sortierte Ressourcen dieser Gruppe
     */
    public record AliasingGroup(
            int physicalIndex,
            int width,
            int height,
            GpuTextureFormat format,
            long physicalBytes,
            long savedBytes,
            List<ResourceSpan> resources
    ) {
        /** Prüft die Eingaben und kopiert die Ressourcenliste defensiv. */
        public AliasingGroup {
            Objects.requireNonNull(format, "format");
            resources = List.copyOf(Objects.requireNonNull(resources, "resources"));
            if (physicalIndex < 0 || physicalBytes <= 0L || savedBytes < 0L) {
                throw new IllegalArgumentException("ungültige Aliasing-Gruppe");
            }
        }

        /**
         * Meldet, ob mindestens zwei virtuelle Ressourcen diese physische Textur teilen.
         *
         * @return {@code true} bei aktivem Aliasing
         */
        public boolean isAliased() {
            return resources.size() > 1;
        }
    }

    private final List<String> passOrder;
    private final List<ResourceSpan> spans;
    private final List<AliasingGroup> groups;
    private final List<AliasingPair> aliasingPairs;
    private final long totalBytesWithoutAliasing;
    private final long totalBytesWithAliasing;

    private ResourceLifetimeView(
            List<String> passOrder,
            List<ResourceSpan> spans,
            List<AliasingGroup> groups,
            List<AliasingPair> aliasingPairs,
            long totalBytesWithoutAliasing,
            long totalBytesWithAliasing
    ) {
        this.passOrder = List.copyOf(passOrder);
        this.spans = List.copyOf(spans);
        this.groups = List.copyOf(groups);
        this.aliasingPairs = List.copyOf(aliasingPairs);
        this.totalBytesWithoutAliasing = totalBytesWithoutAliasing;
        this.totalBytesWithAliasing = totalBytesWithAliasing;
    }

    /**
     * Erstellt die Lebensdauer-Ansicht aus einem kompilierten 3D-Render-Graphen.
     *
     * @param compiled kompilierter 3D-Plan
     * @return Lebensdauer-Ansicht mit Aliasing-Gruppen und Gantt-Export
     */
    public static ResourceLifetimeView from(FrameGraph3D.Compiled compiled) {
        Objects.requireNonNull(compiled, "compiled");
        return from(compiled.plan());
    }

    /**
     * Erstellt die Lebensdauer-Ansicht aus einem kompilierten 2D-Render-Graphen.
     *
     * @param compiled kompilierter 2D-Plan
     * @return Lebensdauer-Ansicht mit Aliasing-Gruppen und Gantt-Export
     */
    public static ResourceLifetimeView from(FrameGraph2D.Compiled compiled) {
        Objects.requireNonNull(compiled, "compiled");
        List<String> passes = compiled.passOrder();
        List<FrameGraph2D.PhysicalTexture> physicals = compiled.physicalTextures();
        Map<Integer, List<ResourceSpan>> byPhysical = new LinkedHashMap<>();
        for (FrameGraph2D.PhysicalTexture tex : physicals) {
            byPhysical.put(tex.index(), new ArrayList<>());
        }

        List<ResourceSpan> allSpans = new ArrayList<>();
        long virtualSum = 0L;
        for (FrameGraph2D.ResourceHandle handle : compiled.activeTransientHandles()) {
            int phys = compiled.physicalIndex(handle);
            GpuTextureFormat format = compiled.format(handle);
            int[] life = compiled.lifetime(handle);
            if (phys < 0 || format == null || life[0] < 0) {
                continue;
            }
            int width = compiled.resourceWidth(handle);
            int height = compiled.resourceHeight(handle);
            long bytes = (long) width * height * format.bytesPerPixel();
            ResourceSpan span = new ResourceSpan(
                    handle.name(), phys, life[0], life[1], width, height, format, bytes);
            allSpans.add(span);
            byPhysical.computeIfAbsent(phys, k -> new ArrayList<>()).add(span);
            virtualSum += bytes;
        }

        Comparator<ResourceSpan> byStart = Comparator.comparingInt(ResourceSpan::firstPass)
                .thenComparingInt(ResourceSpan::lastPass)
                .thenComparing(ResourceSpan::name);
        allSpans.sort(byStart);

        List<AliasingGroup> groupList = new ArrayList<>();
        List<AliasingPair> pairList = new ArrayList<>();
        long physicalSum = 0L;
        for (FrameGraph2D.PhysicalTexture tex : physicals) {
            List<ResourceSpan> members = byPhysical.getOrDefault(tex.index(), List.of());
            if (members.isEmpty()) {
                continue;
            }
            List<ResourceSpan> sorted = new ArrayList<>(members);
            sorted.sort(byStart);
            long groupVirtual = 0L;
            for (ResourceSpan s : sorted) {
                groupVirtual += s.bytes();
            }
            long physBytes = tex.bytes();
            long groupSaved = Math.max(0L, groupVirtual - physBytes);
            groupList.add(new AliasingGroup(
                    tex.index(), tex.width(), tex.height(), tex.format(), physBytes, groupSaved, sorted));
            physicalSum += physBytes;

            for (int i = 0; i < sorted.size(); i++) {
                for (int j = i + 1; j < sorted.size(); j++) {
                    ResourceSpan first = sorted.get(i);
                    ResourceSpan second = sorted.get(j);
                    long pairSaved = Math.min(first.bytes(), second.bytes());
                    pairList.add(new AliasingPair(first.name(), second.name(), tex.index(), pairSaved));
                }
            }
        }

        return new ResourceLifetimeView(passes, allSpans, groupList, pairList, virtualSum, physicalSum);
    }

    /**
     * Liefert die Ausführungsreihenfolge der Pässe (Zeitachse des Gantt-Diagramms).
     *
     * @return unveränderliche Pass-Namen
     */
    public List<String> passOrder() {
        return passOrder;
    }

    /**
     * Liefert alle aktiven transienten Ressourcen-Lebensdauern.
     *
     * @return unveränderliche Liste der Spannen
     */
    public List<ResourceSpan> spans() {
        return spans;
    }

    /**
     * Liefert alle physischen Aliasing-Gruppen (Lanes des Gantt-Diagramms).
     *
     * @return unveränderliche Gruppenliste
     */
    public List<AliasingGroup> groups() {
        return groups;
    }

    /**
     * Liefert alle Aliasing-Paare über alle physischen Texturen hinweg.
     *
     * @return unveränderliche Liste aller Aliasing-Paare
     */
    public List<AliasingPair> aliasingPairs() {
        return aliasingPairs;
    }

    /**
     * Liefert den gesamten Speicherbedarf ohne Aliasing.
     *
     * @return Bytes ohne Aliasing
     */
    public long totalBytesWithoutAliasing() {
        return totalBytesWithoutAliasing;
    }

    /**
     * Liefert den gesamten physischen Speicherbedarf mit Aliasing.
     *
     * @return Bytes mit Aliasing
     */
    public long totalBytesWithAliasing() {
        return totalBytesWithAliasing;
    }

    /**
     * Liefert die gesamte Byte-Einsparung durch transientes Aliasing.
     *
     * @return eingesparte Bytes
     */
    public long totalSavedBytes() {
        return Math.max(0L, totalBytesWithoutAliasing - totalBytesWithAliasing);
    }

    /**
     * Exportiert das Gantt-Diagramm als lesbare Textdarstellung für Studio-Logs und Diagnose.
     *
     * @return formatiertes Gantt-Diagramm mit Aliasing-Gruppen und Byte-Einsparung
     */
    public String toGanttText() {
        StringBuilder sb = new StringBuilder(256);
        sb.append("Passes (").append(passOrder.size()).append("): ");
        for (int i = 0; i < passOrder.size(); i++) {
            if (i > 0) {
                sb.append(" | ");
            }
            sb.append(i).append(':').append(passOrder.get(i));
        }
        sb.append('\n');

        for (AliasingGroup group : groups) {
            sb.append("T").append(group.physicalIndex())
                    .append(" [").append(group.width()).append('x').append(group.height())
                    .append(' ').append(group.format()).append(", ").append(group.physicalBytes())
                    .append(" B, gespart ").append(group.savedBytes()).append(" B]:\n");
            for (ResourceSpan span : group.resources()) {
                sb.append("  ").append(span.name()).append(" [");
                for (int p = 0; p < passOrder.size(); p++) {
                    sb.append(p >= span.firstPass() && p <= span.lastPass() ? '#' : '.');
                }
                sb.append("] (").append(span.firstPass()).append("..").append(span.lastPass())
                        .append(", ").append(span.bytes()).append(" B)\n");
            }
        }

        sb.append("Aliasing-Paare (").append(aliasingPairs.size()).append("):\n");
        for (AliasingPair pair : aliasingPairs) {
            sb.append("  ").append(pair.firstResource()).append(" <-> ").append(pair.secondResource())
                    .append(" @ T").append(pair.physicalIndex())
                    .append(" (gespart ").append(pair.savedBytes()).append(" B)\n");
        }
        sb.append("Gesamt: ohne=").append(totalBytesWithoutAliasing)
                .append(" B, mit=").append(totalBytesWithAliasing)
                .append(" B, gespart=").append(totalSavedBytes()).append(" B\n");
        return sb.toString();
    }

    /**
     * Exportiert das Gantt-Diagramm als kanonisches JSON-Dokument für das Studio.
     *
     * @return JSON-Zeichenkette
     */
    public String toGanttJson() {
        StringBuilder sb = new StringBuilder(512);
        sb.append("{\n");
        sb.append("  \"passes\": [");
        for (int i = 0; i < passOrder.size(); i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append('"').append(escapeJson(passOrder.get(i))).append('"');
        }
        sb.append("],\n");
        sb.append("  \"totalBytesWithoutAliasing\": ").append(totalBytesWithoutAliasing).append(",\n");
        sb.append("  \"totalBytesWithAliasing\": ").append(totalBytesWithAliasing).append(",\n");
        sb.append("  \"totalSavedBytes\": ").append(totalSavedBytes()).append(",\n");

        sb.append("  \"groups\": [");
        for (int i = 0; i < groups.size(); i++) {
            AliasingGroup g = groups.get(i);
            sb.append(i == 0 ? "\n" : ",\n");
            sb.append("    {\"physicalIndex\": ").append(g.physicalIndex())
                    .append(", \"width\": ").append(g.width())
                    .append(", \"height\": ").append(g.height())
                    .append(", \"format\": \"").append(g.format())
                    .append("\", \"physicalBytes\": ").append(g.physicalBytes())
                    .append(", \"savedBytes\": ").append(g.savedBytes())
                    .append(", \"resources\": [");
            for (int j = 0; j < g.resources().size(); j++) {
                ResourceSpan s = g.resources().get(j);
                if (j > 0) {
                    sb.append(", ");
                }
                sb.append("{\"name\": \"").append(escapeJson(s.name()))
                        .append("\", \"firstPass\": ").append(s.firstPass())
                        .append(", \"lastPass\": ").append(s.lastPass())
                        .append(", \"bytes\": ").append(s.bytes()).append('}');
            }
            sb.append("]}");
        }
        sb.append(groups.isEmpty() ? "],\n" : "\n  ],\n");

        sb.append("  \"aliasingPairs\": [");
        for (int i = 0; i < aliasingPairs.size(); i++) {
            AliasingPair p = aliasingPairs.get(i);
            sb.append(i == 0 ? "\n" : ",\n");
            sb.append("    {\"first\": \"").append(escapeJson(p.firstResource()))
                    .append("\", \"second\": \"").append(escapeJson(p.secondResource()))
                    .append("\", \"physicalIndex\": ").append(p.physicalIndex())
                    .append(", \"savedBytes\": ").append(p.savedBytes()).append('}');
        }
        sb.append(aliasingPairs.isEmpty() ? "]\n" : "\n  ]\n");
        sb.append("}\n");
        return sb.toString();
    }

    private static String escapeJson(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}

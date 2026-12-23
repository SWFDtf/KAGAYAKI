package de.swfdtf.ui;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import de.swfdtf.parser.ScriptDebugger;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * Benannte Arbeitskontexte ({@code #1291}): Editor-Tabs je Split-Gruppe, Breakpoints, Watch-Ausdrücke und
 * Timeline-Zoom.
 */
public final class WorkspaceSessionManager {

    /**
     * Gespeicherter Reiter.
     *
     * @param path   Datei
     * @param cursor Cursor-Offset
     * @param pinned angeheftet
     * @param active im Vordergrund seiner Gruppe
     */
    public record TabState(String path, int cursor, boolean pinned, boolean active) {
    }

    /**
     * Gespeicherter Breakpoint.
     *
     * @param label     Label
     * @param index     Statement-Index
     * @param predicate Bedingung oder {@code null}
     * @param operator  Trefferfilter-Operator oder {@code null}
     * @param operand   Trefferfilter-Operand
     */
    public record BreakpointState(String label, int index, String predicate, String operator, int operand) {
    }

    /**
     * Kompletter Kontext.
     *
     * @param groups       Reiter je Split-Gruppe
     * @param activeGroup  Index der aktiven Gruppe
     * @param breakpoints  Breakpoints
     * @param watches      Watch-Ausdrücke
     * @param timelineZoom Zoomfaktor
     */
    public record Session(List<List<TabState>> groups, int activeGroup, List<BreakpointState> breakpoints,
                          List<String> watches, double timelineZoom) {
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Map<String, Session> sessions = new LinkedHashMap<>();
    private final ScriptDebugger debugger;
    private final Function<String, SplitEditorDocument> loader;
    private final List<String> watches = new ArrayList<>();
    private SplitEditorManager editors = new SplitEditorManager();
    private double timelineZoom = 1.0;

    /**
     * Erzeugt den Verwalter.
     *
     * @param debugger Debugger mit den Breakpoints
     * @param loader   öffnet ein Dokument zum Pfad
     */
    public WorkspaceSessionManager(ScriptDebugger debugger, Function<String, SplitEditorDocument> loader) {
        this.debugger = debugger;
        this.loader = loader;
    }

    /**
     * Liefert die Editorfläche des aktuellen Kontexts; nach {@link #switchTo(String)} ist es eine neue.
     *
     * @return Editorfläche
     */
    public SplitEditorManager editors() {
        return editors;
    }

    /**
     * Liefert die veränderbare Watch-Liste.
     *
     * @return Ausdrücke
     */
    public List<String> watches() {
        return watches;
    }

    /**
     * Liefert den Timeline-Zoom.
     *
     * @return Faktor
     */
    public double timelineZoom() {
        return timelineZoom;
    }

    /**
     * Setzt den Timeline-Zoom.
     *
     * @param zoom Faktor
     */
    public void setTimelineZoom(double zoom) {
        timelineZoom = zoom;
    }

    /**
     * Liefert die Namen der gespeicherten Kontexte.
     *
     * @return Namen
     */
    public Set<String> names() {
        return sessions.keySet();
    }

    /**
     * Speichert den aktuellen Kontext unter einem Namen.
     *
     * @param name Name
     * @return gespeicherter Stand
     */
    public Session save(String name) {
        List<List<TabState>> groups = new ArrayList<>();
        for (String group : editors.groups()) {
            String active = editors.activeTab(group).map(SplitEditorManager.Tab::id).orElse("");
            groups.add(editors.tabs(group).stream().map(t -> new TabState(t.pane().document().path(),
                    t.pane().cursor(), t.pinned(), t.id().equals(active))).toList());
        }
        List<BreakpointState> points = debugger.getBreakpoints().stream().map(b -> {
            ScriptDebugger.HitCondition hit = debugger.getHitCondition(b).orElse(null);
            return new BreakpointState(b.label(), b.statementIndex(), debugger.getPredicate(b).orElse(null),
                    hit == null ? null : hit.operator(), hit == null ? 0 : hit.operand());
        }).toList();
        Session session = new Session(groups, Math.max(0, editors.groups().indexOf(editors.activeGroup())),
                points, List.copyOf(watches), timelineZoom);
        sessions.put(name, session);
        return session;
    }

    /**
     * Ersetzt den aktuellen Kontext durch einen gespeicherten.
     *
     * @param name Name
     * @return {@code false}, falls unbekannt
     */
    public boolean switchTo(String name) {
        Session session = sessions.get(name);
        if (session == null) {
            return false;
        }
        Map<String, SplitEditorDocument> documents = new LinkedHashMap<>();
        SplitEditorManager next = new SplitEditorManager();
        String previousGroup = null;
        List<String> restored = new ArrayList<>();
        for (List<TabState> group : session.groups()) {
            String firstId = null;
            String activeId = null;
            List<String> pinned = new ArrayList<>();
            for (TabState state : group) {
                SplitEditorDocument document = documents.computeIfAbsent(state.path(), loader);
                SplitEditorManager.Tab tab;
                if (firstId == null && previousGroup != null) {
                    // Neue Gruppe: Reiter aus der Vorgängergruppe abspalten, dann befüllen.
                    SplitEditorManager.Tab anchor = next.tabs(previousGroup).get(0);
                    SplitEditorManager.Tab split = next.split(anchor.id(), SplitNode.Orientation.HORIZONTAL);
                    String newGroup = next.groupOf(split.id());
                    tab = next.open(document, false);
                    if (!tab.id().equals(split.id())) {
                        next.close(split.id());
                    }
                    firstId = tab.id();
                    previousGroup = newGroup;
                } else {
                    tab = next.open(document, false);
                    firstId = firstId == null ? tab.id() : firstId;
                }
                tab.pane().setCursor(state.cursor());
                if (state.pinned()) {
                    pinned.add(tab.id());
                }
                if (state.active()) {
                    activeId = tab.id();
                }
            }
            pinned.forEach(id -> next.setPinned(id, true));
            if (activeId != null) {
                next.activate(activeId);
                restored.add(activeId);
                previousGroup = next.groupOf(activeId);
            }
        }
        if (session.activeGroup() < restored.size()) {
            next.activate(restored.get(session.activeGroup()));
        }
        editors = next;
        debugger.clearBreakpoints();
        for (BreakpointState b : session.breakpoints()) {
            if (b.predicate() == null && b.operator() == null) {
                debugger.addBreakpoint(b.label(), b.index());
            } else {
                debugger.addBreakpoint(b.label(), b.index(), b.predicate(), b.operator() == null ? null
                        : new ScriptDebugger.HitCondition(b.operator(), b.operand()));
            }
        }
        watches.clear();
        watches.addAll(session.watches());
        timelineZoom = session.timelineZoom();
        return true;
    }

    /**
     * Schreibt alle Kontexte als JSON.
     *
     * @param file Zieldatei
     * @throws IOException bei Schreibfehlern
     */
    public void write(Path file) throws IOException {
        Files.writeString(file, GSON.toJson(sessions), StandardCharsets.UTF_8);
    }

    /**
     * Liest Kontexte aus JSON hinzu.
     *
     * @param file Quelldatei
     * @throws IOException bei Lesefehlern
     */
    public void read(Path file) throws IOException {
        sessions.putAll(GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8),
                new TypeToken<LinkedHashMap<String, Session>>() { }.getType()));
    }
}

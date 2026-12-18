package de.swfdtf.tools;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.swfdtf.math.Rect2f;
import de.swfdtf.ui.UiNode;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.SortedSet;
import java.util.TreeSet;

/**
 * Interaktiver Studio-Onboarding-Coach ({@code #3045}): ein {@link UiNode}-Overlay, das kontextabhängige
 * Schritt-für-Schritt-Markierungen direkt über Editor, Szene-Canvas und Inspector einblendet und auf <em>echte</em>
 * Nutzeraktionen wartet. Das Studio meldet jede Aktion als {@link StudioEvent}; nur das für den aktuellen
 * {@link Step} erwartete Ereignis schaltet die Lektion weiter – alles andere lässt den Zustand unverändert, sodass
 * der Fortschritt bei gleicher Ereignisfolge deterministisch ist. Abgeschlossene Lektionen und der laufende Schritt
 * werden atomar in einer JSON-Datei gespeichert und beim nächsten Start wieder geladen.
 *
 * <p>Die Markierung ist ein Kind-Widget, das beim {@link #layout(Rect2f)} über den Panel-Bereich gelegt und auf die
 * Overlay-Fläche begrenzt wird; ohne aktive Lektion ist sie unsichtbar. Die Anbindung an das
 * {@code StudioWindowController}-Event-System ist noch nicht verdrahtet: das Studio muss
 * {@link #onStudioEvent(StudioEvent)} und {@link #bindPanel(Panel, Rect2f)} aufrufen.</p>
 */
public final class StudioTutorialOverlay extends UiNode {

    /** Schema-Kennung der Fortschrittsdatei. */
    public static final String PROGRESS_SCHEMA = "kagayaki.tutorial-progress/v1";
    /** Abstand der Markierung zum Panel in Pixeln. */
    public static final float MARKER_OUTSET = 4.0f;

    /** Studio-Bereiche, über denen markiert wird. */
    public enum Panel {
        /** Skript-Editor. */
        EDITOR,
        /** Szene-Canvas. */
        SCENE_CANVAS,
        /** Inspector. */
        INSPECTOR
    }

    /** Ereignisarten, die das Studio meldet. */
    public enum StudioEventType {
        /** Eine Datei wurde im Editor geöffnet. */
        FILE_OPENED,
        /** Text im Editor wurde geändert. */
        TEXT_EDITED,
        /** Ein Knoten im Szene-Canvas wurde ausgewählt. */
        SCENE_NODE_SELECTED,
        /** Ein Knoten wurde verschoben. */
        SCENE_NODE_MOVED,
        /** Ein Inspector-Feld wurde geändert. */
        INSPECTOR_FIELD_EDITED,
        /** Das Projekt wurde im Live-Fenster gestartet. */
        PROJECT_RUN
    }

    /**
     * Ein Studio-Ereignis.
     *
     * @param type   Art
     * @param target betroffenes Element (z. B. Dateiname oder Knoten-ID), leer wenn nicht relevant
     */
    public record StudioEvent(StudioEventType type, String target) {

        /** Normalisiert {@code null} zu leer. */
        public StudioEvent {
            Objects.requireNonNull(type, "type");
            target = target == null ? "" : target;
        }
    }

    /**
     * Ein Lektionsschritt.
     *
     * @param id             Schritt-ID
     * @param panel          Panel, über dem markiert wird
     * @param expected       erwartete Ereignisart
     * @param expectedTarget erwartetes Ziel oder leer für „beliebig“
     * @param hint           Anweisungstext für den Nutzer
     */
    public record Step(String id, Panel panel, StudioEventType expected, String expectedTarget, String hint) {

        /** Prüft Pflichtfelder. */
        public Step {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(panel, "panel");
            Objects.requireNonNull(expected, "expected");
            expectedTarget = expectedTarget == null ? "" : expectedTarget;
            Objects.requireNonNull(hint, "hint");
        }

        /**
         * Prüft, ob ein Ereignis diesen Schritt erfüllt.
         *
         * @param event Ereignis
         * @return {@code true} bei passender Art und passendem Ziel
         */
        public boolean accepts(StudioEvent event) {
            return event.type() == expected && (expectedTarget.isEmpty() || expectedTarget.equals(event.target()));
        }
    }

    /**
     * Eine Lektion.
     *
     * @param id    Lektions-ID
     * @param title Titel
     * @param steps Schritte in Reihenfolge (mindestens einer)
     */
    public record Lesson(String id, String title, List<Step> steps) {

        /** Kopiert die Schritte unveränderlich. */
        public Lesson {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(title, "title");
            steps = List.copyOf(steps);
            if (steps.isEmpty()) {
                throw new IllegalArgumentException("Lektion ohne Schritte: " + id);
            }
        }
    }

    private final Path progressFile;
    private final SortedSet<String> completed = new TreeSet<>();
    private final Map<Panel, Rect2f> panels = new EnumMap<>(Panel.class);
    private final UiNode marker = new UiNode() {
    };
    private Lesson active;
    private int stepIndex;
    private String savedActiveId;
    private int savedStep;

    /**
     * Erzeugt das Overlay und lädt gespeicherten Fortschritt.
     *
     * @param progressFile Fortschrittsdatei (darf noch nicht existieren)
     * @throws IOException bei Lesefehlern oder ungültigem Inhalt
     */
    public StudioTutorialOverlay(Path progressFile) throws IOException {
        this.progressFile = Objects.requireNonNull(progressFile, "progressFile").toAbsolutePath();
        marker.setBorderColorHex("#ffcc00").setBorderThickness(3.0f).setBackgroundColorHex("#ffcc0022")
                .setCornerRadius(6.0f).setVisible(false);
        addChild(marker);
        load();
    }

    /**
     * Setzt den Bildschirmbereich eines Panels (logische Overlay-Koordinaten).
     *
     * @param panel  Panel
     * @param bounds Bereich
     */
    public void bindPanel(Panel panel, Rect2f bounds) {
        panels.put(Objects.requireNonNull(panel, "panel"), Objects.requireNonNull(bounds, "bounds"));
        relayoutMarker();
    }

    /**
     * Startet eine Lektion neu oder setzt sie fort, falls sie bereits läuft; abgeschlossene Lektionen starten von
     * vorn.
     *
     * @param lesson Lektion
     * @throws IOException wenn der Zustand nicht gespeichert werden kann
     */
    public void start(Lesson lesson) throws IOException {
        Objects.requireNonNull(lesson, "lesson");
        if (active == null || !active.id().equals(lesson.id())) {
            active = lesson;
            stepIndex = 0;
        } else {
            active = lesson;
        }
        completed.remove(lesson.id());
        save();
        relayoutMarker();
    }

    /**
     * Setzt eine gespeicherte laufende Lektion fort, falls {@code lesson} die gespeicherte ID und Schrittzahl hat.
     *
     * @param lesson Lektionsdefinition
     * @throws IOException wenn der Zustand nicht gespeichert werden kann
     */
    public void resume(Lesson lesson) throws IOException {
        Objects.requireNonNull(lesson, "lesson");
        if (savedActiveId != null && savedActiveId.equals(lesson.id()) && savedStep < lesson.steps().size()) {
            active = lesson;
            stepIndex = savedStep;
            relayoutMarker();
        } else {
            start(lesson);
        }
    }

    /**
     * Verarbeitet ein Studio-Ereignis. Nur das vom aktuellen Schritt erwartete Ereignis schaltet weiter.
     *
     * @param event Ereignis
     * @return {@code true}, wenn der Fortschritt vorgerückt ist
     * @throws IOException wenn der Zustand nicht gespeichert werden kann
     */
    public boolean onStudioEvent(StudioEvent event) throws IOException {
        Objects.requireNonNull(event, "event");
        if (active == null || !active.steps().get(stepIndex).accepts(event)) {
            return false;
        }
        stepIndex++;
        if (stepIndex >= active.steps().size()) {
            completed.add(active.id());
            active = null;
            stepIndex = 0;
        }
        save();
        relayoutMarker();
        return true;
    }

    /**
     * Gibt an, ob eine Lektion abgeschlossen wurde.
     *
     * @param lessonId Lektions-ID
     * @return {@code true}, wenn abgeschlossen (auch aus früheren Sitzungen)
     */
    public boolean isCompleted(String lessonId) {
        return completed.contains(lessonId);
    }

    /**
     * Liefert die abgeschlossenen Lektionen.
     *
     * @return sortierte, unveränderliche Menge
     */
    public SortedSet<String> completedLessons() {
        return Collections.unmodifiableSortedSet(completed);
    }

    /**
     * Liefert den aktuellen Schritt.
     *
     * @return Schritt oder leer ohne laufende Lektion
     */
    public Optional<Step> currentStep() {
        return active == null ? Optional.empty() : Optional.of(active.steps().get(stepIndex));
    }

    /**
     * Liefert den Index des aktuellen Schritts.
     *
     * @return Index ab 0 (0 ohne laufende Lektion)
     */
    public int stepIndex() {
        return stepIndex;
    }

    /**
     * Liefert den Bereich der Markierung.
     *
     * @return Markierungsrechteck oder leer, wenn keine Lektion läuft oder das Panel nicht gebunden ist
     */
    public Optional<Rect2f> markerBounds() {
        return marker.isVisible() ? Optional.of(marker.getBounds()) : Optional.empty();
    }

    @Override
    public void layout(Rect2f resolvedBounds) {
        super.layout(resolvedBounds);
        relayoutMarker();
    }

    private void relayoutMarker() {
        Rect2f area = getBounds();
        Optional<Step> step = currentStep();
        Rect2f panel = step.map(s -> panels.get(s.panel())).orElse(null);
        if (panel == null || area.width() <= 0.0f || area.height() <= 0.0f) {
            marker.setVisible(false);
            return;
        }
        float left = Math.max(area.x(), panel.x() - MARKER_OUTSET);
        float top = Math.max(area.y(), panel.y() - MARKER_OUTSET);
        float right = Math.min(area.right(), panel.right() + MARKER_OUTSET);
        float bottom = Math.min(area.bottom(), panel.bottom() + MARKER_OUTSET);
        if (right <= left || bottom <= top) {
            marker.setVisible(false);
            return;
        }
        marker.layout(new Rect2f(left, top, right - left, bottom - top));
        marker.setVisible(true);
    }

    private void load() throws IOException {
        if (!Files.exists(progressFile)) {
            return;
        }
        try {
            JsonObject root = JsonParser.parseString(Files.readString(progressFile, StandardCharsets.UTF_8))
                    .getAsJsonObject();
            if (!PROGRESS_SCHEMA.equals(root.get("schema").getAsString())) {
                throw new IOException("Unbekanntes Fortschrittsschema in " + progressFile);
            }
            for (JsonElement e : root.getAsJsonArray("completed")) {
                completed.add(e.getAsString());
            }
            if (root.has("active") && !root.get("active").isJsonNull()) {
                JsonObject a = root.getAsJsonObject("active");
                savedActiveId = a.get("lesson").getAsString();
                savedStep = a.get("step").getAsInt();
            }
        } catch (RuntimeException ex) {
            throw new IOException("Fortschrittsdatei ungültig: " + progressFile, ex);
        }
    }

    private void save() throws IOException {
        JsonObject root = new JsonObject();
        root.addProperty("schema", PROGRESS_SCHEMA);
        JsonArray done = new JsonArray();
        completed.forEach(done::add);
        root.add("completed", done);
        if (active != null) {
            JsonObject a = new JsonObject();
            a.addProperty("lesson", active.id());
            a.addProperty("step", stepIndex);
            root.add("active", a);
        }
        Path parent = progressFile.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Path temp = progressFile.resolveSibling(progressFile.getFileName() + ".tmp");
        Files.writeString(temp, new GsonBuilder().setPrettyPrinting().create().toJson(root) + "\n",
                StandardCharsets.UTF_8);
        try {
            Files.move(temp, progressFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException ex) {
            Files.move(temp, progressFile, StandardCopyOption.REPLACE_EXISTING);
        }
        savedActiveId = active == null ? null : active.id();
        savedStep = stepIndex;
    }

    /**
     * Liefert die Standard-Lektion „Erste Szene“ (Editor → Canvas → Inspector → Start).
     *
     * @return Lektion {@code first_scene}
     */
    public static Lesson firstSceneLesson() {
        List<Step> steps = new ArrayList<>();
        steps.add(new Step("open", Panel.EDITOR, StudioEventType.FILE_OPENED, "main.vjava",
                "Öffne main.vjava im Editor."));
        steps.add(new Step("edit", Panel.EDITOR, StudioEventType.TEXT_EDITED, "",
                "Schreibe eine Dialogzeile."));
        steps.add(new Step("select", Panel.SCENE_CANVAS, StudioEventType.SCENE_NODE_SELECTED, "",
                "Wähle eine Figur im Szene-Canvas."));
        steps.add(new Step("inspect", Panel.INSPECTOR, StudioEventType.INSPECTOR_FIELD_EDITED, "",
                "Ändere im Inspector eine Eigenschaft."));
        steps.add(new Step("run", Panel.SCENE_CANVAS, StudioEventType.PROJECT_RUN, "",
                "Starte das Projekt im Live-Fenster."));
        return new Lesson("first_scene", "Erste Szene", steps);
    }
}

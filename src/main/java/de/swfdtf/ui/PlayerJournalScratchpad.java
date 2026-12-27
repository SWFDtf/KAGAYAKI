package de.swfdtf.ui;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Vec2f;
import de.swfdtf.parser.ScriptSession;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Notizblock und Skizzenblatt im Spiel ({@code #1972}): Text tippen, Karten mit gedrückter Maustaste zeichnen. Der
 * Inhalt steht in {@link ScriptSession#getJournal()} und damit in jedem Spielstand; Zurückrollen ändert ihn nicht.
 */
public final class PlayerJournalScratchpad extends Screen {

    /** Screen-Name. */
    public static final String SCREEN_NAME = "player_journal";

    private final ScriptSession session;
    private final ScreenManager screens;
    private final TextInput notes = new TextInput("", null);
    private final List<List<Vec2f>> strokes = new ArrayList<>();
    private String stored = "";
    private boolean loading;

    /**
     * Erzeugt den Notizblock.
     *
     * @param session Sitzung, deren Spielstände ihn tragen
     * @param screens Screen-Stapel
     */
    public PlayerJournalScratchpad(ScriptSession session, ScreenManager screens) {
        super(SCREEN_NAME, SceneLayer.Z_MODAL, true);
        this.session = Objects.requireNonNull(session, "session");
        this.screens = Objects.requireNonNull(screens, "screens");
        notes.setMultiline(true);
        notes.setMaxLength(8000);
        notes.setPlaceholder("Notizen …");
        notes.setOnChanged(text -> save());
        Fixed root = new Fixed();
        root.setBackgroundColorHex(ThemePalette.CANVAS_BG);
        root.addChildAt(notes, 120.0f, 120.0f, 760.0f, 820.0f);
        root.addChildAt(new Sketch(), 1040.0f, 120.0f, 760.0f, 820.0f);
        root.addChildAt(UiMediaSupport.createActionButton("Skizze leeren", 220.0f, 44.0f, () -> {
            strokes.clear();
            save();
        }), 1040.0f, 960.0f, 220.0f, 44.0f);
        root.addChildAt(UiMediaSupport.createActionButton("Zurück", 220.0f, 44.0f,
                () -> screens.hideScreen(SCREEN_NAME)), 120.0f, 960.0f, 220.0f, 44.0f);
        setRoot(root);
        setVisible(false);
    }

    @Override
    public void onShow() {
        load();
    }

    @Override
    public void update(double dt) {
        // Ein geladener Spielstand bringt seinen eigenen Block mit.
        if (!stored.equals(session.getJournal())) {
            load();
        }
        // Erst hier: showScreen nimmt einem modalen Screen den in onShow gesetzten Fokus wieder.
        if (screens.getFocusedNode() == null) {
            screens.requestFocus(notes);
        }
        super.update(dt);
    }

    /**
     * Textfeld.
     *
     * @return Feld
     */
    public TextInput notes() {
        return notes;
    }

    /**
     * Gezeichnete Striche, Punkte als Anteile der Blattfläche.
     *
     * @return Kopie
     */
    public List<List<Vec2f>> strokes() {
        return strokes.stream().map(List::copyOf).toList();
    }

    private void load() {
        stored = session.getJournal();
        loading = true;
        strokes.clear();
        String text = "";
        try {
            if (!stored.isEmpty()) {
                JsonObject root = JsonParser.parseString(stored).getAsJsonObject();
                text = root.get("notes").getAsString();
                for (JsonElement stroke : root.getAsJsonArray("strokes")) {
                    JsonArray xy = stroke.getAsJsonArray();
                    List<Vec2f> points = new ArrayList<>();
                    for (int i = 0; i + 1 < xy.size(); i += 2) {
                        points.add(new Vec2f(xy.get(i).getAsFloat(), xy.get(i + 1).getAsFloat()));
                    }
                    strokes.add(points);
                }
            }
        } catch (JsonParseException | IllegalStateException | NullPointerException ex) {
            session.getEngineApi().logWarn("Notizblock im Spielstand ist unlesbar: " + ex.getMessage());
        }
        notes.setText(text);
        loading = false;
    }

    private void save() {
        if (loading) {
            return;
        }
        JsonObject root = new JsonObject();
        root.addProperty("notes", notes.getText());
        JsonArray all = new JsonArray();
        for (List<Vec2f> stroke : strokes) {
            JsonArray xy = new JsonArray();
            stroke.forEach(p -> {
                xy.add(p.x());
                xy.add(p.y());
            });
            all.add(xy);
        }
        root.add("strokes", all);
        stored = root.toString();
        session.setJournal(stored);
    }

    private final class Sketch extends UiNode {
        private List<Vec2f> current;

        @Override
        protected boolean onMouseDown(float lx, float ly, int button) {
            if (button != 0) {
                return false;
            }
            current = new ArrayList<>();
            strokes.add(current);
            add(lx, ly);
            return true;
        }

        @Override
        protected void onMouseMoved(float lx, float ly, boolean inside) {
            if (current != null && inside) {
                add(lx, ly);
            }
        }

        @Override
        protected boolean onMouseUp(float lx, float ly, int button) {
            current = null;
            save();
            return true;
        }

        private void add(float lx, float ly) {
            Rect2f b = getBounds();
            Vec2f point = new Vec2f((lx - b.x()) / b.width(), (ly - b.y()) / b.height());
            if (current.isEmpty() || !current.get(current.size() - 1).equals(point)) {
                current.add(point);
            }
        }

        @Override
        protected void renderSelf(RenderPipeline2D pipeline, FontManager fonts, TextureManager textures,
                                  double elapsed) {
            Rect2f b = getBounds();
            OverlayPaint.fill(pipeline, b, ThemePalette.PANEL_SURFACE, 1.0f);
            for (List<Vec2f> stroke : strokes) {
                for (int i = 0; i < stroke.size(); i++) {
                    Vec2f from = stroke.get(Math.max(0, i - 1));
                    Vec2f to = stroke.get(i);
                    HudPaint.line(pipeline, b.x() + from.x() * b.width(), b.y() + from.y() * b.height(),
                            b.x() + to.x() * b.width(), b.y() + to.y() * b.height(), 3.0f,
                            ThemePalette.TEXT_PRIMARY, 1.0f);
                }
            }
        }
    }
}

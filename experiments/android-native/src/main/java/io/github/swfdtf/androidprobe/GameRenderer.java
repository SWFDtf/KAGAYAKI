package io.github.swfdtf.androidprobe;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.RectF;
import android.opengl.GLES30;
import android.opengl.GLSurfaceView;
import android.opengl.GLUtils;
import android.opengl.Matrix;
import android.util.Log;
import android.view.MotionEvent;

import java.io.File;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/**
 * 2D-Darstellung mit GLES 3.0. Alle Methoden laufen im GL-Thread; er besitzt auch das {@link Game}.
 * Nach einem Kontextverlust entstehen Programm und Texturen neu aus Dateien bzw. behaltenen Bildern.
 */
public final class GameRenderer implements GLSurfaceView.Renderer {

    private static final String TAG = "Probe";
    private static final float STAGE_WIDTH = 1920f;
    private static final float STAGE_HEIGHT = 1080f;
    private static final float TEXT_SIZE = 44f;
    private static final int NOTHING = -2;
    private static final int ADVANCE = -1;
    private static final int MENU = -3;

    private static final String VERTEX = """
            #version 300 es
            layout(location = 0) in vec2 corner;
            uniform mat4 transform;
            uniform vec4 uvRect;
            out vec2 uv;
            void main() {
                uv = uvRect.xy + corner * uvRect.zw;
                gl_Position = transform * vec4(corner, 0.0, 1.0);
            }
            """;
    private static final String FADE_VERTEX = """
            #version 300 es
            layout(location = 0) in vec2 corner;
            out vec2 vScreenUv;
            void main() {
                vScreenUv = corner;
                gl_Position = vec4(corner.x * 2.0 - 1.0, 1.0 - corner.y * 2.0, 0.0, 1.0);
            }
            """;
    private static final String FRAGMENT = """
            #version 300 es
            precision mediump float;
            uniform sampler2D tex;
            uniform float alpha;
            in vec2 uv;
            out vec4 color;
            void main() {
                color = texture(tex, uv) * alpha;
            }
            """;

    /** Ein fertig gezeichnetes Bedienelement. */
    private record Widget(Bitmap bitmap, RectF bounds, int target) {
    }

    private final Supplier<Game> loader;
    private final Consumer<Game.Input> keyboard;
    private final File project;
    private final Function<String, String> text;
    private final Compositor compositor = new Compositor();
    private final FloatBuffer quad = ByteBuffer.allocateDirect(32).order(ByteOrder.nativeOrder()).asFloatBuffer()
            .put(new float[] {0, 0, 1, 0, 0, 1, 1, 1});
    private final Map<String, int[]> assets = new HashMap<>();
    private final Map<Bitmap, Integer> panels = new HashMap<>();
    private final float[] projection = new float[16];
    private final float[] matrix = new float[16];
    private final Rect insets = new Rect();
    private final List<Widget> widgets = new ArrayList<>();
    private Object widgetKey;
    private Game game;
    private Game.View view;
    private String failure;
    private int program;
    private int transformLocation;
    private int alphaLocation;
    private int uvLocation;
    private int width = 1;
    private int height = 1;
    private int frames;
    private long last;
    private int pressed = NOTHING;

    /**
     * @param loader  laedt das Spiel; laeuft einmal im GL-Thread nach dem ersten Bild
     * @param project  Projektverzeichnis mit den Bildern
     * @param text     liest eine Textdatei aus den Assets der App
     * @param keyboard oeffnet den Eingabedialog; wird im GL-Thread aufgerufen
     */
    public GameRenderer(Supplier<Game> loader, File project, Function<String, String> text,
                        Consumer<Game.Input> keyboard) {
        this.text = text;
        this.loader = loader;
        this.keyboard = keyboard;
        this.project = project;
    }

    /**
     * @param safe Abstaende in Pixeln, die Ausschnitt und Systemleisten belegen
     */
    public void setInsets(Rect safe) {
        insets.set(safe);
        widgetKey = null;
    }

    /** Nach einer Pause: die verstrichene Zeit zaehlt nicht. */
    public void resumeClock() {
        last = 0;
    }

    @Override
    public void onSurfaceCreated(GL10 gl, EGLConfig config) {
        // Neuer Kontext: alte Namen sind bereits ungueltig, also nur vergessen.
        Log.i(TAG, "onSurfaceCreated, verworfene Texturen: " + (assets.size() + panels.size()));
        assets.clear();
        panels.clear();
        program = link(VERTEX, FRAGMENT);
        transformLocation = GLES30.glGetUniformLocation(program, "transform");
        alphaLocation = GLES30.glGetUniformLocation(program, "alpha");
        uvLocation = GLES30.glGetUniformLocation(program, "uvRect");
        compositor.create(link(FADE_VERTEX, text.apply("transition.frag")));
        cancelFade();
        resumeClock();
    }

    private static int link(String vertex, String fragment) {
        int linked = GLES30.glCreateProgram();
        GLES30.glAttachShader(linked, compile(GLES30.GL_VERTEX_SHADER, vertex));
        GLES30.glAttachShader(linked, compile(GLES30.GL_FRAGMENT_SHADER, fragment));
        GLES30.glLinkProgram(linked);
        int[] status = new int[1];
        GLES30.glGetProgramiv(linked, GLES30.GL_LINK_STATUS, status, 0);
        Log.i(TAG, "GL " + GLES30.glGetString(GLES30.GL_VERSION) + " link=" + status[0]
                + GLES30.glGetProgramInfoLog(linked));
        return linked;
    }

    private static int compile(int type, String source) {
        int shader = GLES30.glCreateShader(type);
        GLES30.glShaderSource(shader, source);
        GLES30.glCompileShader(shader);
        return shader;
    }

    @Override
    public void onSurfaceChanged(GL10 gl, int newWidth, int newHeight) {
        width = newWidth;
        height = newHeight;
        widgetKey = null;
        GLES30.glViewport(0, 0, newWidth, newHeight);
        compositor.resize(newWidth, newHeight);
        cancelFade();
        Matrix.orthoM(projection, 0, 0, newWidth, newHeight, 0, -1, 1);
    }

    @Override
    public void onDrawFrame(GL10 gl) {
        GLES30.glClearColor(0.09f, 0.10f, 0.14f, 1f);
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT);
        // Das erste Bild bleibt leer, damit die Oberflaeche steht, bevor das Laden den Thread belegt.
        if (frames++ == 0) {
            return;
        }
        if (game == null && failure == null) {
            try {
                game = loader.get();
            } catch (Throwable t) {
                Log.e(TAG, "Start fehlgeschlagen", t);
                failure = t.toString();
            }
        }
        long now = System.nanoTime();
        double dt = last == 0 ? 0 : Math.min(0.1, (now - last) / 1e9);
        last = now;
        if (game != null) {
            if (dt > 0) {
                game.update(dt);
            }
            view = game.view();
        } else {
            view = new Game.View(null, List.of(), null, Color.WHITE, failure, true, List.of(), null, false);
        }

        Game.Fade fade = game == null ? null : game.fade();
        compositor.begin(fade);
        useSprites();
        RectF stage = stage();
        float scale = stage.width() / stageWidth();
        float[] shake = game == null ? new float[2] : game.shake();
        drawBackground(view.background(), shake[0] * scale, shake[1] * scale);
        stage.offset(shake[0] * scale, shake[1] * scale);
        for (Game.Sprite s : view.sprites()) {
            int[] texture = asset(s.asset());
            if (texture != null) {
                draw(texture[0], stage.left + s.x() * scale, stage.top + s.y() * scale, s.width() * scale,
                        s.height() * scale, s.alpha(), s.rotate(), stage.left + s.pivotX() * scale,
                        stage.top + s.pivotY() * scale, s.u(), s.v(), s.uWidth(), s.vHeight());
            }
        }
        int[] mask = fade == null || fade.mask() == null ? null : asset(fade.mask());
        compositor.end(fade, mask == null ? 0 : mask[0], quadAttribute());
        useSprites();
        layoutWidgets();
        for (Widget widget : widgets) {
            RectF b = widget.bounds();
            draw(panel(widget.bitmap()), b.left, b.top, b.width(), b.height(), 1f, 0f, 0f, 0f, 0f, 0f, 1f, 1f);
        }
    }

    private FloatBuffer quadAttribute() {
        quad.position(0);
        return quad;
    }

    private void useSprites() {
        GLES30.glEnable(GLES30.GL_BLEND);
        GLES30.glBlendFunc(GLES30.GL_ONE, GLES30.GL_ONE_MINUS_SRC_ALPHA);
        GLES30.glUseProgram(program);
        GLES30.glVertexAttribPointer(0, 2, GLES30.GL_FLOAT, false, 0, quadAttribute());
        GLES30.glEnableVertexAttribArray(0);
    }

    private void cancelFade() {
        compositor.reset();
        if (game != null) {
            game.cancelFade();
        }
    }

    private float stageWidth() {
        return game == null ? STAGE_WIDTH : game.stageWidth();
    }

    private float stageHeight() {
        return game == null ? STAGE_HEIGHT : game.stageHeight();
    }

    private RectF safeArea() {
        return new RectF(insets.left, insets.top, width - insets.right, height - insets.bottom);
    }

    /** {@return die Buehne, eingepasst in den sicheren Bereich} */
    private RectF stage() {
        RectF safe = safeArea();
        float scale = Math.min(safe.width() / stageWidth(), safe.height() / stageHeight());
        float w = stageWidth() * scale;
        float h = stageHeight() * scale;
        float left = safe.centerX() - w / 2;
        float top = safe.centerY() - h / 2;
        return new RectF(left, top, left + w, top + h);
    }

    /** Der Hintergrund fuellt den ganzen Schirm, auch hinter Ausschnitt und Leisten. */
    private void drawBackground(String path, float dx, float dy) {
        int[] texture = path == null ? null : asset(path);
        if (texture == null) {
            return;
        }
        float scale = Math.max((float) width / texture[1], (float) height / texture[2]);
        float w = texture[1] * scale;
        float h = texture[2] * scale;
        draw(texture[0], (width - w) / 2 + dx, (height - h) / 2 + dy, w, h, 1f, 0f, 0f, 0f, 0f, 0f, 1f, 1f);
    }

    private void draw(int texture, float x, float y, float w, float h, float alpha, float rotate, float pivotX,
                      float pivotY, float u, float v, float uWidth, float vHeight) {
        System.arraycopy(projection, 0, matrix, 0, 16);
        if (rotate != 0f) {
            Matrix.translateM(matrix, 0, pivotX, pivotY, 0);
            Matrix.rotateM(matrix, 0, rotate, 0, 0, 1);
            Matrix.translateM(matrix, 0, -pivotX, -pivotY, 0);
        }
        Matrix.translateM(matrix, 0, x, y, 0);
        Matrix.scaleM(matrix, 0, w, h, 1);
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texture);
        GLES30.glUniformMatrix4fv(transformLocation, 1, false, matrix, 0);
        GLES30.glUniform4f(uvLocation, u, v, uWidth, vHeight);
        GLES30.glUniform1f(alphaLocation, Math.max(0f, Math.min(1f, alpha)));
        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4);
    }

    /** {@return Texturname, Breite, Hoehe oder {@code null}, wenn das Bild fehlt} */
    private int[] asset(String path) {
        if (assets.containsKey(path)) {
            return assets.get(path);
        }
        Bitmap bitmap = BitmapFactory.decodeFile(new File(project, path).getPath());
        int[] entry = null;
        if (bitmap == null) {
            Log.w(TAG, "Bild fehlt: " + path);
        } else {
            entry = new int[] {upload(bitmap), bitmap.getWidth(), bitmap.getHeight()};
            bitmap.recycle();
        }
        assets.put(path, entry);
        return entry;
    }

    private int panel(Bitmap bitmap) {
        Integer texture = panels.get(bitmap);
        if (texture == null) {
            texture = upload(bitmap);
            panels.put(bitmap, texture);
        }
        return texture;
    }

    private static int upload(Bitmap bitmap) {
        int[] ids = new int[1];
        GLES30.glGenTextures(1, ids, 0);
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, ids[0]);
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR);
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE);
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE);
        GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bitmap, 0);
        return ids[0];
    }

    /** Baut Textkasten und Menue nur neu, wenn sich Inhalt oder Flaeche geaendert haben. */
    private void layoutWidgets() {
        Object key = List.of(String.valueOf(view.speaker()), view.color(), view.text(), view.nvl(), view.options(),
                view.menuButton());
        if (key.equals(widgetKey)) {
            return;
        }
        widgetKey = key;
        for (Widget widget : widgets) {
            Integer texture = panels.remove(widget.bitmap());
            if (texture != null) {
                GLES30.glDeleteTextures(1, new int[] {texture}, 0);
            }
        }
        widgets.clear();

        RectF safe = safeArea();
        float size = TEXT_SIZE * stage().width() / stageWidth();
        float gap = size * 0.4f;
        int boxWidth = Math.round(safe.width() - 2 * gap);
        float bottom = safe.bottom - gap;
        Widget button = null;
        if (view.menuButton()) {
            int side = Math.round(size * 2.2f);
            Bitmap bitmap = TextPanel.render(null, 0, "\u2261", Color.WHITE, side, side, size, true);
            button = new Widget(bitmap, new RectF(safe.right - gap - side, safe.top + gap, safe.right - gap,
                    safe.top + gap + bitmap.getHeight()), MENU);
        }
        if (!view.text().isEmpty()) {
            float share = view.nvl() ? 0.9f : view.options().isEmpty() ? 0.45f : 0.25f;
            Bitmap box = TextPanel.render(view.speaker(), view.color(), view.text(), Color.WHITE, boxWidth,
                    Math.round(safe.height() * share), size, false);
            float top = bottom - box.getHeight();
            widgets.add(new Widget(box, new RectF(safe.left + gap, top, safe.left + gap + boxWidth, bottom),
                    ADVANCE));
            bottom = top - gap;
        }
        int count = view.options().size();
        if (count == 0) {
            add(button);
            return;
        }
        // Menue: zentrierte Zeilen im freien Platz ueber dem Textkasten.
        float free = bottom - safe.top - gap;
        int maxRow = Math.round(Math.min(size * 3f, (free - gap * (count - 1)) / count));
        int rowWidth = Math.round(Math.min(boxWidth, stage().width() * 0.7f));
        List<Bitmap> rows = new ArrayList<>();
        float total = gap * (count - 1);
        for (Game.Option option : view.options()) {
            Bitmap row = TextPanel.render(null, 0, option.text(), option.enabled() ? Color.WHITE : 0xFF6E7681,
                    rowWidth, Math.max(1, maxRow), size, true);
            rows.add(row);
            total += row.getHeight();
        }
        float top = safe.top + gap + Math.max(0f, (free - total) / 2);
        float left = safe.centerX() - rowWidth / 2f;
        for (int i = 0; i < count; i++) {
            Game.Option option = view.options().get(i);
            Bitmap row = rows.get(i);
            widgets.add(new Widget(row, new RectF(left, top, left + rowWidth, top + row.getHeight()),
                    option.enabled() ? option.index() : NOTHING));
            top += row.getHeight() + gap;
        }
        add(button);
    }

    /** Der Menueknopf kommt zuletzt, damit er ueber einem langen Textkasten liegt. */
    private void add(Widget widget) {
        if (widget != null) {
            widgets.add(widget);
        }
    }

    private int target(float x, float y) {
        for (Widget widget : widgets) {
            if (widget.target() == MENU && widget.bounds().contains(x, y)) {
                return MENU;
            }
        }
        boolean menu = view != null && !view.options().isEmpty();
        if (!menu) {
            return ADVANCE;
        }
        for (Widget widget : widgets) {
            if (widget.target() >= 0 && widget.bounds().contains(x, y)) {
                return widget.target();
            }
        }
        return NOTHING;
    }

    /** Bis zum naechsten Bild darf derselbe Zustand nicht noch einmal getroffen werden. */
    private void refresh() {
        view = game.view();
        layoutWidgets();
    }

    /**
     * @param text Antwort aus dem Eingabedialog
     */
    public void submit(String text) {
        if (game != null) {
            game.submit(text);
            refresh();
        }
    }

    /** Zurueck-Taste. */
    public void toggleMenu() {
        if (game != null) {
            game.toggleMenu();
            refresh();
        }
    }

    /**
     * Ausgeloest wird beim Loslassen, und nur auf demselben Ziel wie beim Aufsetzen.
     *
     * @param action Aktion aus {@link MotionEvent}
     * @param x      Pixel
     * @param y      Pixel
     */
    public void touch(int action, float x, float y) {
        if (action == MotionEvent.ACTION_DOWN) {
            pressed = target(x, y);
        } else if (action == MotionEvent.ACTION_CANCEL) {
            pressed = NOTHING;
        } else if (action == MotionEvent.ACTION_UP) {
            int released = target(x, y);
            if (game != null && released == pressed && released != NOTHING) {
                if (released == MENU) {
                    game.toggleMenu();
                } else if (released == ADVANCE && view.input() != null) {
                    keyboard.accept(view.input());
                } else if (released == ADVANCE) {
                    game.advance();
                } else {
                    game.choose(released);
                }
                refresh();
            }
            pressed = NOTHING;
        }
    }
}

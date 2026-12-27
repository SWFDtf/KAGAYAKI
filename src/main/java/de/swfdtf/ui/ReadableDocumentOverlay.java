package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import de.swfdtf.state.PreferencesState;
import org.lwjgl.glfw.GLFW;

import java.util.Map;
import java.util.Objects;

/**
 * Brief oder Zeitung ({@code #1970}): als Blatt mit Verschieben (Ziehen, Pfeile) und Zoomen (Rad, {@code +}/{@code -})
 * oder mit {@code T} als Klartext. Der Klartext nimmt Sprache und Schriftgröße aus den Einstellungen wie der Dialog und
 * geht an die Sprachausgabe.
 */
public final class ReadableDocumentOverlay extends Screen {

    /** Screen-Name. */
    public static final String SCREEN_NAME = "document";

    /** Grundgröße des Dialogtexts; die Textskalierung der Einstellungen wirkt darauf. */
    public static final float TEXT_SIZE = 28.0f;

    private static final float SHEET_WIDTH = 900.0f;
    private static final float SHEET_HEIGHT = 920.0f;

    private final ScreenManager screens;
    private final PreferencesState preferences;
    private final TextWidget plain = new TextWidget("");
    private final UiMediaSupport.PreviewImageNode scan = new UiMediaSupport.PreviewImageNode();
    private final Viewport reader = new Viewport();
    private final Sheet sheet = new Sheet();
    private final TextButton toggle;
    private Map<String, String> texts = Map.of();
    private boolean plainMode;
    private float zoom = 1.0f;
    private float panX;
    private float panY;

    /**
     * Erzeugt den Inspektor.
     *
     * @param screens     Screen-Stapel
     * @param preferences Barrierefreiheits-Einstellungen
     */
    public ReadableDocumentOverlay(ScreenManager screens, PreferencesState preferences) {
        super(SCREEN_NAME, SceneLayer.Z_MODAL, true);
        this.screens = Objects.requireNonNull(screens, "screens");
        this.preferences = Objects.requireNonNull(preferences, "preferences");
        plain.setFontSize(TEXT_SIZE).setColorHex(ThemePalette.TEXT_PRIMARY);
        reader.addChild(plain);
        this.toggle = UiMediaSupport.createActionButton("Klartext [T]", 220.0f, 44.0f,
                () -> setPlainMode(!plainMode));
        Fixed root = new Fixed();
        root.setBackgroundColorHex(ThemePalette.CANVAS_BG);
        root.addChildAt(sheet, 510.0f, 80.0f, SHEET_WIDTH, SHEET_HEIGHT);
        root.addChildAt(reader, 510.0f, 80.0f, SHEET_WIDTH, SHEET_HEIGHT);
        root.addChildAt(toggle, 1460.0f, 80.0f, 220.0f, 44.0f);
        root.addChildAt(UiMediaSupport.createActionButton("Zurück", 220.0f, 44.0f,
                () -> screens.hideScreen(SCREEN_NAME)), 1460.0f, 140.0f, 220.0f, 44.0f);
        setRoot(root);
        addKeyBinding(GLFW.GLFW_KEY_T, () -> setPlainMode(!plainMode));
        addKeyBinding(GLFW.GLFW_KEY_EQUAL, () -> zoomBy(1.25f));
        addKeyBinding(GLFW.GLFW_KEY_KP_ADD, () -> zoomBy(1.25f));
        addKeyBinding(GLFW.GLFW_KEY_MINUS, () -> zoomBy(0.8f));
        addKeyBinding(GLFW.GLFW_KEY_KP_SUBTRACT, () -> zoomBy(0.8f));
        addKeyBinding(GLFW.GLFW_KEY_LEFT, () -> movePage(48.0f, 0.0f));
        addKeyBinding(GLFW.GLFW_KEY_RIGHT, () -> movePage(-48.0f, 0.0f));
        addKeyBinding(GLFW.GLFW_KEY_UP, () -> movePage(0.0f, 48.0f));
        addKeyBinding(GLFW.GLFW_KEY_DOWN, () -> movePage(0.0f, -48.0f));
        setPlainMode(false);
        setVisible(false);
    }

    /**
     * Öffnet ein Dokument.
     *
     * @param textByLanguage Klartext je Sprache; der erste Eintrag gilt, wenn die eingestellte fehlt
     * @param image          Bild des Blatts oder leer: dann wird der Text als Blatt gesetzt
     */
    public void open(Map<String, String> textByLanguage, String image) {
        this.texts = Objects.requireNonNull(textByLanguage, "textByLanguage");
        scan.setAssetPath(image);
        sheet.hasImage = image != null && !image.isEmpty();
        zoom = 1.0f;
        panX = 0.0f;
        panY = 0.0f;
        setPlainMode(false);
        screens.showScreen(this);
    }

    /**
     * Klartext in der eingestellten Sprache.
     *
     * @return Text
     */
    public String text() {
        String own = texts.get(preferences.getLanguage());
        return own != null ? own : texts.values().stream().findFirst().orElse("");
    }

    /**
     * Schaltet zwischen Blatt und Klartext.
     *
     * @param value Klartext
     */
    public void setPlainMode(boolean value) {
        this.plainMode = value;
        reader.setVisible(value);
        sheet.setVisible(!value);
        toggle.setText(value ? "Blatt [T]" : "Klartext [T]");
        plain.setText(text().replace("{", "{{").replace("[", "[["));
    }

    /**
     * Klartext-Widget.
     *
     * @return Widget
     */
    public TextWidget plainText() {
        return plain;
    }

    /**
     * Vergrößert das Blatt.
     *
     * @param factor Faktor
     */
    public void zoomBy(float factor) {
        zoom = Math.clamp(zoom * factor, 0.5f, 4.0f);
    }

    /**
     * Verschiebt das Blatt.
     *
     * @param dx Pixel nach rechts
     * @param dy Pixel nach unten
     */
    public void movePage(float dx, float dy) {
        panX += dx;
        panY += dy;
    }

    /**
     * Aktueller Zoom.
     *
     * @return Faktor
     */
    public float zoom() {
        return zoom;
    }

    /**
     * Sichtbarer Ausschnitt des Blatts.
     *
     * @return verschobenes und vergrößertes Blattrechteck
     */
    public Rect2f sheetBounds() {
        Rect2f b = sheet.getBounds();
        return new Rect2f(b.x() + b.width() * (1.0f - zoom) / 2.0f + panX,
                b.y() + b.height() * (1.0f - zoom) / 2.0f + panY, b.width() * zoom, b.height() * zoom);
    }

    private final class Sheet extends UiNode {
        private boolean hasImage;
        private float lastX;
        private float lastY;
        private boolean dragging;

        @Override
        protected boolean onMouseDown(float lx, float ly, int button) {
            dragging = button == 0;
            lastX = lx;
            lastY = ly;
            return true;
        }

        @Override
        protected void onMouseMoved(float lx, float ly, boolean inside) {
            if (dragging) {
                panX += lx - lastX;
                panY += ly - lastY;
                lastX = lx;
                lastY = ly;
            }
        }

        @Override
        protected boolean onMouseUp(float lx, float ly, int button) {
            dragging = false;
            return true;
        }

        @Override
        protected boolean onMouseScroll(float lx, float ly, double scrollY) {
            zoomBy(scrollY > 0.0 ? 1.25f : 0.8f);
            return true;
        }

        @Override
        protected void renderSelf(RenderPipeline2D pipeline, FontManager fonts, TextureManager textures,
                                  double elapsed) {
            if (!UiRenderSupport.isPipelineReady(pipeline)) {
                return;
            }
            UiRenderSupport.ScissorState scissor = UiRenderSupport.pushScissor(pipeline, getBounds());
            Rect2f page = sheetBounds();
            OverlayPaint.fill(pipeline, page, "#e8dcc0", 1.0f);
            if (hasImage) {
                scan.layout(page);
                scan.render(pipeline, fonts, textures, elapsed);
            } else {
                float y = page.y() + 40.0f * zoom;
                for (String line : text().split("\n")) {
                    HudPaint.text(pipeline, fonts, textures, elapsed, line.replace("{", "{{").replace("[", "[["),
                            new Rect2f(page.x() + 40.0f * zoom, y, page.width() - 80.0f * zoom, 40.0f * zoom),
                            TEXT_SIZE * zoom, "#2b2115", 1.0f);
                    y += 44.0f * zoom;
                }
            }
            UiRenderSupport.popScissor(pipeline, scissor);
        }
    }
}

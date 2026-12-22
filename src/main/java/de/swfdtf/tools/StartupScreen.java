package de.swfdtf.tools;

import de.swfdtf.core.InputManager;
import de.swfdtf.core.ResponseSpring;
import de.swfdtf.core.StartupConfig;
import de.swfdtf.core.StartupOverlay;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.SceneNode;
import de.swfdtf.graphics.StyledTextLayout;
import de.swfdtf.graphics.TextTagParser;
import de.swfdtf.graphics.Texture;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.ColorMatrix4f;
import de.swfdtf.math.Rect2f;

import java.util.Locale;
import java.util.Objects;
import java.util.function.BooleanSupplier;

/**
 * Startbildschirm im Apple-Stil für Studio und Standalone ({@code #5621d}, Leitlinie
 * {@code docs/APPLE_STIL_LEITLINIE.md}).
 *
 * <p><strong>Bewegung:</strong> Die Einblendung ist eine unterbrechbare Feder ({@link ResponseSpring}, Dämpfung 1,0,
 * Reaktionszeit {@value #APPEAR_RESPONSE_SECONDS} s) statt einer festen Dauer. Sie startet bei
 * {@link #INITIAL_PRESENCE}, damit bereits der erste gerenderte Frame Hintergrund und Titel zeigt. Das Ausblenden
 * ({@link #skip()} oder Ende der Mindestdauer) startet immer vom aktuellen Wert und übernimmt die aktuelle
 * Geschwindigkeit. Es gibt keine Eingabesperre. Im Reduced-Motion-Modus gibt es nur ein lineares Cross-Fade von
 * {@value #REDUCED_FADE_SECONDS} s ohne Skalierung, Versatz, Unschärfe oder Überschwingen.</p>
 *
 * <p><strong>Zeit:</strong> Die Mindestdauer gilt ab Fenstererzeugung und umfasst die Ausblendung. Die Ausblendung
 * dauert höchstens {@value #DISMISS_SECONDS} s (und nie länger als die Mindestdauer) und beginnt, sobald das Laden
 * fertig und die Mindestdauer abzüglich der Ausblendung erreicht ist. Der Startbildschirm endet damit spätestens bei
 * {@code max(Ladeende + Ausblendung, Mindestdauer)}, verlängert den Start also um höchstens die Mindestdauer.</p>
 *
 * <p><strong>Material und Typografie:</strong> Eine transluzente Karte (halbtransparente Füllung, helle Oberkante)
 * trägt den Inhalt; die Laufweite der Schrift hängt von der Größe ab ({@link #trackingEm(float)}), die Zeilenhöhe
 * verhält sich umgekehrt zur Größe ({@link #lineHeight(float)}).</p>
 */
public final class StartupScreen implements StartupOverlay {

    /** Anfangswert der Einblendung, damit der erste Frame sichtbaren Inhalt hat. */
    public static final double INITIAL_PRESENCE = 0.3;

    /** Reaktionszeit der Einblendungsfeder in Sekunden. */
    public static final double APPEAR_RESPONSE_SECONDS = 0.45;

    /** Reaktionszeit der Hintergrundfeder in Sekunden. */
    public static final double COVER_RESPONSE_SECONDS = 0.3;

    /** Obergrenze der Ausblendedauer in Sekunden. */
    public static final double DISMISS_SECONDS = 0.35;

    /** Dauer des Reduced-Motion-Cross-Fades in Sekunden (volle Skala 0 bis 1). */
    public static final double REDUCED_FADE_SECONDS = 0.2;

    private static final double PROGRESS_RESPONSE_SECONDS = 0.25;
    private static final float MAX_BLUR_RADIUS = 12.0f;
    private static final float MAX_OFFSET_Y = 24.0f;
    private static final float MIN_SCALE = 0.96f;
    private static final String TEXT_PRIMARY = "#f5f5f7";
    private static final String TEXT_SECONDARY = "#b8b8c0";
    private static final FontManager FALLBACK_FONTS = new FontManager();

    /**
     * Zustand eines Frames ohne Zeichenaufrufe, getrennt von der GL-Ausgabe prüfbar.
     *
     * @param backgroundColorHex Hintergrundfarbe (bei Bildhintergrund die Ersatzfarbe)
     * @param backgroundImage    Bildpfad oder leer
     * @param coverAlpha         Deckkraft des Hintergrunds in {@code [0, 1]}
     * @param contentAlpha       Deckkraft von Karte, Logo und Texten in {@code [0, 1]}
     * @param contentScale       Skalierung des Inhalts ({@code 1} im Ruhezustand und bei Reduced Motion)
     * @param contentOffsetY     vertikaler Versatz des Inhalts in logischen Pixeln (0 bei Reduced Motion)
     * @param blurRadius         Unschärferadius des Inhalts in logischen Pixeln (0 bei Reduced Motion)
     * @param reducedMotion      {@code true} im Cross-Fade-Modus
     * @param reduceTransparency {@code true}: deckende Karte statt Transluzenz
     * @param logo               Logo-Pfad oder leer
     * @param title              Titel
     * @param subtitle           Untertitel
     * @param titleSize          Titelschriftgröße in logischen Pixeln
     * @param titleTrackingPx    Titel-Laufweite in logischen Pixeln je Zeichen
     * @param titleLineHeight    Titel-Zeilenhöhe als Vielfaches der Schriftgröße
     * @param subtitleSize       Untertitelschriftgröße in logischen Pixeln
     * @param subtitleTrackingPx Untertitel-Laufweite in logischen Pixeln je Zeichen
     * @param subtitleLineHeight Untertitel-Zeilenhöhe als Vielfaches der Schriftgröße
     * @param showProgress       Ladebalken sichtbar
     * @param progress           angezeigter Fortschritt in {@code [0, 1]}
     */
    public record StartupFrame(
            String backgroundColorHex,
            String backgroundImage,
            float coverAlpha,
            float contentAlpha,
            float contentScale,
            float contentOffsetY,
            float blurRadius,
            boolean reducedMotion,
            boolean reduceTransparency,
            String logo,
            String title,
            String subtitle,
            float titleSize,
            float titleTrackingPx,
            float titleLineHeight,
            float subtitleSize,
            float subtitleTrackingPx,
            float subtitleLineHeight,
            boolean showProgress,
            float progress
    ) {
    }

    private final StartupConfig config;
    private final boolean reducedMotion;
    private final boolean reduceTransparency;
    private final ResponseSpring appear = new ResponseSpring(1.0, APPEAR_RESPONSE_SECONDS, INITIAL_PRESENCE);
    private final ResponseSpring cover = new ResponseSpring(1.0, COVER_RESPONSE_SECONDS, 1.0);
    private final ResponseSpring progress = new ResponseSpring(1.0, PROGRESS_RESPONSE_SECONDS, 0.0);

    private double elapsed;
    private double dismissElapsed;
    private double loadCompleteAt = Double.NaN;
    private double skipAt = Double.NaN;
    private boolean dismissing;
    private boolean finished;

    /**
     * Erzeugt einen Startbildschirm; Reduced Motion folgt der Systemeinstellung
     * ({@link #systemPrefersReducedMotion()}).
     *
     * @param config Konfiguration
     */
    public StartupScreen(StartupConfig config) {
        this(config, StartupScreen::systemPrefersReducedMotion, false);
    }

    /**
     * Erzeugt einen Startbildschirm mit eingespeister Systemeinstellung.
     *
     * @param config              Konfiguration
     * @param systemReducedMotion Quelle der Systemeinstellung (nur bei {@link StartupConfig.ReducedMotion#AUTO})
     * @param reduceTransparency  {@code true} für deckende statt transluzente Flächen
     */
    public StartupScreen(StartupConfig config, BooleanSupplier systemReducedMotion, boolean reduceTransparency) {
        this.config = Objects.requireNonNull(config, "config must not be null");
        Objects.requireNonNull(systemReducedMotion, "systemReducedMotion must not be null");
        this.reducedMotion = switch (config.reducedMotion()) {
            case ON -> true;
            case OFF -> false;
            case AUTO -> systemReducedMotion.getAsBoolean();
        };
        this.reduceTransparency = reduceTransparency;
        this.appear.setTarget(1.0);
    }

    /**
     * Liest die Systemeinstellung „Bewegung reduzieren“ aus der Property {@code kagayaki.reducedMotion} bzw. der
     * Umgebungsvariable {@code KAGAYAKI_REDUCED_MOTION} ({@code true}/{@code 1}).
     *
     * @return {@code true}, wenn Bewegung reduziert werden soll
     */
    public static boolean systemPrefersReducedMotion() {
        String value = System.getProperty("kagayaki.reducedMotion");
        if (value == null) {
            value = System.getenv("KAGAYAKI_REDUCED_MOTION");
        }
        return value != null && ("true".equalsIgnoreCase(value.trim()) || "1".equals(value.trim()));
    }

    /**
     * Laufweite in {@code em} abhängig von der Schriftgröße: kleine Schrift leicht weiter (+0,06 em bei 11 px),
     * Fließtext nahe 0 (17 px), große Schrift enger (-0,022 em ab 40 px), dazwischen linear.
     *
     * @param sizePx Schriftgröße in logischen Pixeln
     * @return Laufweite in em
     */
    public static float trackingEm(float sizePx) {
        if (sizePx <= 11.0f) {
            return 0.06f;
        }
        if (sizePx <= 17.0f) {
            return 0.06f * (17.0f - sizePx) / 6.0f;
        }
        if (sizePx < 40.0f) {
            return -0.022f * (sizePx - 17.0f) / 23.0f;
        }
        return -0.022f;
    }

    /**
     * Zeilenhöhe als Vielfaches der Schriftgröße, umgekehrt zur Größe: eng bei Überschriften (1,1 ab 48 px), locker
     * im Fließtext (1,45 bis 15 px), dazwischen linear.
     *
     * @param sizePx Schriftgröße in logischen Pixeln
     * @return Zeilenhöhen-Faktor
     */
    public static float lineHeight(float sizePx) {
        if (sizePx <= 15.0f) {
            return 1.45f;
        }
        if (sizePx >= 48.0f) {
            return 1.1f;
        }
        return 1.45f - 0.35f * (sizePx - 15.0f) / 33.0f;
    }

    /**
     * Liefert die verwendete Konfiguration.
     *
     * @return Konfiguration
     */
    public StartupConfig config() {
        return config;
    }

    /**
     * Liefert, ob der Reduced-Motion-Modus (nur Cross-Fade) aktiv ist.
     *
     * @return {@code true} im Cross-Fade-Modus
     */
    public boolean isReducedMotion() {
        return reducedMotion;
    }

    /**
     * Liefert den aktuell angezeigten Wert der Einblendung in {@code [0, 1]}.
     *
     * @return Einblendungswert
     */
    public double appearValue() {
        return appear.value();
    }

    /**
     * Liefert die aktuelle Geschwindigkeit der Einblendung (Einheiten pro Sekunde, 0 bei Reduced Motion).
     *
     * @return Geschwindigkeit
     */
    public double appearVelocity() {
        return reducedMotion ? 0.0 : appear.velocity();
    }

    /**
     * Liefert die seit der Fenstererzeugung verstrichene Zeit des Startbildschirms.
     *
     * @return Sekunden
     */
    public double elapsedSeconds() {
        return elapsed;
    }

    /**
     * Liefert, ob die Ausblendung begonnen hat.
     *
     * @return {@code true} während und nach der Ausblendung
     */
    public boolean isDismissing() {
        return dismissing;
    }

    /**
     * Liefert die Dauer der Ausblendung: {@code min(0,35 s bzw. 0,2 s bei Reduced Motion, Mindestdauer)}.
     *
     * @return Sekunden
     */
    public double dismissSeconds() {
        double base = reducedMotion ? REDUCED_FADE_SECONDS : DISMISS_SECONDS;
        return Math.min(base, config.minDurationSeconds());
    }

    @Override
    public boolean isActive() {
        return !finished;
    }

    @Override
    public void reportProgress(float fraction) {
        if (Float.isFinite(fraction)) {
            progress.setTarget(Math.clamp(fraction, 0.0f, 1.0f));
        }
    }

    @Override
    public void markLoadingComplete() {
        if (Double.isNaN(loadCompleteAt)) {
            loadCompleteAt = elapsed;
        }
        progress.setTarget(1.0);
    }

    /**
     * Überspringt den Rest der Mindestdauer: Die Ausblendung beginnt sofort (sobald das Laden fertig ist), mitten in
     * der Einblendung vom aktuellen Wert und mit der aktuellen Geschwindigkeit.
     */
    public void skip() {
        if (Double.isNaN(skipAt)) {
            skipAt = elapsed;
        }
    }

    @Override
    public void update(double dtSeconds, InputManager input) {
        if (finished || !(dtSeconds >= 0.0) || !Double.isFinite(dtSeconds)) {
            return;
        }
        if (input != null && skipKeyPressed(input)) {
            skip();
        }
        if (!dismissing && !Double.isNaN(loadCompleteAt)) {
            double dismissAt = dismissStart();
            if (elapsed + dtSeconds >= dismissAt) {
                double before = Math.max(0.0, dismissAt - elapsed);
                advance(before);
                beginDismiss();
                advance(dtSeconds - before);
                return;
            }
        }
        advance(dtSeconds);
    }

    /** Zeitpunkt (Overlay-Zeit), ab dem ausgeblendet wird; setzt abgeschlossenes Laden voraus. */
    private double dismissStart() {
        double byDuration = Math.max(0.0, config.minDurationSeconds() - dismissSeconds());
        double wanted = Double.isNaN(skipAt) ? byDuration : Math.min(byDuration, skipAt);
        return Math.max(loadCompleteAt, wanted);
    }

    private boolean skipKeyPressed(InputManager input) {
        int code = config.skipKeyCode();
        if (code == StartupConfig.NO_KEY) {
            return false;
        }
        if (code == StartupConfig.ANY_KEY) {
            for (int key = 32; key <= 348; key++) {
                if (input.wasKeyJustPressed(key)) {
                    return true;
                }
            }
            return false;
        }
        return input.wasKeyJustPressed(code);
    }

    private void beginDismiss() {
        dismissing = true;
        appear.setTarget(0.0);
        cover.setTarget(0.0);
    }

    private void advance(double dt) {
        if (dt < 0.0) {
            return;
        }
        elapsed += dt;
        progress.step(dt);
        if (reducedMotion) {
            double rate = 1.0 / REDUCED_FADE_SECONDS;
            fadeToward(appear, dt, rate);
            fadeToward(cover, dt, rate);
        } else {
            appear.step(dt);
            cover.step(dt);
        }
        if (dismissing) {
            dismissElapsed += dt;
            if (dismissElapsed >= dismissSeconds()) {
                finished = true;
            }
        }
    }

    private static void fadeToward(ResponseSpring spring, double dt, double ratePerSecond) {
        double value = spring.value();
        double target = spring.target();
        double next = value < target
                ? Math.min(target, value + dt * ratePerSecond)
                : Math.max(target, value - dt * ratePerSecond);
        spring.snapTo(next);
        spring.setTarget(target);
    }

    /**
     * Berechnet den aktuellen Frame-Zustand ohne GL-Zugriff.
     *
     * @param logicalHeight logische Höhe der Zeichenfläche in Pixeln (Typografie skaliert damit)
     * @return Frame-Zustand
     */
    public StartupFrame frame(float logicalHeight) {
        float h = logicalHeight > 0.0f ? logicalHeight : 1080.0f;
        float presence = (float) Math.clamp(appear.value(), 0.0, 1.0);
        float titleSize = h * 0.065f;
        float subtitleSize = h * 0.022f;
        boolean isImage = !config.backgroundIsColor();
        return new StartupFrame(
                isImage ? StartupConfig.DEFAULT_BACKGROUND : config.background(),
                isImage ? config.background() : "",
                (float) Math.clamp(cover.value(), 0.0, 1.0),
                presence,
                reducedMotion ? 1.0f : MIN_SCALE + (1.0f - MIN_SCALE) * presence,
                reducedMotion ? 0.0f : (1.0f - presence) * MAX_OFFSET_Y,
                reducedMotion ? 0.0f : (1.0f - presence) * MAX_BLUR_RADIUS,
                reducedMotion,
                reduceTransparency,
                config.logo(),
                config.title(),
                config.subtitle(),
                titleSize,
                trackingEm(titleSize) * titleSize,
                lineHeight(titleSize),
                subtitleSize,
                trackingEm(subtitleSize) * subtitleSize,
                lineHeight(subtitleSize),
                config.progressBar(),
                (float) Math.clamp(progress.value(), 0.0, 1.0)
        );
    }

    @Override
    public void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textures) {
        if (finished || pipeline == null || !pipeline.isInitialized()) {
            return;
        }
        float w = pipeline.getLogicalWidth();
        float h = pipeline.getLogicalHeight();
        StartupFrame f = frame(h);
        FontManager fonts = fontManager != null ? fontManager : FALLBACK_FONTS;
        drawBackground(pipeline, textures, f, w, h);
        if (f.contentAlpha() <= 0.0f) {
            return;
        }
        float s = f.contentScale();
        StyledTextLayout title = layoutText(fonts, f.title(), f.titleSize() * s, f.titleTrackingPx() * s,
                f.titleLineHeight(), TEXT_PRIMARY);
        StyledTextLayout subtitle = f.subtitle().isEmpty() ? null : layoutText(fonts, f.subtitle(),
                f.subtitleSize() * s, f.subtitleTrackingPx() * s, f.subtitleLineHeight(), TEXT_SECONDARY);
        float logoSize = f.logo().isEmpty() ? 0.0f : h * 0.14f * s;
        float gap = h * 0.02f * s;
        float barWidth = Math.max(240.0f, w * 0.16f) * s;
        float barHeight = Math.max(4.0f, h * 0.004f) * s;

        float contentW = Math.max(Math.max(title.getTotalWidth(), subtitle != null ? subtitle.getTotalWidth() : 0.0f),
                f.showProgress() ? barWidth : 0.0f);
        contentW = Math.max(contentW, logoSize);
        float contentH = (logoSize > 0.0f ? logoSize + gap : 0.0f) + title.getTotalHeight()
                + (subtitle != null ? gap * 0.5f + subtitle.getTotalHeight() : 0.0f)
                + (f.showProgress() ? gap * 1.5f + barHeight : 0.0f);
        float pad = h * 0.045f * s;
        float cardW = contentW + 2.0f * pad;
        float cardH = contentH + 2.0f * pad;
        float cardX = (w - cardW) / 2.0f;
        float cardY = (h - cardH) / 2.0f + f.contentOffsetY();
        float a = f.contentAlpha();

        drawCard(pipeline, f, cardX, cardY, cardW, cardH, pad * 0.6f, a);

        float y = cardY + pad;
        if (logoSize > 0.0f) {
            drawLogo(pipeline, textures, f.logo(), (w - logoSize) / 2.0f, y, logoSize, a);
            y += logoSize + gap;
        }
        drawText(pipeline, textures, title, (w - title.getTotalWidth()) / 2.0f, y, a, f.blurRadius());
        y += title.getTotalHeight();
        if (subtitle != null) {
            y += gap * 0.5f;
            drawText(pipeline, textures, subtitle, (w - subtitle.getTotalWidth()) / 2.0f, y, a, f.blurRadius());
            y += subtitle.getTotalHeight();
        }
        if (f.showProgress()) {
            y += gap * 1.5f;
            float x = (w - barWidth) / 2.0f;
            pipeline.drawRoundedRect(x, y, barWidth, barHeight, barHeight / 2.0f,
                    new float[]{1.0f, 1.0f, 1.0f, 0.18f * a}, 0.0f, null);
            float fill = barWidth * f.progress();
            if (fill > 0.5f) {
                pipeline.drawRoundedRect(x, y, Math.max(fill, barHeight), barHeight, barHeight / 2.0f,
                        new float[]{1.0f, 1.0f, 1.0f, 0.92f * a}, 0.0f, null);
            }
        }
    }

    private void drawBackground(RenderPipeline2D pipeline, TextureManager textures, StartupFrame f, float w, float h) {
        float alpha = f.coverAlpha();
        if (alpha <= 0.0f) {
            return;
        }
        float[] color = SceneNode.parseHexRgba(f.backgroundColorHex());
        pipeline.drawRect(0.0f, 0.0f, w, h, color[0], color[1], color[2], color[3] * alpha);
        if (f.backgroundImage().isEmpty() || textures == null) {
            return;
        }
        Texture tex = textures.loadTexture(f.backgroundImage());
        if (tex == null || tex.getTextureId() == 0 || tex.getWidth() <= 0 || tex.getHeight() <= 0) {
            return;
        }
        float texAspect = tex.getWidth() / (float) tex.getHeight();
        float aspect = w / h;
        float u = texAspect > aspect ? aspect / texAspect : 1.0f;
        float v = texAspect > aspect ? 1.0f : texAspect / aspect;
        Rect2f uv = new Rect2f((1.0f - u) / 2.0f, (1.0f - v) / 2.0f, u, v);
        pipeline.drawTexturedQuad(tex.getTextureId(), 0.0f, 0.0f, w, h, uv,
                new float[]{1.0f, 1.0f, 1.0f, alpha}, ColorMatrix4f.identity());
        // Abdunklung, damit heller Text auf dem Bild lesbar bleibt (höherer Kontrast).
        pipeline.drawRect(0.0f, 0.0f, w, h, 0.0f, 0.0f, 0.0f, 0.35f * alpha);
    }

    private static void drawCard(RenderPipeline2D pipeline, StartupFrame f, float x, float y, float w, float h,
                                 float radius, float alpha) {
        if (f.reduceTransparency()) {
            pipeline.drawRoundedRect(x, y, w, h, radius, new float[]{0.16f, 0.16f, 0.2f, alpha}, 1.0f,
                    new float[]{1.0f, 1.0f, 1.0f, 0.5f * alpha});
            return;
        }
        pipeline.drawRoundedRect(x, y, w, h, radius, new float[]{1.0f, 1.0f, 1.0f, 0.07f * alpha}, 1.0f,
                new float[]{1.0f, 1.0f, 1.0f, 0.14f * alpha});
        // Helle Oberkante des Materials.
        pipeline.drawRect(x + radius, y + 1.0f, Math.max(0.0f, w - 2.0f * radius), 1.0f,
                1.0f, 1.0f, 1.0f, 0.28f * alpha);
    }

    private static void drawLogo(RenderPipeline2D pipeline, TextureManager textures, String path, float x, float y,
                                 float size, float alpha) {
        if (textures == null) {
            return;
        }
        Texture tex = textures.loadTexture(path);
        if (tex == null || tex.getTextureId() == 0) {
            return;
        }
        pipeline.drawTexturedQuad(tex.getTextureId(), x, y, size, size, null,
                new float[]{1.0f, 1.0f, 1.0f, alpha}, ColorMatrix4f.identity());
    }

    private static void drawText(RenderPipeline2D pipeline, TextureManager textures, StyledTextLayout layout,
                                 float x, float y, float alpha, float blurRadius) {
        if (blurRadius > 0.75f) {
            // Materialisieren: Unschärfe, Skalierung und Deckkraft werden gemeinsam eingeblendet.
            float blurFactor = Math.min(1.0f, blurRadius / MAX_BLUR_RADIUS);
            float ghost = alpha * 0.2f * blurFactor;
            float d = blurRadius * 0.5f;
            layout.render(pipeline, textures, x - d, y - d, 0.0, -1, ghost);
            layout.render(pipeline, textures, x + d, y - d, 0.0, -1, ghost);
            layout.render(pipeline, textures, x - d, y + d, 0.0, -1, ghost);
            layout.render(pipeline, textures, x + d, y + d, 0.0, -1, ghost);
            layout.render(pipeline, textures, x, y, 0.0, -1, alpha * (1.0f - 0.6f * blurFactor));
            return;
        }
        layout.render(pipeline, textures, x, y, 0.0, -1, alpha);
    }

    private static StyledTextLayout layoutText(FontManager fonts, String text, float size, float trackingPx,
                                               float lineHeight, String colorHex) {
        String escaped = text.replace("{", "{{").replace("[", "[[");
        String tagged = "{k=" + String.format(Locale.ROOT, "%.3f", trackingPx) + "}" + escaped + "{/k}";
        return StyledTextLayout.layout(TextTagParser.parse(tagged), fonts, Float.POSITIVE_INFINITY, size,
                lineHeight, colorHex, true);
    }
}

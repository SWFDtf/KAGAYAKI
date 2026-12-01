package de.swfdtf.core;

import de.swfdtf.math.Rect2f;

import java.util.List;
import java.util.Objects;

/**
 * Safe-Area-Anbieter ({@code #5444}).
 *
 * <p>Beschreibt pro Geräteprofil (Querformat, physische Pixel) die System-Insets (Notch/Dynamic Island,
 * Kamera-Loch, Home-Indikator/Gestenleiste), die Bildschirm-Eckradien und die Ausschnitt-Rechtecke. Die Engine
 * rendert den logischen Canvas ({@code 1920×1080}) letterboxed in den Bildschirm; {@link #safeRectLogical()}
 * bildet den sicheren Bereich zurück in logische Koordinaten ab, und {@link #fit(Rect2f)} verschiebt bzw.
 * verkleinert UI-Anker (Textbox, Menüs) so, dass sie keinen unsicheren Bereich überlappen.
 * {@code AdvDialogueScreen} wendet einen als Service registrierten Anbieter automatisch an.</p>
 *
 * <p>Die Profilwerte (iPhone 15 Pro, Pixel 8) entsprechen den von iOS bzw. Android gemeldeten Insets im
 * Querformat, in Pixel umgerechnet (iOS {@code @3x}, Android {@code 2.625 dp→px}); Ausschnitte und Eckradien sind
 * auf ganze Pixel gerundete Näherungen.</p>
 */
public final class SafeAreaProvider {

    /** Plattformfamilie eines Profils. */
    public enum Platform {
        /** Desktop ohne Ausschnitte. */
        DESKTOP,
        /** Apple iOS. */
        IOS,
        /** Google Android. */
        ANDROID
    }

    /**
     * Abstände vom Bildschirmrand in physischen Pixeln.
     *
     * @param left   links
     * @param top    oben
     * @param right  rechts
     * @param bottom unten
     */
    public record Insets(float left, float top, float right, float bottom) {

        /** Keine Insets. */
        public static final Insets NONE = new Insets(0, 0, 0, 0);
    }

    /**
     * Geräteprofil im Querformat.
     *
     * @param id           Profil-ID
     * @param platform     Plattform
     * @param widthPx      Bildschirmbreite in Pixeln
     * @param heightPx     Bildschirmhöhe in Pixeln
     * @param systemInsets von der Plattform gemeldete Safe-Area-Insets
     * @param cornerRadius Radius der abgerundeten Bildschirmecken in Pixeln
     * @param cutouts      Ausschnitte (Notch, Dynamic Island, Kamera-Loch) in Pixeln
     */
    public record DeviceProfile(String id, Platform platform, int widthPx, int heightPx, Insets systemInsets,
                                float cornerRadius, List<Rect2f> cutouts) {

        /** Validiert und kopiert die Ausschnittliste. */
        public DeviceProfile {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(platform, "platform");
            Objects.requireNonNull(systemInsets, "systemInsets");
            if (widthPx <= 0 || heightPx <= 0) {
                throw new IllegalArgumentException("Bildschirmgröße muss positiv sein");
            }
            cutouts = List.copyOf(cutouts);
        }
    }

    /** Desktop-Monitor 1920×1080 ohne unsichere Bereiche. */
    public static final DeviceProfile DESKTOP_1080P = new DeviceProfile("desktop-1080p", Platform.DESKTOP,
            1920, 1080, Insets.NONE, 0.0f, List.of());

    /** iPhone 15 Pro quer (Dynamic Island links): 2556×1179 px, Insets 59/0/59/21 pt @3x. */
    public static final DeviceProfile IPHONE_15_PRO = new DeviceProfile("iphone-15-pro", Platform.IOS,
            2556, 1179, new Insets(177, 0, 177, 63), 165.0f,
            List.of(new Rect2f(33, 400, 111, 378)));

    /** Pixel 8 quer (Kamera-Loch links): 2400×1080 px, Cutout-Inset 132 px, Gestenleiste 63 px. */
    public static final DeviceProfile PIXEL_8 = new DeviceProfile("pixel-8", Platform.ANDROID,
            2400, 1080, new Insets(132, 0, 0, 63), 120.0f,
            List.of(new Rect2f(40, 500, 80, 80)));

    private final DeviceProfile profile;
    private final float logicalWidth;
    private final float logicalHeight;
    private final float scale;
    private final float offsetX;
    private final float offsetY;

    /**
     * Erzeugt einen Anbieter für den Standard-Canvas {@code 1920×1080}.
     *
     * @param profile Geräteprofil
     */
    public SafeAreaProvider(DeviceProfile profile) {
        this(profile, 1920.0f, 1080.0f);
    }

    /**
     * Erzeugt einen Anbieter.
     *
     * @param profile       Geräteprofil
     * @param logicalWidth  logische Canvas-Breite
     * @param logicalHeight logische Canvas-Höhe
     */
    public SafeAreaProvider(DeviceProfile profile, float logicalWidth, float logicalHeight) {
        this.profile = Objects.requireNonNull(profile, "profile");
        if (logicalWidth <= 0 || logicalHeight <= 0) {
            throw new IllegalArgumentException("Canvas-Größe muss positiv sein");
        }
        this.logicalWidth = logicalWidth;
        this.logicalHeight = logicalHeight;
        this.scale = Math.min(profile.widthPx() / logicalWidth, profile.heightPx() / logicalHeight);
        this.offsetX = (profile.widthPx() - logicalWidth * scale) * 0.5f;
        this.offsetY = (profile.heightPx() - logicalHeight * scale) * 0.5f;
    }

    /**
     * Liefert das Geräteprofil.
     *
     * @return Profil
     */
    public DeviceProfile profile() {
        return profile;
    }

    /**
     * Liefert das letterboxed Canvas-Rechteck in Bildschirmpixeln.
     *
     * @return Viewport
     */
    public Rect2f viewportPx() {
        return new Rect2f(offsetX, offsetY, logicalWidth * scale, logicalHeight * scale);
    }

    /**
     * Liefert den sicheren Bereich in Bildschirmpixeln: System-Insets, erweitert um alle Ausschnitte am
     * jeweiligen Rand, geschnitten mit dem Canvas-Viewport und so weit eingerückt, dass die Ecken des Rechtecks
     * innerhalb der abgerundeten Bildschirmecken liegen.
     *
     * @return sicheres Rechteck in Pixeln
     */
    public Rect2f safeRectPx() {
        Insets in = profile.systemInsets();
        float left = in.left();
        float top = in.top();
        float right = in.right();
        float bottom = in.bottom();
        float w = profile.widthPx();
        float h = profile.heightPx();
        for (Rect2f c : profile.cutouts()) {
            float toLeft = c.right();
            float toRight = w - c.x();
            float toTop = c.bottom();
            float toBottom = h - c.y();
            float min = Math.min(Math.min(toLeft, toRight), Math.min(toTop, toBottom));
            if (min == toLeft) {
                left = Math.max(left, toLeft);
            } else if (min == toRight) {
                right = Math.max(right, toRight);
            } else if (min == toTop) {
                top = Math.max(top, toTop);
            } else {
                bottom = Math.max(bottom, toBottom);
            }
        }
        // Nur der vom Canvas belegte Bereich zählt (Letterbox-Balken sind ohnehin leer).
        left = Math.max(left, offsetX);
        right = Math.max(right, offsetX);
        top = Math.max(top, offsetY);
        bottom = Math.max(bottom, offsetY);
        float r = profile.cornerRadius();
        if (r > 0.0f) {
            // Jede Rechteckecke muss im Rundungskreis der Bildschirmecke liegen; fehlt Abstand, rückt die
            // obere bzw. untere Kante minimal nach innen.
            top = Math.max(top, Math.max(verticalInsetForCorner(left, r), verticalInsetForCorner(right, r)));
            bottom = Math.max(bottom, Math.max(verticalInsetForCorner(left, r), verticalInsetForCorner(right, r)));
        }
        return new Rect2f(left, top, w - left - right, h - top - bottom);
    }

    /** Minimaler vertikaler Abstand, damit die Ecke bei horizontalem Abstand {@code inset} im Kreis liegt. */
    private static float verticalInsetForCorner(float inset, float r) {
        if (inset >= r) {
            return 0.0f;
        }
        float dx = r - inset;
        return r - (float) Math.sqrt(r * r - dx * dx);
    }

    /**
     * Liefert den sicheren Bereich in logischen Canvas-Koordinaten (geschnitten mit dem Canvas).
     *
     * @return sicheres Rechteck in logischen Koordinaten
     */
    public Rect2f safeRectLogical() {
        Rect2f px = safeRectPx();
        float x0 = Math.max(0.0f, (px.x() - offsetX) / scale);
        float y0 = Math.max(0.0f, (px.y() - offsetY) / scale);
        float x1 = Math.min(logicalWidth, (px.right() - offsetX) / scale);
        float y1 = Math.min(logicalHeight, (px.bottom() - offsetY) / scale);
        return new Rect2f(x0, y0, Math.max(0.0f, x1 - x0), Math.max(0.0f, y1 - y0));
    }

    /**
     * Bildet ein logisches Rechteck in Bildschirmpixel ab.
     *
     * @param logical logisches Rechteck
     * @return Rechteck in Pixeln
     */
    public Rect2f toDevicePx(Rect2f logical) {
        return new Rect2f(offsetX + logical.x() * scale, offsetY + logical.y() * scale,
                logical.width() * scale, logical.height() * scale);
    }

    /**
     * Verschiebt ein logisches UI-Rechteck minimal in den sicheren Bereich und verkleinert es nur, wenn es nicht
     * hineinpasst.
     *
     * @param logical gewünschtes Rechteck
     * @return angepasstes Rechteck
     */
    public Rect2f fit(Rect2f logical) {
        Rect2f safe = safeRectLogical();
        float w = Math.min(logical.width(), safe.width());
        float h = Math.min(logical.height(), safe.height());
        float x = Math.max(safe.x(), Math.min(logical.x(), safe.right() - w));
        float y = Math.max(safe.y(), Math.min(logical.y(), safe.bottom() - h));
        return new Rect2f(x, y, w, h);
    }

    /**
     * Prüft, ob ein logisches Rechteck einen unsicheren Bereich überlappt: System-Insets, Ausschnitte oder die
     * Außenseite einer abgerundeten Bildschirmecke.
     *
     * @param logical logisches Rechteck
     * @return {@code true} bei Überlappung
     */
    public boolean overlapsUnsafe(Rect2f logical) {
        Rect2f px = toDevicePx(logical);
        Insets in = profile.systemInsets();
        float w = profile.widthPx();
        float h = profile.heightPx();
        float eps = 0.01f;
        if (px.x() < in.left() - eps || px.y() < in.top() - eps
                || px.right() > w - in.right() + eps || px.bottom() > h - in.bottom() + eps) {
            return true;
        }
        for (Rect2f c : profile.cutouts()) {
            if (px.intersects(c)) {
                return true;
            }
        }
        float r = profile.cornerRadius();
        return r > 0.0f && (outsideCorner(px.x(), px.y(), r, r, r)
                || outsideCorner(px.right(), px.y(), w - r, r, r)
                || outsideCorner(px.x(), px.bottom(), r, h - r, r)
                || outsideCorner(px.right(), px.bottom(), w - r, h - r, r));
    }

    /** Liegt der Punkt im Eckquadrat, aber außerhalb des Rundungskreises um ({@code cx}, {@code cy})? */
    private boolean outsideCorner(float x, float y, float cx, float cy, float r) {
        boolean inCornerX = cx <= r ? x < cx : x > cx;
        boolean inCornerY = cy <= r ? y < cy : y > cy;
        if (!inCornerX || !inCornerY) {
            return false;
        }
        float dx = x - cx;
        float dy = y - cy;
        return dx * dx + dy * dy > r * r + 0.01f;
    }
}

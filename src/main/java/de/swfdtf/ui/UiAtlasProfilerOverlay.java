package de.swfdtf.ui;

import de.swfdtf.graphics.DynamicTextureAtlas;
import de.swfdtf.graphics.FontAtlas;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.graphics.Texture;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Debug-Minikarte der UI-Texturen und Glyphen-Seiten ({@code #1993}, Entwicklungsmodus, {@code Shift+F11}). Seiten ab
 * mehr als 85 % Belegung werden mit freiem Rest, größtem freien Block und Verdrängungs-Zahlen gemeldet.
 */
public final class UiAtlasProfilerOverlay extends Screen {

    /** Name in der Screen-Registry. */
    public static final String SCREEN_NAME = "atlas_profiler";
    /** Belegung, ab der gemeldet wird. */
    public static final double WARN_OCCUPANCY = 0.85;

    private static final int CELLS = 64;

    /**
     * Auswertung einer Atlas-Seite.
     *
     * @param name        Seite
     * @param width       Breite
     * @param height      Höhe
     * @param used        belegte Rechtecke
     * @param occupancy   belegter Anteil
     * @param largestFree Fläche des größten freien Blocks in Pixeln
     */
    public record Page(String name, int width, int height, List<Rect2f> used, double occupancy, long largestFree) {

        /**
         * Anteil der freien Fläche, der nicht im größten Block liegt.
         *
         * @return {@code [0, 1]}
         */
        public double fragmentation() {
            double free = width * (double) height * (1.0 - occupancy);
            return free <= 0.0 ? 0.0 : Math.max(0.0, 1.0 - largestFree / free);
        }
    }

    private final FontManager fonts;
    private final TextureManager textures;
    private final Map<String, DynamicTextureAtlas> atlases = new LinkedHashMap<>();
    private final TextWidget report = new TextWidget("");
    private List<Page> pages = List.of();
    private double age;

    /**
     * Erzeugt den Profiler.
     *
     * @param fonts    Schriften (Glyphen-Seiten) oder {@code null}
     * @param textures Texturen oder {@code null}
     */
    public UiAtlasProfilerOverlay(FontManager fonts, TextureManager textures) {
        super(SCREEN_NAME, SceneLayer.Z_INSPECTOR, false);
        this.fonts = fonts;
        this.textures = textures;
        report.setFontSize(15.0f).setColorHex(ThemePalette.TEXT_PRIMARY);
        Frame card = new Frame();
        card.setBackgroundColorHex(ThemePalette.PANEL_SURFACE).setPadding(12.0f);
        card.addChild(report);
        Fixed root = new Fixed();
        root.addChildAt(card, 1180.0f, 40.0f, 720.0f, 420.0f);
        root.addChildAt(new MiniMap(), 1180.0f, 470.0f, 720.0f, 560.0f);
        setRoot(root);
        setVisible(false);
    }

    /**
     * Meldet einen weiteren Texturatlas an.
     *
     * @param name  Anzeigename
     * @param atlas Atlas
     */
    public void register(String name, DynamicTextureAtlas atlas) {
        atlases.put(Objects.requireNonNull(name), Objects.requireNonNull(atlas));
    }

    /**
     * Wertet eine Seite aus.
     *
     * @param name   Seite
     * @param width  Breite
     * @param height Höhe
     * @param used   belegte, sich nicht überlappende Rechtecke
     * @return Auswertung
     */
    public static Page analyze(String name, int width, int height, List<Rect2f> used) {
        double area = 0.0;
        boolean[][] taken = new boolean[CELLS][CELLS];
        float cw = width / (float) CELLS;
        float ch = height / (float) CELLS;
        for (Rect2f r : used) {
            area += r.width() * (double) r.height();
            for (int y = (int) (r.y() / ch); y < Math.min(CELLS, Math.ceil(r.bottom() / ch)); y++) {
                for (int x = (int) (r.x() / cw); x < Math.min(CELLS, Math.ceil(r.right() / cw)); x++) {
                    taken[y][x] = true;
                }
            }
        }
        // Größtes freies Rechteck im Raster: Histogramm je Zeile.
        int[] column = new int[CELLS];
        int best = 0;
        for (int y = 0; y < CELLS; y++) {
            for (int x = 0; x < CELLS; x++) {
                column[x] = taken[y][x] ? 0 : column[x] + 1;
            }
            for (int x = 0; x < CELLS; x++) {
                int height0 = column[x];
                for (int x1 = x; x1 < CELLS && height0 > 0; x1++) {
                    height0 = Math.min(height0, column[x1]);
                    best = Math.max(best, height0 * (x1 - x + 1));
                }
            }
        }
        return new Page(name, width, height, List.copyOf(used), area / (width * (double) height),
                (long) (best * cw * ch));
    }

    /**
     * Sammelt alle Seiten neu und baut den Bericht.
     *
     * @return Bericht
     */
    public String refresh() {
        List<Page> found = new ArrayList<>();
        if (fonts != null) {
            fonts.cachedAtlases().forEach((name, atlas) -> found.add(glyphPage(name, atlas)));
        }
        atlases.forEach((name, atlas) -> found.add(analyze(name, atlas.getAtlasWidth(), atlas.getAtlasHeight(),
                atlas.regions().stream()
                        .map(r -> new Rect2f(r.x(), r.y(), r.width(), r.height())).toList())));
        pages = found;
        long evictions = textures == null ? 0 : textures.getEvictionCount();
        long evicted = textures == null ? 0 : textures.getEvictedBytes();
        StringBuilder out = new StringBuilder();
        out.append(String.format(Locale.ROOT, "Texturen: %d, %d KiB; verdrängt: %d (%d KiB)%n",
                textures == null ? 0 : textures.getCacheSize(),
                textures == null ? 0 : textures.getCurrentMemoryBytes() / 1024, evictions, evicted / 1024));
        for (Page p : pages) {
            out.append(String.format(Locale.ROOT, "%s %dx%d: %.0f %% belegt%n", p.name(), p.width(), p.height(),
                    p.occupancy() * 100));
            if (p.occupancy() > WARN_OCCUPANCY) {
                out.append(String.format(Locale.ROOT, "  WARNUNG fragmentiert: frei %d px, größter Block %d px "
                                + "(%.0f %% zerstückelt); verdrängt: %d Texturen, %d Bytes%n",
                        Math.round(p.width() * p.height() * (1 - p.occupancy())), p.largestFree(),
                        p.fragmentation() * 100, evictions, evicted));
            }
        }
        report.setText(out.toString());
        return out.toString();
    }

    private static Page glyphPage(String name, FontAtlas atlas) {
        return analyze("Glyphen " + name, atlas.getAtlasWidth(), atlas.getAtlasHeight(), atlas.glyphRects());
    }

    /**
     * Seiten des letzten {@link #refresh()}.
     *
     * @return Seiten
     */
    public List<Page> pages() {
        return List.copyOf(pages);
    }

    @Override
    public void onShow() {
        refresh();
    }

    @Override
    public void update(double dt) {
        age += dt;
        if (age >= 0.5) {
            age = 0.0;
            refresh();
        }
        super.update(dt);
    }

    private final class MiniMap extends UiNode {
        private static final float TILE = 170.0f;

        @Override
        protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                double elapsedSeconds) {
            if (!UiRenderSupport.isPipelineReady(pipeline)) {
                return;
            }
            Rect2f b = getBounds();
            int i = 0;
            for (Page p : pages) {
                float x = b.x() + (i % 4) * (TILE + 8);
                float y = b.y() + (i / 4) * (TILE + 8);
                i++;
                float scale = TILE / Math.max(p.width(), p.height());
                boolean warn = p.occupancy() > WARN_OCCUPANCY;
                pipeline.drawRect(x, y, p.width() * scale, p.height() * scale,
                        ThemePalette.premultipliedRgba(warn ? ThemePalette.ERROR : ThemePalette.ELEVATED, 0.9f));
                for (Rect2f r : p.used()) {
                    pipeline.drawRect(x + r.x() * scale, y + r.y() * scale, r.width() * scale, r.height() * scale,
                            ThemePalette.premultipliedRgba(ThemePalette.ACCENT_IDLE, 1.0f));
                }
            }
            if (textureManager != null) {
                // Einzeltexturen als Vorschaubilder hinter den Seiten.
                for (Texture texture : textureManager.cachedTextures().values()) {
                    float x = b.x() + (i % 4) * (TILE + 8);
                    float y = b.y() + (i / 4) * (TILE + 8);
                    i++;
                    pipeline.drawTexturedQuad(texture.getTextureId(), x, y, TILE, TILE);
                }
            }
        }
    }
}

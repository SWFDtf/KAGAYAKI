package de.swfdtf.tools;

import de.swfdtf.graphics.Texture;
import de.swfdtf.math.Rect2f;
import de.swfdtf.ui.TextWidget;
import de.swfdtf.ui.ThemePalette;
import de.swfdtf.ui.UiNode;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Flächenproportionale Darstellung des Texturspeichers; ein Klick selektiert das Asset im Browser und bietet das
 * Verkleinern an ({@code #1285}).
 */
public final class VramTreemap extends UiNode {

    /**
     * Eine Textur.
     *
     * @param asset         Asset-Pfad
     * @param bytes         belegter GPU-Speicher
     * @param format        Pixelformat
     * @param mipmapped     mit Mipmaps
     * @param lastUsedNanos letzte Verwendung
     */
    public record Entry(String asset, long bytes, String format, boolean mipmapped, long lastUsedNanos) {
        /**
         * Aus einer geladenen Textur.
         *
         * @param texture Textur; ihr Name ist der Asset-Pfad
         * @return Eintrag
         */
        public static Entry of(Texture texture) {
            return new Entry(texture.getName(), texture.getEstimatedMemoryBytes(), "RGBA8",
                    texture.isMipmapsEnabled(), texture.getLastUsedNanos());
        }
    }

    /**
     * Ein platzierter Block.
     *
     * @param entry Textur
     * @param area  Rechteck
     */
    public record Block(Entry entry, Rect2f area) {
    }

    private final AssetBrowserView browser;
    private final Consumer<String> downscale;
    private final TextWidget downscaleButton = new TextWidget("Verkleinern");
    private List<Entry> entries = List.of();
    private List<Block> blocks = List.of();
    private String selected;

    /**
     * Erzeugt die Treemap.
     *
     * @param browser   Asset-Browser für die Selektion
     * @param downscale Aktion, z. B. {@link AssetBatchProcessor.Operation#HALVE} auf dem Pfad
     */
    public VramTreemap(AssetBrowserView browser, Consumer<String> downscale) {
        this.browser = browser;
        this.downscale = downscale;
        downscaleButton.setBackgroundColorHex(ThemePalette.ACCENT_IDLE);
        downscaleButton.setVisible(false);
    }

    /**
     * Zeigt die Texturen.
     *
     * @param textures Einträge
     */
    public void show(List<Entry> textures) {
        entries = textures.stream().filter(e -> e.bytes() > 0)
                .sorted(Comparator.comparingLong(Entry::bytes).reversed()).toList();
        layout(getBounds());
    }

    /**
     * Platzierte Blöcke.
     *
     * @return Blöcke
     */
    public List<Block> blocks() {
        return blocks;
    }

    @Override
    public void layout(Rect2f resolvedBounds) {
        super.layout(resolvedBounds);
        Rect2f area = getContentBounds();
        List<Block> placed = new ArrayList<>();
        split(entries, area.x(), area.y(), area.width(), Math.max(0, area.height() - 24.0f), placed);
        blocks = List.copyOf(placed);
        while (!getChildren().isEmpty()) {
            removeChild(getChildren().get(0));
        }
        for (Block block : blocks) {
            Entry e = block.entry();
            TextWidget label = new TextWidget(String.format(Locale.ROOT, "%s %.1f MiB %s%s", e.asset(),
                    e.bytes() / 1048576.0, e.format(), e.mipmapped() ? " mip" : ""));
            label.setBackgroundColorHex(
                    e.asset().equals(selected) ? ThemePalette.ACTIVE_SELECTED : ThemePalette.PANEL_SURFACE);
            label.setBorderColorHex(ThemePalette.BORDER);
            label.setBorderThickness(1.0f);
            addChild(label);
            label.layout(block.area());
        }
        addChild(downscaleButton);
        downscaleButton.layout(new Rect2f(area.x(), area.y() + area.height() - 24.0f, 140.0f, 24.0f));
    }

    private static void split(List<Entry> list, float x, float y, float w, float h, List<Block> out) {
        if (list.isEmpty()) {
            return;
        }
        if (list.size() == 1) {
            out.add(new Block(list.get(0), new Rect2f(x, y, w, h)));
            return;
        }
        long total = list.stream().mapToLong(Entry::bytes).sum();
        int cut = 1;
        long first = list.get(0).bytes();
        while (cut < list.size() - 1 && first + list.get(cut).bytes() <= total / 2) {
            first += list.get(cut++).bytes();
        }
        float share = (float) (first / (double) total);
        boolean wide = w >= h;
        split(list.subList(0, cut), x, y, wide ? w * share : w, wide ? h : h * share, out);
        split(list.subList(cut, list.size()), wide ? x + w * share : x, wide ? y : y + h * share,
                wide ? w * (1 - share) : w, wide ? h : h * (1 - share), out);
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        if (selected != null && downscaleButton.getBounds().contains(lx, ly)) {
            downscale.accept(selected);
            return true;
        }
        for (Block block : blocks) {
            if (block.area().contains(lx, ly)) {
                selected = block.entry().asset();
                browser.select(selected);
                downscaleButton.setVisible(true);
                layout(getBounds());
                return true;
            }
        }
        return false;
    }
}

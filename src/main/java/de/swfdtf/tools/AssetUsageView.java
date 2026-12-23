package de.swfdtf.tools;

import de.swfdtf.math.Rect2f;
import de.swfdtf.ui.TextWidget;
import de.swfdtf.ui.UiNode;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/** Inspektor-Liste {@code Used By}; ein Klick meldet die Fundstelle zum Springen ({@code #1279}). */
public final class AssetUsageView extends UiNode {

    /** Zeilenhöhe. */
    public static final float ROW_HEIGHT = 22.0f;

    private final Consumer<AssetUsageIndex.Usage> onJump;
    private List<AssetUsageIndex.Usage> usages = List.of();

    /**
     * Erzeugt die Liste.
     *
     * @param onJump Sprungziel, z. B. {@code u -> studio.openSearchMatch(u.match(root))}
     */
    public AssetUsageView(Consumer<AssetUsageIndex.Usage> onJump) {
        this.onJump = Objects.requireNonNull(onJump, "onJump");
    }

    /**
     * Zeigt die Verwendungen.
     *
     * @param list Verwendungen
     */
    public void show(List<AssetUsageIndex.Usage> list) {
        usages = List.copyOf(list);
        while (!getChildren().isEmpty()) {
            removeChild(getChildren().get(0));
        }
        usages.forEach(u -> addChild(new TextWidget(u.kind() + " " + u.owner() + " — " + u.file() + ":" + u.line())));
        layout(getBounds());
    }

    @Override
    public void layout(Rect2f resolvedBounds) {
        super.layout(resolvedBounds);
        Rect2f area = getContentBounds();
        for (int i = 0; i < getChildren().size(); i++) {
            getChildren().get(i).layout(
                    new Rect2f(area.x(), area.y() + i * ROW_HEIGHT, area.width(), ROW_HEIGHT));
        }
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        int row = (int) Math.floor((ly - getContentBounds().y()) / ROW_HEIGHT);
        if (row < 0 || row >= usages.size()) {
            return false;
        }
        onJump.accept(usages.get(row));
        return true;
    }
}

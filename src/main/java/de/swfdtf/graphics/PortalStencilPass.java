package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;

import java.util.List;

/**
 * Stencil- und Tiefenpuffer-Maskierung für rekursives Portal-Rendering ({@code #3844}).
 *
 * <p>Je Rekursionsstufe {@code d} (Stencil-Wert des umgebenden Sektors) laufen vier Schritte mit demselben
 * Portal-Rechteck: {@link Phase#MARK_PORTAL} erhöht den Stencil innerhalb des sichtbaren Portals auf {@code d + 1};
 * {@link Phase#CLEAR_DEPTH} setzt dort die Tiefe auf die Fernebene zurück; {@link Phase#DRAW_SECTOR} zeichnet den
 * dahinterliegenden Sektor nur innerhalb der Maske; {@link Phase#RESTORE_DEPTH} schreibt die Portal-Tiefe zurück und
 * senkt den Stencil wieder auf {@code d}, damit die Außenwelt korrekt verdeckt bleibt.</p>
 */
public final class PortalStencilPass {

    /** Schritte einer Rekursionsstufe. */
    public enum Phase {
        /** Portal-Quad zeichnen: Stencil {@code d → d + 1}, nur wo es nicht verdeckt ist. */
        MARK_PORTAL,
        /** Portal-Quad auf Fernebene zeichnen: Tiefe in der Maske zurücksetzen. */
        CLEAR_DEPTH,
        /** Meshes des Sektors zeichnen, Test {@code stencil == d + 1}. */
        DRAW_SECTOR,
        /** Portal-Quad mit echter Tiefe zeichnen: Tiefe sichern, Stencil {@code d + 1 → d}. */
        RESTORE_DEPTH
    }

    /**
     * Ein Render-Zustand.
     *
     * @param phase         Schritt
     * @param colorWrite    ob Farbe geschrieben wird
     * @param depthWrite    ob Tiefe geschrieben wird
     * @param depthFunc     GL-Tiefenvergleich
     * @param stencilRef    Referenzwert des Stencil-Tests ({@code EQUAL})
     * @param stencilOpPass Stencil-Operation bei bestandenem Test ({@code GL_KEEP}, {@code GL_INCR}, {@code GL_DECR})
     */
    public record Step(Phase phase, boolean colorWrite, boolean depthWrite, int depthFunc, int stencilRef,
                       int stencilOpPass) {
    }

    private PortalStencilPass() {
    }

    /**
     * Liefert die vier Zustände einer Rekursionsstufe.
     *
     * @param depth Stencil-Wert des umgebenden Sektors (Kamera-Sektor = 0)
     * @return Schritte in Zeichenreihenfolge
     * @throws IllegalArgumentException wenn {@code depth} negativ ist oder {@code 254} überschreitet
     */
    public static List<Step> steps(int depth) {
        if (depth < 0 || depth > 254) {
            throw new IllegalArgumentException("depth muss in 0..254 liegen: " + depth);
        }
        return List.of(
                new Step(Phase.MARK_PORTAL, false, false, GL11.GL_LEQUAL, depth, GL11.GL_INCR),
                new Step(Phase.CLEAR_DEPTH, false, true, GL11.GL_ALWAYS, depth + 1, GL11.GL_KEEP),
                new Step(Phase.DRAW_SECTOR, true, true, GL11.GL_LESS, depth + 1, GL11.GL_KEEP),
                new Step(Phase.RESTORE_DEPTH, false, true, GL11.GL_ALWAYS, depth + 1, GL11.GL_DECR));
    }

    /**
     * Setzt den Zustand im aktuellen GL-Kontext (Stencil-Test wird eingeschaltet).
     *
     * @param step Zustand
     */
    public static void apply(Step step) {
        GL11.glEnable(GL11.GL_STENCIL_TEST);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glColorMask(step.colorWrite(), step.colorWrite(), step.colorWrite(), step.colorWrite());
        GL11.glDepthMask(step.depthWrite());
        GL11.glDepthFunc(step.depthFunc());
        GL11.glStencilFunc(GL11.GL_EQUAL, step.stencilRef(), 0xFF);
        GL11.glStencilOp(GL11.GL_KEEP, GL11.GL_KEEP, step.stencilOpPass());
    }

    /** Stellt Farb-/Tiefenmaske zurück und schaltet den Stencil-Test aus. */
    public static void reset() {
        GL11.glDisable(GL11.GL_STENCIL_TEST);
        GL11.glColorMask(true, true, true, true);
        GL11.glDepthMask(true);
        GL11.glDepthFunc(GL11.GL_LESS);
    }
}

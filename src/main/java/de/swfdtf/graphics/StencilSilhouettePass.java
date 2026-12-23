package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;

/**
 * Stencil-Zustände für Röntgen-Silhouetten ({@code #1693}); Raumfenster übernehmen {@link PortalStencilPass}
 * und {@link PortalRenderPass}.
 *
 * <p>Ablauf: Verdecker mit {@link #markOccluder} zeichnen (schreibt die Referenz), dann die Figur im
 * Silhouettenzustand <em>vor</em> ihrem normalen Draw zeichnen. Farbe entsteht nur, wo der Tiefentest
 * fehlschlägt ({@code GL_GREATER}, ohne Tiefenschreiben) und die Referenz übereinstimmt. Genutzt wird nur
 * {@link #MASK}, damit die Portal-Zähler in den unteren Bits unberührt bleiben.</p>
 */
public final class StencilSilhouettePass {

    /** Stencil-Bits der Silhouettenmasken (obere vier). */
    public static final int MASK = 0xF0;

    private StencilSilhouettePass() {
    }

    /**
     * Zustand für Verdecker: Tiefe normal, Referenz in die Silhouettenbits.
     *
     * @param stencilRef Referenz in den Bits von {@link #MASK}
     */
    public static void markOccluder(int stencilRef) {
        check(stencilRef);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glEnable(GL11.GL_STENCIL_TEST);
        GL11.glDepthFunc(GL11.GL_LESS);
        GL11.glDepthMask(true);
        GL11.glStencilMask(MASK);
        GL11.glStencilFunc(GL11.GL_ALWAYS, stencilRef, MASK);
        GL11.glStencilOp(GL11.GL_KEEP, GL11.GL_KEEP, GL11.GL_REPLACE);
    }

    /**
     * Zustand für die Silhouette: nur verdeckte Fragmente über passenden Verdeckern.
     *
     * @param stencilRef gesuchte Referenz
     */
    public static void drawSilhouette(int stencilRef) {
        check(stencilRef);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glEnable(GL11.GL_STENCIL_TEST);
        GL11.glDepthFunc(GL11.GL_GEQUAL);
        GL11.glDepthMask(false);
        GL11.glStencilMask(0);
        GL11.glStencilFunc(GL11.GL_EQUAL, stencilRef, MASK);
        GL11.glStencilOp(GL11.GL_KEEP, GL11.GL_KEEP, GL11.GL_KEEP);
    }

    /** Stellt den Normalzustand wieder her (Stencil aus, {@code GL_LESS}, Tiefe schreibbar). */
    public static void end() {
        GL11.glStencilMask(0xFF);
        GL11.glDisable(GL11.GL_STENCIL_TEST);
        GL11.glDepthFunc(GL11.GL_LESS);
        GL11.glDepthMask(true);
    }

    private static void check(int stencilRef) {
        if (stencilRef == 0 || (stencilRef & ~MASK) != 0) {
            throw new IllegalArgumentException("Referenz muss in den oberen vier Bits liegen");
        }
    }
}

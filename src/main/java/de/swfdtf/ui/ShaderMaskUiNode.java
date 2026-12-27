package de.swfdtf.ui;

import de.swfdtf.graphics.UiLayerPass;

/**
 * Weiche Schnittmaske für Widgets ({@code #1949}), z. B. ausgefranste Pergamentkanten: der Rotkanal einer
 * Graustufen- oder Radial-Wipe-Textur, auf die Fläche gestreckt, gibt die Deckkraft des Teilbaums an.
 */
public final class ShaderMaskUiNode extends UiShaderEffectNode {

    private int maskTexture;

    /**
     * Erzeugt die Maske.
     *
     * @param maskTexture GL-Textur mit linearem Filter; Zeile 0 ist oben
     */
    public ShaderMaskUiNode(int maskTexture) {
        super(UiLayerPass.Effect.MASK, () -> false);
        this.maskTexture = maskTexture;
    }

    /**
     * Wechselt die Maske, etwa je Bild eines Wipes.
     *
     * @param texture GL-Textur
     */
    public void setMaskTexture(int texture) {
        this.maskTexture = texture;
    }

    @Override
    protected int maskTexture() {
        return maskTexture;
    }
}

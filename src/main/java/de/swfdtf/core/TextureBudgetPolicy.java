package de.swfdtf.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Texturbudget-Richtlinie ({@code #5483}): Wählt pro Textur die Mip-Stufe, damit die größere
 * Kantenlänge das Geräte-Limit nicht überschreitet. Verkleinerungen werden protokolliert
 * ({@link #downscaledAssets()}).
 *
 * <p>Die Richtlinie lädt keine Pixel; sie berechnet nur Zielgrößen. Der Aufrufer wendet die
 * Mip-Stufe beim Laden an.</p>
 */
public final class TextureBudgetPolicy {

    private final int maxDimension;
    private final List<Decision> downscaled = new ArrayList<>();

    /**
     * Erzeugt eine Richtlinie für ein Geräte-Limit.
     *
     * @param maxDimension größte zulässige Kantenlänge in Pixeln, mindestens {@code 1}
     * @throws IllegalArgumentException wenn {@code maxDimension} kleiner als {@code 1} ist
     */
    public TextureBudgetPolicy(int maxDimension) {
        if (maxDimension < 1) {
            throw new IllegalArgumentException("maxDimension muss >= 1 sein: " + maxDimension);
        }
        this.maxDimension = maxDimension;
    }

    /**
     * Berechnet die Zielgröße einer Textur und protokolliert Verkleinerungen.
     *
     * @param assetId Asset-Kennung für das Protokoll
     * @param width   Quellbreite in Pixeln, mindestens {@code 1}
     * @param height  Quellhöhe in Pixeln, mindestens {@code 1}
     * @return Entscheidung mit Zielgröße und Mip-Stufe
     * @throws IllegalArgumentException bei Größen unterhalb von {@code 1}
     */
    public Decision plan(String assetId, int width, int height) {
        Objects.requireNonNull(assetId, "assetId");
        if (width < 1 || height < 1) {
            throw new IllegalArgumentException("Texturgröße muss >= 1 sein: " + width + "x" + height);
        }
        int w = width;
        int h = height;
        int mipSkip = 0;
        while (Math.max(w, h) > maxDimension) {
            w = Math.max(1, w / 2);
            h = Math.max(1, h / 2);
            mipSkip++;
        }
        Decision decision = new Decision(assetId, width, height, w, h, mipSkip);
        if (decision.downscaled()) {
            downscaled.add(decision);
        }
        return decision;
    }

    /**
     * Liefert alle bisher verkleinerten Assets in Aufrufreihenfolge.
     *
     * @return unveränderliche Protokollliste
     */
    public List<Decision> downscaledAssets() {
        return Collections.unmodifiableList(downscaled);
    }

    /**
     * Ergebnis einer Budgetprüfung für eine Textur.
     *
     * @param assetId      Asset-Kennung
     * @param sourceWidth  Quellbreite
     * @param sourceHeight Quellhöhe
     * @param targetWidth  Zielbreite nach Mip-Auswahl
     * @param targetHeight Zielhöhe nach Mip-Auswahl
     * @param mipSkip      Anzahl übersprungener Mip-Stufen, {@code 0} wenn unverändert
     */
    public record Decision(
            String assetId,
            int sourceWidth,
            int sourceHeight,
            int targetWidth,
            int targetHeight,
            int mipSkip) {

        /**
         * Gibt an, ob die Textur verkleinert wurde.
         *
         * @return {@code true} bei {@code mipSkip > 0}
         */
        public boolean downscaled() {
            return mipSkip > 0;
        }
    }
}

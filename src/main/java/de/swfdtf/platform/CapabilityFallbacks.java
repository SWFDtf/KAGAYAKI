package de.swfdtf.platform;

import de.swfdtf.core.InMemoryVfsSource;
import de.swfdtf.core.RenderDevice;
import de.swfdtf.core.RenderTargetFormat;
import de.swfdtf.core.VfsSource;

import java.util.Set;

/**
 * Leitet aus einer {@link PlatformCapabilities}-Matrix ab, wie Engine-Systeme nicht unterstützte Merkmale
 * abschalten, ohne abzustürzen ({@code #5425}).
 *
 * <ul>
 *   <li>kein Multithreading → {@link CooperativePlatformThreads} statt Worker-Pool</li>
 *   <li>keine Float-Render-Targets → HDR-Puffer in {@code RGBA8}</li>
 *   <li>kein Schreibzugriff → Saves in einen {@link InMemoryVfsSource} (Sitzungsdauer)</li>
 *   <li>kein Cursor → Cursor bleibt aus, UI nutzt Touch-/Gamepad-Fokus</li>
 *   <li>kleine maximale Texturgröße → Mip-Stufen werden beim Laden übersprungen</li>
 * </ul>
 */
public final class CapabilityFallbacks {

    private final PlatformCapabilities capabilities;

    /**
     * Erzeugt die Fallback-Logik.
     *
     * @param capabilities Fähigkeitsmatrix
     */
    public CapabilityFallbacks(PlatformCapabilities capabilities) {
        this.capabilities = capabilities;
    }

    /**
     * Zugrunde liegende Matrix.
     *
     * @return Fähigkeiten
     */
    public PlatformCapabilities capabilities() {
        return capabilities;
    }

    /**
     * Abgeschaltete Merkmale.
     *
     * @return fehlende Merkmale
     */
    public Set<PlatformCapabilities.Feature> disabledFeatures() {
        return capabilities.missingFeatures();
    }

    /**
     * Thread-Dienst passend zur Matrix.
     *
     * @param requestedWorkers gewünschte Worker-Anzahl (mindestens 1)
     * @param namePrefix       Thread-Namenspräfix
     * @return Worker-Pool oder kooperativer Dienst
     */
    public PlatformThreads threads(int requestedWorkers, String namePrefix) {
        if (!capabilities.multithreading()) {
            return new CooperativePlatformThreads();
        }
        return new WorkerPlatformThreads(Math.max(1, requestedWorkers), namePrefix);
    }

    /**
     * Format für HDR-Zwischenpuffer.
     *
     * @param device Render-Gerät
     * @return {@code RGBA16F}, wenn Matrix und Gerät es erlauben, sonst {@code RGBA8}
     */
    public RenderTargetFormat hdrFormat(RenderDevice device) {
        if (capabilities.floatRenderTargets() && device.supportsRenderTargetFormat(RenderTargetFormat.RGBA16F)) {
            return RenderTargetFormat.RGBA16F;
        }
        return RenderTargetFormat.RGBA8;
    }

    /**
     * Speicherziel für Spielstände.
     *
     * @param persistent persistente Quelle (z. B. {@code user://})
     * @return die persistente Quelle oder ein flüchtiger Speicher, wenn kein Schreibzugriff besteht
     */
    public VfsSource saveStorage(VfsSource persistent) {
        if (capabilities.writableStorage() && persistent.writable()) {
            return persistent;
        }
        return new InMemoryVfsSource("volatile-saves");
    }

    /**
     * Setzt die Cursor-Sichtbarkeit nur, wenn ein Cursor existiert.
     *
     * @param window  Fenster
     * @param visible gewünschte Sichtbarkeit
     * @return tatsächliche Sichtbarkeit
     */
    public boolean applyCursor(PlatformWindow window, boolean visible) {
        if (!capabilities.cursor()) {
            return window.setCursorVisible(false);
        }
        return window.setCursorVisible(visible);
    }

    /**
     * Anzahl der Mip-Stufen, die beim Laden einer Textur übersprungen werden, damit sie in
     * {@link PlatformCapabilities#maxTextureSize()} passt.
     *
     * @param width  Breite der Basisstufe
     * @param height Höhe der Basisstufe
     * @return übersprungene Stufen ({@code 0}, wenn die Textur passt)
     */
    public int textureLevelsToSkip(int width, int height) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Texturgröße muss > 0 sein");
        }
        int skip = 0;
        int edge = Math.max(width, height);
        while (edge > capabilities.maxTextureSize()) {
            edge = (edge + 1) / 2;
            skip++;
        }
        return skip;
    }
}

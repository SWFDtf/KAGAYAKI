package de.swfdtf.graphics;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Retro-PS1-Schalter ({@code #1769}, CPU-Modell): Vertex-Grid-Quantisierung und affine UV-Projektion, global oder
 * pro Material aktivierbar. Ist der Modus aus, liefern alle Funktionen die unveränderten Eingaben zurück, sodass
 * sich das Abschalten rückstandslos auswirkt.
 */
public final class Ps1RetroMode {

    private boolean globalEnabled;
    private final Map<String, Boolean> materialOverrides = new HashMap<>();

    /** Erzeugt einen Schalter ohne aktive Übersteuerungen; der Modus ist zunächst aus. */
    public Ps1RetroMode() {
    }

    /**
     * Setzt den globalen Schalter (z. B. aus einem Kamera-Post-Preset).
     *
     * @param enabled {@code true}, um den Retro-Modus global zu aktivieren
     */
    public void setGlobalEnabled(boolean enabled) {
        this.globalEnabled = enabled;
    }

    /**
     * Liefert den globalen Schalter.
     *
     * @return {@code true}, wenn der globale Retro-Modus aktiv ist
     */
    public boolean isGlobalEnabled() {
        return globalEnabled;
    }

    /**
     * Setzt oder entfernt eine materialspezifische Übersteuerung.
     *
     * @param materialId Materialkennung
     * @param enabled    Übersteuerung; {@code null} entfernt sie
     * @throws NullPointerException wenn {@code materialId} {@code null} ist
     */
    public void setMaterialOverride(String materialId, Boolean enabled) {
        Objects.requireNonNull(materialId, "materialId");
        if (enabled == null) {
            materialOverrides.remove(materialId);
        } else {
            materialOverrides.put(materialId, enabled);
        }
    }

    /**
     * Prüft, ob der Retro-Modus für ein Material wirkt: Materialübersteuerung, sonst der globale Schalter.
     *
     * @param materialId Materialkennung
     * @return {@code true}, wenn der Retro-Modus wirkt
     */
    public boolean isEnabledFor(String materialId) {
        Boolean override = materialOverrides.get(materialId);
        return override != null ? override : globalEnabled;
    }

    /**
     * Quantisiert eine Vertex-Position auf das Raster, sofern der Modus für das Material aktiv ist.
     *
     * @param materialId Materialkennung
     * @param value      Koordinate
     * @param step       Rasterschritt ({@code > 0})
     * @return quantisierte Koordinate, oder {@code value} unverändert wenn der Modus aus ist
     */
    public double snapCoordinate(String materialId, double value, double step) {
        if (!(step > 0.0)) {
            throw new IllegalArgumentException("step must be > 0, was: " + step);
        }
        if (!isEnabledFor(materialId)) {
            return value;
        }
        return Math.floor(value / step + 0.5) * step;
    }

    /**
     * Interpoliert eine UV-Koordinate zwischen zwei Eckpunkten. Im Retro-Modus affin (ohne Perspektivkorrektur),
     * sonst perspektivisch korrekt mit den Gewichten {@code uv/w} und {@code 1/w}.
     *
     * @param materialId Materialkennung
     * @param uv0        UV am Startpunkt
     * @param w0         Clip-W am Startpunkt ({@code > 0})
     * @param uv1        UV am Endpunkt
     * @param w1         Clip-W am Endpunkt ({@code > 0})
     * @param t          Interpolationsfaktor in {@code [0, 1]}
     * @return interpolierte UV-Koordinate
     */
    public double interpolateUv(String materialId, double uv0, double w0, double uv1, double w1, double t) {
        if (isEnabledFor(materialId)) {
            return uv0 + (uv1 - uv0) * t;
        }
        double invW = (1.0 - t) / w0 + t / w1;
        return ((1.0 - t) * uv0 / w0 + t * uv1 / w1) / invW;
    }
}

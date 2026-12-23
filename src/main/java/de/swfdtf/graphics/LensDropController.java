package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.List;

/**
 * Wassertropfen auf der virtuellen Linse im Kamera-PostFX (Kapitel 4, {@code #1797}).
 *
 * <p>Tropfen entstehen nur, solange die Kamera frei ist. Befindet sich die Kamera unter einem Dach der
 * {@link RoofOcclusionMap}, werden keine Tropfen mehr erzeugt, und alle bestehenden Tropfen blenden ab dem Moment
 * des Betretens linear innerhalb von {@link #FADE_SECONDS} aus. Ein Tropfen, der kurz vor dem Betreten entstanden
 * ist, verschwindet daher genauso rechtzeitig.</p>
 *
 * <p>Die Anzeige im Shader wird nicht gebaut. Dies ist das CPU-Modell von Erzeugung und Ausblendung.</p>
 */
public final class LensDropController {

    /** Ausblendzeit beim Betreten eines überdachten Raumes in Sekunden. */
    public static final double FADE_SECONDS = 2.0;

    /**
     * Ein Tropfen auf der Linse.
     *
     * @param u         horizontale Position auf der Linse, normiert
     * @param v         vertikale Position auf der Linse, normiert
     * @param spawnTime Erzeugungszeit in Sekunden
     */
    public record Drop(double u, double v, double spawnTime) {
    }

    private final RoofOcclusionMap roof;
    private final List<Drop> drops = new ArrayList<>();
    private double coveredSince = Double.NaN;

    /**
     * Erzeugt einen Controller.
     *
     * @param roof Dachkarte, die bestimmt, ob die Kamera überdacht ist
     */
    public LensDropController(RoofOcclusionMap roof) {
        this.roof = roof;
    }

    /**
     * Aktualisiert den Überdachungszustand der Kamera.
     *
     * @param time    aktuelle Zeit in Sekunden
     * @param camX    Kamera-X in Weltkoordinaten
     * @param camY    Kamera-Y in Weltkoordinaten
     * @param camZ    Kamera-Z in Weltkoordinaten
     */
    public void updateCamera(double time, double camX, double camY, double camZ) {
        if (roof.covered(camX, camY, camZ)) {
            if (Double.isNaN(coveredSince)) {
                coveredSince = time;
            }
        } else {
            coveredSince = Double.NaN;
            drops.clear();
        }
    }

    /**
     * Versucht einen Tropfen zu erzeugen. Unter einem Dach wird nichts erzeugt.
     *
     * @param time Erzeugungszeit
     * @param u    horizontale Position, normiert
     * @param v    vertikale Position, normiert
     * @return {@code true}, wenn der Tropfen erzeugt wurde
     */
    public boolean trySpawn(double time, double u, double v) {
        if (!Double.isNaN(coveredSince)) {
            return false;
        }
        drops.add(new Drop(u, v, time));
        return true;
    }

    /**
     * Deckkraft eines Tropfens zur Zeit {@code time}. Ohne Überdachung bleibt sie 1; unter einem Dach fällt sie
     * linear von 1 auf 0 innerhalb von {@link #FADE_SECONDS} ab dem Betretungszeitpunkt.
     *
     * @param time Zeit in Sekunden
     * @return Deckkraft zwischen 0 und 1
     */
    public double opacity(double time) {
        if (Double.isNaN(coveredSince)) {
            return 1.0;
        }
        return Math.max(0.0, 1.0 - (time - coveredSince) / FADE_SECONDS);
    }

    /**
     * Summe der Deckkräfte aller gespeicherten Tropfen. Null bedeutet, dass die Linse keine Wirkung mehr zeigt.
     *
     * @param time Zeit in Sekunden
     * @return Summe der Deckkräfte
     */
    public double totalOpacity(double time) {
        return drops.size() * opacity(time);
    }

    /**
     * Anzahl gespeicherter Tropfen.
     *
     * @return Tropfenzahl
     */
    public int dropCount() {
        return drops.size();
    }
}

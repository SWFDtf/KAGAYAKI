package de.swfdtf.graphics.stage3d;

/** Dreiecke eines Modells fuer Kollision und Anklicken; die Plattform liest die Datei. */
public interface Stage3DMeshes {

    /**
     * Dreiecke im Modellraum, Knotenlagen eingerechnet.
     *
     * @param path Asset-Pfad
     * @return je Dreieck neun Werte; leer, wenn das Modell nicht lesbar ist
     */
    float[] triangles(String path);
}

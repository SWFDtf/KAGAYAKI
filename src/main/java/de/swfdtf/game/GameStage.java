package de.swfdtf.game;

/** 3D-Buehne; ohne 3D-Szene bleiben die Aufrufe ohne Wirkung und Abfragen liefern Nullwerte. */
public interface GameStage {

    /**
     * Methode {@code spawn}.
     *
     * @param model Vorlage ({@code object3d})
     * @param id    Id der neuen Instanz
     * @param x     Position
     * @param y     Position
     * @param z     Position
     */
    void spawn(String model, String id, double x, double y, double z);

    /**
     * Nimmt an: Instanz.
     *
     * @param id Instanz
     */
    void despawn(String id);

    /**
     * Methode {@code move}.
     *
     * @param id Instanz
     * @param x  Position
     * @param y  Position
     * @param z  Position
     */
    void move(String id, double x, double y, double z);

    /**
     * Methode {@code position}.
     *
     * @param id Instanz oder {@code "player"} beziehungsweise {@code "camera"}
     * @return {@code {x, y, z}} oder {@code null}, wenn unbekannt
     */
    double[] position(String id);
}

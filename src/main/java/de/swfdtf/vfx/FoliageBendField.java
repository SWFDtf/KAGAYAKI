package de.swfdtf.vfx;

/**
 * Weltverfolgende Offset-Textur für Büsche und Wasserpflanzen, die beim Durchlaufen wegbiegen ({@code #1521}).
 *
 * <p>Die Textur hat einen Ursprung in Weltkoordinaten. {@link #setOrigin} verschiebt das Fenster; bewegt sich der
 * Ursprung um ganze Zellen, werden die Werte um die gleiche Zahl Zellen mitverschoben, neue Zellen starten bei 0.
 * {@link #stamp} setzt einen gerichteten Gauß-Abdruck (Fußzone) mit Stärke und Richtung. {@link #update} lässt jede
 * Zelle exponentiell zurückfedern: {@code v(t) = v0 · exp(−t / tau)}. Das gilt auch nach dem Verlassen des Feldes,
 * weil der Zerfall unabhängig von neuem Abdruck läuft. Die Klasse ist nicht thread-sicher.</p>
 */
public final class FoliageBendField {

    private final int width;
    private final int height;
    private final float cellSize;
    private final float decayTime;
    private float originX;
    private float originY;
    private float[] bendX;
    private float[] bendY;

    /**
     * Erstellt das Feld.
     *
     * @param width Zellen in X ({@code > 0})
     * @param height Zellen in Y ({@code > 0})
     * @param cellSize Kantenlänge einer Zelle in Welteinheiten ({@code > 0})
     * @param decayTime Federzeitkonstante {@code tau} in Sekunden ({@code > 0})
     * @throws IllegalArgumentException bei ungültigen Parametern
     */
    public FoliageBendField(int width, int height, float cellSize, float decayTime) {
        if (width <= 0 || height <= 0 || !(cellSize > 0f) || !(decayTime > 0f)) {
            throw new IllegalArgumentException("Ungültige Feld-Parameter");
        }
        this.width = width;
        this.height = height;
        this.cellSize = cellSize;
        this.decayTime = decayTime;
        this.bendX = new float[width * height];
        this.bendY = new float[width * height];
    }

    /**
     * Setzt den Weltursprung des Fensters und verschiebt die Werte entsprechend.
     *
     * @param worldX Weltposition X der linken Kante
     * @param worldY Weltposition Y der oberen Kante
     */
    public void setOrigin(float worldX, float worldY) {
        int dx = Math.round((worldX - originX) / cellSize);
        int dy = Math.round((worldY - originY) / cellSize);
        if (dx != 0 || dy != 0) {
            float[] nx = new float[bendX.length];
            float[] ny = new float[bendY.length];
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int sx = x + dx;
                    int sy = y + dy;
                    if (sx >= 0 && sy >= 0 && sx < width && sy < height) {
                        nx[y * width + x] = bendX[sy * width + sx];
                        ny[y * width + x] = bendY[sy * width + sx];
                    }
                }
            }
            bendX = nx;
            bendY = ny;
        }
        originX += dx * cellSize;
        originY += dy * cellSize;
    }

    /**
     * Setzt einen gerichteten Abdruck an einer Weltposition.
     *
     * @param worldX Weltposition X der Fußzone
     * @param worldY Weltposition Y der Fußzone
     * @param dirX Richtung X (wird normiert)
     * @param dirY Richtung Y (wird normiert)
     * @param radius Radius in Welteinheiten ({@code > 0})
     * @param strength Stärke in Welteinheiten ({@code >= 0})
     */
    public void stamp(float worldX, float worldY, float dirX, float dirY, float radius, float strength) {
        if (!(radius > 0f) || !(strength >= 0f)) {
            throw new IllegalArgumentException("Ungültiger Abdruck");
        }
        float len = (float) Math.hypot(dirX, dirY);
        if (len == 0f) {
            return;
        }
        float ux = dirX / len;
        float uy = dirY / len;
        float cx = (worldX - originX) / cellSize;
        float cy = (worldY - originY) / cellSize;
        float r = radius / cellSize;
        int reach = (int) Math.ceil(3 * r);
        for (int y = Math.max(0, (int) Math.floor(cy) - reach); y <= Math.min(height - 1, (int) Math.ceil(cy) + reach);
             y++) {
            for (int x = Math.max(0, (int) Math.floor(cx) - reach);
                 x <= Math.min(width - 1, (int) Math.ceil(cx) + reach); x++) {
                float dx = x + 0.5f - cx;
                float dy = y + 0.5f - cy;
                float g = (float) Math.exp(-(dx * dx + dy * dy) / (2 * r * r)) * strength;
                int p = y * width + x;
                bendX[p] += ux * g;
                bendY[p] += uy * g;
            }
        }
    }

    /**
     * Lässt alle Werte um {@code exp(−dt / tau)} zurückfedern.
     *
     * @param dt Zeitschritt in Sekunden ({@code >= 0})
     */
    public void update(float dt) {
        if (!(dt >= 0f)) {
            throw new IllegalArgumentException("dt darf nicht negativ sein");
        }
        float factor = (float) Math.exp(-dt / decayTime);
        for (int i = 0; i < bendX.length; i++) {
            bendX[i] *= factor;
            bendY[i] *= factor;
        }
    }

    /**
     * Liefert die X-Verschiebung einer Zelle.
     *
     * @param x Zelle X
     * @param y Zelle Y
     * @return Verschiebung in Welteinheiten
     */
    public float bendX(int x, int y) {
        return bendX[y * width + x];
    }

    /**
     * Liefert die Y-Verschiebung einer Zelle.
     *
     * @param x Zelle X
     * @param y Zelle Y
     * @return Verschiebung in Welteinheiten
     */
    public float bendY(int x, int y) {
        return bendY[y * width + x];
    }

    /**
     * Liefert den Weltursprung des Fensters.
     *
     * @return X-Koordinate der linken Kante
     */
    public float originX() {
        return originX;
    }
}

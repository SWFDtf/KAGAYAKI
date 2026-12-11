package de.swfdtf.vfx;

/**
 * Aus dem Modul-Stack eines {@link EmitterAsset} gelesene Simulationswerte für die Emitter-Executoren
 * ({@code #4842}, {@code #4843}); fehlende Module erhalten dieselben Ersatzwerte wie in {@link VfxWorld}.
 *
 * @param rate Partikel je Sekunde
 * @param burstCount Burst-Größe je Zyklus
 * @param burstTime Burst-Zeitpunkt im Zyklus
 * @param lifeMin minimale Lebensdauer
 * @param lifeMax maximale Lebensdauer
 * @param radius Radius der Startkugel
 * @param dirX Kegelachse X (normiert)
 * @param dirY Kegelachse Y
 * @param dirZ Kegelachse Z
 * @param cosCone Kosinus des Öffnungswinkels
 * @param speedMin minimale Startgeschwindigkeit
 * @param speedMax maximale Startgeschwindigkeit
 * @param gravX Beschleunigung X
 * @param gravY Beschleunigung Y
 * @param gravZ Beschleunigung Z
 * @param drag lineare Dämpfung
 */
record EmitterProgram(float rate, int burstCount, float burstTime, float lifeMin, float lifeMax, float radius,
                      float dirX, float dirY, float dirZ, float cosCone, float speedMin, float speedMax,
                      float gravX, float gravY, float gravZ, float drag) {

    /**
     * Übersetzt den Modul-Stack.
     *
     * @param a Emitter
     * @return Simulationswerte
     */
    static EmitterProgram of(EmitterAsset a) {
        VfxModule rate = a.module(VfxModuleType.SPAWN_RATE);
        VfxModule burst = a.module(VfxModuleType.SPAWN_BURST);
        VfxModule life = a.module(VfxModuleType.INIT_LIFETIME);
        VfxModule sphere = a.module(VfxModuleType.INIT_POSITION_SPHERE);
        VfxModule cone = a.module(VfxModuleType.INIT_VELOCITY_CONE);
        VfxModule gravity = a.module(VfxModuleType.UPDATE_GRAVITY);
        VfxModule drag = a.module(VfxModuleType.UPDATE_DRAG);
        float dx = 0f;
        float dy = 1f;
        float dz = 0f;
        if (cone != null) {
            VfxParam.Vec3Value d = (VfxParam.Vec3Value) cone.param("direction");
            float len = (float) Math.sqrt(d.x() * d.x() + d.y() * d.y() + d.z() * d.z());
            if (len > 0f) {
                dx = d.x() / len;
                dy = d.y() / len;
                dz = d.z() / len;
            }
        }
        VfxParam.Vec3Value g = gravity == null ? new VfxParam.Vec3Value(0f, 0f, 0f)
                : (VfxParam.Vec3Value) gravity.param("acceleration");
        return new EmitterProgram(rate == null ? 0f : rate.floatParam("rate"),
                burst == null ? 0 : burst.intParam("count"), burst == null ? 0f : burst.floatParam("time"),
                life == null ? 1f : life.floatParam("min"), life == null ? 1f : life.floatParam("max"),
                sphere == null ? 0f : sphere.floatParam("radius"), dx, dy, dz,
                cone == null ? 1f : (float) Math.cos(Math.toRadians(cone.floatParam("angle"))),
                cone == null ? 0f : cone.floatParam("speedMin"), cone == null ? 0f : cone.floatParam("speedMax"),
                g.x(), g.y(), g.z(), drag == null ? 0f : drag.floatParam("drag"));
    }
}

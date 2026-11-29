package de.swfdtf.vfx;

import java.util.List;

/**
 * Katalog der Partikel-Module mit Stufe und typisiertem Parameterschema ({@code #4825}).
 *
 * <p>Das Schema legt Namen, Typ, Standardwert und Reihenfolge der Parameter fest; die Reihenfolge ist zugleich
 * die kanonische Reihenfolge in {@code .kagvfx}.</p>
 */
public enum VfxModuleType {
    /** Kontinuierliche Rate in Partikeln je Sekunde. */
    SPAWN_RATE(VfxStage.SPAWN, f("rate", 50f)),
    /** Einmaliger Burst je Zyklus. */
    SPAWN_BURST(VfxStage.SPAWN, i("count", 100), f("time", 0f)),
    /** Lebensdauer gleichverteilt in {@code [min, max]} Sekunden. */
    INIT_LIFETIME(VfxStage.INIT, f("min", 1f), f("max", 2f)),
    /** Startposition gleichverteilt in einer Kugel. */
    INIT_POSITION_SPHERE(VfxStage.INIT, f("radius", 0.5f)),
    /** Startgeschwindigkeit in einem Kegel (Öffnungswinkel in Grad). */
    INIT_VELOCITY_CONE(VfxStage.INIT, v("direction", 0f, 1f, 0f), f("angle", 25f), f("speedMin", 1f),
            f("speedMax", 3f)),
    /** Startgröße gleichverteilt. */
    INIT_SIZE(VfxStage.INIT, f("min", 0.1f), f("max", 0.2f)),
    /** Startfarbe. */
    INIT_COLOR(VfxStage.INIT, c("color", 1f, 1f, 1f, 1f)),
    /** Konstante Beschleunigung. */
    UPDATE_GRAVITY(VfxStage.UPDATE, v("acceleration", 0f, -9.81f, 0f)),
    /** Lineare Dämpfung je Sekunde. */
    UPDATE_DRAG(VfxStage.UPDATE, f("drag", 0.5f)),
    /** Farbverlauf zur Endfarbe über die Lebensdauer. */
    UPDATE_COLOR_OVER_LIFE(VfxStage.UPDATE, c("end", 1f, 1f, 1f, 0f)),
    /** Größenverlauf zum Endfaktor über die Lebensdauer. */
    UPDATE_SIZE_OVER_LIFE(VfxStage.UPDATE, f("endScale", 0f)),
    /** Kamerazugewandte Sprites. */
    RENDER_SPRITE(VfxStage.RENDER, s("texture", "vfx/particle.png"), b("additive", true)),
    /** Bandspuren. */
    RENDER_RIBBON(VfxStage.RENDER, s("texture", "vfx/ribbon.png"), f("width", 0.1f)),
    /** Instanziierte Meshes. */
    RENDER_MESH(VfxStage.RENDER, s("mesh", "vfx/debris.mesh"));

    /**
     * Parameterdefinition.
     *
     * @param name Name
     * @param type Typ
     * @param defaultValue Standardwert (vom Typ {@code type})
     */
    public record ParamSpec(String name, VfxParamType type, VfxParam defaultValue) {
    }

    private final VfxStage stage;
    private final List<ParamSpec> params;

    VfxModuleType(VfxStage stage, ParamSpec... params) {
        this.stage = stage;
        this.params = List.of(params);
    }

    /**
     * Liefert die Stufe.
     *
     * @return Stufe
     */
    public VfxStage stage() {
        return stage;
    }

    /**
     * Liefert das Parameterschema in kanonischer Reihenfolge.
     *
     * @return Parameter
     */
    public List<ParamSpec> params() {
        return params;
    }

    /**
     * Sucht eine Parameterdefinition.
     *
     * @param name Name
     * @return Definition oder {@code null}
     */
    public ParamSpec param(String name) {
        for (ParamSpec spec : params) {
            if (spec.name().equals(name)) {
                return spec;
            }
        }
        return null;
    }

    private static ParamSpec f(String name, float v) {
        return new ParamSpec(name, VfxParamType.FLOAT, new VfxParam.FloatValue(v));
    }

    private static ParamSpec i(String name, int v) {
        return new ParamSpec(name, VfxParamType.INT, new VfxParam.IntValue(v));
    }

    private static ParamSpec b(String name, boolean v) {
        return new ParamSpec(name, VfxParamType.BOOL, new VfxParam.BoolValue(v));
    }

    private static ParamSpec v(String name, float x, float y, float z) {
        return new ParamSpec(name, VfxParamType.VEC3, new VfxParam.Vec3Value(x, y, z));
    }

    private static ParamSpec c(String name, float r, float g, float b, float a) {
        return new ParamSpec(name, VfxParamType.COLOR, new VfxParam.ColorValue(r, g, b, a));
    }

    private static ParamSpec s(String name, String v) {
        return new ParamSpec(name, VfxParamType.STRING, new VfxParam.TextValue(v));
    }
}

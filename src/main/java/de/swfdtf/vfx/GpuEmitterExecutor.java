package de.swfdtf.vfx;

import java.util.Locale;
import java.util.Objects;

/**
 * Führt den Modul-Stack eines Emitters auf der GPU aus ({@code #4842}), als OpenGL-4.1-Ersatzweg.
 *
 * <p>{@link #updateShader(EmitterAsset)} übersetzt die Module in einen Transform-Feedback-Vertex-Shader (nur
 * vorhandene Module erzeugen Code). Die Attribute liegen als getrennte Puffer vor
 * ({@code posAge = xyz + Alter 0..1}, {@code velInvLife = xyz + 1/Lebensdauer}) und werden zwischen zwei
 * Puffersätzen getauscht. Tote Plätze (Alter {@code >= 1}) werden in einem umlaufenden Spawn-Fenster neu belegt;
 * trifft das Fenster auf lebende Plätze, entfällt dieser Spawn. <strong>Compute-Kernel und eine echte Dead-List
 * gibt es unter OpenGL 4.1 nicht.</strong> {@link #update(float)} ist allokationsfrei. GPU-Aufrufe
 * gehen an das {@link ParticleDevice}.</p>
 */
public final class GpuEmitterExecutor implements AutoCloseable {

    private final int capacity;
    private final SpawnClock clock;
    private final ParticleDevice device;
    private int cursor;
    private int frame;

    /**
     * Übersetzt den Emitter und legt die Puffer auf dem Gerät an.
     *
     * @param asset Emitter
     * @param capacity Partikelplätze
     * @param device GPU-Gerät (wird mit dem Executor geschlossen)
     */
    public GpuEmitterExecutor(EmitterAsset asset, int capacity, ParticleDevice device) {
        Objects.requireNonNull(asset, "asset");
        if (capacity < 1) {
            throw new IllegalArgumentException("capacity muss >= 1 sein");
        }
        this.capacity = capacity;
        this.device = Objects.requireNonNull(device, "device");
        clock = new SpawnClock(asset, EmitterProgram.of(asset));
        device.create(updateShader(asset), capacity);
    }

    private static String num(float f) {
        return String.format(Locale.ROOT, "%.9e", f);
    }

    /**
     * Übersetzt den Modul-Stack in den Update-Shader (ohne GL-Kontext nutzbar).
     *
     * @param asset Emitter
     * @return GLSL-Quelltext
     */
    public static String updateShader(EmitterAsset asset) {
        EmitterProgram p = EmitterProgram.of(asset);
        StringBuilder s = new StringBuilder("""
                #version 410 core
                layout(location = 0) in vec4 posAge;
                layout(location = 1) in vec4 velInvLife;
                uniform float uDt;
                uniform int uCapacity;
                uniform int uSpawnStart;
                uniform int uSpawnCount;
                uniform int uSeed;
                out vec4 outPosAge;
                out vec4 outVelInvLife;
                uint state;
                float rnd() {
                    state = state * 747796405u + 2891336453u;
                    uint w = ((state >> ((state >> 28u) + 4u)) ^ state) * 277803737u;
                    return float(((w >> 22u) ^ w) >> 8u) / 16777216.0;
                }
                vec3 onSphere() {
                    float z = rnd() * 2.0 - 1.0;
                    float phi = rnd() * 6.2831853;
                    return vec3(sqrt(1.0 - z * z) * vec2(cos(phi), sin(phi)), z);
                }
                void main() {
                    vec3 pos = posAge.xyz;
                    float age = posAge.w;
                    vec3 vel = velInvLife.xyz;
                    float invLife = velInvLife.w;
                    if (age >= 1.0 && (gl_VertexID - uSpawnStart + uCapacity) % uCapacity < uSpawnCount) {
                        state = uint(gl_VertexID) * 1664525u + uint(uSeed) * 1013904223u;
                        age = 0.0;
                        pos = vec3(0.0);
                        vel = vec3(0.0);
                """);
        s.append("        invLife = 1.0 / mix(").append(num(p.lifeMin())).append(", ").append(num(p.lifeMax()))
                .append(", rnd());\n");
        if (asset.module(VfxModuleType.INIT_POSITION_SPHERE) != null) {
            s.append("        pos = onSphere() * ").append(num(p.radius())).append(" * pow(rnd(), 1.0 / 3.0);\n");
        }
        if (asset.module(VfxModuleType.INIT_VELOCITY_CONE) != null) {
            s.append("        vec3 axis = vec3(").append(num(p.dirX())).append(", ").append(num(p.dirY()))
                    .append(", ").append(num(p.dirZ())).append(");\n");
            s.append("        float c = 1.0 - rnd() * (1.0 - ").append(num(p.cosCone())).append(");\n");
            s.append("        vec3 other = abs(axis.x) < 0.9 ? vec3(1, 0, 0) : vec3(0, 1, 0);\n");
            s.append("        vec3 side = normalize(cross(axis, other));\n");
            s.append("        float turn = rnd() * 6.2831853;\n");
            s.append("        vec3 radial = cos(turn) * side + sin(turn) * cross(axis, side);\n");
            s.append("        vel = (axis * c + radial * sqrt(max(0.0, 1.0 - c * c))) * mix(")
                    .append(num(p.speedMin())).append(", ").append(num(p.speedMax())).append(", rnd());\n");
        }
        s.append("    }\n    if (age < 1.0) {\n");
        if (asset.module(VfxModuleType.UPDATE_GRAVITY) != null) {
            s.append("        vel += vec3(").append(num(p.gravX())).append(", ").append(num(p.gravY()))
                    .append(", ").append(num(p.gravZ())).append(") * uDt;\n");
        }
        if (asset.module(VfxModuleType.UPDATE_DRAG) != null) {
            s.append("        vel *= max(0.0, 1.0 - ").append(num(p.drag())).append(" * uDt);\n");
        }
        s.append("""
                        pos += vel * uDt;
                        age += uDt * invLife;
                    }
                    outPosAge = vec4(pos, age);
                    outVelInvLife = vec4(vel, invLife);
                }
                """);
        return s.toString();
    }

    /**
     * Simuliert einen Schritt vollständig auf der GPU.
     *
     * @param dt Sekunden
     */
    public void update(float dt) {
        int spawn = Math.min(clock.advance(dt), capacity);
        device.dispatch(dt, cursor, spawn, ++frame);
        cursor = (cursor + spawn) % capacity;
    }

    /**
     * Partikelplätze.
     *
     * @return Kapazität
     */
    public int capacity() {
        return capacity;
    }

    @Override
    public void close() {
        device.close();
    }
}

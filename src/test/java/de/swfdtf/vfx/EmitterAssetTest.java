package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4825}: Emitter mit Spawn-/Init-/Update-/Render-Modul-Stack und typisierten Parametern;
 * der Round-Trip von 40 Beispiel-Emittern über {@code .kagvfx} ist byte-identisch, ungültige Modulreihenfolgen
 * werden beim Laden abgelehnt.
 */
class EmitterAssetTest {

    private static final VfxModuleType[][] STAGES = {
        {VfxModuleType.SPAWN_RATE, VfxModuleType.SPAWN_BURST},
        {VfxModuleType.INIT_LIFETIME, VfxModuleType.INIT_POSITION_SPHERE, VfxModuleType.INIT_VELOCITY_CONE,
            VfxModuleType.INIT_SIZE, VfxModuleType.INIT_COLOR},
        {VfxModuleType.UPDATE_GRAVITY, VfxModuleType.UPDATE_DRAG, VfxModuleType.UPDATE_COLOR_OVER_LIFE,
            VfxModuleType.UPDATE_SIZE_OVER_LIFE},
        {VfxModuleType.RENDER_SPRITE, VfxModuleType.RENDER_RIBBON, VfxModuleType.RENDER_MESH}
    };

    private static final float[] TRICKY = {0f, -0f, 1e-7f, 0.1f, 1f / 3f, 123456.79f, Float.MIN_VALUE,
        Float.MAX_VALUE, -2.5e-12f, 9.81f};

    /** Erzeugt 40 abwechslungsreiche, gültige Beispiel-Emitter. */
    static List<EmitterAsset> sampleEmitters() {
        SplittableRandom random = new SplittableRandom(4825);
        List<EmitterAsset> emitters = new ArrayList<>();
        String[] names = {"Feuer", "Rauch \"dicht\"", "Funken\\Regen", "Schnee\n2", "魔法の輝き", "Tab\tTrail"};
        for (int i = 0; i < 40; i++) {
            List<VfxModule> modules = new ArrayList<>();
            for (int stage = 0; stage < STAGES.length; stage++) {
                VfxModuleType[] types = STAGES[stage];
                boolean required = stage == 0 || stage == 3;
                for (int t = 0; t < types.length; t++) {
                    boolean use = random.nextInt(3) > 0 || required && t == types.length - 1 && noneOf(modules,
                            types);
                    if (use) {
                        modules.add(randomModule(types[t], random));
                    }
                }
            }
            emitters.add(new EmitterAsset(names[i % names.length] + " #" + i,
                    i % 3 == 0 ? VfxSimTarget.GPU : VfxSimTarget.CPU, random.nextInt(1001),
                    1 + random.nextInt(100_000), 0.25f + random.nextInt(40) * 0.125f, random.nextBoolean(), modules));
        }
        return emitters;
    }

    private static boolean noneOf(List<VfxModule> modules, VfxModuleType[] types) {
        for (VfxModule m : modules) {
            for (VfxModuleType t : types) {
                if (m.type() == t) {
                    return false;
                }
            }
        }
        return true;
    }

    private static VfxModule randomModule(VfxModuleType type, SplittableRandom random) {
        Map<String, VfxParam> params = new LinkedHashMap<>();
        for (VfxModuleType.ParamSpec spec : type.params()) {
            if (random.nextInt(4) == 0) {
                continue;
            }
            params.put(spec.name(), switch (spec.type()) {
                case FLOAT -> new VfxParam.FloatValue(Math.abs(TRICKY[random.nextInt(TRICKY.length)]));
                case INT -> new VfxParam.IntValue(random.nextInt(5000));
                case BOOL -> new VfxParam.BoolValue(random.nextBoolean());
                case STRING -> new VfxParam.TextValue("vfx/tex_" + random.nextInt(99) + ".png");
                case VEC3 -> new VfxParam.Vec3Value(f(random), f(random), f(random));
                case COLOR -> new VfxParam.ColorValue(f(random), f(random), f(random), (float) random.nextDouble());
            });
        }
        // Semantik: min <= max
        if (type == VfxModuleType.INIT_LIFETIME) {
            params.put("min", new VfxParam.FloatValue(0.5f));
            params.put("max", new VfxParam.FloatValue(0.5f + (float) random.nextDouble()));
        } else if (type == VfxModuleType.INIT_SIZE || type == VfxModuleType.INIT_VELOCITY_CONE) {
            String lo = type == VfxModuleType.INIT_SIZE ? "min" : "speedMin";
            String hi = type == VfxModuleType.INIT_SIZE ? "max" : "speedMax";
            params.put(lo, new VfxParam.FloatValue(0.1f));
            params.put(hi, new VfxParam.FloatValue(0.1f + (float) random.nextDouble()));
        }
        return VfxModule.of(type, params);
    }

    private static float f(SplittableRandom random) {
        return (float) (random.nextDouble() * 20 - 10);
    }

    @Test
    void fortySampleEmittersRoundTripByteIdentical() {
        List<EmitterAsset> emitters = sampleEmitters();
        assertEquals(40, emitters.size());
        for (EmitterAsset emitter : emitters) {
            byte[] bytes = emitter.toBytes();
            EmitterAsset loaded = EmitterAsset.fromBytes(bytes);
            assertArrayEquals(bytes, loaded.toBytes(), "Round-Trip nicht byte-identisch: " + emitter.name());
            assertEquals(emitter, loaded);
            // zweiter Durchlauf bleibt stabil
            assertArrayEquals(bytes, EmitterAsset.fromBytes(loaded.toBytes()).toBytes());
        }
    }

    @Test
    void reformattedJsonLoadsToTheSameCanonicalBytes() {
        EmitterAsset emitter = sampleEmitters().get(7);
        String canonical = emitter.toJson();
        String compact = canonical.replace("\n", "").replace("  ", "");
        assertArrayEquals(emitter.toBytes(), EmitterAsset.fromJson(compact).toBytes());
        assertTrue(canonical.startsWith("{\n  \"format\": \"kagvfx\",\n  \"version\": 1,"));
        assertTrue(canonical.endsWith("}\n"));
    }

    /** Baut kanonisches JSON eines Moduls (Standardparameter) aus einem gültigen Hilfs-Emitter. */
    private static String moduleJson(VfxModuleType type) {
        VfxModule m = VfxModule.of(type);
        List<VfxModule> modules = switch (m.stage()) {
            case SPAWN -> List.of(m, VfxModule.of(VfxModuleType.RENDER_SPRITE));
            case RENDER -> List.of(VfxModule.of(VfxModuleType.SPAWN_RATE), m);
            default -> List.of(VfxModule.of(VfxModuleType.SPAWN_RATE), m, VfxModule.of(VfxModuleType.RENDER_SPRITE));
        };
        String json = new EmitterAsset("x", VfxSimTarget.CPU, 1, 10, 1f, true, modules).toJson();
        int start = json.indexOf("    {\n      \"type\": \"" + type.name() + "\"");
        int end = json.indexOf("\n    }", start) + 6;
        return json.substring(start, end);
    }

    /** Baut ein {@code .kagvfx}-Dokument mit beliebiger (auch ungültiger) Modulreihenfolge. */
    private static String stack(String... types) {
        StringBuilder modules = new StringBuilder();
        for (String t : types) {
            modules.append(modules.length() == 0 ? "" : ",").append(moduleJson(VfxModuleType.valueOf(t)));
        }
        return "{\"format\":\"kagvfx\",\"version\":1,\"name\":\"x\",\"simulation\":\"CPU\",\"priority\":1,"
                + "\"maxParticles\":10,\"duration\":1.0,\"looping\":true,\"modules\":[" + modules + "]}";
    }

    @Test
    void invalidModuleOrdersAreRejectedOnLoad() {
        // Gegenprobe: gültige Reihenfolge lädt
        EmitterAsset ok = EmitterAsset.fromJson(stack("SPAWN_RATE", "INIT_LIFETIME", "UPDATE_GRAVITY",
                "RENDER_SPRITE"));
        assertEquals(4, ok.modules().size());

        String[][] invalid = {
            {"RENDER_SPRITE", "SPAWN_RATE"},
            {"SPAWN_RATE", "UPDATE_GRAVITY", "INIT_LIFETIME", "RENDER_SPRITE"},
            {"SPAWN_RATE", "RENDER_SPRITE", "UPDATE_DRAG"},
            {"INIT_LIFETIME", "SPAWN_RATE", "RENDER_MESH"},
            {"SPAWN_RATE", "INIT_SIZE", "RENDER_SPRITE", "INIT_COLOR"},
        };
        for (String[] order : invalid) {
            VfxFormatException e = assertThrows(VfxFormatException.class,
                    () -> EmitterAsset.fromJson(stack(order)), String.join(",", order));
            assertTrue(e.getMessage().contains("Modulreihenfolge"), e.getMessage());
        }
        // weitere ungültige Stacks und Daten
        assertThrows(VfxFormatException.class, () -> EmitterAsset.fromJson(stack("SPAWN_RATE", "SPAWN_RATE",
                "RENDER_SPRITE")));
        assertThrows(VfxFormatException.class, () -> EmitterAsset.fromJson(stack("INIT_LIFETIME", "RENDER_SPRITE")));
        assertThrows(VfxFormatException.class, () -> EmitterAsset.fromJson(stack("SPAWN_RATE", "INIT_LIFETIME")));
        String valid = stack("SPAWN_RATE", "RENDER_SPRITE");
        assertThrows(VfxFormatException.class, () -> EmitterAsset.fromJson(valid.replace("SPAWN_RATE",
                "SPAWN_TELEPORT")));
        assertThrows(VfxFormatException.class, () -> EmitterAsset.fromJson(valid.replace("\"rate\": 50.0",
                "\"rate\": \"50\"")));
        assertThrows(VfxFormatException.class, () -> EmitterAsset.fromJson(valid.replace("\"rate\": 50.0",
                "\"rate\": 50.0, \"bonus\": 1.0")));
        assertThrows(VfxFormatException.class, () -> EmitterAsset.fromJson(valid.replace("\"priority\":1",
                "\"priority\":1,\"priority\":2")));
        assertThrows(VfxFormatException.class, () -> EmitterAsset.fromJson(valid + "{}"));
        assertThrows(VfxFormatException.class, () -> EmitterAsset.fromJson(valid.replace("\"rate\": 50.0",
                "\"rate\": NaN")));
        assertThrows(VfxFormatException.class, () -> EmitterAsset.fromBytes(new byte[] {(byte) 0xC3, 0x28}));
        assertThrows(VfxFormatException.class, () -> new EmitterAsset("x", VfxSimTarget.CPU, 1, 10, 1f, true,
                List.of(VfxModule.of(VfxModuleType.RENDER_SPRITE), VfxModule.of(VfxModuleType.SPAWN_RATE))));
        assertEquals(".kagvfx", EmitterAsset.EXTENSION);
    }
}

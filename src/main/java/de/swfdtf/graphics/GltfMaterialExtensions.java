package de.swfdtf.graphics;

import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Daten der glTF-Erweiterungen {@code KHR_materials_clearcoat}, {@code KHR_materials_sheen} und
 * {@code KHR_materials_iridescence} ({@code #1654}). Fehlende Werte tragen die Standardwerte der Spezifikation.
 *
 * @param clearcoat   Lackschicht oder {@code null}
 * @param sheen       Samtglanz oder {@code null}
 * @param iridescence Dünnschicht oder {@code null}
 */
public record GltfMaterialExtensions(Clearcoat clearcoat, Sheen sheen, Iridescence iridescence) {

    /** Unterstützte Erweiterungsnamen. */
    public static final Set<String> SUPPORTED =
            Set.of("KHR_materials_clearcoat", "KHR_materials_sheen", "KHR_materials_iridescence");

    /**
     * Texturverweis.
     *
     * @param texture  glTF-Texturindex
     * @param image    Bildindex ({@code -1}, wenn ohne Quelle)
     * @param texCoord UV-Satz
     * @param scale    Normalenskalierung ({@code 1}, wenn nicht gesetzt)
     */
    public record TextureRef(int texture, int image, int texCoord, float scale) {
    }

    /**
     * Lackschicht.
     *
     * @param factor           Intensität
     * @param texture          Intensitätstextur (R) oder {@code null}
     * @param roughness        Rauheit
     * @param roughnessTexture Rauheitstextur (G) oder {@code null}
     * @param normalTexture    Normal-Map oder {@code null}
     */
    public record Clearcoat(float factor, TextureRef texture, float roughness, TextureRef roughnessTexture,
                            TextureRef normalTexture) {
    }

    /**
     * Samtglanz.
     *
     * @param colorR           Farbe rot
     * @param colorG           Farbe grün
     * @param colorB           Farbe blau
     * @param colorTexture     Farbtextur oder {@code null}
     * @param roughness        Rauheit
     * @param roughnessTexture Rauheitstextur (A) oder {@code null}
     */
    public record Sheen(float colorR, float colorG, float colorB, TextureRef colorTexture, float roughness,
                        TextureRef roughnessTexture) {
    }

    /**
     * Dünnschicht-Interferenz.
     *
     * @param factor           Intensität
     * @param texture          Intensitätstextur (R) oder {@code null}
     * @param ior              Brechungsindex des Films
     * @param thicknessMinimum Mindestdicke in Nanometern
     * @param thicknessMaximum Höchstdicke in Nanometern
     * @param thicknessTexture Dickentextur (G) oder {@code null}
     */
    public record Iridescence(float factor, TextureRef texture, float ior, float thicknessMinimum,
                              float thicknessMaximum, TextureRef thicknessTexture) {
    }

    static List<GltfMaterialExtensions> read(List<JsonObject> materials, List<JsonObject> textures) {
        List<GltfMaterialExtensions> out = new ArrayList<>();
        for (JsonObject material : materials) {
            JsonObject all = material.has("extensions") ? material.getAsJsonObject("extensions") : new JsonObject();
            out.add(new GltfMaterialExtensions(clearcoat(all.getAsJsonObject("KHR_materials_clearcoat"), textures),
                    sheen(all.getAsJsonObject("KHR_materials_sheen"), textures),
                    iridescence(all.getAsJsonObject("KHR_materials_iridescence"), textures)));
        }
        return out;
    }

    private static Clearcoat clearcoat(JsonObject e, List<JsonObject> textures) {
        return e == null ? null : new Clearcoat(number(e, "clearcoatFactor", 0f),
                texture(e, "clearcoatTexture", textures), number(e, "clearcoatRoughnessFactor", 0f),
                texture(e, "clearcoatRoughnessTexture", textures), texture(e, "clearcoatNormalTexture", textures));
    }

    private static Sheen sheen(JsonObject e, List<JsonObject> textures) {
        if (e == null) {
            return null;
        }
        float[] color = new float[3];
        if (e.has("sheenColorFactor")) {
            for (int i = 0; i < 3; i++) {
                color[i] = e.getAsJsonArray("sheenColorFactor").get(i).getAsFloat();
            }
        }
        return new Sheen(color[0], color[1], color[2], texture(e, "sheenColorTexture", textures),
                number(e, "sheenRoughnessFactor", 0f), texture(e, "sheenRoughnessTexture", textures));
    }

    private static Iridescence iridescence(JsonObject e, List<JsonObject> textures) {
        return e == null ? null : new Iridescence(number(e, "iridescenceFactor", 0f),
                texture(e, "iridescenceTexture", textures), number(e, "iridescenceIor", 1.3f),
                number(e, "iridescenceThicknessMinimum", 100f), number(e, "iridescenceThicknessMaximum", 400f),
                texture(e, "iridescenceThicknessTexture", textures));
    }

    private static float number(JsonObject o, String key, float fallback) {
        return o.has(key) ? o.get(key).getAsFloat() : fallback;
    }

    private static TextureRef texture(JsonObject owner, String key, List<JsonObject> textures) {
        if (!owner.has(key)) {
            return null;
        }
        JsonObject info = owner.getAsJsonObject(key);
        int index = info.get("index").getAsInt();
        JsonObject texture = textures.get(index);
        return new TextureRef(index, texture.has("source") ? texture.get("source").getAsInt() : -1,
                info.has("texCoord") ? info.get("texCoord").getAsInt() : 0, number(info, "scale", 1f));
    }
}

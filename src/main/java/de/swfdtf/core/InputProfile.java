package de.swfdtf.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import java.util.Map;

/**
 * Portables Spielerprofil ({@code .vprofile.json}, Version v2) für Belegungen, Deadzones, Trigger, Touch-Layout und
 * Barrierefreiheit ({@code #2479}).
 *
 * @param version       Schema-Version, immer {@code "v2"}
 * @param bindings      Aktion auf Tastencode
 * @param deadzone      Stick-Deadzone
 * @param triggerPoint  digitaler Auslösepunkt der Trigger
 * @param stickCurve    Name einer {@link StickCurveProfile.Type}
 * @param touchLayout   Name des Touch-Layouts
 * @param accessibility Schalter der Barrierefreiheit
 */
public record InputProfile(String version, Map<String, Integer> bindings, float deadzone, float triggerPoint,
        String stickCurve, String touchLayout, Map<String, Boolean> accessibility) {

    /** Unterstützte Version. */
    public static final String VERSION = "v2";

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    /** Kopiert die Abbildungen. */
    public InputProfile {
        bindings = Map.copyOf(bindings);
        accessibility = Map.copyOf(accessibility);
    }

    /**
     * Exportiert das Profil.
     *
     * @return JSON-Text
     */
    public String toJson() {
        return GSON.toJson(this);
    }

    /**
     * Legt ein importiertes Profil über dieses: nur bekannte, vorhandene Felder ersetzen den bisherigen Wert.
     *
     * @param json Inhalt einer {@code .vprofile.json}
     * @return neues Profil
     * @throws IllegalArgumentException bei ungültigem JSON oder anderer Version
     */
    public InputProfile importJson(String json) {
        try {
            JsonObject incoming = JsonParser.parseString(json).getAsJsonObject();
            if (!incoming.has("version") || !VERSION.equals(incoming.get("version").getAsString())) {
                throw new IllegalArgumentException("Nicht unterstützte Profilversion");
            }
            JsonObject merged = GSON.toJsonTree(this).getAsJsonObject();
            for (String key : merged.keySet().toArray(String[]::new)) {
                if (incoming.has(key) && !incoming.get(key).isJsonNull()) {
                    merged.add(key, incoming.get(key));
                }
            }
            return GSON.fromJson(merged, InputProfile.class);
        } catch (JsonParseException | IllegalStateException | NullPointerException ex) {
            throw new IllegalArgumentException("Kein gültiges Profil", ex);
        }
    }
}

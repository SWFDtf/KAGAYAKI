package de.swfdtf.state;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.ObjIntConsumer;

/**
 * Tragbares Profil aus Komfort-, Farbsicht-, Schrift-, Tasten- und HUD-Einstellungen ({@code #1974}): als JSON oder als
 * Code-Zeile {@value #PREFIX}…, die ein anderes KAGAYAKI-Spiel einliest. Spielspezifisches (Sprache, Lautstärken der
 * Kanäle, Geräteprofil) bleibt draußen.
 */
public final class AccessibilityProfileShare {

    /** Vorsatz der Code-Zeile. */
    public static final String PREFIX = "KGA1:";

    /** Übernommene Felder von {@link PreferencesState}. */
    public static final List<String> FIELDS = List.of("textSpeedCps", "autoForwardDelaySeconds", "selfVoicing",
            "highContrastDyslexiaFont", "colorVision", "uiTextScale", "uiScale", "textboxOpacity", "textBackdropMode",
            "reduceMotion", "motionStageShake", "motionUiParallax", "motionAutoScroll", "motionSpringOvershoot",
            "safezoneMarginPx", "accessibilityCursorStyle", "monoAudio", "accessibilityAudioCues",
            "choiceNumberHotkeysEnabled", "switchScanSeconds", "flashProtection", "dwellClickSeconds",
            "wireframeSkin", "lineSpacing", "letterSpacing", "textCharFadeInEnabled", "gamepadDeadzone",
            "simplifyHoldInputs", "toggleSkipSprintMode", "hideCursorOnGamepad", "minClickIntervalMs",
            "disableBackspaceTrigger", "invertCameraY", "cameraSensitivity", "uiRumble", "hudLayout");

    private static final String PREFERENCES = "preferences";
    private static final String KEYS = "keys";
    private static final Gson GSON = new Gson();

    private AccessibilityProfileShare() {
    }

    /**
     * Schreibt das Profil als kompaktes JSON.
     *
     * @param preferences Einstellungen
     * @param keys        Aktion auf Tastencode (etwa {@code KeybindingRemapper::snapshotBindings}) oder {@code null}
     * @return JSON
     */
    public static String exportJson(PreferencesState preferences, Map<String, Integer> keys) {
        Objects.requireNonNull(preferences, "preferences");
        JsonObject all = GSON.toJsonTree(preferences).getAsJsonObject();
        JsonObject chosen = new JsonObject();
        for (String field : FIELDS) {
            chosen.add(field, all.get(field));
        }
        JsonObject root = new JsonObject();
        root.add(PREFERENCES, chosen);
        if (keys != null) {
            root.add(KEYS, GSON.toJsonTree(keys));
        }
        return root.toString();
    }

    /**
     * Schreibt das Profil als Code-Zeile.
     *
     * @param preferences Einstellungen
     * @param keys        Aktion auf Tastencode oder {@code null}
     * @return Code
     */
    public static String exportCode(PreferencesState preferences, Map<String, Integer> keys) {
        return PREFIX + Base64.getEncoder()
                .encodeToString(exportJson(preferences, keys).getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Übernimmt ein Profil. Unbekannte Felder und Aktionen werden übergangen, fehlende bleiben, wie sie sind.
     *
     * @param profile     JSON oder Code-Zeile
     * @param preferences Ziel-Einstellungen
     * @param known       Belegung des Ziels oder {@code null}: nur ihre Aktionen werden übernommen
     * @param bind        belegt eine Aktion neu, etwa {@code KeybindingRemapper::bind}
     * @throws IllegalArgumentException wenn der Text kein Profil ist; dann ändert sich nichts
     */
    public static void importProfile(String profile, PreferencesState preferences, Map<String, Integer> known,
                                     ObjIntConsumer<String> bind) {
        Objects.requireNonNull(preferences, "preferences");
        JsonObject root = parse(profile);
        JsonObject source = root.getAsJsonObject(PREFERENCES);
        JsonObject target = GSON.toJsonTree(preferences).getAsJsonObject();
        for (String field : FIELDS) {
            if (source.has(field)) {
                target.add(field, source.get(field));
            }
        }
        PreferencesState merged;
        try {
            merged = GSON.fromJson(target, PreferencesState.class);
        } catch (JsonParseException | NumberFormatException ex) {
            throw new IllegalArgumentException("Profil enthält ungültige Werte: " + ex.getMessage(), ex);
        }
        merged.normalizeDefaults();
        preferences.copyFrom(merged);
        if (known != null && root.has(KEYS) && root.get(KEYS).isJsonObject()) {
            for (Map.Entry<String, JsonElement> entry : root.getAsJsonObject(KEYS).entrySet()) {
                if (known.containsKey(entry.getKey())) {
                    bind.accept(entry.getKey(), entry.getValue().getAsInt());
                }
            }
        }
    }

    private static JsonObject parse(String profile) {
        String text = Objects.requireNonNull(profile, "profile").strip();
        try {
            if (text.startsWith(PREFIX)) {
                text = new String(Base64.getDecoder().decode(text.substring(PREFIX.length())), StandardCharsets.UTF_8);
            }
            JsonElement root = JsonParser.parseString(text);
            if (root.isJsonObject() && root.getAsJsonObject().get(PREFERENCES) instanceof JsonObject) {
                return root.getAsJsonObject();
            }
        } catch (JsonParseException ex) {
            throw new IllegalArgumentException("Kein Barrierefreiheits-Profil: " + ex.getMessage(), ex);
        }
        throw new IllegalArgumentException("Kein Barrierefreiheits-Profil");
    }
}

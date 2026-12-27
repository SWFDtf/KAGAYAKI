package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;

import java.util.List;

/**
 * Voreinstellungen für Ränder und Skalierung je Gerät ({@code #1958}). Die Skalierung vergrößert das Layout, die
 * Mindestschriftgröße sorgt dafür, dass auf dem Bildschirm mindestens {@code minReadablePx} Pixel ankommen.
 */
public final class DeviceSafeAreaProfiles {

    /**
     * Ein Geräteprofil.
     *
     * @param name          Kennung in den Einstellungen
     * @param width         Bildschirmbreite in Pixeln
     * @param height        Bildschirmhöhe in Pixeln
     * @param uiScale       Skalierung des Layouts
     * @param marginX       Rand links und rechts als Anteil der Canvas-Breite
     * @param marginY       Rand oben und unten als Anteil der Canvas-Höhe
     * @param minReadablePx kleinste Schrift in Bildschirmpixeln, {@code 0} ohne Vorgabe
     */
    public record Profile(String name, int width, int height, float uiScale, float marginX, float marginY,
                          float minReadablePx) {
    }

    /** Normaler Monitor. */
    public static final Profile DESKTOP = new Profile("desktop", 1920, 1080, 1.0f, 0.0f, 0.0f, 0.0f);
    /** Steam Deck, 16:10. */
    public static final Profile STEAM_DECK = new Profile("steam_deck", 1280, 800, 1.5f, 0.0f, 0.0f, 18.0f);
    /** ROG Ally, 7 Zoll. */
    public static final Profile ROG_ALLY = new Profile("rog_ally", 1920, 1080, 1.25f, 0.0f, 0.0f, 18.0f);
    /** Ultrawide 32:9: die Oberfläche bleibt in der Mitte. */
    public static final Profile ULTRAWIDE = new Profile("ultrawide", 5120, 1440, 1.0f, 0.1f, 0.0f, 0.0f);
    /** Fernseher mit 5 % Overscan. */
    public static final Profile TV = new Profile("tv", 1920, 1080, 1.25f, 0.05f, 0.05f, 24.0f);

    /** Alle Profile. */
    public static final List<Profile> ALL = List.of(DESKTOP, STEAM_DECK, ROG_ALLY, ULTRAWIDE, TV);

    private DeviceSafeAreaProfiles() {
    }

    /**
     * Liefert das gewählte Profil; {@code auto} erkennt Steam Deck (1280x800) und 32:9 an der Auflösung.
     *
     * @param name        Kennung oder {@code auto}
     * @param frameWidth  Framebuffer-Breite
     * @param frameHeight Framebuffer-Höhe
     * @return Profil, unbekannte Namen ergeben {@link #DESKTOP}
     */
    public static Profile resolve(String name, int frameWidth, int frameHeight) {
        if (!"auto".equals(name)) {
            return ALL.stream().filter(p -> p.name().equals(name)).findFirst().orElse(DESKTOP);
        }
        if (frameWidth == STEAM_DECK.width() && frameHeight == STEAM_DECK.height()) {
            return STEAM_DECK;
        }
        return frameHeight > 0 && frameWidth >= 3.2f * frameHeight ? ULTRAWIDE : DESKTOP;
    }

    /**
     * Wendet Profil und UI-Skalierung des Spielers an.
     *
     * @param profile     Profil
     * @param userScale   Skalierung aus den Einstellungen
     * @param screens     Oberfläche
     * @param fonts       Schriften (darf {@code null} sein)
     * @param canvasWidth logische Canvas-Breite
     * @param canvasHeight logische Canvas-Höhe
     * @param frameWidth  Framebuffer-Breite
     * @param frameHeight Framebuffer-Höhe
     */
    public static void apply(Profile profile, float userScale, ScreenManager screens, FontManager fonts,
                             float canvasWidth, float canvasHeight, int frameWidth, int frameHeight) {
        screens.setUiScale(profile.uiScale() * userScale);
        screens.setSafeInsets(canvasWidth * profile.marginX(), canvasHeight * profile.marginY(),
                canvasWidth * profile.marginX(), canvasHeight * profile.marginY());
        if (fonts != null) {
            // Canvas-Pixel werden eingepasst (Letterbox) und mit der Skalierung gezeichnet.
            float pixelsPerUnit = Math.min(frameWidth / canvasWidth, frameHeight / canvasHeight) * screens.getUiScale();
            fonts.setMinimumFontSize(pixelsPerUnit > 0.0f
                    ? (float) Math.ceil(profile.minReadablePx() / pixelsPerUnit) : 0.0f);
        }
    }
}

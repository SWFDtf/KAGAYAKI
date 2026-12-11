package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

/**
 * Zentrales Lesbarkeitsprofil ({@code #1835}): OpenDyslexic-Wahl, Zeichen- und Wortabstand, Zeilenhöhe von
 * mindestens 1,5 und optionales Leselineal. Aktivieren und Abschalten verwerfen alle Textlayouts, sodass beim
 * nächsten Layout-Durchlauf neu umbrochen wird; Buttons und Texte wachsen dabei mit.
 *
 * <p>OpenDyslexic wird nicht mitgeliefert: verwendet wird {@code fontPath} oder eine installierte Systemschrift,
 * sonst bleibt die bisherige Schrift.</p>
 *
 * @param letterSpacing Pixel zwischen Zeichen
 * @param wordSpacing   zusätzliche Pixel je Leerzeichen
 * @param lineHeight    Zeilenfaktor ({@code >= 1.5})
 * @param readingRuler  ob das Leselineal gezeigt wird
 * @param fontPath      Schriftdatei oder {@code null} für die Systemsuche
 */
public record DyslexiaTypographyProfile(
        float letterSpacing,
        float wordSpacing,
        float lineHeight,
        boolean readingRuler,
        Path fontPath
) {

    /** Standardprofil ohne Leselineal. */
    public static final DyslexiaTypographyProfile DEFAULT =
            new DyslexiaTypographyProfile(1.5f, 4.0f, 1.5f, false, null);

    private static final List<String> OPEN_DYSLEXIC_CANDIDATES = List.of(
            "/Library/Fonts/OpenDyslexic-Regular.otf",
            "/Library/Fonts/OpenDyslexic-Regular.ttf",
            "/usr/share/fonts/opentype/opendyslexic/OpenDyslexic-Regular.otf",
            "/usr/share/fonts/truetype/opendyslexic/OpenDyslexic-Regular.ttf"
    );

    /** Prüft die Mindestwerte. */
    public DyslexiaTypographyProfile {
        if (!(lineHeight >= 1.5f) || letterSpacing < 0.0f || wordSpacing < 0.0f) {
            throw new IllegalArgumentException("lineHeight >= 1.5 und Abstände >= 0 erforderlich");
        }
    }

    /**
     * Aktiviert das Profil.
     *
     * @param fonts   Font-Manager, mit dem auch gerendert wird
     * @param screens Screen-Manager für das Leselineal oder {@code null}
     */
    public void activate(FontManager fonts, ScreenManager screens) {
        Objects.requireNonNull(fonts, "fonts");
        Path font = fontPath != null ? fontPath : OPEN_DYSLEXIC_CANDIDATES.stream()
                .map(Path::of).filter(Files::isReadable).findFirst().orElse(null);
        if (font != null) {
            try {
                fonts.registerFont("opendyslexic", font);
                fonts.setDyslexiaFontPath("opendyslexic");
            } catch (IOException ex) {
                throw new IllegalStateException("Schrift nicht lesbar: " + font, ex);
            }
        }
        fonts.setReadingTypography(letterSpacing, wordSpacing, lineHeight);
        fonts.setDyslexiaFriendlyMode(true);
        UiRenderSupport.setReadingFontManager(fonts);
        if (screens != null) {
            if (readingRuler) {
                screens.showScreen(new ReadingRulerScreen(36.0f));
            } else {
                screens.hideScreenImmediate(ReadingRulerScreen.SCREEN_NAME);
            }
        }
    }

    /**
     * Schaltet jedes Profil ab.
     *
     * @param fonts   Font-Manager
     * @param screens Screen-Manager oder {@code null}
     */
    public static void deactivate(FontManager fonts, ScreenManager screens) {
        Objects.requireNonNull(fonts, "fonts");
        fonts.setDyslexiaFriendlyMode(false);
        UiRenderSupport.setReadingFontManager(null);
        if (screens != null) {
            screens.hideScreenImmediate(ReadingRulerScreen.SCREEN_NAME);
        }
    }
}

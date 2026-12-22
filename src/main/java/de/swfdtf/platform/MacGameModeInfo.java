package de.swfdtf.platform;

/**
 * Info.plist-Eintrag, der einen macOS-App-Bundle als Spiel kennzeichnet ({@code #5536}).
 *
 * <p>Der Schlüssel {@code LSApplicationCategoryType} mit dem Wert {@code public.app-category.games} ist die
 * Kategorie, anhand derer macOS Spiele-Apps behandelt. {@code UniversalMacBundler} übernimmt den Eintrag in jedes
 * erzeugte Bundle.</p>
 *
 * <p><b>Nicht belegt:</b> Die Abnahme verlangt, dass sich Game Mode auf macOS 14+ im Vollbild sichtbar aktiviert.
 * Diese Klasse erzeugt und prüft nur den Plist-Eintrag. Ob macOS daraufhin Game Mode aktiviert, ist auf einem Mac mit
 * macOS 14+ zu messen.</p>
 */
public final class MacGameModeInfo {

    /** Plist-Schlüssel der App-Kategorie. */
    public static final String CATEGORY_KEY = "LSApplicationCategoryType";

    /** Kategoriewert für Spiele. */
    public static final String GAMES_CATEGORY = "public.app-category.games";

    private MacGameModeInfo() {
    }

    /**
     * Liefert den Plist-Eintrag als XML-Fragment für das {@code <dict>} eines Bundles.
     *
     * @return {@code <key>…</key><string>…</string>} als eine Zeile ohne Zeilenumbruch
     */
    public static String plistEntry() {
        return "<key>" + CATEGORY_KEY + "</key><string>" + GAMES_CATEGORY + "</string>";
    }

    /**
     * Prüft, ob ein Info.plist-Text den Spielkategorie-Eintrag enthält.
     *
     * @param infoPlistXml Inhalt einer {@code Info.plist}; {@code null} gilt als leer
     * @return {@code true}, wenn Schlüssel und Spielkategorie als Paar vorkommen
     */
    public static boolean isGameApp(String infoPlistXml) {
        return infoPlistXml != null && infoPlistXml.contains(plistEntry());
    }
}

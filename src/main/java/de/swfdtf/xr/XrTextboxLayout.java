package de.swfdtf.xr;

/**
 * Platzierung der Textbox für einen Frame ({@code #6030}).
 *
 * @param pose Mitte und Orientierung der Box; lokale +Z-Achse zeigt zum Kopf
 * @param width Breite in Metern
 * @param height Höhe in Metern
 * @param fontSize Schriftgröße (Geviert) in Metern; Versalhöhe = {@link XrWorldTextbox#CAP_HEIGHT} × Geviert
 * @param distance Abstand Kopf–Boxmitte in Metern
 */
public record XrTextboxLayout(XrPose pose, float width, float height, float fontSize, float distance) {
}

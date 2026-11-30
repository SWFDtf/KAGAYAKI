package de.swfdtf.xr;

/**
 * Eigenschaften eines OpenXR-Systems (HMD) ({@code #6023}).
 *
 * @param systemId System-Handle
 * @param name Systemname
 * @param viewCount Anzahl Ansichten der primären Stereo-Konfiguration
 * @param recommendedWidth empfohlene Breite je Auge in Pixeln
 * @param recommendedHeight empfohlene Höhe je Auge in Pixeln
 */
public record XrSystemInfo(long systemId, String name, int viewCount, int recommendedWidth, int recommendedHeight) {
}

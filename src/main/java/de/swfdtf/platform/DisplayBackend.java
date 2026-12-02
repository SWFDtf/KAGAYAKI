package de.swfdtf.platform;

import java.util.List;

/**
 * Fensterseitige Operationen für den Anzeigemodus-Wechsel ({@code #5451}). Implementierungen müssen den
 * GL-Kontext des Fensters bei jedem Wechsel erhalten (dasselbe native Fenster umkonfigurieren, nicht neu erzeugen).
 */
public interface DisplayBackend {

    /**
     * Ein angeschlossener Monitor.
     *
     * @param index  Position in {@link #monitors()}
     * @param name   Anzeigename
     * @param x      linke Kante im virtuellen Desktop
     * @param y      obere Kante im virtuellen Desktop
     * @param width  Breite des aktuellen Videomodus
     * @param height Höhe des aktuellen Videomodus
     * @param refreshHz Bildwiederholrate des aktuellen Videomodus
     */
    record Monitor(int index, String name, int x, int y, int width, int height, int refreshHz) {
    }

    /**
     * Ein Videomodus eines Monitors.
     *
     * @param width     Breite in Pixeln
     * @param height    Höhe in Pixeln
     * @param refreshHz Bildwiederholrate in Hz
     */
    record VideoMode(int width, int height, int refreshHz) {
    }

    /**
     * Angeschlossene Monitore.
     *
     * @return Monitore, Index 0 ist der primäre
     */
    List<Monitor> monitors();

    /**
     * Unterstützte Videomodi eines Monitors.
     *
     * @param monitorIndex Monitor-Index
     * @return Videomodi
     */
    List<VideoMode> videoModes(int monitorIndex);

    /**
     * Wechselt in den Fenstermodus mit Rahmen.
     *
     * @param x      linke Kante
     * @param y      obere Kante
     * @param width  Breite
     * @param height Höhe
     */
    void applyWindowed(int x, int y, int width, int height);

    /**
     * Wechselt in randloses Vollbild (rahmenloses Fenster in Monitorgröße, keine Auflösungsänderung).
     *
     * @param monitor Zielmonitor
     */
    void applyBorderless(Monitor monitor);

    /**
     * Wechselt in exklusives Vollbild mit Videomodus.
     *
     * @param monitor Zielmonitor
     * @param mode    Videomodus
     */
    void applyExclusive(Monitor monitor, VideoMode mode);

    /**
     * Aktuelle Fensterposition und -größe.
     *
     * @return {@code {x, y, width, height}}
     */
    int[] windowBounds();

    /**
     * Identität des aktuellen GL-Kontexts des Fensters (z. B. natives Handle).
     *
     * @return Kontextkennung, ungleich 0 solange der Kontext lebt
     */
    long contextHandle();
}

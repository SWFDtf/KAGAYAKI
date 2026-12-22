package de.swfdtf.platform;

import java.util.Objects;

/**
 * Dunkle Windows-Titelleiste passend zum Studio-Theme ({@code #5456}).
 *
 * <p>Der native Aufruf {@code DwmSetWindowAttribute} (aus {@code dwmapi.dll}) steckt hinter
 * {@link DwmAttributeSetter}. Diese Klasse entscheidet nur, ob und mit welchem Wert gesetzt wird: ausschließlich unter
 * Windows und nur mit einem gültigen Fensterhandle. Auf allen anderen Systemen geschieht nichts.</p>
 */
public final class DarkTitleBar {

    /** {@code DWMWA_USE_IMMERSIVE_DARK_MODE}, ab Windows 10 Build 18985. */
    public static final int ATTRIBUTE_USE_IMMERSIVE_DARK_MODE = 20;

    private final HostOs os;
    private final DwmAttributeSetter setter;

    /**
     * Erzeugt die Steuerung.
     *
     * @param os     Betriebssystem des Hosts
     * @param setter Schreiber für DWM-Fensterattribute
     */
    public DarkTitleBar(HostOs os, DwmAttributeSetter setter) {
        this.os = Objects.requireNonNull(os, "os");
        this.setter = Objects.requireNonNull(setter, "setter");
    }

    /**
     * Setzt die Titelleiste auf dunkel oder hell.
     *
     * @param windowHandle nativer Fenstergriff (HWND); {@code 0} ist ungültig
     * @param dark         {@code true} für dunkle Titelleiste
     * @return {@code true}, wenn ein Attribut geschrieben wurde
     */
    public boolean apply(long windowHandle, boolean dark) {
        if (os != HostOs.WINDOWS || windowHandle == 0L) {
            return false;
        }
        return setter.setIntAttribute(windowHandle, ATTRIBUTE_USE_IMMERSIVE_DARK_MODE, dark ? 1 : 0);
    }

    /** Schreibt ein ganzzahliges DWM-Fensterattribut. */
    @FunctionalInterface
    public interface DwmAttributeSetter {

        /**
         * Schreibt das Attribut.
         *
         * @param windowHandle nativer Fenstergriff
         * @param attribute    {@code DWMWINDOWATTRIBUTE}-Wert
         * @param value        Attributwert
         * @return {@code true} bei Erfolg (HRESULT ist ein Erfolgscode)
         */
        boolean setIntAttribute(long windowHandle, int attribute, int value);
    }
}

package de.swfdtf.platform;

import java.util.Objects;

/**
 * Beschreibung eines enumerierten HID-Geräts ({@code #2424}), entsprechend {@code hid_device_info} aus hidapi.
 *
 * @param path         plattformspezifischer Gerätepfad (eindeutig je Service)
 * @param vendorId     USB-Vendor-ID
 * @param productId    USB-Product-ID
 * @param serialNumber Seriennummer (leer, falls unbekannt)
 * @param manufacturer Herstellername
 * @param product      Produktname
 * @param usagePage    primäre Usage-Page der obersten Collection
 * @param usage        primäre Usage der obersten Collection
 */
public record HidDeviceInfo(String path, int vendorId, int productId, String serialNumber, String manufacturer,
                            String product, int usagePage, int usage) {

    /**
     * Validiert die Pflichtfelder.
     *
     * @param path         Gerätepfad
     * @param vendorId     Vendor-ID
     * @param productId    Product-ID
     * @param serialNumber Seriennummer
     * @param manufacturer Hersteller
     * @param product      Produkt
     * @param usagePage    Usage-Page
     * @param usage        Usage
     */
    public HidDeviceInfo {
        Objects.requireNonNull(path, "path");
        serialNumber = Objects.requireNonNullElse(serialNumber, "");
        manufacturer = Objects.requireNonNullElse(manufacturer, "");
        product = Objects.requireNonNullElse(product, "");
    }
}

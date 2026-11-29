package de.swfdtf.gameplay;

import java.util.Objects;

/**
 * Händlerangebot ({@code #4027}).
 *
 * @param merchantId Händler
 * @param itemId     angebotenes Item
 * @param count      Anzahl je Kauf
 * @param currency   Währung
 * @param price      Gesamtpreis je Kauf
 */
public record MerchantOffer(String merchantId, String itemId, int count, String currency, long price) {

    /** Prüft die Komponenten. */
    public MerchantOffer {
        Objects.requireNonNull(merchantId, "merchantId");
        Objects.requireNonNull(itemId, "itemId");
        Objects.requireNonNull(currency, "currency");
        if (count < 1 || price < 0) {
            throw new IllegalArgumentException("Ungültiges Angebot " + itemId);
        }
    }
}

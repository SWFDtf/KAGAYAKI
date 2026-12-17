package de.swfdtf.gameplay;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Händler-Sitzung mit Kauf, Verkauf und Rückkauf-Ringpuffer ({@code #4047}).
 *
 * <p>Verkaufte Stapel bleiben die letzten {@link #BUYBACK_CAPACITY} Verkäufe im Rückkauf-Puffer, mit Originalinstanz
 * (UUID, Anzahl, Daten/Affixe) und dem gezahlten Verkaufspreis. Jede Operation läuft in einer
 * {@link InventoryTransaction}; Geldfluss und Inventar ändern sich nur gemeinsam.
 */
public final class MerchantSession {

    /** Maximale Anzahl Einträge im Rückkauf-Puffer. */
    public static final int BUYBACK_CAPACITY = 10;

    /** Ergebnis einer Händler-Operation. */
    public enum Outcome {
        /** Erfolgreich ausgeführt. */
        OK,
        /** Angebots- oder Pufferindex außerhalb des gültigen Bereichs. */
        INVALID_INDEX,
        /** Nicht im Inventar oder nicht als Ganzes entnehmbar. */
        NOT_IN_INVENTORY,
        /** Item kann nicht verkauft werden (kein Verkaufspreis). */
        NOT_SELLABLE,
        /** Nicht genug Guthaben. */
        NO_FUNDS,
        /** Kein Platz im Inventar. */
        INVENTORY_FULL
    }

    /**
     * Verkaufter Stapel im Rückkauf-Puffer.
     *
     * @param original Originalinstanz mit unveränderter UUID und Daten
     * @param currency Währung des Verkaufspreises
     * @param price    gezahlter Verkaufspreis, der beim Rückkauf exakt berechnet wird
     */
    public record Sold(ItemInstance original, String currency, long price) {
        /** Prüft die Komponenten. */
        public Sold {
            Objects.requireNonNull(original, "original");
            Objects.requireNonNull(currency, "currency");
        }
    }

    private final String merchantId;
    private final String currency;
    private final List<MerchantOffer> offers;
    private final Map<String, Long> unitSellPrices;
    private final ItemRegistry items;
    private final List<Sold> buyback = new ArrayList<>();

    /**
     * Erzeugt eine Händler-Sitzung.
     *
     * @param merchantId     Händler-ID
     * @param currency       Währung der Verkaufspreise
     * @param offers         Kaufangebote
     * @param unitSellPrices Verkaufspreis je Stück je Item-ID (in {@code currency})
     * @param items          Item-Definitionen für die Angebote
     */
    public MerchantSession(String merchantId, String currency, List<MerchantOffer> offers,
                           Map<String, Long> unitSellPrices, ItemRegistry items) {
        this.merchantId = Objects.requireNonNull(merchantId, "merchantId");
        this.currency = Objects.requireNonNull(currency, "currency");
        this.offers = List.copyOf(offers);
        this.unitSellPrices = Map.copyOf(unitSellPrices);
        this.items = Objects.requireNonNull(items, "items");
    }

    /**
     * Liefert die Händler-ID.
     *
     * @return ID
     */
    public String merchantId() {
        return merchantId;
    }

    /**
     * Liefert den aktuellen Rückkauf-Puffer, neuester Eintrag zuerst.
     *
     * @return unveränderliche Kopie
     */
    public List<Sold> buybackEntries() {
        return List.copyOf(buyback);
    }

    /**
     * Kauft ein Angebot.
     *
     * @param offerIndex Angebotsindex
     * @param wallet     Guthaben des Spielers
     * @param inventory  Inventar des Spielers
     * @param ids        UUID-Quelle für den neuen Stapel
     * @return Ergebnis
     */
    public Outcome buy(int offerIndex, Wallet wallet, InventoryContainer inventory, Supplier<UUID> ids) {
        if (offerIndex < 0 || offerIndex >= offers.size()) {
            return Outcome.INVALID_INDEX;
        }
        MerchantOffer offer = offers.get(offerIndex);
        ItemDefinition definition = items.get(offer.itemId());
        try (InventoryTransaction tx = inventory.begin()) {
            if (!tx.insert(ItemInstance.of(ids.get(), definition, offer.count())) || !tx.prepare()) {
                return Outcome.INVENTORY_FULL;
            }
            if (!wallet.debit(offer.currency(), offer.price())) {
                return Outcome.NO_FUNDS;
            }
            tx.commit();
            return Outcome.OK;
        }
    }

    /**
     * Verkauft einen Stapel aus dem Inventar. Der Stapel muss als Ganzes entnehmbar sein, damit die Originalinstanz
     * exakt erhalten bleibt.
     *
     * @param instanceId UUID des Stapels
     * @param wallet     Guthaben des Spielers
     * @param inventory  Inventar des Spielers
     * @return Ergebnis
     */
    public Outcome sell(UUID instanceId, Wallet wallet, InventoryContainer inventory) {
        ItemInstance stack = inventory.contents().stream()
                .filter(s -> s.uuid().equals(instanceId)).findFirst().orElse(null);
        if (stack == null) {
            return Outcome.NOT_IN_INVENTORY;
        }
        Long unit = unitSellPrices.get(stack.definition().id());
        if (unit == null) {
            return Outcome.NOT_SELLABLE;
        }
        long price = unit * stack.count();
        try (InventoryTransaction tx = inventory.begin()) {
            List<ItemInstance> taken = tx.extract(stack.definition().id(), stack.count());
            if (taken.size() != 1 || !taken.get(0).equals(stack)) {
                return Outcome.NOT_IN_INVENTORY;
            }
            if (!tx.prepare()) {
                return Outcome.NOT_IN_INVENTORY;
            }
            wallet.credit(currency, price);
            tx.commit();
            buyback.add(0, new Sold(stack, currency, price));
            while (buyback.size() > BUYBACK_CAPACITY) {
                buyback.remove(buyback.size() - 1);
            }
            return Outcome.OK;
        }
    }

    /**
     * Holt einen verkauften Stapel zurück: Originalinstanz zum exakt gezahlten Verkaufspreis.
     *
     * @param index     Index im Puffer (0 = zuletzt verkauft)
     * @param wallet    Guthaben des Spielers
     * @param inventory Inventar des Spielers
     * @return Ergebnis
     */
    public Outcome buyback(int index, Wallet wallet, InventoryContainer inventory) {
        if (index < 0 || index >= buyback.size()) {
            return Outcome.INVALID_INDEX;
        }
        Sold sold = buyback.get(index);
        try (InventoryTransaction tx = inventory.begin()) {
            if (!tx.insert(sold.original()) || !tx.prepare()) {
                return Outcome.INVENTORY_FULL;
            }
            if (!wallet.debit(sold.currency(), sold.price())) {
                return Outcome.NO_FUNDS;
            }
            tx.commit();
            buyback.remove(index);
            return Outcome.OK;
        }
    }
}

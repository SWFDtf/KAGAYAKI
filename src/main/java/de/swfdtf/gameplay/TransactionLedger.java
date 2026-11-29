package de.swfdtf.gameplay;

import de.swfdtf.state.KStateV2Codec;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Deterministischer Ökonomie- und RNG-Transaktionsbus ({@code #4027}). Loot-Rolls, Crafting-Ergebnisse und
 * Händlerkäufe laufen ausschließlich hierüber: Zufall stammt aus gekapselten, benannten {@link SeededRandom}-Strömen
 * ({@code loot}, {@code craft}, {@code ids}), Bestandsänderungen aus atomaren {@link InventoryTransaction}s, und jeder
 * Versuch — auch ein abgelehnter — wird als {@link LedgerEntry} mit verkettetem Hash protokolliert.
 *
 * <p>Anti-Exploit: {@link #verify()} prüft die Hash-Kette und gleicht Wallet und Inventar gegen die Summe aller
 * gebuchten Deltas ab; Änderungen am Bestand vorbei am Ledger fallen dadurch auf. {@link #snapshotBytes()} liefert
 * den Endzustand kanonisch als {@code KST2}-Bytes ({@link KStateV2Codec}).</p>
 */
public final class TransactionLedger {

    private final ItemRegistry registry;
    private final Wallet wallet = new Wallet();
    private final SlotInventory inventory;
    private final SeededRandom lootRandom;
    private final SeededRandom craftRandom;
    private final SeededRandom idRandom;
    private final List<LedgerEntry> entries = new ArrayList<>();
    private long head;

    /**
     * Erzeugt einen Ledger mit eigenem Inventar.
     *
     * @param seed      Seed aller Zufallsströme
     * @param registry  Item-Registry
     * @param slotCount Slots des Inventars
     */
    public TransactionLedger(long seed, ItemRegistry registry, int slotCount) {
        this.registry = Objects.requireNonNull(registry, "registry");
        this.lootRandom = SeededRandom.derive(seed, "loot");
        this.craftRandom = SeededRandom.derive(seed, "craft");
        this.idRandom = SeededRandom.derive(seed, "ids");
        this.inventory = new SlotInventory(slotCount, idRandom::nextUuid);
    }

    /**
     * Liefert die Geldbörse (nur lesend verwenden; Änderungen ausschließlich über den Ledger).
     *
     * @return Geldbörse
     */
    public Wallet wallet() {
        return wallet;
    }

    /**
     * Liefert das Inventar (nur lesend verwenden; Änderungen ausschließlich über den Ledger).
     *
     * @return Inventar
     */
    public SlotInventory inventory() {
        return inventory;
    }

    /**
     * Liefert alle Einträge.
     *
     * @return unveränderliche Liste
     */
    public List<LedgerEntry> entries() {
        return List.copyOf(entries);
    }

    /**
     * Liefert den Hash des letzten Eintrags.
     *
     * @return Kettenkopf
     */
    public long headHash() {
        return head;
    }

    /**
     * Schreibt Geld gut (Startkapital, Belohnungen).
     *
     * @param currency Währung
     * @param amount   Betrag
     * @param reason   Grund
     * @return Eintrag
     */
    public LedgerEntry grant(String currency, long amount, String reason) {
        wallet.credit(currency, amount);
        return append(LedgerEntry.Kind.GRANT, reason, true, "", Map.of(currency, amount), Map.of());
    }

    /**
     * Kauft ein Händlerangebot (atomar: Geld und Ware oder nichts).
     *
     * @param offer Angebot
     * @return Eintrag
     */
    public LedgerEntry purchase(MerchantOffer offer) {
        String ref = offer.merchantId() + ":" + offer.itemId();
        if (wallet.balance(offer.currency()) < offer.price()) {
            return append(LedgerEntry.Kind.PURCHASE, ref, false, "insufficient-funds", Map.of(), Map.of());
        }
        ItemDefinition def = registry.get(offer.itemId());
        try (InventoryTransaction tx = inventory.begin()) {
            if (!insertCount(tx, def, offer.count()) || !tx.prepare()) {
                return append(LedgerEntry.Kind.PURCHASE, ref, false, "inventory-full", Map.of(), Map.of());
            }
            if (!wallet.debit(offer.currency(), offer.price())) {
                throw new IllegalStateException("Deckung geprüft, Abbuchung gescheitert");
            }
            tx.commit();
        }
        return append(LedgerEntry.Kind.PURCHASE, ref, true, "", Map.of(offer.currency(), -offer.price()),
                Map.of(offer.itemId(), (long) offer.count()));
    }

    /**
     * Würfelt eine Loot-Tabelle aus (atomar: alles oder — bei vollem Inventar — nichts; der Zufall ist trotzdem
     * verbraucht, damit Wiederholungsversuche keinen neuen Wurf erzwingen können).
     *
     * @param table Tabelle
     * @return Eintrag
     */
    public LedgerEntry rollLoot(LootTable table) {
        SortedMap<String, Long> items = new TreeMap<>();
        int total = table.rolls() > 0 ? table.totalWeight() : 0;
        for (int r = 0; r < table.rolls(); r++) {
            int pick = lootRandom.nextInt(total);
            for (LootTable.Entry e : table.entries()) {
                if (pick < e.weight()) {
                    int n = lootRandom.nextIntInclusive(e.minCount(), e.maxCount());
                    items.merge(e.itemId(), (long) n, Long::sum);
                    break;
                }
                pick -= e.weight();
            }
        }
        long coins = lootRandom.nextIntInclusive(table.minCoins(), table.maxCoins());
        try (InventoryTransaction tx = inventory.begin()) {
            for (Map.Entry<String, Long> e : items.entrySet()) {
                if (!insertCount(tx, registry.get(e.getKey()), e.getValue().intValue())) {
                    return append(LedgerEntry.Kind.LOOT, table.id(), false, "inventory-full", Map.of(), Map.of());
                }
            }
            if (!tx.prepare()) {
                return append(LedgerEntry.Kind.LOOT, table.id(), false, "conflict", Map.of(), Map.of());
            }
            tx.commit();
        }
        Map<String, Long> walletDelta = Map.of();
        if (coins > 0) {
            wallet.credit(table.currency(), coins);
            walletDelta = Map.of(table.currency(), coins);
        }
        return append(LedgerEntry.Kind.LOOT, table.id(), true, "", walletDelta, items);
    }

    /**
     * Führt einen Crafting-Versuch aus (atomar; bei Misserfolg sind die Zutaten verbraucht).
     *
     * @param recipe Rezept
     * @return Eintrag
     */
    public LedgerEntry craft(Recipe recipe) {
        SortedMap<String, Long> delta = new TreeMap<>();
        try (InventoryTransaction tx = inventory.begin()) {
            for (Map.Entry<String, Integer> in : recipe.inputs().entrySet()) {
                if (tx.extract(in.getKey(), in.getValue()).isEmpty()) {
                    return append(LedgerEntry.Kind.CRAFT, recipe.id(), false, "missing:" + in.getKey(),
                            Map.of(), Map.of());
                }
                delta.put(in.getKey(), (long) -in.getValue());
            }
            boolean success = craftRandom.nextInt(1000) < recipe.successPermille();
            if (success) {
                if (!insertCount(tx, registry.get(recipe.outputId()), recipe.outputCount())) {
                    return append(LedgerEntry.Kind.CRAFT, recipe.id(), false, "inventory-full", Map.of(), Map.of());
                }
                delta.merge(recipe.outputId(), (long) recipe.outputCount(), Long::sum);
            }
            if (!tx.prepare()) {
                return append(LedgerEntry.Kind.CRAFT, recipe.id(), false, "conflict", Map.of(), Map.of());
            }
            tx.commit();
            delta.values().removeIf(v -> v == 0L);
            return append(LedgerEntry.Kind.CRAFT, recipe.id(), true, success ? "success" : "failed",
                    Map.of(), delta);
        }
    }

    /**
     * Prüft Hash-Kette und Bestandskonsistenz.
     *
     * @return {@code true}, wenn Kette intakt und Wallet/Inventar exakt den gebuchten Deltas entsprechen
     */
    public boolean verify() {
        long h = 0;
        Map<String, Long> money = new TreeMap<>();
        Map<String, Long> items = new TreeMap<>();
        for (LedgerEntry e : entries) {
            h = chain(h, e.canonical());
            if (h != e.chainHash()) {
                return false;
            }
            if (e.accepted()) {
                e.walletDelta().forEach((k, v) -> money.merge(k, v, Long::sum));
                e.itemDelta().forEach((k, v) -> items.merge(k, v, Long::sum));
            }
        }
        if (h != head) {
            return false;
        }
        money.values().removeIf(v -> v == 0L);
        Map<String, Long> actualMoney = new TreeMap<>(wallet.balances());
        actualMoney.values().removeIf(v -> v == 0L);
        Map<String, Long> actualItems = new TreeMap<>();
        for (ItemInstance s : inventory.contents()) {
            actualItems.merge(s.definition().id(), (long) s.count(), Long::sum);
        }
        items.values().removeIf(v -> v == 0L);
        return money.equals(actualMoney) && items.equals(actualItems);
    }

    /**
     * Liefert den kanonischen Endzustand (Wallet, Inventar inkl. UUIDs und Instanzdaten, Ledger-Kopf, Ziehungen der
     * Zufallsströme) als {@code KST2}-Bytes.
     *
     * @return bitgenau vergleichbare Bytes
     */
    public byte[] snapshotBytes() {
        TreeMap<String, Object> state = new TreeMap<>();
        wallet.balances().forEach((k, v) -> state.put("wallet." + k, v));
        for (int i = 0; i < inventory.slotCount(); i++) {
            ItemInstance s = inventory.slot(i);
            if (s != null) {
                state.put("inventory." + String.format(Locale.ROOT, "%04d", i), ItemInstanceCodec.toBinary(s));
            }
        }
        state.put("ledger.size", (long) entries.size());
        state.put("ledger.head", head);
        state.put("rng.loot", lootRandom.state());
        state.put("rng.craft", craftRandom.state());
        state.put("rng.ids", idRandom.state());
        return new KStateV2Codec().encode(state);
    }

    private boolean insertCount(InventoryTransaction tx, ItemDefinition def, int count) {
        int remaining = count;
        while (remaining > 0) {
            int n = Math.min(remaining, def.maxStack());
            if (!tx.insert(ItemInstance.of(idRandom.nextUuid(), def, n))) {
                return false;
            }
            remaining -= n;
        }
        return true;
    }

    private LedgerEntry append(LedgerEntry.Kind kind, String ref, boolean accepted, String detail,
                               Map<String, Long> walletDelta, Map<String, Long> itemDelta) {
        LedgerEntry provisional = new LedgerEntry(entries.size(), kind, ref, accepted, detail,
                sorted(walletDelta), sorted(itemDelta), 0L);
        head = chain(head, provisional.canonical());
        LedgerEntry entry = new LedgerEntry(provisional.sequence(), kind, ref, accepted, detail,
                provisional.walletDelta(), provisional.itemDelta(), head);
        entries.add(entry);
        return entry;
    }

    private static SortedMap<String, Long> sorted(Map<String, Long> map) {
        return Collections.unmodifiableSortedMap(new TreeMap<>(map));
    }

    private static long chain(long previous, String canonical) {
        long h = 0xCBF29CE484222325L;
        for (byte b : canonical.getBytes(StandardCharsets.UTF_8)) {
            h ^= b & 0xFF;
            h *= 0x100000001B3L;
        }
        return SeededRandom.mix64(previous ^ h);
    }
}

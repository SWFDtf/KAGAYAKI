package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ziel {@code #1860}. */
class ObservableFilteredListTest {

    private record Item(int id, int score) {
    }

    @Test
    void singleUpdateRepositionsWithLogarithmicComparisons() {
        int[] comparisons = {0};
        ObservableFilteredList<Integer, Item> list = new ObservableFilteredList<>(Item::id, i -> true, (a, b) -> {
            comparisons[0]++;
            return Integer.compare(a.score(), b.score());
        });
        Random random = new Random(1);
        for (int i = 0; i < 10_000; i++) {
            list.upsert(new Item(i, random.nextInt(1_000)));
        }
        int[] move = new int[2];
        list.addListener((from, to) -> {
            move[0] = from;
            move[1] = to;
        });
        comparisons[0] = 0;

        list.upsert(new Item(1234, 5_000));

        assertTrue(comparisons[0] <= 2 * 14, "Vergleiche: " + comparisons[0]);
        assertEquals(9_999, move[1]);
        assertEquals(1234, list.get(9_999).id());
        for (int i = 1; i < list.size(); i++) {
            assertTrue(list.get(i - 1).score() <= list.get(i).score());
        }
    }

    @Test
    void followsStateStoreListWithFilter() {
        ObservableFilteredList<Integer, Item> list = new ObservableFilteredList<>(Item::id, i -> i.score() > 0,
                Comparator.comparingInt(Item::score));
        StateStore store = new SimpleStateStore();
        List<Item> source = new ArrayList<>(List.of(new Item(1, 3), new Item(2, 1), new Item(3, 0)));
        store.set("items", source);
        list.sync(store, "items", Item.class);
        assertEquals(List.of(new Item(2, 1), new Item(1, 3)), list);

        source.set(2, new Item(3, 2));
        source.remove(0);
        list.sync(store, "items", Item.class);
        assertEquals(List.of(new Item(2, 1), new Item(3, 2)), list);

        list.upsert(new Item(2, -1));
        assertEquals(List.of(new Item(3, 2)), list);
    }
}

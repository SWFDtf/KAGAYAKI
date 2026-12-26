package de.swfdtf.state;

import de.swfdtf.ui.TextWidget;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ziel {@code #1857}. */
class KeyedListReconcilerTest {

    private static final class ListHost<N> implements KeyedListReconciler.Host<N> {
        private final List<N> children = new ArrayList<>();
        private int operations;

        @Override
        public void insertBefore(N node, N before) {
            operations++;
            children.remove(node);
            children.add(before == null ? children.size() : children.indexOf(before), node);
        }

        @Override
        public void remove(N node) {
            operations++;
            children.remove(node);
        }
    }

    @Test
    void insertAtFrontOf500AllocatesExactlyOneNodeAndKeepsFocus() {
        int[] allocations = {0};
        KeyedListReconciler<Integer, Integer, TextWidget> reconciler = new KeyedListReconciler<>(i -> i, i -> {
            allocations[0]++;
            return new TextWidget("" + i);
        }, (node, i) -> { });
        ListHost<TextWidget> host = new ListHost<>();
        List<Integer> items = new ArrayList<>();
        for (int i = 0; i < 500; i++) {
            items.add(i);
        }
        TextWidget focused = reconciler.reconcile(items, host).get(250);
        focused.setFocused(true);
        allocations[0] = 0;
        host.operations = 0;

        items.add(0, -1);
        List<TextWidget> result = reconciler.reconcile(items, host);

        assertEquals(1, allocations[0]);
        assertEquals(1, host.operations);
        assertSame(focused, result.get(251));
        assertTrue(focused.isFocused());
        assertEquals(result, host.children);
    }

    @Test
    void hostFollowsRandomEditsAndSingleMoveIsOneOperation() {
        KeyedListReconciler<Integer, Integer, String> reconciler =
                new KeyedListReconciler<>(i -> i, i -> "n" + i, (node, i) -> { });
        ListHost<String> host = new ListHost<>();
        List<Integer> items = new ArrayList<>(List.of(1, 2, 3, 4, 5));
        reconciler.reconcile(items, host);
        host.operations = 0;
        Collections.rotate(items, 1);
        assertEquals(reconciler.reconcile(items, host), host.children);
        assertEquals(1, host.operations);

        Random random = new Random(7);
        for (int round = 0; round < 200; round++) {
            items.clear();
            for (int i = 0; i < 20; i++) {
                if (random.nextBoolean()) {
                    items.add(i);
                }
            }
            Collections.shuffle(items, random);
            assertEquals(reconciler.reconcile(items, host), host.children);
        }
    }
}

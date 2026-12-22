package de.swfdtf.lsp;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5327}: zwei Editoren bearbeiten dieselbe Datei gleichzeitig ohne Konflikte.
 * Belegt wird das auf Replik-Ebene (zwei Repliken, Operationsaustausch). Eine echte Editor-Sitzung über den
 * LSP-Kanal ist nicht Teil dieses Tests.
 */
@Timeout(30)
class SharedEditingSessionTest {

    private static void exchange(SharedEditingSession from, SharedEditingSession to) {
        for (SharedEditingSession.Op op : from.drain()) {
            to.apply(op);
        }
    }

    private static void sync(SharedEditingSession a, SharedEditingSession b) {
        exchange(a, b);
        exchange(b, a);
    }

    @Test
    void concurrentInsertsAtSamePositionDoNotConflict() {
        SharedEditingSession alice = new SharedEditingSession("alice");
        SharedEditingSession bob = new SharedEditingSession("bob");
        alice.insert(0, "ab");
        sync(alice, bob);
        alice.insert(1, "X");
        bob.insert(1, "Y");
        sync(alice, bob);
        assertEquals(alice.text(), bob.text());
        assertEquals(4, alice.text().length());
        assertTrue(alice.text().contains("X") && alice.text().contains("Y"));
    }

    @Test
    void concurrentDeleteAndInsertConverge() {
        SharedEditingSession alice = new SharedEditingSession("alice");
        SharedEditingSession bob = new SharedEditingSession("bob");
        alice.insert(0, "Sofie lacht");
        sync(alice, bob);
        alice.delete(0, 6);
        bob.insert(6, "!!");
        sync(alice, bob);
        assertEquals(alice.text(), bob.text());
        assertEquals("!!lacht", alice.text());
    }

    @Test
    void randomConcurrentEditsOfThreeReplicasConverge() {
        Random rnd = new Random(5327);
        List<SharedEditingSession> replicas = List.of(
                new SharedEditingSession("a"), new SharedEditingSession("b"), new SharedEditingSession("c"));
        List<List<SharedEditingSession.Op>> inbox = new ArrayList<>();
        for (int i = 0; i < replicas.size(); i++) {
            inbox.add(new ArrayList<>());
        }
        for (int step = 0; step < 600; step++) {
            int r = rnd.nextInt(replicas.size());
            SharedEditingSession s = replicas.get(r);
            int len = s.text().length();
            int roll = rnd.nextInt(10);
            if (roll < 6 || len == 0) {
                s.insert(rnd.nextInt(len + 1), String.valueOf((char) ('a' + rnd.nextInt(26))));
            } else if (roll < 8) {
                s.delete(rnd.nextInt(len), 1);
            } else {
                s.moveCursor(rnd.nextInt(len + 1));
            }
            for (SharedEditingSession.Op op : s.drain()) {
                for (int other = 0; other < replicas.size(); other++) {
                    if (other != r) {
                        inbox.get(other).add(op);
                    }
                }
            }
            if (rnd.nextInt(3) == 0) {
                int target = rnd.nextInt(replicas.size());
                List<SharedEditingSession.Op> queue = inbox.get(target);
                int take = Math.min(queue.size(), 1 + rnd.nextInt(queue.size() + 1));
                for (int k = 0; k < take; k++) {
                    int idx = rnd.nextInt(queue.size());
                    replicas.get(target).apply(queue.remove(idx));
                }
            }
        }
        for (int i = 0; i < replicas.size(); i++) {
            for (SharedEditingSession.Op op : inbox.get(i)) {
                replicas.get(i).apply(op);
            }
        }
        String expected = replicas.get(0).text();
        for (SharedEditingSession s : replicas) {
            assertEquals(expected, s.text());
            assertEquals(0, s.pendingCount());
        }
    }

    @Test
    void remoteCursorFollowsEditsOfOtherReplica() {
        SharedEditingSession alice = new SharedEditingSession("alice");
        SharedEditingSession bob = new SharedEditingSession("bob");
        alice.insert(0, "Hallo");
        sync(alice, bob);
        alice.moveCursor(5);
        sync(alice, bob);
        assertEquals(5, bob.cursorOf("alice"));
        bob.insert(0, ">>");
        sync(alice, bob);
        assertEquals(7, bob.cursorOf("alice"), "Cursor hängt am Zeichen davor und wandert mit dem Text");
        assertEquals(-1, bob.cursorOf("carol"));
    }
}

package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #2232}: Laden eines älteren Kapitels und Wahl einer anderen Route erzeugt einen neuen Kind-Ast
 * bei vollständigem Erhalt des ersten Endings.
 */
class BranchingTimelineStoreTest {

    private static Map<String, Object> state(String chapter, String route, int line) {
        Map<String, Object> s = new TreeMap<>();
        s.put("chapter", chapter);
        s.put("route", route);
        s.put("line", line);
        return s;
    }

    @Test
    void loadingOlderChapterAndChoosingOtherRouteCreatesNewChildBranchKeepingFirstEnding() {
        BranchingTimelineStore store = new BranchingTimelineStore();
        store.start("prolog", state("prolog", "none", 0));
        store.advance("garten", state("prolog", "none", 12));
        TimelineNode chapter3 = store.enterChapter("kapitel_3", state("kapitel_3", "none", 0));
        store.advance("zwerge", state("kapitel_3", "none", 40));
        ContentHash menuNode = store.head();
        store.choose("menu_apfel", 0, "Den Apfel essen", state("kapitel_3", "apfel", 41));
        store.advance("glassarg", state("kapitel_4", "apfel", 80));
        store.advance("prinz", state("kapitel_5", "apfel", 120));
        ContentHash firstEnding = store.markEnding("ending_true_love");
        List<ContentHash> firstPath = store.pathTo(firstEnding);
        Map<String, Object> firstEndingState = store.state(firstEnding);
        int nodesBefore = store.dag().nodeCount();

        Map<String, Object> loaded = store.load(chapter3.id());
        assertEquals(state("kapitel_3", "none", 0), loaded);
        store.advance("zwerge", state("kapitel_3", "none", 40));
        assertEquals(menuNode, store.head(), "identischer Fortschritt landet auf demselben Knoten");
        TimelineNode otherRoute = store.choose("menu_apfel", 1, "Den Apfel ablehnen", state("kapitel_3", "flucht", 41));
        store.advance("flucht", state("kapitel_4", "flucht", 90));
        ContentHash secondEnding = store.markEnding("ending_escape");

        List<ContentHash> siblings = store.children(menuNode);
        assertEquals(2, siblings.size(), "neuer Kind-Ast neben dem ersten");
        assertEquals(otherRoute.id(), siblings.get(1));
        assertEquals(1, store.edge(otherRoute.id()).optionIndex());
        assertEquals(0, store.edge(siblings.get(0)).optionIndex());
        assertNotEquals(firstEnding, secondEnding);

        assertEquals(Map.of("ending_true_love", firstEnding, "ending_escape", secondEnding), store.endings());
        assertEquals(firstPath, store.pathTo(firstEnding), "Vorgeschichte des ersten Endings unverändert");
        assertEquals(firstEndingState, store.state(firstEnding));
        for (ContentHash id : firstPath) {
            assertTrue(store.dag().node(id).isPresent());
        }
        assertEquals(nodesBefore + 2, store.dag().nodeCount(), "nichts überschrieben, nur angehängt");
        assertEquals(2, store.branchCount());
        assertEquals(chapter3.id(), store.chapter("kapitel_3").orElseThrow());
        assertTrue(store.pathTo(secondEnding).contains(chapter3.id()));
        assertTrue(store.dag().verify());
    }
}

package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5254}: Die Hierarchie eines Labels zeigt alle aufrufenden Labels über drei Ebenen
 * korrekt, auch über Dateigrenzen und mit einem Zyklus.
 */
class CallHierarchyProviderTest {

    private static final String A = "file:///proj/a.vjava";
    private static final String B = "file:///proj/b.vjava";

    private AnalysisDatabase db;
    private CallHierarchyProvider calls;

    @BeforeEach
    void setUp() {
        db = new AnalysisDatabase();
        ProjectIndex index = new ProjectIndex(db);
        calls = new CallHierarchyProvider(index, new NavigationService(index));
        db.setFileText(A, "label start:\n"          // 0
                + "    jump kern\n"                 // 1
                + "label nebenA:\n"                 // 2
                + "    jump mitte\n"                // 3
                + "label nebenB:\n"                 // 4
                + "    jump mitte\n");              // 5
        db.setFileText(B, "label kern:\n"           // 0
                + "    jump zentrum\n"              // 1
                + "label mitte:\n"                  // 2
                + "    jump zentrum\n"              // 3
                + "label zentrum:\n"                // 4
                + "    jump ende\n"                 // 5
                + "label ende:\n"                   // 6
                + "    jump kern\n");               // 7
    }

    @Test
    void prepareResolvesLabelAtDeclarationAndAtJumpReference() {
        JsonArray atDecl = calls.prepare(B, 4, 6);
        assertEquals("zentrum", atDecl.get(0).getAsJsonObject().get("name").getAsString());
        JsonArray atRef = calls.prepare(B, 1, 9);
        assertEquals("zentrum", atRef.get(0).getAsJsonObject().get("name").getAsString());
        assertEquals(B, atRef.get(0).getAsJsonObject().get("uri").getAsString());
    }

    @Test
    void incomingCallsOverThreeLevelsAreExact() {
        JsonObject root = prepared(B, 4, 6);
        List<Set<String>> levels = walkIncoming(root, 3);
        assertEquals(Set.of("kern", "mitte"), levels.get(0), "Ebene 1");
        assertEquals(Set.of("start", "ende", "nebenA", "nebenB"), levels.get(1), "Ebene 2");
        assertEquals(Set.of("zentrum"), levels.get(2), "Ebene 3 (Zyklus über ende -> kern -> zentrum)");
    }

    @Test
    void incomingCallsReportCallerFileAndRanges() {
        JsonObject root = prepared(B, 4, 6);
        JsonArray callers = calls.incoming(root);
        JsonObject mitte = null;
        for (int i = 0; i < callers.size(); i++) {
            JsonObject entry = callers.get(i).getAsJsonObject();
            if ("mitte".equals(entry.getAsJsonObject("from").get("name").getAsString())) {
                mitte = entry;
            }
        }
        assertTrue(mitte != null, "mitte muss als Aufrufer von zentrum erscheinen");
        JsonObject range = mitte.getAsJsonArray("fromRanges").get(0).getAsJsonObject();
        assertEquals(3, range.getAsJsonObject("start").get("line").getAsInt());
        assertEquals(9, range.getAsJsonObject("start").get("character").getAsInt());
        assertEquals(B, mitte.getAsJsonObject("from").get("uri").getAsString());
    }

    @Test
    void outgoingCallsFollowJumpEdgesInsideBody() {
        JsonArray out = calls.outgoing(prepared(B, 4, 6));
        assertEquals(1, out.size());
        assertEquals("ende", out.get(0).getAsJsonObject().getAsJsonObject("to").get("name").getAsString());
        assertEquals(1, out.get(0).getAsJsonObject().getAsJsonArray("fromRanges").size());
    }

    @Test
    void cycleIsVisitedOnceAndWalkingTerminates() {
        JsonObject kern = prepared(B, 0, 6);
        Set<String> seen = new LinkedHashSet<>();
        List<JsonObject> frontier = new ArrayList<>(List.of(kern));
        int steps = 0;
        while (!frontier.isEmpty() && steps < 100) {
            List<JsonObject> next = new ArrayList<>();
            for (JsonObject f : frontier) {
                for (int i = 0; i < calls.outgoing(f).size(); i++) {
                    JsonObject to = calls.outgoing(f).get(i).getAsJsonObject().getAsJsonObject("to");
                    if (seen.add(to.get("name").getAsString())) {
                        next.add(to);
                    }
                }
            }
            frontier = next;
            steps++;
        }
        assertTrue(frontier.isEmpty(), "Traversierung muss am Zyklus enden");
        assertEquals(Set.of("zentrum", "ende", "kern"), seen, "kern -> zentrum -> ende -> kern schließt den Zyklus");
    }

    private JsonObject prepared(String uri, int line, int character) {
        return calls.prepare(uri, line, character).get(0).getAsJsonObject();
    }

    /**
     * Geht die eingehenden Aufrufe ebenenweise ab; je Ebene wird die Menge der Aufrufernamen gesammelt.
     */
    private List<Set<String>> walkIncoming(JsonObject root, int depth) {
        List<Set<String>> levels = new ArrayList<>();
        List<JsonObject> frontier = List.of(root);
        for (int d = 0; d < depth; d++) {
            Set<String> names = new HashSet<>();
            List<JsonObject> next = new ArrayList<>();
            for (JsonObject f : frontier) {
                JsonArray callers = calls.incoming(f);
                for (int i = 0; i < callers.size(); i++) {
                    JsonObject from = callers.get(i).getAsJsonObject().getAsJsonObject("from");
                    names.add(from.get("name").getAsString());
                    next.add(from);
                }
            }
            levels.add(names);
            frontier = next;
        }
        return levels;
    }
}

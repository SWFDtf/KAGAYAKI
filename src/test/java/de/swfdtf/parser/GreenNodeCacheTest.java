package de.swfdtf.parser;

import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5224}: inkrementelles Reparsing per Red-Green-Tree — ein Einzelzeichen-Edit in einer
 * 10.000-Zeilen-Datei reparst in unter 1 ms und teilt über 99 % der Knoten mit dem Vorgänger.
 */
class GreenNodeCacheTest {

    /** Erzeugt eine gemischte vJava-Datei (VN-Labels, Kernsprache, Java-Block) mit genau {@code lines} Zeilen. */
    static String bigSource(int lines) {
        StringBuilder sb = new StringBuilder();
        int n = 0;
        int block = 0;
        while (n < lines) {
            String[] chunk = switch (block % 4) {
                case 0 -> new String[]{
                    "label szene_" + block + ":",
                    "    scene bg_wald with dissolve",
                    "    e \"Zeile " + block + " der Geschichte.\"  # Kommentar",
                    "    if punkte > " + block + ":",
                    "        $ punkte = punkte + 1",
                    "    else:",
                    "        jump ende",
                    ""};
                case 1 -> new String[]{
                    "def f" + block + "(x: Int, y: Int) -> Int:",
                    "    let s = x * 2 + y",
                    "    while s > 100:",
                    "        s = s - 7",
                    "    return s",
                    ""};
                case 2 -> new String[]{
                    "define c" + block + " = Character(\"Figur " + block + "\", color=\"#a0b0c0\")",
                    "menu wahl_" + block + ":",
                    "    \"Links\" if mut -> jump links",
                    "    \"Rechts\":",
                    "        call rechts(" + block + ")",
                    ""};
                default -> new String[]{
                    ":: Kode für VN: Hilfe " + block + " @->{",
                    "    int x = " + block + "; // }<<",
                    "}<<",
                    ""};
            };
            for (String line : chunk) {
                if (n++ < lines) {
                    sb.append(line).append('\n');
                }
            }
            block++;
        }
        return sb.toString();
    }

    private static Set<GreenElement> identitySet(GreenElement root) {
        Set<GreenElement> set = Collections.newSetFromMap(new IdentityHashMap<>());
        Deque<GreenElement> stack = new ArrayDeque<>();
        stack.push(root);
        while (!stack.isEmpty()) {
            GreenElement e = stack.pop();
            if (set.add(e) && e instanceof GreenNode n) {
                for (GreenElement c : n.children()) {
                    stack.push(c);
                }
            }
        }
        return set;
    }

    /** Zählt Baumpositionen des neuen Baums: {@code [gesamt, geteilt]} (Teilbaum eines geteilten Knotens zählt mit). */
    private static long[] sharing(GreenNode oldRoot, GreenNode newRoot) {
        Set<GreenElement> old = identitySet(oldRoot);
        long[] counts = new long[2];
        count(newRoot, old, false, counts);
        return counts;
    }

    private static void count(GreenElement e, Set<GreenElement> old, boolean shared, long[] counts) {
        boolean s = shared || old.contains(e);
        counts[0]++;
        if (s) {
            counts[1]++;
        }
        if (e instanceof GreenNode n) {
            for (GreenElement c : n.children()) {
                count(c, old, s, counts);
            }
        }
    }

    private static long[] sharingOfNodesOnly(GreenNode oldRoot, GreenNode newRoot) {
        Set<GreenElement> old = identitySet(oldRoot);
        long[] counts = new long[2];
        countNodes(newRoot, old, false, counts);
        return counts;
    }

    private static void countNodes(GreenNode n, Set<GreenElement> old, boolean shared, long[] counts) {
        boolean s = shared || old.contains(n);
        counts[0]++;
        if (s) {
            counts[1]++;
        }
        for (GreenElement c : n.children()) {
            if (c instanceof GreenNode child) {
                countNodes(child, old, s, counts);
            }
        }
    }

    @Test
    void singleCharacterEditInTenThousandLineFileReparsesUnderOneMillisecondAndSharesOverNinetyNinePercent() {
        String src = bigSource(10_000);
        assertEquals(10_000, src.split("\n", -1).length - 1);
        VJavaSyntaxTree base = VJavaCstParser.parse(src);
        assertEquals(src, base.print());

        int target = src.indexOf("Zeile 800 der");
        assertTrue(target > 0);
        VJavaSyntaxTree.Edit insert = new VJavaSyntaxTree.Edit(target + 6, 0, "X");
        VJavaSyntaxTree.Edit delete = new VJavaSyntaxTree.Edit(src.indexOf("let s = x * 2", src.length() / 2) + 4,
                1, "");

        // Aufwärmen (JIT), danach bester von 50 Läufen je Edit-Art.
        for (int i = 0; i < 2_000; i++) {
            VJavaCstParser.reparse(base, i % 2 == 0 ? insert : delete);
        }
        long best = Long.MAX_VALUE;
        VJavaSyntaxTree edited = null;
        for (int i = 0; i < 50; i++) {
            long t0 = System.nanoTime();
            edited = VJavaCstParser.reparse(base, insert);
            long t1 = System.nanoTime();
            VJavaCstParser.reparse(base, delete);
            best = Math.min(best, t1 - t0);
        }
        assertTrue(best < 1_000_000L, "Inkrementeller Reparse zu langsam: " + best + " ns");

        String expected = insert.apply(src);
        assertEquals(expected, edited.print());
        assertTrue(edited.reparse().incremental());
        assertTrue(edited.reparse().reparsedLength() < 1_000,
                "Neu geparster Bereich zu groß: " + edited.reparse());
        assertEquals(VJavaCstParser.parse(expected).root().dump(), edited.root().dump());

        long[] all = sharing(base.green(), edited.green());
        double ratio = all[1] / (double) all[0];
        assertTrue(ratio > 0.99, "Nur " + ratio + " geteilt (" + all[1] + "/" + all[0] + ")");
        long[] nodes = sharingOfNodesOnly(base.green(), edited.green());
        double nodeRatio = nodes[1] / (double) nodes[0];
        assertTrue(nodeRatio > 0.99, "Nur " + nodeRatio + " der Knoten geteilt (" + nodes[1] + "/" + nodes[0] + ")");
        assertTrue(all[0] - all[1] < 200, "Zu viele neue Elemente: " + (all[0] - all[1]));

        // Gegenprobe: ein vollständiger Parse mit frischem Cache teilt nichts mit dem Vorgänger.
        long[] fresh = sharing(base.green(), VJavaCstParser.parse(expected).green());
        assertEquals(0, fresh[1]);
    }

    @Test
    void reparseTimeDoesNotGrowWithFileSizeBeyondRootChildScan() {
        VJavaSyntaxTree small = VJavaCstParser.parse(bigSource(1_000));
        VJavaSyntaxTree large = VJavaCstParser.parse(bigSource(10_000));
        int offSmall = small.text().indexOf("Zeile 100 der") + 3;
        int offLarge = large.text().indexOf("Zeile 100 der") + 3;
        VJavaSyntaxTree a = VJavaCstParser.reparse(small, new VJavaSyntaxTree.Edit(offSmall, 0, "Q"));
        VJavaSyntaxTree b = VJavaCstParser.reparse(large, new VJavaSyntaxTree.Edit(offLarge, 0, "Q"));
        assertEquals(a.reparse().reparsedLength(), b.reparse().reparsedLength(),
                "Neu geparster Bereich muss unabhängig von der Dateigröße sein");
    }

    @Test
    void incrementalReparseMatchesFullParseForRandomEditSequences() {
        String[] inserts = {"x", " ", "    ", "\n", "\n    ", ":", "\"", "(", ")", "else:\n    pass\n", "elif a:",
            "@->{", "}<<", "#", "label neu:\n", "\r\n", "if b:\n", "=>", "def g(", "\t"};
        Random rnd = new Random(5224);
        VJavaSyntaxTree tree = VJavaCstParser.parse(bigSource(400));
        int incremental = 0;
        for (int step = 0; step < 400; step++) {
            String text = tree.text();
            int offset = rnd.nextInt(text.length() + 1);
            int deleted = rnd.nextInt(4) == 0 ? Math.min(text.length() - offset, rnd.nextInt(12)) : 0;
            String insert = rnd.nextInt(3) == 0 ? "" : inserts[rnd.nextInt(inserts.length)];
            VJavaSyntaxTree.Edit edit = new VJavaSyntaxTree.Edit(offset, deleted, insert);
            VJavaSyntaxTree next = VJavaCstParser.reparse(tree, edit);
            String expectedText = edit.apply(text);
            assertEquals(expectedText, next.print(), "Schritt " + step);
            assertEquals(VJavaCstParser.parse(expectedText).root().dump(), next.root().dump(),
                    "Inkrementeller Baum weicht vom vollständigen Parse ab (Schritt " + step + ", " + edit + ")");
            if (next.reparse().incremental()) {
                incremental++;
            }
            tree = next;
        }
        assertTrue(incremental > 300, "Zu selten inkrementell: " + incremental);
    }

    @Test
    void cacheInternsTokensAndSmallNodes() {
        GreenNodeCache cache = new GreenNodeCache();
        GreenToken a = cache.token(VJavaSyntaxKind.IDENT, "held");
        assertSame(a, cache.token(VJavaSyntaxKind.IDENT, "held"));
        assertNotSame(a, cache.token(VJavaSyntaxKind.STRING, "held"));
        GreenNode name1 = cache.node(VJavaSyntaxKind.NAME, List.of(a));
        assertSame(name1, cache.node(VJavaSyntaxKind.NAME, List.of(a)));
        assertTrue(cache.hits() >= 2);

        VJavaSyntaxTree first = VJavaCstParser.parse("label a:\n    jump b\n", cache);
        VJavaSyntaxTree second = VJavaCstParser.parse("label c:\n    jump b\n", cache);
        GreenNode jumpA = first.root().descendants().stream()
                .filter(n -> n.kind() == VJavaSyntaxKind.NAME && n.text().equals("b")).findFirst().orElseThrow()
                .green();
        GreenNode jumpC = second.root().descendants().stream()
                .filter(n -> n.kind() == VJavaSyntaxKind.NAME && n.text().equals("b")).findFirst().orElseThrow()
                .green();
        assertSame(jumpA, jumpC, "Identische kleine Teilbäume werden geteilt");
    }

    @Test
    void redNodesProvideAbsoluteOffsetsAndParentPointers() {
        String src = "label start:\n    e \"Hallo\"\n    jump ende\n";
        VJavaSyntaxTree tree = VJavaCstParser.parse(src);
        for (SyntaxNode n : tree.root().descendants()) {
            int expected = n.offset();
            for (SyntaxElement c : n.children()) {
                assertEquals(expected, c.offset());
                assertSame(n, c.parent());
                assertEquals(src.substring(c.offset(), c.endOffset()), c.text());
                expected = c.endOffset();
            }
            assertEquals(n.endOffset(), expected);
        }
        SyntaxToken ende = tree.root().tokenAt(src.indexOf("ende"));
        assertEquals("ende", ende.text());
        assertEquals(VJavaSyntaxKind.NAME, ende.parent().kind());
        assertEquals(VJavaSyntaxKind.JUMP_STMT, ende.parent().parent().kind());
    }
}

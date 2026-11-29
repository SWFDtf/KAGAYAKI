package de.swfdtf.tools;

import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.VJavaAst;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * P0-Welle 10, Ziel {@code #2627}: XLIFF-2.1-Brücke. Round-Trip Export → externes Übersetzungs-Edit (DOM-basiertes
 * CAT-Werkzeug: Text ersetzen, Inline-Codes umstellen, Status setzen, neu serialisieren) → Re-Import erhält alle
 * {@code {color}}-, {@code [var]}- und {@code {w}}-Tags bitidentisch.
 */
class Xliff21BridgeTest {

    private static final String NS = Xliff21Bridge.NAMESPACE;

    private static List<Xliff21Bridge.Unit> demoUnitsWithEdgeCases() {
        VJavaAst.ProjectAst project = ProjectScanner.scan(Path.of("demo/project"));
        List<Xliff21Bridge.Unit> units = new ArrayList<>(new Xliff21Bridge().collectUnits(project));
        List<Xliff21Bridge.Note> notes = List.of(new Xliff21Bridge.Note("speaker", "zwerg"));
        units.add(new Xliff21Bridge.Unit("synthetic.1", "synthetic.vjava", notes,
                "Warte{w} kurz{w=0.5} – {color=#ff0000}rot {b}fett{/b}{/color} für [spieler_name]!",
                "", Xliff21Bridge.SegmentState.INITIAL));
        units.add(new Xliff21Bridge.Unit("synthetic.2", "synthetic.vjava", notes,
                "Offen {i}ohne Ende, {/b} Schluss ohne Anfang, [[kein Tag]] und {{auch keiner}} & <xml> \"q\"",
                "", Xliff21Bridge.SegmentState.INITIAL));
        units.add(new Xliff21Bridge.Unit("synthetic.3", "synthetic.vjava", List.of(),
                "{a=codex:x}{color=#a371f7}verschachtelt{/color}{/a}{p}{nw}", "", Xliff21Bridge.SegmentState.INITIAL));
        units.add(new Xliff21Bridge.Unit("synthetic.4", "synthetic.vjava", List.of(),
                "{b}gekreuzt {i}falsch{/b} verschachtelt{/i}", "", Xliff21Bridge.SegmentState.INITIAL));
        return units;
    }

    @Test
    void exportProducesXliff21WithNotesStatesAndProtectedCodes() throws IOException {
        Xliff21Bridge bridge = new Xliff21Bridge();
        List<Xliff21Bridge.Unit> units = demoUnitsWithEdgeCases();
        assertTrue(units.size() > 50, "Demo-Projekt liefert zu wenige Dialogzeilen: " + units.size());
        String xml = bridge.export(units, "deutsch", "english");
        assertTrue(xml.contains("version=\"2.1\" srcLang=\"de\" trgLang=\"en\""));
        assertTrue(xml.contains("<pc id=\"s"), "gepaarte Tags als <pc>");
        assertTrue(xml.contains("<ph id=\"s"), "Platzhalter als <ph>");
        assertTrue(xml.contains(">{color=#a371f7}</data>"));
        assertTrue(xml.contains(">[spiegel_antwort]</data>"));
        assertTrue(xml.contains("<note category=\"speaker\">"));
        assertTrue(xml.contains("state=\"initial\""));

        List<Xliff21Bridge.Unit> back = bridge.importXliff(xml);
        assertEquals(units.size(), back.size());
        for (int i = 0; i < units.size(); i++) {
            assertEquals(units.get(i).id(), back.get(i).id());
            assertEquals(units.get(i).source(), back.get(i).source(), "verlustfreie Quelle " + units.get(i).id());
            assertEquals(units.get(i).notes(), back.get(i).notes());
            assertEquals(units.get(i).file(), back.get(i).file());
            assertEquals(Xliff21Bridge.SegmentState.INITIAL, back.get(i).state());
        }
    }

    @Test
    void roundTripThroughExternalTranslationEditKeepsAllTagsBitIdentical() throws Exception {
        Xliff21Bridge bridge = new Xliff21Bridge();
        List<Xliff21Bridge.Unit> units = demoUnitsWithEdgeCases();
        String exported = bridge.export(units, "deutsch", "english");
        String edited = simulateCatTool(exported);
        List<Xliff21Bridge.Unit> imported = bridge.importXliff(edited);
        assertEquals(units.size(), imported.size());

        int totalTags = 0;
        int colorTags = 0;
        int varTags = 0;
        int waitTags = 0;
        Xliff21Bridge.SegmentState[] states = Xliff21Bridge.SegmentState.values();
        for (int i = 0; i < imported.size(); i++) {
            Xliff21Bridge.Unit u = imported.get(i);
            assertEquals(units.get(i).source(), u.source());
            assertFalse(u.target().isEmpty(), u.id());
            assertTrue(u.target().contains("EN:"), u.id());
            assertEquals(List.of(), Xliff21Bridge.validateTags(u), u.id());
            List<String> sourceTags = new ArrayList<>(Xliff21Bridge.extractTags(u.source()));
            List<String> targetTags = new ArrayList<>(Xliff21Bridge.extractTags(u.target()));
            sourceTags.sort(null);
            targetTags.sort(null);
            assertEquals(sourceTags, targetTags, "Tag-Multimenge " + u.id());
            assertEquals(states[1 + i % 3], u.state());
            totalTags += sourceTags.size();
            colorTags += (int) sourceTags.stream().filter(t -> t.startsWith("{color") || t.equals("{/color}")).count();
            varTags += (int) sourceTags.stream().filter(t -> t.startsWith("[")).count();
            waitTags += (int) sourceTags.stream().filter(t -> t.equals("{w}") || t.startsWith("{w=")).count();
        }
        assertTrue(totalTags > 40, "zu wenige Tags im Round-Trip: " + totalTags);
        assertTrue(colorTags >= 4 && varTags >= 5 && waitTags == 2,
                "color=" + colorTags + " var=" + varTags + " w=" + waitTags);

        String block = bridge.toTranslateStringsBlock(imported, "english");
        assertTrue(block.startsWith("translate english strings:\n"));
        assertTrue(block.contains("\\\"q\\\""), "Anführungszeichen werden für .vjava maskiert");
    }

    /** Ersetzt Text durch eine Pseudo-Übersetzung, verschiebt den ersten Platzhalter ans Ende und setzt Status. */
    private static String simulateCatTool(String xml) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        Document doc = factory.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
        NodeList segments = doc.getElementsByTagNameNS(NS, "segment");
        String[] states = {"translated", "reviewed", "final"};
        for (int i = 0; i < segments.getLength(); i++) {
            Element segment = (Element) segments.item(i);
            Element source = (Element) segment.getElementsByTagNameNS(NS, "source").item(0);
            Element target = doc.createElementNS(NS, "target");
            for (Node child = source.getFirstChild(); child != null; child = child.getNextSibling()) {
                target.appendChild(child.cloneNode(true));
            }
            translateTextNodes(target);
            NodeList phs = target.getElementsByTagNameNS(NS, "ph");
            if (phs.getLength() > 1) {
                Node first = phs.item(0);
                first.getParentNode().removeChild(first);
                target.appendChild(first);
            }
            target.insertBefore(doc.createTextNode("EN: "), target.getFirstChild());
            segment.appendChild(target);
            segment.setAttribute("state", states[i % 3]);
        }
        Transformer transformer = TransformerFactory.newInstance().newTransformer();
        transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
        StringWriter out = new StringWriter();
        transformer.transform(new DOMSource(doc), new StreamResult(out));
        return out.toString();
    }

    private static void translateTextNodes(Node node) {
        for (Node child = node.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (child.getNodeType() == Node.TEXT_NODE) {
                child.setNodeValue(child.getNodeValue().toUpperCase(Locale.ROOT));
            } else {
                translateTextNodes(child);
            }
        }
    }

    @Test
    void tagProtectionRejectsUnknownCodesAndReportsLostTags() throws IOException {
        Xliff21Bridge bridge = new Xliff21Bridge();
        String forged = "<?xml version=\"1.0\"?><xliff xmlns=\"" + NS + "\" version=\"2.1\" srcLang=\"de\">"
                + "<file id=\"f1\"><unit id=\"u1\"><segment><source>a<ph id=\"1\" dataRef=\"evil\"/></source>"
                + "</segment></unit></file></xliff>";
        assertThrows(IOException.class, () -> bridge.importXliff(forged));
        String doctype = "<?xml version=\"1.0\"?><!DOCTYPE x [<!ENTITY e SYSTEM \"file:///etc/passwd\">]>"
                + "<xliff xmlns=\"" + NS + "\" version=\"2.1\"/>";
        assertThrows(IOException.class, () -> bridge.importXliff(doctype));
        assertThrows(IOException.class, () -> bridge.importXliff("<xliff version=\"1.2\"/>"));

        Xliff21Bridge.Unit lost = new Xliff21Bridge.Unit("x", "", List.of(), "{color=#f00}rot{/color} [name]{w}",
                "red [name] {w=1}", Xliff21Bridge.SegmentState.TRANSLATED);
        List<String> problems = Xliff21Bridge.validateTags(lost);
        assertEquals(4, problems.size(), problems.toString());
        assertTrue(problems.stream().anyMatch(p -> p.contains("{color=#f00}")));
        assertTrue(problems.stream().anyMatch(p -> p.contains("unbekannter Tag im Ziel: {w=1}")));
        assertEquals(List.of("{color=#f00}", "{/color}", "[name]", "{w}"),
                Xliff21Bridge.extractTags("{color=#f00}rot{/color} [[x]] {{y}} [name]{w}"));
    }

    @Test
    void existingTargetsAreExportedAndReimported() throws IOException {
        Xliff21Bridge bridge = new Xliff21Bridge();
        Xliff21Bridge.Unit unit = new Xliff21Bridge.Unit("start.1", "main.vjava",
                List.of(new Xliff21Bridge.Note("label", "start")), "{b}Hallo{/b} [name]{w}",
                "{b}Hello{/b} [name]{w}", Xliff21Bridge.SegmentState.REVIEWED);
        List<Xliff21Bridge.Unit> back = bridge.importXliff(bridge.export(List.of(unit), "de", "en"));
        assertEquals(List.of(unit), back);
    }
}

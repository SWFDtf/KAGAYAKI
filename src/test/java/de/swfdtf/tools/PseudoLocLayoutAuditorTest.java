package de.swfdtf.tools;

import de.swfdtf.math.Rect2f;
import de.swfdtf.tools.PseudoLocLayoutAuditor.Finding;
import de.swfdtf.ui.TextButton;
import de.swfdtf.ui.UiNode;
import de.swfdtf.ui.VBox;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link PseudoLocLayoutAuditor} ({@code #2644}, ohne GL-Kontext). */
class PseudoLocLayoutAuditorTest {

    private static final String LONG_PSEUDO = PseudoLocEngine.transform(
            "Bestätigen Sie die Speicherung Ihres Spielstands jetzt", PseudoLocEngine.Profile.DE_EXPANSION, "S0007");

    /** Lege Kinder auf feste Rechtecke, damit sich Textknoten gezielt überlappen. */
    private static final class FixedRects extends UiNode {
        @Override
        public void layout(Rect2f resolvedBounds) {
            super.layout(resolvedBounds);
            getChildren().get(0).layout(new Rect2f(0, 0, 200, 40));
            getChildren().get(1).layout(new Rect2f(100, 10, 200, 40));
        }
    }

    private static PrintStream capture(ByteArrayOutputStream bytes) {
        return new PrintStream(bytes, true, StandardCharsets.UTF_8);
    }

    @Test
    void overflowingPseudoButtonIsReportedWithExactWidgetPath() {
        VBox root = new VBox();
        root.setId("root");
        TextButton ok = new TextButton(LONG_PSEUDO, () -> { });
        ok.setId("ok-button");
        ok.setPreferredSize(120.0f, 40.0f);
        root.addChild(ok);
        root.layout(new Rect2f(0, 0, 400, 300));

        List<Finding> findings = PseudoLocLayoutAuditor.audit(root);
        assertTrue(findings.stream().anyMatch(f -> f.code().equals(PseudoLocLayoutAuditor.CODE_TEXT_OVERFLOW)
                && f.path().equals("root/ok-button")), findings.toString());
    }

    @Test
    void reportExitsWithCodeOneOnDefectAndZeroWhenClean() {
        VBox root = new VBox();
        root.setId("root");
        TextButton ok = new TextButton(LONG_PSEUDO, () -> { });
        ok.setId("ok-button");
        ok.setPreferredSize(120.0f, 40.0f);
        root.addChild(ok);
        root.layout(new Rect2f(0, 0, 400, 300));
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        assertEquals(1, PseudoLocLayoutAuditor.run(root, capture(out)));
        assertTrue(out.toString(StandardCharsets.UTF_8).contains("root/ok-button"));

        VBox clean = new VBox();
        clean.setId("root");
        TextButton short1 = new TextButton("OK", () -> { });
        short1.setId("ok-button");
        short1.setPreferredSize(300.0f, 60.0f);
        clean.addChild(short1);
        clean.layout(new Rect2f(0, 0, 400, 300));
        assertEquals(0, PseudoLocLayoutAuditor.run(clean, capture(new ByteArrayOutputStream())));
    }

    @Test
    void overlappingSiblingTextNodesAreReported() {
        FixedRects root = new FixedRects();
        root.setId("root");
        TextButton a = new TextButton("A", () -> { });
        a.setId("a");
        TextButton b = new TextButton("B", () -> { });
        b.setId("b");
        root.addChild(a);
        root.addChild(b);
        root.layout(new Rect2f(0, 0, 400, 300));
        List<Finding> findings = PseudoLocLayoutAuditor.audit(root);
        assertTrue(findings.stream().anyMatch(f -> f.code().equals(PseudoLocLayoutAuditor.CODE_TEXT_OVERLAP)
                && f.message().contains("root/a") && f.message().contains("root/b")), findings.toString());
    }
}

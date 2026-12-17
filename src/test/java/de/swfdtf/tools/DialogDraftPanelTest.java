package de.swfdtf.tools;

import de.swfdtf.ai.AiCapability;
import de.swfdtf.ai.AiProjectPolicy;
import de.swfdtf.ai.AiProvider;
import de.swfdtf.ai.AiProviderRegistry;
import de.swfdtf.ai.AiRequest;
import de.swfdtf.ai.AiResponse;
import de.swfdtf.ai.DialogDraftAssistant;
import de.swfdtf.ai.DialogDraftProposal;
import de.swfdtf.math.Rect2f;
import de.swfdtf.ui.TextButton;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für Dialog-Entwurfsassistent und Panel ({@code #6036}). */
class DialogDraftPanelTest {

    private static final String SCRIPT = "label start:\r\n    anna \"Hallo {b}du{/b}.\"\r\n    return\r\n";

    @TempDir
    Path dir;

    private static DialogDraftAssistant assistant() {
        AiProviderRegistry registry = new AiProviderRegistry(AiProjectPolicy.LOCAL_ONLY);
        registry.register(new AiProvider() {
            @Override
            public String id() {
                return "scripted";
            }

            @Override
            public boolean remote() {
                return false;
            }

            @Override
            public Set<AiCapability> capabilities() {
                return Set.of(AiCapability.TEXT_GENERATION);
            }

            @Override
            public AiResponse generate(AiRequest request) {
                return new AiResponse(id(), "test", "1", request.capability(), "text/plain",
                        "Sei gegrüßt.\nNa, \"Fremder\"?".getBytes(StandardCharsets.UTF_8));
            }
        });
        return new DialogDraftAssistant(registry);
    }

    private static void press(DialogDraftPanel panel, TextButton button) {
        Rect2f b = button.getBounds();
        float x = b.x() + b.width() / 2;
        float y = b.y() + b.height() / 2;
        panel.dispatchMouseDown(x, y, 0);
        panel.dispatchMouseUp(x, y, 0);
    }

    @Test
    void proposalAppearsAsDiffAndChangesFileOnlyAfterConfirmation() throws IOException {
        Path file = Files.writeString(dir.resolve("a.vjava"), SCRIPT);
        List<DialogDraftProposal> proposals = assistant().propose(file, 2, DialogDraftAssistant.Kind.ALTERNATIVE);
        DialogDraftPanel panel = new DialogDraftPanel();
        panel.layout(new Rect2f(0, 0, 900, 600));
        panel.show(proposals);

        assertEquals(List.of("@@ a.vjava, Zeile 2 @@", "-     anna \"Hallo {b}du{/b}.\"",
                "+     anna \"Sei gegrüßt.\""), panel.diffRows());
        assertEquals(SCRIPT, Files.readString(file));

        press(panel, panel.rejectButton());
        assertEquals(SCRIPT, Files.readString(file));
        assertEquals("+     anna \"Na, \\\"Fremder\\\"?\"", panel.diffRows().get(2));
        assertEquals(SCRIPT, Files.readString(file));

        press(panel, panel.acceptButton());
        assertEquals("Übernommen", panel.status());
        assertEquals(SCRIPT.replace("Hallo {b}du{/b}.", "Na, \\\"Fremder\\\"?"), Files.readString(file));
        assertTrue(proposals.get(1).applied());
    }

    @Test
    void continuationInsertsAfterMarkedLineAndStaleProposalsAreRefused() throws IOException {
        Path file = Files.writeString(dir.resolve("b.vjava"), SCRIPT);
        DialogDraftProposal proposal = assistant().propose(file, 2, DialogDraftAssistant.Kind.CONTINUATION).get(0);
        assertEquals("  ", proposal.diff().get(1).substring(0, 2));

        Files.writeString(file, SCRIPT + "# geändert\r\n");
        assertThrows(IOException.class, proposal::confirm);
        assertEquals(SCRIPT + "# geändert\r\n", Files.readString(file));

        Files.writeString(file, SCRIPT);
        proposal.confirm();
        assertEquals(SCRIPT.replace("{/b}.\"\r\n", "{/b}.\"\r\n    anna \"Sei gegrüßt.\"\r\n"),
                Files.readString(file));
    }

    @Test
    void nonDialogueLineIsRejected() throws IOException {
        Path file = Files.writeString(dir.resolve("c.vjava"), SCRIPT);

        assertThrows(IllegalArgumentException.class,
                () -> assistant().propose(file, 1, DialogDraftAssistant.Kind.ALTERNATIVE));
    }
}

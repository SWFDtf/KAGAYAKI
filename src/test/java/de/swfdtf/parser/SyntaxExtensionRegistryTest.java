package de.swfdtf.parser;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.tools.VJavaScriptFormatter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Plugin-Statement {@code quest start "x"}: Parsen, Ausführen und Formatieren ({@code #5333}). */
class SyntaxExtensionRegistryTest {

    @BeforeEach
    void register() {
        SyntaxExtensionRegistry.global().register("quest start {name:string}");
    }

    @AfterEach
    void unregister() {
        SyntaxExtensionRegistry.global().unregister("quest", "start");
    }

    @Test
    void pluginStatementIsParsedAndReachesTheHostHandler(@TempDir Path project) throws IOException {
        String source = "label start:\n    quest start \"x\"\n    pause\n";
        VJavaAst.HostCommandStatement statement = (VJavaAst.HostCommandStatement) VJavaParser
                .parse(Path.of("s.vjava"), source).labels().get(0).statements().get(0);
        assertEquals(new VJavaAst.HostCommandStatement("quest", "start", List.of("\"x\""), "s.vjava", 2), statement);

        Files.writeString(project.resolve("script.vjava"), source);
        ScriptRuntime runtime = new ScriptRuntime(ProjectScanner.scan(project),
                new EngineAPI(EngineConfig.builder().headless(true).build()));
        List<Object> started = new ArrayList<>();
        runtime.setHostCommandHandler("quest",
                (command, arguments, evaluator) -> started.add(command + ":" + evaluator.apply(arguments.get(0))));
        runtime.start("start");
        assertEquals(List.of("start:x"), started);
    }

    @Test
    void formatterNormalizesThePluginStatement() {
        assertEquals("label a:\n    quest start \"zwei  Leerzeichen\" # c\n", new VJavaScriptFormatter()
                .format("label a:\n\tquest   start \t \"zwei  Leerzeichen\"   # c\n"));
    }

    @Test
    void unregisteredOrInvalidFormsAreRejected() {
        assertThrows(VJavaParseException.class,
                () -> VJavaParser.parse(Path.of("s.vjava"), "label a:\n    quest stop \"x\"\n"));
        assertThrows(IllegalArgumentException.class,
                () -> SyntaxExtensionRegistry.global().register("quest start {name:string}"));
        assertThrows(IllegalArgumentException.class,
                () -> SyntaxExtensionRegistry.global().register("jump to {l:ident}"));
        assertThrows(IllegalArgumentException.class, () -> SyntaxExtensionRegistry.global().register("quest"));
    }
}

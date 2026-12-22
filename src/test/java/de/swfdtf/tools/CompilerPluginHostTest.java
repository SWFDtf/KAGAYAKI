package de.swfdtf.tools;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanztest für {@code #5344}: ein Beispiel-Plugin fügt einen Pass hinzu, der im IR-Explorer sichtbar ist. */
class CompilerPluginHostTest {

    private static final String SOURCE = """
            module p
            def twice(n: Int) -> Int = n * 2
            """;

    @Test
    void pluginPassIsVisibleInTheStudioIrExplorer(@TempDir Path dir) throws Exception {
        Path project = ProjectTemplateGenerator.generate(
                dir.resolve("p"), "Ir", null, "2D", ProjectTemplateGenerator.TemplateType.MINIMAL);
        Path script = project.resolve("p.vjava");
        Files.writeString(script, SOURCE, StandardCharsets.UTF_8);
        StudioWindowController studio = new StudioWindowController();
        studio.init(new EngineAPI(EngineConfig.builder().projectDir(project).headless(true).build()), 0L, 0L);
        studio.getCompilerPlugins().register(new StrengthReductionPlugin());
        studio.openFileInEditor(script, 1);

        IrExplorerView view = studio.openIrExplorer().orElseThrow();

        int index = view.passButtons().size() - 1;
        assertTrue(view.passButtons().get(index).getText().endsWith(StrengthReductionPlugin.PASS),
                view.passButtons().get(index).getText());
        view.selectPass(index);
        assertTrue(view.lines().stream().anyMatch(
                l -> l.kind() == IrExplorerView.Kind.REMOVED && l.text().contains("= mul")), view.lines().toString());
        assertTrue(view.lines().stream().anyMatch(
                l -> l.kind() == IrExplorerView.Kind.ADDED && l.text().contains("= add %0, %0")),
                view.lines().toString());
    }

    @Test
    void pluginsAreDiscoveredAsServices(@TempDir Path dir) throws Exception {
        Path services = Files.createDirectories(dir.resolve("META-INF/services"));
        Files.writeString(services.resolve(CompilerPluginHost.Plugin.class.getName()),
                StrengthReductionPlugin.class.getName() + "\n");
        try (URLClassLoader loader = new URLClassLoader(new URL[] {dir.toUri().toURL()},
                getClass().getClassLoader())) {
            assertEquals(List.of("example.strength-reduction"), CompilerPluginHost.discover(loader).plugins());
        }
    }

    @Test
    void diagnosticsAndCodegenHooksTakeEffectAndDuplicatesAreRejected() {
        CompilerPluginHost host = new CompilerPluginHost();
        host.register(new CompilerPluginHost.Plugin() {
            @Override
            public String id() {
                return "t";
            }

            @Override
            public void register(CompilerPluginHost.Registry registry) {
                registry.diagnostic(m -> List.of(new CompilerPluginHost.Diagnostic(null,
                        m.functions().get(0).anchor(), m.functions().size() + " Funktionen")));
                registry.codegen(new CompilerPluginHost.CodegenHook() {
                    @Override
                    public String afterJavaScript(String source) {
                        return "// hook\n" + source;
                    }
                });
            }
        });
        host.register(new StrengthReductionPlugin());
        KagayakiIr.Module module = IrLowering.lowerSource("p.vjava", SOURCE);
        CompilerPluginHost.Diagnostic d = host.diagnose(module).get(0);
        assertEquals("t", d.plugin());
        assertEquals("1 Funktionen", d.message());
        String js = new String(host.generate(module, CompilerPluginHost.Target.JAVASCRIPT), StandardCharsets.UTF_8);
        assertTrue(js.startsWith("// hook\n") && js.contains("i64(v0 + v0)"), js);
        assertEquals(0, host.generate(module, CompilerPluginHost.Target.WASM)[0]);
        assertThrows(IllegalArgumentException.class, () -> host.register(new StrengthReductionPlugin()));
        assertEquals(List.of("t", "example.strength-reduction"), host.plugins());
    }
}

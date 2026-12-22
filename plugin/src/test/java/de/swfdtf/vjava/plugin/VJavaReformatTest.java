package de.swfdtf.vjava.plugin;

import com.intellij.application.options.CodeStyle;
import com.intellij.openapi.actionSystem.IdeActions;
import com.intellij.openapi.fileEditor.FileDocumentManager;
import com.intellij.openapi.vfs.LocalFileSystem;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.codeStyle.LanguageCodeStyleSettingsProvider;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import de.swfdtf.tools.FormatterCli;
import de.swfdtf.vjava.plugin.format.VJavaCodeStyleSettings;
import de.swfdtf.vjava.plugin.lang.VJavaLanguage;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

/**
 * Acceptance test of #5284: "Reformat Code" followed by saving leaves byte for byte what {@code vjfmt} writes for the
 * same input file. Both run on real files on disk.
 */
public class VJavaReformatTest extends BasePlatformTestCase {

    private Path directory;

    @Override
    protected void setUp() throws Exception {
        super.setUp();
        directory = Files.createTempDirectory("vjfmt-ide").toRealPath();
        com.intellij.openapi.vfs.newvfs.impl.VfsRootAccess.allowRootAccess(getTestRootDisposable(),
                directory.toString());
    }

    public void testMessyInputs() throws IOException {
        int changed = 0;
        changed += check("tabs.vjava", "label start:\n\te \"Hallo\"   \n\n\n\n\n\tjump start\n\n\n");
        changed += check("noeol.vjava", "label start:\n    return");
        changed += check("crlf.vjava", "label start:\r\n    e \"Hallo\"  \r\n    return\r\n");
        changed += check("bom.vjava", "\uFEFFlabel start:\n    return  \n");
        changed += check("java.vjava", "label start:\n    @->{\n        int x = 1;   \n\t\t\n    }<<\n"
                + "    return   \n");
        changed += check("long.vjava", "label start:\n    $ werte = liste(" + "element, ".repeat(30)
                + "ende)\n    return\n");
        assertEquals("every input needed formatting", 6, changed);
    }

    public void testProjectConfigurationIsUsed() throws IOException {
        Files.writeString(directory.resolve(".vjavafmt.toml"),
                "width = 40\nindent = 2\nbrace_style = \"next_line\"\ndialogue_wrap = true\n");
        // the configuration is found in the directory of the file, as vjfmt does with --root
        assertEquals(1, check("toml.vjava", "screen s():\n\tframe {\n\t\ttext \"a\"\n\t}\nlabel start:\n"
                + "\te \"eins zwei drei vier fuenf sechs sieben acht neun zehn elf zwoelf\"\n"));
    }

    public void testConfigurationAtProjectRootAppliesToSubdirectories() throws IOException {
        Path base = Path.of(getProject().getBasePath());
        com.intellij.openapi.vfs.newvfs.impl.VfsRootAccess.allowRootAccess(getTestRootDisposable(), base.toString());
        Path sub = Files.createDirectories(base.resolve("vjfmt-sub/kapitel"));
        Path toml = base.resolve(".vjavafmt.toml");
        try {
            Files.writeString(toml, "indent = 2\n");
            Path ide = sub.resolve("ide.vjava");
            Path cli = sub.resolve("cli.vjava");
            Files.writeString(ide, "label start:\n\treturn\n");
            Files.writeString(cli, "label start:\n\treturn\n");
            assertEquals(0, FormatterCli.run(new String[] {"--root", base.toString(), cli.toString()},
                    new ByteArrayInputStream(new byte[0]), new PrintStream(new ByteArrayOutputStream()), System.err));
            reformat(ide);
            assertEquals("label start:\n  return\n", Files.readString(cli));
            assertEquals(Files.readString(cli), Files.readString(ide));
        } finally {
            Files.deleteIfExists(toml);
            com.intellij.openapi.util.io.FileUtil.delete(base.resolve("vjfmt-sub").toFile());
        }
    }

    public void testDemoScripts() throws IOException {
        Path demo = Path.of(System.getProperty("kagayaki.root"), "demo");
        List<Path> scripts;
        try (Stream<Path> walk = Files.walk(demo)) {
            scripts = walk.filter(p -> p.toString().endsWith(".vjava") && !p.toString().contains("/build/"))
                    .sorted().toList();
        }
        int i = 0;
        for (Path script : scripts) {
            String text = Files.readString(script).replace("    ", "\t");
            check("demo" + i++ + ".vjava", text);
        }
        assertTrue(i >= 10);
    }

    public void testSettingsPageAndOverride() throws IOException {
        LanguageCodeStyleSettingsProvider provider =
                LanguageCodeStyleSettingsProvider.forLanguage(VJavaLanguage.INSTANCE);
        assertNotNull(provider);
        assertNotNull(provider.createConfigurable(CodeStyle.getSettings(getProject()),
                CodeStyle.getSettings(getProject())));
        VJavaCodeStyleSettings settings =
                CodeStyle.getSettings(getProject()).getCustomSettings(VJavaCodeStyleSettings.class);
        settings.OVERRIDE_PROJECT_FILE = true;
        settings.INDENT = 2;
        try {
            Path file = directory.resolve("o.vjava");
            Files.writeString(file, "label start:\n\treturn\n");
            reformat(file);
            assertEquals("label start:\n  return\n", Files.readString(file));
        } finally {
            settings.OVERRIDE_PROJECT_FILE = false;
            settings.INDENT = 4;
        }
    }

    /** @return 1 if formatting changed the file, otherwise 0 */
    private int check(String name, String input) throws IOException {
        Path ide = directory.resolve(name);
        Path cli = directory.resolve("cli-" + name);
        Files.writeString(ide, input);
        Files.writeString(cli, input);
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        int exit = FormatterCli.run(new String[] {"--root", directory.toString(), cli.toString()},
                new ByteArrayInputStream(new byte[0]), new PrintStream(new ByteArrayOutputStream()),
                new PrintStream(err, true, StandardCharsets.UTF_8));
        assertEquals(err.toString(StandardCharsets.UTF_8), 0, exit);
        reformat(ide);
        assertEquals(name, new String(Files.readAllBytes(cli), StandardCharsets.UTF_8),
                new String(Files.readAllBytes(ide), StandardCharsets.UTF_8));
        return input.equals(Files.readString(cli)) ? 0 : 1;
    }

    private void reformat(Path path) {
        VirtualFile file = LocalFileSystem.getInstance().refreshAndFindFileByNioFile(path);
        assertNotNull(file);
        myFixture.openFileInEditor(file);
        myFixture.performEditorAction(IdeActions.ACTION_EDITOR_REFORMAT);
        FileDocumentManager.getInstance().saveAllDocuments();
    }
}

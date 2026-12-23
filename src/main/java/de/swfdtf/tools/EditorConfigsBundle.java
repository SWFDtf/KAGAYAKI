package de.swfdtf.tools;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Erzeugt die Editor-Konfiguration für Zed und Helix mit Anbindung an den vJava-Sprachserver und die
 * Tree-sitter-Grammatik ({@code #5351}).
 *
 * <p>Helix liest {@code languages.toml} direkt. Zed verlangt für eine neue Sprache eine Extension mit
 * Rust-Teil, die Zed beim Installieren selbst übersetzt (Rust-Toolchain nötig).</p>
 */
public final class EditorConfigsBundle {

    private EditorConfigsBundle() {
    }

    /**
     * Baut den Startbefehl des Sprachservers aus einem Engine-Build.
     *
     * @param engineLib Verzeichnis mit den Jars ({@code build/install/KAGAYAKI/lib})
     * @return Befehl samt Argumenten
     */
    public static List<String> serverCommand(Path engineLib) {
        return List.of("java", "-cp", engineLib.toAbsolutePath().normalize() + "/*",
                "de.swfdtf.lsp.VJavaLanguageServer", "--stdio");
    }

    /**
     * Erzeugt alle Dateien.
     *
     * @param command       Startbefehl des Sprachservers, mindestens das Programm
     * @param treeSitterDir Verzeichnis der Tree-sitter-Grammatik (Git-Arbeitskopie)
     * @return Inhalte je relativem Pfad
     */
    public static Map<String, String> files(List<String> command, Path treeSitterDir) {
        Objects.requireNonNull(command, "command");
        if (command.isEmpty()) {
            throw new IllegalArgumentException("Startbefehl ist leer");
        }
        String program = quote(command.get(0));
        String args = command.stream().skip(1).map(EditorConfigsBundle::quote)
                .collect(Collectors.joining(", ", "[", "]"));
        String grammar = treeSitterDir.toAbsolutePath().normalize().toString();
        Map<String, String> files = new LinkedHashMap<>();
        files.put("helix/languages.toml", """
                [language-server.vjava-lsp]
                command = %s
                args = %s

                [[language]]
                name = "vjava"
                scope = "source.vjava"
                file-types = ["vjava"]
                roots = ["project.vjava.json"]
                comment-token = "#"
                indent = { tab-width = 4, unit = "    " }
                language-servers = ["vjava-lsp"]

                [[grammar]]
                name = "vjava"
                source = { path = %s }
                """.replaceFirst("%s", escape(program)).replaceFirst("%s", escape(args))
                .replaceFirst("%s", escape(quote(grammar))));
        files.put("zed/extension.toml", """
                id = "vjava"
                name = "vJava"
                version = "1.0.0"
                schema_version = 1

                [language_servers.vjava-lsp]
                name = "vJava Language Server"
                languages = ["vJava"]

                [grammars.vjava]
                repository = %s
                rev = "HEAD"
                """.replace("%s", quote("file://" + grammar)));
        files.put("zed/languages/vjava/config.toml", """
                name = "vJava"
                grammar = "vjava"
                path_suffixes = ["vjava"]
                line_comments = ["# ", "// "]
                tab_size = 4
                """);
        files.put("zed/languages/vjava/highlights.scm", """
                (comment) @comment
                ["def" "enum" "import" "module"] @keyword
                """);
        files.put("zed/Cargo.toml", """
                [package]
                name = "zed_vjava"
                version = "1.0.0"
                edition = "2021"

                [lib]
                crate-type = ["cdylib"]

                [dependencies]
                zed_extension_api = "0.6"
                """);
        files.put("zed/src/lib.rs", """
                use zed_extension_api::{self as zed, Result};

                struct VJava;

                impl zed::Extension for VJava {
                    fn new() -> Self {
                        VJava
                    }

                    fn language_server_command(
                        &mut self,
                        _id: &zed::LanguageServerId,
                        _worktree: &zed::Worktree,
                    ) -> Result<zed::Command> {
                        Ok(zed::Command {
                            command: PROGRAM.into(),
                            args: ARGS.iter().map(|a| a.to_string()).collect(),
                            env: Vec::new(),
                        })
                    }
                }

                zed::register_extension!(VJava);
                """.replace("PROGRAM.into()", program + ".into()")
                .replace("ARGS.iter()", "[" + args.substring(1, args.length() - 1) + "].iter()"));
        return files;
    }

    /**
     * Schreibt die Dateien von {@link #files(List, Path)} unter ein Verzeichnis.
     *
     * @param target        Zielverzeichnis
     * @param command       Startbefehl des Sprachservers
     * @param treeSitterDir Verzeichnis der Tree-sitter-Grammatik
     * @throws IOException bei Schreibfehlern
     */
    public static void write(Path target, List<String> command, Path treeSitterDir) throws IOException {
        for (Map.Entry<String, String> file : files(command, treeSitterDir).entrySet()) {
            Path path = target.resolve(file.getKey());
            Files.createDirectories(path.getParent());
            Files.writeString(path, file.getValue(), StandardCharsets.UTF_8);
        }
    }

    /** Zeichenkette in der Form, die TOML und Rust gleich lesen. */
    static String quote(String value) {
        return '"' + value.replace("\\", "\\\\").replace("\"", "\\\"") + '"';
    }

    private static String escape(String replacement) {
        return replacement.replace("\\", "\\\\").replace("$", "\\$");
    }
}

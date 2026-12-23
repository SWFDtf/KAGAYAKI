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
 * Erzeugt das Emacs-Paket {@code vjava-mode.el} ({@code eglot} und {@code lsp-mode}) und das LSP-Paket für
 * Sublime Text ({@code #5352}).
 */
public final class LegacyEditorPackages {

    private LegacyEditorPackages() {
    }

    /**
     * Erzeugt alle Dateien.
     *
     * @param command Startbefehl des Sprachservers, z. B. {@link EditorConfigsBundle#serverCommand(Path)}
     * @return Inhalte je relativem Pfad
     */
    public static Map<String, String> files(List<String> command) {
        Objects.requireNonNull(command, "command");
        if (command.isEmpty()) {
            throw new IllegalArgumentException("Startbefehl ist leer");
        }
        String lisp = command.stream().map(EditorConfigsBundle::quote).collect(Collectors.joining(" "));
        String json = command.stream().map(EditorConfigsBundle::quote).collect(Collectors.joining(", ", "[", "]"));
        Map<String, String> files = new LinkedHashMap<>();
        files.put("emacs/vjava-mode.el", """
                ;;; vjava-mode.el --- vJava mit eglot und lsp-mode  -*- lexical-binding: t; -*-

                (defvar vjava-server-command '(COMMAND))

                (define-derived-mode vjava-mode prog-mode "vJava"
                  (setq-local comment-start "# ")
                  (setq-local indent-tabs-mode nil))

                (add-to-list 'auto-mode-alist '("\\\\.vjava\\\\'" . vjava-mode))

                (with-eval-after-load 'eglot
                  (add-to-list 'eglot-server-programs (cons 'vjava-mode vjava-server-command)))

                (with-eval-after-load 'lsp-mode
                  (add-to-list 'lsp-language-id-configuration '(vjava-mode . "vjava"))
                  (lsp-register-client
                   (make-lsp-client :new-connection (lsp-stdio-connection (lambda () vjava-server-command))
                                    :activation-fn (lsp-activate-on "vjava")
                                    :server-id 'vjava-lsp)))

                (provide 'vjava-mode)
                ;;; vjava-mode.el ends here
                """.replace("COMMAND", lisp));
        files.put("sublime/LSP.sublime-settings", """
                {
                    "clients": {
                        "vjava": {
                            "enabled": true,
                            "command": COMMAND,
                            "selector": "source.vjava"
                        }
                    }
                }
                """.replace("COMMAND", json));
        files.put("sublime/vJava.sublime-syntax", """
                %YAML 1.2
                ---
                name: vJava
                file_extensions: [vjava]
                scope: source.vjava
                contexts:
                  main:
                    - match: '(#|//).*$'
                      scope: comment.line.vjava
                    - match: '"(\\\\.|[^"\\\\])*"'
                      scope: string.quoted.double.vjava
                    - match: '\\b(label|jump|call|return|menu|define|image|scene|show|hide|if|elif|else|while)\\b'
                      scope: keyword.control.vjava
                """);
        return files;
    }

    /**
     * Schreibt die Dateien von {@link #files(List)} unter ein Verzeichnis.
     *
     * @param target  Zielverzeichnis
     * @param command Startbefehl des Sprachservers
     * @throws IOException bei Schreibfehlern
     */
    public static void write(Path target, List<String> command) throws IOException {
        for (Map.Entry<String, String> file : files(command).entrySet()) {
            Path path = target.resolve(file.getKey());
            Files.createDirectories(path.getParent());
            Files.writeString(path, file.getValue(), StandardCharsets.UTF_8);
        }
    }
}

package de.swfdtf.lsp;

import java.util.List;

/**
 * Ergebnis eines Refactorings (Welle K-6): entweder eine anwendbare {@link LspWorkspaceEdit}-Änderung oder eine
 * Verweigerung mit Warnungen. Ein verweigertes Refactoring ändert nie Text.
 *
 * @param edit     Änderung oder {@code null}, wenn das Refactoring verweigert wurde
 * @param warnings Warnungen und Verweigerungsgründe (bei Erfolg ggf. Hinweise)
 */
public record RefactoringResult(LspWorkspaceEdit edit, List<String> warnings) {

    /**
     * Kopiert die Warnungen.
     *
     * @param edit     Änderung oder {@code null}
     * @param warnings Warnungen
     */
    public RefactoringResult {
        warnings = List.copyOf(warnings);
    }

    /**
     * Erzeugt ein erfolgreiches Ergebnis ohne Warnungen.
     *
     * @param edit Änderung
     * @return Ergebnis
     */
    public static RefactoringResult applied(LspWorkspaceEdit edit) {
        return new RefactoringResult(edit, List.of());
    }

    /**
     * Erzeugt ein verweigertes Ergebnis.
     *
     * @param reason Begründung (wird als Warnung gemeldet)
     * @return Ergebnis ohne Änderung
     */
    public static RefactoringResult refused(String reason) {
        return new RefactoringResult(null, List.of(reason));
    }

    /**
     * Prüft, ob das Refactoring ausgeführt wurde.
     *
     * @return {@code true}, wenn eine Änderung vorliegt
     */
    public boolean isApplied() {
        return edit != null;
    }

    /**
     * Wendet die Änderung auf den Text einer Datei an.
     *
     * @param file Datei
     * @param text Originaltext der Datei
     * @return neuer Text; bei verweigertem Refactoring oder ohne Änderung für die Datei der Originaltext
     */
    public String applyTo(String file, String text) {
        if (edit == null || !edit.changes().containsKey(file)) {
            return text;
        }
        return LspWorkspaceEdit.apply(text, edit.changes().get(file));
    }
}

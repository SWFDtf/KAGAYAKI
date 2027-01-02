package de.swfdtf.tools;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.graphics.OpenTypeFontFile;
import de.swfdtf.graphics.TextTagParser;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.ui.Screen;
import de.swfdtf.ui.TextButton;
import de.swfdtf.ui.TextWidget;
import de.swfdtf.ui.UiNode;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Sprach-Smoke-Test ohne Fenster ({@code #2693}): öffnet je Sprache alle eingebauten Screens und meldet
 * fehlende Glyphen und nicht aufgelöste Schlüssel, in den Screens und in den Übersetzungen des Projekts.
 * Die Sprache {@code pseudo} verlängert alle Texte. Ausnahmen aus Screens brechen den Lauf ab.
 */
public final class LocaleSmokeRunner {

    // Punktgetrennte Schlüssel wie menu.start.title, die als Text auf dem Bildschirm stehen
    private static final Pattern KEY = Pattern.compile("[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*){1,}");

    /**
     * Ein Befund.
     *
     * @param locale Sprache
     * @param where Screen oder Übersetzung
     * @param problem {@code MissingGlyph U+....} oder {@code MissingKey ...}
     */
    public record Finding(String locale, String where, String problem) {
    }

    private LocaleSmokeRunner() {
    }

    /**
     * Läuft über alle Sprachen.
     *
     * @param projectDir Projekt
     * @param fonts Schriften des Spiels in Fallback-Reihenfolge
     * @param locales Namen der {@code translate}-Blöcke, dazu optional {@code pseudo}
     * @return Befunde ohne Doppelte; leer heißt bestanden
     * @throws IOException wenn das Projekt nicht lesbar ist
     */
    public static List<Finding> run(Path projectDir, List<OpenTypeFontFile> fonts, List<String> locales)
            throws IOException {
        VJavaAst.ProjectAst project = ProjectScanner.scan(projectDir);
        Set<Finding> findings = new LinkedHashSet<>();
        for (String locale : locales) {
            ScriptSession session = new ScriptSession(project,
                    new EngineAPI(EngineConfig.builder().projectDir(projectDir).headless(true).build()));
            boolean pseudo = "pseudo".equals(locale);
            if (!pseudo) {
                session.getPreferencesState().setLanguage(locale);
                session.getLocalizationManager().setLanguage(locale);
            }
            for (Screen screen : PseudoLocScreenCheck.screens(session)) {
                screen.layout(1920, 1080);
                walk(screen.getRoot(), text -> check(findings, fonts, locale, screen.getName(),
                        pseudo ? PseudoLocEngine.transform(text, PseudoLocEngine.Profile.DE_EXPANSION, "S") : text));
            }
            LocDeltaPackager.translations(project, locale).forEach((source, text) -> check(findings, fonts, locale,
                    "translate " + locale + ": " + source, text));
        }
        return List.copyOf(findings);
    }

    private static void walk(UiNode node, java.util.function.Consumer<String> text) {
        if (node == null) {
            return;
        }
        if (node instanceof TextWidget widget) {
            text.accept(widget.getText());
        } else if (node instanceof TextButton button) {
            text.accept(button.getText());
        }
        node.getChildren().forEach(child -> walk(child, text));
    }

    private static void check(Set<Finding> findings, List<OpenTypeFontFile> fonts, String locale, String where,
                              String raw) {
        if (raw == null || raw.isEmpty()) {
            return;
        }
        String plain = TextTagParser.parse(raw).plainText();
        if (KEY.matcher(plain.strip()).matches()) {
            findings.add(new Finding(locale, where, "MissingKey " + plain.strip()));
        }
        plain.codePoints()
                .filter(c -> c > 0x20 && !Character.isWhitespace(c) && Character.getType(c) != Character.FORMAT
                        && Character.getType(c) != Character.CONTROL && c != 0xFFFC)
                .filter(c -> fonts.stream().noneMatch(font -> font.glyphForCodepoint(c) != 0))
                .forEach(c -> findings.add(new Finding(locale, where,
                        String.format(Locale.ROOT, "MissingGlyph U+%04X", c))));
    }

    /** Befunde als Zeilen, für Meldungen. */
    static String report(List<Finding> findings) {
        List<String> lines = new ArrayList<>();
        findings.forEach(f -> lines.add(f.locale() + " " + f.problem() + " in " + f.where()));
        return String.join("\n", lines);
    }
}

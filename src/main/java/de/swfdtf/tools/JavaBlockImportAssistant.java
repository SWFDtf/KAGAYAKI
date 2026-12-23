package de.swfdtf.tools;

import de.swfdtf.core.EngineAPI;

import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/**
 * Vervollständigung für Engine-APIs und JOML-Typen innerhalb von {@code @->{ ... }<<} samt automatischem
 * Header-Import ({@code #1302}).
 *
 * <p>Der Import steht in einem Java-Block am Skriptkopf; der Java-Block-Compiler hebt Importe in alle Blöcke.</p>
 */
public final class JavaBlockImportAssistant {

    /**
     * Ein Popup-Eintrag.
     *
     * @param simpleName    einfacher Typname
     * @param qualifiedName vollqualifizierter Typname
     */
    public record Completion(String simpleName, String qualifiedName) {
    }

    private static final List<Completion> TYPES = Stream.concat(
            Stream.of("Vector2f", "Vector3f", "Vector4f", "Vector2i", "Vector3i", "Matrix3f", "Matrix4f",
                    "Quaternionf", "AxisAngle4f").map(n -> new Completion(n, "org.joml." + n)),
            Stream.of(EngineAPI.class, de.swfdtf.core.InputManager.class, de.swfdtf.core.EngineLogger.class,
                    de.swfdtf.state.StateStore.class, de.swfdtf.math.Vec2f.class, de.swfdtf.math.Rect2f.class,
                    de.swfdtf.math.Easing.class)
                    .map(c -> new Completion(c.getSimpleName(), c.getName()))).toList();

    /** Erzeugt den Assistenten. */
    public JavaBlockImportAssistant() {
    }

    /**
     * Prüft, ob die Position in einem Java-Block liegt.
     *
     * @param source Quelltext
     * @param caret  Zeichenposition
     * @return {@code true} innerhalb von {@code @->{ ... }<<}
     */
    public static boolean isInJavaBlock(String source, int caret) {
        String before = source.substring(0, caret);
        int open = before.lastIndexOf("@->{");
        return open >= 0 && before.indexOf("}<<", open) < 0;
    }

    /**
     * Vorschläge zum Bezeichner links vom Cursor.
     *
     * @param source Quelltext
     * @param caret  Cursorposition
     * @return passende Typen, außerhalb von Java-Blöcken leer
     */
    public List<Completion> suggest(String source, int caret) {
        if (!isInJavaBlock(source, caret)) {
            return List.of();
        }
        String prefix = source.substring(prefixStart(source, caret), caret).toLowerCase(Locale.ROOT);
        return TYPES.stream().filter(t -> t.simpleName().toLowerCase(Locale.ROOT).startsWith(prefix)).toList();
    }

    /**
     * Übernimmt einen Vorschlag und ergänzt bei Bedarf den Import im Skriptkopf.
     *
     * @param source     Quelltext
     * @param caret      Cursorposition
     * @param completion gewählter Eintrag
     * @return neuer Quelltext
     */
    public String apply(String source, int caret, Completion completion) {
        String result = source.substring(0, prefixStart(source, caret)) + completion.simpleName()
                + source.substring(caret);
        String packageName = completion.qualifiedName().substring(0, completion.qualifiedName().lastIndexOf('.'));
        String line = "import " + completion.qualifiedName() + ";";
        if (result.lines().map(String::strip)
                .anyMatch(l -> l.equals(line) || l.equals("import " + packageName + ".*;"))) {
            return result;
        }
        int header = 0;
        while (header < result.length() && (result.charAt(header) == '#' || result.charAt(header) == '\n')) {
            int end = result.indexOf('\n', header);
            header = end < 0 ? result.length() : end + 1;
        }
        return result.substring(0, header) + "@->{\n    " + line + "\n}<<\n\n" + result.substring(header);
    }

    private static int prefixStart(String source, int caret) {
        int start = caret;
        while (start > 0 && Character.isJavaIdentifierPart(source.charAt(start - 1))) {
            start--;
        }
        return start;
    }
}

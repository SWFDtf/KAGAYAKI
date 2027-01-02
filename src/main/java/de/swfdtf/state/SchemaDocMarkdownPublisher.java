package de.swfdtf.state;

import java.util.Collection;
import java.util.Comparator;
import javax.lang.model.element.TypeElement;

/**
 * Markdown reference of {@link SaveRecord} types for modding wikis: field ids, types and default values, sorted
 * by name and id ({@code #2390}). For annotation processors, like {@link SchemaCanonicalFingerprint}.
 */
public final class SchemaDocMarkdownPublisher {

    private SchemaDocMarkdownPublisher() {
    }

    /**
     * Renders the reference.
     *
     * @param version version of the game or mod API
     * @param records annotated records
     * @return Markdown
     */
    public static String render(String version, Collection<? extends TypeElement> records) {
        StringBuilder markdown = new StringBuilder("# Save types ").append(version).append('\n');
        records.stream().sorted(Comparator.comparing(record -> record.getQualifiedName().toString()))
                .forEach(record -> {
                    markdown.append("\n## ").append(record.getQualifiedName())
                            .append("\n\n| ID | Field | Type | Default |\n|---|---|---|---|\n");
                    record.getRecordComponents().stream()
                            .filter(component -> component.getAnnotation(FieldId.class) != null)
                            .sorted(Comparator.comparingInt(c -> c.getAnnotation(FieldId.class).value()))
                            .forEach(component -> markdown.append("| ")
                                    .append(component.getAnnotation(FieldId.class).value()).append(" | ")
                                    .append(component.getSimpleName()).append(" | `")
                                    .append(component.asType()).append("` | ")
                                    .append(defaultValue(component.asType().toString())).append(" |\n"));
                });
        return markdown.toString();
    }

    /** Value a field has when an older save does not contain it. */
    private static String defaultValue(String type) {
        return switch (type) {
            case "boolean" -> "false";
            case "byte", "short", "int", "long", "char" -> "0";
            case "float", "double" -> "0.0";
            default -> "null";
        };
    }
}

package de.swfdtf.state;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.processing.AbstractProcessor;
import javax.annotation.processing.RoundEnvironment;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.TypeElement;
import javax.tools.Diagnostic;

/**
 * Build check of {@link SaveRecord} classes against a ledger of all field ids ever released ({@code #2307}). Option
 * {@code -Akagayaki.schemaLedger=<file>} with one line {@code <record> <id> <type>} per field, and
 * {@code <record> <id> removed <type>} for a field that was dropped on purpose.
 *
 * <p>{@code KSCHEMA001} duplicate id, {@code KSCHEMA002} type of a field changed, {@code KSCHEMA003} removed id used
 * again with another type, {@code KSCHEMA004} field gone without a {@code removed} line, {@code KSCHEMA005} ledger
 * unreadable.</p>
 */
public final class SchemaRegistryDiffLinter extends AbstractProcessor {

    private static final String OPTION = "kagayaki.schemaLedger";

    /** Creates the processor. */
    public SchemaRegistryDiffLinter() {
    }

    @Override
    public boolean process(Set<? extends TypeElement> annotations, RoundEnvironment round) {
        for (TypeElement annotation : annotations) {
            for (var element : round.getElementsAnnotatedWith(annotation)) {
                TypeElement record = (TypeElement) element;
                Map<Integer, String> fields = new HashMap<>();
                List<String> problems = new ArrayList<>();
                for (var component : record.getRecordComponents()) {
                    FieldId id = component.getAnnotation(FieldId.class);
                    if (id != null && fields.put(id.value(), component.asType().toString()) != null) {
                        problems.add("KSCHEMA001 duplicate @FieldId " + id.value());
                    }
                }
                try {
                    String ledger = processingEnv.getOptions().get(OPTION);
                    if (ledger != null) {
                        problems.addAll(compare(record.getQualifiedName().toString(), fields,
                                Files.readAllLines(Path.of(ledger), StandardCharsets.UTF_8)));
                    }
                } catch (IOException e) {
                    problems.add("KSCHEMA005 " + e.getMessage());
                }
                problems.forEach(problem -> processingEnv.getMessager()
                        .printMessage(Diagnostic.Kind.ERROR, problem, record));
            }
        }
        return false;
    }

    /**
     * Compares one record with the ledger.
     *
     * @param record qualified record name
     * @param fields type by field id as compiled now
     * @param ledger ledger lines
     * @return problems
     */
    public static List<String> compare(String record, Map<Integer, String> fields, List<String> ledger) {
        List<String> problems = new ArrayList<>();
        for (String line : ledger) {
            String[] parts = line.strip().split("\\s+");
            if (parts.length < 3 || !parts[0].equals(record)) {
                continue;
            }
            int id = Integer.parseInt(parts[1]);
            boolean removed = "removed".equals(parts[2]);
            String old = parts[parts.length - 1];
            String now = fields.get(id);
            if (removed && now != null && !now.equals(old)) {
                problems.add("KSCHEMA003 removed @FieldId " + id + " (" + old + ") used again as " + now);
            } else if (!removed && now == null) {
                problems.add("KSCHEMA004 @FieldId " + id + " is gone without a 'removed' line in the ledger");
            } else if (!removed && !now.equals(old)) {
                problems.add("KSCHEMA002 @FieldId " + id + " changed from " + old + " to " + now);
            }
        }
        return problems;
    }

    @Override
    public Set<String> getSupportedAnnotationTypes() {
        return Set.of(SaveRecord.class.getCanonicalName());
    }

    @Override
    public Set<String> getSupportedOptions() {
        return Set.of(OPTION);
    }

    @Override
    public SourceVersion getSupportedSourceVersion() {
        return SourceVersion.latest();
    }
}

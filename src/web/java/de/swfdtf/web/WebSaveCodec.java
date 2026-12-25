package de.swfdtf.web;

import de.swfdtf.graphics.SceneController;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.state.SaveSlotData;
import de.swfdtf.state.SaveValueCodec;

import java.util.ArrayList;
import java.util.List;

/**
 * Zeilenformat für Browser-Spielstände. Der Desktop-Weg ({@code SaveValueCodec}) braucht Reflexion, die TeaVM nicht
 * bietet; gesichert werden Skriptposition, Aufrufstapel, 2D-Bühne (siehe {@link WebStageCodec}), 3D-Bühne (siehe
 * {@link WebStage3DSave}) und Variablen der Typen {@code String}, {@code Boolean}, {@code Integer}, {@code Long} und
 * {@code Double}.
 */
final class WebSaveCodec {

    private WebSaveCodec() {
    }

    static String encode(ScriptRuntime runtime) {
        SaveSlotData.SavedScriptPosition position = runtime.toSavedPosition();
        StringBuilder out = new StringBuilder();
        line(out, "at", position.currentLabel(), String.valueOf(position.statementIndex()), position.statusName(),
                String.valueOf(position.nvlMode()));
        SceneController.StageSnapshot stage = position.stageSnapshot();
        WebStageCodec.write(out, stage);
        position.callStack().forEach(frame -> line(out, "call", frame.labelName(),
                String.valueOf(frame.statementIndex()), String.valueOf(frame.isCallBoundary()), text(frame.block()),
                text(frame.loopRemaining()), text(frame.loopIterations())));
        position.nvlLines().forEach(text -> line(out, "nvl", text));
        runtime.getStateStore().snapshotMap().forEach((key, value) -> {
            if (value instanceof String || value instanceof Boolean || value instanceof Integer
                    || value instanceof Long || value instanceof Double) {
                line(out, "var", key, value.getClass().getSimpleName(), value.toString());
            } else if (ownValue(value)) {
                line(out, "java", key, WebValueCodec.encode(WebGameClasses.code(), value));
            }
        });
        WebStage3DSave.encode(out, position.stage3d());
        return out.toString();
    }

    static void decode(String data, ScriptRuntime runtime) {
        String label = null;
        int index = 0;
        String status = null;
        boolean nvl = false;
        WebStageCodec stage = new WebStageCodec();
        List<SaveSlotData.SavedStackFrame> calls = new ArrayList<>();
        List<String> lines = new ArrayList<>();
        WebStage3DSave stage3d = new WebStage3DSave();
        for (String row : data.split("\n")) {
            String[] field = row.split("\t", -1);
            for (int i = 1; i < field.length; i++) {
                field[i] = unescape(field[i]);
            }
            if (stage.read(field)) {
                continue;
            }
            switch (field[0]) {
                case "at" -> {
                    label = field[1];
                    index = Integer.parseInt(field[2]);
                    status = field[3];
                    nvl = Boolean.parseBoolean(field[4]);
                }
                case "call" -> calls.add(new SaveSlotData.SavedStackFrame(field[1], Integer.parseInt(field[2]),
                        Boolean.parseBoolean(field[3]), number(field, 4), number(field, 5), number(field, 6)));
                case "meta" -> {
                    // Zeile des Speichermenüs (Datum, Text).
                }
                case "java" -> {
                    runtime.ensureGameCode();
                    runtime.getStateStore().set(field[1],
                            WebValueCodec.decode(WebGameClasses.code(), field[2]));
                }
                case "nvl" -> lines.add(field[1]);
                case "var" -> runtime.getStateStore().set(field[1], value(field[2], field[3]));
                default -> {
                    if (!stage3d.read(field)) {
                        throw new IllegalArgumentException("Unbekannte Zeile: " + field[0]);
                    }
                }
            }
        }
        runtime.restoreSavedPosition(new SaveSlotData.SavedScriptPosition(label, index, calls, status, null, null,
                null, nvl, lines, null, stage.snapshot(), stage3d.snapshot()));
    }

    /** Ob eine Variable Objekte eigener Klassen hält; ohne eigene Klassen nie. */
    private static boolean ownValue(Object value) {
        if (WebGameClasses.code() == null) {
            return false;
        }
        if (value instanceof java.util.Collection<?> items) {
            return items.stream().anyMatch(WebSaveCodec::ownValue);
        }
        if (value instanceof java.util.Map<?, ?> map) {
            return map.values().stream().anyMatch(WebSaveCodec::ownValue);
        }
        return SaveValueCodec.isProjectValue(value);
    }

    private static String text(Integer value) {
        return value == null ? "" : value.toString();
    }

    private static Integer number(String[] field, int index) {
        return field.length > index && !field[index].isEmpty() ? Integer.valueOf(field[index]) : null;
    }

    private static Object value(String type, String text) {
        return switch (type) {
            case "Boolean" -> Boolean.valueOf(text);
            case "Integer" -> Integer.valueOf(text);
            case "Long" -> Long.valueOf(text);
            case "Double" -> Double.valueOf(text);
            default -> text;
        };
    }

    static void line(StringBuilder out, String kind, String... fields) {
        out.append(kind);
        for (String field : fields) {
            out.append('\t').append(field == null ? ""
                    : field.replace("\\", "\\\\").replace("\t", "\\t").replace("\n", "\\n"));
        }
        out.append('\n');
    }

    private static String unescape(String text) {
        StringBuilder out = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\\' && i + 1 < text.length()) {
                char next = text.charAt(++i);
                out.append(next == 't' ? '\t' : next == 'n' ? '\n' : next);
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }
}

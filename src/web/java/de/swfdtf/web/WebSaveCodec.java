package de.swfdtf.web;

import de.swfdtf.graphics.SceneController;
import de.swfdtf.math.Transform2D;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.state.SaveSlotData;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Zeilenformat für Browser-Spielstände. Der Desktop-Weg ({@code SaveValueCodec}) braucht Reflexion, die TeaVM nicht
 * bietet; gesichert werden Skriptposition, Aufrufstapel, Hintergrund und Variablen der Typen {@code String},
 * {@code Boolean}, {@code Integer}, {@code Long} und {@code Double} sowie die 3D-Buehne ({@link WebStage3DSave}).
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
        if (stage != null && stage.backgroundTag() != null) {
            line(out, "stage", stage.backgroundTag(), stage.backgroundAssetPath());
        }
        position.callStack().forEach(frame -> line(out, "call", frame.labelName(),
                String.valueOf(frame.statementIndex()), String.valueOf(frame.isCallBoundary())));
        position.nvlLines().forEach(text -> line(out, "nvl", text));
        runtime.getStateStore().snapshotMap().forEach((key, value) -> {
            if (value instanceof String || value instanceof Boolean || value instanceof Integer
                    || value instanceof Long || value instanceof Double) {
                line(out, "var", key, value.getClass().getSimpleName(), value.toString());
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
        SceneController.StageSnapshot stage = null;
        List<SaveSlotData.SavedStackFrame> calls = new ArrayList<>();
        List<String> lines = new ArrayList<>();
        WebStage3DSave stage3d = new WebStage3DSave();
        for (String row : data.split("\n")) {
            String[] field = row.split("\t", -1);
            for (int i = 1; i < field.length; i++) {
                field[i] = unescape(field[i]);
            }
            switch (field[0]) {
                case "at" -> {
                    label = field[1];
                    index = Integer.parseInt(field[2]);
                    status = field[3];
                    nvl = Boolean.parseBoolean(field[4]);
                }
                case "stage" -> stage = new SceneController.StageSnapshot(field[1],
                        field[2].isEmpty() ? null : field[2], new Transform2D(), Map.of());
                case "call" -> calls.add(new SaveSlotData.SavedStackFrame(field[1], Integer.parseInt(field[2]),
                        Boolean.parseBoolean(field[3])));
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
                null, nvl, lines, null, stage, stage3d.snapshot()));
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

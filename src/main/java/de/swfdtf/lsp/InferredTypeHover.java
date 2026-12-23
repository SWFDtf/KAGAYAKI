package de.swfdtf.lsp;

import com.google.gson.JsonObject;

/**
 * Ergänzt den Hover um den inferierten Typ der Kernsprach-Deklaration unter dem Cursor ({@code #1127}).
 */
final class InferredTypeHover {

    private InferredTypeHover() {
    }

    static JsonObject enrich(AnalysisDatabase db, String uri, int line, int character, JsonObject hover) {
        String text = db.fileText(uri);
        if (text == null) {
            return hover;
        }
        String[] lines = text.split("\n", -1);
        if (line < 0 || line >= lines.length || character < 0 || character > lines[line].length()) {
            return hover;
        }
        String row = lines[line];
        int start = character;
        int end = character;
        while (start > 0 && Character.isJavaIdentifierPart(row.charAt(start - 1))) {
            start--;
        }
        while (end < row.length() && Character.isJavaIdentifierPart(row.charAt(end))) {
            end++;
        }
        String word = row.substring(start, end);
        String type = word.isEmpty() ? null : db.types(uri).types().get(word);
        if (type == null) {
            return hover;
        }
        JsonObject result = hover == null ? new JsonObject() : hover.deepCopy();
        String before = hover == null ? "" : hover.getAsJsonObject("contents").get("value").getAsString() + "\n\n";
        JsonObject contents = new JsonObject();
        contents.addProperty("kind", "markdown");
        contents.addProperty("value", before + "```vjava\n" + word + " : " + type + "\n```");
        result.add("contents", contents);
        return result;
    }
}

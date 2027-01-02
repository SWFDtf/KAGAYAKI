package de.swfdtf.tools;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.List;

/**
 * Lektoratspaket als einzelne HTML-Datei ({@code #2763}): Zeilen, Aufnahmen und Kontextbilder sind eingebettet;
 * die Hinweise lädt der Lektor als JSON herunter, das Studio liest sie wieder ein.
 */
public final class PortableLqaPack {

    private static final long MAX_ASSET_BYTES = 2_000_000;

    private PortableLqaPack() {
    }

    /**
     * Schreibt das Paket.
     *
     * @param workspace Arbeitsstand
     * @param project Projektordner; Aufnahmen {@code assets/audio/vo/<id>.ogg} und Bilder
     *                {@code assets/lqa/<id>.png} werden eingebettet, wenn es sie gibt
     * @param target HTML-Datei
     * @throws IOException bei Lese- oder Schreibfehlern
     */
    public static void export(LocalizationWorkspace workspace, Path project, Path target) throws IOException {
        StringBuilder html = new StringBuilder("<!DOCTYPE html>\n<html><head><meta charset=\"utf-8\"><title>Lektorat "
                + ScriptMetricsReport.escape(workspace.language()) + "</title><style>body{font:14px sans-serif;"
                + "margin:2em}article{border-bottom:1px solid #ccc;padding:8px}textarea{width:100%}img{max-width:"
                + "480px}</style></head><body>\n<button onclick=\"save()\">Hinweise herunterladen</button>\n");
        for (LocalizationWorkspace.Row row : workspace.rows()) {
            html.append("<article data-id=\"").append(ScriptMetricsReport.escape(row.id())).append("\"><small>")
                    .append(ScriptMetricsReport.escape(row.speaker())).append("</small><p>")
                    .append(ScriptMetricsReport.escape(row.source())).append("</p><p><b>")
                    .append(ScriptMetricsReport.escape(row.target())).append("</b></p>");
            embed(html, project.resolve("assets/audio/vo/" + row.id() + ".ogg"),
                    "<audio controls src=\"data:audio/ogg;base64,", "\"></audio>");
            embed(html, project.resolve("assets/lqa/" + row.id() + ".png"),
                    "<img src=\"data:image/png;base64,", "\">");
            html.append("<textarea></textarea></article>\n");
        }
        html.append("<script>function save(){const c=[...document.querySelectorAll('article')].map(a=>({id:a.dataset"
                + ".id,comment:a.querySelector('textarea').value.trim()})).filter(x=>x.comment);const l=document."
                + "createElement('a');l.href=URL.createObjectURL(new Blob([JSON.stringify(c)],{type:'application/json'"
                + "}));l.download='" + LocalizationWorkspace.COMMENTS_FILE + "';l.click();}</script></body></html>\n");
        Files.writeString(target, html, StandardCharsets.UTF_8);
    }

    private static void embed(StringBuilder html, Path file, String before, String after) throws IOException {
        if (Files.isRegularFile(file) && Files.size(file) <= MAX_ASSET_BYTES) {
            html.append(before).append(Base64.getEncoder().encodeToString(Files.readAllBytes(file))).append(after);
        }
    }

    /** Zeilen-IDs eines Pakets, für Tests. */
    static List<String> ids(String html) {
        return java.util.regex.Pattern.compile("data-id=\"([^\"]+)\"").matcher(html).results()
                .map(m -> m.group(1)).toList();
    }
}

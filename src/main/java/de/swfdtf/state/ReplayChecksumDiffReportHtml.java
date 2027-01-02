package de.swfdtf.state;

import java.util.List;
import java.util.Map;
import java.util.SortedMap;

/** Self-contained HTML page for a replay desync: tick graph, state diff and events ({@code #2386}). */
public final class ReplayChecksumDiffReportHtml {

    private static final int WIDTH = 800;

    private ReplayChecksumDiffReportHtml() {
    }

    /**
     * Builds the page.
     *
     * @param expected      recorded checksum per tick
     * @param actual        checksum per tick of this run
     * @param stateExpected state at the first differing tick, recorded
     * @param stateActual   state at that tick now
     * @param events        event history, oldest first
     * @return HTML without any external reference
     */
    public static String render(SortedMap<Long, Long> expected, Map<Long, Long> actual, Map<?, ?> stateExpected,
                                Map<?, ?> stateActual, List<String> events) {
        StringBuilder html = new StringBuilder("<!doctype html><html><head><meta charset=\"utf-8\">"
                + "<title>Replay desync</title><style>body{font-family:sans-serif}td,th{border:1px solid #999;"
                + "padding:4px}.first{background:#f99}</style></head><body><h1>Replay desync</h1>");
        html.append("<svg width=\"").append(WIDTH).append("\" height=\"30\">");
        long last = expected.isEmpty() ? 1 : Math.max(1, expected.lastKey());
        Long divergence = null;
        for (Map.Entry<Long, Long> tick : expected.entrySet()) {
            boolean same = tick.getValue().equals(actual.get(tick.getKey()));
            if (!same && divergence == null) {
                divergence = tick.getKey();
            }
            html.append("<rect x=\"").append(tick.getKey() * (WIDTH - 4) / last)
                    .append("\" y=\"5\" width=\"4\" height=\"20\" fill=\"").append(same ? "#393" : "#c22")
                    .append("\"><title>tick ").append(tick.getKey()).append("</title></rect>");
        }
        html.append("</svg><p>First differing tick: ").append(divergence == null ? "none" : divergence.toString())
                .append("</p><table><tr><th>field</th><th>recorded</th><th>now</th></tr>");
        String row = "<tr class=\"first\">";
        for (StateDiffInspector.Change change : StateDiffInspector.diff(stateExpected, stateActual)) {
            html.append(row).append("<td>").append(escape(change.path())).append("</td><td>")
                    .append(escape(String.valueOf(change.before()))).append("</td><td>")
                    .append(escape(String.valueOf(change.after()))).append("</td></tr>");
            row = "<tr>";
        }
        html.append("</table><h2>Events</h2><ol>");
        events.forEach(event -> html.append("<li>").append(escape(event)).append("</li>"));
        return html.append("</ol></body></html>").toString();
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}

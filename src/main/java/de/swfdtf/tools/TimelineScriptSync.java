package de.swfdtf.tools;

import de.swfdtf.ui.SceneTimeline;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Bidirektionale Synchronisation zwischen Dope-Sheet/Kurven-Editor und {@code .vjava}-Text ({@code #1235}).
 *
 * <p>{@link #load} liest die {@code move}-Anweisungen (inkl. {@code ease} und {@code parallel:}-Blöcken) eines
 * Labels bzw. die einzeiligen Interpolationsschritte eines ATL-{@code transform}-Blocks in eine
 * {@link SceneTimeline}. {@link #writeBack()} ersetzt ausschließlich die Textstellen geänderter Werte; alle
 * übrigen Zeichen (Kommentare, Abstände, Zeilenenden) bleiben byteidentisch. Nicht darstellbare Änderungen werden
 * in {@link #diagnostics()} gemeldet und nicht geschrieben.</p>
 */
public final class TimelineScriptSync {

    private static final Pattern TOKEN = Pattern.compile("\"(?:\\\\.|[^\"\\\\])*\"|#|//|[^\\s\"#]+");
    private static final Map<String, float[]> CURVES = new LinkedHashMap<>();
    private static final double EPSILON = 1.0e-3;

    static {
        CURVES.put("linear", new float[] {1 / 3f, 1 / 3f, 2 / 3f, 2 / 3f});
        CURVES.put("ease_in", new float[] {0.42f, 0f, 1f, 1f});
        CURVES.put("ease_out", new float[] {0f, 0f, 0.58f, 1f});
        CURVES.put("ease_in_out", new float[] {0.42f, 0f, 0.58f, 1f});
    }

    private record Span(int start, int end, String text) {
    }

    private record Patch(int start, int end, String replacement) {
    }

    /** Eine Anweisung mit ihren Textstellen. */
    private static final class Segment {
        private final double startTime;
        private final double duration;
        private Span durationSpan;
        private Span easeSpan;
        private int insertAt;
        private boolean atl;
        private final List<Binding> bindings = new ArrayList<>();

        private Segment(double startTime, double duration) {
            this.startTime = startTime;
            this.duration = duration;
        }
    }

    /** Verknüpfung eines Keyframe-Paars mit dem Zielwert im Text. */
    private record Binding(SceneTimeline.Keyframe from, SceneTimeline.Keyframe to, Span value, double time,
                           float original, float[] curve) {
    }

    private final String source;
    private final SceneTimeline timeline = new SceneTimeline();
    private final List<Segment> segments = new ArrayList<>();
    private final Map<String, SceneTimeline.Track> tracks = new LinkedHashMap<>();
    private final Map<SceneTimeline.Keyframe, double[]> synthetic = new IdentityHashMap<>();
    private final List<String> diagnostics = new ArrayList<>();

    private TimelineScriptSync(String source) {
        this.source = source;
    }

    /**
     * Liest die Animationen eines Blocks.
     *
     * @param source Skripttext
     * @param block  Name eines {@code label} oder {@code transform}
     * @return Synchronisationssitzung
     */
    public static TimelineScriptSync load(String source, String block) {
        TimelineScriptSync sync = new TimelineScriptSync(Objects.requireNonNull(source, "source"));
        sync.read(Objects.requireNonNull(block, "block"));
        return sync;
    }

    /**
     * Zeitleiste für Dope-Sheet und Kurven-Editor.
     *
     * @return veränderbare Zeitleiste
     */
    public SceneTimeline timeline() {
        return timeline;
    }

    /**
     * Meldungen des letzten {@link #writeBack()}.
     *
     * @return nicht übernommene oder angenäherte Änderungen
     */
    public List<String> diagnostics() {
        return List.copyOf(diagnostics);
    }

    private void read(String block) {
        Pattern header = Pattern.compile("(label|transform)\\s+" + Pattern.quote(block) + "\\b.*");
        boolean inside = false;
        boolean atl = false;
        int headerIndent = 0;
        int parallelIndent = -1;
        double time = 0;
        double parallelStart = 0;
        Map<String, Double> moveEnds = new LinkedHashMap<>();
        for (int offset = 0; offset < source.length();) {
            int newline = source.indexOf('\n', offset);
            int end = newline < 0 ? source.length() : newline;
            String line = source.substring(offset, end);
            int lineStart = offset;
            offset = end + 1;
            List<Span> t = tokens(line, lineStart);
            if (t.isEmpty()) {
                continue;
            }
            int indent = t.get(0).start() - lineStart;
            Matcher m = header.matcher(line.strip());
            if (!inside) {
                if (m.matches()) {
                    inside = true;
                    atl = m.group(1).equals("transform");
                    headerIndent = indent;
                }
                continue;
            }
            if (indent <= headerIndent) {
                break;
            }
            if (parallelIndent >= 0 && indent <= parallelIndent) {
                parallelIndent = -1;
                time = parallelStart;
            }
            String head = t.get(0).text();
            if (head.equals("parallel:") && !atl) {
                parallelIndent = indent;
                parallelStart = time;
            } else if (head.equals("pause") && t.size() > 1) {
                time += number(t.get(1), 0);
            } else if (head.equals("wait_move") && t.size() > 1) {
                time = Math.max(time, moveEnds.getOrDefault(t.get(1).text(), time));
            } else if (head.equals("move") && !atl) {
                Segment s = move(t, time);
                if (s != null) {
                    moveEnds.put(t.get(1).text(), time + s.duration);
                }
            } else if (atl && isWarper(head) && t.size() > 3) {
                Segment s = atlStep(block, t, time);
                time += s.duration;
            }
        }
    }

    private static boolean isWarper(String word) {
        return CURVES.containsKey(word) || List.of("ease", "easein", "easeout", "easeinout").contains(word);
    }

    private Segment move(List<Span> t, double time) {
        if (t.size() < 4) {
            return null;
        }
        int i = t.get(2).text().equalsIgnoreCase("to") ? 3 : 2;
        if (t.size() < i + 2 || t.get(2).text().equalsIgnoreCase("rel")) {
            return null;
        }
        Span durationSpan = null;
        Span easeSpan = null;
        for (int k = i + 2; k + 1 < t.size(); k += 2) {
            if (t.get(k).text().equalsIgnoreCase("duration")) {
                durationSpan = t.get(k + 1);
            } else {
                easeSpan = t.get(k + 1);
            }
        }
        Segment s = new Segment(time, durationSpan == null ? 0 : number(durationSpan, 0));
        s.durationSpan = durationSpan;
        s.easeSpan = easeSpan;
        s.insertAt = t.get(t.size() - 1).end();
        String target = t.get(1).text();
        float[] curve = curve(easeSpan == null ? "linear" : easeSpan.text());
        bind(s, target, "xpos", t.get(i), curve);
        bind(s, target, "ypos", t.get(i + 1), curve);
        segments.add(s);
        return s;
    }

    private Segment atlStep(String target, List<Span> t, double time) {
        Segment s = new Segment(time, number(t.get(1), 0));
        s.durationSpan = t.get(1);
        s.easeSpan = t.get(0);
        s.atl = true;
        float[] curve = curve(t.get(0).text());
        for (int k = 2; k + 1 < t.size(); k += 2) {
            if (List.of("xpos", "ypos", "zoom", "alpha", "rotate").contains(t.get(k).text())) {
                bind(s, target, t.get(k).text(), t.get(k + 1), curve);
            }
        }
        segments.add(s);
        return s;
    }

    private static float[] curve(String name) {
        String key = switch (name) {
            case "ease", "easeinout" -> "ease_in_out";
            case "easein" -> "ease_in";
            case "easeout" -> "ease_out";
            default -> name;
        };
        return CURVES.getOrDefault(key, CURVES.get("linear"));
    }

    private void bind(Segment s, String target, String property, Span value, float[] curve) {
        SceneTimeline.Track track = tracks.computeIfAbsent(target + "." + property,
                k -> timeline.addTrack(SceneTimeline.TrackKind.CHARACTER, target, property));
        float to = (float) number(value, Float.NaN);
        if (Float.isNaN(to)) {
            return;
        }
        List<SceneTimeline.Keyframe> keys = track.keys();
        SceneTimeline.Keyframe last = keys.isEmpty() ? null : keys.get(keys.size() - 1);
        // Sofort-Bewegungen (Dauer 0) haben nur einen Zielschlüssel, sonst lägen zwei Rauten aufeinander.
        SceneTimeline.Keyframe from = s.duration > 0 ? last : null;
        if (s.duration > 0 && (last == null || Math.abs(last.time() - s.startTime) > EPSILON)) {
            from = track.add(s.startTime, last == null ? 0 : last.value());
            synthetic.put(from, new double[] {from.time(), from.value()});
        }
        if (from != null) {
            from.setEase(curve[0], curve[1], curve[2], curve[3]);
        }
        SceneTimeline.Keyframe key = track.add(s.startTime + s.duration, to);
        s.bindings.add(new Binding(from, key, value, key.time(), to, curve));
    }

    private static List<Span> tokens(String line, int lineStart) {
        List<Span> out = new ArrayList<>();
        Matcher m = TOKEN.matcher(line);
        while (m.find()) {
            if (m.group().equals("#") || m.group().equals("//")) {
                break;
            }
            out.add(new Span(lineStart + m.start(), lineStart + m.end(), m.group()));
        }
        return out;
    }

    private static double number(Span span, double fallback) {
        try {
            return Double.parseDouble(span.text());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static String format(double value) {
        return BigDecimal.valueOf(value).setScale(3, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }

    /**
     * Schreibt geänderte Keyframes und Kurven minimal-invasiv in den Skripttext.
     *
     * @return neuer Text; ohne Änderungen identisch mit der Eingabe
     */
    public String writeBack() {
        diagnostics.clear();
        synthetic.forEach((key, was) -> {
            if (Math.abs(key.time() - was[0]) > EPSILON || Math.abs(key.value() - was[1]) > EPSILON) {
                diagnostics.add("Startkeyframe bei " + format(was[0]) + " s ist im Skript nicht darstellbar");
            }
        });
        List<Patch> patches = new ArrayList<>();
        for (Segment s : segments) {
            double duration = Double.NaN;
            String ease = null;
            for (Binding b : s.bindings) {
                if (Math.abs(b.to().time() - b.time()) > EPSILON) {
                    duration = Math.max(0, b.to().time() - s.startTime);
                }
                if (Math.abs(b.to().value() - b.original()) > EPSILON) {
                    patches.add(new Patch(b.value().start(), b.value().end(), format(b.to().value())));
                }
                SceneTimeline.Keyframe from = b.from();
                if (from != null) {
                    float[] now = {from.x1(), from.y1(), from.x2(), from.y2()};
                    if (distance(now, b.curve()) > EPSILON) {
                        ease = nearest(now);
                    }
                }
            }
            if (!Double.isNaN(duration)) {
                patches.add(s.durationSpan != null
                        ? new Patch(s.durationSpan.start(), s.durationSpan.end(), format(duration))
                        : new Patch(s.insertAt, s.insertAt, " duration " + format(duration)));
            }
            if (ease != null) {
                patches.add(s.easeSpan != null
                        ? new Patch(s.easeSpan.start(), s.easeSpan.end(), ease)
                        : new Patch(s.insertAt, s.insertAt, " ease " + ease));
            }
        }
        patches.sort(Comparator.comparingInt(Patch::start));
        StringBuilder out = new StringBuilder(source.length() + 32);
        int done = 0;
        for (Patch p : patches) {
            out.append(source, done, p.start()).append(p.replacement());
            done = p.end();
        }
        return out.append(source, done, source.length()).toString();
    }

    private static double distance(float[] a, float[] b) {
        double sum = 0;
        for (int i = 0; i < a.length; i++) {
            sum += Math.abs(a[i] - b[i]);
        }
        return sum;
    }

    private String nearest(float[] curve) {
        Map.Entry<String, float[]> best = CURVES.entrySet().stream()
                .min(Comparator.comparingDouble(e -> distance(curve, e.getValue()))).orElseThrow();
        if (distance(curve, best.getValue()) > 0.05) {
            diagnostics.add("Freie Bezier-Kurve auf " + best.getKey() + " angenähert");
        }
        return best.getKey();
    }
}

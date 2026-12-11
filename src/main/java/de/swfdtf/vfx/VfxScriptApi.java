package de.swfdtf.vfx;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Effekt-Steuerung aus {@code .vjava} ({@code #4848}): {@code vfx.play}, {@code vfx.stop}, {@code vfx.attach} und
 * {@code vfx.set} mit Typprüfung und Vervollständigung. {@link #execute} passt als Methodenreferenz auf den
 * Host-Befehls-Empfänger der Skript-Laufzeit ({@code runtime.setHostCommandHandler("vfx", api::execute)}), das
 * Paket bleibt dabei ohne interne Abhängigkeiten.
 *
 * <pre>
 * vfx.play("spark", at = hero.hand_r, id = "s1")   // id optional, Standard ist der Effektname
 * vfx.attach("s1", hero.hand_l)
 * vfx.set("s1", "rate", 20)                        // rate, sizeScale, tint = [r, g, b, a]
 * vfx.stop("s1")
 * </pre>
 *
 * <p>{@link #update(float)} setzt je Frame den Ursprung angehefteter Effekte absolut auf die Knochenposition (keine
 * aufsummierten Differenzen, daher driftfrei) und schreitet danach die {@link VfxWorld} fort. Bereits erzeugte
 * Partikel bleiben im Weltraum. Nicht thread-sicher.</p>
 */
public final class VfxScriptApi {

    /** Quelle der Knochenpositionen eines Objekts (z. B. ein animiertes Skelett). */
    public interface BoneSource {
        /**
         * Liefert die Knochennamen (für Prüfung und Vervollständigung).
         *
         * @return Namen
         */
        List<String> boneNames();

        /**
         * Schreibt die aktuelle Weltposition eines Knochens.
         *
         * @param bone Knochenname
         * @param out Ziel für {@code x y z}
         * @return {@code false}, wenn der Knochen unbekannt ist
         */
        boolean bonePosition(String bone, float[] out);
    }

    private static final List<String> COMMANDS = List.of("attach", "play", "set", "stop");
    private static final Map<String, VfxParamType> PARAMETERS = parameters();
    private static final Pattern NAMED = Pattern.compile("^([A-Za-z_]\\w*)\\s*=(?!=)\\s*(.+)$");
    private static final Pattern ANCHOR = Pattern.compile("^([A-Za-z_]\\w*)\\.([A-Za-z_]\\w*)$");

    private final VfxWorld world;
    private final Map<String, EmitterAsset> effects = new LinkedHashMap<>();
    private final Map<String, BoneSource> objects = new LinkedHashMap<>();
    private final Map<String, Playing> playing = new LinkedHashMap<>();
    private final float[] point = new float[3];

    /** Laufender Effekt mit optionalem Anker. */
    private static final class Playing {
        private final int handle;
        private String object;
        private String bone;

        Playing(int handle) {
            this.handle = handle;
        }
    }

    /** Geprüfter Aufruf: Positionsargumente und benannte Argumente. */
    private record Call(List<String> positional, Map<String, String> named) {
    }

    /**
     * Erstellt die Schnittstelle.
     *
     * @param world Laufzeit, in der die Effekte laufen
     */
    public VfxScriptApi(VfxWorld world) {
        this.world = Objects.requireNonNull(world, "world");
    }

    private static Map<String, VfxParamType> parameters() {
        Map<String, VfxParamType> m = new LinkedHashMap<>();
        m.put("rate", VfxParamType.FLOAT);
        m.put("sizeScale", VfxParamType.FLOAT);
        m.put("tint", VfxParamType.COLOR);
        return m;
    }

    /**
     * Registriert einen Effekt unter einem Skriptnamen.
     *
     * @param name Name
     * @param asset CPU-Emitter
     */
    public void registerEffect(String name, EmitterAsset asset) {
        if (asset.simulation() != VfxSimTarget.CPU) {
            throw new IllegalArgumentException("Skripteffekte müssen CPU-Emitter sein: " + name);
        }
        effects.put(Objects.requireNonNull(name, "name"), asset);
    }

    /**
     * Macht die Knochen eines Objekts als {@code objekt.knochen} verfügbar.
     *
     * @param object Objektname im Skript
     * @param source Knochenquelle
     */
    public void bindBones(String object, BoneSource source) {
        objects.put(Objects.requireNonNull(object, "object"), Objects.requireNonNull(source, "source"));
    }

    /**
     * Liefert das Handle eines laufenden Effekts.
     *
     * @param id Skript-ID
     * @return Handle oder {@code -1}
     */
    public int handle(String id) {
        Playing p = playing.get(id);
        return p != null && world.isAlive(p.handle) ? p.handle : -1;
    }

    /**
     * Prüft Befehl, Argumentzahl, Namen, Literaltypen, Effektnamen und Knochen, ohne etwas auszuführen. Werte, die
     * erst zur Laufzeit feststehen (Variablen, Ausdrücke bei {@code set}), prüft {@link #execute}.
     *
     * @param command Befehlsname ohne {@code vfx.}
     * @param arguments Argumenttexte
     * @throws IllegalArgumentException mit Begründung
     */
    public void check(String command, List<String> arguments) {
        Call call = parse(command, arguments);
        switch (command) {
            case "play" -> {
                expect(command, call, 1, "at", "id");
                String effect = string(call.positional().get(0), "Effektname");
                if (!effects.containsKey(effect)) {
                    throw new IllegalArgumentException("Unbekannter Effekt: " + effect);
                }
                if (call.named().containsKey("at")) {
                    anchor(call.named().get("at"));
                }
                if (call.named().containsKey("id")) {
                    string(call.named().get("id"), "id");
                }
            }
            case "stop" -> {
                expect(command, call, 1);
                string(call.positional().get(0), "id");
            }
            case "attach" -> {
                expect(command, call, 2);
                string(call.positional().get(0), "id");
                anchor(call.positional().get(1));
            }
            default -> {
                expect(command, call, 3);
                string(call.positional().get(0), "id");
                String name = string(call.positional().get(1), "Parametername");
                VfxParamType type = PARAMETERS.get(name);
                if (type == null) {
                    throw new IllegalArgumentException("Unbekannter Parameter: " + name);
                }
                String value = call.positional().get(2);
                if (isString(value) || value.equals("true") || value.equals("false")
                        || type == VfxParamType.FLOAT && value.startsWith("[")
                        || type == VfxParamType.COLOR && (isNumber(value)
                                || value.startsWith("[") && value.split(",").length != 4)) {
                    throw new IllegalArgumentException("Parameter " + name + " erwartet " + type + ": " + value);
                }
            }
        }
    }

    /**
     * Führt einen Befehl aus.
     *
     * @param command Befehlsname ohne {@code vfx.}
     * @param arguments Argumenttexte
     * @param evaluator wertet Ausdrücke bei {@code set} aus
     * @throws IllegalArgumentException bei Typ- oder Namensfehlern
     */
    public void execute(String command, List<String> arguments, Function<String, Object> evaluator) {
        check(command, arguments);
        Call call = parse(command, arguments);
        String first = string(call.positional().get(0), "Name");
        switch (command) {
            case "play" -> play(first, call.named());
            case "stop" -> {
                world.stop(require(first).handle);
                playing.remove(first);
            }
            case "attach" -> {
                Playing p = require(first);
                String[] target = anchor(call.positional().get(1));
                p.object = target[0];
                p.bone = target[1];
                follow(p);
            }
            default -> set(require(first).handle, string(call.positional().get(1), "Parametername"),
                    call.positional().get(2), evaluator);
        }
    }

    private void play(String effect, Map<String, String> named) {
        String id = named.containsKey("id") ? string(named.get("id"), "id") : effect;
        Playing old = playing.get(id);
        if (old != null) {
            world.stop(old.handle);
        }
        Playing p = new Playing(world.spawn(effects.get(effect), 0f, 0f, 0f));
        if (named.containsKey("at")) {
            String[] target = anchor(named.get("at"));
            p.object = target[0];
            p.bone = target[1];
            follow(p);
        }
        playing.put(id, p);
    }

    private void set(int handle, String name, String text, Function<String, Object> evaluator) {
        if (PARAMETERS.get(name) == VfxParamType.FLOAT) {
            float value = number(text, evaluator);
            if (name.equals("rate")) {
                world.setSpawnRate(handle, value);
            } else {
                world.setSizeScale(handle, value);
            }
            return;
        }
        float[] c = new float[4];
        if (text.startsWith("[") && text.endsWith("]")) {
            String[] parts = text.substring(1, text.length() - 1).split(",");
            for (int i = 0; i < 4; i++) {
                c[i] = number(parts[i].trim(), evaluator);
            }
        } else {
            if (!(evaluator.apply(text) instanceof List<?> list) || list.size() != 4) {
                throw new IllegalArgumentException("Parameter " + name + " erwartet COLOR: " + text);
            }
            for (int i = 0; i < 4; i++) {
                if (!(list.get(i) instanceof Number n)) {
                    throw new IllegalArgumentException("Parameter " + name + " erwartet COLOR: " + text);
                }
                c[i] = n.floatValue();
            }
        }
        world.setTint(handle, c[0], c[1], c[2], c[3]);
    }

    private static float number(String text, Function<String, Object> evaluator) {
        if (isNumber(text)) {
            return Float.parseFloat(text);
        }
        if (evaluator.apply(text) instanceof Number n) {
            return n.floatValue();
        }
        throw new IllegalArgumentException("Zahl erwartet: " + text);
    }

    /**
     * Zieht angeheftete Effekte auf ihre Knochen und aktualisiert die Welt.
     *
     * @param dt Zeitschritt in Sekunden
     */
    public void update(float dt) {
        playing.values().removeIf(p -> !world.isAlive(p.handle));
        for (Playing p : playing.values()) {
            follow(p);
        }
        world.update(dt);
    }

    private void follow(Playing p) {
        if (p.object != null && objects.get(p.object).bonePosition(p.bone, point)) {
            world.setPosition(p.handle, point[0], point[1], point[2]);
        }
    }

    /**
     * Vervollständigt eine angefangene Skriptzeile.
     *
     * @param linePrefix Text vom Zeilenanfang bis zum Cursor
     * @return Kandidaten für das letzte angefangene Wort, sortiert
     */
    public List<String> complete(String linePrefix) {
        String line = linePrefix.stripLeading();
        int open = line.indexOf('(');
        if (open < 0) {
            return matching(COMMANDS.stream().map(c -> "vfx." + c).toList(), line);
        }
        Matcher at = Pattern.compile("(?:\\bat\\s*=\\s*|^vfx\\.attach\\([^,]*,\\s*)([\\w.]*)$").matcher(line);
        if (at.find()) {
            List<String> anchors = new ArrayList<>();
            objects.forEach((object, source) -> source.boneNames().forEach(b -> anchors.add(object + "." + b)));
            return matching(anchors, at.group(1));
        }
        Matcher quoted = Pattern.compile("^vfx\\.(\\w+)\\(([^,]*,\\s*)?\"([^\"]*)$").matcher(line);
        if (!quoted.find()) {
            return List.of();
        }
        if (quoted.group(2) != null) {
            return quoted.group(1).equals("set") ? matching(PARAMETERS.keySet(), quoted.group(3)) : List.of();
        }
        return matching(quoted.group(1).equals("play") ? effects.keySet() : playing.keySet(), quoted.group(3));
    }

    private static List<String> matching(Iterable<String> candidates, String prefix) {
        TreeSet<String> result = new TreeSet<>();
        for (String candidate : candidates) {
            if (candidate.startsWith(prefix)) {
                result.add(candidate);
            }
        }
        return List.copyOf(result);
    }

    private static Call parse(String command, List<String> arguments) {
        if (!COMMANDS.contains(command)) {
            throw new IllegalArgumentException("Unbekannter Befehl: vfx." + command);
        }
        List<String> positional = new ArrayList<>();
        Map<String, String> named = new LinkedHashMap<>();
        for (String argument : arguments) {
            Matcher m = NAMED.matcher(argument.trim());
            if (m.matches()) {
                if (named.put(m.group(1), m.group(2).trim()) != null) {
                    throw new IllegalArgumentException("Argument doppelt: " + m.group(1));
                }
            } else if (named.isEmpty()) {
                positional.add(argument.trim());
            } else {
                throw new IllegalArgumentException("Positionsargument nach benanntem Argument: " + argument);
            }
        }
        return new Call(positional, named);
    }

    private static void expect(String command, Call call, int positional, String... names) {
        if (call.positional().size() != positional || !List.of(names).containsAll(call.named().keySet())) {
            throw new IllegalArgumentException("vfx." + command + " erwartet " + positional
                    + " Argumente und optional " + List.of(names));
        }
    }

    private static boolean isString(String text) {
        return text.length() >= 2 && text.startsWith("\"") && text.endsWith("\"");
    }

    private static boolean isNumber(String text) {
        return text.matches("-?\\d+(\\.\\d+)?");
    }

    private static String string(String text, String what) {
        if (!isString(text)) {
            throw new IllegalArgumentException(what + " muss ein String in Anführungszeichen sein: " + text);
        }
        return text.substring(1, text.length() - 1);
    }

    private String[] anchor(String text) {
        Matcher m = ANCHOR.matcher(text);
        if (!m.matches()) {
            throw new IllegalArgumentException("Anker muss objekt.knochen sein: " + text);
        }
        BoneSource source = objects.get(m.group(1));
        if (source == null || !source.boneNames().contains(m.group(2))) {
            throw new IllegalArgumentException("Unbekannter Anker: " + text);
        }
        return new String[] {m.group(1), m.group(2)};
    }

    private Playing require(String id) {
        Playing p = playing.get(id);
        if (p == null || !world.isAlive(p.handle)) {
            throw new IllegalArgumentException("Kein laufender Effekt: " + id);
        }
        return p;
    }
}

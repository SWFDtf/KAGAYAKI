package de.swfdtf.tools;

import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.VJavaAst;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Ermittelt für jedes erreichbare Ende eine Entscheidungsfolge samt Flag-Belegung ({@code #5409}).
 *
 * <p>Die Suche läuft als Breitensuche über den Zustandsraum der echten {@link ScriptRuntime} (Position,
 * Aufrufstapel, Variablen) und liefert damit je Ende eine kürzeste Folge. Es wird <b>kein</b> SMT-Solver
 * eingesetzt. Texteingaben werden mit den Zeichenkettenliteralen der Skriptbedingungen, dem Vorgabewert und einem
 * Fremdwert belegt. Nicht erfasst sind Bedingungen auf {@code persistent}-Daten aus früheren Spielständen; bei
 * Zufallsanweisungen gilt die Folge nur für den Zufallsstartwert {@value #SEED}. {@link Exploration#complete()}
 * ist nur dann wahr, wenn das Zustandslimit nicht erreicht wurde und kein Zufall im Spiel ist.</p>
 */
public final class SymbolicStoryExecutor {

    /** Zufallsstartwert aller Durchläufe. */
    public static final long SEED = 5409L;
    private static final String OTHER_INPUT = "kgy-anderer-wert";
    private static final Pattern LITERAL = Pattern.compile("\"([^\"]*)\"|'([^']*)'");

    private final VJavaAst.ProjectAst project;
    private final String entryLabel;
    private final int maxStates;

    /**
     * Erzeugt den Ausführer mit höchstens 20 000 Zuständen.
     *
     * @param project    geladenes Projekt
     * @param entryLabel Startlabel
     */
    public SymbolicStoryExecutor(VJavaAst.ProjectAst project, String entryLabel) {
        this(project, entryLabel, 20_000);
    }

    /**
     * Erzeugt den Ausführer.
     *
     * @param project    geladenes Projekt
     * @param entryLabel Startlabel
     * @param maxStates  maximale Zahl untersuchter Zustände
     */
    public SymbolicStoryExecutor(VJavaAst.ProjectAst project, String entryLabel, int maxStates) {
        this.project = Objects.requireNonNull(project, "project");
        this.entryLabel = Objects.requireNonNull(entryLabel, "entryLabel");
        this.maxStates = maxStates;
    }

    /**
     * Nachweis für ein Ende.
     *
     * @param ending    Label, in dem die Story endet
     * @param decisions Entscheidungsfolge ab dem Startlabel
     * @param flags     Variablenbelegung am Ende
     */
    public record Witness(String ending, List<StoryDecision> decisions, Map<String, Object> flags) {
    }

    /**
     * Ergebnis der Suche.
     *
     * @param endings  End-Label auf Nachweis
     * @param states   Zahl untersuchter Zustände
     * @param complete ob der Zustandsraum vollständig untersucht wurde
     */
    public record Exploration(Map<String, Witness> endings, int states, boolean complete) {
    }

    /**
     * Untersucht den Zustandsraum.
     *
     * @return Nachweise je erreichbarem Ende
     */
    public Exploration explore() {
        Map<String, Witness> endings = new LinkedHashMap<>();
        Set<String> inputs = new LinkedHashSet<>();
        boolean random = scan(project, inputs);
        inputs.add(OTHER_INPUT);
        Set<Object> seen = new HashSet<>();
        Deque<List<StoryDecision>> queue = new ArrayDeque<>();
        queue.add(List.of());
        int states = 0;
        boolean truncated = false;
        while (!queue.isEmpty()) {
            if (states >= maxStates) {
                truncated = true;
                break;
            }
            List<StoryDecision> path = queue.poll();
            StoryDriver driver = replay(path);
            ScriptRuntime runtime = driver.runtime();
            var snapshot = runtime.snapshotExecution();
            Map<String, Object> flags = runtime.getStateStore().snapshotMap();
            if (!seen.add(List.of(String.valueOf(snapshot.currentLabel()), snapshot.statementIndex(),
                    snapshot.callStack(), snapshot.status(), flags))) {
                continue;
            }
            states++;
            List<StoryDecision> next = new ArrayList<>();
            switch (runtime.getStatus()) {
                case ENDED -> endings.putIfAbsent(runtime.getCurrentLabel(),
                        new Witness(runtime.getCurrentLabel(), path, flags));
                case WAITING_MENU -> {
                    driver.selectable().forEach(i -> next.add(StoryDecision.choice(i)));
                    if (runtime.getActiveMenu().timeoutSeconds() != null) {
                        next.add(StoryDecision.timeout());
                    }
                }
                // explore3d: hier entscheidet der Spieler durch Laufen; die Erkundung bleibt unvollstaendig.
                case EXPLORING -> truncated = true;
                case WAITING_INPUT -> {
                    next.add(StoryDecision.input(null));
                    inputs.forEach(text -> next.add(StoryDecision.input(text)));
                }
                default -> throw new IllegalStateException("Unerwarteter Status " + runtime.getStatus());
            }
            for (StoryDecision decision : next) {
                List<StoryDecision> extended = new ArrayList<>(path);
                extended.add(decision);
                queue.add(List.copyOf(extended));
            }
        }
        return new Exploration(endings, states, !truncated && !random);
    }

    /**
     * Spielt eine Entscheidungsfolge ab.
     *
     * @param decisions Folge
     * @return End-Label oder {@code null}, wenn die Story danach noch nicht beendet ist
     */
    public String endingOf(List<StoryDecision> decisions) {
        ScriptRuntime runtime = replay(decisions).runtime();
        return runtime.getStatus() == ScriptRuntime.Status.ENDED ? runtime.getCurrentLabel() : null;
    }

    private StoryDriver replay(List<StoryDecision> path) {
        StoryDriver driver = new StoryDriver(project, entryLabel, SEED);
        path.forEach(driver::apply);
        return driver;
    }

    /** Sammelt Zeichenkettenliterale aus Bedingungen und meldet, ob das Projekt Zufallsanweisungen enthält. */
    private static boolean scan(VJavaAst.ProjectAst project, Set<String> literals) {
        boolean random = false;
        Deque<VJavaAst.Statement> todo = new ArrayDeque<>();
        project.labels().values().forEach(label -> todo.addAll(label.statements()));
        while (!todo.isEmpty()) {
            switch (todo.pop()) {
                case VJavaAst.IfStatement s -> s.branches().forEach(b -> {
                    collect(b.conditionExpr(), literals);
                    todo.addAll(b.body());
                });
                case VJavaAst.MenuStatement s -> s.choices().forEach(c -> {
                    collect(c.conditionExpr(), literals);
                    todo.addAll(c.body());
                });
                case VJavaAst.MatchStatement s -> {
                    s.cases().forEach(c -> {
                        collect(c.patternExpr(), literals);
                        todo.addAll(c.body());
                    });
                    if (s.defaultBody() != null) {
                        todo.addAll(s.defaultBody());
                    }
                }
                case VJavaAst.WhileStatement s -> todo.addAll(s.body());
                case VJavaAst.RepeatStatement s -> todo.addAll(s.body());
                case VJavaAst.ParallelStatement s -> todo.addAll(s.statements());
                case VJavaAst.RandomStatement s -> {
                    random = true;
                    s.branches().forEach(b -> todo.addAll(b.body()));
                }
                default -> {
                }
            }
        }
        return random;
    }

    private static void collect(String expression, Set<String> literals) {
        if (expression == null) {
            return;
        }
        Matcher m = LITERAL.matcher(expression);
        while (m.find()) {
            literals.add(m.group(1) != null ? m.group(1) : m.group(2));
        }
    }
}

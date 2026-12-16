package de.swfdtf.narrative;

import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.parser.VJavaAst;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Diff-basierter State-Reconciler für Live-Änderungen an {@code .vjava}-Skripten ({@code #4246}).
 *
 * <p>Ergänzt {@link ScriptSession#hotSwapProject}: Die Anweisungen des aktuellen Knotens (Label) werden per
 * längster gemeinsamer Teilfolge (ohne Zeilennummern) zugeordnet, geänderte Zeilen über ihre Lage zwischen den
 * Treffern. So werden Aufrufstapel, verschachtelte Menü-/{@code if}-Rümpfe und der Anweisungsindex auf den neuen
 * Stand umgeschrieben. Der {@link RelationshipGraph} wird nicht aus Skripten abgeleitet und bleibt daher
 * unangetastet. Wird der umschließende Block selbst gelöscht, fällt die Position auf den Elternblock zurück.</p>
 */
public final class NarrativeHotReloadReconciler {

    private static final Pattern POSITION =
            Pattern.compile("(sourceFile=[^,\\]\\)]*, )?lineNumber=\\d+");

    /**
     * Ergebnis eines Reloads.
     *
     * @param nodeKey        Knoten-ID ({@link StoryFlowchartExtractor#labelKey}) danach, {@code null} ohne Label
     * @param statementIndex Anweisungsindex im innersten Block danach
     * @param swap           Zusammenfassung des Hot-Swaps
     */
    public record Result(String nodeKey, int statementIndex, ScriptRuntime.HotSwapResult swap) {
    }

    private record Slot(List<VJavaAst.Statement> body, String key) {
    }

    private record Step(int index, Slot slot) {
    }

    private NarrativeHotReloadReconciler() {
    }

    /**
     * Spielt ein neues Projekt in die laufende Sitzung ein und erhält die Position.
     *
     * @param session laufende Sitzung
     * @param updated neues Projekt
     * @return Ergebnis
     */
    public static Result reconcile(ScriptSession session, VJavaAst.ProjectAst updated) {
        Objects.requireNonNull(session, "session");
        Objects.requireNonNull(updated, "updated");
        ScriptRuntime runtime = session.getRuntime();
        Map<String, VJavaAst.LabelNode> oldLabels = runtime.getProjectAst().labels();
        ScriptRuntime.ExecutionSnapshot before = runtime.snapshotExecution();
        ScriptRuntime.HotSwapResult swap = session.hotSwapProject(updated);
        if (before.currentLabel() == null) {
            return new Result(null, before.statementIndex(), swap);
        }

        List<ScriptRuntime.StackFrame> frames = new ArrayList<>();
        String label = null;
        List<VJavaAst.Statement> oldBlock = null;
        List<VJavaAst.Statement> newBlock = null;
        String oldLabel = null;
        int depth = before.callStack().size();
        int index = before.statementIndex();
        boolean truncated = false;
        for (int i = 0; i <= depth && !truncated; i++) {
            ScriptRuntime.StackFrame frame = i < depth ? before.callStack().get(i) : null;
            String frameLabel = frame != null ? frame.labelName() : before.currentLabel();
            if (oldBlock == null) {
                oldLabel = frameLabel;
                VJavaAst.LabelNode old = oldLabels.get(oldLabel);
                if (old == null) {
                    return new Result(StoryFlowchartExtractor.labelKey(before.currentLabel()), index, swap);
                }
                label = matchLabel(oldLabel, old, updated.labels());
                if (label == null) {
                    // Label ersatzlos entfernt: die Laufzeit führt die alten Anweisungen zu Ende.
                    return new Result(
                            StoryFlowchartExtractor.labelKey(before.currentLabel()), before.statementIndex(), swap);
                }
                oldBlock = old.statements();
                newBlock = updated.labels().get(label).statements();
            }
            if (frame == null) {
                index = map(oldBlock, newBlock, index);
            } else if (frame.isCallBoundary()) {
                int resume = map(oldBlock, newBlock, frame.statementIndex() - 1) + 1;
                frames.add(new ScriptRuntime.StackFrame(label, resume, newBlock, List.of(), true));
                oldBlock = null;
            } else {
                int at = frame.statementIndex() - 1;
                Step step = descend(oldBlock, newBlock, at, frame.childStatements());
                if (step.slot() == null) {
                    index = step.index();
                    truncated = true;
                } else {
                    frames.add(new ScriptRuntime.StackFrame(
                            label, step.index() + 1, newBlock, step.slot().body(), false));
                    oldBlock = frame.childStatements();
                    newBlock = step.slot().body();
                }
            }
        }

        ScriptRuntime.Status status = before.status();
        ScriptRuntime.MenuPrompt menu = before.activeMenu();
        if (status == ScriptRuntime.Status.WAITING_MENU && menu != null && index < newBlock.size()
                && newBlock.get(index) instanceof VJavaAst.MenuStatement updatedMenu) {
            menu = refresh(menu, updatedMenu);
        }
        boolean refreshed = runtime.relocateExecution(label, index, frames, menu);
        return new Result(StoryFlowchartExtractor.labelKey(label), index, new ScriptRuntime.HotSwapResult(
                swap.updatedLabels(), swap.addedLabels(), swap.removedLabels(), refreshed,
                swap.javaBlocksRecompiled()));
    }

    /** Liefert das Label selbst oder bei Umbenennung das mit den meisten gemeinsamen Anweisungen. */
    private static String matchLabel(String name, VJavaAst.LabelNode old, Map<String, VJavaAst.LabelNode> updated) {
        if (updated.containsKey(name)) {
            return name;
        }
        // Umbenennung nur, wenn mehr als die Hälfte wiederkehrt (ein gemeinsames „return" reicht nicht).
        String best = null;
        int bestScore = old.statements().size() / 2;
        for (Map.Entry<String, VJavaAst.LabelNode> e : updated.entrySet()) {
            int score = lcs(shapes(old.statements()), shapes(e.getValue().statements()))[0][0];
            if (score > bestScore) {
                best = e.getKey();
                bestScore = score;
            }
        }
        return best;
    }

    /** Folgt dem Rumpf, in dem die Ausführung steht, in den neuen Block. */
    private static Step descend(List<VJavaAst.Statement> oldBlock, List<VJavaAst.Statement> newBlock, int at,
                                List<VJavaAst.Statement> child) {
        int mapped = map(oldBlock, newBlock, at);
        if (at < 0 || at >= oldBlock.size() || mapped >= newBlock.size()
                || oldBlock.get(at).getClass() != newBlock.get(mapped).getClass()) {
            return new Step(mapped, null);
        }
        List<Slot> oldSlots = slots(oldBlock.get(at));
        List<Slot> newSlots = slots(newBlock.get(mapped));
        for (int i = 0; i < oldSlots.size(); i++) {
            Slot old = oldSlots.get(i);
            boolean exact = old.body().equals(child);
            // Menüoptionen mit Inline-Sprung laufen als Rumpf plus angehängtem jump.
            boolean withJump = !exact && child.size() == old.body().size() + 1
                    && child.get(child.size() - 1) instanceof VJavaAst.JumpStatement
                    && child.subList(0, old.body().size()).equals(old.body());
            if (!exact && !withJump) {
                continue;
            }
            Slot target = null;
            for (Slot candidate : newSlots) {
                if (candidate.key().equals(old.key())) {
                    target = candidate;
                    break;
                }
            }
            if (target == null && i < newSlots.size()) {
                target = newSlots.get(i);
            }
            if (target != null && withJump) {
                List<VJavaAst.Statement> body = new ArrayList<>(target.body());
                body.add(child.get(child.size() - 1));
                target = new Slot(List.copyOf(body), target.key());
            }
            return new Step(mapped, target);
        }
        return new Step(mapped, null);
    }

    private static List<Slot> slots(VJavaAst.Statement statement) {
        List<Slot> out = new ArrayList<>();
        switch (statement) {
            case VJavaAst.MenuStatement m -> m.choices().forEach(c -> out.add(new Slot(c.body(), c.text())));
            case VJavaAst.IfStatement f -> f.branches().forEach(
                    b -> out.add(new Slot(b.body(), String.valueOf(b.conditionExpr()))));
            case VJavaAst.MatchStatement m -> {
                m.cases().forEach(c -> out.add(new Slot(c.body(), c.patternExpr())));
                if (m.defaultBody() != null) {
                    out.add(new Slot(m.defaultBody(), "default"));
                }
            }
            case VJavaAst.WhileStatement w -> out.add(new Slot(w.body(), "while"));
            case VJavaAst.RepeatStatement r -> out.add(new Slot(r.body(), "repeat"));
            case VJavaAst.RandomStatement r -> r.branches().forEach(
                    b -> out.add(new Slot(b.body(), "random" + out.size())));
            default -> {
                // Keine verschachtelten Rümpfe.
            }
        }
        return out;
    }

    private static ScriptRuntime.MenuPrompt refresh(ScriptRuntime.MenuPrompt menu, VJavaAst.MenuStatement updated) {
        List<ScriptRuntime.ChoiceOption> options = new ArrayList<>();
        for (int i = 0; i < menu.options().size(); i++) {
            ScriptRuntime.ChoiceOption o = menu.options().get(i);
            VJavaAst.MenuChoice choice = i < updated.choices().size() ? updated.choices().get(i) : o.astChoice();
            String text = choice.text().equals(o.astChoice().text()) ? o.text() : choice.text();
            options.add(new ScriptRuntime.ChoiceOption(o.index(), text, o.enabled(), o.visible(), choice));
        }
        return new ScriptRuntime.MenuPrompt(
                menu.caption(), menu.timeoutSeconds(), menu.remainingSeconds(), options);
    }

    /**
     * Bildet einen alten Anweisungsindex ab: Treffer der gemeinsamen Teilfolge direkt, sonst derselbe Abstand hinter
     * dem letzten Treffer, begrenzt durch den nächsten Treffer. Wurde die Anweisung gelöscht, bleibt die Position
     * auf dem Vorgänger, damit beim Weiterschalten nichts übersprungen wird.
     */
    private static int map(List<VJavaAst.Statement> oldBlock, List<VJavaAst.Statement> newBlock, int index) {
        if (newBlock.isEmpty() || index < 0) {
            return 0;
        }
        List<String> a = shapes(oldBlock);
        List<String> b = shapes(newBlock);
        int[][] table = lcs(a, b);
        int i = 0;
        int j = 0;
        int anchorOld = -1;
        int anchorNew = -1;
        int nextNew = b.size();
        while (i < a.size() && j < b.size()) {
            if (a.get(i).equals(b.get(j))) {
                if (i == index) {
                    return j;
                }
                if (i > index) {
                    nextNew = j;
                    break;
                }
                anchorOld = i++;
                anchorNew = j++;
            } else if (table[i + 1][j] >= table[i][j + 1]) {
                i++;
            } else {
                j++;
            }
        }
        int candidate = anchorNew + (index - anchorOld);
        return Math.max(0, Math.min(candidate, nextNew - 1));
    }

    private static int[][] lcs(List<String> a, List<String> b) {
        int[][] t = new int[a.size() + 1][b.size() + 1];
        for (int i = a.size() - 1; i >= 0; i--) {
            for (int j = b.size() - 1; j >= 0; j--) {
                t[i][j] = a.get(i).equals(b.get(j)) ? t[i + 1][j + 1] + 1 : Math.max(t[i + 1][j], t[i][j + 1]);
            }
        }
        return t;
    }

    private static List<String> shapes(List<VJavaAst.Statement> statements) {
        return statements.stream().map(s -> POSITION.matcher(s.toString()).replaceAll("")).toList();
    }
}

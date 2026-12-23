package de.swfdtf.tools;

import de.swfdtf.parser.VJavaAst;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Interaktive Spracheinführung mit 20 aufeinander aufbauenden Lektionen ({@code #5393}).
 *
 * <p>Jede Lektion erklärt genau die neuen Sprachmittel an einem Beispiel, stellt eine Aufgabe und prüft die Lösung
 * mit {@link TutorialExerciseChecker} am Syntaxbaum des echten Parsers. Vorausgesetzt wird nur, was eine frühere
 * Lektion gezeigt hat. Die Weboberfläche liefert {@link FormatterPlayground} unter {@code /tour}.</p>
 */
public final class VJavaTour {

    /**
     * Eine Lektion.
     *
     * @param id          Nummer ab 1
     * @param title       Titel
     * @param explanation Erklärung in einfachen Worten
     * @param example     lauffähiges Beispiel
     * @param task        Aufgabe
     * @param starter     Ausgangstext im Editor
     * @param solution    Musterlösung
     * @param exercise    automatische Prüfung
     */
    public record Lesson(int id, String title, String explanation, String example, String task, String starter,
            String solution, TutorialExerciseChecker.Exercise exercise) {
    }

    private static final String START = "label start:\n";
    private static final List<Lesson> LESSONS = build();

    private VJavaTour() {
    }

    /**
     * Liefert alle Lektionen.
     *
     * @return Lektionen in Reihenfolge
     */
    public static List<Lesson> lessons() {
        return LESSONS;
    }

    /**
     * Prüft eine Lösung.
     *
     * @param id     Lektionsnummer ab 1
     * @param source Quelltext
     * @return Prüfbericht
     * @throws IllegalArgumentException bei unbekannter Nummer
     */
    public static TutorialExerciseChecker.Report check(int id, String source) {
        if (id < 1 || id > LESSONS.size()) {
            throw new IllegalArgumentException("Unbekannte Lektion: " + id);
        }
        return new TutorialExerciseChecker().check(LESSONS.get(id - 1).exercise(), source);
    }

    private static List<Lesson> build() {
        List<Lesson> list = new ArrayList<>();
        add(list, "Der erste Satz",
                "Eine Geschichte beginnt mit \"label start:\". Alles, was dazugehört, steht darunter und ist um vier "
                        + "Leerzeichen eingerückt. Ein Text in Anführungszeichen wird im Spiel angezeigt.",
                START + "    \"Es war einmal.\"\n",
                "Zeige einen eigenen Satz an.", START,
                START + "    \"Hallo Welt.\"\n",
                check("say", "Ein Satz in label start", says(1)));
        add(list, "Aufhören mit return",
                "Mehrere Sätze erscheinen nacheinander. \"return\" beendet die Geschichte.",
                START + "    \"Erstens.\"\n    \"Zweitens.\"\n    return\n",
                "Zeige zwei Sätze und beende mit return.", START + "    \"Erster Satz.\"\n",
                START + "    \"Erster Satz.\"\n    \"Zweiter Satz.\"\n    return\n",
                check("say", "Zwei Sätze", says(2)),
                check("return", "Ende mit return", has(VJavaAst.ReturnStatement.class)));
        add(list, "Figuren",
                "Ganz oben, ohne Einrückung, legst du mit \"define\" eine Figur an. Ihr Kurzname vor dem Text lässt "
                        + "sie sprechen.",
                "define lena = Character(\"Lena\")\n\n" + START + "    lena \"Hallo.\"\n    return\n",
                "Lege eine Figur an und lass sie etwas sagen.", START + "    \"Wer spricht?\"\n    return\n",
                "define tom = Character(\"Tom\")\n\n" + START + "    tom \"Ich bin Tom.\"\n    return\n",
                check("character", "Eine definierte Figur spricht", speaks(c -> true)));
        add(list, "Farben",
                "Hinter dem Namen kann eine Farbe stehen, geschrieben als color=\"#rrggbb\".",
                "define lena = Character(\"Lena\", color=\"#58a6ff\")\n\n" + START + "    lena \"Blau.\"\n"
                        + "    return\n",
                "Gib deiner Figur eine Farbe und lass sie sprechen.",
                "define tom = Character(\"Tom\")\n\n" + START + "    tom \"Grau.\"\n    return\n",
                "define tom = Character(\"Tom\", color=\"#ff8800\")\n\n" + START + "    tom \"Orange.\"\n"
                        + "    return\n",
                check("color", "Figur mit Farbe spricht", speaks(c -> c.colorHex() != null
                        && c.colorHex().startsWith("#"))));
        add(list, "Springen",
                "Eine Geschichte kann mehrere Abschnitte (label) haben. \"jump name\" springt zum Abschnitt name.",
                START + "    jump wald\n\nlabel wald:\n    \"Im Wald.\"\n    return\n",
                "Lege einen zweiten Abschnitt an und springe dorthin.", START + "    \"Los geht's.\"\n",
                START + "    \"Los geht's.\"\n    jump ziel\n\nlabel ziel:\n    \"Angekommen.\"\n    return\n",
                new TutorialExerciseChecker.Check("jump", "jump auf ein vorhandenes Label",
                        "Lege ein zweites label an und nutze jump.", TutorialExerciseChecker.jumpToExistingLabel()));
        add(list, "Entscheidungen",
                "\"menu:\" zeigt Auswahlmöglichkeiten. Jede Option ist ein Text mit Doppelpunkt; darunter steht, "
                        + "eingerückt, was dann passiert.",
                START + "    menu:\n        \"Links\":\n            \"Du gehst links.\"\n        \"Rechts\":\n"
                        + "            \"Du gehst rechts.\"\n    return\n",
                "Baue ein Menü mit mindestens zwei Optionen.", START + "    \"Wohin?\"\n",
                START + "    menu:\n        \"Tee\":\n            \"Tee kommt.\"\n        \"Kaffee\":\n"
                        + "            \"Kaffee kommt.\"\n    return\n",
                new TutorialExerciseChecker.Check("menu", "menu mit zwei Optionen", "Schreibe zwei Optionen.",
                        TutorialExerciseChecker.menuWithAtLeast(2)));
        add(list, "Verzweigen",
                "Eine Option kann in einen anderen Abschnitt springen.",
                START + "    menu:\n        \"Weiter\":\n            jump ende\n        \"Auch weiter\":\n"
                        + "            jump ende\n\nlabel ende:\n    return\n",
                "Jede Option soll mit jump weiterführen.", START,
                START + "    menu:\n        \"A\":\n            jump a\n        \"B\":\n            jump b\n\n"
                        + "label a:\n    return\n\nlabel b:\n    return\n",
                new TutorialExerciseChecker.Check("branches", "Jede Option springt", "Setze in jede Option ein jump.",
                        TutorialExerciseChecker.everyMenuOptionJumps()));
        add(list, "Variablen",
                "\"default name = wert\" (ohne Einrückung) merkt sich einen Wert. Im Text zeigt [name] den Wert an.",
                "default punkte = 0\n\n" + START + "    \"Du hast [punkte] Punkte.\"\n    return\n",
                "Lege eine Variable an und zeige sie in einem Satz.", START + "    \"Gold?\"\n    return\n",
                "default gold = 5\n\n" + START + "    \"Gold: [gold]\"\n    return\n",
                check("show-var", "Eine default-Variable steht im Text", showsVariable()));
        add(list, "Rechnen",
                "Eine Zeile mit \"$\" ändert eine Variable: = setzt, += addiert, -= zieht ab.",
                "default punkte = 0\n\n" + START + "    $ punkte += 10\n    \"[punkte]\"\n    return\n",
                "Ändere deine Variable und zeige den neuen Wert.",
                "default gold = 5\n\n" + START + "    \"[gold]\"\n    return\n",
                "default gold = 5\n\n" + START + "    $ gold += 3\n    \"[gold]\"\n    return\n",
                check("assign", "Zuweisung an eine default-Variable", assignsDefault()),
                check("show-var", "Wert im Text", showsVariable()));
        add(list, "Bedingungen",
                "\"if bedingung:\" führt den eingerückten Teil nur aus, wenn die Bedingung stimmt. Verglichen wird "
                        + "mit ==, <, >, <= und >=.",
                "default mut = 2\n\n" + START + "    if mut > 1:\n        \"Du bist mutig.\"\n    return\n",
                "Zeige einen Satz nur unter einer Bedingung.", "default mut = 2\n\n" + START + "    return\n",
                "default mut = 2\n\n" + START + "    if mut >= 2:\n        \"Mutig!\"\n    return\n",
                check("if", "Eine if-Bedingung", ifWith(1, false)));
        add(list, "Sonst",
                "\"else:\" gilt, wenn die Bedingung nicht stimmt.",
                "default mut = 0\n\n" + START + "    if mut > 1:\n        \"Vorwärts.\"\n    else:\n"
                        + "        \"Zurück.\"\n    return\n",
                "Schreibe if und else.", "default hunger = 1\n\n" + START + "    return\n",
                "default hunger = 1\n\n" + START + "    if hunger > 0:\n        \"Essen.\"\n    else:\n"
                        + "        \"Satt.\"\n    return\n",
                check("else", "if mit else", ifWith(2, true)));
        add(list, "Mehrere Fälle",
                "\"elif bedingung:\" prüft einen weiteren Fall zwischen if und else.",
                "default note = 2\n\n" + START + "    if note == 1:\n        \"Sehr gut.\"\n    elif note == 2:\n"
                        + "        \"Gut.\"\n    else:\n        \"Weiter üben.\"\n    return\n",
                "Unterscheide drei Fälle.", "default alter = 9\n\n" + START + "    return\n",
                "default alter = 9\n\n" + START + "    if alter < 6:\n        \"Klein.\"\n    elif alter < 12:\n"
                        + "        \"Mittel.\"\n    else:\n        \"Groß.\"\n    return\n",
                check("elif", "if, elif und else", ifWith(3, true)));
        add(list, "Unterprogramme",
                "\"call name\" springt zu einem Abschnitt und kommt nach dessen return wieder zurück.",
                START + "    call gruss\n    \"Zurück.\"\n    return\n\nlabel gruss:\n    \"Hallo!\"\n    return\n",
                "Rufe einen Abschnitt auf, der mit return zurückkehrt.", START + "    return\n",
                START + "    call winken\n    \"Weiter.\"\n    return\n\nlabel winken:\n    \"*winkt*\"\n"
                        + "    return\n",
                check("call", "call auf ein Label mit return", callsReturningLabel()));
        add(list, "Pausen",
                "\"pause 1.0\" wartet so viele Sekunden.",
                START + "    \"Moment\"\n    pause 1.0\n    \"Fertig.\"\n    return\n",
                "Baue eine Pause ein.", START + "    \"Warte\"\n    return\n",
                START + "    \"Warte\"\n    pause 0.5\n    \"Danke.\"\n    return\n",
                check("pause", "Eine pause", has(VJavaAst.PauseStatement.class)));
        add(list, "Hintergründe",
                "\"scene name\" wechselt den Hintergrund. \"with fade\" blendet dabei weich über.",
                START + "    scene black\n    with fade\n    \"Nacht.\"\n    return\n",
                "Wechsle den Hintergrund und blende über.", START + "    return\n",
                START + "    scene himmel\n    with dissolve\n    \"Tag.\"\n    return\n",
                check("scene", "Ein scene", has(VJavaAst.SceneStatement.class)),
                check("with", "Ein Übergang", usesTransition()));
        add(list, "Figurenbilder",
                "\"show name\" zeigt ein Bild an, \"hide name\" nimmt es wieder weg.",
                START + "    show lena\n    \"Da ist sie.\"\n    hide lena\n    return\n",
                "Zeige ein Bild und verstecke es wieder.", START + "    return\n",
                START + "    show tom\n    \"Hallo.\"\n    hide tom\n    return\n",
                check("show", "Ein show", has(VJavaAst.ShowStatement.class)),
                check("hide", "Ein hide", has(VJavaAst.HideStatement.class)));
        add(list, "Musik",
                "\"play music \"datei\"\" startet Musik, \"stop music\" beendet sie.",
                START + "    play music \"audio/thema.ogg\"\n    \"Hörst du?\"\n    stop music\n    return\n",
                "Starte und stoppe Musik.", START + "    return\n",
                START + "    play music \"audio/lied.ogg\"\n    \"La la.\"\n    stop music\n    return\n",
                check("play", "Ein play", has(VJavaAst.PlayStatement.class)),
                check("stop", "Ein stop", has(VJavaAst.StopStatement.class)));
        add(list, "Eingaben",
                "\"input name \"Frage\"\" lässt die spielende Person etwas eintippen und speichert es.",
                "default name = \"Alex\"\n\n" + START + "    input name \"Wie heißt du?\"\n    \"Hallo [name]!\"\n"
                        + "    return\n",
                "Frage etwas ab und zeige die Antwort.", "default tier = \"Hund\"\n\n" + START + "    return\n",
                "default tier = \"Hund\"\n\n" + START + "    input tier \"Lieblingstier?\"\n    \"[tier]!\"\n"
                        + "    return\n",
                check("input", "Ein input", has(VJavaAst.InputStatement.class)),
                check("show-var", "Antwort im Text", showsVariable()));
        add(list, "Wiederholen",
                "\"repeat 3:\" führt den eingerückten Teil dreimal aus.",
                START + "    repeat 3:\n        \"Klopf.\"\n    return\n",
                "Wiederhole einen Satz.", START + "    return\n",
                START + "    repeat 2:\n        \"Hurra!\"\n    return\n",
                check("repeat", "Ein repeat mit Inhalt", any(s -> s instanceof VJavaAst.RepeatStatement r
                        && !r.body().isEmpty())));
        add(list, "Deine Geschichte",
                "Jetzt alles zusammen: eine Figur, eine Variable, ein Menü und eine Bedingung.",
                "define lena = Character(\"Lena\")\ndefault mut = 0\n\n" + START + "    menu:\n"
                        + "        \"Mutig\":\n            $ mut += 1\n        \"Vorsichtig\":\n"
                        + "            $ mut -= 1\n    if mut > 0:\n        lena \"Los!\"\n    return\n",
                "Schreibe eine kleine Geschichte mit Figur, Variable, Menü und Bedingung.", START + "    return\n",
                "define tom = Character(\"Tom\")\ndefault tee = 0\n\n" + START + "    menu:\n"
                        + "        \"Tee\":\n            $ tee += 1\n        \"Nichts\":\n"
                        + "            $ tee = 0\n    if tee > 0:\n        tom \"Prost.\"\n    return\n",
                check("character", "Figur spricht", speaks(c -> true)),
                new TutorialExerciseChecker.Check("menu", "menu mit zwei Optionen", "Schreibe zwei Optionen.",
                        TutorialExerciseChecker.menuWithAtLeast(2)),
                check("assign", "Variable ändern", assignsDefault()),
                check("if", "Bedingung", ifWith(1, false)));
        return List.copyOf(list);
    }

    private static void add(List<Lesson> list, String title, String explanation, String example, String task,
            String starter, String solution, TutorialExerciseChecker.Check... checks) {
        int id = list.size() + 1;
        list.add(new Lesson(id, title, explanation, example, task, starter, solution,
                new TutorialExerciseChecker.Exercise("tour-" + id, title, List.of(checks))));
    }

    private static TutorialExerciseChecker.Check check(String id, String description,
            TutorialExerciseChecker.AstPredicate predicate) {
        return new TutorialExerciseChecker.Check(id, description, "Noch nicht erfüllt: " + description
                + ". Schau dir das Beispiel an.", predicate);
    }

    private static List<VJavaAst.Statement> statements(VJavaAst.ScriptFileAst script) {
        List<VJavaAst.Statement> out = new ArrayList<>();
        TutorialExerciseChecker.walk(script, out::add);
        return out;
    }

    private static TutorialExerciseChecker.AstPredicate any(Predicate<VJavaAst.Statement> predicate) {
        return script -> statements(script).stream().anyMatch(predicate);
    }

    private static TutorialExerciseChecker.AstPredicate has(Class<? extends VJavaAst.Statement> type) {
        return any(type::isInstance);
    }

    private static TutorialExerciseChecker.AstPredicate says(int min) {
        return script -> statements(script).stream().filter(VJavaAst.SayStatement.class::isInstance).count() >= min;
    }

    private static TutorialExerciseChecker.AstPredicate speaks(Predicate<VJavaAst.CharacterDef> character) {
        return script -> script.characters().stream().filter(character).anyMatch(c -> statements(script).stream()
                .anyMatch(s -> s instanceof VJavaAst.SayStatement say && c.id().equals(say.speakerId())));
    }

    private static Set<String> defaults(VJavaAst.ScriptFileAst script) {
        return script.defaultVariables().stream().map(VJavaAst.SetVarStatement::varName)
                .collect(Collectors.toSet());
    }

    private static TutorialExerciseChecker.AstPredicate showsVariable() {
        return script -> defaults(script).stream().anyMatch(name -> statements(script).stream()
                .anyMatch(s -> s instanceof VJavaAst.SayStatement say && say.text().contains("[" + name + "]")));
    }

    private static TutorialExerciseChecker.AstPredicate assignsDefault() {
        return script -> statements(script).stream().anyMatch(s -> s instanceof VJavaAst.SetVarStatement set
                && !set.isDefaultOnly() && defaults(script).contains(set.varName()));
    }

    private static TutorialExerciseChecker.AstPredicate ifWith(int branches, boolean withElse) {
        return any(s -> s instanceof VJavaAst.IfStatement i && i.branches().size() >= branches
                && (!withElse || i.branches().get(i.branches().size() - 1).conditionExpr() == null));
    }

    private static TutorialExerciseChecker.AstPredicate callsReturningLabel() {
        return script -> statements(script).stream().anyMatch(s -> s instanceof VJavaAst.CallStatement call
                && script.labels().stream().anyMatch(l -> l.name().equals(call.targetLabel())
                        && l.statements().stream().anyMatch(VJavaAst.ReturnStatement.class::isInstance)));
    }

    private static TutorialExerciseChecker.AstPredicate usesTransition() {
        return any(s -> s instanceof VJavaAst.WithStatement
                || (s instanceof VJavaAst.SceneStatement scene && scene.transitionExpr() != null
                        && !scene.transitionExpr().isBlank()));
    }
}

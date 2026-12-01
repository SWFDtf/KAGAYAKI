package de.swfdtf.parser;

import de.swfdtf.core.AdaptiveTriggerProfile;
import de.swfdtf.core.InputActionLayer;
import de.swfdtf.core.InputActionSet;
import de.swfdtf.parser.VJavaInputAst.ActionBindingDecl;
import de.swfdtf.parser.VJavaInputAst.ActionValueType;
import de.swfdtf.parser.VJavaInputAst.ComboDecl;
import de.swfdtf.parser.VJavaInputAst.InputDeclaration;
import de.swfdtf.parser.VJavaInputAst.InputSetDecl;
import de.swfdtf.parser.VJavaInputAst.TriggerProfileDecl;
import de.swfdtf.parser.VJavaLexer.Token;
import de.swfdtf.parser.VJavaLexer.TokenType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Parser und statischer Typ-/Konfliktprüfer für die {@code .vjava}-Input-DSL ({@code input_set},
 * {@code combo}, {@code trigger_profile}, {@code #2445}).
 *
 * <p>Erkennt insbesondere undefinierte Aktionsnamen, fehlende Eltern-Sets sowie zirkuläre
 * Action-Layer-Vererbung mit dem Diagnosecode {@value #CODE_UNDEFINED_OR_CYCLE}.</p>
 */
public final class VJavaInputDslParser {

    /** Top-Level-Schlüsselwörter der Input-DSL. */
    public static final Set<String> TOP_LEVEL_KEYWORDS = Set.of("input_set", "combo", "trigger_profile");
    /** Fehlercode für Typ- oder Wertebereichsfehler. */
    public static final String CODE_TYPE_OR_RANGE = "KGY-INP-101";
    /** Code für doppelte Deklarationsnamen. */
    public static final String CODE_DUPLICATE_DECL = "KGY-INP-102";
    /** Warnungscode bei Doppelbelegung desselben Steuerelements in einem Set. */
    public static final String CODE_CONTROL_CONFLICT = "KGY-INP-103";
    /** Fehlercode für undefinierte Aktionen, fehlende Eltern-Sets oder zirkuläre Action-Layer. */
    public static final String CODE_UNDEFINED_OR_CYCLE = "KGY-INP-104";

    private static final int DEFAULT_COMBO_WINDOW_MS = 250;

    /**
     * Schweregrad einer Input-DSL-Diagnose.
     */
    public enum DiagnosticSeverity {
        /** Kompilierung oder Validierung blockierender Fehler. */
        ERROR,
        /** Nicht-fataler Hinweis (z. B. Doppelbelegung einer Taste). */
        WARNING
    }

    /**
     * Strukturierte Diagnose der Input-DSL-Prüfung.
     *
     * @param severity   Schweregrad
     * @param code       stabiler Diagnosecode (z. B. {@value #CODE_UNDEFINED_OR_CYCLE})
     * @param message    verständliche Fehlermeldung
     * @param sourceFile Quelldatei
     * @param lineNumber 1-basierte Zeilennummer
     */
    public record Diagnostic(
            DiagnosticSeverity severity,
            String code,
            String message,
            String sourceFile,
            int lineNumber
    ) {
        /** Normalisiert optionale Zeichenketten. */
        public Diagnostic {
            Objects.requireNonNull(severity, "severity");
            code = code != null ? code : CODE_TYPE_OR_RANGE;
            message = message != null ? message : "";
            sourceFile = sourceFile != null ? sourceFile : "";
        }
    }

    /**
     * Kompiliertes Ergebnis aus geparsten und validierten Input-DSL-Deklarationen.
     *
     * @param sets            kompilierte Wurzel-{@link InputActionSet}s nach Namen
     * @param layers          kompilierte abgeleitete {@link InputActionLayer} nach Namen
     * @param triggerProfiles kompilierte {@link AdaptiveTriggerProfile}s nach Namen
     * @param combos          kompilierte Combo-Definitionen
     * @param diagnostics     alle statischen Diagnosen (Fehler und Warnungen)
     */
    public record CompiledInputConfig(
            Map<String, InputActionSet> sets,
            Map<String, InputActionLayer> layers,
            Map<String, AdaptiveTriggerProfile> triggerProfiles,
            List<ComboDecl> combos,
            List<Diagnostic> diagnostics
    ) {
        /** Kopiert Sammlungen unveränderlich. */
        public CompiledInputConfig {
            sets = Collections.unmodifiableMap(new LinkedHashMap<>(sets));
            layers = Collections.unmodifiableMap(new LinkedHashMap<>(layers));
            triggerProfiles = Collections.unmodifiableMap(new LinkedHashMap<>(triggerProfiles));
            combos = List.copyOf(combos);
            diagnostics = List.copyOf(diagnostics);
        }

        /**
         * Prüft, ob mindestens ein {@link DiagnosticSeverity#ERROR} vorliegt.
         *
         * @return {@code true} bei Fehlern
         */
        public boolean hasErrors() {
            return diagnostics.stream().anyMatch(d -> d.severity() == DiagnosticSeverity.ERROR);
        }
    }

    private static final class LineNode {
        final Token token;
        final List<String> words;
        final List<LineNode> children = new ArrayList<>();

        LineNode(Token token, List<String> words) {
            this.token = token;
            this.words = words;
        }
    }

    private VJavaInputDslParser() {
    }

    /**
     * Prüft, ob ein Top-Level-Schlüsselwort eine Input-DSL-Deklaration einleitet.
     *
     * @param keyword erstes Wort einer Zeile
     * @return {@code true} für {@code input_set}, {@code combo}, {@code trigger_profile}
     */
    public static boolean isTopLevelKeyword(String keyword) {
        return keyword != null && TOP_LEVEL_KEYWORDS.contains(keyword);
    }

    /**
     * Parst ausschließlich Input-DSL-Deklarationen aus einem Quelltext.
     *
     * @param sourceFile logischer Dateiname
     * @param source     Quelltext
     * @return Liste geparster Deklarationen
     * @throws VJavaParseException bei Syntaxfehlern
     */
    public static List<InputDeclaration> parse(String sourceFile, String source) {
        Objects.requireNonNull(source, "source must not be null");
        List<Token> tokens = VJavaLexer.tokenize(source, sourceFile);
        List<InputDeclaration> out = new ArrayList<>();
        int i = 0;
        while (i < tokens.size()) {
            Token t = tokens.get(i);
            if (t.type() == TokenType.EOF) {
                break;
            }
            if (t.type() != TokenType.LINE) {
                throw new VJavaParseException(t.sourceFile(), t.lineNumber(), "Unexpected token " + t.type());
            }
            int end = blockEnd(tokens, i);
            out.add(parseDeclaration(tokens.subList(i, end)));
            i = end;
        }
        return List.copyOf(out);
    }

    /**
     * Ermittelt das Blockende hinter einem bei {@code start} beginnenden Top-Level-Block.
     *
     * @param tokens Tokenliste
     * @param start  Startindex (Kopfzeile)
     * @return exklusiver Endindex hinter dem Block
     */
    public static int blockEnd(List<Token> tokens, int start) {
        return VJavaAudioDslParser.blockEnd(tokens, start);
    }

    /**
     * Parst eine einzelne Input-DSL-Deklaration samt Block-Tokens.
     *
     * @param tokens Kopfzeile und optionaler {@code INDENT}..{@code DEDENT}-Block
     * @return geparste Deklaration
     */
    public static InputDeclaration parseDeclaration(List<Token> tokens) {
        int[] cursor = {0};
        LineNode root = buildTree(tokens, cursor);
        if (root.words.isEmpty()) {
            throw error(root, "Empty input DSL declaration");
        }
        String kw = root.words.get(0);
        return switch (kw) {
            case "input_set" -> parseInputSet(root);
            case "combo" -> parseCombo(root);
            case "trigger_profile" -> parseTriggerProfile(root);
            default -> throw error(root, "Unknown input DSL declaration '" + kw + "'");
        };
    }

    /**
     * Validiert statische Typen, Wertebereiche, Konflikte, undefinierte Aktionsnamen und
     * zirkuläre Action-Layer-Referenzen über eine Liste von Deklarationen.
     *
     * @param declarations alle Deklarationen (z. B. eines Projekts)
     * @return Liste aller Diagnosen
     */
    public static List<Diagnostic> validate(List<InputDeclaration> declarations) {
        Objects.requireNonNull(declarations, "declarations");
        List<Diagnostic> diagnostics = new ArrayList<>();

        Map<String, InputSetDecl> setsByName = new LinkedHashMap<>();
        Map<String, ComboDecl> combosByName = new LinkedHashMap<>();
        Map<String, TriggerProfileDecl> profilesByName = new LinkedHashMap<>();
        Set<String> definedActions = new LinkedHashSet<>();

        for (InputDeclaration decl : declarations) {
            if (decl instanceof InputSetDecl setDecl) {
                if (setsByName.containsKey(setDecl.name())) {
                    diagnostics.add(new Diagnostic(
                            DiagnosticSeverity.ERROR,
                            CODE_DUPLICATE_DECL,
                            "Duplicate input_set '" + setDecl.name() + "'",
                            setDecl.sourceFile(),
                            setDecl.lineNumber()
                    ));
                } else {
                    setsByName.put(setDecl.name(), setDecl);
                }
                validateInputSet(setDecl, diagnostics);
                for (ActionBindingDecl action : setDecl.actions()) {
                    definedActions.add(action.actionName());
                }
            } else if (decl instanceof ComboDecl combo) {
                if (combosByName.containsKey(combo.name())) {
                    diagnostics.add(new Diagnostic(
                            DiagnosticSeverity.ERROR,
                            CODE_DUPLICATE_DECL,
                            "Duplicate combo '" + combo.name() + "'",
                            combo.sourceFile(),
                            combo.lineNumber()
                    ));
                } else {
                    combosByName.put(combo.name(), combo);
                }
                if (combo.resultAction() != null && !combo.resultAction().isBlank()) {
                    definedActions.add(combo.resultAction());
                }
            } else if (decl instanceof TriggerProfileDecl profile) {
                if (profilesByName.containsKey(profile.name())) {
                    diagnostics.add(new Diagnostic(
                            DiagnosticSeverity.ERROR,
                            CODE_DUPLICATE_DECL,
                            "Duplicate trigger_profile '" + profile.name() + "'",
                            profile.sourceFile(),
                            profile.lineNumber()
                    ));
                } else {
                    profilesByName.put(profile.name(), profile);
                }
            }
        }

        // Eltern-Verweise und Zyklenerkennung (KGY-INP-104)
        for (InputSetDecl setDecl : setsByName.values()) {
            String parent = setDecl.parentSetName();
            if (parent != null && !setsByName.containsKey(parent)) {
                diagnostics.add(new Diagnostic(
                        DiagnosticSeverity.ERROR,
                        CODE_UNDEFINED_OR_CYCLE,
                        "Action layer '" + setDecl.name() + "' references undefined parent input_set '"
                                + parent + "'",
                        setDecl.sourceFile(),
                        setDecl.lineNumber()
                ));
            }
        }
        detectCircularActionLayers(setsByName, diagnostics);

        // Combo-Sequenzen und Bereichsprüfung
        for (InputDeclaration decl : declarations) {
            if (decl instanceof ComboDecl combo) {
                if (combo.windowMs() <= 0) {
                    diagnostics.add(new Diagnostic(
                            DiagnosticSeverity.ERROR,
                            CODE_TYPE_OR_RANGE,
                            "Combo '" + combo.name() + "' requires positive window_ms, got " + combo.windowMs(),
                            combo.sourceFile(),
                            combo.lineNumber()
                    ));
                }
                if (combo.sequence().size() < 2) {
                    diagnostics.add(new Diagnostic(
                            DiagnosticSeverity.ERROR,
                            CODE_TYPE_OR_RANGE,
                            "Combo '" + combo.name() + "' requires at least 2 actions in sequence",
                            combo.sourceFile(),
                            combo.lineNumber()
                    ));
                }
                for (String stepAction : combo.sequence()) {
                    if (!definedActions.contains(stepAction)) {
                        diagnostics.add(new Diagnostic(
                                DiagnosticSeverity.ERROR,
                                CODE_UNDEFINED_OR_CYCLE,
                                "Combo '" + combo.name() + "' references undefined action '" + stepAction + "'",
                                combo.sourceFile(),
                                combo.lineNumber()
                        ));
                    }
                }
            } else if (decl instanceof TriggerProfileDecl profile) {
                validateTriggerProfile(profile, definedActions, diagnostics);
            }
        }

        return List.copyOf(diagnostics);
    }

    /**
     * Validiert und kompiliert einen Quelltext direkt in {@link InputActionSet}, {@link InputActionLayer}
     * und {@link AdaptiveTriggerProfile}.
     *
     * @param sourceFile logischer Dateiname
     * @param source     Quelltext
     * @return kompiliertes Konfigurationsobjekt inklusive Diagnosen
     */
    public static CompiledInputConfig compile(String sourceFile, String source) {
        return compile(parse(sourceFile, source));
    }

    /**
     * Validiert und kompiliert bereits geparste Input-Deklarationen in Laufzeit-Objekte.
     *
     * @param declarations Deklarationsliste
     * @return kompiliertes Konfigurationsobjekt inklusive Diagnosen
     */
    public static CompiledInputConfig compile(List<InputDeclaration> declarations) {
        List<Diagnostic> diagnostics = validate(declarations);
        Map<String, InputSetDecl> setDecls = new LinkedHashMap<>();
        for (InputDeclaration decl : declarations) {
            if (decl instanceof InputSetDecl s && !setDecls.containsKey(s.name())) {
                setDecls.put(s.name(), s);
            }
        }

        Map<String, InputActionSet> sets = new LinkedHashMap<>();
        Map<String, InputActionLayer> layers = new LinkedHashMap<>();
        Map<String, AdaptiveTriggerProfile> profiles = new LinkedHashMap<>();
        List<ComboDecl> combos = new ArrayList<>();

        for (InputDeclaration decl : declarations) {
            if (decl instanceof InputSetDecl setDecl) {
                if (setDecl.actions().isEmpty()) {
                    continue;
                }
                if (setDecl.parentSetName() == null) {
                    InputActionSet.Builder builder = InputActionSet.builder(setDecl.name())
                            .priority(setDecl.priority())
                            .consumesInput(setDecl.consumesInput())
                            .blocking(setDecl.blocking());
                    for (ActionBindingDecl action : setDecl.actions()) {
                        builder.bind(action.actionName(), action.controls().toArray(String[]::new));
                    }
                    sets.putIfAbsent(setDecl.name(), builder.build());
                } else {
                    String rootSet = resolveRootParent(setDecl, setDecls);
                    if (rootSet != null) {
                        InputActionLayer.Builder builder = InputActionLayer.builder(setDecl.name(), rootSet)
                                .priority(setDecl.priority())
                                .consumesInput(setDecl.consumesInput());
                        for (ActionBindingDecl action : setDecl.actions()) {
                            builder.bind(action.actionName(), action.controls().toArray(String[]::new));
                        }
                        layers.putIfAbsent(setDecl.name(), builder.build());
                    }
                }
            } else if (decl instanceof ComboDecl combo) {
                combos.add(combo);
            } else if (decl instanceof TriggerProfileDecl profile) {
                buildAdaptiveTriggerProfile(profile).ifPresent(p -> profiles.putIfAbsent(profile.name(), p));
            }
        }
        return new CompiledInputConfig(sets, layers, profiles, combos, diagnostics);
    }

    private static String resolveRootParent(InputSetDecl decl, Map<String, InputSetDecl> setDecls) {
        Set<String> seen = new HashSet<>();
        String current = decl.name();
        InputSetDecl node = decl;
        while (node.parentSetName() != null) {
            if (!seen.add(current)) {
                return null; // Zyklus
            }
            current = node.parentSetName();
            node = setDecls.get(current);
            if (node == null) {
                return null;
            }
        }
        return node.name();
    }

    private static void detectCircularActionLayers(
            Map<String, InputSetDecl> setsByName,
            List<Diagnostic> diagnostics
    ) {
        // 0 = unbesucht, 1 = aktiv im Pfad, 2 = abgeschlossen
        Map<String, Integer> state = new HashMap<>();
        Set<String> reportedCycles = new HashSet<>();
        for (InputSetDecl start : setsByName.values()) {
            if (state.getOrDefault(start.name(), 0) != 0) {
                continue;
            }
            List<String> path = new ArrayList<>();
            Map<String, Integer> pathIndex = new HashMap<>();
            InputSetDecl cur = start;
            while (cur != null) {
                int st = state.getOrDefault(cur.name(), 0);
                if (st == 2) {
                    break;
                }
                if (st == 1) {
                    int cycleStart = pathIndex.get(cur.name());
                    List<String> cycleNodes = new ArrayList<>(path.subList(cycleStart, path.size()));
                    cycleNodes.add(cur.name());
                    String cycleKey = String.join("->", cycleNodes);
                    if (reportedCycles.add(cycleKey)) {
                        InputSetDecl offender = setsByName.get(path.get(cycleStart));
                        diagnostics.add(new Diagnostic(
                                DiagnosticSeverity.ERROR,
                                CODE_UNDEFINED_OR_CYCLE,
                                "Circular action layer inheritance detected: " + String.join(" -> ", cycleNodes),
                                offender.sourceFile(),
                                offender.lineNumber()
                        ));
                    }
                    break;
                }
                state.put(cur.name(), 1);
                pathIndex.put(cur.name(), path.size());
                path.add(cur.name());
                String parent = cur.parentSetName();
                cur = parent != null ? setsByName.get(parent) : null;
            }
            for (String nodeName : path) {
                state.put(nodeName, 2);
            }
        }
    }

    private static void validateInputSet(InputSetDecl setDecl, List<Diagnostic> diagnostics) {
        Set<String> seenActions = new HashSet<>();
        Map<String, String> controlToAction = new LinkedHashMap<>();
        for (ActionBindingDecl action : setDecl.actions()) {
            if (!seenActions.add(action.actionName())) {
                diagnostics.add(new Diagnostic(
                        DiagnosticSeverity.ERROR,
                        CODE_DUPLICATE_DECL,
                        "Duplicate action '" + action.actionName() + "' in input_set '" + setDecl.name() + "'",
                        setDecl.sourceFile(),
                        action.lineNumber()
                ));
            }
            if (action.controls().isEmpty()) {
                diagnostics.add(new Diagnostic(
                        DiagnosticSeverity.ERROR,
                        CODE_TYPE_OR_RANGE,
                        "Action '" + action.actionName() + "' has no bound controls",
                        setDecl.sourceFile(),
                        action.lineNumber()
                ));
                continue;
            }
            for (String control : action.controls()) {
                if (!isValidControlId(control)) {
                    diagnostics.add(new Diagnostic(
                            DiagnosticSeverity.ERROR,
                            CODE_TYPE_OR_RANGE,
                            "Invalid control ID '" + control + "' for action '" + action.actionName() + "'",
                            setDecl.sourceFile(),
                            action.lineNumber()
                    ));
                    continue;
                }
                boolean isFullAnalogAxis = control.startsWith("axis:");
                if (action.valueType() == ActionValueType.ANALOG && !isFullAnalogAxis) {
                    diagnostics.add(new Diagnostic(
                            DiagnosticSeverity.ERROR,
                            CODE_TYPE_OR_RANGE,
                            "Analog action '" + action.actionName()
                                    + "' cannot bind digital control '" + control + "'",
                            setDecl.sourceFile(),
                            action.lineNumber()
                    ));
                } else if (action.valueType() == ActionValueType.DIGITAL && isFullAnalogAxis) {
                    diagnostics.add(new Diagnostic(
                            DiagnosticSeverity.ERROR,
                            CODE_TYPE_OR_RANGE,
                            "Digital action '" + action.actionName()
                                    + "' cannot bind continuous axis '" + control + "' (use axis+:/axis-: or analog)",
                            setDecl.sourceFile(),
                            action.lineNumber()
                    ));
                }

                String existingAction = controlToAction.putIfAbsent(control, action.actionName());
                if (existingAction != null && !existingAction.equals(action.actionName())) {
                    diagnostics.add(new Diagnostic(
                            DiagnosticSeverity.WARNING,
                            CODE_CONTROL_CONFLICT,
                            "Control '" + control + "' in input_set '" + setDecl.name()
                                    + "' is bound to both '" + existingAction + "' and '" + action.actionName() + "'",
                            setDecl.sourceFile(),
                            action.lineNumber()
                    ));
                }
            }
        }
    }

    private static boolean isValidControlId(String control) {
        int colon = control.indexOf(':');
        if (colon <= 0 || colon == control.length() - 1) {
            return false;
        }
        String prefix = control.substring(0, colon);
        if (!Set.of("key", "mouse", "pad", "axis", "axis+", "axis-").contains(prefix)) {
            return false;
        }
        try {
            return Integer.parseInt(control.substring(colon + 1)) >= 0;
        } catch (NumberFormatException ex) {
            return false;
        }
    }

    private static void validateTriggerProfile(
            TriggerProfileDecl profile,
            Set<String> definedActions,
            List<Diagnostic> diagnostics
    ) {
        if (profile.boundAction() != null && !profile.boundAction().isBlank()
                && !definedActions.contains(profile.boundAction())) {
            diagnostics.add(new Diagnostic(
                    DiagnosticSeverity.ERROR,
                    CODE_UNDEFINED_OR_CYCLE,
                    "Trigger profile '" + profile.name() + "' references undefined action '"
                            + profile.boundAction() + "'",
                    profile.sourceFile(),
                    profile.lineNumber()
            ));
        }
        String trig = profile.trigger().toUpperCase(Locale.ROOT);
        if (!trig.equals("L2") && !trig.equals("R2")) {
            diagnostics.add(new Diagnostic(
                    DiagnosticSeverity.ERROR,
                    CODE_TYPE_OR_RANGE,
                    "Trigger profile '" + profile.name() + "' has invalid trigger '" + profile.trigger() + "'",
                    profile.sourceFile(),
                    profile.lineNumber()
            ));
        }
        if (buildAdaptiveTriggerProfile(profile).isEmpty()) {
            diagnostics.add(new Diagnostic(
                    DiagnosticSeverity.ERROR,
                    CODE_TYPE_OR_RANGE,
                    "Trigger profile '" + profile.name() + "' has invalid mode or out-of-range parameters",
                    profile.sourceFile(),
                    profile.lineNumber()
            ));
        }
    }

    private static java.util.Optional<AdaptiveTriggerProfile> buildAdaptiveTriggerProfile(TriggerProfileDecl p) {
        try {
            return switch (p.mode().toLowerCase(Locale.ROOT)) {
                case "off" -> java.util.Optional.of(AdaptiveTriggerProfile.off());
                case "feedback" -> java.util.Optional.of(AdaptiveTriggerProfile.feedback(p.startZone(), p.force()));
                case "weapon" -> java.util.Optional.of(
                        AdaptiveTriggerProfile.weapon(p.startZone(), p.endZone(), p.force()));
                case "vibration" -> java.util.Optional.of(
                        AdaptiveTriggerProfile.vibration(p.startZone(), p.amplitude(), p.frequency()));
                case "slope_feedback" -> java.util.Optional.of(AdaptiveTriggerProfile.slopeFeedback(
                        p.startZone(), p.endZone(), p.force(), p.endForce()));
                default -> java.util.Optional.empty();
            };
        } catch (IllegalArgumentException ex) {
            return java.util.Optional.empty();
        }
    }

    private static InputSetDecl parseInputSet(LineNode root) {
        List<String> w = stripTrailingColon(root.words);
        if (w.size() < 2) {
            throw error(root, "Expected input_set <Name> [extends <Parent>]:");
        }
        String name = w.get(1);
        String parent = null;
        if (w.size() == 4 && ("extends".equals(w.get(2)) || "parent".equals(w.get(2)))) {
            parent = w.get(3);
        } else if (w.size() != 2) {
            throw error(root, "Invalid input_set header: " + root.token.text());
        }

        int priority = 0;
        boolean consumes = true;
        boolean blocking = false;
        List<ActionBindingDecl> actions = new ArrayList<>();

        for (LineNode child : root.children) {
            List<String> cw = stripTrailingColon(child.words);
            if (cw.isEmpty()) {
                continue;
            }
            String key = cw.get(0);
            switch (key) {
                case "parent", "extends" -> {
                    requireMinArgs(child, cw, 2);
                    parent = cw.get(1);
                }
                case "priority" -> {
                    requireMinArgs(child, cw, 2);
                    priority = parseInt(child, cw.get(1), "priority");
                }
                case "consumes", "consumes_input" -> {
                    requireMinArgs(child, cw, 2);
                    consumes = parseBoolean(child, cw.get(1), key);
                }
                case "blocking" -> {
                    requireMinArgs(child, cw, 2);
                    blocking = parseBoolean(child, cw.get(1), "blocking");
                }
                case "action", "analog", "digital" -> actions.add(parseActionBinding(child, cw, key));
                default -> throw error(child, "Unknown input_set property '" + key + "'");
            }
        }

        return new InputSetDecl(
                name, parent, priority, consumes, blocking, actions,
                root.token.sourceFile(), root.token.lineNumber());
    }

    private static ActionBindingDecl parseActionBinding(LineNode line, List<String> cw, String kw) {
        if (cw.size() < 3) {
            throw error(line, "Expected action <name> = <control...>");
        }
        ActionValueType type = "analog".equals(kw) ? ActionValueType.ANALOG : ActionValueType.DIGITAL;
        String actionName = cw.get(1);
        int idx = 2;
        if (idx < cw.size() && ":".equals(cw.get(idx))) {
            idx++;
            if (idx >= cw.size()) {
                throw error(line, "Expected action type after ':'");
            }
            String typeName = cw.get(idx++).toLowerCase(Locale.ROOT);
            type = switch (typeName) {
                case "analog" -> ActionValueType.ANALOG;
                case "digital" -> ActionValueType.DIGITAL;
                default -> throw error(line, "Unknown action value type '" + typeName + "'");
            };
        }
        if (idx < cw.size() && "=".equals(cw.get(idx))) {
            idx++;
        }
        if (idx >= cw.size()) {
            throw error(line, "Action '" + actionName + "' requires at least one control binding");
        }
        List<String> controls = new ArrayList<>(cw.subList(idx, cw.size()));
        return new ActionBindingDecl(actionName, controls, type, line.token.lineNumber());
    }

    private static ComboDecl parseCombo(LineNode root) {
        List<String> w = stripTrailingColon(root.words);
        if (w.size() != 2) {
            throw error(root, "Expected combo <Name>:");
        }
        String name = w.get(1);
        List<String> sequence = new ArrayList<>();
        int windowMs = DEFAULT_COMBO_WINDOW_MS;
        String resultAction = name;

        for (LineNode child : root.children) {
            List<String> cw = stripTrailingColon(child.words);
            if (cw.isEmpty()) {
                continue;
            }
            String key = cw.get(0);
            switch (key) {
                case "sequence", "steps" -> {
                    int idx = 1;
                    if (idx < cw.size() && "=".equals(cw.get(idx))) {
                        idx++;
                    }
                    sequence.addAll(cw.subList(idx, cw.size()));
                }
                case "window_ms", "window" -> {
                    int valIdx = (cw.size() >= 3 && "=".equals(cw.get(1))) ? 2 : 1;
                    requireMinArgs(child, cw, valIdx + 1);
                    windowMs = parseInt(child, cw.get(valIdx), key);
                }
                case "triggers", "result" -> {
                    int valIdx = (cw.size() >= 3 && "=".equals(cw.get(1))) ? 2 : 1;
                    requireMinArgs(child, cw, valIdx + 1);
                    resultAction = cw.get(valIdx);
                }
                default -> throw error(child, "Unknown combo property '" + key + "'");
            }
        }
        return new ComboDecl(name, sequence, windowMs, resultAction,
                root.token.sourceFile(), root.token.lineNumber());
    }

    private static TriggerProfileDecl parseTriggerProfile(LineNode root) {
        List<String> w = stripTrailingColon(root.words);
        if (w.size() != 2) {
            throw error(root, "Expected trigger_profile <Name>:");
        }
        String name = w.get(1);
        String trigger = "R2";
        String mode = "off";
        int startZone = 0;
        int endZone = 8;
        int force = 4;
        int endForce = 6;
        int amplitude = 4;
        int frequency = 30;
        String boundAction = null;

        for (LineNode child : root.children) {
            List<String> cw = stripTrailingColon(child.words);
            if (cw.isEmpty()) {
                continue;
            }
            String key = cw.get(0);
            int valIdx = (cw.size() >= 3 && "=".equals(cw.get(1))) ? 2 : 1;
            requireMinArgs(child, cw, valIdx + 1);
            String val = cw.get(valIdx);
            switch (key) {
                case "trigger" -> trigger = val;
                case "mode" -> mode = val;
                case "start_zone" -> startZone = parseInt(child, val, key);
                case "end_zone" -> endZone = parseInt(child, val, key);
                case "force" -> force = parseInt(child, val, key);
                case "end_force" -> endForce = parseInt(child, val, key);
                case "amplitude" -> amplitude = parseInt(child, val, key);
                case "frequency" -> frequency = parseInt(child, val, key);
                case "action" -> boundAction = val;
                default -> throw error(child, "Unknown trigger_profile property '" + key + "'");
            }
        }
        return new TriggerProfileDecl(name, trigger, mode, startZone, endZone, force, endForce,
                amplitude, frequency, boundAction, root.token.sourceFile(), root.token.lineNumber());
    }

    private static LineNode buildTree(List<Token> tokens, int[] cursor) {
        Token t = tokens.get(cursor[0]++);
        if (t.type() != TokenType.LINE) {
            throw new VJavaParseException(t.sourceFile(), t.lineNumber(), "Expected input DSL line, got " + t.type());
        }
        List<String> words = tokenizeLine(t);
        LineNode line = new LineNode(t, words);
        if (cursor[0] < tokens.size() && tokens.get(cursor[0]).type() == TokenType.INDENT) {
            cursor[0]++;
            while (cursor[0] < tokens.size() && tokens.get(cursor[0]).type() != TokenType.DEDENT) {
                Token next = tokens.get(cursor[0]);
                if (next.type() == TokenType.JAVA_BLOCK) {
                    throw new VJavaParseException(next.sourceFile(), next.lineNumber(),
                            "Native Java blocks are not allowed inside input DSL declarations");
                }
                if (next.type() == TokenType.EOF) {
                    throw new VJavaParseException(next.sourceFile(), next.lineNumber(),
                            "Unterminated input DSL block");
                }
                line.children.add(buildTree(tokens, cursor));
            }
            if (cursor[0] >= tokens.size() || tokens.get(cursor[0]).type() != TokenType.DEDENT) {
                throw new VJavaParseException(t.sourceFile(), t.lineNumber(), "Missing DEDENT in input DSL block");
            }
            cursor[0]++;
        }
        return line;
    }

    private static List<String> tokenizeLine(Token token) {
        String text = token.text();
        List<String> words = new ArrayList<>();
        int n = text.length();
        int i = 0;
        while (i < n) {
            char c = text.charAt(i);
            if (Character.isWhitespace(c) || c == ',') {
                i++;
                continue;
            }
            if (c == '"') {
                int start = i++;
                StringBuilder sb = new StringBuilder();
                boolean closed = false;
                while (i < n) {
                    char d = text.charAt(i++);
                    if (d == '\\' && i < n) {
                        sb.append(text.charAt(i++));
                        continue;
                    }
                    if (d == '"') {
                        closed = true;
                        break;
                    }
                    sb.append(d);
                }
                if (!closed) {
                    throw new VJavaParseException(token.sourceFile(), token.lineNumber(),
                            "Unterminated string literal at column " + (start + 1));
                }
                words.add(sb.toString());
                continue;
            }
            if (c == '=' || (c == ':' && (i == n - 1 || Character.isWhitespace(text.charAt(i + 1))))) {
                words.add(String.valueOf(c));
                i++;
                continue;
            }
            int start = i;
            while (i < n) {
                char d = text.charAt(i);
                if (Character.isWhitespace(d) || d == ',' || d == '=' || d == '"'
                        || (d == ':' && i == n - 1)) {
                    break;
                }
                i++;
            }
            words.add(text.substring(start, i));
        }
        return words;
    }

    private static List<String> stripTrailingColon(List<String> words) {
        if (!words.isEmpty() && ":".equals(words.get(words.size() - 1))) {
            return words.subList(0, words.size() - 1);
        }
        return words;
    }

    private static void requireMinArgs(LineNode line, List<String> words, int minSize) {
        if (words.size() < minSize) {
            throw error(line, "Missing argument for '" + (words.isEmpty() ? "" : words.get(0)) + "'");
        }
    }

    private static int parseInt(LineNode line, String raw, String field) {
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException ex) {
            throw error(line, "Invalid integer for '" + field + "': " + raw);
        }
    }

    private static boolean parseBoolean(LineNode line, String raw, String field) {
        if ("true".equalsIgnoreCase(raw)) {
            return true;
        }
        if ("false".equalsIgnoreCase(raw)) {
            return false;
        }
        throw error(line, "Invalid boolean for '" + field + "': " + raw);
    }

    private static VJavaParseException error(LineNode line, String message) {
        return new VJavaParseException(line.token.sourceFile(), line.token.lineNumber(), message);
    }
}

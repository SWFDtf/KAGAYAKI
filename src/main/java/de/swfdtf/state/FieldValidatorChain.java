package de.swfdtf.state;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletionStage;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/**
 * Validierungsregeln eines Formularfelds ({@code #1858}). Synchrone Regeln laufen in Reihenfolge, die erste Meldung
 * gewinnt; asynchrone Regeln starten erst, wenn alle synchronen bestanden sind. Solange eine aussteht, ist kein
 * Submit möglich. Ergebnisse veralteter Eingaben werden verworfen.
 */
public final class FieldValidatorChain {

    private final List<Function<String, String>> rules = new ArrayList<>();
    private final List<Function<String, CompletionStage<String>>> asyncRules = new ArrayList<>();
    private String value;
    private String error;
    private int pending;
    private long generation;

    /** Erzeugt eine Kette ohne Regeln. */
    public FieldValidatorChain() {
    }

    /**
     * Fügt eine synchrone Regel an.
     *
     * @param rule liefert die Fehlermeldung oder {@code null}
     * @return {@code this}
     */
    public synchronized FieldValidatorChain rule(Function<String, String> rule) {
        rules.add(Objects.requireNonNull(rule, "rule"));
        value = null;
        return this;
    }

    /**
     * Fügt eine asynchrone Regel an (z. B. eine Server- oder Dateiprüfung).
     *
     * @param rule liefert die spätere Fehlermeldung oder {@code null}
     * @return {@code this}
     */
    public synchronized FieldValidatorChain asyncRule(Function<String, CompletionStage<String>> rule) {
        asyncRules.add(Objects.requireNonNull(rule, "rule"));
        value = null;
        return this;
    }

    /**
     * Pflichtfeld.
     *
     * @param message Meldung
     * @return {@code this}
     */
    public FieldValidatorChain required(String message) {
        return rule(v -> v.isBlank() ? message : null);
    }

    /**
     * Regex über die gesamte Eingabe; leere Eingaben prüft nur {@link #required}.
     *
     * @param regex   Ausdruck
     * @param message Meldung
     * @return {@code this}
     */
    public FieldValidatorChain matches(String regex, String message) {
        Pattern pattern = Pattern.compile(regex);
        return rule(v -> v.isEmpty() || pattern.matcher(v).matches() ? null : message);
    }

    /**
     * Zahlenbereich einschließlich der Grenzen; leere Eingaben prüft nur {@link #required}.
     *
     * @param min     Untergrenze
     * @param max     Obergrenze
     * @param message Meldung
     * @return {@code this}
     */
    public FieldValidatorChain range(double min, double max, String message) {
        return rule(v -> {
            if (v.isEmpty()) {
                return null;
            }
            try {
                double number = Double.parseDouble(v.trim());
                return number >= min && number <= max ? null : message;
            } catch (NumberFormatException ex) {
                return message;
            }
        });
    }

    /**
     * Eindeutigkeit.
     *
     * @param taken   liefert {@code true}, wenn der Wert bereits vergeben ist
     * @param message Meldung
     * @return {@code this}
     */
    public FieldValidatorChain unique(Predicate<String> taken, String message) {
        return rule(v -> taken.test(v) ? message : null);
    }

    /**
     * Prüft eine neue Eingabe.
     *
     * @param input Eingabe
     */
    public synchronized void validate(String input) {
        value = input != null ? input : "";
        long current = ++generation;
        pending = 0;
        error = null;
        for (Function<String, String> rule : rules) {
            error = rule.apply(value);
            if (error != null) {
                return;
            }
        }
        pending = asyncRules.size();
        for (Function<String, CompletionStage<String>> rule : asyncRules) {
            rule.apply(value).whenComplete((message, failure) ->
                    complete(current, failure != null ? "Prüfung fehlgeschlagen" : message));
        }
    }

    private synchronized void complete(long ofGeneration, String message) {
        if (ofGeneration != generation) {
            return;
        }
        pending--;
        if (error == null) {
            error = message;
        }
    }

    /**
     * Zuletzt geprüfte Eingabe.
     *
     * @return Eingabe oder {@code null} vor der ersten Prüfung bzw. nach neuen Regeln
     */
    public synchronized String value() {
        return value;
    }

    /**
     * Fehlermeldung der zuletzt geprüften Eingabe.
     *
     * @return Meldung oder {@code null}
     */
    public synchronized String errorMessage() {
        return error;
    }

    /**
     * Ob die geprüfte Eingabe abgeschickt werden darf.
     *
     * @return {@code true} ohne Fehler und ohne ausstehende Prüfung
     */
    public synchronized boolean canSubmit() {
        return value != null && error == null && pending == 0;
    }
}

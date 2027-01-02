package de.swfdtf.tools;

/**
 * Befund einer Übersetzungsprüfung.
 *
 * @param code Diagnosecode
 * @param severity Schwere
 * @param message Beschreibung
 */
public record QaFinding(String code, VJavaLinter.Severity severity, String message) {
}

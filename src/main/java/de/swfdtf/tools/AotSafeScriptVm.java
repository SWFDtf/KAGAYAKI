package de.swfdtf.tools;

import java.util.List;
import java.util.Objects;

/**
 * AOT-sichere Skript-VM ({@code #5548}): führt vJava-Funktionen über den KIR-Interpreter aus, ohne zur Laufzeit
 * Klassen zu erzeugen oder zu laden. Der Pfad lautet Quelltext → {@link IrLowering} → {@link IrVerifier} →
 * {@link IrInterpreter}; {@link de.swfdtf.parser.VJavaBytecodeEmitter} wird nicht
 * benötigt. Damit laufen die Skripte dort,
 * wo keine Laufzeit-Klassengenerierung erlaubt ist (iOS, Konsolen, WebAssembly).
 *
 * <p>Die Klasse liegt im Paket {@code tools}, weil der KIR-Interpreter dort liegt; {@code core} darf laut
 * Architekturtest nicht von {@code tools} oder {@code parser} abhängen.</p>
 */
public final class AotSafeScriptVm {

    /** Standard-Instruktionslimit je Aufruf (Schutz vor Endlosschleifen). */
    public static final long DEFAULT_STEP_LIMIT = 5_000_000L;

    private final KagayakiIr.Module module;

    private AotSafeScriptVm(KagayakiIr.Module module) {
        this.module = module;
    }

    /**
     * Übersetzt einen vJava-Quelltext in KIR und prüft ihn.
     *
     * @param sourceFile Dateiname für Diagnosen und Anker, z. B. {@code "main.vjava"}
     * @param source     vJava-Quelltext mit einem Modul
     * @return betriebsbereite VM
     * @throws IrVerifier.IrVerificationException wenn die erzeugte KIR die Verifikation nicht besteht
     */
    public static AotSafeScriptVm fromSource(String sourceFile, String source) {
        KagayakiIr.Module module = IrLowering.lowerSource(
                Objects.requireNonNull(sourceFile, "sourceFile must not be null"),
                Objects.requireNonNull(source, "source must not be null"));
        List<IrVerifier.Diagnostic> problems = IrVerifier.verify(module);
        if (!problems.isEmpty()) {
            throw new IrVerifier.IrVerificationException(problems);
        }
        return new AotSafeScriptVm(module);
    }

    /**
     * Liefert das geprüfte KIR-Modul.
     *
     * @return KIR-Modul
     */
    public KagayakiIr.Module module() {
        return module;
    }

    /**
     * Ruft eine Funktion mit frischem Interpreterzustand auf.
     *
     * @param function Funktionsname
     * @param args     Argumente ({@code Long}, {@code Double}, {@code Boolean})
     * @return Ergebnis ({@code Long}, {@code Double}, {@code Boolean} oder {@code null} bei {@code void})
     * @throws IrInterpreter.IrExecutionException bei Laufzeitfehlern oder überschrittenem Limit
     */
    public Object call(String function, Object... args) {
        return new IrInterpreter(module).setStepLimit(DEFAULT_STEP_LIMIT).call(function, args);
    }
}

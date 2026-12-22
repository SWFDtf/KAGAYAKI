package de.swfdtf.tools;

import de.swfdtf.core.PortableBinaryReader;
import de.swfdtf.core.PortableBinaryWriter;

import java.util.List;
import java.util.Objects;

/**
 * Plattformneutrales Skript-Bytecodeformat {@code .vjbc} ({@code #5549}).
 *
 * <p>Ein {@code .vjbc} ist ein {@link PortableBinaryWriter}-Datensatz mit Schema-Tag {@value #SCHEMA_TAG} und
 * Schemaversion {@value #SCHEMA_VERSION}. Die Nutzlast enthält den Modulnamen, die Version der KIR-Textform und das
 * KIR-Modul in dieser Textform. Ganzzahlen sind Little-Endian mit fester Breite, der Datensatz trägt eine CRC-32-
 * Prüfsumme. Zum Laden genügen Parser und Interpreter; es wird kein Compiler und keine Klassendefinition benötigt.</p>
 *
 * <p>Die Klasse liegt im Paket {@code tools}, weil KIR und der Interpreter dort liegen. Nicht geprüft ist der Lauf
 * auf Android und im Web-Build; dafür fehlen Ziel-SDK, Emulator und Browser auf dieser Maschine.</p>
 */
public final class VjbcScriptImage {

    /** Schema-Tag des Datensatzes. */
    public static final String SCHEMA_TAG = "vjbc";

    /** Version des Nutzlast-Schemas. */
    public static final int SCHEMA_VERSION = 1;

    private VjbcScriptImage() {
    }

    /**
     * Übersetzt einen vJava-Quelltext in ein {@code .vjbc}-Abbild.
     *
     * @param sourceFile Dateiname für Diagnosen, z. B. {@code "main.vjava"}
     * @param source     vJava-Quelltext mit einem Modul
     * @return Bytes des Abbilds
     * @throws IrVerifier.IrVerificationException wenn die erzeugte KIR die Verifikation nicht besteht
     */
    public static byte[] compile(String sourceFile, String source) {
        KagayakiIr.Module module = IrLowering.lowerSource(
                Objects.requireNonNull(sourceFile, "sourceFile must not be null"),
                Objects.requireNonNull(source, "source must not be null"));
        List<IrVerifier.Diagnostic> problems = IrVerifier.verify(module);
        if (!problems.isEmpty()) {
            throw new IrVerifier.IrVerificationException(problems);
        }
        return new PortableBinaryWriter(SCHEMA_TAG, SCHEMA_VERSION)
                .writeString(module.name())
                .writeString(KagayakiIr.FORMAT_VERSION)
                .writeString(KagayakiIr.print(module))
                .toByteArray();
    }

    /**
     * Lädt ein {@code .vjbc}-Abbild und liefert das geprüfte KIR-Modul.
     *
     * @param image Bytes eines Abbilds
     * @return KIR-Modul
     * @throws IllegalArgumentException wenn Schema, Schemaversion oder KIR-Version nicht passen
     * @throws de.swfdtf.core.SaveCorruptionException bei Prüfsummenfehler oder beschädigtem Datensatz
     * @throws IrVerifier.IrVerificationException wenn das geladene Modul die Verifikation nicht besteht
     */
    public static KagayakiIr.Module load(byte[] image) {
        PortableBinaryReader reader = new PortableBinaryReader(Objects.requireNonNull(image, "image must not be null"));
        if (!SCHEMA_TAG.equals(reader.schemaTag()) || reader.schemaVersion() != SCHEMA_VERSION) {
            throw new IllegalArgumentException("Kein .vjbc in Schemaversion " + SCHEMA_VERSION + ": tag='"
                    + reader.schemaTag() + "' version=" + reader.schemaVersion());
        }
        String moduleName = reader.readString();
        String kirVersion = reader.readString();
        if (!KagayakiIr.FORMAT_VERSION.equals(kirVersion)) {
            throw new IllegalArgumentException("Nicht unterstützte KIR-Version: " + kirVersion);
        }
        KagayakiIr.Module module = KagayakiIr.parse(reader.readString());
        if (!module.name().equals(moduleName)) {
            throw new IllegalArgumentException("Modulname stimmt nicht: " + moduleName + " ≠ " + module.name());
        }
        List<IrVerifier.Diagnostic> problems = IrVerifier.verify(module);
        if (!problems.isEmpty()) {
            throw new IrVerifier.IrVerificationException(problems);
        }
        return module;
    }
}

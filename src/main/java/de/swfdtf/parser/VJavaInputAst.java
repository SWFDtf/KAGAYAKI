package de.swfdtf.parser;

import java.util.List;
import java.util.Objects;

/**
 * Unveränderliches AST-Modell für die deklarative Input-Action-, Combo- und Trigger-Profil-DSL
 * in {@code .vjava}-Skripten ({@code #2445}).
 */
public final class VJavaInputAst {

    private VJavaInputAst() {
    }

    /**
     * Statischer Werttyp einer deklarierten Input-Aktion.
     */
    public enum ActionValueType {
        /**
         * Binärer Tastendruck oder gerichtete Halbachse ({@code key:}, {@code pad:}, {@code mouse:},
         * {@code axis+:}).
         */
        DIGITAL,
        /** Kontinuierliche Achse ({@code axis:}). */
        ANALOG
    }

    /**
     * Gemeinsamer Vertrag aller Top-Level-Input-Deklarationen ({@code input_set}, {@code combo},
     * {@code trigger_profile}).
     */
    public sealed interface InputDeclaration permits InputSetDecl, ComboDecl, TriggerProfileDecl {

        /**
         * Deklarationsname.
         *
         * @return Name
         */
        String name();

        /**
         * Logische Quelldatei.
         *
         * @return Dateipfad
         */
        String sourceFile();

        /**
         * 1-basierte Startzeilennummer.
         *
         * @return Zeilennummer
         */
        int lineNumber();
    }

    /**
     * Einzelne Aktionsbindung innerhalb eines {@code input_set}-Blocks.
     *
     * @param actionName eindeutiger Aktionsname innerhalb des Sets
     * @param controls   gebundene Steuer-IDs (z. B. {@code key:32}, {@code pad:0}, {@code axis:0})
     * @param valueType  statischer Werttyp ({@link ActionValueType#DIGITAL} oder {@link ActionValueType#ANALOG})
     * @param lineNumber 1-basierte Zeilennummer der Aktion
     */
    public record ActionBindingDecl(
            String actionName,
            List<String> controls,
            ActionValueType valueType,
            int lineNumber
    ) {
        /** Validiert und kopiert die Steuer-IDs defensiv. */
        public ActionBindingDecl {
            Objects.requireNonNull(actionName, "actionName");
            Objects.requireNonNull(valueType, "valueType");
            controls = controls != null ? List.copyOf(controls) : List.of();
        }
    }

    /**
     * Deklarativer {@code input_set}-Block (Basis-Set oder abgeleiteter Layer über {@code parentSetName}).
     *
     * @param name          eindeutiger Name des Action-Sets bzw. -Layers
     * @param parentSetName optionaler Eltern-Set-Name ({@code null}, wenn Wurzel-Set)
     * @param priority      Auflösungspriorität
     * @param consumesInput ob ausgelöste Aktionen ihre Steuerelemente konsumieren
     * @param blocking      ob tiefere Sets blockiert werden
     * @param actions       deklarierte Aktionsbindungen
     * @param sourceFile    logische Quelldatei
     * @param lineNumber    1-basierte Zeilennummer
     */
    public record InputSetDecl(
            String name,
            String parentSetName,
            int priority,
            boolean consumesInput,
            boolean blocking,
            List<ActionBindingDecl> actions,
            String sourceFile,
            int lineNumber
    ) implements InputDeclaration {
        /** Validiert Felder und kopiert die Aktionsliste defensiv. */
        public InputSetDecl {
            Objects.requireNonNull(name, "name");
            actions = actions != null ? List.copyOf(actions) : List.of();
            sourceFile = sourceFile != null ? sourceFile : "";
        }
    }

    /**
     * Deklarativer {@code combo}-Block über aufeinanderfolgende Aktionsnamen.
     *
     * @param name         Name der Combo-Definition
     * @param sequence     geordnete Folge referenzierter Aktionsnamen
     * @param windowMs     Zeitfenster in Millisekunden ({@code > 0})
     * @param resultAction resultierender Aktionsname bei Abschluss der Combo
     * @param sourceFile   logische Quelldatei
     * @param lineNumber   1-basierte Zeilennummer
     */
    public record ComboDecl(
            String name,
            List<String> sequence,
            int windowMs,
            String resultAction,
            String sourceFile,
            int lineNumber
    ) implements InputDeclaration {
        /** Validiert Felder und kopiert die Aktionssequenz defensiv. */
        public ComboDecl {
            Objects.requireNonNull(name, "name");
            sequence = sequence != null ? List.copyOf(sequence) : List.of();
            resultAction = resultAction != null ? resultAction : name;
            sourceFile = sourceFile != null ? sourceFile : "";
        }
    }

    /**
     * Deklarativer {@code trigger_profile}-Block für DualSense Adaptive Trigger.
     *
     * @param name        Profilname
     * @param trigger     Ziel-Trigger ({@code L2} oder {@code R2})
     * @param mode        Effektmodus ({@code off}, {@code feedback}, {@code weapon}, {@code vibration},
     *                    {@code slope_feedback})
     * @param startZone   Startzone
     * @param endZone     Endzone
     * @param force       Kraft / Startkraft
     * @param endForce    Endkraft für {@code slope_feedback}
     * @param amplitude   Vibrationsamplitude
     * @param frequency   Vibrationsfrequenz in Hz
     * @param boundAction optional verknüpfter Aktionsname ({@code null}, falls nicht gebunden)
     * @param sourceFile  logische Quelldatei
     * @param lineNumber  1-basierte Zeilennummer
     */
    public record TriggerProfileDecl(
            String name,
            String trigger,
            String mode,
            int startZone,
            int endZone,
            int force,
            int endForce,
            int amplitude,
            int frequency,
            String boundAction,
            String sourceFile,
            int lineNumber
    ) implements InputDeclaration {
        /** Validiert Basisdaten des Trigger-Profils. */
        public TriggerProfileDecl {
            Objects.requireNonNull(name, "name");
            trigger = trigger != null ? trigger : "";
            mode = mode != null ? mode : "";
            sourceFile = sourceFile != null ? sourceFile : "";
        }
    }
}

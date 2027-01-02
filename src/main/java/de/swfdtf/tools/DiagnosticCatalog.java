package de.swfdtf.tools;

import java.io.PrintStream;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * Katalog der stabilen Diagnosecodes {@code VJ0001}… des VJava-Werkzeugs.
 *
 * <p>Jeder Lint-Code des {@link VJavaLinter} (und des Audio-Graph-Analysators) besitzt einen Eintrag mit Erklärung,
 * Beispiel und Lösung. Codes werden nie umnummeriert; neue Lint-Codes erhalten die nächste freie Nummer.
 * Aufruf über die Kommandozeile: {@code --explain VJ0042} oder {@code --list}.
 */
public final class DiagnosticCatalog {

    /**
     * Ein Katalogeintrag.
     *
     * @param code        stabiler Diagnosecode, etwa {@code VJ0042}
     * @param lintCode    interner Lint-Code, etwa {@code UNUSED_CHARACTER}
     * @param ruleId      Regelkennung für Konfiguration und Unterdrückung
     * @param title       kurzer Titel
     * @param explanation Erklärung des Problems
     * @param example     Beispiel, das das Problem zeigt
     * @param solution    Lösung
     */
    public record Entry(String code, String lintCode, String ruleId, String title, String explanation,
                        String example, String solution) {

        /**
         * Prüft, dass alle Felder gesetzt sind.
         *
         * @throws NullPointerException bei fehlenden Feldern
         */
        public Entry {
            Objects.requireNonNull(code, "code");
            Objects.requireNonNull(lintCode, "lintCode");
            Objects.requireNonNull(ruleId, "ruleId");
            Objects.requireNonNull(title, "title");
            Objects.requireNonNull(explanation, "explanation");
            Objects.requireNonNull(example, "example");
            Objects.requireNonNull(solution, "solution");
        }
    }

    private static final String USAGE = "Verwendung: --explain <VJ-Code> | --list";

    private static final List<Entry> ENTRIES = List.of(
            entry("VJ0001", "BLOCKING_CALL_IN_JAVA_BLOCK", "Blockierender Aufruf im Java-Block",
                    "Ein Java-Block (@->{ ... }<<) ruft eine blockierende Funktion auf, etwa Thread.sleep. "
                            + "Der Spielthread friert dabei ein.",
                    "@->{ Thread.sleep(2000); }<<",
                    "Die Wartezeit im Skript ausdrücken, etwa über einen Timer, statt den Thread zu blockieren."),
            entry("VJ0002", "CASE_COLLISION", "Groß-/Kleinschreibung kollidiert",
                    "Zwei Projektdateien unterscheiden sich nur in Groß- und Kleinschreibung. Auf Windows und macOS "
                            + "ist das dieselbe Datei; Assets werden dann überschrieben oder fehlen.",
                    "assets/Hero.png und assets/hero.png",
                    "Eine der beiden Dateien umbenennen, sodass sich die Namen nicht nur in der "
                            + "Schreibweise unterscheiden."),
            entry("VJ0003", "DEPRECATED_LABEL_TARGET", "Veraltetes Label-Ziel",
                    "Ein Sprung nutzt eine veraltete Schreibweise des Ziels, die in einer künftigen Version entfällt.",
                    "jump alter_name  (als veraltet markiert)",
                    "Die aktuelle Schreibweise verwenden; die Meldung nennt das betroffene Ziel."),
            entry("VJ0004", "DUPLICATE_COLLISION_TRIGGER", "Doppelter Kollisionsauslöser",
                    "Zwei on_collide-Blöcke lösen dieselbe Kollision aus. Welcher wirkt, ist nicht eindeutig.",
                    "on_collide hero -> ziel_a und on_collide hero -> ziel_b",
                    "Nur einen Auslöser je Kollisionspaar behalten oder die Bedingungen klar trennen."),
            entry("VJ0005", "DUPLICATE_DEFINITION", "Doppelte Definition",
                    "Ein Name (Label, Charakter, Bild oder Variable) ist mehrfach definiert. Die zweite Definition "
                            + "verdeckt die erste.",
                    "label start: ... und später erneut label start:",
                    "Eine der Definitionen umbenennen oder entfernen."),
            entry("VJ0006", "DUPLICATE_MATCH_CASE", "Doppelter match-Fall",
                    "Ein match-Block enthält denselben Fall zweimal. Der zweite Fall wird nie erreicht.",
                    "match wert: case 1 ... und erneut case 1 ...",
                    "Den doppelten Fall entfernen oder einen anderen Wert verwenden."),
            entry("VJ0007", "HIGH_POLY_MESH", "Mesh mit sehr vielen Vertices",
                    "Ein 3D-Modell (.obj oder .glb) hat mehr als 100.000 Vertices und belastet die Bildrate.",
                    "assets/models/fels.obj mit 250.000 Vertices",
                    "Das Modell vereinfachen (Decimation) oder auf mehrere Detailstufen aufteilen."),
            entry("VJ0008", "ICU_SCHEMA_MISMATCH", "ICU-Argumente passen nicht zum Schema",
                    "Eine Übersetzung nutzt andere Platzhalter oder Plural-Kategorien als der Quelltext "
                            + "(ICU-Message-Format).",
                    "Quelle: {count, plural, one {# Apfel} other {# Äpfel}}; Übersetzung ohne Kategorie other",
                    "Die Übersetzung an Argumente und Kategorien der Quelle anpassen."),
            entry("VJ0009", "ICU_SYNTAX_ERROR", "ICU-Syntaxfehler",
                    "Eine ICU-Nachricht ist nicht wohlgeformt, etwa durch fehlende geschweifte Klammern.",
                    "{count, plural, one {# Apfel} other {# Äpfel}   (schließende Klammer fehlt)",
                    "Klammern paarweise schließen und die Syntax des ICU-Message-Formats prüfen."),
            entry("VJ0010", "INCOMPLETE_TRANSLATION_COVERAGE", "Übersetzung unvollständig",
                    "Für eine Sprache fehlen Einträge, die in der Quellsprache vorhanden sind.",
                    "tl/english/translations.vjava enthält 'hello_world' nicht",
                    "Die fehlenden Einträge übersetzen. Der Bericht nennt die Anzahl der fehlenden Zeilen."),
            entry("VJ0011", "INVALID_MOVE_DURATION", "Ungültige Bewegungsdauer",
                    "Die Dauer eines move-Befehls ist null oder negativ.",
                    "move hero to 300, 200 over 0",
                    "Eine Dauer größer als 0 Sekunden angeben, etwa over 0.5."),
            entry("VJ0012", "INVALID_PHYSICS_CONFIG", "Ungültige Physik-Konfiguration",
                    "Die physics-Initialisierung enthält einen ungültigen Wert, etwa eine unmögliche Masse oder "
                            + "Schwerkraft.",
                    "physics init mit gravity -9999999",
                    "Werte im erlaubten Bereich angeben. Die Meldung nennt den betroffenen Parameter."),
            entry("VJ0013", "INVALID_WASD_BOUNDS", "Ungültige WASD-Grenzen",
                    "Die Begrenzung der WASD-Bewegung ist verkehrt herum: das Minimum liegt über dem Maximum.",
                    "wasd bounds 100 bis 0",
                    "Die untere Grenze kleiner als die obere setzen."),
            entry("VJ0014", "INVALID_WASD_SPEED", "Ungültige WASD-Geschwindigkeit",
                    "Die Geschwindigkeit der WASD-Bewegung ist null oder negativ.",
                    "wasd speed -4",
                    "Eine positive Geschwindigkeit angeben."),
            entry("VJ0015", "JAVA_COMPILE_ERROR", "Java-Block lässt sich nicht kompilieren",
                    "Der Java-Code eines @->{ ... }<< Blocks enthält einen Compilerfehler. Die Meldung nennt die "
                            + "Zeile im Block.",
                    "@->{ int x = \"text\"; }<<",
                    "Den Java-Code korrigieren, bis er unter Java 21 ohne Fehler kompiliert."),
            entry("VJ0016", "MATCH_MISSING_DEFAULT", "match ohne Standardfall",
                    "Ein match-Block hat keinen default-Fall. Unbekannte Werte werden ohne Reaktion übergangen.",
                    "match wert: case 1 ... (kein default)",
                    "Einen default-Fall ergänzen, der unbekannte Werte behandelt."),
            entry("VJ0017", "MISSING_ASSET", "Asset fehlt",
                    "Ein Skript verweist auf eine Datei im assets-Ordner, die nicht existiert.",
                    "show hero happy 'assets/images/hero_happy.png' (Datei fehlt)",
                    "Den Dateipfad korrigieren oder die Datei in den assets-Ordner legen."),
            entry("VJ0018", "MISSING_CALL_TARGET", "call-Ziel fehlt",
                    "Ein call-Befehl nennt ein Label, das nicht existiert.",
                    "call unterprogramm  (kein Label unterprogramm)",
                    "Das Label anlegen oder den Namen korrigieren."),
            entry("VJ0019", "MISSING_COLLIDE_TARGET", "on_collide-Ziel fehlt",
                    "Ein on_collide-Block springt zu einem Label, das nicht existiert.",
                    "on_collide hero -> tuer_offen  (Label fehlt)",
                    "Das Label anlegen oder das Ziel korrigieren."),
            entry("VJ0020", "MISSING_CUTSCENE_TARGET", "Cutscene-Ziel fehlt",
                    "Eine Cutscene springt nach ihrem Ende zu einem Label, das nicht existiert.",
                    "cutscene intro -> ende_fehlt",
                    "Das Ziel-Label anlegen oder das Ziel korrigieren."),
            entry("VJ0021", "MISSING_ENTRY_LABEL", "Einstiegslabel fehlt",
                    "Das Projekt hat kein Label, mit dem das Spiel startet (Standard: start).",
                    "Keine Datei enthält label start:",
                    "Ein Label start anlegen oder das Einstiegslabel in project.vjava.json setzen."),
            entry("VJ0022", "MISSING_EVENT_TARGET", "Event-Ziel fehlt",
                    "Ein Ereignis springt zu einem Label, das nicht existiert.",
                    "on_event quest_done -> fehlt",
                    "Das Label anlegen oder das Ziel korrigieren."),
            entry("VJ0023", "MISSING_INTERACT_TARGET", "Interaktionsziel fehlt",
                    "Eine Interaktion, etwa an einem Objekt, springt zu einem Label, das nicht existiert.",
                    "interact kiste -> fehlt",
                    "Das Label anlegen oder das Ziel korrigieren."),
            entry("VJ0024", "MISSING_JUMP_TARGET", "jump-Ziel fehlt",
                    "Ein jump-Befehl nennt ein Label, das nicht existiert. Der Ablauf bricht an dieser Stelle ab.",
                    "jump nirgendwo",
                    "Das Label anlegen oder den Namen korrigieren. Der Auto-Fix VJavaLinterAutoFixer legt fehlende "
                            + "jump- und call-Ziele an."),
            entry("VJ0025", "MISSING_MENU_TARGET", "menu-Ziel fehlt",
                    "Eine Menüoption springt zu einem Label, das nicht existiert.",
                    "menu \"Wohin?\":  \"Tor\" -> fehlt",
                    "Das Label anlegen oder die Option auf ein vorhandenes Label setzen."),
            entry("VJ0026", "MISSING_OVERLAP_TARGET", "overlap-Ziel fehlt",
                    "Ein Überlappungsbereich springt zu einem Label, das nicht existiert.",
                    "overlap tuer -> fehlt",
                    "Das Label anlegen oder das Ziel korrigieren."),
            entry("VJ0027", "MISSING_TIMEOUT_TARGET", "Timeout-Ziel fehlt",
                    "Ein menu mit Zeitlimit springt bei Ablauf zu einem Label, das nicht existiert.",
                    "menu mit timeout 5 -> fehlt",
                    "Das Label anlegen oder das Timeout-Ziel korrigieren."),
            entry("VJ0028", "MISSING_TIMER_TARGET", "Timer-Ziel fehlt",
                    "Ein Timer springt nach Ablauf zu einem Label, das nicht existiert.",
                    "timer 3s -> fehlt",
                    "Das Label anlegen oder das Ziel korrigieren."),
            entry("VJ0029", "MISSING_TRIGGER_TARGET", "Trigger-Ziel fehlt",
                    "Ein Trigger-Bereich löst ein Label aus, das nicht existiert.",
                    "trigger falle -> fehlt",
                    "Das Label anlegen oder das Ziel korrigieren."),
            entry("VJ0030", "MISSING_TWEEN_END_TARGET", "Tween-Endziel fehlt",
                    "Eine Animation springt nach ihrem Ende zu einem Label, das nicht existiert.",
                    "tween hero x 0 bis 300 dann fehlt",
                    "Das Label anlegen oder das Ziel korrigieren."),
            entry("VJ0031", "NEGATIVE_FADE_DURATION", "Negative Fade-Dauer",
                    "Eine Ein- oder Ausblendung hat eine negative Dauer.",
                    "audio fade -1.5",
                    "Eine Dauer von 0 oder mehr Sekunden angeben."),
            entry("VJ0032", "PARSE_ERROR", "Syntaxfehler",
                    "Die Datei lässt sich nicht parsen. Die Meldung nennt die Zeile, an der die Syntax scheitert.",
                    "label start   (Doppelpunkt fehlt)",
                    "Die Meldung bei der genannten Zeile lesen und die Befehlssyntax korrigieren."),
            entry("VJ0033", "PROJECT_IO_ERROR", "Projektdatei nicht lesbar",
                    "Eine Projektdatei kann nicht gelesen werden, etwa wegen Rechten, Pfad oder Kodierung.",
                    "main.vjava ist für den Prozess nicht lesbar",
                    "Dateirechte prüfen und sicherstellen, dass die Datei UTF-8 kodiert ist."),
            entry("VJ0034", "PROJECT_NOT_FOUND", "Projekt nicht gefunden",
                    "Das angegebene Projektverzeichnis existiert nicht.",
                    "vjlint /pfad/zu/fehlt",
                    "Den Pfad zum Projektverzeichnis mit project.vjava.json korrigieren."),
            entry("VJ0035", "TRANSLATION_PLACEHOLDER_MISMATCH", "Platzhalter stimmen nicht überein",
                    "Eine Übersetzung enthält andere Platzhalter als die Quelle. Werte fehlen oder erscheinen falsch.",
                    "Quelle: Hallo [name]  Übersetzung: Hallo",
                    "Alle Platzhalter der Quelle unverändert in die Übersetzung übernehmen."),
            entry("VJ0036", "TYPE_MISMATCH", "Typfehler",
                    "Ein Ausdruck liefert einen Wert, der für seinen Verwendungszweck nicht passt, "
                            + "etwa Text statt Zahl.",
                    "$ gold = \"zehn\" + 1",
                    "Den Wert in den erwarteten Typ umwandeln oder den Ausdruck anpassen."),
            entry("VJ0037", "UNDEFINED_SPEAKER", "Unbekannter Sprecher",
                    "Eine Dialogzeile nutzt einen Sprecher, der nicht als Charakter definiert ist.",
                    "geist \"Buh\"  (kein Charakter geist)",
                    "Den Charakter definieren oder den Sprecher korrigieren. "
                            + "VJavaLinterAutoFixer behebt dies automatisch."),
            entry("VJ0038", "UNKNOWN_EASING", "Unbekannte Easing-Kurve",
                    "Eine Bewegung nutzt eine Easing-Kurve, die es nicht gibt.",
                    "move hero to 300, 200 over 1 ease bounce_xl",
                    "Eine vorhandene Easing-Kurve verwenden (siehe Sprachreferenz)."),
            entry("VJ0039", "UNKNOWN_TRANSFORM", "Unbekannte Transformation",
                    "Ein Befehl nutzt eine Transformation, die nicht definiert ist.",
                    "show hero happy at centr",
                    "Den Namen korrigieren, etwa center, oder die Transformation definieren."),
            entry("VJ0040", "UNREACHABLE_LABEL", "Label nicht erreichbar",
                    "Kein Sprung und kein Menü führt zu diesem Label. Es wird nie ausgeführt.",
                    "label geheim:  (nirgends angesprungen)",
                    "Einen Sprung zum Label ergänzen oder das Label entfernen."),
            entry("VJ0041", "UNSUPPORTED_AUDIO_FORMAT", "Nicht unterstütztes Audioformat",
                    "Eine Audiodatei hat ein Format, das die Engine nicht abspielen kann.",
                    "assets/audio/musik.mp3",
                    "Die Datei als OGG Vorbis oder WAV exportieren."),
            entry("VJ0042", "UNUSED_CHARACTER", "Ungenutzter Charakter",
                    "Ein definierter Charakter wird im Projekt nirgends verwendet. Oft ist es ein Überbleibsel "
                            + "oder ein Tippfehler im Namen.",
                    "character geist ist definiert, wird aber nie genutzt",
                    "Den Charakter entfernen oder verwenden. Ist er geplant, mit '# vjlint:allow(unused)' gezielt "
                            + "unterdrücken."),
            entry("VJ0043", "UNUSED_VARIABLE", "Ungenutzte Variable",
                    "Eine mit default angelegte Variable wird nirgends gelesen.",
                    "default alter_wert = 3",
                    "Die Variable entfernen oder verwenden. Ist sie geplant, "
                            + "mit '# vjlint:allow(unused)' unterdrücken."),
            entry("VJ0044", "VJ-UI-101", "Ungültige UI-Bindung",
                    "Ein bind, twoWay oder expr in einem Screen verweist auf einen unbekannten StateStore-Pfad oder "
                            + "passt im Typ nicht.",
                    "bind text = state.spieler.gold  (Pfad existiert nicht)",
                    "Den Pfad im StateStore korrigieren oder den Typ des Bindings anpassen."),
            entry("VJ0045", "VJ-UI-102", "Ungültige Responsive-Abfrage",
                    "Eine @media- oder @container-Abfrage in einem Screen ist leer oder unvollständig.",
                    "@media (): ... (keine Bedingung)",
                    "Die Abfrage mit einer gültigen Bedingung schreiben (siehe Sprachreferenz)."),
            entry("VJ0046", "AUDIO_GRAPH_CYCLE", "Zyklus im Audio-Graphen",
                    "Die dsp_bus-Verbindungen bilden einen Kreis. Das Signal würde sich selbst speisen.",
                    "dsp_bus A -> B -> A",
                    "Eine der Verbindungen entfernen, sodass der Graph azyklisch wird."),
            entry("VJ0047", "STEM_DURATION_MISMATCH", "Stems mit unterschiedlicher Länge",
                    "Stems desselben Musikzustands haben verschiedene Längen und laufen auseinander.",
                    "Stem drums 12.0 s, Stem bass 11.2 s",
                    "Die Stems auf gleiche Länge schneiden oder mit identischer Länge exportieren."),
            entry("VJ0048", "STEM_SAMPLE_RATE_MISMATCH", "Stems mit unterschiedlicher Abtastrate",
                    "Stems desselben Musikzustands haben verschiedene Abtastraten "
                            + "und lassen sich nicht sauber mischen.",
                    "Stem drums 44100 Hz, Stem bass 48000 Hz",
                    "Alle Stems mit derselben Abtastrate exportieren, etwa 48 kHz."),
            entry("VJ0049", "MISSING_STEM_FILE", "Stem-Datei fehlt",
                    "Eine referenzierte Stem- oder Stinger-Datei existiert nicht.",
                    "stem bass 'assets/audio/bass.ogg'  (Datei fehlt)",
                    "Den Dateipfad korrigieren oder die Datei hinzufügen."),
            entry("VJ0050", "UNREACHABLE_MUSIC_STATE", "Musikzustand nicht erreichbar",
                    "Ein Musikzustand ist vom Startzustand aus über keine Transition erreichbar und wird nie gespielt.",
                    "state kampf  (keine Transition führt dorthin)",
                    "Eine Transition zum Zustand ergänzen oder den Zustand entfernen."),
            entry("VJ0051", "SUBTITLE_CPS_EXCEEDED", "Untertitel zu schnell",
                    "Eine vertonte Zeile ist zu lang für ihre Sprachaufnahme (mehr als 17 Zeichen je Sekunde) "
                            + "oder hat eine Zeile mit mehr als 42 Zeichen.",
                    "voice \"kurz.ogg\"  danach ein langer Satz",
                    "Den Text kürzen, auf zwei Zeilen verteilen oder langsamer einsprechen."),
            entry("VJ0052", "UNKNOWN_AUDIO_SNAPSHOT", "Audio-Snapshot nicht deklariert",
                    "apply_snapshot nennt einen Namen, zu dem es keine audio_snapshot-Deklaration gibt.",
                    "apply_snapshot \"tunel\" over 1.2s",
                    "Den Namen korrigieren oder den Snapshot mit audio_snapshot deklarieren."),
            entry("VJ0053", "UNKNOWN_ACOUSTIC_MATERIAL", "Akustik-Material unbekannt",
                    "@audio_material nennt ein Material, das die Akustik nicht kennt.",
                    "@audio_material boden gummi",
                    "Eines der bekannten Materialien verwenden, zum Beispiel concrete, wood oder carpet."),
            entry("VJ0054", "INVALID_SOUND_MODIFIER", "Sound-Modifikator außerhalb des Bereichs",
                    "Bei play liegt lpf außerhalb von 20 bis 20000 Hz oder pitch außerhalb von 0,25 bis 4.",
                    "play sound \"hit.ogg\" lpf=5",
                    "Den Wert in den erlaubten Bereich bringen."),
            entry("VJ0055", "ASSET_BUDGET_EXCEEDED", "Asset überschreitet Budget",
                    "Eine Textur überschreitet das Größenlimit (mit Hinweis bei Nicht-Potenz-von-Zwei), "
                            + "ein UI-Icon ist zu groß, eine WAV-Musikdatei ist unkomprimiert zu groß oder "
                            + "eine Audiodatei überschreitet das Bitratenlimit.",
                    "assets/images/bg/riesig.png (5000x3000px)",
                    "Texturen und UI-Icons verkleinern und lange Musikdateien als Ogg Vorbis (.ogg) speichern."));

    private DiagnosticCatalog() {
    }

    /**
     * Liefert alle Einträge sortiert nach Diagnosecode.
     *
     * @return unveränderliche Liste
     */
    public static List<Entry> entries() {
        return ENTRIES;
    }

    /**
     * Sucht einen Eintrag über den Diagnosecode, etwa {@code VJ0042}.
     *
     * @param code Diagnosecode (ohne Groß-/Kleinschreibung)
     * @return Eintrag oder leer
     */
    public static Optional<Entry> byCode(String code) {
        String wanted = code == null ? "" : code.trim().toUpperCase(Locale.ROOT);
        return ENTRIES.stream().filter(e -> e.code().equals(wanted)).findFirst();
    }

    /**
     * Sucht einen Eintrag über den internen Lint-Code, etwa {@code UNUSED_CHARACTER}.
     *
     * @param lintCode interner Lint-Code
     * @return Eintrag oder leer
     */
    public static Optional<Entry> byLintCode(String lintCode) {
        return ENTRIES.stream().filter(e -> e.lintCode().equals(lintCode)).findFirst();
    }

    /**
     * Liefert die Regelkennung für einen Lint-Code. Alle {@code UNUSED_*}-Codes gehören zur Regel {@code unused}.
     *
     * @param lintCode interner Lint-Code
     * @return Regelkennung in Kleinschreibung mit Bindestrichen
     */
    public static String ruleIdFor(String lintCode) {
        if (lintCode.startsWith("UNUSED_")) {
            return "unused";
        }
        return lintCode.toLowerCase(Locale.ROOT).replace('_', '-');
    }

    /**
     * Formatiert die Erklärung eines Codes für die Konsole.
     *
     * @param entry Katalogeintrag
     * @return mehrzeiliger Text mit Erklärung, Beispiel und Lösung
     */
    public static String explain(Entry entry) {
        return entry.code() + " - " + entry.title() + " (" + entry.lintCode() + ", Regel: " + entry.ruleId() + ")\n\n"
                + "Erklärung: " + entry.explanation() + "\n\n"
                + "Beispiel:\n    " + entry.example() + "\n\n"
                + "Lösung: " + entry.solution() + "\n";
    }

    /**
     * Kommandozeile: {@code --explain <Code>} erklärt einen Code, {@code --list} listet alle Codes.
     *
     * @param args Argumente
     * @param out  Standardausgabe
     * @param err  Fehlerausgabe
     * @return Exitcode: 0 bei Erfolg, 1 bei unbekanntem Code, 2 bei falschem Aufruf
     */
    public static int runCli(String[] args, PrintStream out, PrintStream err) {
        if (args.length == 1 && "--list".equals(args[0])) {
            for (Entry e : ENTRIES) {
                out.println(e.code() + "  " + e.lintCode() + "  " + e.title());
            }
            return 0;
        }
        if (args.length != 2 || !"--explain".equals(args[0])) {
            err.println(USAGE);
            return 2;
        }
        Optional<Entry> entry = byCode(args[1]).or(() -> byLintCode(args[1].trim().toUpperCase(Locale.ROOT)));
        if (entry.isEmpty()) {
            err.println("Unbekannter Diagnosecode: " + args[1]);
            return 1;
        }
        out.print(explain(entry.get()));
        return 0;
    }

    private static Entry entry(String code, String lintCode, String title, String explanation, String example,
                               String solution) {
        return new Entry(code, lintCode, ruleIdFor(lintCode), title, explanation, example, solution);
    }
}

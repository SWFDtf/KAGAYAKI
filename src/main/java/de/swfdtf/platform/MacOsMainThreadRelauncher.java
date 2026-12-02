package de.swfdtf.platform;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;

/**
 * Selbstneustart der JVM auf macOS mit {@code -XstartOnFirstThread} ({@code #5429}).
 *
 * <p>GLFW/Cocoa verlangt, dass die Hauptschleife auf dem ersten Thread des Prozesses läuft. Wird die Anwendung per
 * Doppelklick auf das JAR gestartet, fehlt das Flag. {@link #relaunchIfNeeded(String[])} erkennt das (macOS, Flag
 * weder in den JVM-Argumenten noch über die JVM-Variable {@code JAVA_STARTED_ON_FIRST_THREAD_<pid>}), startet die
 * JVM per {@link ProcessBuilder} mit dem Flag, allen ursprünglichen JVM-Argumenten, demselben Klassenpfad
 * ({@code -jar} bzw. {@code -cp} + Hauptklasse) und den unveränderten Programmargumenten neu und liefert dessen
 * Exit-Code. Ein Systemproperty {@value #RELAUNCHED_PROPERTY} im Kind verhindert Schleifen; headless Läufe
 * ({@code --headless}, {@code --smoke-test}, {@code --benchmark-suite}) und {@value #SKIP_PROPERTY}{@code =true}
 * starten nicht neu. Zustandslos, thread-sicher.</p>
 */
public final class MacOsMainThreadRelauncher {

    /** JVM-Flag für den ersten Thread. */
    public static final String FLAG = "-XstartOnFirstThread";
    /** Wird im neu gestarteten Kind gesetzt (Schleifenschutz). */
    public static final String RELAUNCHED_PROPERTY = "kagayaki.relaunched";
    /** Wenn {@code true}, wird nie neu gestartet. */
    public static final String SKIP_PROPERTY = "kagayaki.noRelaunch";

    private static final List<String> HEADLESS_ARGS = List.of("--headless", "--smoke-test", "--benchmark-suite");

    /**
     * Beschreibung des laufenden Prozesses (für Tests austauschbar).
     *
     * @param osName         {@code os.name}
     * @param jvmArguments   JVM-Eingabeargumente (ohne Klassenpfad und Programmargumente)
     * @param environment    Umgebungsvariablen
     * @param pid            Prozess-ID
     * @param classPath      {@code java.class.path}
     * @param javaCommand    {@code sun.java.command} (Hauptklasse bzw. JAR gefolgt von Argumenten)
     * @param javaExecutable Pfad der {@code java}-Datei
     * @param properties     relevante Systemproperties
     */
    public record Context(String osName, List<String> jvmArguments, Map<String, String> environment, long pid,
                          String classPath, String javaCommand, String javaExecutable,
                          Map<String, String> properties) {

        /**
         * Kopiert die Sammlungen.
         *
         * @param osName         Betriebssystem
         * @param jvmArguments   JVM-Argumente
         * @param environment    Umgebung
         * @param pid            Prozess-ID
         * @param classPath      Klassenpfad
         * @param javaCommand    Startkommando
         * @param javaExecutable Java-Datei
         * @param properties     Properties
         */
        public Context {
            jvmArguments = List.copyOf(jvmArguments);
            environment = Map.copyOf(environment);
            properties = Map.copyOf(properties);
        }

        /**
         * Beschreibt den aktuellen Prozess.
         *
         * @return Kontext
         */
        public static Context current() {
            String exe = ProcessHandle.current().info().command()
                    .orElse(Path.of(System.getProperty("java.home"), "bin", "java").toString());
            return new Context(System.getProperty("os.name", ""),
                    ManagementFactory.getRuntimeMXBean().getInputArguments(), System.getenv(),
                    ProcessHandle.current().pid(), System.getProperty("java.class.path", ""),
                    System.getProperty("sun.java.command", ""), exe,
                    Map.of(RELAUNCHED_PROPERTY, System.getProperty(RELAUNCHED_PROPERTY, "false"),
                            SKIP_PROPERTY, System.getProperty(SKIP_PROPERTY, "false")));
        }
    }

    /** Startet einen Prozess (für Tests austauschbar). */
    @FunctionalInterface
    public interface ProcessStarter {

        /**
         * Startet das Kommando, wartet auf sein Ende und liefert den Exit-Code.
         *
         * @param command Kommandozeile
         * @return Exit-Code
         * @throws IOException wenn der Prozess nicht startet
         * @throws InterruptedException wenn das Warten unterbrochen wird
         */
        int run(List<String> command) throws IOException, InterruptedException;
    }

    private MacOsMainThreadRelauncher() {
    }

    /**
     * Startet bei Bedarf neu.
     *
     * @param args Programmargumente von {@code main}
     * @return Exit-Code des neuen Prozesses oder leer, wenn kein Neustart nötig war
     */
    public static OptionalInt relaunchIfNeeded(String[] args) {
        return relaunchIfNeeded(Context.current(), args, MacOsMainThreadRelauncher::runInheritingIo);
    }

    /**
     * Startet bei Bedarf neu (Kontext und Starter injizierbar).
     *
     * @param context beschreibt den laufenden Prozess
     * @param args    Programmargumente
     * @param starter startet den Kindprozess
     * @return Exit-Code des Kindes oder leer, wenn kein Neustart nötig war
     * @throws IllegalStateException wenn der Neustart scheitert
     */
    public static OptionalInt relaunchIfNeeded(Context context, String[] args, ProcessStarter starter) {
        if (!needsRestart(context, args)) {
            return OptionalInt.empty();
        }
        try {
            return OptionalInt.of(starter.run(buildCommand(context, args)));
        } catch (IOException e) {
            throw new IllegalStateException("Neustart mit " + FLAG + " fehlgeschlagen", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Neustart mit " + FLAG + " unterbrochen", e);
        }
    }

    /**
     * Entscheidet, ob ein Neustart nötig ist.
     *
     * @param context Prozessbeschreibung
     * @param args    Programmargumente
     * @return {@code true} auf macOS ohne {@value #FLAG} (und nicht headless/übersprungen)
     */
    public static boolean needsRestart(Context context, String[] args) {
        String os = context.osName().toLowerCase(Locale.ROOT);
        if (!os.contains("mac") && !os.contains("darwin")) {
            return false;
        }
        if (context.jvmArguments().contains(FLAG)
                || "1".equals(context.environment().get("JAVA_STARTED_ON_FIRST_THREAD_" + context.pid()))) {
            return false;
        }
        if ("true".equals(context.properties().get(RELAUNCHED_PROPERTY))
                || "true".equals(context.properties().get(SKIP_PROPERTY))) {
            return false;
        }
        return args == null || Arrays.stream(args).noneMatch(HEADLESS_ARGS::contains);
    }

    /**
     * Baut die Kommandozeile des Neustarts: {@code java -XstartOnFirstThread <JVM-Argumente> -D… (-jar JAR | -cp CP
     * Hauptklasse) <Programmargumente>}.
     *
     * @param context Prozessbeschreibung
     * @param args    Programmargumente (unverändert übernommen)
     * @return Kommandozeile
     */
    public static List<String> buildCommand(Context context, String[] args) {
        Objects.requireNonNull(context, "context");
        List<String> command = new ArrayList<>();
        command.add(context.javaExecutable());
        command.add(FLAG);
        command.addAll(context.jvmArguments());
        command.add("-D" + RELAUNCHED_PROPERTY + "=true");
        String mainToken = context.javaCommand().isBlank() ? "" : context.javaCommand().split("\\s+")[0];
        boolean jar = mainToken.endsWith(".jar") && mainToken.equals(context.classPath());
        if (jar) {
            command.add("-jar");
            command.add(mainToken);
        } else {
            command.add("-cp");
            command.add(context.classPath());
            command.add(mainToken);
        }
        if (args != null) {
            command.addAll(Arrays.asList(args));
        }
        return command;
    }

    private static int runInheritingIo(List<String> command) throws IOException, InterruptedException {
        return new ProcessBuilder(command).inheritIO().start().waitFor();
    }
}

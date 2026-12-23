package de.swfdtf.vjava.plugin.run;

import com.intellij.execution.Executor;
import com.intellij.execution.configurations.CommandLineState;
import com.intellij.execution.configurations.ConfigurationFactory;
import com.intellij.execution.configurations.JavaCommandLineState;
import com.intellij.execution.configurations.JavaParameters;
import com.intellij.execution.configurations.LocatableConfigurationBase;
import com.intellij.execution.configurations.ModuleRunProfile;
import com.intellij.execution.configurations.RunConfiguration;
import com.intellij.execution.configurations.RunProfileState;
import com.intellij.execution.configurations.RuntimeConfigurationError;
import com.intellij.execution.configurations.RuntimeConfigurationException;
import com.intellij.execution.runners.ExecutionEnvironment;
import com.intellij.openapi.options.SettingsEditor;
import com.intellij.openapi.projectRoots.JavaSdk;
import com.intellij.openapi.projectRoots.Sdk;
import com.intellij.openapi.roots.ProjectRootManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.JDOMExternalizerUtil;
import com.intellij.openapi.util.SystemInfo;
import org.jdom.Element;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

/**
 * Starts Studio or the standalone game on the JVM, optionally at a given label. As it is a Java command line, the
 * platform's Java debugger works with it.
 */
public final class KagayakiRunConfiguration extends LocatableConfigurationBase<RunProfileState>
        implements ModuleRunProfile {

    /** What to start. */
    public enum Mode {
        STUDIO("de.swfdtf.Main"),
        STANDALONE("de.swfdtf.StandaloneMain");

        private final String mainClass;

        Mode(String mainClass) {
            this.mainClass = mainClass;
        }

        public String mainClass() {
            return mainClass;
        }
    }

    private Mode mode = Mode.STANDALONE;
    private String gameDirectory = "";
    private String startLabel = "";
    private String engineClasspath = "";
    private String programArguments = "";

    KagayakiRunConfiguration(@NotNull Project project, @NotNull ConfigurationFactory factory, String name) {
        super(project, factory, name);
    }

    public Mode getMode() {
        return mode;
    }

    public void setMode(Mode mode) {
        this.mode = mode;
    }

    public String getGameDirectory() {
        return gameDirectory;
    }

    public void setGameDirectory(String gameDirectory) {
        this.gameDirectory = gameDirectory;
    }

    public String getStartLabel() {
        return startLabel;
    }

    public void setStartLabel(String startLabel) {
        this.startLabel = startLabel;
    }

    /** @return jars and directories of the engine, separated like {@code java -cp}; empty: see {@code classpath} */
    public String getEngineClasspath() {
        return engineClasspath;
    }

    public void setEngineClasspath(String engineClasspath) {
        this.engineClasspath = engineClasspath;
    }

    public String getProgramArguments() {
        return programArguments;
    }

    public void setProgramArguments(String programArguments) {
        this.programArguments = programArguments;
    }

    @Override
    public @NotNull SettingsEditor<? extends RunConfiguration> getConfigurationEditor() {
        return new KagayakiRunConfigurationEditor();
    }

    @Override
    public void checkConfiguration() throws RuntimeConfigurationException {
        if (gameDirectory.isBlank()) {
            throw new RuntimeConfigurationError("Game directory is not set");
        }
        if (classpath().isEmpty()) {
            throw new RuntimeConfigurationError("No engine build found: run 'gradlew installDist' in the engine "
                    + "(or packageStandalone for the standalone game) or set the engine classpath");
        }
    }

    /**
     * The configured classpath; without one, the runnable engine build found in the game directory, the IDE project or
     * one of their parents: {@code build/install/<name>/lib} ({@code gradlew installDist}, Studio and game) or, for
     * the standalone game only, {@code build/dist/kagayaki-standalone-*.jar} ({@code gradlew packageStandalone}). The
     * thin jar in {@code build/libs} cannot run: it lacks the libraries.
     */
    private List<String> classpath() {
        if (!engineClasspath.isBlank()) {
            return List.of(engineClasspath.split(File.pathSeparator));
        }
        return find(getProject(), gameDirectory, mode == Mode.STUDIO);
    }

    /** @return the classpath of the engine build next to the game directory or the IDE project, empty if none */
    public static @NotNull List<String> engineClasspath(@NotNull Project project, String gameDirectory) {
        return find(project, gameDirectory, false);
    }

    private static List<String> find(Project project, String gameDirectory, boolean studio) {
        for (String start : new String[] {gameDirectory, project.getBasePath()}) {
            for (Path dir = start == null || start.isBlank() ? null : Path.of(start); dir != null;
                    dir = dir.getParent()) {
                List<String> found = builtEngine(dir.resolve("build"), studio);
                if (!found.isEmpty()) {
                    return found;
                }
            }
        }
        return List.of();
    }

    private static List<String> builtEngine(Path build, boolean studio) {
        List<String> installed = jars(build.resolve("install/KAGAYAKI/lib"), "");
        if (!installed.isEmpty() || studio) {
            return installed;
        }
        return jars(build.resolve("dist"), "kagayaki-standalone");
    }

    private static List<String> jars(Path directory, String prefix) {
        if (!Files.isDirectory(directory)) {
            return List.of();
        }
        try (Stream<Path> files = Files.list(directory)) {
            return files.filter(p -> p.getFileName().toString().startsWith(prefix) && p.toString().endsWith(".jar"))
                    .map(Path::toString).sorted().toList();
        } catch (IOException e) {
            return List.of();
        }
    }

    @Override
    public @NotNull RunProfileState getState(@NotNull Executor executor, @NotNull ExecutionEnvironment environment) {
        CommandLineState state = new JavaCommandLineState(environment) {
            @Override
            protected JavaParameters createJavaParameters() {
                JavaParameters parameters = new JavaParameters();
                parameters.setJdk(jdk());
                parameters.getClassPath().addAll(classpath());
                parameters.setMainClass(mode.mainClass());
                parameters.setWorkingDirectory(gameDirectory);
                if (SystemInfo.isMac) {
                    // GLFW needs the first thread; without the flag the engine would relaunch and lose the debugger
                    parameters.getVMParametersList().add("-XstartOnFirstThread");
                }
                if (mode == Mode.STUDIO) {
                    parameters.getProgramParametersList().add("--studio");
                }
                parameters.getProgramParametersList().addAll("--project", gameDirectory);
                if (!startLabel.isBlank()) {
                    parameters.getProgramParametersList().addAll("--start-label", startLabel);
                }
                parameters.getProgramParametersList().addParametersString(programArguments);
                return parameters;
            }
        };
        return state;
    }

    private Sdk jdk() {
        Sdk sdk = ProjectRootManager.getInstance(getProject()).getProjectSdk();
        return sdk != null && sdk.getSdkType() instanceof JavaSdk
                ? sdk : JavaSdk.getInstance().createJdk("IDE runtime", System.getProperty("java.home"), false);
    }

    @Override
    public void writeExternal(@NotNull Element element) {
        super.writeExternal(element);
        JDOMExternalizerUtil.writeField(element, "mode", mode.name());
        JDOMExternalizerUtil.writeField(element, "gameDirectory", gameDirectory);
        JDOMExternalizerUtil.writeField(element, "startLabel", startLabel);
        JDOMExternalizerUtil.writeField(element, "engineClasspath", engineClasspath);
        JDOMExternalizerUtil.writeField(element, "programArguments", programArguments);
    }

    @Override
    public void readExternal(@NotNull Element element) {
        super.readExternal(element);
        mode = Mode.STUDIO.name().equals(JDOMExternalizerUtil.readField(element, "mode"))
                ? Mode.STUDIO : Mode.STANDALONE;
        gameDirectory = JDOMExternalizerUtil.readField(element, "gameDirectory", "");
        startLabel = JDOMExternalizerUtil.readField(element, "startLabel", "");
        engineClasspath = JDOMExternalizerUtil.readField(element, "engineClasspath", "");
        programArguments = JDOMExternalizerUtil.readField(element, "programArguments", "");
    }
}

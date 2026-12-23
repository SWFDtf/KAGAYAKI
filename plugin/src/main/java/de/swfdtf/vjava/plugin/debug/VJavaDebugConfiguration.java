package de.swfdtf.vjava.plugin.debug;

import com.intellij.execution.ExecutionException;
import com.intellij.execution.Executor;
import com.intellij.execution.configurations.ConfigurationFactory;
import com.intellij.execution.configurations.LocatableConfigurationBase;
import com.intellij.execution.configurations.RunConfiguration;
import com.intellij.execution.configurations.RunProfileState;
import com.intellij.execution.configurations.RuntimeConfigurationError;
import com.intellij.execution.configurations.RuntimeConfigurationException;
import com.intellij.execution.runners.ExecutionEnvironment;
import com.intellij.openapi.options.SettingsEditor;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.JDOMExternalizerUtil;
import com.intellij.ui.components.JBTextField;
import com.intellij.util.ui.FormBuilder;
import de.swfdtf.vjava.plugin.run.KagayakiRunConfiguration;
import org.jdom.Element;
import org.jetbrains.annotations.NotNull;

import javax.swing.JComponent;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/**
 * "vjava Script Debug": runs the script of a game under the engine's debug adapter ({@code #5356}).
 */
public final class VJavaDebugConfiguration extends LocatableConfigurationBase<RunProfileState> {

    private String gameDirectory = "";
    private String startLabel = "";
    private String engineClasspath = "";

    VJavaDebugConfiguration(@NotNull Project project, @NotNull ConfigurationFactory factory, String name) {
        super(project, factory, name);
    }

    public void setGameDirectory(String gameDirectory) {
        this.gameDirectory = gameDirectory;
    }

    public String getGameDirectory() {
        return gameDirectory;
    }

    public void setStartLabel(String startLabel) {
        this.startLabel = startLabel;
    }

    public String getStartLabel() {
        return startLabel;
    }

    public void setEngineClasspath(String engineClasspath) {
        this.engineClasspath = engineClasspath;
    }

    private List<String> classpath() {
        return engineClasspath.isBlank()
                ? KagayakiRunConfiguration.engineClasspath(getProject(), gameDirectory)
                : List.of(engineClasspath.split(File.pathSeparator));
    }

    @Override
    public void checkConfiguration() throws RuntimeConfigurationException {
        if (gameDirectory.isBlank()) {
            throw new RuntimeConfigurationError("Game directory is not set");
        }
        if (classpath().isEmpty()) {
            throw new RuntimeConfigurationError("No engine build found: run 'gradlew installDist' in the engine");
        }
    }

    /** Starts the adapter process; the protocol runs over its standard streams. */
    Process startAdapter() throws ExecutionException {
        try {
            return new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(), "-cp",
                    String.join(File.pathSeparator, classpath()), "de.swfdtf.lsp.VJavaDebugAdapter", "--stdio")
                    .directory(new File(gameDirectory))
                    .redirectError(ProcessBuilder.Redirect.DISCARD)
                    .start();
        } catch (IOException e) {
            throw new ExecutionException("Cannot start the debug adapter", e);
        }
    }

    /** Nothing to execute: {@link VJavaDebugRunner} starts the session itself. */
    @Override
    public @NotNull RunProfileState getState(@NotNull Executor executor, @NotNull ExecutionEnvironment environment) {
        return (e, runner) -> null;
    }

    @Override
    public @NotNull SettingsEditor<? extends RunConfiguration> getConfigurationEditor() {
        JBTextField game = new JBTextField();
        JBTextField label = new JBTextField();
        JBTextField classpath = new JBTextField();
        return new SettingsEditor<VJavaDebugConfiguration>() {
            @Override
            protected void resetEditorFrom(@NotNull VJavaDebugConfiguration c) {
                game.setText(c.gameDirectory);
                label.setText(c.startLabel);
                classpath.setText(c.engineClasspath);
            }

            @Override
            protected void applyEditorTo(@NotNull VJavaDebugConfiguration c) {
                c.gameDirectory = game.getText().strip();
                c.startLabel = label.getText().strip();
                c.engineClasspath = classpath.getText().strip();
            }

            @Override
            protected @NotNull JComponent createEditor() {
                return FormBuilder.createFormBuilder()
                        .addLabeledComponent("Game directory:", game)
                        .addLabeledComponent("Start at label:", label)
                        .addLabeledComponent("Engine classpath:", classpath)
                        .getPanel();
            }
        };
    }

    @Override
    public void writeExternal(@NotNull Element element) {
        super.writeExternal(element);
        JDOMExternalizerUtil.writeField(element, "gameDirectory", gameDirectory);
        JDOMExternalizerUtil.writeField(element, "startLabel", startLabel);
        JDOMExternalizerUtil.writeField(element, "engineClasspath", engineClasspath);
    }

    @Override
    public void readExternal(@NotNull Element element) {
        super.readExternal(element);
        gameDirectory = JDOMExternalizerUtil.readField(element, "gameDirectory", "");
        startLabel = JDOMExternalizerUtil.readField(element, "startLabel", "");
        engineClasspath = JDOMExternalizerUtil.readField(element, "engineClasspath", "");
    }
}

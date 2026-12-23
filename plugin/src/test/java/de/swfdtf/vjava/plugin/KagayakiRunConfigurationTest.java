package de.swfdtf.vjava.plugin;

import com.intellij.codeInsight.daemon.GutterMark;
import com.intellij.execution.ExecutionResult;
import com.intellij.execution.actions.ConfigurationContext;
import com.intellij.execution.actions.ConfigurationFromContext;
import com.intellij.execution.configurations.JavaCommandLineState;
import com.intellij.execution.configurations.RuntimeConfigurationError;
import com.intellij.execution.executors.DefaultDebugExecutor;
import com.intellij.execution.executors.DefaultRunExecutor;
import com.intellij.execution.process.ProcessAdapter;
import com.intellij.execution.process.ProcessEvent;
import com.intellij.execution.runners.ExecutionEnvironment;
import com.intellij.execution.runners.ExecutionEnvironmentBuilder;
import com.intellij.execution.runners.ProgramRunner;
import com.intellij.openapi.util.Key;
import com.intellij.openapi.util.io.FileUtil;
import com.intellij.psi.PsiElement;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import de.swfdtf.vjava.plugin.run.KagayakiRunConfiguration;
import org.jdom.Element;
import org.jetbrains.annotations.NotNull;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Acceptance test of #5286: the gutter icon at a label yields a configuration that starts the real engine (standalone
 * and Studio entry points) at that label.
 */
public class KagayakiRunConfigurationTest extends BasePlatformTestCase {

    private static final String SCRIPT = """
            label start:
                @->{
                    System.out.println("MARKER-START");
                }<<
                "Anfang"
                return
            label kapi<caret>tel2:
                @->{
                    System.out.println("MARKER-KAPITEL2");
                }<<
                "Zwei"
                return
            """;

    public void testGutterIconsAtLabels() {
        myFixture.configureByText("main.vjava", SCRIPT);
        List<String> tooltips = myFixture.findAllGutters().stream().map(GutterMark::getTooltipText)
                .filter(t -> t != null && t.startsWith("Start game")).sorted().toList();
        assertEquals(List.of("Start game at label 'kapitel2'", "Start game at label 'start'"), tooltips);
    }

    public void testConfigurationFromLabelStartsEngineAtThatLabel() throws Exception {
        KagayakiRunConfiguration configuration = fromLabel();
        assertEquals("kapitel2", configuration.getStartLabel());
        assertEquals(KagayakiRunConfiguration.Mode.STANDALONE, configuration.getMode());

        // a game inside the engine checkout, like demo/project; the engine classpath is NOT set
        Path builds = Path.of(System.getProperty("kagayaki.root"), "build");
        Path game = Files.createTempDirectory(builds, "ide-run-test");
        try {
            Files.writeString(game.resolve("main.vjava"), SCRIPT.replace("<caret>", ""));
            Files.writeString(game.resolve("project.vjava.json"),
                    "{\"title\": \"T\", \"entryLabel\": \"start\"}");
            configuration.setGameDirectory(game.toString());
            configuration.setProgramArguments("--headless --smoke-test");
            configuration.checkConfiguration(); // needs 'gradlew installDist' in the engine

            for (KagayakiRunConfiguration.Mode mode : KagayakiRunConfiguration.Mode.values()) {
                configuration.setMode(mode);
                assertEquals(mode == KagayakiRunConfiguration.Mode.STUDIO,
                        parameters(configuration).contains("--studio"));
                String output = execute(configuration);
                assertTrue(mode + ": " + output, output.contains("MARKER-KAPITEL2"));
                assertFalse(mode + ": " + output, output.contains("MARKER-START"));
            }
            configuration.setMode(KagayakiRunConfiguration.Mode.STANDALONE);
            configuration.setStartLabel("gibtsnicht");
            String unknown = execute(configuration);
            assertTrue(unknown, unknown.contains("Unknown script label: 'gibtsnicht'"));
            // without a label the game does not jump anywhere
            configuration.setStartLabel("");
            assertFalse(execute(configuration).contains("MARKER-KAPITEL2"));
        } finally {
            FileUtil.delete(game.toFile());
        }
    }

    public void testMissingEngineBuildIsReported() throws Exception {
        KagayakiRunConfiguration configuration = fromLabel();
        configuration.setGameDirectory(Files.createTempDirectory("no-engine").toString());
        try {
            configuration.checkConfiguration();
            fail("expected an error");
        } catch (RuntimeConfigurationError e) {
            assertTrue(e.getLocalizedMessage(), e.getLocalizedMessage().contains("installDist"));
        }
    }

    public void testRunAndDebugRunnersAndPersistence() {
        KagayakiRunConfiguration configuration = fromLabel();
        assertNotNull(ProgramRunner.getRunner(DefaultRunExecutor.EXECUTOR_ID, configuration));
        assertNotNull(ProgramRunner.getRunner(DefaultDebugExecutor.EXECUTOR_ID, configuration));
        configuration.setMode(KagayakiRunConfiguration.Mode.STUDIO);
        configuration.setEngineClasspath("a.jar");
        Element element = new Element("configuration");
        configuration.writeExternal(element);
        KagayakiRunConfiguration copy = (KagayakiRunConfiguration) configuration.getFactory()
                .createTemplateConfiguration(getProject());
        copy.readExternal(element);
        assertEquals(KagayakiRunConfiguration.Mode.STUDIO, copy.getMode());
        assertEquals("kapitel2", copy.getStartLabel());
        assertEquals("a.jar", copy.getEngineClasspath());
        assertNotNull(configuration.getConfigurationEditor().getComponent());
    }

    private KagayakiRunConfiguration fromLabel() {
        myFixture.configureByText("main.vjava", SCRIPT);
        PsiElement leaf = myFixture.getFile().findElementAt(myFixture.getCaretOffset());
        List<ConfigurationFromContext> found = new ConfigurationContext(leaf).getConfigurationsFromContext();
        assertNotNull(found);
        return (KagayakiRunConfiguration) found.stream()
                .map(ConfigurationFromContext::getConfiguration)
                .filter(c -> c instanceof KagayakiRunConfiguration).findFirst().orElseThrow();
    }

    private List<String> parameters(KagayakiRunConfiguration configuration) throws Exception {
        ExecutionEnvironment environment = ExecutionEnvironmentBuilder
                .create(DefaultRunExecutor.getRunExecutorInstance(), configuration).build();
        JavaCommandLineState state = (JavaCommandLineState) configuration.getState(
                DefaultRunExecutor.getRunExecutorInstance(), environment);
        return state.getJavaParameters().getProgramParametersList().getList();
    }

    private String execute(KagayakiRunConfiguration configuration) throws Exception {
        ExecutionEnvironment environment = ExecutionEnvironmentBuilder
                .create(DefaultRunExecutor.getRunExecutorInstance(), configuration).build();
        JavaCommandLineState state = (JavaCommandLineState) configuration.getState(
                DefaultRunExecutor.getRunExecutorInstance(), environment);
        ExecutionResult result = state.execute(DefaultRunExecutor.getRunExecutorInstance(), environment.getRunner());
        StringBuilder output = new StringBuilder();
        result.getProcessHandler().addProcessListener(new ProcessAdapter() {
            @Override
            public void onTextAvailable(@NotNull ProcessEvent event, @NotNull Key outputType) {
                synchronized (output) {
                    output.append(event.getText());
                }
            }
        });
        result.getProcessHandler().startNotify();
        boolean ended = result.getProcessHandler().waitFor(60_000);
        if (!ended) {
            result.getProcessHandler().destroyProcess();
        }
        com.intellij.openapi.util.Disposer.dispose(result.getExecutionConsole());
        synchronized (output) {
            assertTrue("engine did not end: " + output, ended);
            return output.toString();
        }
    }
}

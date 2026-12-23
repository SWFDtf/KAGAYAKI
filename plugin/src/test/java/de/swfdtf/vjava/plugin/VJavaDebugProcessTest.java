package de.swfdtf.vjava.plugin;

import com.intellij.execution.RunManager;
import com.intellij.execution.executors.DefaultDebugExecutor;
import com.intellij.execution.runners.ExecutionEnvironment;
import com.intellij.execution.runners.ExecutionEnvironmentBuilder;
import com.intellij.execution.runners.ProgramRunner;
import com.intellij.openapi.util.io.FileUtil;
import com.intellij.openapi.vfs.LocalFileSystem;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.openapi.vfs.newvfs.impl.VfsRootAccess;
import com.intellij.testFramework.PlatformTestUtil;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import com.intellij.xdebugger.XDebugSession;
import com.intellij.xdebugger.XDebuggerManager;
import com.intellij.xdebugger.breakpoints.XBreakpointProperties;
import com.intellij.xdebugger.breakpoints.XBreakpointType;
import com.intellij.xdebugger.breakpoints.XLineBreakpoint;
import com.intellij.xdebugger.evaluation.XDebuggerEvaluator;
import com.intellij.xdebugger.frame.XValue;
import de.swfdtf.vjava.plugin.debug.VJavaDebugConfiguration;
import de.swfdtf.vjava.plugin.debug.VJavaDebugConfigurationType;
import de.swfdtf.vjava.plugin.debug.VJavaDebugRunner;
import de.swfdtf.vjava.plugin.debug.VJavaLineBreakpointType;
import org.jetbrains.annotations.NotNull;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Acceptance test of #5356 with the real debug adapter of the engine in its own process.
 */
public class VJavaDebugProcessTest extends BasePlatformTestCase {

    private static final String SCRIPT = """
            label start:
                $ i = 0
                jump schleife
            label schleife:
                $ i = i + 1
                "Runde"
                if i < 5:
                    jump schleife
                return
            """;
    private static final int LINE = 5; // "Runde", 0-based

    private final java.util.List<XDebugSession> sessions = new java.util.ArrayList<>();
    private Path game;

    @Override
    protected void setUp() throws Exception {
        super.setUp();
        game = Files.createTempDirectory(Path.of(System.getProperty("kagayaki.root"), "build"), "ide-debug-test")
                .toRealPath();
        VfsRootAccess.allowRootAccess(getTestRootDisposable(), game.toString());
        Files.writeString(game.resolve("main.vjava"), SCRIPT);
        Files.writeString(game.resolve("project.vjava.json"), "{\"title\": \"T\", \"entryLabel\": \"start\"}");
    }

    @Override
    protected void tearDown() throws Exception {
        try {
            var manager = XDebuggerManager.getInstance(getProject()).getBreakpointManager();
            com.intellij.openapi.application.WriteAction.runAndWait(() -> {
                for (var breakpoint : manager.getAllBreakpoints()) {
                    manager.removeBreakpoint(breakpoint);
                }
            });
            for (XDebugSession session : sessions) {
                com.intellij.openapi.util.Disposer.dispose(session.getConsoleView());
            }
            FileUtil.delete(game.toFile());
        } finally {
            super.tearDown();
        }
    }

    public void testConditionalBreakpointStopsOnlyWhenConditionHolds() throws Exception {
        breakpoint("i == 3");
        XDebugSession session = debug();
        await(session, true);
        assertEquals(LINE, session.getCurrentPosition().getLine());
        assertEquals("3", evaluate(session, "i"));
        session.resume();
        // no second stop in rounds 4 and 5: the script runs to its end
        await(session, false);
        assertTrue(session.isStopped());
    }

    public void testConditionThatNeverHoldsNeverStops() throws Exception {
        breakpoint("i > 100");
        XDebugSession session = debug();
        AtomicReference<Boolean> paused = new AtomicReference<>(false);
        PlatformTestUtil.waitWithEventsDispatching("script did not end", () -> {
            paused.compareAndSet(false, session.isPaused());
            return session.isStopped();
        }, 60);
        assertFalse(paused.get());
    }

    public void testSteppingAndVariables() throws Exception {
        breakpoint(null);
        XDebugSession session = debug();
        await(session, true);
        assertEquals("1", evaluate(session, "i"));
        assertEquals(java.util.List.of("i"), variableNames(session));
        int line = session.getCurrentPosition().getLine();
        session.stepOver(false);
        PlatformTestUtil.waitWithEventsDispatching("no step", () -> session.isPaused()
                && session.getCurrentPosition() != null && session.getCurrentPosition().getLine() != line, 30);
        session.resume();
        PlatformTestUtil.waitWithEventsDispatching("breakpoint not hit again",
                () -> session.isPaused() && session.getCurrentPosition().getLine() == LINE, 30);
        assertEquals("2", evaluate(session, "i"));
        session.stop();
        await(session, false);
    }

    @SuppressWarnings("unchecked")
    private void breakpoint(String condition) throws Exception {
        VirtualFile file = LocalFileSystem.getInstance().refreshAndFindFileByNioFile(game.resolve("main.vjava"));
        var type = (VJavaLineBreakpointType) XBreakpointType.EXTENSION_POINT_NAME.getExtensionList().stream()
                .filter(t -> t instanceof VJavaLineBreakpointType).findFirst().orElseThrow();
        assertTrue(type.canPutAt(file, LINE, getProject()));
        com.intellij.openapi.application.WriteAction.runAndWait(() -> {
            XLineBreakpoint<XBreakpointProperties<?>> breakpoint = XDebuggerManager.getInstance(getProject())
                    .getBreakpointManager().addLineBreakpoint(type, file.getUrl(), LINE, null);
            breakpoint.setCondition(condition);
        });
    }

    private XDebugSession debug() throws Exception {
        var factory = com.intellij.execution.configurations.ConfigurationTypeUtil
                .findConfigurationType(VJavaDebugConfigurationType.class).getConfigurationFactories()[0];
        var settings = RunManager.getInstance(getProject()).createConfiguration("debug", factory);
        VJavaDebugConfiguration configuration = (VJavaDebugConfiguration) settings.getConfiguration();
        configuration.setGameDirectory(game.toString());
        configuration.checkConfiguration();
        assertNotNull(ProgramRunner.getRunner(DefaultDebugExecutor.EXECUTOR_ID, configuration));
        ExecutionEnvironment environment = ExecutionEnvironmentBuilder
                .create(DefaultDebugExecutor.getDebugExecutorInstance(), configuration).build();
        XDebugSession session = VJavaDebugRunner.start(environment);
        // the IDE does this when it shows the run content, which a test does not do
        var handler = session.getDebugProcess().getProcessHandler();
        if (!handler.isStartNotified()) {
            handler.startNotify();
        }
        sessions.add(session);
        return session;
    }

    private static void await(XDebugSession session, boolean paused) {
        PlatformTestUtil.waitWithEventsDispatching(paused ? "not paused" : "not stopped",
                () -> paused ? session.isPaused() && session.getCurrentPosition() != null : session.isStopped(), 60);
    }

    private static String evaluate(XDebugSession session, String expression) {
        AtomicReference<String> result = new AtomicReference<>();
        session.getCurrentStackFrame().getEvaluator().evaluate(expression,
                new XDebuggerEvaluator.XEvaluationCallback() {
                    @Override
                    public void evaluated(@NotNull XValue value) {
                        value.computePresentation(new ValueText(result), com.intellij.xdebugger.frame.XValuePlace.TREE);
                    }

                    @Override
                    public void errorOccurred(@NotNull String errorMessage) {
                        result.set(errorMessage);
                    }
                }, session.getCurrentPosition());
        PlatformTestUtil.waitWithEventsDispatching("no value", () -> result.get() != null, 30);
        return result.get();
    }

    private static java.util.List<String> variableNames(XDebugSession session) {
        java.util.List<String> names = new java.util.ArrayList<>();
        session.getCurrentStackFrame().computeChildren(new com.intellij.xdebugger.frame.XCompositeNode() {
            @Override
            public void addChildren(@NotNull com.intellij.xdebugger.frame.XValueChildrenList children, boolean last) {
                for (int i = 0; i < children.size(); i++) {
                    names.add(children.getName(i));
                }
            }

            @Override
            public void tooManyChildren(int remaining) {
            }

            @Override
            public void setAlreadySorted(boolean alreadySorted) {
            }

            @Override
            public void setErrorMessage(@NotNull String errorMessage) {
                names.add(errorMessage);
            }

            @Override
            public void setErrorMessage(@NotNull String errorMessage,
                    com.intellij.xdebugger.frame.XDebuggerTreeNodeHyperlink link) {
                names.add(errorMessage);
            }

            @Override
            public void setMessage(@NotNull String message, javax.swing.Icon icon,
                    @NotNull com.intellij.ui.SimpleTextAttributes attributes,
                    com.intellij.xdebugger.frame.XDebuggerTreeNodeHyperlink link) {
            }
        });
        return names;
    }

    private static final class ValueText implements com.intellij.xdebugger.frame.XValueNode {

        private final AtomicReference<String> target;

        private ValueText(AtomicReference<String> target) {
            this.target = target;
        }

        @Override
        public void setPresentation(javax.swing.Icon icon, String type, @NotNull String value, boolean hasChildren) {
            target.set(value);
        }

        @Override
        public void setPresentation(javax.swing.Icon icon,
                @NotNull com.intellij.xdebugger.frame.presentation.XValuePresentation presentation,
                boolean hasChildren) {
            target.set("?");
        }

        @Override
        public void setFullValueEvaluator(
                @NotNull com.intellij.xdebugger.frame.XFullValueEvaluator fullValueEvaluator) {
        }
    }
}

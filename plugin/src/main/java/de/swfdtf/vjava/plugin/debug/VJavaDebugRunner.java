package de.swfdtf.vjava.plugin.debug;

import com.intellij.execution.ExecutionException;
import com.intellij.execution.configurations.RunProfile;
import com.intellij.execution.configurations.RunProfileState;
import com.intellij.execution.executors.DefaultDebugExecutor;
import com.intellij.execution.runners.ExecutionEnvironment;
import com.intellij.execution.runners.GenericProgramRunner;
import com.intellij.execution.ui.RunContentDescriptor;
import com.intellij.openapi.fileEditor.FileDocumentManager;
import com.intellij.xdebugger.XDebugProcess;
import com.intellij.xdebugger.XDebugProcessStarter;
import com.intellij.xdebugger.XDebugSession;
import com.intellij.xdebugger.XDebuggerManager;
import org.jetbrains.annotations.NotNull;

/**
 * "Debug" of a {@link VJavaDebugConfiguration} opens an XDebugger session ({@code #5356}).
 */
public final class VJavaDebugRunner extends GenericProgramRunner<com.intellij.execution.configurations.RunnerSettings> {

    @Override
    public @NotNull String getRunnerId() {
        return "VJavaDebugRunner";
    }

    @Override
    public boolean canRun(@NotNull String executorId, @NotNull RunProfile profile) {
        return DefaultDebugExecutor.EXECUTOR_ID.equals(executorId) && profile instanceof VJavaDebugConfiguration;
    }

    @Override
    protected RunContentDescriptor doExecute(@NotNull RunProfileState state, @NotNull ExecutionEnvironment environment)
            throws ExecutionException {
        return start(environment).getRunContentDescriptor();
    }

    /** @return the new debug session */
    public static @NotNull XDebugSession start(@NotNull ExecutionEnvironment environment) throws ExecutionException {
        FileDocumentManager.getInstance().saveAllDocuments();
        VJavaDebugConfiguration configuration = (VJavaDebugConfiguration) environment.getRunProfile();
        return XDebuggerManager.getInstance(environment.getProject())
                .startSession(environment, new XDebugProcessStarter() {
                    @Override
                    public @NotNull XDebugProcess start(@NotNull XDebugSession session) throws ExecutionException {
                        Process adapter = configuration.startAdapter();
                        return new VJavaDebugProcess(session, adapter, configuration.getGameDirectory(),
                                configuration.getStartLabel());
                    }
                });
    }
}

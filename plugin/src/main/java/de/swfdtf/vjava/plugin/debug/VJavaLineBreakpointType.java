package de.swfdtf.vjava.plugin.debug;

import com.intellij.openapi.editor.Document;
import com.intellij.openapi.fileTypes.FileType;
import com.intellij.openapi.fileTypes.PlainTextFileType;
import com.intellij.openapi.editor.EditorFactory;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.xdebugger.XExpression;
import com.intellij.xdebugger.XSourcePosition;
import com.intellij.xdebugger.breakpoints.XLineBreakpoint;
import com.intellij.xdebugger.breakpoints.XBreakpointProperties;
import com.intellij.xdebugger.breakpoints.XLineBreakpointType;
import com.intellij.xdebugger.evaluation.EvaluationMode;
import com.intellij.xdebugger.evaluation.XDebuggerEditorsProvider;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Line breakpoints in {@code .vjava} files; conditions are vJava expressions ({@code #5356}).
 */
public final class VJavaLineBreakpointType extends XLineBreakpointType<XBreakpointProperties<?>> {

    public VJavaLineBreakpointType() {
        super("vjava-line", "vjava line breakpoints");
    }

    @Override
    public boolean canPutAt(@NotNull VirtualFile file, int line, @NotNull Project project) {
        return "vjava".equals(file.getExtension());
    }

    @Override
    public @Nullable XBreakpointProperties<?> createBreakpointProperties(@NotNull VirtualFile file, int line) {
        return null;
    }

    @Override
    public @Nullable XDebuggerEditorsProvider getEditorsProvider(
            @NotNull XLineBreakpoint<XBreakpointProperties<?>> breakpoint, @NotNull Project project) {
        return EDITORS;
    }

    /** Plain text editors for conditions and watches. */
    static final XDebuggerEditorsProvider EDITORS = new XDebuggerEditorsProvider() {
        @Override
        public @NotNull FileType getFileType() {
            return PlainTextFileType.INSTANCE;
        }

        @Override
        public @NotNull Document createDocument(@NotNull Project project, @NotNull XExpression expression,
                @Nullable XSourcePosition sourcePosition, @NotNull EvaluationMode mode) {
            Document document = EditorFactory.getInstance().createDocument(expression.getExpression());
            return document;
        }
    };
}

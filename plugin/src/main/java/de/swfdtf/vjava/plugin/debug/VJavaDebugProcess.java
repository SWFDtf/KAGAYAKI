package de.swfdtf.vjava.plugin.debug;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.intellij.execution.ui.ConsoleViewContentType;
import com.intellij.icons.AllIcons;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.ReadAction;
import com.intellij.openapi.util.io.FileUtil;
import com.intellij.openapi.vfs.LocalFileSystem;
import com.intellij.openapi.vfs.VfsUtilCore;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.xdebugger.XDebugProcess;
import com.intellij.xdebugger.XDebugSession;
import com.intellij.xdebugger.XDebuggerUtil;
import com.intellij.xdebugger.XSourcePosition;
import com.intellij.xdebugger.breakpoints.XBreakpointHandler;
import com.intellij.xdebugger.breakpoints.XBreakpointProperties;
import com.intellij.xdebugger.breakpoints.XLineBreakpoint;
import com.intellij.xdebugger.evaluation.XDebuggerEditorsProvider;
import com.intellij.xdebugger.evaluation.XDebuggerEvaluator;
import com.intellij.xdebugger.frame.XCompositeNode;
import com.intellij.xdebugger.frame.XExecutionStack;
import com.intellij.xdebugger.frame.XNamedValue;
import com.intellij.xdebugger.frame.XStackFrame;
import com.intellij.xdebugger.frame.XSuspendContext;
import com.intellij.xdebugger.frame.XValue;
import com.intellij.xdebugger.frame.XValueChildrenList;
import com.intellij.xdebugger.frame.XValueNode;
import com.intellij.xdebugger.frame.XValuePlace;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * XDebugger process over the engine's debug adapter ({@code de.swfdtf.lsp.VJavaDebugAdapter}, {@code #5356}). The
 * adapter runs the script headless: dialogues advance by themselves and menus take the first option.
 */
public final class VJavaDebugProcess extends XDebugProcess {

    private final Process process;
    private final DapClient client;
    private final String gameDirectory;
    private final String startLabel;
    /** Breakpoints by file path; the value is the line the adapter placed it on (0-based). */
    private final Map<XLineBreakpoint<XBreakpointProperties<?>>, Integer> breakpoints = new LinkedHashMap<>();
    private boolean launched;

    VJavaDebugProcess(@NotNull XDebugSession session, @NotNull Process process, String gameDirectory,
            String startLabel) {
        super(session);
        this.process = process;
        this.gameDirectory = gameDirectory;
        this.startLabel = startLabel;
        // the platform must not see the process: stdout carries the protocol and is read by the client only
        this.client = new DapClient(process.getInputStream(), process.getOutputStream());
    }

    @Override
    public void sessionInitialized() {
        client.listen(this::onEvent, () -> {
        });
        ApplicationManager.getApplication().executeOnPooledThread(() -> {
            client.request("initialize", new JsonObject()).thenCompose(r -> {
                JsonObject launch = new JsonObject();
                launch.addProperty("program", gameDirectory);
                if (!startLabel.isBlank()) {
                    launch.addProperty("entryLabel", startLabel);
                }
                return client.request("launch", launch);
            }).thenCompose(response -> {
                if (!response.get("success").getAsBoolean()) {
                    return CompletableFuture.failedFuture(
                            new IllegalStateException(response.get("message").getAsString()));
                }
                List<CompletableFuture<?>> placed = new ArrayList<>();
                synchronized (breakpoints) {
                    launched = true;
                    Set<String> files = new LinkedHashSet<>();
                    breakpoints.keySet().forEach(b -> files.add(path(b)));
                    files.forEach(f -> placed.add(send(f)));
                }
                return CompletableFuture.allOf(placed.toArray(CompletableFuture[]::new));
            }).thenCompose(v -> client.request("configurationDone", null)).whenComplete((r, error) -> {
                if (error != null) {
                    getSession().reportError("vjava debugger: " + error.getMessage());
                    getSession().stop();
                }
            });
        });
    }

    /** The absolute path; the presentable path of a breakpoint is relative to the project. */
    private static String path(XLineBreakpoint<?> breakpoint) {
        return FileUtil.toSystemDependentName(VfsUtilCore.urlToPath(breakpoint.getFileUrl()));
    }

    /** Sends all breakpoints of one file, as the protocol replaces them per source. */
    private CompletableFuture<?> send(String path) {
        List<XLineBreakpoint<XBreakpointProperties<?>>> inFile = new ArrayList<>();
        JsonArray wanted = new JsonArray();
        for (XLineBreakpoint<XBreakpointProperties<?>> breakpoint : breakpoints.keySet()) {
            if (!path(breakpoint).equals(path)) {
                continue;
            }
            inFile.add(breakpoint);
            JsonObject one = new JsonObject();
            one.addProperty("line", breakpoint.getLine() + 1);
            if (breakpoint.getConditionExpression() != null) {
                one.addProperty("condition", breakpoint.getConditionExpression().getExpression());
            }
            wanted.add(one);
        }
        JsonObject source = new JsonObject();
        source.addProperty("path", path);
        JsonObject arguments = new JsonObject();
        arguments.add("source", source);
        arguments.add("breakpoints", wanted);
        return client.request("setBreakpoints", arguments).thenAccept(response -> {
            if (!response.get("success").getAsBoolean()) {
                return;
            }
            JsonArray placed = response.getAsJsonObject("body").getAsJsonArray("breakpoints");
            for (int i = 0; i < placed.size() && i < inFile.size(); i++) {
                JsonObject result = placed.get(i).getAsJsonObject();
                if (result.get("verified").getAsBoolean()) {
                    synchronized (breakpoints) {
                        breakpoints.replace(inFile.get(i), result.get("line").getAsInt() - 1);
                    }
                    getSession().setBreakpointVerified(inFile.get(i));
                } else {
                    getSession().setBreakpointInvalid(inFile.get(i), result.get("message").getAsString());
                }
            }
        });
    }

    private void onEvent(JsonObject event) {
        switch (event.get("event").getAsString()) {
            case "stopped" -> onStopped(event.getAsJsonObject("body").get("reason").getAsString());
            case "output" -> getSession().getConsoleView().print(
                    event.getAsJsonObject("body").get("output").getAsString(), ConsoleViewContentType.NORMAL_OUTPUT);
            case "terminated" -> ApplicationManager.getApplication().invokeLater(() -> getSession().stop());
            default -> {
            }
        }
    }

    private void onStopped(String reason) {
        // the adapter only hands out variables of a scope that was requested before
        CompletableFuture<XValueChildrenList> globals =
                client.request("scopes", new JsonObject()).thenCompose(r -> variables(1));
        client.request("stackTrace", new JsonObject()).thenCombine(globals, (stack, variables) -> {
            List<Frame> frames = new ArrayList<>();
            for (JsonElement element : stack.getAsJsonObject("body").getAsJsonArray("stackFrames")) {
                frames.add(new Frame(element.getAsJsonObject(), frames.isEmpty() ? variables : null));
            }
            return frames;
        }).thenAccept(frames -> {
            XSuspendContext context = context(frames);
            XLineBreakpoint<XBreakpointProperties<?>> hit = reason.equals("breakpoint") && !frames.isEmpty()
                    ? breakpointAt(frames.get(0)) : null;
            if (hit == null) {
                getSession().positionReached(context);
            } else if (!getSession().breakpointReached(hit, null, context)) {
                resume(context);
            }
        });
    }

    private XLineBreakpoint<XBreakpointProperties<?>> breakpointAt(Frame frame) {
        synchronized (breakpoints) {
            return breakpoints.entrySet().stream()
                    .filter(e -> e.getValue() == frame.line && path(e.getKey()).equals(frame.path))
                    .map(Map.Entry::getKey).findFirst().orElse(null);
        }
    }

    private CompletableFuture<XValueChildrenList> variables(int reference) {
        JsonObject arguments = new JsonObject();
        arguments.addProperty("variablesReference", reference);
        return client.request("variables", arguments).thenApply(response -> {
            XValueChildrenList list = new XValueChildrenList();
            for (JsonElement element : response.getAsJsonObject("body").getAsJsonArray("variables")) {
                JsonObject variable = element.getAsJsonObject();
                list.add(new Value(variable.get("name").getAsString(), variable.get("value").getAsString(),
                        variable.get("type").getAsString(), variable.get("variablesReference").getAsInt()));
            }
            return list;
        });
    }

    private static XSuspendContext context(List<Frame> frames) {
        XExecutionStack stack = new XExecutionStack("vjava script") {
            @Override
            public @Nullable XStackFrame getTopFrame() {
                return frames.isEmpty() ? null : frames.get(0);
            }

            @Override
            public void computeStackFrames(int first, XStackFrameContainer container) {
                container.addStackFrames(frames.subList(Math.min(first, frames.size()), frames.size()), true);
            }
        };
        return new XSuspendContext() {
            @Override
            public @Nullable XExecutionStack getActiveExecutionStack() {
                return stack;
            }
        };
    }

    /** A script frame. */
    private final class Frame extends XStackFrame {

        private final String name;
        private final String path;
        private final int line;
        private final XValueChildrenList variables;

        Frame(JsonObject frame, XValueChildrenList variables) {
            this.name = frame.get("name").getAsString();
            this.path = frame.has("source") ? frame.getAsJsonObject("source").get("path").getAsString() : "";
            this.line = frame.get("line").getAsInt() - 1;
            this.variables = variables;
        }

        @Override
        public @Nullable XSourcePosition getSourcePosition() {
            VirtualFile file = LocalFileSystem.getInstance().findFileByPath(path);
            return file == null ? null
                    : ReadAction.compute(() -> XDebuggerUtil.getInstance().createPosition(file, line));
        }

        @Override
        public void customizePresentation(@NotNull com.intellij.ui.ColoredTextContainer component) {
            component.append(name + ":" + (line + 1), com.intellij.ui.SimpleTextAttributes.REGULAR_ATTRIBUTES);
        }

        @Override
        public void computeChildren(@NotNull XCompositeNode node) {
            node.addChildren(variables == null ? new XValueChildrenList() : variables, true);
        }

        @Override
        public XDebuggerEvaluator getEvaluator() {
            return new XDebuggerEvaluator() {
                @Override
                public void evaluate(@NotNull String expression, @NotNull XEvaluationCallback callback,
                        @Nullable XSourcePosition position) {
                    JsonObject arguments = new JsonObject();
                    arguments.addProperty("expression", expression);
                    client.request("evaluate", arguments).thenAccept(response -> {
                        if (!response.get("success").getAsBoolean()) {
                            callback.errorOccurred(response.get("message").getAsString());
                            return;
                        }
                        JsonObject body = response.getAsJsonObject("body");
                        callback.evaluated(new Value(expression, body.get("result").getAsString(), null,
                                body.get("variablesReference").getAsInt()));
                    });
                }
            };
        }
    }

    /** A variable; lists and maps have children. */
    private final class Value extends XNamedValue {

        private final String value;
        private final String type;
        private final int reference;

        Value(String name, String value, String type, int reference) {
            super(name);
            this.value = value;
            this.type = type;
            this.reference = reference;
        }

        @Override
        public void computePresentation(@NotNull XValueNode node, @NotNull XValuePlace place) {
            node.setPresentation(AllIcons.Nodes.Variable, type, value, reference > 0);
        }

        @Override
        public void computeChildren(@NotNull XCompositeNode node) {
            variables(reference).thenAccept(children -> node.addChildren(children, true));
        }
    }

    @Override
    public XBreakpointHandler<?> @NotNull [] getBreakpointHandlers() {
        return new XBreakpointHandler<?>[] {
                new XBreakpointHandler<XLineBreakpoint<XBreakpointProperties<?>>>(VJavaLineBreakpointType.class) {
                    @Override
                    public void registerBreakpoint(@NotNull XLineBreakpoint<XBreakpointProperties<?>> breakpoint) {
                        synchronized (breakpoints) {
                            breakpoints.put(breakpoint, breakpoint.getLine());
                            if (launched) {
                                send(path(breakpoint));
                            }
                        }
                    }

                    @Override
                    public void unregisterBreakpoint(@NotNull XLineBreakpoint<XBreakpointProperties<?>> breakpoint,
                            boolean temporary) {
                        synchronized (breakpoints) {
                            breakpoints.remove(breakpoint);
                            if (launched) {
                                send(path(breakpoint));
                            }
                        }
                    }
                }};
    }

    @Override
    public @NotNull XDebuggerEditorsProvider getEditorsProvider() {
        return VJavaLineBreakpointType.EDITORS;
    }

    @Override
    public void startStepOver(@Nullable XSuspendContext context) {
        client.request("next", new JsonObject());
    }

    @Override
    public void startStepInto(@Nullable XSuspendContext context) {
        client.request("stepIn", new JsonObject());
    }

    @Override
    public void startStepOut(@Nullable XSuspendContext context) {
        client.request("stepOut", new JsonObject());
    }

    @Override
    public void resume(@Nullable XSuspendContext context) {
        client.request("continue", new JsonObject());
    }

    @Override
    public void stop() {
        client.request("disconnect", new JsonObject());
        process.destroy();
    }
}

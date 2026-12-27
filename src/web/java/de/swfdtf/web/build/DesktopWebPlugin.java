package de.swfdtf.web.build;

import de.swfdtf.web.desk.Compat;
import org.teavm.model.BasicBlock;
import org.teavm.model.ClassHolder;
import org.teavm.model.ClassHolderTransformer;
import org.teavm.model.ClassHolderTransformerContext;
import org.teavm.model.ElementModifier;
import org.teavm.model.Instruction;
import org.teavm.model.MethodHolder;
import org.teavm.model.MethodReference;
import org.teavm.model.ValueType;
import org.teavm.model.Variable;
import org.teavm.model.emit.ProgramEmitter;
import org.teavm.model.instructions.InvocationType;
import org.teavm.model.instructions.InvokeInstruction;
import org.teavm.vm.spi.TeaVMHost;
import org.teavm.vm.spi.TeaVMPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * TeaVM-SPI, nur für die Desktop-Oberfläche: legt Teile still, die es im Browser nicht gibt, und lenkt Aufrufe
 * fehlender JDK-Methoden auf {@link Compat} um (wie {@code experiments/android-native}).
 */
public final class DesktopWebPlugin implements TeaVMPlugin, ClassHolderTransformer {

    private static final String ALL = "*";

    // Klassen, deren Gson-Aufrufe über das zur Build-Zeit erzeugte Schema laufen.
    private static final Set<String> BOUND = Set.of("de.swfdtf.state.SaveManager",
            "de.swfdtf.state.PreferencesState");

    // Klasse -> Methoden, die nichts tun und null/0 liefern.
    private static final Map<String, Set<String>> STUBS = Map.ofEntries(
            Map.entry("de.swfdtf.audio.OggVorbisStream", Set.of(ALL)),
            Map.entry("de.swfdtf.audio.TextToSpeechService", Set.of("startWorker", "runSpeechProcess")),
            Map.entry("de.swfdtf.core.NativeResourceLeakDetector",
                    Set.of("captureStackTrace", "trackDirectBuffer", "releaseDirectBuffer")),
            Map.entry("de.swfdtf.core.ShaderBinaryCache", Set.of("discardOtherDrivers", "sha256", "write")),
            Map.entry("de.swfdtf.core.ShaderBinaryCache$GlBackend",
                    Set.of("driverFingerprint", "supportsBinaries", "retrieve", "load")),
            Map.entry("de.swfdtf.core.InputManager", Set.of("pollGamepads", "setCursorCaptured")),
            Map.entry("de.swfdtf.graphics.GlfwWindow", Set.of("makeCurrent")),
            Map.entry("de.swfdtf.graphics.VfxGlSupport", Set.of("program", "floatTexture")),
            Map.entry("de.swfdtf.graphics.UiOverdrawHeatmapPass", Set.of("begin")),
            Map.entry("de.swfdtf.parser.CompiledGameJar", Set.of("blocks")),
            Map.entry("de.swfdtf.parser.PrecompiledGame", Set.of("load", "install")),
            Map.entry("de.swfdtf.parser.GameCode", Set.of("load")),
            Map.entry("de.swfdtf.state.ReflectionAccess", Set.of("tryOpen")),
            Map.entry("de.swfdtf.state.RevertableMap", Set.of("tryCloneSerializable")),
            Map.entry("de.swfdtf.state.PersistentState", Set.of("fsyncFile")),
            Map.entry("de.swfdtf.state.SaveManager", Set.of("fsyncFile")),
            Map.entry("de.swfdtf.state.SaveManager$1", Set.of("<init>")),
            Map.entry("de.swfdtf.state.SaveManager$2", Set.of("<init>")),
            Map.entry("de.swfdtf.ui.BubbleDialogueScreen", Set.of("savePresetsToDisk")),
            Map.entry("de.swfdtf.ui.BubbleDialogueScreen$1", Set.of("<init>")),
            Map.entry("de.swfdtf.state.FieldValidatorChain", Set.of("validate")),
            Map.entry("de.swfdtf.graphics.TextureManager", Set.of("preloadAsync")),
            Map.entry("de.swfdtf.state.PreferencesState", Set.of("fsyncFile")),
            Map.entry("de.swfdtf.state.SaveValueCodec", Set.of("decodeCustomObject", "buildConstructorCandidate",
                    "instantiateByParameterNames", "instantiateRecord")),
            Map.entry("de.swfdtf.state.UiViewStateSerializer$1", Set.of("<init>")),
            Map.entry("de.swfdtf.state.UiViewStateSerializer", Set.of("flush")),
            Map.entry("de.swfdtf.ui.CrashRecoveryPromptScreen", Set.of("markRunning")),
            Map.entry("de.swfdtf.ui.InGameBugReportModal", Set.of("saveReport")),
            Map.entry("de.swfdtf.ui.GameRuntimeCoordinator", Set.of("startHotPatch", "handleStage3dDebug")),
            Map.entry("de.swfdtf.ui.MenusModsAudio", Set.of("powerBadge")),
            Map.entry("de.swfdtf.ui.PhotosensitiveSafetyPass", Set.of("apply")));

    /** Vom SPI aufgerufen. */
    public DesktopWebPlugin() {
    }

    @Override
    public void install(TeaVMHost host) {
        if (Boolean.getBoolean(WebSubstitutionPolicy.DESKTOP)) {
            host.add(this);
        }
    }

    @Override
    public void transformClass(ClassHolder cls, ClassHolderTransformerContext context) {
        String name = cls.getName();
        // Mikrofonaufnahme gibt es im Browser nicht.
        boolean capture = name.equals("org.lwjgl.openal.ALC11");
        Set<String> stubs = capture ? Set.of(ALL) : STUBS.getOrDefault(name, Set.of());
        for (MethodHolder method : cls.getMethods().toArray(MethodHolder[]::new)) {
            if (stubs.contains(ALL) && !"<init>".equals(method.getName()) || stubs.contains(method.getName())) {
                stub(method, context);
            } else if (name.startsWith("de.swfdtf.") && !name.startsWith("de.swfdtf.web.")
                    && method.getProgram() != null) {
                redirect(name, method);
            }
        }
    }

    private static void stub(MethodHolder method, ClassHolderTransformerContext context) {
        if (method.hasModifier(ElementModifier.ABSTRACT)) {
            return;
        }
        method.getModifiers().remove(ElementModifier.NATIVE);
        ProgramEmitter emitter = ProgramEmitter.create(method, context.getHierarchy());
        ValueType result = method.getResultType();
        if (result == ValueType.VOID) {
            emitter.exit();
        } else if (result instanceof ValueType.Primitive primitive) {
            switch (primitive.getKind()) {
                case LONG -> emitter.constant(0L).returnValue();
                case FLOAT -> emitter.constant(0f).returnValue();
                case DOUBLE -> emitter.constant(0d).returnValue();
                default -> emitter.constant(0).returnValue();
            }
        } else {
            emitter.constantNull(result).returnValue();
        }
    }

    private static void redirect(String owner, MethodHolder method) {
        for (BasicBlock block : method.getProgram().getBasicBlocks()) {
            for (Instruction instruction : block) {
                if (instruction instanceof InvokeInstruction call) {
                    MethodReference target = replacement(owner, call.getMethod());
                    if (target != null) {
                        List<Variable> arguments = new ArrayList<>();
                        if (call.getInstance() != null) {
                            arguments.add(call.getInstance());
                        }
                        arguments.addAll(call.getArguments());
                        call.setInstance(null);
                        call.setType(InvocationType.SPECIAL);
                        call.setArguments(arguments.toArray(Variable[]::new));
                        call.setMethod(target);
                    }
                }
            }
        }
    }

    private static MethodReference replacement(String owner, MethodReference call) {
        String key = call.getClassName() + "." + call.getName();
        return switch (key) {
            case "java.lang.Class.isRecord" -> compat("isRecord", Class.class, boolean.class);
            case "java.text.Bidi.requiresBidi" -> compat("requiresBidi", char[].class, int.class, int.class,
                    boolean.class);
            case "java.lang.Class.isAnonymousClass" -> compat("isAnonymousClass", Class.class, boolean.class);
            case "java.lang.Thread.isVirtual" -> compat("isVirtual", Thread.class, boolean.class);
            case "java.lang.Thread.onSpinWait" -> compat("onSpinWait", void.class);
            case "java.util.regex.Matcher.appendReplacement" -> compat("appendReplacement",
                    java.util.regex.Matcher.class, StringBuilder.class, String.class, java.util.regex.Matcher.class);
            case "java.util.regex.Matcher.appendTail" -> compat("appendTail", java.util.regex.Matcher.class,
                    StringBuilder.class, StringBuilder.class);
            case "java.util.concurrent.ConcurrentHashMap.newKeySet" -> compat("newKeySet", java.util.Set.class);
            case "java.util.concurrent.Executors.newFixedThreadPool" -> compat("pool", int.class,
                    java.util.concurrent.ThreadFactory.class, java.util.concurrent.ExecutorService.class);
            case "java.util.concurrent.CompletableFuture.join" -> compat("join",
                    java.util.concurrent.CompletableFuture.class, Object.class);
            case "java.nio.file.Files.createDirectories" -> compat("createDirectories", java.nio.file.Path.class,
                    java.nio.file.attribute.FileAttribute[].class, java.nio.file.Path.class);
            case "java.nio.file.Files.readString" -> call.parameterCount() == 2
                    ? compat("readString", java.nio.file.Path.class, java.nio.charset.Charset.class, String.class)
                    : compat("readString", java.nio.file.Path.class, String.class);
            case "com.google.gson.Gson.fromJson" -> call.parameterCount() == 2
                    ? gson(owner, call, BOUND.contains(owner) ? "bound"
                            : "de.swfdtf.core.ProjectDescriptor".equals(owner)
                                    && call.parameterType(0).isObject("java.io.Reader") ? "descriptor" : "unreadable")
                    : null;
            case "com.google.gson.Gson.toJsonTree" -> BOUND.contains(owner) ? gson(owner, call, "toJsonTree") : null;
            case "com.google.gson.Gson.toJson" -> "de.swfdtf.state.PreferencesState".equals(owner)
                    ? gson(owner, call, "toJson") : null;
            case "de.swfdtf.state.SaveManager.encodeRgbaToPng" -> call.parameterCount() == 4
                    ? compat("encodePng", int.class, int.class, byte[].class, boolean.class, byte[].class) : null;
            case "de.swfdtf.state.SaveValueCodec.decodeCustomObject" -> compat("decodeCustomObject",
                    com.google.gson.JsonObject.class, ClassLoader.class, Object.class);
            default -> null;
        };
    }

    // Gson-Databinding übersetzt TeaVM nicht: Projektbeschreibung und Spielstände haben eigene Leser.
    private static MethodReference gson(String owner, MethodReference call, String name) {
        ValueType[] signature = call.getSignature();
        ValueType[] target = new ValueType[signature.length + 1];
        target[0] = ValueType.object("com.google.gson.Gson");
        System.arraycopy(signature, 0, target, 1, signature.length);
        return new MethodReference(Compat.class.getName(), name, target);
    }

    private static MethodReference compat(String name, Class<?>... signature) {
        return new MethodReference(Compat.class, name, signature);
    }
}

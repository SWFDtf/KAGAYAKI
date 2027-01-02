package de.swfdtf.parser;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineEvent;
import de.swfdtf.core.EngineEventBus;
import de.swfdtf.core.EngineVersion;
import de.swfdtf.core.EventSubscription;
import de.swfdtf.graphics.ObjectMotionController;
import de.swfdtf.graphics.SceneController;
import de.swfdtf.graphics.SceneGraph;
import de.swfdtf.graphics.TextTagParser;
import de.swfdtf.math.Rect2f;
import de.swfdtf.math.ScreenShake;
import de.swfdtf.math.Transform2D;
import de.swfdtf.state.IcuMessageFormatter;
import de.swfdtf.state.LocalizationManager;
import de.swfdtf.state.PersistentAccess;
import de.swfdtf.state.SaveSlotData;
import de.swfdtf.state.SimplePersistentAccess;
import de.swfdtf.state.SimpleStateStore;
import de.swfdtf.state.StateStore;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Non-blocking state-machine interpreter executing a compiled {@link VJavaAst.ProjectAst}.
 *
 * <p>Drives visual novel progression frame-by-frame on the engine update loop without blocking
 * the render thread. Coordinates {@link StateStore}, {@link PersistentAccess}, {@link EngineAPI},
 * {@link SceneController}, {@link JavaBlockCompiler}, {@link ConditionEvaluator}, and optional
 * {@link AudioBridge} and checkpoint hooks for deterministic rollback (M4).</p>
 */
public final class ScriptRuntime {

    private static final int MAX_CONSECUTIVE_STEPS = 100_000;
    private static final int DEFAULT_MAX_LOOP_ITERATIONS = 1_000;

    /**
     * Named custom event dispatched through {@link EngineEventBus} for {@code on_event} script hooks.
     *
     * @param name    event identifier matched against {@code on_event "<name>"}
     * @param payload optional event payload map
     */
    public record ScriptNamedEvent(String name, Map<String, Object> payload) implements EngineEvent {
        /** Normalizes null payload maps to an empty immutable map. */
        public ScriptNamedEvent {
            Objects.requireNonNull(name, "name must not be null");
            payload = payload != null ? Collections.unmodifiableMap(new LinkedHashMap<>(payload)) : Map.of();
        }
    }

    private static final class ScheduledTimer {
        private double remainingSeconds;
        private final boolean callAction;
        private final String targetLabel;

        private ScheduledTimer(double remainingSeconds, boolean callAction, String targetLabel) {
            this.remainingSeconds = remainingSeconds;
            this.callAction = callAction;
            this.targetLabel = targetLabel;
        }
    }

    private static final class CutsceneCoroutine {
        private final List<VJavaAst.Statement> statements;
        private int index = 0;
        private double waitSeconds = 0.0;

        private CutsceneCoroutine(List<VJavaAst.Statement> statements) {
            this.statements = statements;
        }
    }

    private static final class EventListenerBinding {
        private final String eventName;
        private final boolean callAction;
        private final String targetLabel;

        private EventListenerBinding(String eventName, boolean callAction, String targetLabel) {
            this.eventName = eventName;
            this.callAction = callAction;
            this.targetLabel = targetLabel;
        }
    }

    /**
     * Execution states of the {@link ScriptRuntime} state machine.
     */
    public enum Status {
        /** Runtime initialized or ready to advance to the next statement. */
        READY,
        /** Paused on a dialogue line awaiting {@link #advance()}. */
        WAITING_DIALOGUE,
        /** Paused on a choice menu awaiting {@link #choose(int)} or timeout. */
        WAITING_MENU,
        /** Paused on a text input prompt awaiting {@link #submitInput(String)}. */
        WAITING_INPUT,
        /** Paused on a timed or click-skipped {@code pause} statement. */
        PAUSING,
        /** Script execution reached top-level {@code return} or end of entry label. */
        ENDED,
        /** Waiting while the player walks the 3D stage ({@code explore3d}). */
        EXPLORING
    }

    /**
     * Active dialogue line presented by the runtime during {@link Status#WAITING_DIALOGUE}.
     *
     * @param lineId           canonical deterministic line identifier for read-tracking
     * @param speakerId        character ID (nullable for narrator lines)
     * @param speakerName      resolved speaker display name (nullable for narrator lines)
     * @param speakerColorHex  optional speaker hex color (nullable)
     * @param rawText          uninterpolated raw VN text
     * @param interpolatedText text after {@code [variable]} interpolation
     * @param voicePath        optional voice file path queued right before this line
     * @param transitionExpr   optional inline {@code with <transition>} expression
     * @param alreadyRead      whether {@code persistent.isLineRead(lineId)} was already {@code true} prior to display
     * @param nvlMode          whether NVL cumulative mode is active
     */
    public record DialoguePrompt(
            String lineId,
            String speakerId,
            String speakerName,
            String speakerColorHex,
            String rawText,
            String interpolatedText,
            String voicePath,
            String transitionExpr,
            boolean alreadyRead,
            boolean nvlMode
    ) {
    }

    /**
     * Evaluated menu choice option presented during {@link Status#WAITING_MENU}.
     *
     * @param index     0-based option index passed to {@link #choose(int)}
     * @param text      interpolated choice label
     * @param enabled   whether the option can be selected
     * @param visible   whether the option should be rendered in the choice list
     * @param astChoice underlying AST choice node
     */
    public record ChoiceOption(
            int index,
            String text,
            boolean enabled,
            boolean visible,
            VJavaAst.MenuChoice astChoice
    ) {
    }

    /**
     * Active menu prompt presented during {@link Status#WAITING_MENU}.
     *
     * @param caption          optional interpolated menu caption
     * @param timeoutSeconds   configured timeout duration in seconds (nullable)
     * @param remainingSeconds remaining seconds before timeout auto-jump
     * @param options          evaluated choice options
     */
    public record MenuPrompt(
            String caption,
            Double timeoutSeconds,
            double remainingSeconds,
            List<ChoiceOption> options
    ) {
        /** Normalizes null option list to an empty immutable list. */
        public MenuPrompt {
            options = options != null ? List.copyOf(options) : List.of();
        }
    }

    /**
     * Active text input prompt presented during {@link Status#WAITING_INPUT}.
     *
     * @param targetVar    target {@link StateStore} variable key
     * @param prompt       interpolated user prompt text
     * @param defaultValue interpolated default input text
     * @param allowChars   optional whitelist of allowed characters (nullable/empty allows all)
     * @param maxLength    maximum allowed string length ({@code <= 0} means unlimited)
     */
    public record InputPrompt(
            String targetVar,
            String prompt,
            String defaultValue,
            String allowChars,
            int maxLength
    ) {
    }

    /**
     * Decoupled hook invoked by {@code preload chapter "..."} and {@code preload asset "..."}; implementations
     * load the named assets into the cache in the background and must return without blocking.
     */
    public interface PreloadHandler {
        /**
         * Starts background loading of all assets a chapter (label) needs.
         *
         * @param chapter chapter label name
         */
        void preloadChapter(String chapter);

        /**
         * Starts background loading of a single asset.
         *
         * @param assetPath asset path or key
         */
        void preloadAsset(String assetPath);
    }

    /**
     * Decoupled audio hook invoked when {@code play}, {@code queue}, {@code stop}, or {@code voice}
     * statements execute.
     */
    public interface AudioBridge {
        /**
         * Starts playback on an audio channel.
         *
         * @param ch     channel name
         * @param path   audio asset path
         * @param loop   whether playback loops
         * @param fadeIn fade-in duration in seconds
         * @param vol    target volume multiplier
         */
        void play(String ch, String path, boolean loop, double fadeIn, double vol);

        /**
         * Appends audio asset paths to a channel queue.
         *
         * @param ch    channel name
         * @param paths ordered asset paths
         */
        void queue(String ch, List<String> paths);

        /**
         * Stops playback on an audio channel.
         *
         * @param ch      channel name
         * @param fadeOut fade-out duration in seconds
         */
        void stop(String ch, double fadeOut);

        /**
         * Triggers voice playback for the next dialogue line.
         *
         * @param path voice audio asset path
         */
        void voice(String path);

        /**
         * Starts playback on an audio channel with a seamless {@code loop_start_sec} offset.
         *
         * @param ch               channel name
         * @param path             audio asset path
         * @param loop             whether playback loops
         * @param fadeIn           fade-in duration in seconds
         * @param vol              target volume multiplier
         * @param loopStartSeconds loop restart offset in seconds
         */
        default void play(
                String ch,
                String path,
                boolean loop,
                double fadeIn,
                double vol,
                double loopStartSeconds
        ) {
            play(ch, path, loop, fadeIn, vol);
        }

        /**
         * Starts playback with a pitch factor and a low-pass filter ({@code #2197}).
         *
         * @param ch               channel name
         * @param path             audio asset path
         * @param loop             whether playback loops
         * @param fadeIn           fade-in duration in seconds
         * @param vol              target volume multiplier
         * @param loopStartSeconds loop restart offset in seconds
         * @param pitch            pitch factor
         * @param lowPassHz        cutoff in Hz, {@code 0} for none
         */
        default void playShaped(String ch, String path, boolean loop, double fadeIn, double vol,
                double loopStartSeconds, double pitch, double lowPassHz) {
            play(ch, path, loop, fadeIn, vol, loopStartSeconds);
        }

        /**
         * Returns the active voice track asset path if voice playback is currently active.
         *
         * @return active voice asset path, or {@code null}
         */
        default String getActiveVoiceAssetPath() {
            return null;
        }

        /**
         * Returns the active voice track playback position in seconds.
         *
         * @return active voice playback offset in seconds
         */
        default double getActiveVoicePlaybackSeconds() {
            return 0.0;
        }

        /**
         * Resumes voice playback at {@code offsetSeconds} after loading a saved bookmark.
         *
         * @param assetPath     voice asset path
         * @param offsetSeconds target playback position in seconds
         */
        default void resumeVoiceAt(String assetPath, double offsetSeconds) {
        }

        /**
         * Captures an opaque snapshot of active audio channels for deterministic rollback.
         *
         * @return opaque channel snapshot object, or {@code null}
         */
        default Object captureAudioSnapshot() {
            return null;
        }

        /**
         * Restores previously captured audio channel state after a rollback or snapshot restore.
         *
         * @param snapshot opaque channel snapshot produced by {@link #captureAudioSnapshot()}
         */
        default void restoreAudioSnapshot(Object snapshot) {
        }

        /**
         * Blendet die Bus-Lautstärken eines {@code audio_snapshot} ein ({@code #2105}). Busse, die nicht
         * genannt sind, kehren auf 0 dB zurück.
         *
         * @param gainsDb Bus (Kanalname oder {@code master}) → Pegel in dB
         * @param seconds Überblendzeit
         */
        default void applySnapshot(Map<String, Double> gainsDb, double seconds) {
        }
    }

    /**
     * Recorded audio command emitted during script execution (useful for diagnostics and testing).
     *
     * @param action      command name ({@code "play"}, {@code "queue"}, {@code "stop"}, {@code "voice"})
     * @param channel     audio channel (e.g., {@code "music"}, {@code "sound"}, {@code "voice"})
     * @param assetPath   primary asset path (nullable for {@code stop}/{@code queue})
     * @param queuedPaths queued asset paths (for {@code queue})
     * @param loop        loop flag (for {@code play})
     * @param fadeSeconds fade-in or fade-out duration in seconds
     * @param volume      playback volume multiplier
     */
    public record AudioEvent(
            String action,
            String channel,
            String assetPath,
            List<String> queuedPaths,
            boolean loop,
            double fadeSeconds,
            double volume
    ) {
        /** Normalizes null queued path lists to an empty immutable list. */
        public AudioEvent {
            queuedPaths = queuedPaths != null ? List.copyOf(queuedPaths) : List.of();
        }
    }

    /**
     * Call or nested block stack frame captured for subroutine returns and M4 deterministic rollback.
     *
     * @param labelName       enclosing label name
     * @param statementIndex  next statement index to resume within {@code statements}
     * @param statements      statement list of the enclosing context
     * @param childStatements nested block statements entered from this frame (for {@code if}/{@code menu})
     * @param isCallBoundary  {@code true} for {@code call} frames, {@code false} for nested block frames
     */
    public record StackFrame(
            String labelName,
            int statementIndex,
            List<VJavaAst.Statement> statements,
            List<VJavaAst.Statement> childStatements,
            boolean isCallBoundary
    ) {
        /** Normalizes null statement lists to empty immutable lists. */
        public StackFrame {
            statements = statements != null ? List.copyOf(statements) : List.of();
            childStatements = childStatements != null ? List.copyOf(childStatements) : List.of();
        }

        /**
         * Convenience constructor for subroutine call frames.
         *
         * @param labelName      caller label name
         * @param statementIndex resume statement index
         */
        public StackFrame(String labelName, int statementIndex) {
            this(labelName, statementIndex, List.of(), List.of(), true);
        }
    }

    /**
     * Stand einer laufenden {@code repeat}- oder {@code while}-Schleife.
     *
     * @param condition  Bedingung der {@code while}-Schleife, {@code null} bei {@code repeat}
     * @param remaining  restliche {@code repeat}-Durchläufe
     * @param iterations bisherige Durchläufe
     */
    public record LoopState(String condition, int remaining, int iterations) {
    }

    /**
     * Immutable execution state snapshot used for deterministic M4 rollback and save/load restoration.
     *
     * @param currentLabel    currently active label name
     * @param statementIndex  current statement index within active block
     * @param callStack       immutable copy of active stack frames
     * @param status          runtime status at snapshot time
     * @param activeDialogue  active dialogue prompt (nullable)
     * @param activeMenu      active menu prompt (nullable)
     * @param activeInput     active input prompt (nullable)
     * @param nvlMode         whether NVL mode is enabled
     * @param nvlLines        immutable list of accumulated NVL lines
     * @param activeVoicePath pending or active voice path (nullable)
     * @param stageSnapshot   captured {@link SceneController} stage snapshot
     * @param audioSnapshot   optional captured audio channels snapshot (nullable)
     * @param loops           laufende Schleifen je Stapeltiefe
     * @param stage3d           3D stage state (nullable)
     */
    public record ExecutionSnapshot(
            String currentLabel,
            int statementIndex,
            List<StackFrame> callStack,
            Status status,
            DialoguePrompt activeDialogue,
            MenuPrompt activeMenu,
            InputPrompt activeInput,
            boolean nvlMode,
            List<String> nvlLines,
            String activeVoicePath,
            SceneController.StageSnapshot stageSnapshot,
            Object audioSnapshot,
            Map<Integer, LoopState> loops,
            de.swfdtf.graphics.stage3d.Stage3DSnapshot stage3d
    ) {
        /**
         * Backwards-compatible constructor without 3D stage state (restoring leaves the stage as it is).
         *
         * @param currentLabel see record component
         * @param statementIndex see record component
         * @param callStack see record component
         * @param status see record component
         * @param activeDialogue see record component
         * @param activeMenu see record component
         * @param activeInput see record component
         * @param nvlMode see record component
         * @param nvlLines see record component
         * @param activeVoicePath see record component
         * @param stageSnapshot see record component
         * @param audioSnapshot see record component
         * @param loops see record component
         */
        public ExecutionSnapshot(
                String currentLabel,
                int statementIndex,
                List<StackFrame> callStack,
                Status status,
                DialoguePrompt activeDialogue,
                MenuPrompt activeMenu,
                InputPrompt activeInput,
                boolean nvlMode,
                List<String> nvlLines,
                String activeVoicePath,
                SceneController.StageSnapshot stageSnapshot,
                Object audioSnapshot,
                Map<Integer, LoopState> loops
        ) {
            this(currentLabel, statementIndex, callStack, status, activeDialogue, activeMenu,
                    activeInput, nvlMode, nvlLines, activeVoicePath, stageSnapshot, audioSnapshot,
                    loops, null);
        }

        /** Normalizes null call stack and NVL line lists to empty immutable lists. */
        public ExecutionSnapshot {
            callStack = callStack != null ? List.copyOf(callStack) : List.of();
            nvlLines = nvlLines != null ? List.copyOf(nvlLines) : List.of();
            loops = loops != null ? Map.copyOf(loops) : Map.of();
        }

        /**
         * Konstruktor ohne Schleifenstand.
         *
         * @param currentLabel    currently active label name
         * @param statementIndex  current statement index within active block
         * @param callStack       immutable copy of active stack frames
         * @param status          runtime status at snapshot time
         * @param activeDialogue  active dialogue prompt (nullable)
         * @param activeMenu      active menu prompt (nullable)
         * @param activeInput     active input prompt (nullable)
         * @param nvlMode         whether NVL mode is enabled
         * @param nvlLines        immutable list of accumulated NVL lines
         * @param activeVoicePath pending or active voice path (nullable)
         * @param stageSnapshot   captured {@link SceneController} stage snapshot
         * @param audioSnapshot   optional captured audio channels snapshot (nullable)
         */
        public ExecutionSnapshot(
                String currentLabel,
                int statementIndex,
                List<StackFrame> callStack,
                Status status,
                DialoguePrompt activeDialogue,
                MenuPrompt activeMenu,
                InputPrompt activeInput,
                boolean nvlMode,
                List<String> nvlLines,
                String activeVoicePath,
                SceneController.StageSnapshot stageSnapshot,
                Object audioSnapshot
        ) {
            this(currentLabel, statementIndex, callStack, status, activeDialogue, activeMenu, activeInput, nvlMode,
                    nvlLines, activeVoicePath, stageSnapshot, audioSnapshot, Map.of());
        }

        /**
         * Backwards-compatible constructor omitting {@code audioSnapshot}.
         *
         * @param currentLabel    currently active label name
         * @param statementIndex  current statement index within active block
         * @param callStack       immutable copy of active stack frames
         * @param status          runtime status at snapshot time
         * @param activeDialogue  active dialogue prompt (nullable)
         * @param activeMenu      active menu prompt (nullable)
         * @param activeInput     active input prompt (nullable)
         * @param nvlMode         whether NVL mode is enabled
         * @param nvlLines        immutable list of accumulated NVL lines
         * @param activeVoicePath pending or active voice path (nullable)
         * @param stageSnapshot   captured {@link SceneController} stage snapshot
         */
        public ExecutionSnapshot(
                String currentLabel,
                int statementIndex,
                List<StackFrame> callStack,
                Status status,
                DialoguePrompt activeDialogue,
                MenuPrompt activeMenu,
                InputPrompt activeInput,
                boolean nvlMode,
                List<String> nvlLines,
                String activeVoicePath,
                SceneController.StageSnapshot stageSnapshot
        ) {
            this(
                    currentLabel,
                    statementIndex,
                    callStack,
                    status,
                    activeDialogue,
                    activeMenu,
                    activeInput,
                    nvlMode,
                    nvlLines,
                    activeVoicePath,
                    stageSnapshot,
                    null
            );
        }
    }

    /** Maximum supported nested {@code call} stack depth before aborting infinite recursion ({@code #0960}). */
    public static final int MAX_CALL_STACK_DEPTH = 128;

    /** Statusname im Spielstand waehrend eines {@code await}; beim Laden wird die Methode erneut aufgerufen. */
    private static final String AWAITING = "AWAITING";

    private VJavaAst.ProjectAst projectAst;
    private final EngineAPI engineApi;
    private final StateStore stateStore;
    private final PersistentAccess persistentAccess;
    private final SceneController sceneController;
    private final de.swfdtf.graphics.stage3d.Stage3D stage3d = new de.swfdtf.graphics.stage3d.Stage3D();
    private final Stage3DInterpreter interpreter3d;
    private final JavaBlockCompiler javaBlockCompiler = new JavaBlockCompiler();

    private JavaBlockCompiler.CompiledProjectBlocks compiledBlocks;
    private final GameHost gameHost;
    private AudioBridge audioBridge;
    private final Map<String, HostCommandHandler> hostCommandHandlers = new HashMap<>();
    private PreloadHandler preloadHandler;
    private Runnable checkpointListener;
    private java.util.function.Consumer<String> labelListener;
    private final List<Consumer<String>> labelListeners = new ArrayList<>();
    private final List<Runnable> endListeners = new ArrayList<>();
    private LocalizationManager localizationManager;

    private Status status = Status.READY;
    private String currentLabel;
    private List<VJavaAst.Statement> currentStatements = List.of();
    private int statementIndex = 0;
    private VJavaAst.Statement executingStatement;
    private final List<StackFrame> callStack = new ArrayList<>();

    private DialoguePrompt activeDialogue;
    private MenuPrompt activeMenu;
    private VJavaAst.MenuStatement activeMenuAst;
    private InputPrompt activeInput;

    private boolean nvlMode = false;
    private final List<String> nvlLines = new ArrayList<>();
    private String activeVoicePath;
    private double pauseRemainingSeconds = 0.0;
    private boolean pauseTimed = false;
    private String waitingMoveTag = null;
    private String windowAction = "auto";
    private final List<AudioEvent> audioEvents = new ArrayList<>();
    private final List<ScheduledTimer> scheduledTimers = new ArrayList<>();
    private final List<CutsceneCoroutine> activeCutscenes = new ArrayList<>();
    private final Map<Integer, LoopState> activeLoopFrames = new HashMap<>();
    private final Map<Integer, Map<String, Object>> localVarPrevValues = new HashMap<>();
    private final Map<Integer, Set<String>> localVarAddedKeys = new HashMap<>();
    private final List<EventListenerBinding> eventListenerBindings = new ArrayList<>();

    private ScriptCoverageTracker coverageTracker;
    private EngineEventBus boundEventBus;
    private EventSubscription eventBusSubscription;
    private Random randomGenerator = new Random();
    private int maxLoopIterations = DEFAULT_MAX_LOOP_ITERATIONS;

    /**
     * Creates a headless-capable {@code ScriptRuntime} with default in-memory subsystems.
     *
     * @param project parsed project AST
     */
    public ScriptRuntime(VJavaAst.ProjectAst project) {
        this(
                project,
                new EngineAPI(EngineConfig.defaults()),
                new SimpleStateStore(),
                new SimplePersistentAccess(),
                new SceneController(new SceneGraph())
        );
    }

    /**
     * Creates a {@code ScriptRuntime} wired to an existing {@link EngineAPI} with default state/scene subsystems.
     *
     * @param project   parsed project AST
     * @param engineApi active engine API
     */
    public ScriptRuntime(VJavaAst.ProjectAst project, EngineAPI engineApi) {
        this(
                project,
                engineApi,
                new SimpleStateStore(),
                new SimplePersistentAccess(),
                new SceneController(
                        new SceneGraph(),
                        null,
                        Objects.requireNonNull(engineApi, "engineApi must not be null").getLogger(),
                        Objects.requireNonNull(project, "project must not be null").projectRoot(),
                        false
                )
        );
    }

    /**
     * Creates a fully configured {@code ScriptRuntime}.
     *
     * @param project          unified project AST
     * @param engineApi        public engine facade
     * @param stateStore       mutable state store
     * @param persistentAccess persistent storage
     * @param sceneController  stage/sprite controller
     */
    public ScriptRuntime(
            VJavaAst.ProjectAst project,
            EngineAPI engineApi,
            StateStore stateStore,
            PersistentAccess persistentAccess,
            SceneController sceneController
    ) {
        this.projectAst = Objects.requireNonNull(project, "project must not be null");
        this.engineApi = Objects.requireNonNull(engineApi, "engineApi must not be null");
        this.stateStore = Objects.requireNonNull(stateStore, "stateStore must not be null");
        this.persistentAccess = Objects.requireNonNull(persistentAccess, "persistentAccess must not be null");
        this.sceneController = Objects.requireNonNull(sceneController, "sceneController must not be null");
        if (project.projectRoot() != null) {
            this.sceneController.setProjectRoot(project.projectRoot());
        }
        this.sceneController.setStateContext(this.stateStore, this.persistentAccess);
        this.interpreter3d = new Stage3DInterpreter(stage3d, this.stateStore, this::eval,
                this::stageTriangles);
        this.interpreter3d.define(project);
        ObjectMotionController motion = this.sceneController.getMotionController();
        motion.setCollisionJumpListener(this::handleCollisionJump);
        motion.setSubroutineCallListener(this::handleSubroutineCallback);
        motion.setTweenCompleteListener(this::handleMotionTweenComplete);
        this.gameHost = new GameHost(this, engineApi, stateStore);
        registerServices();
    }

    private void registerServices() {
        engineApi.registerService(StateStore.class, stateStore);
        engineApi.registerService(PersistentAccess.class, persistentAccess);
        engineApi.registerService(SceneController.class, sceneController);
        engineApi.registerService(ScriptRuntime.class, this);
    }

    /**
     * Summary returned after hot-swapping updated labels without resetting untouched variables ({@code #0079}).
     *
     * @param updatedLabels           existing labels whose statements changed
     * @param addedLabels             newly added label names
     * @param removedLabels           removed label names
     * @param activeDialogueRefreshed {@code true} if the currently visible dialogue line was updated live
     * @param javaBlocksRecompiled    {@code true} if embedded Java blocks required recompilation
     */
    public record HotSwapResult(
            Set<String> updatedLabels,
            Set<String> addedLabels,
            Set<String> removedLabels,
            boolean activeDialogueRefreshed,
            boolean javaBlocksRecompiled
    ) {
        /** Enforces immutable sets. */
        public HotSwapResult {
            updatedLabels = updatedLabels != null ? Collections.unmodifiableSet(new LinkedHashSet<>(updatedLabels))
                    : Set.of();
            addedLabels = addedLabels != null ? Collections.unmodifiableSet(new LinkedHashSet<>(addedLabels))
                    : Set.of();
            removedLabels = removedLabels != null ? Collections.unmodifiableSet(new LinkedHashSet<>(removedLabels))
                    : Set.of();
        }
    }

    /**
     * Supplies precompiled JVM bytecode blocks (e.g. loaded from a {@code .vpak} release bundle)
     * so {@link #start()} boots immediately without runtime {@code javac} ({@code #0080}).
     *
     * @param precompiled precompiled block registry (must not be {@code null})
     */
    public void setPrecompiledBlocks(JavaBlockCompiler.CompiledProjectBlocks precompiled) {
        this.compiledBlocks = Objects.requireNonNull(precompiled, "precompiled must not be null");
    }

    /**
     * Zeichner aus {@code @Draw}.
     *
     * @param name Name fuer das Einbetten in Screens; leer = ueber dem Spiel
     * @param draw zeichnet ein Bild; Fehler werden gemeldet, nicht geworfen
     */
    public record Drawer(String name, java.util.function.Consumer<de.swfdtf.game.GameCanvas> draw) {
    }

    /**
     * Setzt vorkompilierte Projektklassen; dann wird kein {@code javac} gebraucht (Export, Android, Web).
     *
     * @param code Projektklassen
     */
    public void setGameCode(GameCode code) {
        gameHost.setCode(Objects.requireNonNull(code, "code must not be null"));
    }

    /**
     * Uebersetzt die {@code .java}-Dateien, falls ein Skript welche importiert und noch keine gesetzt sind.
     *
     * @throws VJavaCompileException bei Fehlern in den Dateien
     */
    public void ensureGameCode() {
        if (gameHost.code() == null && !projectAst.javaImports().isEmpty()) {
            gameHost.setCode(compileGameCode(projectAst, null));
        }
    }

    /**
     * Uebersetzt die Klassen eines neuen Projektstands, ohne etwas zu aendern; fuer das Neuladen, damit ein Fehler
     * die laufende Sitzung nicht beruehrt.
     *
     * @param project neuer Stand
     * @return Klassen fuer {@link #setGameCode} oder {@code null} ohne {@code @Java import}
     * @throws VJavaCompileException bei Fehlern in den Dateien
     */
    public GameCode compileGameCodeFor(VJavaAst.ProjectAst project) {
        return project.javaImports().isEmpty() ? null : compileGameCode(project, gameHost.code());
    }

    private GameCode compileGameCode(VJavaAst.ProjectAst project, GameCode previous) {
        boolean fullAccess = project.descriptor() != null && project.descriptor().isJavaFullAccess();
        if (!fullAccess && project.projectRoot() != null
                && java.nio.file.Files.isDirectory(project.projectRoot().resolve("lib"))) {
            engineApi.logWarn("lib/*.jar wird ohne \"java\": {\"fullAccess\": true} ignoriert");
        }
        return GameCodeCompiler.compile(project.projectRoot(), project.javaImports(), fullAccess, previous);
    }

    /**
     * Klassenlader zum Laden von Spielstaenden, der auch Objekte der Projektklassen wiederherstellt.
     *
     * @param parent Klassenlader fuer alles andere
     * @return Klassenlader
     */
    public ClassLoader saveClassLoader(ClassLoader parent) {
        return gameHost.saveLoader(parent);
    }

    /** Vor dem Speichern: {@code @OnSave} ausfuehren und die {@code @Save}-Werte in die Variablen schreiben. */
    public void prepareSave() {
        gameHost.onSave();
        gameHost.flush();
    }

    /**
     * Meldet Fehler aus Java-Klassen zusaetzlich an die Oberflaeche.
     *
     * @param listener Empfaenger der Meldung mit Datei:Zeile
     */
    public void setGameErrorListener(java.util.function.Consumer<String> listener) {
        gameHost.setErrorListener(listener);
    }

    /**
     * Ob Projektklassen geladen sind.
     *
     * @return ob eigene Java-Klassen aktiv sind
     */
    public boolean hasGameCode() {
        return gameHost.code() != null;
    }

    /**
     * Zeichner aller {@code @Draw}-Methoden.
     *
     * @return Zeichner
     */
    public List<Drawer> gameDrawers() {
        return gameHost.drawers();
    }

    /**
     * Laesst alle Zeichner dieses Namens auf eine Flaeche zeichnen.
     *
     * @param name   Name aus {@code @Draw}; leer = ueber dem Spiel
     * @param canvas Flaeche
     */
    public void drawGame(String name, de.swfdtf.game.GameCanvas canvas) {
        for (Drawer drawer : gameDrawers()) {
            if (drawer.name().equals(name)) {
                drawer.draw().accept(canvas);
            }
        }
    }

    /**
     * Klick auf die 2D-Buehne: das oberste sichtbare Sprite an der Stelle, dessen Tag ein {@code @OnClick} hat.
     *
     * @param x logische Koordinate
     * @param y logische Koordinate
     * @param width  logische Breite der Buehne
     * @param height logische Hoehe der Buehne
     * @return ob ein Objekt getroffen wurde
     */
    public boolean clickSprite(float x, float y, float width, float height) {
        Set<String> ids = gameHost.clickIds();
        if (ids.isEmpty()) {
            return false;
        }
        var layers = sceneController.getSceneGraph().getLayersSorted();
        for (int l = layers.size() - 1; l >= 0; l--) {
            var nodes = layers.get(l).getSortedNodes();
            for (int n = nodes.size() - 1; n >= 0; n--) {
                if (nodes.get(n) instanceof de.swfdtf.graphics.SpriteNode sprite && sprite.isVisible()
                        && ids.contains(sprite.getImageTag()) && hits(sprite, x, y, width, height)) {
                    clickObject(sprite.getImageTag());
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean hits(de.swfdtf.graphics.SpriteNode sprite, float x, float y, float width, float height) {
        var transform = sprite.getTransform();
        var bounds = transform.resolveBounds(sprite.getWidth(), sprite.getHeight(), width, height);
        // Den Klick um den Anker zurueckdrehen statt das Rechteck zu drehen.
        double pivotX = bounds.x() + bounds.width() * transform.getXanchor();
        double pivotY = bounds.y() + bounds.height() * transform.getYanchor();
        double angle = -Math.toRadians(transform.getRotate());
        double localX = pivotX + (x - pivotX) * Math.cos(angle) - (y - pivotY) * Math.sin(angle);
        double localY = pivotY + (x - pivotX) * Math.sin(angle) + (y - pivotY) * Math.cos(angle);
        return transform.getAlpha() > 0 && bounds.contains((float) localX, (float) localY);
    }

    /**
     * Ein Objekt wurde angeklickt oder benutzt ({@code @OnClick}).
     *
     * @param id Objekt-Id
     */
    public void clickObject(String id) {
        gameHost.click(id);
        runGameControl();
    }

    /**
     * Wert eines {@code [schluessel]} im Text, auch {@code [Klasse.methode()]}.
     *
     * @param key Schluessel
     * @return Wert oder {@code null}
     */
    public Object textValue(String key) {
        return lookupInterpolationVariable(key);
    }

    /**
     * Fuehrt einen Ausdruck als Anweisung aus, etwa eine Screen-Aktion {@code Kampf.angriff(1)}.
     *
     * @param expression Ausdruck
     */
    public void runExpression(String expression) {
        try {
            eval(expression);
        } catch (GameFault e) {
            return;
        }
        runGameControl();
    }

    /** Wendet {@code game.jump} und {@code game.call} an und laeuft dann weiter. */
    private void runGameControl() {
        if (applyGameControl()) {
            stepUntilPause();
        }
    }

    private boolean applyGameControl() {
        String jump = gameHost.takeJump();
        GameHost.Call call = jump == null ? gameHost.takeCall() : null;
        if (jump == null && call == null) {
            return false;
        }
        String target = resolveLabelName((jump != null ? jump : call.label()).trim());
        if (!projectAst.labels().containsKey(target)) {
            engineApi.logWarn("game." + (jump != null ? "jump" : "call") + ": Label nicht gefunden: " + target);
            return false;
        }
        activeDialogue = null;
        activeMenu = null;
        activeMenuAst = null;
        activeInput = null;
        activeVoicePath = null;
        pauseRemainingSeconds = 0.0;
        pauseTimed = false;
        waitingMoveTag = null;
        status = Status.READY;
        if (jump != null) {
            callStack.clear();
            activeLoopFrames.clear();
            gameHost.forgetReturns();
        } else {
            StackFrame frame = new StackFrame(currentLabel, statementIndex, currentStatements, List.of(), true);
            pushCallStackFrame(frame);
            gameHost.entered(frame, call.onReturn(), gameHost.pending());
            stateStore.remove("_return");
        }
        enterLabel(target);
        return true;
    }

    private static String awaitedExpression(VJavaAst.Statement stmt) {
        String expression = stmt instanceof VJavaAst.SetVarStatement set && !set.isDefaultOnly() ? set.expression()
                : stmt instanceof VJavaAst.HostCommandStatement host
                        && VJavaAst.JAVA_CALL_NAMESPACE.equals(host.namespace()) ? host.command() : null;
        return expression != null && expression.startsWith("await ") ? expression.substring(6).trim() : null;
    }

    /** {@code $ x = await ...}: haelt das Skript an, bis das {@code Await} erfuellt ist. */
    private boolean executeAwait(VJavaAst.Statement stmt, String expression) {
        GameHost.Pending pending = gameHost.pending();
        Object value = pending != null && pending.statement().equals(stmt) ? pending.await() : eval(expression);
        if (value instanceof de.swfdtf.game.Await<?> await) {
            if (!await.isDone()) {
                gameHost.setPending(new GameHost.Pending(await, stmt));
                activeDialogue = null;
                pauseTimed = false;
                pauseRemainingSeconds = -1.0;
                status = Status.PAUSING;
                return true;
            }
            value = await.value();
        }
        gameHost.setPending(null);
        if (stmt instanceof VJavaAst.SetVarStatement set) {
            assign(set, value);
        }
        statementIndex++;
        return false;
    }

    /** Nach dem Wiederherstellen: ein offenes {@code await} ruft seine Methode erneut auf. */
    private void resumeAwait() {
        if (status == Status.PAUSING && statementIndex >= 0 && statementIndex < currentStatements.size()
                && awaitedExpression(currentStatements.get(statementIndex)) != null) {
            status = Status.READY;
            stepUntilPause();
        }
    }

    /**
     * Hot-swaps changed/added labels from {@code updatedProject} into this running interpreter
     * without clearing untouched variables in {@link StateStore} ({@code #0079}).
     *
     * <p>If execution is currently paused on {@link Status#WAITING_DIALOGUE} inside an updated label,
     * the displayed {@link DialoguePrompt} text and speaker metadata are re-evaluated live against the
     * preserved {@link StateStore}.</p>
     *
     * @param updatedProject updated project AST (must not be {@code null})
     * @return summary of label changes and live dialogue refresh
     */
    public HotSwapResult hotSwapProject(VJavaAst.ProjectAst updatedProject) {
        Objects.requireNonNull(updatedProject, "updatedProject must not be null");

        Set<String> updatedLabels = new LinkedHashSet<>();
        Set<String> addedLabels = new LinkedHashSet<>();
        Set<String> removedLabels = new LinkedHashSet<>();

        Map<String, VJavaAst.LabelNode> oldLabels = projectAst.labels();
        Map<String, VJavaAst.LabelNode> newLabels = updatedProject.labels();

        for (Map.Entry<String, VJavaAst.LabelNode> entry : newLabels.entrySet()) {
            VJavaAst.LabelNode previous = oldLabels.get(entry.getKey());
            if (previous == null) {
                addedLabels.add(entry.getKey());
            } else if (!previous.statements().equals(entry.getValue().statements())) {
                updatedLabels.add(entry.getKey());
            }
        }
        for (String oldName : oldLabels.keySet()) {
            if (!newLabels.containsKey(oldName)) {
                removedLabels.add(oldName);
            }
        }

        List<VJavaAst.JavaBlockNode> oldBlocks = JavaBlockCompiler.collectJavaBlocks(projectAst);
        List<VJavaAst.JavaBlockNode> newBlocks = JavaBlockCompiler.collectJavaBlocks(updatedProject);
        boolean recompileNeeded = compiledBlocks == null || !oldBlocks.equals(newBlocks);
        GameCode nextJava = updatedProject.javaImports().isEmpty()
                ? null : compileGameCode(updatedProject, gameHost.code());
        if (recompileNeeded) {
            this.compiledBlocks = javaBlockCompiler.compile(updatedProject);
        }

        boolean javaChanged = nextJava != gameHost.code();
        this.projectAst = updatedProject;
        gameHost.setCode(nextJava);
        interpreter3d.define(updatedProject);
        registerAssetsAndTransforms();
        // New "default" variables of the edited script start with their value, existing ones stay (#2349).
        initializeDefaultVariables();

        boolean topLevelCurrent = callStack.isEmpty()
                || callStack.get(callStack.size() - 1).isCallBoundary();
        if (topLevelCurrent && currentLabel != null && newLabels.containsKey(currentLabel)) {
            this.currentStatements = newLabels.get(currentLabel).statements();
            if (statementIndex >= currentStatements.size()) {
                statementIndex = Math.max(0, currentStatements.size() - 1);
            }
        }

        boolean dialogueRefreshed = false;
        if (status == Status.WAITING_DIALOGUE && currentLabel != null && newLabels.containsKey(currentLabel)) {
            VJavaAst.Statement stmt = statementIndex >= 0 && statementIndex < currentStatements.size()
                    ? currentStatements.get(statementIndex)
                    : null;
            if (stmt instanceof VJavaAst.SayStatement say) {
                refreshActiveDialogueLive(say);
                dialogueRefreshed = true;
            }
        }

        if (javaChanged) {
            resumeAwait();
        }

        return new HotSwapResult(
                updatedLabels,
                addedLabels,
                removedLabels,
                dialogueRefreshed,
                recompileNeeded
        );
    }

    private void refreshActiveDialogueLive(VJavaAst.SayStatement say) {
        String speakerId = (say.speakerId() != null && !say.speakerId().isBlank())
                ? say.speakerId().trim()
                : null;
        VJavaAst.CharacterDef charDef = speakerId != null ? projectAst.characters().get(speakerId) : null;
        String speakerName = charDef != null ? interpolateText(charDef.displayName()) : speakerId;
        String speakerColor = charDef != null ? charDef.colorHex() : null;
        String rawText = say.text() != null ? say.text() : "";
        String localizedText = resolveLocalizedDialogue(say, rawText);
        String interpolated = interpolateText(localizedText);
        String lineId = buildLineId(say);
        this.activeDialogue = new DialoguePrompt(
                lineId,
                speakerId,
                speakerName,
                speakerColor,
                rawText,
                interpolated,
                activeVoicePath,
                say.transitionExpr(),
                persistentAccess.isLineRead(lineId),
                nvlMode
        );
    }

    /**
     * Compiles all embedded {@code @->{ ... }<<} Java blocks across the project in memory.
     *
     * @return compiled project block registry
     * @throws VJavaCompileException if compilation fails
     */
    public JavaBlockCompiler.CompiledProjectBlocks compile() throws VJavaCompileException {
        this.compiledBlocks = javaBlockCompiler.compile(projectAst);
        ensureGameCode();
        return this.compiledBlocks;
    }

    /**
     * Starts script execution at the project's configured entry label (default {@code "start"}).
     *
     * <p>Compiles Java blocks if needed, registers images and transforms, initializes
     * {@code default} variables, executes top-level Java blocks, and advances to the first
     * interaction point.</p>
     */
    public void start() {
        String configuredEntry = projectAst.descriptor() != null ? projectAst.descriptor().getEntryLabel() : "start";
        start(configuredEntry);
    }

    /**
     * Starts script execution at {@code entryLabel} and advances to the first interaction point.
     *
     * @param entryLabel target starting label name
     */
    public void start(String entryLabel) {
        if (compiledBlocks == null) {
            compile();
        }
        ensureGameCode();
        resetTransientState();
        registerAssetsAndTransforms();
        initializeDefaultVariables();
        executeTopLevelJavaBlocks();

        String resolvedEntry = (entryLabel != null && !entryLabel.isBlank()) ? entryLabel.trim() : "start";
        enterLabel(resolvedEntry);
        stepUntilPause();
    }

    /**
     * Advances execution past the current dialogue line or pause until the next interaction point
     * or script termination.
     */
    public void advance() {
        switch (status) {
            case ENDED, WAITING_MENU, WAITING_INPUT, EXPLORING -> {
                // No-op: cannot advance without choice/input or after end
            }
            case PAUSING -> {
                if (waitingMoveTag != null || gameHost.pending() != null) {
                    return;
                }
                pauseRemainingSeconds = 0.0;
                pauseTimed = false;
                status = Status.READY;
                stepUntilPause();
            }
            case WAITING_DIALOGUE -> {
                activeDialogue = null;
                activeVoicePath = null;
                statementIndex++;
                status = Status.READY;
                stepUntilPause();
            }
            case READY -> stepUntilPause();
        }
    }

    /**
     * Selects a choice option while in {@link Status#WAITING_MENU} and advances to the next
     * interaction point.
     *
     * @param optionIndex 0-based index into {@link MenuPrompt#options()}
     */
    public void choose(int optionIndex) {
        if (status != Status.WAITING_MENU || activeMenu == null) {
            throw new IllegalStateException("Cannot choose menu option when runtime status is " + status);
        }
        List<ChoiceOption> options = activeMenu.options();
        if (optionIndex < 0 || optionIndex >= options.size()) {
            throw new IndexOutOfBoundsException("Menu option index out of range: " + optionIndex);
        }
        ChoiceOption chosen = options.get(optionIndex);
        if (!chosen.visible() || !chosen.enabled()) {
            throw new IllegalStateException(
                    "Menu option " + optionIndex + " ('" + chosen.text() + "') is disabled or hidden");
        }

        VJavaAst.MenuChoice astChoice = chosen.astChoice();
        persistentAccess.set(choiceKey(astChoice), Boolean.TRUE);
        persistentAccess.set(pickKey(), choiceKey(astChoice));
        activeMenu = null;
        activeMenuAst = null;
        status = Status.READY;

        String inlineJump = astChoice.inlineJumpTarget();
        if (!astChoice.body().isEmpty()) {
            pushNestedBlock(choiceBlock(astChoice));
        } else if (inlineJump != null && !inlineJump.isBlank()) {
            unwindLocalBlockFrames();
            enterLabel(inlineJump.trim());
        } else {
            statementIndex++;
        }

        stepUntilPause();
    }

    /**
     * Passes a menu without anything new: every selectable option has been chosen before.
     *
     * @return {@code true} if the last pick was taken again
     */
    boolean passSeenMenu() {
        if (status != Status.WAITING_MENU || activeMenu == null) {
            return false;
        }
        Object last = persistentAccess.get(pickKey());
        int pick = -1;
        List<ChoiceOption> options = activeMenu.options();
        for (int i = 0; i < options.size(); i++) {
            ChoiceOption option = options.get(i);
            if (!option.visible() || !option.enabled()) {
                continue;
            }
            if (!persistentAccess.has(choiceKey(option.astChoice()))) {
                return false;
            }
            if (choiceKey(option.astChoice()).equals(last)) {
                pick = i;
            }
        }
        if (pick < 0) {
            return false;
        }
        choose(pick);
        return true;
    }

    private static String choiceKey(VJavaAst.MenuChoice choice) {
        return "_choice:" + choice.sourceFile() + ":" + choice.lineNumber();
    }

    private String pickKey() {
        return "_pick:" + choiceKey(activeMenu.options().get(0).astChoice());
    }

    /**
     * Submits player text while in {@link Status#WAITING_INPUT}, validates against character
     * whitelist and maximum length, stores it in {@link StateStore}, and advances execution.
     *
     * @param text submitted player input (falls back to prompt default if {@code null})
     */
    public void submitInput(String text) {
        if (status != Status.WAITING_INPUT || activeInput == null) {
            throw new IllegalStateException("Cannot submit input when runtime status is " + status);
        }

        String raw = text != null ? text : (activeInput.defaultValue() != null ? activeInput.defaultValue() : "");
        String allowChars = activeInput.allowChars();
        if (allowChars != null && !allowChars.isEmpty()) {
            StringBuilder filtered = new StringBuilder(raw.length());
            for (int i = 0; i < raw.length(); i++) {
                char c = raw.charAt(i);
                if (allowChars.indexOf(c) >= 0) {
                    filtered.append(c);
                }
            }
            raw = filtered.toString();
        }
        if (activeInput.maxLength() > 0 && raw.length() > activeInput.maxLength()) {
            raw = raw.substring(0, activeInput.maxLength());
        }

        stateStore.set(activeInput.targetVar(), raw);
        activeInput = null;
        statementIndex++;
        status = Status.READY;
        stepUntilPause();
    }

    /**
     * Binds an optional {@link ScriptCoverageTracker} to record executed statements and branch arms.
     *
     * @param tracker coverage tracker (nullable to disable)
     * @return {@code this} for fluent chaining
     */
    public ScriptRuntime setCoverageTracker(ScriptCoverageTracker tracker) {
        this.coverageTracker = tracker;
        return this;
    }

    /**
     * Sets the maximum iterations allowed per {@code repeat}/{@code while} loop before raising
     * {@link ScriptExecutionException}.
     *
     * @param maxLoopIterations positive iteration cap
     * @return {@code this} for fluent chaining
     */
    public ScriptRuntime setMaxLoopIterations(int maxLoopIterations) {
        if (maxLoopIterations < 1) {
            throw new IllegalArgumentException("maxLoopIterations must be >= 1");
        }
        this.maxLoopIterations = maxLoopIterations;
        return this;
    }

    /**
     * Seeds the internal PRNG used by {@code random:} DSL blocks for deterministic replay/testing.
     *
     * @param seed PRNG seed
     * @return {@code this} for fluent chaining
     */
    public ScriptRuntime setRandomSeed(long seed) {
        this.randomGenerator = new Random(seed);
        return this;
    }

    /**
     * Subscribes this runtime to an {@link EngineEventBus} so {@code on_event} hooks dispatch
     * deterministically when matching events are published.
     *
     * @param eventBus event bus to listen on (nullable unbinds)
     * @return {@code this} for fluent chaining
     */
    public ScriptRuntime bindEventBus(EngineEventBus eventBus) {
        if (this.eventBusSubscription != null) {
            this.eventBusSubscription.unsubscribe();
            this.eventBusSubscription = null;
        }
        this.boundEventBus = eventBus;
        if (eventBus != null) {
            this.eventBusSubscription = eventBus.subscribe(EngineEvent.class, this::onEngineEvent);
        }
        return this;
    }

    private void onEngineEvent(EngineEvent event) {
        if (event == null || eventListenerBindings.isEmpty() || status == Status.ENDED) {
            return;
        }
        String eventName = event instanceof ScriptNamedEvent sne
                ? sne.name()
                : event.getClass().getSimpleName();
        for (EventListenerBinding binding : List.copyOf(eventListenerBindings)) {
            if (binding.eventName.equalsIgnoreCase(eventName)
                    || binding.eventName.equals(event.getClass().getName())) {
                if (binding.callAction) {
                    handleSubroutineCallback(resolveLabelName(binding.targetLabel));
                } else {
                    handleCollisionJump(resolveLabelName(binding.targetLabel));
                }
            }
        }
    }

    /**
     * Evaluates standalone {@code .vjava} statements (e.g. from {@link VJavaReplEvaluator}) immediately
     * without disrupting the current script label or call stack.
     *
     * @param statements parsed single-line or block statements to run
     */
    public void executeReplStatements(List<VJavaAst.Statement> statements) {
        if (statements == null || statements.isEmpty()) {
            return;
        }
        int savedIdx = this.statementIndex;
        List<VJavaAst.Statement> savedStmts = this.currentStatements;
        try {
            for (VJavaAst.Statement s : statements) {
                executeStatement(s);
            }
        } finally {
            this.currentStatements = savedStmts;
            this.statementIndex = savedIdx;
        }
    }

    /**
     * Advances timed {@link Status#PAUSING} countdowns, {@link Status#WAITING_MENU} timeouts,
     * scheduled {@code after} timers, and background {@code spawn_cutscene} coroutines
     * without blocking the render thread.
     *
     * @param dt frame delta time in seconds
     */
    public void update(double dt) {
        if (dt <= 0.0 || !Double.isFinite(dt)) {
            return;
        }
        double timeScale = sceneController.getMotionController().getTimeScale();
        double scaledDt = dt * timeScale;
        sceneController.updateAtl(scaledDt);
        interpreter3d.update(scaledDt);
        gameHost.frame(scaledDt);
        if (applyGameControl()) {
            stepUntilPause();
            return;
        }
        if (simulate3d(scaledDt)) {
            return;
        }
        runGameControl();
        updateScheduledTimers(scaledDt);
        updateActiveCutscenes(scaledDt);
        if (status == Status.PAUSING && gameHost.pending() != null) {
            if (gameHost.pending().await().isDone()) {
                status = Status.READY;
                stepUntilPause();
            }
        } else if (status == Status.PAUSING && waitingMoveTag != null) {
            if (!sceneController.getMotionController().hasActiveTween(waitingMoveTag)) {
                waitingMoveTag = null;
                status = Status.READY;
                stepUntilPause();
            }
        } else if (status == Status.PAUSING && pauseTimed) {
            pauseRemainingSeconds -= dt;
            if (pauseRemainingSeconds <= 0.0) {
                pauseRemainingSeconds = 0.0;
                pauseTimed = false;
                status = Status.READY;
                stepUntilPause();
            }
        } else if (status == Status.WAITING_MENU && activeMenu != null && activeMenu.timeoutSeconds() != null) {
            double remaining = Math.max(0.0, activeMenu.remainingSeconds() - dt);
            double total = activeMenu.timeoutSeconds();
            double ratio = total > 0.0 ? Math.max(0.0, Math.min(1.0, remaining / total)) : 0.0;
            stateStore.set("_menu_timeout_remaining", remaining);
            stateStore.set("_menu_timeout_progress", ratio);
            activeMenu = new MenuPrompt(
                    activeMenu.caption(),
                    activeMenu.timeoutSeconds(),
                    remaining,
                    activeMenu.options()
            );
            if (remaining <= 0.0) {
                String jumpTarget = activeMenuAst != null ? activeMenuAst.timeoutJumpLabel() : null;
                if (jumpTarget != null && !jumpTarget.isBlank()) {
                    activeMenu = null;
                    activeMenuAst = null;
                    unwindLocalBlockFrames();
                    enterLabel(resolveLabelName(jumpTarget.trim()));
                    status = Status.READY;
                    stepUntilPause();
                } else {
                    ChoiceOption fallback = activeMenu.options().stream()
                            .filter(opt -> opt.visible() && opt.enabled())
                            .findFirst()
                            .orElse(null);
                    if (fallback != null) {
                        choose(fallback.index());
                    } else {
                        activeMenu = null;
                        activeMenuAst = null;
                        statementIndex++;
                        status = Status.READY;
                        stepUntilPause();
                    }
                }
            }
        }
    }

    private void updateScheduledTimers(double dt) {
        if (scheduledTimers.isEmpty() || dt <= 0.0) {
            return;
        }
        List<ScheduledTimer> expired = null;
        Iterator<ScheduledTimer> it = scheduledTimers.iterator();
        while (it.hasNext()) {
            ScheduledTimer timer = it.next();
            timer.remainingSeconds -= dt;
            if (timer.remainingSeconds <= 0.0) {
                it.remove();
                if (expired == null) {
                    expired = new ArrayList<>(2);
                }
                expired.add(timer);
            }
        }
        if (expired != null) {
            for (ScheduledTimer timer : expired) {
                String resolved = resolveLabelName(timer.targetLabel);
                if (timer.callAction) {
                    handleSubroutineCallback(resolved);
                } else {
                    handleCollisionJump(resolved);
                }
            }
        }
    }

    private void updateActiveCutscenes(double dt) {
        if (activeCutscenes.isEmpty() || dt <= 0.0) {
            return;
        }
        Iterator<CutsceneCoroutine> it = activeCutscenes.iterator();
        while (it.hasNext()) {
            CutsceneCoroutine co = it.next();
            if (co.waitSeconds > 0.0) {
                co.waitSeconds -= dt;
                if (co.waitSeconds > 0.0) {
                    continue;
                }
                co.waitSeconds = 0.0;
            }
            if (!advanceCutsceneCoroutine(co)) {
                it.remove();
            }
        }
    }

    private boolean advanceCutsceneCoroutine(CutsceneCoroutine co) {
        int steps = 0;
        while (co.index < co.statements.size() && steps++ < MAX_CONSECUTIVE_STEPS) {
            VJavaAst.Statement cs = co.statements.get(co.index++);
            if (cs instanceof VJavaAst.PauseStatement ps) {
                if (ps.seconds() != null && ps.seconds() > 0.0) {
                    co.waitSeconds = ps.seconds();
                    return true;
                }
                continue;
            }
            int savedIdx = this.statementIndex;
            List<VJavaAst.Statement> savedStmts = this.currentStatements;
            try {
                executeStatement(cs);
            } finally {
                this.statementIndex = savedIdx;
                this.currentStatements = savedStmts;
            }
        }
        return false;
    }

    /**
     * Immediately warps execution to {@code label}, clearing active prompts and call stack,
     * and advances to the first interaction point in {@code label}.
     *
     * @param label target label name
     */
    public void jumpToLabel(String label) {
        Objects.requireNonNull(label, "label must not be null");
        if (compiledBlocks == null) {
            compile();
        }
        ensureGameCode();
        gameHost.forgetReturns();
        callStack.clear();
        activeLoopFrames.clear();
        activeDialogue = null;
        activeMenu = null;
        activeMenuAst = null;
        activeInput = null;
        activeVoicePath = null;
        pauseRemainingSeconds = 0.0;
        pauseTimed = false;
        waitingMoveTag = null;
        status = Status.READY;
        enterLabel(label.trim());
        stepUntilPause();
    }

    /**
     * Captures a deterministic {@link ExecutionSnapshot} of the current script position, call stack,
     * active prompt, NVL buffer, and {@link SceneController} stage state.
     *
     * @return immutable execution snapshot
     */
    public ExecutionSnapshot snapshotExecution() {
        gameHost.flush();
        return new ExecutionSnapshot(
                currentLabel,
                statementIndex,
                List.copyOf(callStack),
                status,
                activeDialogue,
                activeMenu,
                activeInput,
                nvlMode,
                List.copyOf(nvlLines),
                activeVoicePath,
                sceneController.snapshotState(),
                audioBridge != null ? audioBridge.captureAudioSnapshot() : null,
                activeLoopFrames,
                interpreter3d.capture()
        );
    }

    /**
     * Restores the interpreter and stage state cleanly from a previously captured {@link ExecutionSnapshot}.
     *
     * @param snapshot snapshot to restore
     */
    public void restoreExecution(ExecutionSnapshot snapshot) {
        Objects.requireNonNull(snapshot, "snapshot must not be null");
        gameHost.clearControl();
        gameHost.restore();
        this.currentLabel = snapshot.currentLabel();
        this.statementIndex = snapshot.statementIndex();
        this.callStack.clear();
        this.callStack.addAll(snapshot.callStack());
        this.activeLoopFrames.clear();
        this.activeLoopFrames.putAll(snapshot.loops());
        this.status = snapshot.status();
        this.activeDialogue = snapshot.activeDialogue();
        this.activeMenu = snapshot.activeMenu();
        this.activeInput = snapshot.activeInput();
        this.nvlMode = snapshot.nvlMode();
        this.nvlLines.clear();
        this.nvlLines.addAll(snapshot.nvlLines());
        this.activeVoicePath = snapshot.activeVoicePath();
        this.pauseRemainingSeconds = 0.0;
        this.pauseTimed = false;
        this.waitingMoveTag = null;

        if (!this.callStack.isEmpty() && !this.callStack.get(this.callStack.size() - 1).isCallBoundary()) {
            this.currentStatements = this.callStack.get(this.callStack.size() - 1).childStatements();
        } else if (this.currentLabel != null && projectAst.labels().containsKey(this.currentLabel)) {
            this.currentStatements = projectAst.labels().get(this.currentLabel).statements();
        } else {
            this.currentStatements = List.of();
        }

        if (this.status == Status.WAITING_MENU
                && this.statementIndex >= 0
                && this.statementIndex < this.currentStatements.size()
                && this.currentStatements.get(this.statementIndex) instanceof VJavaAst.MenuStatement ms) {
            this.activeMenuAst = ms;
        } else {
            this.activeMenuAst = null;
        }

        if (snapshot.stageSnapshot() != null) {
            sceneController.restoreState(snapshot.stageSnapshot());
        }
        if (snapshot.stage3d() != null) {
            interpreter3d.restore(snapshot.stage3d());
        }
        if (audioBridge != null && snapshot.audioSnapshot() != null) {
            audioBridge.restoreAudioSnapshot(snapshot.audioSnapshot());
        }
        gameHost.onLoad();
        resumeAwait();
    }

    /**
     * Setzt die Ausführungsposition nach einem Hot-Reload auf umgeschriebene Blöcke ({@code #4246}). Bühne, Audio,
     * Status und Variablen bleiben unverändert; eine sichtbare Dialogzeile wird neu ausgewertet.
     *
     * @param label  aktuelles Label
     * @param index  Anweisungsindex im innersten Block
     * @param frames Aufrufstapel passend zum neuen Projektstand
     * @param menu   offenes Menü zum neuen Stand oder {@code null}
     * @return {@code true}, wenn die Dialogzeile neu ausgewertet wurde
     */
    public boolean relocateExecution(String label, int index, List<StackFrame> frames, MenuPrompt menu) {
        this.currentLabel = Objects.requireNonNull(label, "label");
        this.statementIndex = index;
        this.callStack.clear();
        this.callStack.addAll(frames);
        if (!callStack.isEmpty() && !callStack.get(callStack.size() - 1).isCallBoundary()) {
            this.currentStatements = callStack.get(callStack.size() - 1).childStatements();
        } else {
            VJavaAst.LabelNode node = projectAst.labels().get(label);
            this.currentStatements = node != null ? node.statements() : List.of();
        }
        VJavaAst.Statement stmt = index >= 0 && index < currentStatements.size() ? currentStatements.get(index) : null;
        this.activeMenu = menu;
        this.activeMenuAst = status == Status.WAITING_MENU && stmt instanceof VJavaAst.MenuStatement ms ? ms : null;
        if (status == Status.WAITING_DIALOGUE && stmt instanceof VJavaAst.SayStatement say) {
            refreshActiveDialogueLive(say);
            return true;
        }
        return false;
    }

    /**
     * Converts the current execution state into a disk-serializable {@link SaveSlotData.SavedScriptPosition}.
     *
     * @return serializable script position snapshot
     */
    public SaveSlotData.SavedScriptPosition toSavedPosition() {
        gameHost.flush();
        List<SaveSlotData.SavedStackFrame> savedFrames = new ArrayList<>(callStack.size());
        for (int i = 0; i < callStack.size(); i++) {
            StackFrame frame = callStack.get(i);
            Integer block = null;
            if (!frame.isCallBoundary()) {
                int found = childBlocks(statementAt(frame.statements(), frame.statementIndex() - 1))
                        .indexOf(frame.childStatements());
                block = found >= 0 ? found : null;
            }
            LoopState loop = frame.isCallBoundary() ? null : activeLoopFrames.get(i + 1);
            savedFrames.add(new SaveSlotData.SavedStackFrame(
                    frame.labelName(),
                    frame.statementIndex(),
                    frame.isCallBoundary(),
                    block,
                    loop != null ? loop.remaining() : null,
                    loop != null ? loop.iterations() : null
            ));
        }
        return new SaveSlotData.SavedScriptPosition(
                currentLabel,
                statementIndex,
                savedFrames,
                gameHost.pending() != null ? AWAITING : status.name(),
                activeDialogue != null ? activeDialogue.speakerId() : null,
                activeDialogue != null ? activeDialogue.speakerName() : null,
                activeDialogue != null ? activeDialogue.interpolatedText() : null,
                nvlMode,
                List.copyOf(nvlLines),
                activeVoicePath,
                sceneController.snapshotState(),
                interpreter3d.capture()
        );
    }

    /**
     * Restores the interpreter and stage from a disk-loaded {@link SaveSlotData.SavedScriptPosition}.
     *
     * @param pos deserialized saved script position
     */
    public void restoreSavedPosition(SaveSlotData.SavedScriptPosition pos) {
        Objects.requireNonNull(pos, "pos must not be null");
        if (compiledBlocks == null) {
            compile();
        }
        ensureGameCode();
        gameHost.forget();
        gameHost.restore();
        registerAssetsAndTransforms();

        this.currentLabel = pos.currentLabel();
        this.statementIndex = pos.statementIndex();
        this.nvlMode = pos.nvlMode();
        this.nvlLines.clear();
        this.nvlLines.addAll(pos.nvlLines());
        this.activeVoicePath = pos.activeVoicePath();
        this.pauseRemainingSeconds = 0.0;
        this.pauseTimed = false;
        this.waitingMoveTag = null;
        this.waitingMoveTag = null;
        this.activeDialogue = null;
        this.activeMenu = null;
        this.activeMenuAst = null;
        this.activeInput = null;

        Status restoredStatus = Status.READY;
        if (pos.statusName() != null && !pos.statusName().isBlank()) {
            try {
                restoredStatus = Status.valueOf(pos.statusName());
            } catch (IllegalArgumentException ignored) {
                restoredStatus = Status.READY;
            }
        }
        this.status = restoredStatus;
        restoreFrames(pos);

        if (this.status == Status.WAITING_DIALOGUE) {
            VJavaAst.Statement currentStmt = (statementIndex >= 0 && statementIndex < currentStatements.size())
                    ? currentStatements.get(statementIndex)
                    : null;
            if (currentStmt instanceof VJavaAst.SayStatement say) {
                String speakerId = (say.speakerId() != null && !say.speakerId().isBlank())
                        ? say.speakerId().trim()
                        : pos.activeSpeakerId();
                VJavaAst.CharacterDef charDef = speakerId != null ? projectAst.characters().get(speakerId) : null;
                String speakerName = charDef != null ? interpolateText(charDef.displayName()) : pos.activeSpeakerName();
                String speakerColor = charDef != null ? charDef.colorHex() : null;
                String rawText = say.text() != null ? say.text() : "";
                String localized = resolveLocalizedDialogue(say, rawText);
                String interpolated = interpolateText(localized);
                String lineId = buildLineId(say);
                this.activeDialogue = new DialoguePrompt(
                        lineId,
                        speakerId,
                        speakerName,
                        speakerColor,
                        rawText,
                        interpolated,
                        pos.activeVoicePath(),
                        say.transitionExpr(),
                        persistentAccess.isLineRead(lineId),
                        pos.nvlMode()
                );
            } else {
                String text = pos.activeDialogueText() != null ? pos.activeDialogueText() : "";
                this.activeDialogue = new DialoguePrompt(
                        currentLabel + ":" + statementIndex,
                        pos.activeSpeakerId(),
                        pos.activeSpeakerName(),
                        null,
                        text,
                        text,
                        pos.activeVoicePath(),
                        null,
                        true,
                        pos.nvlMode()
                );
            }
        } else if (this.status == Status.WAITING_MENU
                && statementIndex >= 0
                && statementIndex < currentStatements.size()
                && currentStatements.get(statementIndex) instanceof VJavaAst.MenuStatement ms) {
            buildMenuPrompt(ms);
        } else if (this.status == Status.WAITING_INPUT
                && statementIndex >= 0
                && statementIndex < currentStatements.size()
                && currentStatements.get(statementIndex) instanceof VJavaAst.InputStatement is) {
            buildInputPrompt(is);
        }

        if (pos.stageSnapshot() != null) {
            sceneController.restoreState(pos.stageSnapshot());
        } else {
            sceneController.getMotionController().clearAll();
        }
        interpreter3d.restore(pos.stage3d());
        gameHost.onLoad();
        if (AWAITING.equals(pos.statusName())) {
            status = Status.READY;
            stepUntilPause();
        }
    }

    // ---- Blockkette eines Spielstands ----

    /**
     * Baut Aufrufstapel, Blockkette und Schleifenstände aus {@code pos} wieder auf. Alte Spielstände nennen den
     * betretenen Block nicht; dann entscheidet, welcher Block zum gespeicherten Prompt passt.
     */
    private void restoreFrames(SaveSlotData.SavedScriptPosition pos) {
        callStack.clear();
        activeLoopFrames.clear();
        List<SaveSlotData.SavedStackFrame> saved = pos.callStack();
        String firstLabel = saved.isEmpty() ? pos.currentLabel() : saved.get(0).labelName();
        for (int strictness = 2; strictness >= 0; strictness--) {
            if (restoreFrom(pos, 0, labelStatements(firstLabel), strictness)) {
                return;
            }
        }
        // Skript passt nicht mehr zum Stand: hinter der ersten Blockanweisung weitermachen, die sich nicht
        // auflösen lässt, statt das Label von vorn zu beginnen.
        currentStatements = labelStatements(currentLabel);
        for (SaveSlotData.SavedStackFrame sf : saved) {
            if (sf.isCallBoundary()) {
                callStack.add(new StackFrame(sf.labelName(), sf.statementIndex(),
                        labelStatements(sf.labelName()), List.of(), true));
                continue;
            }
            currentLabel = sf.labelName();
            currentStatements = labelStatements(currentLabel);
            boolean dialogue = status == Status.WAITING_DIALOGUE;
            statementIndex = dialogue ? sf.statementIndex() - 1 : sf.statementIndex();
            status = dialogue || status == Status.ENDED ? status : Status.READY;
            return;
        }
    }

    private boolean restoreFrom(SaveSlotData.SavedScriptPosition pos, int depth,
                                List<VJavaAst.Statement> block, int strictness) {
        if (depth == pos.callStack().size()) {
            if (statementIndex > block.size() || !matchesPrompt(statementAt(block, statementIndex), pos, strictness)) {
                return false;
            }
            currentStatements = block;
            return true;
        }
        SaveSlotData.SavedStackFrame sf = pos.callStack().get(depth);
        if (sf.isCallBoundary()) {
            String next = depth + 1 < pos.callStack().size()
                    ? pos.callStack().get(depth + 1).labelName()
                    : pos.currentLabel();
            callStack.add(new StackFrame(sf.labelName(), sf.statementIndex(), block, List.of(), true));
            if (restoreFrom(pos, depth + 1, labelStatements(next), strictness)) {
                return true;
            }
            callStack.remove(depth);
            return false;
        }
        VJavaAst.Statement owner = statementAt(block, sf.statementIndex() - 1);
        List<List<VJavaAst.Statement>> children = childBlocks(owner);
        for (int i = 0; i < children.size(); i++) {
            if ((sf.block() != null && sf.block() != i) || children.get(i).isEmpty()) {
                continue;
            }
            callStack.add(new StackFrame(sf.labelName(), sf.statementIndex(), block, children.get(i), false));
            if (restoreFrom(pos, depth + 1, children.get(i), strictness)) {
                restoreLoop(owner, depth + 1, sf);
                return true;
            }
            callStack.remove(depth);
        }
        return false;
    }

    private void restoreLoop(VJavaAst.Statement owner, int depth, SaveSlotData.SavedStackFrame sf) {
        int remaining = sf.loopRemaining() != null ? sf.loopRemaining() : 0;
        int iterations = sf.loopIterations() != null ? sf.loopIterations() : 1;
        if (owner instanceof VJavaAst.WhileStatement wh) {
            activeLoopFrames.put(depth, new LoopState(wh.conditionExpr(), 0, iterations));
        } else if (owner instanceof VJavaAst.RepeatStatement) {
            activeLoopFrames.put(depth, new LoopState(null, remaining, iterations));
        }
    }

    private boolean matchesPrompt(VJavaAst.Statement stmt, SaveSlotData.SavedScriptPosition pos, int strictness) {
        if (strictness == 0) {
            return true;
        }
        return switch (status) {
            case WAITING_DIALOGUE -> stmt instanceof VJavaAst.SayStatement say && (strictness == 1
                    || interpolateText(resolveLocalizedDialogue(say, say.text() != null ? say.text() : ""))
                    .equals(pos.activeDialogueText()));
            case WAITING_MENU -> stmt instanceof VJavaAst.MenuStatement;
            case WAITING_INPUT -> stmt instanceof VJavaAst.InputStatement;
            default -> true;
        };
    }

    private List<VJavaAst.Statement> labelStatements(String label) {
        VJavaAst.LabelNode node = label != null ? projectAst.labels().get(label) : null;
        return node != null ? node.statements() : List.of();
    }

    private static VJavaAst.Statement statementAt(List<VJavaAst.Statement> block, int index) {
        return index >= 0 && index < block.size() ? block.get(index) : null;
    }

    /** Alle Kind-Blöcke einer Anweisung in fester Reihenfolge; ihr Index steht im Spielstand. */
    static List<List<VJavaAst.Statement>> childBlocks(VJavaAst.Statement stmt) {
        if (stmt instanceof VJavaAst.IfStatement ifs) {
            return ifs.branches().stream().map(VJavaAst.IfBranch::body).toList();
        }
        if (stmt instanceof VJavaAst.MatchStatement match) {
            List<List<VJavaAst.Statement>> blocks = new ArrayList<>();
            match.cases().forEach(c -> blocks.add(c.body()));
            if (match.defaultBody() != null) {
                blocks.add(match.defaultBody());
            }
            return blocks;
        }
        if (stmt instanceof VJavaAst.MenuStatement menu) {
            return menu.choices().stream().map(ScriptRuntime::choiceBlock).toList();
        }
        if (stmt instanceof VJavaAst.RandomStatement random) {
            return random.branches().stream().map(VJavaAst.RandomBranch::body).toList();
        }
        if (stmt instanceof VJavaAst.RepeatStatement repeat) {
            return List.of(repeat.body());
        }
        if (stmt instanceof VJavaAst.WhileStatement loop) {
            return List.of(loop.body());
        }
        return List.of();
    }

    /** Block einer Menüwahl; ein Inline-Sprung wird als letzte Anweisung angehängt. */
    private static List<VJavaAst.Statement> choiceBlock(VJavaAst.MenuChoice choice) {
        String inlineJump = choice.inlineJumpTarget();
        if (choice.body().isEmpty() || inlineJump == null || inlineJump.isBlank()) {
            return choice.body();
        }
        List<VJavaAst.Statement> combined = new ArrayList<>(choice.body());
        combined.add(new VJavaAst.JumpStatement(inlineJump, false, choice.sourceFile(), choice.lineNumber()));
        return List.copyOf(combined);
    }

    // ---- Core Step Loop ----

    private void stepUntilPause() {
        int steps = 0;
        while (status == Status.READY) {
            if (++steps > MAX_CONSECUTIVE_STEPS) {
                throw new IllegalStateException(
                        "Exceeded maximum consecutive non-blocking steps (" + MAX_CONSECUTIVE_STEPS
                                + ") near label '" + currentLabel + "' index " + statementIndex
                );
            }

            applyGameControl();
            if (statementIndex >= currentStatements.size()) {
                if (!popCompletedFrameOrEnd()) {
                    return;
                }
                continue;
            }

            VJavaAst.Statement stmt = currentStatements.get(statementIndex);
            if (statementGate != null && statementGate.pauseBefore(stmt)) {
                return;
            }
            this.executingStatement = stmt;
            boolean yielded;
            try {
                yielded = executeStatement(stmt);
            } catch (RuntimeException e) {
                if (statementGate != null && statementGate.pauseOnError(stmt, e)) {
                    return;
                }
                throw e;
            }
            this.executingStatement = null;
            observe(stmt);
            if (yielded && !applyGameControl()) {
                return;
            }
        }
    }

    private Consumer<VJavaAst.Statement> executionObserver;

    /**
     * Setzt einen Beobachter, der nach jeder ausgeführten Anweisung aufgerufen wird ({@code #5418}).
     *
     * @param observer Beobachter oder {@code null}
     */
    public void setExecutionObserver(Consumer<VJavaAst.Statement> observer) {
        this.executionObserver = observer;
    }

    private void observe(VJavaAst.Statement stmt) {
        if (executionObserver != null) {
            executionObserver.accept(stmt);
        }
    }

    /** Debugger-Haken vor jeder Anweisung; {@code true} hält vor ihr an (Status bleibt {@code READY}). */
    interface StatementGate {
        boolean pauseBefore(VJavaAst.Statement stmt);

        /** {@code true} hält auf der fehlerhaften Anweisung an, statt die Ausnahme weiterzureichen. */
        default boolean pauseOnError(VJavaAst.Statement stmt, RuntimeException error) {
            return false;
        }

        /** State-Sicht, die ein Java-Block erhält (Watchpoints, {@code #1263}). */
        default StateStore javaBlockState(VJavaAst.JavaBlockNode block, StateStore state) {
            return state;
        }
    }

    private StatementGate statementGate;

    void setStatementGate(StatementGate gate) {
        this.statementGate = gate;
    }

    /** Schleifen- und Lokalvariablen-Buchführung. */
    record DebugState(Map<Integer, LoopState> loops, Map<Integer, Map<String, Object>> previousLocals,
                      Map<Integer, Set<String>> addedLocals) {
    }

    DebugState captureDebugState() {
        Map<Integer, Map<String, Object>> previous = new HashMap<>();
        localVarPrevValues.forEach((depth, v) -> previous.put(depth, new HashMap<>(v)));
        Map<Integer, Set<String>> added = new HashMap<>();
        localVarAddedKeys.forEach((depth, v) -> added.put(depth, new HashSet<>(v)));
        return new DebugState(Map.copyOf(activeLoopFrames), previous, added);
    }

    void restoreDebugState(DebugState state) {
        activeLoopFrames.clear();
        activeLoopFrames.putAll(state.loops());
        localVarPrevValues.clear();
        state.previousLocals().forEach((depth, v) -> localVarPrevValues.put(depth, new HashMap<>(v)));
        localVarAddedKeys.clear();
        state.addedLocals().forEach((depth, v) -> localVarAddedKeys.put(depth, new HashSet<>(v)));
    }

    private boolean popCompletedFrameOrEnd() {
        LoopState loop = activeLoopFrames.get(callStack.size());
        if (loop != null) {
            if (loop.condition() != null) {
                if (test(loop.condition())) {
                    int iterations = loop.iterations() + 1;
                    if (iterations > maxLoopIterations) {
                        throw new ScriptExecutionException(
                                "While loop exceeded maximum iterations (" + maxLoopIterations
                                        + ") near label '" + currentLabel + "'");
                    }
                    activeLoopFrames.put(callStack.size(), new LoopState(loop.condition(), 0, iterations));
                    statementIndex = 0;
                    return true;
                }
            } else if (loop.remaining() > 0) {
                activeLoopFrames.put(callStack.size(),
                        new LoopState(null, loop.remaining() - 1, loop.iterations()));
                statementIndex = 0;
                return true;
            }
            activeLoopFrames.remove(callStack.size());
        }
        if (callStack.isEmpty()) {
            cleanupLocalsForDepth(0);
            status = Status.ENDED;
            activeDialogue = null;
            activeMenu = null;
            activeMenuAst = null;
            activeInput = null;
            activeVoicePath = null;
            notifyEnded();
            return false;
        }
        int poppingCallDepth = callStack.get(callStack.size() - 1).isCallBoundary()
                ? countCallBoundaries() : -1;
        StackFrame top = callStack.remove(callStack.size() - 1);
        if (poppingCallDepth > 0) {
            cleanupLocalsForDepth(poppingCallDepth);
        }
        if (top.isCallBoundary()) {
            gameHost.returned(top);
        }
        this.currentLabel = top.labelName();
        this.statementIndex = top.statementIndex();
        if (!top.statements().isEmpty()) {
            this.currentStatements = top.statements();
        } else if (this.currentLabel != null && projectAst.labels().containsKey(this.currentLabel)) {
            this.currentStatements = projectAst.labels().get(this.currentLabel).statements();
        } else {
            this.currentStatements = List.of();
        }
        return true;
    }

    private boolean executeStatement(VJavaAst.Statement stmt) {
        if (coverageTracker != null) {
            coverageTracker.recordStatement(stmt);
        }
        try {
            String awaited = awaitedExpression(stmt);
            if (awaited != null) {
                return executeAwait(stmt, awaited);
            }
            return execute(stmt);
        } catch (GameFault e) {
            // Bereits gemeldet: Anweisung ueberspringen, das Spiel laeuft weiter.
            statementIndex++;
            return false;
        }
    }

    private boolean execute(VJavaAst.Statement stmt) {
        if (stmt instanceof VJavaAst.JavaBlockStatement jbs) {
            executeJavaBlock(jbs.block());
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.SceneStatement ss) {
            applyTransitionEffects(ss.transitionExpr());
            sceneController.setScene(ss.bgTag(), ss.transitionExpr());
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.ShowStatement show) {
            applyTransitionEffects(show.transitionExpr());
            sceneController.showSprite(
                    show.tag(),
                    show.attributes(),
                    show.positionExpr(),
                    show.transitionExpr()
            );
            if (!show.inlineAtl().isEmpty()) {
                sceneController.attachAtlTransform(show.tag(), show.inlineAtl());
            }
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.HideStatement hide) {
            applyTransitionEffects(hide.transitionExpr());
            sceneController.hideSprite(hide.tag(), hide.transitionExpr());
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.SayStatement say) {
            enterDialoguePrompt(say);
            return true;
        }
        if (stmt instanceof VJavaAst.JumpStatement jump) {
            String target = jump.isExpression()
                    ? String.valueOf(eval(jump.targetLabel()))
                    : jump.targetLabel();
            unwindLocalBlockFrames();
            enterLabel(resolveLabelName(target.trim()));
            return false;
        }
        if (stmt instanceof VJavaAst.CallStatement call) {
            if (!call.args().isEmpty()) {
                List<Object> evaluated = new ArrayList<>(call.args().size());
                for (String argExpr : call.args()) {
                    evaluated.add(eval(argExpr));
                }
                stateStore.set("_call_args", List.copyOf(evaluated));
            }
            pushCallStackFrame(new StackFrame(currentLabel, statementIndex + 1, currentStatements, List.of(), true));
            enterLabel(resolveLabelName(call.targetLabel().trim()));
            return false;
        }
        if (stmt instanceof VJavaAst.ReturnStatement ret) {
            if (ret.expression() != null && !ret.expression().isBlank()) {
                Object val = eval(ret.expression());
                stateStore.set("_return", val);
            }
            unwindLocalBlockFrames();
            if (callStack.isEmpty()) {
                status = Status.ENDED;
                activeDialogue = null;
                activeMenu = null;
                activeMenuAst = null;
                activeInput = null;
                activeVoicePath = null;
                notifyEnded();
                return true;
            }
            popCompletedFrameOrEnd();
            return false;
        }
        if (stmt instanceof VJavaAst.PlayStatement play) {
            recordAudioEvent(new AudioEvent(
                    "play",
                    play.channel(),
                    play.assetPath(),
                    List.of(),
                    play.loop(),
                    play.fadeInSeconds(),
                    play.volume()
            ));
            if ("music".equalsIgnoreCase(play.channel())) {
                persistentAccess.unlockTrack(play.assetPath());
            }
            if (audioBridge != null) {
                double pitch = play.pitchMin()
                        + ThreadLocalRandom.current().nextDouble() * (play.pitchMax() - play.pitchMin());
                if (pitch == 1.0 && play.lowPassHz() <= 0.0) {
                    audioBridge.play(
                            play.channel(),
                            play.assetPath(),
                            play.loop(),
                            play.fadeInSeconds(),
                            play.volume(),
                            play.loopStartSeconds()
                    );
                } else {
                    audioBridge.playShaped(play.channel(), play.assetPath(), play.loop(), play.fadeInSeconds(),
                            play.volume(), play.loopStartSeconds(), pitch, play.lowPassHz());
                }
            }
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.QueueStatement queue) {
            recordAudioEvent(new AudioEvent(
                    "queue",
                    queue.channel(),
                    null,
                    queue.assetPaths(),
                    false,
                    0.0,
                    1.0
            ));
            if (audioBridge != null) {
                audioBridge.queue(queue.channel(), queue.assetPaths());
            }
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.StopStatement stop) {
            recordAudioEvent(new AudioEvent(
                    "stop",
                    stop.channel(),
                    null,
                    List.of(),
                    false,
                    stop.fadeOutSeconds(),
                    0.0
            ));
            if (audioBridge != null) {
                audioBridge.stop(stop.channel(), stop.fadeOutSeconds());
            }
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.VoiceStatement voice) {
            this.activeVoicePath = voice.assetPath();
            recordAudioEvent(new AudioEvent(
                    "voice",
                    "voice",
                    voice.assetPath(),
                    List.of(),
                    false,
                    0.0,
                    1.0
            ));
            if (audioBridge != null) {
                audioBridge.voice(voice.assetPath());
            }
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.ApplySnapshotStatement snapshot) {
            applySnapshot(snapshot);
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.NvlStatement nvl) {
            String action = nvl.action() != null ? nvl.action().trim().toLowerCase(Locale.ROOT) : "";
            switch (action) {
                case "show" -> this.nvlMode = true;
                case "hide" -> this.nvlMode = false;
                case "clear" -> this.nvlLines.clear();
                default -> engineApi.logWarn("Unknown NVL action: " + nvl.action());
            }
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.BlockRollbackStatement) {
            stateStore.blockRollback();
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.InputStatement input) {
            enterInputPrompt(input);
            return true;
        }
        if (stmt instanceof VJavaAst.MenuStatement menu) {
            enterMenuPrompt(menu);
            return true;
        }
        if (stmt instanceof VJavaAst.IfStatement ifs) {
            for (int armIdx = 0; armIdx < ifs.branches().size(); armIdx++) {
                VJavaAst.IfBranch branch = ifs.branches().get(armIdx);
                boolean matched = branch.conditionExpr() == null
                        || branch.conditionExpr().isBlank()
                        || test(branch.conditionExpr());
                if (matched) {
                    if (coverageTracker != null) {
                        coverageTracker.recordBranch(ifs.sourceFile(), ifs.lineNumber(), armIdx);
                    }
                    if (!branch.body().isEmpty()) {
                        pushNestedBlock(branch.body());
                    } else {
                        statementIndex++;
                    }
                    return false;
                }
            }
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.MatchStatement match) {
            Object subject = eval(match.subjectExpr());
            for (int caseIdx = 0; caseIdx < match.cases().size(); caseIdx++) {
                VJavaAst.MatchCase mc = match.cases().get(caseIdx);
                Object pattern = eval(mc.patternExpr());
                if (valuesMatch(subject, pattern)) {
                    if (coverageTracker != null) {
                        coverageTracker.recordBranch(match.sourceFile(), mc.lineNumber(), caseIdx);
                    }
                    if (!mc.body().isEmpty()) {
                        pushNestedBlock(mc.body());
                    } else {
                        statementIndex++;
                    }
                    return false;
                }
            }
            if (match.defaultBody() != null) {
                if (coverageTracker != null) {
                    coverageTracker.recordBranch(match.sourceFile(), match.lineNumber(), match.cases().size());
                }
                if (!match.defaultBody().isEmpty()) {
                    pushNestedBlock(match.defaultBody());
                    return false;
                }
            }
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.SetVarStatement setVar) {
            if (!setVar.isDefaultOnly() || !stateStore.has(setVar.varName())) {
                Object value = eval(setVar.expression());
                assign(setVar, value);
            }
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.HostCommandStatement host
                && VJavaAst.JAVA_CALL_NAMESPACE.equals(host.namespace())) {
            eval(host.command());
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.HostCommandStatement host) {
            HostCommandHandler handler = hostCommandHandlers.get(host.namespace());
            if (handler == null) {
                throw new ScriptExecutionException("No host handler for '" + host.namespace() + "." + host.command()
                        + "' at " + host.sourceFile() + ":" + host.lineNumber());
            }
            handler.execute(host.command(), host.arguments(),
                    expression -> eval(expression));
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.PauseStatement pause) {
            statementIndex++;
            if (pause.seconds() != null && pause.seconds() > 0.0) {
                this.pauseRemainingSeconds = pause.seconds();
                this.pauseTimed = true;
            } else {
                this.pauseRemainingSeconds = -1.0;
                this.pauseTimed = false;
            }
            this.status = Status.PAUSING;
            return true;
        }
        if (stmt instanceof VJavaAst.WithStatement withStmt) {
            applyTransitionEffects(withStmt.transitionExpr());
            if (withStmt.transitionExpr() != null && !withStmt.transitionExpr().isBlank()) {
                engineApi.setProperty("lastTransition", withStmt.transitionExpr().trim());
            }
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.WindowStatement windowStmt) {
            this.windowAction = windowStmt.action() != null ? windowStmt.action().trim() : "auto";
            engineApi.setProperty("dialogueWindowAction", this.windowAction);
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.MoveStatement move) {
            if (move.viewportRelative()) {
                sceneController.getMotionController().startRelativeViewportMove(
                        move.tag(),
                        (float) move.targetX(),
                        (float) move.targetY(),
                        move.durationSeconds(),
                        move.easing()
                );
            } else {
                sceneController.getMotionController().startMove(
                        move.tag(),
                        (float) move.targetX(),
                        (float) move.targetY(),
                        move.relative(),
                        move.durationSeconds(),
                        move.easing()
                );
            }
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.MovePathStatement path) {
            sceneController.getMotionController().startMovePath(
                    path.tag(),
                    (float) path.x1(),
                    (float) path.y1(),
                    (float) path.x2(),
                    (float) path.y2(),
                    (float) path.x3(),
                    (float) path.y3(),
                    path.durationSeconds(),
                    path.easing()
            );
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.RotateStatement rot) {
            sceneController.getMotionController().startRotate(
                    rot.tag(),
                    (float) rot.targetDegrees(),
                    rot.durationSeconds(),
                    rot.easing()
            );
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.ScaleStatement scale) {
            sceneController.getMotionController().startScale(
                    scale.tag(),
                    (float) scale.targetXZoom(),
                    (float) scale.targetYZoom(),
                    scale.durationSeconds(),
                    scale.easing()
            );
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.CollisionMaskStatement mask) {
            sceneController.getMotionController().setCollisionMask(mask.tag(), mask.layer(), mask.collidesWith());
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.HitboxStatement hitbox) {
            if ("circle".equalsIgnoreCase(hitbox.shape())) {
                sceneController.getMotionController().setCircularHitbox(hitbox.tag(), (float) hitbox.param1());
            } else {
                sceneController.getMotionController().setRectHitbox(
                        hitbox.tag(), (float) hitbox.param1(), (float) hitbox.param2());
            }
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.OnOverlapStatement overlap) {
            sceneController.getMotionController().registerOverlapTrigger(
                    overlap.tagA(), overlap.tagB(), overlap.phase(), overlap.targetLabel());
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.SolidPlatformStatement platform) {
            sceneController.getMotionController().registerSolidPlatform(platform.tag(), platform.oneWay());
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.ParallelStatement parallel) {
            int savedIdx = statementIndex;
            for (VJavaAst.Statement nested : parallel.statements()) {
                executeStatement(nested);
            }
            statementIndex = savedIdx + 1;
            return false;
        }
        if (stmt instanceof VJavaAst.WaitMoveStatement waitMove) {
            statementIndex++;
            if (sceneController.getMotionController().hasActiveTween(waitMove.tag())) {
                this.waitingMoveTag = waitMove.tag();
                this.status = Status.PAUSING;
                return true;
            }
            return false;
        }
        if (stmt instanceof VJavaAst.CameraFollowStatement cam) {
            if (cam.targetTag() == null || cam.targetTag().isBlank()) {
                sceneController.getMotionController().disableCameraFollow();
            } else {
                sceneController.getMotionController().enableCameraFollow(
                        cam.targetTag(), (float) cam.smoothFactor());
            }
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.TriggerZoneStatement zone) {
            sceneController.getMotionController().registerTriggerZone(
                    zone.zoneId(),
                    (float) zone.x(),
                    (float) zone.y(),
                    (float) zone.width(),
                    (float) zone.height(),
                    "call".equalsIgnoreCase(zone.action()),
                    zone.targetLabel()
            );
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.WasdInitStatement wasdInit) {
            sceneController.getMotionController().enableWasd(
                    wasdInit.tag(),
                    (float) wasdInit.speedPxPerSec(),
                    wasdInit.minX() != null ? wasdInit.minX().floatValue() : null,
                    wasdInit.minY() != null ? wasdInit.minY().floatValue() : null,
                    wasdInit.maxX() != null ? wasdInit.maxX().floatValue() : null,
                    wasdInit.maxY() != null ? wasdInit.maxY().floatValue() : null,
                    wasdInit.normalizeDiagonal(),
                    (float) wasdInit.friction(),
                    (float) wasdInit.acceleration(),
                    wasdInit.autoFlip(),
                    wasdInit.dashKey()
            );
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.WasdStopStatement wasdStop) {
            sceneController.getMotionController().disableWasd(wasdStop.tag());
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.PhysicsInitStatement physInit) {
            sceneController.getMotionController().enablePhysics(
                    physInit.tag(),
                    (float) physInit.gravityPxPerSec2(),
                    (float) physInit.jumpForcePxPerSec(),
                    (float) physInit.groundY()
            );
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.PhysicsStopStatement physStop) {
            sceneController.getMotionController().disablePhysics(physStop.tag());
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.OnCollideStatement collide) {
            sceneController.getMotionController().registerCollisionTrigger(
                    collide.tagA(),
                    collide.tagB(),
                    collide.targetLabel()
            );
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.PatrolStatement patrol) {
            sceneController.getMotionController().startPatrol(
                    patrol.tag(), (float) patrol.x1(), (float) patrol.y1(),
                    (float) patrol.x2(), (float) patrol.y2(),
                    (float) patrol.speedPxPerSec(), patrol.pingPong());
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.FollowStatement follow) {
            sceneController.getMotionController().startFollow(
                    follow.tag(), follow.targetTag(), (float) follow.speedPxPerSec(),
                    (float) follow.stopRadius(), (float) follow.resumeRadius());
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.AfterTimerStatement timer) {
            scheduledTimers.add(new ScheduledTimer(
                    Math.max(0.0, timer.delaySeconds()),
                    "call".equalsIgnoreCase(timer.action()),
                    timer.targetLabel()));
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.CameraClampStatement clamp) {
            sceneController.getMotionController().setCameraClamp(
                    (float) clamp.minX(), (float) clamp.minY(),
                    (float) clamp.maxX(), (float) clamp.maxY());
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.OnInteractStatement interact) {
            sceneController.getMotionController().registerInteractTrigger(
                    interact.targetTag(), (float) interact.maxDistancePx(),
                    interact.targetLabel(), "call".equalsIgnoreCase(interact.action()));
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.RepeatStatement rep) {
            Object rawCount = eval(rep.countExpr());
            int count = rawCount instanceof Number n ? n.intValue() : 0;
            if (count > maxLoopIterations) {
                throw new ScriptExecutionException(
                        "Repeat loop count (" + count + ") exceeds limit (" + maxLoopIterations + ")");
            }
            if (count <= 0 || rep.body().isEmpty()) {
                statementIndex++;
                return false;
            }
            pushNestedBlock(rep.body());
            activeLoopFrames.put(callStack.size(), new LoopState(null, count - 1, 1));
            return false;
        }
        if (stmt instanceof VJavaAst.WhileStatement wh) {
            boolean cond = test(wh.conditionExpr());
            if (!cond || wh.body().isEmpty()) {
                statementIndex++;
                return false;
            }
            pushNestedBlock(wh.body());
            activeLoopFrames.put(callStack.size(), new LoopState(wh.conditionExpr(), 0, 1));
            return false;
        }
        if (stmt instanceof VJavaAst.AnimStateStatement anim) {
            sceneController.getMotionController().registerAnimState(
                    anim.tag(), anim.idleAttr(), anim.walkAttr(), anim.jumpAttr());
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.ColliderWallStatement wall) {
            List<Rect2f> rects = new ArrayList<>(wall.boxes().size());
            for (VJavaAst.ColliderBox box : wall.boxes()) {
                rects.add(new Rect2f((float) box.x(), (float) box.y(),
                        (float) box.width(), (float) box.height()));
            }
            sceneController.getMotionController().addCompoundCollider(wall.id(), rects);
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.ShakeLayerStatement shake) {
            sceneController.getSceneGraph().shakeLayer(
                    shake.layerName(), (float) shake.amplitudePx(), (float) shake.durationSeconds());
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.KnockbackStatement kb) {
            sceneController.getMotionController().applyKnockback(
                    kb.tag(), (float) kb.vx(), (float) kb.vy(), (float) kb.invulnSeconds(), 6.0f);
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.ClimbZoneStatement cz) {
            sceneController.getMotionController().addClimbZone(
                    cz.id(), (float) cz.x(), (float) cz.y(), (float) cz.width(), (float) cz.height());
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.MovingPlatformStatement mp) {
            sceneController.getMotionController().registerMovingPlatform(
                    mp.tag(), (float) mp.x1(), (float) mp.y1(),
                    (float) mp.x2(), (float) mp.y2(), (float) mp.speedPxPerSec(), mp.oneWay());
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.AttractStatement at) {
            sceneController.getMotionController().registerAttract(
                    at.tag(), at.targetTag(), (float) at.radiusPx(), (float) at.speedPxPerSec());
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.SpawnStatement sp) {
            sceneController.spawnSprite(
                    sp.tag(),
                    sp.assetOrTag(),
                    sp.x() != null ? sp.x().floatValue() : null,
                    sp.y() != null ? sp.y().floatValue() : null);
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.DespawnStatement ds) {
            sceneController.despawnSprite(ds.tag());
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.OnTweenEndStatement ote) {
            sceneController.getMotionController().registerTweenEndTrigger(
                    ote.tag(), ote.targetLabel(), "call".equalsIgnoreCase(ote.action()));
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.OnEventStatement oe) {
            eventListenerBindings.add(new EventListenerBinding(
                    oe.eventName(), "call".equalsIgnoreCase(oe.action()), oe.targetLabel()));
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.SpawnCutsceneStatement sc) {
            String resolved = resolveLabelName(sc.targetLabel().trim());
            VJavaAst.LabelNode lbl = projectAst.labels().get(resolved);
            if (lbl != null && !lbl.statements().isEmpty()) {
                CutsceneCoroutine co = new CutsceneCoroutine(lbl.statements());
                if (advanceCutsceneCoroutine(co)) {
                    activeCutscenes.add(co);
                }
            }
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.RandomStatement rnd) {
            double totalWeight = 0.0;
            for (VJavaAst.RandomBranch branch : rnd.branches()) {
                totalWeight += Math.max(0.0, branch.weight());
            }
            double pick = randomGenerator.nextDouble() * totalWeight;
            double acc = 0.0;
            int selectedIdx = rnd.branches().size() - 1;
            for (int i = 0; i < rnd.branches().size(); i++) {
                acc += Math.max(0.0, rnd.branches().get(i).weight());
                if (pick < acc) {
                    selectedIdx = i;
                    break;
                }
            }
            VJavaAst.RandomBranch chosen = rnd.branches().get(selectedIdx);
            if (coverageTracker != null) {
                coverageTracker.recordBranch(rnd.sourceFile(), chosen.lineNumber(), selectedIdx);
            }
            if (!chosen.body().isEmpty()) {
                pushNestedBlock(chosen.body());
            } else {
                statementIndex++;
            }
            return false;
        }
        if (stmt instanceof VJavaAst.SetBlockStatement sb) {
            List<Object> vals = new ArrayList<>(sb.assignments().size());
            for (VJavaAst.SetVarStatement sv : sb.assignments()) {
                vals.add(eval(sv.expression()));
            }
            for (int i = 0; i < sb.assignments().size(); i++) {
                assign(sb.assignments().get(i), vals.get(i));
            }
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.LocalVarStatement lv) {
            int depth = countCallBoundaries();
            Map<String, Object> prevs = localVarPrevValues.computeIfAbsent(depth, k -> new LinkedHashMap<>());
            Set<String> added = localVarAddedKeys.computeIfAbsent(depth, k -> new LinkedHashSet<>());
            if (!prevs.containsKey(lv.varName()) && !added.contains(lv.varName())) {
                if (stateStore.has(lv.varName())) {
                    prevs.put(lv.varName(), stateStore.get(lv.varName()));
                } else {
                    added.add(lv.varName());
                }
            }
            Object val = eval(lv.expression());
            stateStore.set(lv.varName(), val);
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.PreloadStatement preload) {
            if (preloadHandler != null) {
                if (preload.chapter()) {
                    preloadHandler.preloadChapter(preload.target());
                } else {
                    preloadHandler.preloadAsset(preload.target());
                }
            }
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.TimeScaleStatement ts) {
            sceneController.setTimeScale((float) ts.factor());
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.AttachStatement att) {
            sceneController.getMotionController().attachChild(
                    att.childTag(), att.parentTag(), (float) att.offsetX(), (float) att.offsetY());
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.YSortStatement ys) {
            sceneController.setYSortEnabled(ys.enabled());
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.PointClickInitStatement pc) {
            sceneController.getMotionController().enablePointClick(
                    pc.tag(),
                    (float) pc.speedPxPerSec(),
                    pc.minX() != null ? pc.minX().floatValue() : null,
                    pc.minY() != null ? pc.minY().floatValue() : null,
                    pc.maxX() != null ? pc.maxX().floatValue() : null,
                    pc.maxY() != null ? pc.maxY().floatValue() : null);
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.SurfaceFrictionStatement sf) {
            sceneController.getMotionController().addSurfaceFrictionZone(
                    sf.id(), (float) sf.x(), (float) sf.y(),
                    (float) sf.width(), (float) sf.height(), (float) sf.frictionFactor());
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.ImpulseStatement imp) {
            sceneController.getMotionController().applyImpulse(
                    imp.tag(), (float) imp.vx(), (float) imp.vy());
            statementIndex++;
            return false;
        }
        if (interpreter3d.execute(stmt)) {
            if (stmt instanceof VJavaAst.Explore3DStatement explore && !"off".equals(explore.mode())
                    && !interpreter3d.simulation().settings().together()) {
                // Exklusiv: das Skript haelt hier an, bis ein Klick oder eine Zone springt.
                activeDialogue = null;
                status = Status.EXPLORING;
                notifyCheckpoint();
                return true;
            }
            statementIndex++;
            return false;
        }
        if (stmt instanceof VJavaAst.Wasd3DInitStatement wasd3d) {
            stateStore.set("scene3d.wasd.speed", wasd3d.speed());
            stateStore.set("scene3d.wasd.fov", wasd3d.fovDegrees());
            stage3d.setFovDegrees((float) wasd3d.fovDegrees());
            statementIndex++;
            return false;
        }
        throw new IllegalStateException("Unsupported AST statement type: " + stmt.getClass().getName());
    }

    /** Figur und Physik weiterrechnen; {@code true}, wenn ein Klick oder eine Zone gesprungen ist. */
    private boolean simulate3d(double seconds) {
        boolean together = interpreter3d.simulation().settings().together();
        boolean walking = together ? status != Status.WAITING_MENU && status != Status.WAITING_INPUT
                : status == Status.EXPLORING;
        de.swfdtf.graphics.stage3d.Stage3DSimulation simulation = interpreter3d.simulation();
        if (gameHost.code() != null) {
            simulation.setExtraClickable(gameHost.clickIds());
        }
        String target = interpreter3d.simulate(seconds, walking);
        simulation.takeClicked().forEach(gameHost::click);
        simulation.takeEnteredZones().forEach(gameHost::zone);
        // Fuer Hinweise in Screens: welches Objekt E gerade ausloesen wuerde.
        String near = interpreter3d.simulation().target();
        if (!near.equals(stateStore.getString("world3d_target", ""))) {
            stateStore.set("world3d_target", near);
        }
        if (target == null) {
            return false;
        }
        if (status == Status.EXPLORING) {
            // Rollback fuehrt an die Stelle zurueck, an der geklickt wurde.
            notifyCheckpoint();
        }
        activeDialogue = null;
        activeMenu = null;
        activeMenuAst = null;
        activeInput = null;
        activeVoicePath = null;
        pauseTimed = false;
        pauseRemainingSeconds = 0.0;
        waitingMoveTag = null;
        status = Status.READY;
        unwindLocalBlockFrames();
        enterLabel(target);
        // Erkundet das Ziel-Label gleich weiter (z. B. eine Gebietszone), bleiben Laufziel und Zeiger erhalten.
        status = Status.READY;
        stepUntilPause();
        if (!together && status != Status.EXPLORING) {
            interpreter3d.simulation().stop();
        }
        return true;
    }

    /**
     * Eingaben fuer das Begehen der 3D-Welt, gueltig fuer das naechste {@link #update}.
     *
     * @param input    Eingaben
     * @param menuOpen ein Menue liegt darueber: Figur und Physik stehen
     */
    public void setStage3dInput(de.swfdtf.graphics.stage3d.Stage3DInput input, boolean menuOpen) {
        interpreter3d.input(input, menuOpen);
    }

    /**
     * Begeh-Simulation (Debug-Ansicht, Stick, Modus).
     *
     * @return Simulation
     */
    public de.swfdtf.graphics.stage3d.Stage3DSimulation getStage3dSimulation() {
        return interpreter3d.simulation();
    }

    /** Modelldreiecke vom Dienst der Plattform; ohne ihn zaehlt die Kastengroesse der Vorlage. */
    private float[] stageTriangles(String path) {
        var meshes = engineApi.getService(de.swfdtf.graphics.stage3d.Stage3DMeshes.class);
        return meshes != null ? meshes.triangles(path) : new float[0];
    }

    private Object eval(String expression) {
        VJavaAst.Statement current = statementIndex >= 0 && statementIndex < currentStatements.size()
                ? currentStatements.get(statementIndex) : null;
        return ConditionEvaluator.evaluate(expression, stateStore, persistentAccess,
                name -> interpreter3d.lookup(name, current));
    }

    private boolean test(String expression) {
        try {
            return ConditionEvaluator.isTruthy(eval(expression));
        } catch (GameFault e) {
            return false;
        }
    }

    private void assign(VJavaAst.SetVarStatement statement, Object value) {
        if (!interpreter3d.assign(statement.varName(), value, statement.sourceFile(), statement.lineNumber())) {
            stateStore.set(statement.varName(), value);
        }
    }

    /**
     * 3D-Buehne dieses Laufs; Skript, Steuerung und Physik schreiben sie, der Renderer liest sie.
     *
     * @return Buehne
     */
    public de.swfdtf.graphics.stage3d.Stage3D getStage3d() {
        return stage3d;
    }

    /**
     * Nach dem Neuladen: baut gezeigte {@code room3d}-Raeume, deren Definition sich geaendert hat, neu auf. Kamera
     * und Objekte ausserhalb des Raums bleiben.
     *
     * @param previous Laufzeit vor dem Neuladen
     */
    public void reapplyRooms3d(ScriptRuntime previous) {
        interpreter3d.reapply(previous.interpreter3d);
    }

    private void handleCollisionJump(String targetLabel) {
        if (targetLabel == null || targetLabel.isBlank() || status == Status.ENDED) {
            return;
        }
        String trimmed = targetLabel.trim();
        if (projectAst.labels().containsKey(trimmed)) {
            jumpToLabel(trimmed);
        } else {
            engineApi.logWarn("Collision jump target label not found: " + trimmed);
        }
    }

    private void handleSubroutineCallback(String targetLabel) {
        if (targetLabel == null || targetLabel.isBlank() || status == Status.ENDED) {
            return;
        }
        String trimmed = targetLabel.trim();
        if (!projectAst.labels().containsKey(trimmed)) {
            engineApi.logWarn("Subroutine callback target label not found: " + trimmed);
            return;
        }
        Status prevStatus = this.status;
        DialoguePrompt prevDialogue = this.activeDialogue;
        MenuPrompt prevMenu = this.activeMenu;
        VJavaAst.MenuStatement prevMenuAst = this.activeMenuAst;
        InputPrompt prevInput = this.activeInput;
        GameHost.Pending prevPending = gameHost.pending();

        int baseDepth = callStack.size();
        pushCallStackFrame(new StackFrame(currentLabel, statementIndex, currentStatements, List.of(), true));
        enterLabel(trimmed);
        this.status = Status.READY;

        int steps = 0;
        while (status == Status.READY && callStack.size() > baseDepth) {
            if (++steps > MAX_CONSECUTIVE_STEPS) {
                throw new IllegalStateException("Exceeded maximum steps inside callback label '" + trimmed + "'");
            }
            if (statementIndex >= currentStatements.size()) {
                popCompletedFrameOrEnd();
            } else {
                VJavaAst.Statement callbackStmt = currentStatements.get(statementIndex);
                executeStatement(callbackStmt);
                observe(callbackStmt);
            }
        }
        if (callStack.size() == baseDepth && status == Status.READY) {
            this.status = prevStatus;
            this.activeDialogue = prevDialogue;
            this.activeMenu = prevMenu;
            this.activeMenuAst = prevMenuAst;
            this.activeInput = prevInput;
            gameHost.setPending(prevPending);
        }
    }

    private void handleMotionTweenComplete(String completedTag) {
        if (status == Status.PAUSING && waitingMoveTag != null && waitingMoveTag.equals(completedTag)) {
            waitingMoveTag = null;
            status = Status.READY;
            stepUntilPause();
        }
    }

    private static boolean valuesMatch(Object a, Object b) {
        if (a instanceof Number numA && b instanceof Number numB) {
            return Math.abs(numA.doubleValue() - numB.doubleValue()) <= 1.0e-9;
        }
        return Objects.equals(a, b);
    }

    private void enterDialoguePrompt(VJavaAst.SayStatement say) {
        String speakerId = (say.speakerId() != null && !say.speakerId().isBlank()) ? say.speakerId().trim() : null;
        VJavaAst.CharacterDef charDef = speakerId != null ? projectAst.characters().get(speakerId) : null;
        String speakerName = charDef != null
                ? interpolateText(charDef.displayName())
                : speakerId;
        String speakerColor = charDef != null ? charDef.colorHex() : null;

        String rawText = say.text() != null ? say.text() : "";
        String localizedText = resolveLocalizedDialogue(say, rawText);
        String interpolated = interpolateText(localizedText);
        String lineId = buildLineId(say);
        boolean alreadyRead = persistentAccess.isLineRead(lineId);

        applyTransitionEffects(say.transitionExpr());
        if (nvlMode) {
            String formatted = (speakerName != null && !speakerName.isBlank())
                    ? speakerName + ": " + interpolated
                    : interpolated;
            nvlLines.add(formatted);
        }

        this.activeDialogue = new DialoguePrompt(
                lineId,
                speakerId,
                speakerName,
                speakerColor,
                rawText,
                interpolated,
                activeVoicePath,
                say.transitionExpr(),
                alreadyRead,
                nvlMode
        );
        this.activeMenu = null;
        this.activeMenuAst = null;
        this.activeInput = null;
        this.status = Status.WAITING_DIALOGUE;

        notifyCheckpoint();
        persistentAccess.markLineRead(lineId);
    }

    private void enterMenuPrompt(VJavaAst.MenuStatement menu) {
        buildMenuPrompt(menu);
        notifyCheckpoint();
    }

    private void buildMenuPrompt(VJavaAst.MenuStatement menu) {
        List<ChoiceOption> options = new ArrayList<>(menu.choices().size());
        for (int i = 0; i < menu.choices().size(); i++) {
            VJavaAst.MenuChoice choice = menu.choices().get(i);
            boolean hasCondition = choice.conditionExpr() != null && !choice.conditionExpr().isBlank();
            boolean condPassed = !hasCondition
                    || test(choice.conditionExpr());
            boolean enabled = hasCondition ? condPassed : !choice.disabledWhenFalse();
            boolean visible = condPassed || choice.disabledWhenFalse();
            String labelText = resolveLocalizedUiText(choice.text());
            String label = interpolateText(labelText);
            options.add(new ChoiceOption(i, label, enabled, visible, choice));
        }

        String caption = menu.caption() != null ? interpolateText(resolveLocalizedUiText(menu.caption())) : null;
        double initialRemaining = menu.timeoutSeconds() != null ? Math.max(0.0, menu.timeoutSeconds()) : 0.0;

        this.activeMenu = new MenuPrompt(caption, menu.timeoutSeconds(), initialRemaining, options);
        this.activeMenuAst = menu;
        this.activeDialogue = null;
        this.activeInput = null;
        this.status = Status.WAITING_MENU;
    }

    private void enterInputPrompt(VJavaAst.InputStatement input) {
        buildInputPrompt(input);
        notifyCheckpoint();
    }

    private void buildInputPrompt(VJavaAst.InputStatement input) {
        String promptText = input.prompt() != null ? interpolateText(resolveLocalizedUiText(input.prompt())) : "";
        String defaultVal = input.defaultValue() != null ? interpolateText(input.defaultValue()) : "";

        this.activeInput = new InputPrompt(
                input.targetVar(),
                promptText,
                defaultVal,
                input.allowChars(),
                input.maxLength()
        );
        this.activeDialogue = null;
        this.activeMenu = null;
        this.activeMenuAst = null;
        this.status = Status.WAITING_INPUT;
    }

    private void executeTopLevelJavaBlocks() {
        for (VJavaAst.JavaBlockNode block : projectAst.topLevelJavaBlocks()) {
            executeJavaBlock(block);
        }
    }

    private void executeJavaBlock(VJavaAst.JavaBlockNode block) {
        if (compiledBlocks == null) {
            compile();
        }
        VJavaExecutable exec = compiledBlocks.requireExecutable(block.id());
        try {
            exec.execute(statementGate == null ? stateStore : statementGate.javaBlockState(block, stateStore),
                    persistentAccess, engineApi, sceneController);
        } catch (Exception e) {
            String message = "Error executing VJava block '" + block.id() + "' ("
                    + block.sourceFile() + ":" + block.lineNumber() + "): " + e.getMessage();
            engineApi.logError(message, e);
            throw new IllegalStateException(message, e);
        }
    }

    private void registerAssetsAndTransforms() {
        for (VJavaAst.ImageDef img : projectAst.images().values()) {
            sceneController.registerImageDefinition(img.fullKey(), img.assetPath());
        }
        for (VJavaAst.LayeredImageDef layered : projectAst.layeredImages().values()) {
            registerLayeredImage(layered);
        }
        for (VJavaAst.TransformDef transformDef : projectAst.transforms().values()) {
            Transform2D transform = new Transform2D();
            applyAtlToTransform(transformDef.steps(), transform);
            sceneController.registerTransform(transformDef.name(), transform);
            sceneController.registerTransformSteps(transformDef.name(), transformDef.steps());
        }
    }

    private void registerLayeredImage(VJavaAst.LayeredImageDef layered) {
        sceneController.registerLayeredImage(layered);
        String basePath = null;
        String defaultFallback = null;
        for (VJavaAst.LayeredEntry entry : layered.entries()) {
            if (entry instanceof VJavaAst.AlwaysLayerEntry always) {
                basePath = stripQuotes(always.assetOrExpr());
            } else if (entry instanceof VJavaAst.GroupLayerEntry group) {
                for (VJavaAst.AttributeEntry attr : group.attributes()) {
                    String path = stripQuotes(attr.assetOrExpr());
                    if (!path.isBlank()) {
                        sceneController.registerImageDefinition(layered.name() + " " + attr.name(), path);
                        if (attr.isDefault() && defaultFallback == null) {
                            defaultFallback = path;
                        }
                    }
                }
            }
        }
        if (basePath != null && !basePath.isBlank()) {
            sceneController.registerImageDefinition(layered.name(), basePath);
        } else if (defaultFallback != null) {
            sceneController.registerImageDefinition(layered.name(), defaultFallback);
        }
    }

    private void initializeDefaultVariables() {
        for (VJavaAst.SetVarStatement dv : projectAst.defaultVariables()) {
            if (!stateStore.has(dv.varName())) {
                Object val = eval(dv.expression());
                stateStore.set(dv.varName(), val);
            }
        }
    }

    private void enterLabel(String labelName) {
        String resolvedName = resolveLabelName(labelName);
        VJavaAst.LabelNode label = projectAst.labels().get(resolvedName);
        if (label == null) {
            throw new IllegalArgumentException("Unknown script label: '" + labelName + "'");
        }
        this.currentLabel = label.name();
        this.currentStatements = label.statements();
        this.statementIndex = 0;
        gameHost.setPending(null);
        gameHost.onLabel(label.name());
        if (labelListener != null) {
            labelListener.accept(label.name());
        }
        for (Consumer<String> listener : List.copyOf(labelListeners)) {
            listener.accept(label.name());
        }
    }

    private void notifyEnded() {
        for (Runnable listener : List.copyOf(endListeners)) {
            listener.run();
        }
    }

    String resolveLabelName(String rawTarget) {
        if (rawTarget == null) {
            return null;
        }
        String trimmed = rawTarget.trim();
        if (projectAst.labels().containsKey(trimmed)) {
            return trimmed;
        }
        if (currentLabel != null) {
            int dotIdx = currentLabel.lastIndexOf('.');
            if (dotIdx > 0) {
                String ns = currentLabel.substring(0, dotIdx);
                String rel = trimmed.startsWith(".") ? ns + trimmed : ns + "." + trimmed;
                if (projectAst.labels().containsKey(rel)) {
                    return rel;
                }
            }
        }
        return trimmed;
    }

    private int countCallBoundaries() {
        int c = 0;
        for (StackFrame sf : callStack) {
            if (sf.isCallBoundary()) {
                c++;
            }
        }
        return c;
    }

    private void cleanupLocalsForDepth(int depth) {
        Map<String, Object> prevs = localVarPrevValues.remove(depth);
        if (prevs != null) {
            for (Map.Entry<String, Object> entry : prevs.entrySet()) {
                stateStore.set(entry.getKey(), entry.getValue());
            }
        }
        Set<String> added = localVarAddedKeys.remove(depth);
        if (added != null) {
            for (String key : added) {
                stateStore.remove(key);
            }
        }
    }

    private void pushNestedBlock(List<VJavaAst.Statement> childBody) {
        callStack.add(new StackFrame(currentLabel, statementIndex + 1, currentStatements, childBody, false));
        this.currentStatements = childBody;
        this.statementIndex = 0;
    }

    private void unwindLocalBlockFrames() {
        while (!callStack.isEmpty() && !callStack.get(callStack.size() - 1).isCallBoundary()) {
            activeLoopFrames.remove(callStack.size());
            callStack.remove(callStack.size() - 1);
        }
    }

    private void resetTransientState() {
        gameHost.reset();
        this.status = Status.READY;
        this.currentLabel = null;
        this.currentStatements = List.of();
        this.statementIndex = 0;
        this.executingStatement = null;
        this.callStack.clear();
        this.activeLoopFrames.clear();
        this.scheduledTimers.clear();
        this.activeCutscenes.clear();
        this.localVarPrevValues.clear();
        this.localVarAddedKeys.clear();
        this.eventListenerBindings.clear();
        this.activeDialogue = null;
        this.activeMenu = null;
        this.activeMenuAst = null;
        this.activeInput = null;
        this.nvlMode = false;
        this.nvlLines.clear();
        this.activeVoicePath = null;
        this.pauseRemainingSeconds = 0.0;
        this.pauseTimed = false;
        this.waitingMoveTag = null;
        this.windowAction = "auto";
        this.audioEvents.clear();
        interpreter3d.reset();
    }

    private String interpolateText(String raw) {
        if (raw == null) {
            return "";
        }
        String activeLang = localizationManager != null ? localizationManager.getCurrentLanguage() : "deutsch";
        String icuFormatted = IcuMessageFormatter.format(raw, activeLang, this::lookupInterpolationVariable);
        icuFormatted = IcuValueBlocks.expand(icuFormatted, activeLang, this::lookupInterpolationVariable);
        icuFormatted = GrammarMacros.elide(icuFormatted, this::lookupInterpolationVariable);
        icuFormatted = GrammarMacros.quotes(icuFormatted, activeLang);
        icuFormatted = NumeralStyle.expand(icuFormatted, activeLang, this::lookupInterpolationVariable);
        return TextTagParser.interpolateVariables(icuFormatted, this::lookupInterpolationVariable);
    }

    private Object lookupInterpolationVariable(String key) {
        if (key == null || key.isBlank()) {
            return null;
        }
        if (stateStore.has(key)) {
            return stateStore.get(key);
        }
        if (persistentAccess.has(key)) {
            return persistentAccess.get(key);
        }
        String builtIn = EngineVersion.textVariable(key);
        if (builtIn != null) {
            return builtIn;
        }
        String declined = declinedForm(key);
        if (declined != null) {
            return declined;
        }
        // #2727: {hero.gender, select, ...} liest dieselbe Variable wie die Fallformen.
        if (key.endsWith(".gender") && stateStore.has(key.replace('.', '_'))) {
            return stateStore.get(key.replace('.', '_'));
        }
        if (key.indexOf('.') >= 0 || key.indexOf('[') >= 0 || key.indexOf('(') >= 0) {
            try {
                return eval(key);
            } catch (RuntimeException ignored) {
                return null;
            }
        }
        return null;
    }

    /**
     * Fallformen wie {@code [hero.dat]} ({@code #2674}): Die Tabelle steht je Sprache in {@code translate strings}
     * als {@code old "hero.dat.female"} / {@code new "der Heldin"}; das Geschlecht aus {@code $hero_gender},
     * sonst {@code $gender}.
     */
    private String declinedForm(String key) {
        int dot = key.lastIndexOf('.');
        if (localizationManager == null || dot <= 0 || !GRAMMATICAL_CASES.contains(key.substring(dot + 1))) {
            return null;
        }
        String own = key.substring(0, dot) + "_gender";
        Object gender = stateStore.has(own) ? stateStore.get(own) : stateStore.has("gender")
                ? stateStore.get("gender") : null;
        String form = gender == null ? null : localizationManager.translateUi(key + "." + gender, "");
        if (form == null || form.isEmpty()) {
            form = localizationManager.translateUi(key, "");
        }
        return form.isEmpty() ? null : form;
    }

    private static final java.util.Set<String> GRAMMATICAL_CASES =
            java.util.Set.of("nom", "gen", "dat", "acc", "ins", "pre", "voc");

    private String buildLineId(VJavaAst.SayStatement say) {
        return VJavaLocalizationBridge.buildDialogueLineId(currentLabel, statementIndex, say);
    }

    private void applyTransitionEffects(String transitionExpr) {
        if (transitionExpr == null || transitionExpr.isBlank()) {
            return;
        }
        String normalized = transitionExpr.trim().toLowerCase(Locale.ROOT);
        if ("vpunch".equals(normalized)) {
            sceneController.getSceneGraph().setScreenShake(ScreenShake.vpunch());
        } else if ("hpunch".equals(normalized)) {
            sceneController.getSceneGraph().setScreenShake(ScreenShake.hpunch());
        }
    }

    private static void applyAtlToTransform(List<VJavaAst.AtlStep> steps, Transform2D target) {
        for (VJavaAst.AtlStep step : steps) {
            for (Map.Entry<String, String> entry : step.properties().entrySet()) {
                Float parsed = tryParseFloat(entry.getValue());
                if (parsed == null) {
                    continue;
                }
                switch (entry.getKey().trim().toLowerCase(Locale.ROOT)) {
                    case "xpos" -> target.setXpos(parsed);
                    case "ypos" -> target.setYpos(parsed);
                    case "xanchor" -> target.setXanchor(parsed);
                    case "yanchor" -> target.setYanchor(parsed);
                    case "xalign" -> target.setXalign(parsed);
                    case "yalign" -> target.setYalign(parsed);
                    case "zoom" -> target.setZoom(parsed);
                    case "xzoom" -> target.setXzoom(parsed);
                    case "yzoom" -> target.setYzoom(parsed);
                    case "rotate" -> target.setRotate(parsed);
                    case "alpha" -> target.setAlpha(parsed);
                    case "blur" -> target.setBlur(parsed);
                    case "parallax_x" -> target.setParallaxX(parsed);
                    case "parallax_y" -> target.setParallaxY(parsed);
                    default -> {
                        // Ignore non-Transform2D properties
                    }
                }
            }
            if (!step.children().isEmpty()) {
                applyAtlToTransform(step.children(), target);
            }
        }
    }

    private static Float tryParseFloat(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Float.parseFloat(raw.trim());
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private static String stripQuotes(String raw) {
        if (raw == null) {
            return "";
        }
        String trimmed = raw.trim();
        if (trimmed.length() >= 2
                && ((trimmed.startsWith("\"") && trimmed.endsWith("\""))
                || (trimmed.startsWith("'") && trimmed.endsWith("'")))) {
            return trimmed.substring(1, trimmed.length() - 1);
        }
        return trimmed;
    }

    void gameAudio(String action, String channel, String file, boolean loop) {
        recordAudioEvent(new AudioEvent(action, channel, file, List.of(), loop, 0.0, 1.0));
        if (audioBridge == null) {
            return;
        }
        if ("stop".equals(action)) {
            audioBridge.stop(channel, 0.0);
        } else {
            audioBridge.play(channel, file, loop, 0.0, 1.0, 0.0);
        }
    }

    private void recordAudioEvent(AudioEvent event) {
        audioEvents.add(event);
    }

    private void notifyCheckpoint() {
        if (checkpointListener != null) {
            checkpointListener.run();
        }
    }

    // ---- Getters & Hooks ----

    /**
     * Returns the current interpreter status.
     *
     * @return current interpreter status
     */
    public Status getStatus() {
        return status;
    }

    /**
     * Returns the active dialogue prompt.
     *
     * @return active dialogue prompt during {@link Status#WAITING_DIALOGUE}, or {@code null}
     */
    public DialoguePrompt getActiveDialogue() {
        return activeDialogue;
    }

    /**
     * Returns the active menu prompt.
     *
     * @return active menu prompt during {@link Status#WAITING_MENU}, or {@code null}
     */
    public MenuPrompt getActiveMenu() {
        return activeMenu;
    }

    /**
     * Returns the active input prompt.
     *
     * @return active input prompt during {@link Status#WAITING_INPUT}, or {@code null}
     */
    public InputPrompt getActiveInput() {
        return activeInput;
    }

    /**
     * Returns the bound mutable state store.
     *
     * @return bound mutable state store
     */
    public StateStore getStateStore() {
        return stateStore;
    }

    /**
     * Returns the bound cross-save persistent access.
     *
     * @return bound cross-save persistent access
     */
    public PersistentAccess getPersistentAccess() {
        return persistentAccess;
    }

    /**
     * Returns the bound visual stage controller.
     *
     * @return bound visual stage controller
     */
    public SceneController getSceneController() {
        return sceneController;
    }

    /**
     * Returns the bound engine API facade.
     *
     * @return bound engine API facade
     */
    public EngineAPI getEngineApi() {
        return engineApi;
    }

    /**
     * Returns the project AST executed by this runtime.
     *
     * @return project AST executed by this runtime
     */
    public VJavaAst.ProjectAst getProjectAst() {
        return projectAst;
    }

    /**
     * Returns an immutable view of recorded audio events.
     *
     * @return immutable view of recorded audio events emitted during execution
     */
    public List<AudioEvent> getAudioEvents() {
        return Collections.unmodifiableList(new ArrayList<>(audioEvents));
    }

    /**
     * Attaches the {@link PreloadHandler} that serves {@code preload} statements; without one they are no-ops.
     *
     * @param preloadHandler preload handler (nullable)
     */
    public void setPreloadHandler(PreloadHandler preloadHandler) {
        this.preloadHandler = preloadHandler;
    }

    /**
     * Empfänger für Host-Befehle eines Namensraums ({@code #4848}).
     */
    @FunctionalInterface
    public interface HostCommandHandler {
        /**
         * Führt einen Befehl aus.
         *
         * @param command   Befehlsname ohne Namensraum
         * @param arguments unausgewertete Argumenttexte
         * @param evaluator wertet einen Ausdruck gegen den Skript-State aus
         */
        void execute(String command, List<String> arguments, Function<String, Object> evaluator);
    }

    /**
     * Registriert den Empfänger für {@code <namespace>.<command>(...)}-Anweisungen ({@code #4848}).
     *
     * @param namespace Namensraum, z. B. {@code vfx}
     * @param handler   Empfänger
     */
    public void setHostCommandHandler(String namespace, HostCommandHandler handler) {
        hostCommandHandlers.put(namespace, handler);
    }

    /**
     * Attaches an {@link AudioBridge} callback for live audio playback integration.
     *
     * @param audioBridge audio bridge implementation (nullable)
     */
    public void setAudioBridge(AudioBridge audioBridge) {
        this.audioBridge = audioBridge;
    }

    /**
     * Returns the currently attached {@link AudioBridge}, or {@code null}.
     *
     * @return attached {@link AudioBridge}, or {@code null}
     */
    public AudioBridge getAudioBridge() {
        return audioBridge;
    }

    /**
     * Attaches a {@link LocalizationManager} for live dialogue and choice text translation.
     *
     * @param localizationManager localization manager (nullable)
     */
    public void setLocalizationManager(LocalizationManager localizationManager) {
        this.localizationManager = localizationManager;
    }

    /**
     * Returns the attached or service-registered {@link LocalizationManager}.
     *
     * @return attached {@link LocalizationManager} or service-registered fallback, if any
     */
    public LocalizationManager getLocalizationManager() {
        return localizationManager != null ? localizationManager : engineApi.getService(LocalizationManager.class);
    }

    private String resolveLocalizedDialogue(VJavaAst.SayStatement say, String fallback) {
        LocalizationManager lm = getLocalizationManager();
        if (lm == null) {
            return fallback;
        }
        String labelLineKey = (currentLabel != null ? currentLabel : "") + "_" + say.lineNumber();
        String byLine = lm.translateDialogue(labelLineKey, fallback);
        if (!Objects.equals(byLine, fallback)) {
            return byLine;
        }
        return lm.translateDialogue(buildLineId(say), fallback);
    }

    /**
     * The line of a dialogue prompt in another language, for dual subtitles ({@code #2080}).
     *
     * @param prompt   active prompt
     * @param language language name, or {@code original} for the script text
     * @return interpolated text; the script text if no translation exists
     */
    public String dialogueTextIn(String language, DialoguePrompt prompt) {
        String raw = prompt.rawText() != null ? prompt.rawText() : "";
        LocalizationManager lm = getLocalizationManager();
        if (lm == null || "original".equals(language)) {
            return interpolateText(raw);
        }
        return interpolateText(lm.translateDialogueTo(language, prompt.lineId(), raw));
    }

    private String resolveLocalizedUiText(String fallback) {
        LocalizationManager lm = getLocalizationManager();
        return lm != null ? lm.translateUi(fallback, fallback) : fallback;
    }

    /**
     * Setzt einen Beobachter, der jedes betretene Label meldet, auch solche ohne Interaktionspunkt.
     *
     * @param labelListener Beobachter oder {@code null}
     */
    public void setLabelListener(java.util.function.Consumer<String> labelListener) {
        this.labelListener = labelListener;
    }

    /**
     * Registriert einen zusätzlichen Beobachter für betretene Labels ({@code #5836}).
     *
     * @param listener Beobachter (nicht {@code null})
     */
    public void addLabelListener(Consumer<String> listener) {
        labelListeners.add(Objects.requireNonNull(listener, "listener must not be null"));
    }

    /**
     * Registriert einen Beobachter, der beim regulären Skriptende ({@link Status#ENDED}) ausgelöst wird
     * ({@code #5836}).
     *
     * @param listener Beobachter (nicht {@code null})
     */
    public void addEndListener(Runnable listener) {
        endListeners.add(Objects.requireNonNull(listener, "listener must not be null"));
    }

    /**
     * Sets a listener invoked immediately upon entering each interaction point
     * ({@code WAITING_DIALOGUE}, {@code WAITING_MENU}, {@code WAITING_INPUT}) so M4
     * {@code RevertableStateStore} can record deterministic rollback checkpoints.
     *
     * @param checkpointListener checkpoint callback (nullable)
     */
    public void setCheckpointListener(Runnable checkpointListener) {
        this.checkpointListener = checkpointListener;
    }

    /**
     * Returns the compiled block registry.
     *
     * @return compiled block registry, or {@code null} if {@link #compile()} has not run yet
     */
    public JavaBlockCompiler.CompiledProjectBlocks getCompiledBlocks() {
        return compiledBlocks;
    }

    /**
     * Returns the current active label name.
     *
     * @return current active label name, or {@code null} prior to {@link #start()}
     */
    public String getCurrentLabel() {
        return currentLabel;
    }

    /**
     * Returns the current statement index within the active block.
     *
     * @return current statement index within active block
     */
    public int getStatementIndex() {
        return statementIndex;
    }

    /**
     * Returns the current call/block stack depth.
     *
     * @return call stack frame count
     */
    public int getCallStackDepth() {
        return callStack.size();
    }

    /**
     * Returns an ordered snapshot of active call-stack labels (bottom to top).
     *
     * @return immutable list of label names on the call stack
     */
    public List<String> getCallStackLabels() {
        List<String> labels = new ArrayList<>(callStack.size());
        for (StackFrame frame : callStack) {
            if (frame.labelName() != null) {
                labels.add(frame.labelName());
            }
        }
        return Collections.unmodifiableList(labels);
    }

    /**
     * Liefert den aktuellen vJava-Aufrufstapel von oben nach unten mit Dateiname, Zeilennummer und Label
     * (z. B. {@code ch02.vjava:118 chapter2_intro}, {@code #5830}).
     *
     * @return unveränderliche Liste der aktiven Skript-Frames (oberster Frame zuerst)
     */
    public List<String> getScriptCallStack() {
        List<String> frames = new ArrayList<>();
        VJavaAst.Statement topStmt = executingStatement != null
                ? executingStatement
                : statementAt(currentStatements, statementIndex);
        if (topStmt != null) {
            frames.add(formatScriptFrame(topStmt, currentLabel));
        } else if (currentLabel != null) {
            VJavaAst.LabelNode node = projectAst.labels().get(currentLabel);
            String src = node != null && node.sourceFile() != null ? baseFileName(node.sourceFile()) : "<script>";
            int line = node != null ? node.lineNumber() : 0;
            frames.add(src + ":" + line + " " + currentLabel);
        }
        for (int i = callStack.size() - 1; i >= 0; i--) {
            StackFrame frame = callStack.get(i);
            if (!frame.isCallBoundary()) {
                continue;
            }
            VJavaAst.Statement callSite = statementAt(frame.statements(), frame.statementIndex() - 1);
            frames.add(formatScriptFrame(callSite, frame.labelName()));
        }
        return List.copyOf(frames);
    }

    private static String formatScriptFrame(VJavaAst.Statement stmt, String label) {
        String fileName = stmt != null && stmt.sourceFile() != null && !stmt.sourceFile().isBlank()
                ? baseFileName(stmt.sourceFile())
                : "<script>";
        int line = stmt != null ? stmt.lineNumber() : 0;
        String loc = fileName + ":" + line;
        return (label != null && !label.isBlank()) ? loc + " " + label : loc;
    }

    private static String baseFileName(String path) {
        int slash = Math.max(path.lastIndexOf('/'), path.lastIndexOf('\\'));
        return (slash >= 0 && slash + 1 < path.length()) ? path.substring(slash + 1) : path;
    }

    private void pushCallStackFrame(StackFrame frame) {
        if (callStack.size() >= MAX_CALL_STACK_DEPTH) {
            throw new IllegalStateException(
                    "Call stack overflow: maximum recursion depth " + MAX_CALL_STACK_DEPTH
                            + " exceeded at label '" + currentLabel + "'"
            );
        }
        callStack.add(frame);
    }

    /**
     * Returns whether NVL cumulative mode is active.
     *
     * @return {@code true} if NVL cumulative mode is active
     */
    public boolean isNvlMode() {
        return nvlMode;
    }

    /**
     * Returns an immutable list of accumulated NVL lines.
     *
     * @return immutable list of accumulated NVL lines
     */
    public List<String> getNvlLines() {
        return List.copyOf(nvlLines);
    }

    /**
     * Returns the currently queued or active voice path.
     *
     * @return currently queued/active voice path, or {@code null}
     */
    public String getActiveVoicePath() {
        return activeVoicePath;
    }

    /**
     * Returns the remaining timed pause duration in seconds.
     *
     * @return remaining timed pause duration in seconds ({@code -1.0} if click-waiting)
     */
    public double getPauseRemainingSeconds() {
        return pauseRemainingSeconds;
    }

    /**
     * Returns the current dialogue window action.
     *
     * @return current dialogue window action ({@code "auto"}, {@code "show"}, {@code "hide"})
     */
    public String getWindowAction() {
        return windowAction;
    }

    private void applySnapshot(VJavaAst.ApplySnapshotStatement statement) {
        for (VJavaAudioAst.SnapshotDecl snapshot : projectAst.audioSnapshots()) {
            if (snapshot.name().equals(statement.name())) {
                if (audioBridge != null) {
                    audioBridge.applySnapshot(snapshot.gainsDb(), statement.overSeconds());
                }
                return;
            }
        }
        engineApi.logWarn("Unknown audio snapshot: " + statement.name());
    }
}

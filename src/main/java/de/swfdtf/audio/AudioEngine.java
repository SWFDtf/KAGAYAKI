package de.swfdtf.audio;

import de.swfdtf.core.EngineLogger;
import de.swfdtf.core.ResourceProvider;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.state.LocalizationManager;
import de.swfdtf.state.PreferencesState;
import org.lwjgl.openal.AL;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.ALC;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.ALCCapabilities;
import org.lwjgl.system.MemoryUtil;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Central LWJGL 3 OpenAL audio engine and virtual mixer for KAGAYAKI.
 *
 * <p>Manages the four standard VN audio channels ({@code music}, {@code sound}, {@code voice},
 * {@code ambient}), gracefully degrades to deterministic headless virtual-mixer mode when
 * running headless or without an available audio device, resolves localized {@code tl/<lang>/}
 * audio assets, synchronizes mixer volumes with {@link PreferencesState}, implements
 * {@link ScriptRuntime.AudioBridge}, synthesizes character voice bleeps, exposes real-time
 * spectrum/RMS telemetry, and supports full channel snapshot/restore for M4 rollback.</p>
 */
public final class AudioEngine implements AutoCloseable, ScriptRuntime.AudioBridge {

    /** Standard background music channel name. */
    public static final String CHANNEL_MUSIC = "music";

    /** Standard sound-effects channel name. */
    public static final String CHANNEL_SOUND = "sound";

    /** Standard character voice channel name. */
    public static final String CHANNEL_VOICE = "voice";

    /** Standard ambient/environment audio channel name. */
    public static final String CHANNEL_AMBIENT = "ambient";

    /** Default voice bleep duration in seconds. */
    public static final double DEFAULT_VOICE_BLEEP_DURATION = 0.055;

    /** Default synthesis sample rate in Hz. */
    public static final int DEFAULT_SYNTH_SAMPLE_RATE = 44100;

    private static final List<String> BARE_AUDIO_FOLDERS =
            List.of("bgm", "music", "sfx", "sound", "ambient", "voice");
    private static final List<String> BARE_AUDIO_EXTENSIONS = List.of(".ogg", ".wav");
    private static final String LOG_CATEGORY = "AudioEngine";
    private static final String BLEEP_PREFIX = "__bleep__:";

    private final EngineLogger logger;
    private final boolean headless;
    private final Map<String, AudioChannel> channels = new LinkedHashMap<>();
    private final Map<String, AudioDecoder.DecodedAudio> decodedFileCache = new LinkedHashMap<>(16, 0.75f, true);
    private long decodedCacheBudgetBytes = Long.MAX_VALUE;
    private double loudnessTargetLufs = Double.NaN;
    private final SnapshotFade snapshotFade = new SnapshotFade();
    private final Map<String, AudioDecoder.DecodedAudio> registeredMemoryAudio = new LinkedHashMap<>();
    private final Map<String, AudioDecoder.DecodedAudio> bleepCache = new LinkedHashMap<>();
    private final AudioDuckingController duckingController = new AudioDuckingController();
    /** Name des Kanals für Oberflächenklänge. */
    public static final String CHANNEL_UI = "ui";

    /** Narrator track describing the picture ({@code #2199}); silent unless switched on in the preferences. */
    public static final String CHANNEL_DESCRIPTION = "description";

    private static final float DESCRIPTION_DUCK = 0.3f;
    private Runnable heldDescription;
    private float shapePitch = 1.0f;
    private float shapeLowPassHz;
    private Runnable heldVoice;

    /** Name des Gesamt-Busses für Stumm und Solo. */
    public static final String BUS_MASTER = "master";

    private final java.util.Set<String> mutedBuses = new java.util.HashSet<>();
    private String soloBus;
    private float uiDuckGain = 1.0f;
    private double uiDuckSeconds;
    private final AmbientCrossfadeMixer ambientCrossfadeMixer = new AmbientCrossfadeMixer();
    private AudioCueRegistry cueRegistry = new AudioCueRegistry();
    private ClosedCaptionQueue closedCaptionQueue = new ClosedCaptionQueue();
    private VoicePlaybackBookmark voiceBookmark = new VoicePlaybackBookmark();
    private long voiceSequence = 1L;
    private final float[] listenerPosition = new float[] {0.0f, 0.0f, 0.0f};
    private final float[] listenerForward = new float[] {0.0f, 0.0f, -1.0f};
    private final float[] listenerUp = new float[] {0.0f, 1.0f, 0.0f};

    private Path projectRoot;
    private volatile ResourceProvider resourceProvider;
    private String originalVoiceLanguage;
    private PreferencesState preferencesState;
    private LocalizationManager localizationManager;

    private long alDevice = MemoryUtil.NULL;
    private long alContext = MemoryUtil.NULL;
    private boolean initialized = false;
    private boolean openAlActive = false;
    private boolean disposed = false;

    /**
     * Creates an {@code AudioEngine} with default preferences, no project root, and hardware OpenAL enabled.
     */
    public AudioEngine() {
        this(null, new PreferencesState(), null, new EngineLogger(), false);
    }

    /**
     * Creates an {@code AudioEngine} rooted at {@code projectRoot} with explicit headless mode.
     *
     * @param projectRoot project directory for resolving relative audio paths (nullable)
     * @param headless    {@code true} to force virtual-mixer mode without touching native OpenAL devices
     */
    public AudioEngine(Path projectRoot, boolean headless) {
        this(projectRoot, new PreferencesState(), null, new EngineLogger(), headless);
    }

    /**
     * Creates a fully wired {@code AudioEngine}.
     *
     * @param projectRoot         project root directory (nullable)
     * @param preferencesState    user audio preferences (defaults to fresh {@link PreferencesState} if {@code null})
     * @param localizationManager optional localization manager for {@code tl/<lang>/} audio overrides (nullable)
     * @param logger              engine logger (must not be {@code null})
     * @param headless            {@code true} to skip native OpenAL initialization and run purely in virtual-mixer mode
     */
    public AudioEngine(
            Path projectRoot,
            PreferencesState preferencesState,
            LocalizationManager localizationManager,
            EngineLogger logger,
            boolean headless
    ) {
        this.logger = Objects.requireNonNull(logger, "logger must not be null");
        this.projectRoot = projectRoot != null ? projectRoot.toAbsolutePath().normalize() : null;
        this.preferencesState = preferencesState != null ? preferencesState : new PreferencesState();
        this.localizationManager = localizationManager;
        this.headless = headless;

        registerStandardChannels();
        syncVolumesFromPreferences();
    }

    private void registerStandardChannels() {
        channels.put(CHANNEL_MUSIC, new AudioChannel(CHANNEL_MUSIC, false));
        channels.put(CHANNEL_SOUND, new AudioChannel(CHANNEL_SOUND, false));
        channels.put(CHANNEL_VOICE, new AudioChannel(CHANNEL_VOICE, false));
        AudioChannel ambient = new AudioChannel(CHANNEL_AMBIENT, false);
        ambient.setEqualPowerCrossfade(true);
        channels.put(CHANNEL_AMBIENT, ambient);
    }

    /**
     * Initializes LWJGL 3 OpenAL ({@link ALC10} / {@link AL10}) unless {@code headless == true}
     * or no audio output device is available, in which case the engine falls back cleanly to
     * virtual-mixer mode ({@link #isOpenAlActive()}{@code == false}).
     */
    public synchronized void init() {
        if (disposed) {
            throw new IllegalStateException("AudioEngine has already been disposed");
        }
        if (initialized) {
            return;
        }

        // Der Web-Build läuft ohne Fenster, hat aber ein Audiogerät.
        if (headless && !Boolean.getBoolean("kagayaki.audio.device")) {
            this.openAlActive = false;
            logger.info(LOG_CATEGORY, "Initialized in headless virtual-mixer mode.");
        } else {
            initializeOpenAl();
        }

        for (AudioChannel channel : channels.values()) {
            channel.setOpenAlEnabled(this.openAlActive);
        }
        syncVolumesFromPreferences();
        this.initialized = true;
    }

    private void initializeOpenAl() {
        long device = MemoryUtil.NULL;
        long context = MemoryUtil.NULL;
        try {
            device = ALC10.alcOpenDevice((ByteBuffer) null);
            if (device == MemoryUtil.NULL) {
                logger.warn(LOG_CATEGORY, "No OpenAL audio device found; running in virtual-mixer mode.");
                this.openAlActive = false;
                return;
            }

            ALCCapabilities deviceCaps = ALC.createCapabilities(device);
            context = ALC10.alcCreateContext(device, (IntBuffer) null);
            if (context == MemoryUtil.NULL || !ALC10.alcMakeContextCurrent(context)) {
                if (context != MemoryUtil.NULL) {
                    ALC10.alcDestroyContext(context);
                }
                ALC10.alcCloseDevice(device);
                logger.warn(LOG_CATEGORY, "Failed to activate OpenAL context; running in virtual-mixer mode.");
                this.openAlActive = false;
                return;
            }

            AL.createCapabilities(deviceCaps);
            AL10.alListenerf(AL10.AL_GAIN, 1.0f);
            this.alDevice = device;
            this.alContext = context;
            this.openAlActive = true;
            logger.info(LOG_CATEGORY, "Initialized OpenAL hardware audio backend.");
        } catch (Throwable t) {
            if (context != MemoryUtil.NULL) {
                try {
                    ALC10.alcMakeContextCurrent(MemoryUtil.NULL);
                    ALC10.alcDestroyContext(context);
                } catch (Throwable ignored) {
                }
            }
            if (device != MemoryUtil.NULL) {
                try {
                    ALC10.alcCloseDevice(device);
                } catch (Throwable ignored) {
                }
            }
            this.alDevice = MemoryUtil.NULL;
            this.alContext = MemoryUtil.NULL;
            this.openAlActive = false;
            logger.warn(
                    LOG_CATEGORY,
                    "OpenAL unavailable (" + t.getMessage() + "); falling back to virtual-mixer mode."
            );
        }
    }

    /**
     * Returns the {@link AudioChannel} for {@code name} (case-insensitive), creating a new
     * custom channel if {@code name} is not one of the four pre-registered standard channels.
     *
     * @param name channel name (must not be {@code null} or blank)
     * @return matching {@link AudioChannel}
     */
    public synchronized AudioChannel getChannel(String name) {
        Objects.requireNonNull(name, "name must not be null");
        String normalized = name.trim().toLowerCase(Locale.ROOT);
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException("Channel name must not be blank");
        }
        AudioChannel existing = channels.get(normalized);
        if (existing != null) {
            return existing;
        }
        AudioChannel created = new AudioChannel(normalized, openAlActive);
        created.setChannelMixGain(computeChannelMixGain(normalized));
        channels.put(normalized, created);
        return created;
    }

    /**
     * Returns an unmodifiable snapshot map of all registered channels keyed by lowercase name.
     *
     * @return map of channel name to {@link AudioChannel}
     */
    public synchronized Map<String, AudioChannel> getChannels() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(channels));
    }

    /**
     * Resolves an audio asset path against {@link #getProjectRoot()} and optional
     * {@link LocalizationManager} ({@code tl/<lang>/...} fallback).
     *
     * @param assetPath relative or absolute audio asset path
     * @return resolved regular file {@link Path}, or {@code null} if not found on disk
     */
    public synchronized Path resolveAudioPath(String assetPath) {
        if (assetPath == null || assetPath.isBlank()) {
            return null;
        }
        String trimmed = assetPath.trim();
        try {
            Path directPath = Paths.get(trimmed);
            if (directPath.isAbsolute() && Files.isRegularFile(directPath)) {
                return directPath.normalize();
            }
        } catch (InvalidPathException ignored) {
            return null;
        }

        String normalized = normalizeRelativeAssetPath(trimmed);

        if (projectRoot != null) {
            if (localizationManager != null) {
                String localizedDirect = localizationManager.resolveLocalizedAsset(projectRoot, normalized);
                Path localizedPath = tryRegularFile(projectRoot, localizedDirect);
                if (localizedPath != null) {
                    return localizedPath;
                }
                if (!normalized.startsWith("assets/")) {
                    String withAssets = "assets/" + normalized;
                    String localizedWithAssets = localizationManager.resolveLocalizedAsset(projectRoot, withAssets);
                    Path localizedWithAssetsPath = tryRegularFile(projectRoot, localizedWithAssets);
                    if (localizedWithAssetsPath != null) {
                        return localizedWithAssetsPath;
                    }
                }
            }

            Path direct = tryRegularFile(projectRoot, normalized);
            if (direct != null) {
                return direct;
            }
            if (!normalized.startsWith("assets/")) {
                Path underAssets = tryRegularFile(projectRoot, "assets/" + normalized);
                if (underAssets != null) {
                    return underAssets;
                }
            }
            Path byName = resolveBareAudioName(normalized);
            if (byName != null) {
                return byName;
            }
        }

        try {
            Path standalone = Paths.get(assetPath.trim());
            if (Files.isRegularFile(standalone)) {
                return standalone.toAbsolutePath().normalize();
            }
        } catch (InvalidPathException ignored) {
            return null;
        }
        return null;
    }

    /** Kurznamen wie {@code play music rain}: sucht in den üblichen Audio-Unterordnern ({@code #1361}). */
    private Path resolveBareAudioName(String name) {
        if (name.indexOf('/') >= 0 || name.indexOf('.') >= 0) {
            return null;
        }
        for (String folder : BARE_AUDIO_FOLDERS) {
            for (String extension : BARE_AUDIO_EXTENSIONS) {
                Path found = tryRegularFile(projectRoot, "assets/audio/" + folder + "/" + name + extension);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    /**
     * Registers a decoded audio buffer in memory under {@code assetPath} so it can be played
     * via {@link #play} or {@link ScriptRuntime.AudioBridge} without reading from disk.
     *
     * @param assetPath logical asset path key (must not be {@code null} or blank)
     * @param audio     decoded audio buffer (must not be {@code null})
     */
    public synchronized void registerInMemoryAudio(String assetPath, AudioDecoder.DecodedAudio audio) {
        Objects.requireNonNull(assetPath, "assetPath must not be null");
        Objects.requireNonNull(audio, "audio must not be null");
        String trimmed = assetPath.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("assetPath must not be blank");
        }
        registeredMemoryAudio.put(trimmed, audio);
    }

    /**
     * Synchronizes all channel mix gains with the active {@link PreferencesState}
     * ({@code masterVolume * channelVolume}).
     */
    public synchronized void syncVolumesFromPreferences() {
        for (Map.Entry<String, AudioChannel> entry : channels.entrySet()) {
            entry.getValue().setChannelMixGain(computeChannelMixGain(entry.getKey()));
        }
    }

    /**
     * Returns a {@link ScriptRuntime.AudioBridge} backed by this {@code AudioEngine}.
     *
     * @return {@link ScriptRuntime.AudioBridge} instance
     */
    public ScriptRuntime.AudioBridge createScriptAudioBridge() {
        return this;
    }

    /**
     * Plays an audio asset on the specified channel, clearing any previously queued tracks on that channel.
     *
     * @param ch     channel name ({@code music}, {@code sound}, {@code voice}, {@code ambient}, etc.)
     * @param path   asset path
     * @param loop   whether playback loops continuously
     * @param fadeIn fade-in / crossfade duration in seconds
     * @param vol    target track volume in {@code [0, 1]}
     */
    @Override
    public synchronized void play(String ch, String path, boolean loop, double fadeIn, double vol) {
        play(ch, path, loop, fadeIn, vol, 0.0);
    }

    @Override
    public synchronized void playShaped(String ch, String path, boolean loop, double fadeIn, double vol,
            double loopStartSeconds, double pitch, double lowPassHz) {
        shapePitch = (float) pitch;
        shapeLowPassHz = (float) lowPassHz;
        try {
            play(ch, path, loop, fadeIn, vol, loopStartSeconds);
        } finally {
            shapePitch = 1.0f;
            shapeLowPassHz = 0.0f;
        }
    }

    @Override
    public synchronized void play(
            String ch,
            String path,
            boolean loop,
            double fadeIn,
            double vol,
            double loopStartSeconds
    ) {
        if (disposed || path == null || path.isBlank()) {
            return;
        }
        syncVolumesFromPreferences();

        String effectivePath = path.trim();
        String targetChannel = (ch == null || ch.isBlank()) ? CHANNEL_SOUND : ch;
        boolean effectiveLoop = loop;
        double effectiveVol = vol;

        if (cueRegistry != null) {
            Optional<AudioCueRegistry.AudioCue> cueOpt = cueRegistry.findCue(effectivePath);
            if (cueOpt.isPresent()) {
                AudioCueRegistry.AudioCue cue = cueOpt.get();
                effectivePath = cue.assetPath();
                if (ch == null || ch.isBlank()) {
                    targetChannel = cue.channel();
                }
                effectiveLoop = loop || cue.loop();
                if (Double.compare(vol, 1.0) == 0) {
                    effectiveVol = cue.defaultVolume();
                }
            }
        }

        String startChannel = targetChannel;
        String startPath = effectivePath;
        boolean startLoop = effectiveLoop;
        float startVol = (float) effectiveVol;
        float pitch = shapePitch;
        float lowPassHz = shapeLowPassHz;
        Runnable start = () -> {
            AudioChannel channel = getChannel(startChannel);
            channel.clearQueue();
            if (pitch == 1.0f && lowPassHz <= 0.0f) {
                startAssetOnChannel(channel, startPath, startLoop, fadeIn, startVol, loopStartSeconds);
            } else {
                // Geformte Klänge werden ganz dekodiert; Streams kennen weder Tonhöhe noch Filter.
                AudioDecoder.DecodedAudio decoded = loadOrResolveAudio(startPath);
                if (decoded != null) {
                    channel.playShaped(startPath, lowPass(decoded, lowPassHz), startLoop, Math.max(0.0, fadeIn),
                            startVol, loopStartSeconds, pitch);
                }
            }
            if (channel.isPlaying()) {
                pushAudioCaption(startChannel, path);
            }
        };
        // Beschreibung und Dialog reden nie gleichzeitig: wer später kommt, wartet auf die Lücke.
        if (CHANNEL_DESCRIPTION.equals(startChannel)) {
            if (preferencesState == null || !preferencesState.isAudioDescription()) {
                return;
            }
            if (getChannel(CHANNEL_VOICE).isPlaying()) {
                heldDescription = start;
                return;
            }
        } else if (CHANNEL_VOICE.equals(startChannel)) {
            if (getChannel(CHANNEL_DESCRIPTION).isPlaying()) {
                heldVoice = start;
                return;
            }
        }
        start.run();
    }

    /**
     * Appends one or more audio asset paths to the specified channel's playback queue.
     *
     * @param ch    channel name
     * @param paths ordered asset paths to queue
     */
    @Override
    public synchronized void queue(String ch, List<String> paths) {
        if (disposed || paths == null || paths.isEmpty()) {
            return;
        }
        String targetChannel = (ch == null || ch.isBlank()) ? CHANNEL_MUSIC : ch;
        getChannel(targetChannel).queue(paths);
    }

    /**
     * Stops playback on {@code ch} (or all channels if {@code "all"}) with optional fade-out.
     *
     * @param ch      channel name (or {@code "all"})
     * @param fadeOut fade-out duration in seconds ({@code <= 0} stops immediately)
     */
    @Override
    public synchronized void stop(String ch, double fadeOut) {
        if ("all".equalsIgnoreCase(ch) || CHANNEL_VOICE.equals(ch)) {
            heldVoice = null;
        }
        if ("all".equalsIgnoreCase(ch) || CHANNEL_DESCRIPTION.equals(ch)) {
            heldDescription = null;
        }
        if (disposed) {
            return;
        }
        double safeFadeOut = Math.max(0.0, fadeOut);
        if (ch == null || ch.isBlank() || "all".equalsIgnoreCase(ch.trim())) {
            for (AudioChannel channel : channels.values()) {
                channel.stop(safeFadeOut);
            }
            duckingController.setVoiceActive(false);
            if (safeFadeOut <= 0.0) {
                voiceBookmark.clearActivePlayback();
            }
            return;
        }
        String normalized = ch.trim().toLowerCase(Locale.ROOT);
        getChannel(normalized).stop(safeFadeOut);
        if (CHANNEL_VOICE.equals(normalized)) {
            duckingController.setVoiceActive(false);
            if (safeFadeOut <= 0.0) {
                voiceBookmark.clearActivePlayback();
            }
        }
    }

    /**
     * Originalsprache der Vertonung ({@code config voiceLanguage}, {@code #2691}).
     *
     * @param language Kürzel oder {@code null}
     */
    public synchronized void setOriginalVoiceLanguage(String language) {
        this.originalVoiceLanguage = language;
    }

    /**
     * Plays a character voice line on the {@code voice} channel.
     *
     * @param path voice audio asset path
     */
    @Override
    public synchronized void voice(String path) {
        if (disposed || path == null || path.isBlank()) {
            return;
        }
        syncVolumesFromPreferences();
        AudioChannel voiceChannel = getChannel(CHANNEL_VOICE);
        voiceChannel.clearQueue();
        String track = AudioRuntimeServices.LocalizedVoiceResolver.resolveDub(projectRoot, path,
                localizationManager != null ? localizationManager.getCurrentLanguage() : null,
                originalVoiceLanguage).path();
        startAssetOnChannel(voiceChannel, track, false, 0.0, 1.0f, 0.0);
        if (voiceChannel.isPlaying()) {
            duckingController.setVoiceActive(true);
            voiceBookmark.record("voice-" + voiceSequence++, CHANNEL_VOICE, path.trim());
            voiceBookmark.updateActivePlayback(path.trim(), 0.0);
            pushAudioCaption(CHANNEL_VOICE, path);
        } else {
            duckingController.setVoiceActive(false);
            voiceBookmark.clearActivePlayback();
        }
    }

    @Override
    public synchronized String getActiveVoiceAssetPath() {
        AudioChannel voiceChannel = channels.get(CHANNEL_VOICE);
        return (voiceChannel != null && voiceChannel.isPlaying()) ? voiceChannel.getAssetPath() : null;
    }

    @Override
    public synchronized double getActiveVoicePlaybackSeconds() {
        AudioChannel voiceChannel = channels.get(CHANNEL_VOICE);
        return (voiceChannel != null && voiceChannel.isPlaying()) ? voiceChannel.getPlaybackSeconds() : 0.0;
    }

    @Override
    public synchronized void resumeVoiceAt(String assetPath, double offsetSeconds) {
        if (disposed || assetPath == null || assetPath.isBlank()) {
            return;
        }
        syncVolumesFromPreferences();
        AudioChannel voiceChannel = getChannel(CHANNEL_VOICE);
        voiceChannel.clearQueue();
        String trimmed = assetPath.trim();
        double safeOffset = (Double.isFinite(offsetSeconds) && offsetSeconds > 0.0) ? offsetSeconds : 0.0;

        Path resolved = !isInMemoryAudio(trimmed) ? resolveAudioPath(trimmed) : null;
        if (resolved != null && OggVorbisStream.isOggFile(resolved)) {
            try {
                OggVorbisStream stream = OggVorbisStream.open(resolved);
                stream.seekSeconds(safeOffset);
                voiceChannel.playStream(trimmed, stream, false, 0.0, 1.0f, 0.0);
                voiceChannel.update(0.0);
                duckingController.setVoiceActive(true);
                voiceBookmark.updateActivePlayback(trimmed, voiceChannel.getPlaybackSeconds());
                return;
            } catch (IOException ex) {
                logger.warn(LOG_CATEGORY, "Failed to stream bookmarked voice '" + trimmed + "': " + ex.getMessage());
                return;
            }
        }

        AudioDecoder.DecodedAudio decoded = loadOrResolveAudio(trimmed);
        if (decoded == null) {
            logger.warn(LOG_CATEGORY,
                    "Bookmarked voice asset unavailable; skipping voice resume for '" + trimmed + "'");
            return;
        }
        voiceChannel.playAtOffset(trimmed, decoded, false, 1.0f, safeOffset);
        duckingController.setVoiceActive(true);
        voiceBookmark.updateActivePlayback(trimmed, voiceChannel.getPlaybackSeconds());
    }

    @Override
    public synchronized Object captureAudioSnapshot() {
        return new CapturedAudio(snapshotAllChannels(), snapshotFade.target());
    }

    @Override
    public synchronized void restoreAudioSnapshot(Object snapshot) {
        if (snapshot instanceof CapturedAudio captured) {
            snapshotFade.fadeTo(captured.mixGainsDb(), 0.0);
            restoreAllChannels(captured.channels());
        }
    }

    /**
     * Synthesizes and plays a short character voice bleep on the {@code voice} channel.
     *
     * @param freqHz fundamental bleep frequency in Hz ({@code > 0})
     */
    public synchronized void playVoiceBleep(double freqHz) {
        playVoiceBleep(freqHz, DEFAULT_VOICE_BLEEP_DURATION);
    }

    /**
     * Synthesizes and plays a character voice bleep with custom duration on the {@code voice} channel.
     *
     * @param freqHz          fundamental bleep frequency in Hz ({@code > 0})
     * @param durationSeconds bleep duration in seconds ({@code > 0})
     */
    public synchronized void playVoiceBleep(double freqHz, double durationSeconds) {
        if (disposed) {
            return;
        }
        if (!Double.isFinite(freqHz) || freqHz <= 0.0) {
            throw new IllegalArgumentException("freqHz must be finite and > 0, got: " + freqHz);
        }
        if (!Double.isFinite(durationSeconds) || durationSeconds <= 0.0) {
            throw new IllegalArgumentException("durationSeconds must be finite and > 0, got: " + durationSeconds);
        }
        AudioChannel voiceChannel = getChannel(CHANNEL_VOICE);
        String currentVoice = voiceChannel.getAssetPath();
        if (voiceChannel.isPlaying() && currentVoice != null && !currentVoice.startsWith(BLEEP_PREFIX)) {
            return;
        }
        syncVolumesFromPreferences();
        String key = buildBleepKey(freqHz, durationSeconds);
        AudioDecoder.DecodedAudio bleep = bleepCache.computeIfAbsent(
                key,
                ignored -> AudioDecoder.synthesizeVoiceBleep(freqHz, durationSeconds, DEFAULT_SYNTH_SAMPLE_RATE)
        );
        voiceChannel.clearQueue();
        voiceChannel.play(key, bleep, false, 0.0, 1.0f);
    }

    /**
     * Spielt einen UI-Klang auf dem Kanal {@code ui} ({@code #1938}, {@code #1946}).
     *
     * <p>{@code cue} ist {@code tone:<Hz>} (synthetisierter Tick), eine Cue-ID der {@link AudioCueRegistry} oder
     * ein Asset-Pfad. Bei {@code duckGain < 1} werden Musik und Ambiente für {@code duckSeconds} abgesenkt.</p>
     *
     * @param cue         Klangschlüssel
     * @param volume      Lautstärke in {@code [0, 1]}
     * @param pan         Panning in {@code [-1, 1]}
     * @param pitch       Tonhöhenfaktor
     * @param duckGain    Absenkfaktor in {@code [0, 1]}, {@code 1} ohne Ducking
     * @param duckSeconds Dauer der Absenkung in Sekunden
     */
    public synchronized void playUiCue(
            String cue, float volume, float pan, float pitch, float duckGain, double duckSeconds) {
        if (disposed || cue == null || cue.isBlank()) {
            return;
        }
        syncVolumesFromPreferences();
        AudioDecoder.DecodedAudio audio;
        if (cue.startsWith("tone:")) {
            audio = AudioDecoder.synthesizeTone(
                    Double.parseDouble(cue.substring(5)), 0.04, DEFAULT_SYNTH_SAMPLE_RATE, 0.35f);
        } else {
            String path = cueRegistry == null ? cue
                    : cueRegistry.findCue(cue).map(AudioCueRegistry.AudioCue::assetPath).orElse(cue);
            audio = loadOrResolveAudio(path);
        }
        if (audio == null) {
            return;
        }
        getChannel(CHANNEL_UI).playPanned(cue, audio, volume, pan, pitch);
        if (duckGain < 1.0f && duckSeconds > 0.0) {
            uiDuckGain = Math.clamp(duckGain, 0.0f, 1.0f);
            uiDuckSeconds = duckSeconds;
        }
    }

    /**
     * Extracts real-time logarithmic frequency spectrum bands in {@code [0, 1]} from the
     * {@code music} channel for Music Room visualization.
     *
     * @param bandCount number of frequency bands ({@code > 0})
     * @return normalized spectrum array of length {@code bandCount}
     */
    public synchronized float[] getMusicSpectrumBands(int bandCount) {
        return getChannel(CHANNEL_MUSIC).getCurrentSpectrumBands(bandCount);
    }

    /**
     * Feeds the music channel into an audio-reactive envelope ({@code #2189}).
     *
     * @param envelope target
     * @param dt       frame time in seconds
     */
    public synchronized void feed(AudioReactiveEnvelope envelope, double dt) {
        AudioChannel music = getChannel(CHANNEL_MUSIC);
        float[] bands = music.getCurrentSpectrumBands(8);
        envelope.update(Math.max(bands[0], bands[1]), music.getCurrentRms(), dt);
    }

    /**
     * Returns the real-time RMS amplitude of the {@code voice} channel for lip-sync animation.
     *
     * @return voice RMS amplitude in {@code [0, 1]}
     */
    public synchronized float getActiveVoiceRms() {
        return getChannel(CHANNEL_VOICE).getCurrentRms();
    }

    /**
     * Voice RMS ahead of the playback cursor ({@code #2109}).
     *
     * @param leadSeconds look-ahead in seconds
     * @return voice RMS amplitude in {@code [0, 1]}
     */
    public synchronized float getActiveVoiceRms(double leadSeconds) {
        return getChannel(CHANNEL_VOICE).getRmsAhead(leadSeconds);
    }

    /**
     * Captures deterministic playback snapshots for every managed channel (used for M4 rollback and saves).
     *
     * @return immutable map of channel name to {@link AudioChannel.ChannelSnapshot}
     */
    public synchronized Map<String, AudioChannel.ChannelSnapshot> snapshotAllChannels() {
        Map<String, AudioChannel.ChannelSnapshot> snapshots = new LinkedHashMap<>();
        for (Map.Entry<String, AudioChannel> entry : channels.entrySet()) {
            // UI-Ticks gehören nicht in Rollback und Spielstände.
            if (!CHANNEL_UI.equals(entry.getKey())) {
                snapshots.put(entry.getKey(), entry.getValue().captureSnapshot());
            }
        }
        return Collections.unmodifiableMap(snapshots);
    }

    /**
     * Restores all channel playback states from a previously captured snapshot map.
     * Channels missing from {@code snapshots} are stopped immediately.
     *
     * @param snapshots map of channel name to {@link AudioChannel.ChannelSnapshot} (must not be {@code null})
     */
    public synchronized void restoreAllChannels(Map<String, AudioChannel.ChannelSnapshot> snapshots) {
        Objects.requireNonNull(snapshots, "snapshots must not be null");
        if (disposed) {
            return;
        }
        syncVolumesFromPreferences();

        for (Map.Entry<String, AudioChannel.ChannelSnapshot> entry : snapshots.entrySet()) {
            AudioChannel channel = getChannel(entry.getKey());
            AudioChannel.ChannelSnapshot snap = entry.getValue();
            if (snap == null) {
                channel.stop(0.0);
                continue;
            }
            if (snap.playing() && snap.assetPath() != null) {
                AudioDecoder.DecodedAudio audio = loadOrResolveAudio(snap.assetPath());
                channel.restoreSnapshot(snap, audio);
            } else {
                channel.restoreSnapshot(snap);
            }
        }

        for (Map.Entry<String, AudioChannel> entry : channels.entrySet()) {
            if (!snapshots.containsKey(entry.getKey())) {
                entry.getValue().stop(0.0);
            }
        }
    }

    /**
     * Advances all audio channels by {@code dt} seconds, syncs preference volume changes,
     * and starts queued tracks whenever an idle channel has pending entries.
     *
     * @param dt elapsed time step in seconds ({@code >= 0})
     */
    public synchronized void update(double dt) {
        if (disposed) {
            return;
        }
        snapshotFade.update(dt);
        syncVolumesFromPreferences();
        for (AudioChannel channel : channels.values()) {
            channel.update(dt);
            if (!channel.isPlaying()) {
                Optional<String> nextQueued = channel.pollNextQueued();
                if (nextQueued.isPresent()) {
                    startAssetOnChannel(channel, nextQueued.get(), false, 0.0, 1.0f, 0.0);
                }
            }
        }

        ambientCrossfadeMixer.update(dt);
        closedCaptionQueue.update(dt);
        if (heldVoice != null && !getChannel(CHANNEL_DESCRIPTION).isPlaying()) {
            Runnable next = heldVoice;
            heldVoice = null;
            next.run();
        } else if (heldDescription != null && !getChannel(CHANNEL_VOICE).isPlaying()) {
            Runnable next = heldDescription;
            heldDescription = null;
            next.run();
        }

        AudioChannel voiceChannel = channels.get(CHANNEL_VOICE);
        boolean voiceActive = voiceChannel != null && voiceChannel.isPlaying();
        duckingController.setVoiceActive(voiceActive);
        duckingController.update(dt);
        uiDuckSeconds = Math.max(0.0, uiDuckSeconds - dt);
        float duckMult = Math.min(duckingController.getDuckMultiplier(), uiDuckSeconds > 0.0 ? uiDuckGain : 1.0f);
        if (getChannel(CHANNEL_DESCRIPTION).isPlaying()) {
            duckMult = Math.min(duckMult, DESCRIPTION_DUCK);
        }

        AudioChannel music = channels.get(CHANNEL_MUSIC);
        if (music != null) {
            music.setDuckGain(duckMult);
        }
        AudioChannel ambient = channels.get(CHANNEL_AMBIENT);
        if (ambient != null) {
            ambient.setDuckGain(duckMult);
        }

        if (voiceActive && voiceChannel.getAssetPath() != null) {
            voiceBookmark.updateActivePlayback(voiceChannel.getAssetPath(), voiceChannel.getPlaybackSeconds());
        } else {
            voiceBookmark.clearActivePlayback();
        }
    }

    /**
     * Returns the {@link AudioDuckingController} managing automatic voice ducking on music and ambient.
     *
     * @return {@link AudioDuckingController} instance
     */
    public AudioDuckingController getDuckingController() {
        return duckingController;
    }

    /**
     * Returns the {@link AmbientCrossfadeMixer} attached to this {@code AudioEngine}.
     *
     * @return {@link AmbientCrossfadeMixer} instance
     */
    public AmbientCrossfadeMixer getAmbientCrossfadeMixer() {
        return ambientCrossfadeMixer;
    }

    /**
     * Returns the attached {@link AudioCueRegistry} used to resolve cue IDs on {@code play}.
     *
     * @return active {@link AudioCueRegistry}
     */
    public synchronized AudioCueRegistry getCueRegistry() {
        return cueRegistry;
    }

    /**
     * Sets the active {@link AudioCueRegistry} (defaults to a fresh registry if {@code null}).
     *
     * @param cueRegistry cue registry instance (nullable)
     */
    public synchronized void setCueRegistry(AudioCueRegistry cueRegistry) {
        this.cueRegistry = cueRegistry != null ? cueRegistry : new AudioCueRegistry();
    }

    /**
     * Returns the live {@link ClosedCaptionQueue} updated on audio and voice events.
     *
     * @return active {@link ClosedCaptionQueue}
     */
    public synchronized ClosedCaptionQueue getClosedCaptionQueue() {
        return closedCaptionQueue;
    }

    /**
     * Sets the active {@link ClosedCaptionQueue} (defaults to a fresh queue if {@code null}).
     *
     * @param closedCaptionQueue closed-caption queue instance (nullable)
     */
    public synchronized void setClosedCaptionQueue(ClosedCaptionQueue closedCaptionQueue) {
        this.closedCaptionQueue = closedCaptionQueue != null ? closedCaptionQueue : new ClosedCaptionQueue();
    }

    /**
     * Returns the {@link VoicePlaybackBookmark} history and active playback offset tracker.
     *
     * @return active {@link VoicePlaybackBookmark}
     */
    public synchronized VoicePlaybackBookmark getVoiceBookmark() {
        return voiceBookmark;
    }

    /**
     * Sets the active {@link VoicePlaybackBookmark} (defaults to a fresh instance if {@code null}).
     *
     * @param voiceBookmark voice bookmark tracker (nullable)
     */
    public synchronized void setVoiceBookmark(VoicePlaybackBookmark voiceBookmark) {
        this.voiceBookmark = voiceBookmark != null ? voiceBookmark : new VoicePlaybackBookmark();
    }

    /**
     * Returns whether native OpenAL output is active.
     *
     * @return {@code true} if native OpenAL output was successfully initialized and is active
     */
    public synchronized boolean isOpenAlActive() {
        return openAlActive;
    }

    /**
     * Returns whether this engine has been initialized.
     *
     * @return {@code true} if {@link #init()} has been called
     */
    public synchronized boolean isInitialized() {
        return initialized;
    }

    /**
     * Returns whether this engine has been disposed.
     *
     * @return {@code true} if {@link #dispose()} has been called
     */
    public synchronized boolean isDisposed() {
        return disposed;
    }

    /**
     * Returns whether headless mode is configured.
     *
     * @return {@code true} if configured to run headless without hardware OpenAL
     */
    public boolean isHeadless() {
        return headless;
    }

    /**
     * Returns the configured project root directory.
     *
     * @return configured project root directory, or {@code null}
     */
    public synchronized Path getProjectRoot() {
        return projectRoot;
    }

    /**
     * Updates the project root used to resolve relative audio asset paths and clears the file decode cache.
     *
     * @param projectRoot project root directory (nullable)
     */
    public synchronized void setProjectRoot(Path projectRoot) {
        this.projectRoot = projectRoot != null ? projectRoot.toAbsolutePath().normalize() : null;
        this.decodedFileCache.clear();
    }

    /**
     * Begrenzt den Vorpuffer dekodierter Audiodaten ({@code #5581}); ältester Eintrag wird zuerst verworfen.
     *
     * @param bytes Budget in Bytes, mindestens {@code 1}
     */
    public synchronized void setDecodedCacheBudgetBytes(long bytes) {
        if (bytes < 1) {
            throw new IllegalArgumentException("bytes muss >= 1 sein: " + bytes);
        }
        this.decodedCacheBudgetBytes = bytes;
        trimDecodedCache();
    }

    /**
     * Liefert die Größe der zwischengespeicherten dekodierten Audiodaten.
     *
     * @return Bytes im Cache
     */
    public synchronized long getDecodedCacheBytes() {
        long sum = 0L;
        for (AudioDecoder.DecodedAudio audio : decodedFileCache.values()) {
            sum += audio.monoOrInterleavedFloat().length * 4L + audio.pcm16().length * 2L;
        }
        return sum;
    }

    /**
     * Belegung des Dekodier-Caches je Audiodatei ({@code #2095}).
     *
     * @return Pfad → Bytes (Float- und PCM-Puffer)
     */
    public synchronized Map<String, Long> getDecodedBufferSizes() {
        Map<String, Long> sizes = new LinkedHashMap<>();
        decodedFileCache.forEach((path, audio) ->
                sizes.put(path, audio.monoOrInterleavedFloat().length * 4L + audio.pcm16().length * 2L));
        return sizes;
    }

    private void cacheDecoded(String key, AudioDecoder.DecodedAudio audio) {
        decodedFileCache.put(key, audio);
        trimDecodedCache();
    }

    private void trimDecodedCache() {
        java.util.Iterator<AudioDecoder.DecodedAudio> oldest = decodedFileCache.values().iterator();
        long bytes = getDecodedCacheBytes();
        while (bytes > decodedCacheBudgetBytes && oldest.hasNext()) {
            AudioDecoder.DecodedAudio audio = oldest.next();
            bytes -= audio.monoOrInterleavedFloat().length * 4L + audio.pcm16().length * 2L;
            oldest.remove();
        }
    }

    /**
     * Returns the attached {@link PreferencesState}.
     *
     * @return attached {@link PreferencesState}
     */
    public synchronized PreferencesState getPreferencesState() {
        return preferencesState;
    }

    /**
     * Attaches a {@link PreferencesState} and synchronizes channel volumes immediately.
     *
     * @param preferencesState preferences instance (defaults to fresh instance if {@code null})
     */
    public synchronized void setPreferencesState(PreferencesState preferencesState) {
        this.preferencesState = preferencesState != null ? preferencesState : new PreferencesState();
        syncVolumesFromPreferences();
    }

    /**
     * Returns the attached {@link LocalizationManager}.
     *
     * @return attached {@link LocalizationManager}, or {@code null}
     */
    public synchronized LocalizationManager getLocalizationManager() {
        return localizationManager;
    }

    /**
     * Attaches an optional {@link LocalizationManager} for {@code tl/<lang>/} localized audio lookup.
     *
     * @param localizationManager localization manager (nullable)
     */
    public synchronized void setLocalizationManager(LocalizationManager localizationManager) {
        this.localizationManager = localizationManager;
    }

    /**
     * Returns the structured logger used by this audio engine.
     *
     * @return structured logger used by this audio engine
     */
    public EngineLogger getLogger() {
        return logger;
    }

    /**
     * Stops all channels, clears caches, and cleanly releases any native OpenAL context and device.
     */
    public synchronized void dispose() {
        if (disposed) {
            return;
        }
        disposed = true;

        for (AudioChannel channel : channels.values()) {
            channel.dispose();
        }
        decodedFileCache.clear();
        registeredMemoryAudio.clear();
        bleepCache.clear();

        if (openAlActive) {
            try {
                ALC10.alcMakeContextCurrent(MemoryUtil.NULL);
                if (alContext != MemoryUtil.NULL) {
                    ALC10.alcDestroyContext(alContext);
                }
                if (alDevice != MemoryUtil.NULL) {
                    ALC10.alcCloseDevice(alDevice);
                }
            } catch (Throwable t) {
                logger.warn(LOG_CATEGORY, "Error during OpenAL teardown: " + t.getMessage());
            } finally {
                alContext = MemoryUtil.NULL;
                alDevice = MemoryUtil.NULL;
                openAlActive = false;
            }
        }
    }

    /**
     * Disposes all audio resources; alias for {@link #dispose()}.
     */
    @Override
    public void close() {
        dispose();
    }

    // ---- Internal Helpers ----

    private boolean isBusAudible(String bus) {
        return !mutedBuses.contains(bus) && !mutedBuses.contains(BUS_MASTER)
                && (soloBus == null || BUS_MASTER.equals(soloBus) || soloBus.equals(bus));
    }

    /**
     * Schaltet einen Bus stumm ({@code #1988}), ohne die gespeicherten Pegel zu ändern.
     *
     * @param bus   Kanalname oder {@value #BUS_MASTER}
     * @param muted stumm
     */
    public synchronized void setBusMuted(String bus, boolean muted) {
        if (muted) {
            mutedBuses.add(bus);
        } else {
            mutedBuses.remove(bus);
        }
        syncVolumesFromPreferences();
    }

    /**
     * Ob ein Bus stummgeschaltet ist.
     *
     * @param bus Kanalname oder {@value #BUS_MASTER}
     * @return Stummschaltung
     */
    public synchronized boolean isBusMuted(String bus) {
        return mutedBuses.contains(bus);
    }

    /**
     * Lässt nur einen Bus hörbar ({@code #1988}); {@code null} beendet das Solo.
     *
     * @param bus Kanalname, {@value #BUS_MASTER} oder {@code null}
     */
    public synchronized void setSoloBus(String bus) {
        this.soloBus = bus;
        syncVolumesFromPreferences();
    }

    /**
     * Bus im Solo.
     *
     * @return Name oder {@code null}
     */
    public synchronized String getSoloBus() {
        return soloBus;
    }

    private float computeChannelMixGain(String normalizedChannelName) {
        return preferenceMixGain(normalizedChannelName) * snapshotFade.gain(normalizedChannelName);
    }

    @Override
    public synchronized void applySnapshot(Map<String, Double> gainsDb, double seconds) {
        snapshotFade.fadeTo(gainsDb, seconds);
        syncVolumesFromPreferences();
    }

    private float preferenceMixGain(String normalizedChannelName) {
        if (preferencesState == null) {
            return 1.0f;
        }
        if (!isBusAudible(normalizedChannelName)) {
            return 0.0f;
        }
        float master = preferencesState.getMasterVolume();
        float chanVol = switch (normalizedChannelName) {
            case CHANNEL_MUSIC -> preferencesState.getMusicVolume();
            case CHANNEL_VOICE -> preferencesState.getVoiceVolume();
            case CHANNEL_AMBIENT -> preferencesState.getAmbientVolume();
            case CHANNEL_UI -> preferencesState.getUiVolume();
            default -> preferencesState.getSoundVolume();
        };
        return Math.clamp(master * chanVol, 0.0f, 1.0f);
    }

    private static AudioDecoder.DecodedAudio lowPass(AudioDecoder.DecodedAudio audio, float cutoffHz) {
        if (cutoffHz <= 0.0f || cutoffHz >= audio.sampleRate() / 2.0f) {
            return audio;
        }
        float[] out = audio.monoOrInterleavedFloat().clone();
        int channels = audio.channels();
        for (int c = 0; c < channels; c++) {
            AudioDsp.BiquadFilter filter =
                    AudioDsp.BiquadFilter.createLowpass(audio.sampleRate(), cutoffHz, 0.707f);
            for (int i = c; i < out.length; i += channels) {
                out[i] = filter.processSample(out[i]);
            }
        }
        return new AudioDecoder.DecodedAudio(out, AudioDecoder.floatToPcm16(out), channels, audio.sampleRate(),
                audio.durationSeconds());
    }

    private void startAssetOnChannel(
            AudioChannel channel,
            String assetPath,
            boolean loop,
            double fadeInSeconds,
            float targetVolume,
            double loopStartSeconds
    ) {
        if (channel == null || assetPath == null || assetPath.isBlank()) {
            return;
        }
        String trimmed = assetPath.trim();
        if (!isInMemoryAudio(trimmed)) {
            Path resolved = resolveAudioPath(trimmed);
            if (resolved != null && OggVorbisStream.isOggFile(resolved)) {
                try {
                    OggVorbisStream stream = OggVorbisStream.open(resolved);
                    channel.playStream(trimmed, stream, loop, Math.max(0.0, fadeInSeconds), targetVolume,
                            loopStartSeconds);
                    return;
                } catch (IOException ex) {
                    logger.warn(LOG_CATEGORY, "Failed to open OGG stream '" + resolved + "': " + ex.getMessage());
                    return;
                }
            }
        }

        AudioDecoder.DecodedAudio decoded = loadOrResolveAudio(trimmed);
        if (decoded == null) {
            return;
        }
        channel.play(trimmed, decoded, loop, Math.max(0.0, fadeInSeconds), targetVolume, loopStartSeconds);
    }

    private boolean isInMemoryAudio(String trimmedPath) {
        return trimmedPath.startsWith(BLEEP_PREFIX) || registeredMemoryAudio.containsKey(trimmedPath);
    }

    private void pushAudioCaption(String channelName, String sourcePath) {
        if (closedCaptionQueue == null || sourcePath == null || sourcePath.isBlank()) {
            return;
        }
        String normalizedChannel = channelName != null ? channelName.trim().toLowerCase(Locale.ROOT) : CHANNEL_SOUND;
        ClosedCaptionQueue.CaptionCategory category = switch (normalizedChannel) {
            case CHANNEL_VOICE -> ClosedCaptionQueue.CaptionCategory.DIALOGUE;
            case CHANNEL_MUSIC, CHANNEL_AMBIENT -> ClosedCaptionQueue.CaptionCategory.MUSIC;
            default -> ClosedCaptionQueue.CaptionCategory.SFX;
        };
        String displayName = sourcePath.trim();
        int slash = Math.max(displayName.lastIndexOf('/'), displayName.lastIndexOf('\\'));
        if (slash >= 0 && slash + 1 < displayName.length()) {
            displayName = displayName.substring(slash + 1);
        }
        if (category != ClosedCaptionQueue.CaptionCategory.DIALOGUE
                && preferencesState.isAccessibilitySdhCaptions()) {
            // SDH-Beschreibung (#2692): old "sdh.door" / new "Tür knarrt" in translate strings.
            int dot = displayName.lastIndexOf('.');
            String cue = dot > 0 ? displayName.substring(0, dot) : displayName;
            displayName = "[" + (localizationManager == null ? cue
                    : localizationManager.translateUi("sdh." + cue, cue)) + "]";
        }
        closedCaptionQueue.push(category, normalizedChannel, displayName, 4.0);
    }

    private AudioDecoder.DecodedAudio loadOrResolveAudio(String assetPath) {
        if (assetPath == null || assetPath.isBlank()) {
            return null;
        }
        String trimmed = assetPath.trim();
        if (trimmed.startsWith(BLEEP_PREFIX)) {
            AudioDecoder.DecodedAudio cachedBleep = bleepCache.get(trimmed);
            if (cachedBleep != null) {
                return cachedBleep;
            }
        }
        AudioDecoder.DecodedAudio registered = registeredMemoryAudio.get(trimmed);
        if (registered != null) {
            return registered;
        }

        Path resolved = resolveAudioPath(trimmed);
        if (resolved == null) {
            AudioDecoder.DecodedAudio packed = tryLoadFromResourceProvider(trimmed);
            if (packed != null) {
                return packed;
            }
            logger.warn(LOG_CATEGORY, "Missing audio asset: " + assetPath);
            return null;
        }
        String cacheKey = resolved.toString();
        AudioDecoder.DecodedAudio cached = decodedFileCache.get(cacheKey);
        if (cached != null) {
            return cached;
        }
        try {
            AudioDecoder.DecodedAudio decoded = normalizeLoudness(AudioDecoder.decode(resolved));
            cacheDecoded(cacheKey, decoded);
            return decoded;
        } catch (IOException e) {
            logger.warn(LOG_CATEGORY, "Failed to decode audio asset '" + resolved + "': " + e.getMessage());
            return null;
        }
    }

    /**
     * Sets a common target loudness for files decoded from now on ({@code #2089}); the decoded cache is
     * cleared. Streamed audio is not affected.
     *
     * @param lufs target in LUFS, or {@link Double#NaN} to switch normalization off
     */
    public synchronized void setLoudnessTargetLufs(double lufs) {
        this.loudnessTargetLufs = lufs;
        decodedFileCache.clear();
    }

    private AudioDecoder.DecodedAudio normalizeLoudness(AudioDecoder.DecodedAudio audio) {
        return Double.isNaN(loudnessTargetLufs) ? audio : LoudnessNormalizer.apply(audio, loudnessTargetLufs);
    }

    /**
     * Attaches an optional {@link ResourceProvider} fallback for loading audio streams/effects
     * directly from packed {@code .vpak} archives when loose files are absent on disk.
     *
     * @param resourceProvider resource provider instance (may be {@code null})
     */
    public void setResourceProvider(ResourceProvider resourceProvider) {
        this.resourceProvider = resourceProvider;
    }

    /**
     * Synchronizes the 3D OpenAL audio listener pose (world position plus forward and up vectors)
     * with an active 3D camera ({@code #0283}).
     *
     * @param posX listener X position
     * @param posY listener Y position
     * @param posZ listener Z position
     * @param fwdX camera forward X component
     * @param fwdY camera forward Y component
     * @param fwdZ camera forward Z component
     * @param upX  camera up X component
     * @param upY  camera up Y component
     * @param upZ  camera up Z component
     */
    public synchronized void setListenerTransform(
            float posX, float posY, float posZ,
            float fwdX, float fwdY, float fwdZ,
            float upX, float upY, float upZ
    ) {
        this.listenerPosition[0] = Float.isFinite(posX) ? posX : 0.0f;
        this.listenerPosition[1] = Float.isFinite(posY) ? posY : 0.0f;
        this.listenerPosition[2] = Float.isFinite(posZ) ? posZ : 0.0f;

        float[] f = normalizeVector3(fwdX, fwdY, fwdZ, 0.0f, 0.0f, -1.0f);
        float[] u = normalizeVector3(upX, upY, upZ, 0.0f, 1.0f, 0.0f);
        System.arraycopy(f, 0, this.listenerForward, 0, 3);
        System.arraycopy(u, 0, this.listenerUp, 0, 3);

        if (openAlActive && !disposed) {
            try {
                AL10.alListener3f(
                        AL10.AL_POSITION,
                        listenerPosition[0],
                        listenerPosition[1],
                        listenerPosition[2]
                );
                AL10.alListenerfv(
                        AL10.AL_ORIENTATION,
                        new float[] {
                            listenerForward[0], listenerForward[1], listenerForward[2],
                            listenerUp[0], listenerUp[1], listenerUp[2]
                        }
                );
            } catch (Throwable ignored) {
                // Keep headless/virtual state consistent if device disconnects
            }
        }
    }

    /**
     * Returns a copy of the active 3D listener world position {@code [x, y, z]}.
     *
     * @return listener position copy
     */
    public synchronized float[] getListenerPosition() {
        return listenerPosition.clone();
    }

    /**
     * Returns a copy of the active normalized 3D listener forward vector {@code [x, y, z]}.
     *
     * @return listener forward vector copy
     */
    public synchronized float[] getListenerForward() {
        return listenerForward.clone();
    }

    /**
     * Returns a copy of the active normalized 3D listener up vector {@code [x, y, z]}.
     *
     * @return listener up vector copy
     */
    public synchronized float[] getListenerUp() {
        return listenerUp.clone();
    }

    /**
     * Computes stereo pan in {@code [-1.0f (left), +1.0f (right)]} for a 3D sound source relative to
     * the current listener position and orientation ({@code #0283}).
     *
     * @param sourceX sound source world X
     * @param sourceY sound source world Y
     * @param sourceZ sound source world Z
     * @return stereo pan factor clamped to {@code [-1.0f, 1.0f]}
     */
    public synchronized float computeSpatialPan(float sourceX, float sourceY, float sourceZ) {
        float dx = sourceX - listenerPosition[0];
        float dy = sourceY - listenerPosition[1];
        float dz = sourceZ - listenerPosition[2];
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-6) {
            return 0.0f;
        }
        float nx = (float) (dx / len);
        float ny = (float) (dy / len);
        float nz = (float) (dz / len);

        // right = normalize(forward x up)
        float rx = listenerForward[1] * listenerUp[2] - listenerForward[2] * listenerUp[1];
        float ry = listenerForward[2] * listenerUp[0] - listenerForward[0] * listenerUp[2];
        float rz = listenerForward[0] * listenerUp[1] - listenerForward[1] * listenerUp[0];
        float[] right = normalizeVector3(rx, ry, rz, 1.0f, 0.0f, 0.0f);
        float pan = nx * right[0] + ny * right[1] + nz * right[2];
        return Math.clamp(pan, -1.0f, 1.0f);
    }

    private static float[] normalizeVector3(float x, float y, float z, float defX, float defY, float defZ) {
        if (!Float.isFinite(x) || !Float.isFinite(y) || !Float.isFinite(z)) {
            return new float[] {defX, defY, defZ};
        }
        double len = Math.sqrt((double) x * x + (double) y * y + (double) z * z);
        if (len < 1e-6) {
            return new float[] {defX, defY, defZ};
        }
        return new float[] {(float) (x / len), (float) (y / len), (float) (z / len)};
    }

    private AudioDecoder.DecodedAudio tryLoadFromResourceProvider(String assetPath) {
        ResourceProvider provider = this.resourceProvider;
        if (provider == null) {
            return null;
        }
        String candidate = packedAudioPath(provider, normalizeRelativeAssetPath(assetPath));
        if (candidate == null) {
            return null;
        }

        String cacheKey = "vpak:" + candidate;
        AudioDecoder.DecodedAudio cached = decodedFileCache.get(cacheKey);
        if (cached != null) {
            return cached;
        }
        try {
            byte[] bytes = provider.readBytes(candidate);
            boolean isOgg = candidate.toLowerCase(Locale.ROOT).endsWith(".ogg")
                    || (bytes.length >= 4
                    && bytes[0] == 'O' && bytes[1] == 'g' && bytes[2] == 'g' && bytes[3] == 'S');
            AudioDecoder.DecodedAudio decoded = isOgg
                    ? AudioDecoder.decodeOgg(bytes)
                    : AudioDecoder.decodeWav(bytes);
            decoded = normalizeLoudness(decoded);
            cacheDecoded(cacheKey, decoded);
            return decoded;
        } catch (IOException ex) {
            logger.warn(LOG_CATEGORY, "Failed to decode packed audio '" + candidate + "': " + ex.getMessage());
            return null;
        }
    }

    private static String normalizeRelativeAssetPath(String assetPath) {
        String normalized = assetPath.trim().replace('\\', '/');
        while (normalized.startsWith("./")) {
            normalized = normalized.substring(2);
        }
        while (normalized.startsWith("/")) {
            normalized = normalized.substring(1);
        }
        return normalized;
    }

    private static Path tryRegularFile(Path root, String relativePath) {
        if (root == null || relativePath == null || relativePath.isBlank()) {
            return null;
        }
        try {
            Path resolved = root.resolve(relativePath).normalize();
            return Files.isRegularFile(resolved) ? resolved : null;
        } catch (InvalidPathException ignored) {
            return null;
        }
    }

    /** Dieselben Orte wie {@link #resolveAudioPath}: sprachabhängig, unter {@code assets/} oder als Kurzname. */
    private String packedAudioPath(ResourceProvider provider, String normalized) {
        List<String> names = new ArrayList<>();
        names.add(normalized);
        if (!normalized.startsWith("assets/")) {
            names.add("assets/" + normalized);
        }
        if (normalized.indexOf('/') < 0 && normalized.indexOf('.') < 0) {
            for (String folder : BARE_AUDIO_FOLDERS) {
                for (String extension : BARE_AUDIO_EXTENSIONS) {
                    names.add("assets/audio/" + folder + "/" + normalized + extension);
                }
            }
        }
        String lang = localizationManager != null ? localizationManager.getCurrentLanguage() : null;
        for (String name : names) {
            if (lang != null && !lang.isBlank()) {
                String localized = "tl/" + lang.trim().toLowerCase(Locale.ROOT) + "/" + name;
                if (provider.contains(localized)) {
                    return localized;
                }
                // Wie im Projektordner darf die Übersetzung das "assets/" weglassen.
                if (name.startsWith("assets/") && provider.contains("tl/" + lang.trim().toLowerCase(Locale.ROOT)
                        + name.substring("assets".length()))) {
                    return "tl/" + lang.trim().toLowerCase(Locale.ROOT) + name.substring("assets".length());
                }
            }
            if (provider.contains(name)) {
                return name;
            }
        }
        return null;
    }

    private static String buildBleepKey(double freqHz, double durationSeconds) {
        long freqTenths = Math.round(freqHz * 10.0);
        long durMillis = Math.round(durationSeconds * 1000.0);
        return BLEEP_PREFIX + freqTenths + ":" + durMillis;
    }

    private record CapturedAudio(Map<String, AudioChannel.ChannelSnapshot> channels, Map<String, Double> mixGainsDb) {
    }
}

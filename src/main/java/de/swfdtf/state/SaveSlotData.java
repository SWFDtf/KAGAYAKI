package de.swfdtf.state;

import de.swfdtf.graphics.SceneController;

import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Immutable save-slot model persisted as GZIP-compressed JSON ({@code .ksav}) by {@link SaveManager}.
 *
 * <p>Stores slot metadata (including PNG thumbnail bytes), deep variable state, decoupled script
 * execution coordinates/stage snapshot, dialogue history entries, and optional voice playback
 * bookmark offset without importing {@code de.swfdtf.parser}.</p>
 *
 * @param metadata       save-slot header metadata and optional PNG thumbnail
 * @param variables      saved {@link StateStore} variable map
 * @param scriptPosition saved script execution coordinates and {@link SceneController.StageSnapshot}
 * @param historyEntries saved dialogue backlog entries
 * @param voiceBookmark  optional active voice bookmark state (nullable)
 * @param activeMods     Mods, die beim Speichern aktiv waren (nullable, {@code #5850})
 * @param journal Notizblock des Spielers als JSON, leer wenn keiner ({@code #1972})
 */
public record SaveSlotData(
        SaveMetadata metadata,
        Map<String, Object> variables,
        SavedScriptPosition scriptPosition,
        List<HistoryLog.HistoryEntry> historyEntries,
        SavedVoiceBookmark voiceBookmark,
        List<SavedMod> activeMods,
        String journal
) {

    /**
     * Serializable active voice playback bookmark stored in a save slot for monologue resume.
     *
     * @param assetPath     voice audio asset path
     * @param offsetSeconds playback offset in seconds ({@code >= 0})
     */
    public record SavedVoiceBookmark(String assetPath, double offsetSeconds) {
        /** Normalizes non-finite or negative offsets cleanly. */
        public SavedVoiceBookmark {
            if (!Double.isFinite(offsetSeconds) || offsetSeconds < 0.0) {
                offsetSeconds = 0.0;
            }
        }
    }

    /**
     * Mod, der beim Speichern aktiv war ({@code #5850}). Der Anzeigename steht im Spielstand, damit eine Warnung
     * auch dann einen lesbaren Namen nennen kann, wenn der Mod nicht mehr installiert ist.
     *
     * @param id      Mod-ID
     * @param version Version, z. B. {@code 1.2.0}
     * @param name    Anzeigename aus dem Manifest
     */
    public record SavedMod(String id, String version, String name) {
    }

    /**
     * Konstruktor ohne Mod-Liste (vor {@code #5850} gespeicherte Daten).
     *
     * @param metadata       save-slot header metadata
     * @param variables      saved variable map
     * @param scriptPosition saved script execution coordinates
     * @param historyEntries saved dialogue history entries
     * @param voiceBookmark  optional active voice bookmark state (nullable)
     */
    public SaveSlotData(
            SaveMetadata metadata,
            Map<String, Object> variables,
            SavedScriptPosition scriptPosition,
            List<HistoryLog.HistoryEntry> historyEntries,
            SavedVoiceBookmark voiceBookmark
    ) {
        this(metadata, variables, scriptPosition, historyEntries, voiceBookmark, List.of());
    }

    /**
     * Snapshot ohne Notizblock.
     *
     * @param metadata        Kopfdaten
     * @param variables       Spielvariablen
     * @param scriptPosition  Skriptstand
     * @param historyEntries  Verlauf
     * @param voiceBookmark   Sprachaufnahme
     * @param activeMods      aktive Mods
     */
    public SaveSlotData(
            SaveMetadata metadata,
            Map<String, Object> variables,
            SavedScriptPosition scriptPosition,
            List<HistoryLog.HistoryEntry> historyEntries,
            SavedVoiceBookmark voiceBookmark,
            List<SavedMod> activeMods
    ) {
        this(metadata, variables, scriptPosition, historyEntries, voiceBookmark, activeMods, "");
    }

    /**
     * Backwards-compatible 4-argument constructor without a voice bookmark.
     *
     * @param metadata       save-slot header metadata
     * @param variables      saved variable map
     * @param scriptPosition saved script execution coordinates
     * @param historyEntries saved dialogue history entries
     */
    public SaveSlotData(
            SaveMetadata metadata,
            Map<String, Object> variables,
            SavedScriptPosition scriptPosition,
            List<HistoryLog.HistoryEntry> historyEntries
    ) {
        this(metadata, variables, scriptPosition, historyEntries, null);
    }

    /** Defensively normalizes variable, history and mod collections. */
    public SaveSlotData {
        variables = variables != null
                ? Collections.unmodifiableMap(new LinkedHashMap<>(variables))
                : Map.of();
        historyEntries = historyEntries != null ? List.copyOf(historyEntries) : List.of();
        activeMods = activeMods != null ? List.copyOf(activeMods) : List.of();
        journal = journal != null ? journal : "";
    }

    /**
     * Returns a copy of this save slot with replaced {@link SaveMetadata}.
     *
     * @param updatedMetadata replacement metadata
     * @return updated {@link SaveSlotData}
     */
    public SaveSlotData withMetadata(SaveMetadata updatedMetadata) {
        return new SaveSlotData(updatedMetadata, variables, scriptPosition, historyEntries, voiceBookmark, activeMods,
                journal);
    }

    /**
     * Lightweight save-slot header metadata stored alongside the full state so save/load grids
     * can render previews and PNG thumbnails without deserializing full game state or custom classes.
     *
     * @param slotId          canonical slot identifier (e.g., {@code "slot_1"}, {@code "quick"}, {@code "auto_1"})
     * @param customName      player-defined or auto-generated slot title (nullable)
     * @param savedAt         UTC timestamp when saved
     * @param currentLabel    active {@code .vjava} label at save time (nullable)
     * @param dialoguePreview snippet of current dialogue or scene description (nullable)
     * @param playtimeSeconds accumulated session playtime in seconds
     * @param gameVersion     game version string from project metadata
     * @param thumbnailWidth  PNG thumbnail width in pixels ({@code 0} if absent)
     * @param thumbnailHeight PNG thumbnail height in pixels ({@code 0} if absent)
     * @param thumbnailPng    encoded PNG bytes (defensively copied; empty array if absent)
     */
    public record SaveMetadata(
            String slotId,
            String customName,
            Instant savedAt,
            String currentLabel,
            String dialoguePreview,
            double playtimeSeconds,
            String gameVersion,
            int thumbnailWidth,
            int thumbnailHeight,
            byte[] thumbnailPng
    ) {
        /** Defensively copies thumbnail PNG bytes. */
        public SaveMetadata {
            thumbnailPng = thumbnailPng != null ? thumbnailPng.clone() : new byte[0];
        }

        /**
         * Returns a defensive copy of the encoded PNG thumbnail bytes.
         *
         * @return copy of PNG thumbnail bytes
         */
        @Override
        public byte[] thumbnailPng() {
            return thumbnailPng.clone();
        }

        @Override
        public boolean equals(Object obj) {
            if (this == obj) {
                return true;
            }
            if (!(obj instanceof SaveMetadata other)) {
                return false;
            }
            return Double.compare(playtimeSeconds, other.playtimeSeconds) == 0
                    && thumbnailWidth == other.thumbnailWidth
                    && thumbnailHeight == other.thumbnailHeight
                    && Objects.equals(slotId, other.slotId)
                    && Objects.equals(customName, other.customName)
                    && Objects.equals(savedAt, other.savedAt)
                    && Objects.equals(currentLabel, other.currentLabel)
                    && Objects.equals(dialoguePreview, other.dialoguePreview)
                    && Objects.equals(gameVersion, other.gameVersion)
                    && Arrays.equals(thumbnailPng, other.thumbnailPng);
        }

        @Override
        public int hashCode() {
            int result = Objects.hash(
                    slotId, customName, savedAt, currentLabel, dialoguePreview,
                    playtimeSeconds, gameVersion, thumbnailWidth, thumbnailHeight
            );
            result = 31 * result + Arrays.hashCode(thumbnailPng);
            return result;
        }
    }

    /**
     * Serializable call-stack or nested-block frame descriptor decoupled from AST statement objects.
     *
     * @param labelName      enclosing label name
     * @param statementIndex resume statement index within that label/block
     * @param isCallBoundary {@code true} for subroutine {@code call} frames, {@code false} for nested blocks
     * @param block          welcher Kind-Block der Blockanweisung betreten wurde ({@code null} bei Aufrufen und
     *                       alten Spielständen)
     * @param loopRemaining  restliche {@code repeat}-Durchläufe ({@code null} ohne Schleife)
     * @param loopIterations bisherige Schleifendurchläufe ({@code null} ohne Schleife)
     */
    public record SavedStackFrame(
            String labelName,
            int statementIndex,
            boolean isCallBoundary,
            Integer block,
            Integer loopRemaining,
            Integer loopIterations
    ) {
        /**
         * Frame ohne Block- und Schleifenangaben.
         *
         * @param labelName      enclosing label name
         * @param statementIndex resume statement index
         * @param isCallBoundary whether this is a {@code call} frame
         */
        public SavedStackFrame(String labelName, int statementIndex, boolean isCallBoundary) {
            this(labelName, statementIndex, isCallBoundary, null, null, null);
        }
    }

    /**
     * Serializable script execution state descriptor decoupled from {@code ScriptRuntime}.
     *
     * @param currentLabel       active script label name
     * @param statementIndex     active statement index within the current block/label
     * @param callStack          immutable list of call/block frames
     * @param statusName         runtime status name (e.g., {@code "WAITING_DIALOGUE"})
     * @param activeSpeakerId    active speaker ID (nullable)
     * @param activeSpeakerName  resolved active speaker name (nullable)
     * @param activeDialogueText active dialogue line text (nullable)
     * @param nvlMode            whether NVL cumulative mode is active
     * @param nvlLines           accumulated NVL lines
     * @param activeVoicePath    pending or active voice clip path (nullable)
     * @param stageSnapshot      visual stage snapshot (background and active sprites)
     * @param stage3d            3D stage state, {@code null} in saves without 3D
     */
    public record SavedScriptPosition(
            String currentLabel,
            int statementIndex,
            List<SavedStackFrame> callStack,
            String statusName,
            String activeSpeakerId,
            String activeSpeakerName,
            String activeDialogueText,
            boolean nvlMode,
            List<String> nvlLines,
            String activeVoicePath,
            SceneController.StageSnapshot stageSnapshot,
            de.swfdtf.graphics.stage3d.Stage3DSnapshot stage3d
    ) {
        /**
         * Position without 3D stage state.
         *
         * @param currentLabel       see record component
         * @param statementIndex     see record component
         * @param callStack          see record component
         * @param statusName         see record component
         * @param activeSpeakerId    see record component
         * @param activeSpeakerName  see record component
         * @param activeDialogueText see record component
         * @param nvlMode            see record component
         * @param nvlLines           see record component
         * @param activeVoicePath    see record component
         * @param stageSnapshot      see record component
         */
        public SavedScriptPosition(String currentLabel, int statementIndex, List<SavedStackFrame> callStack,
                                   String statusName, String activeSpeakerId, String activeSpeakerName,
                                   String activeDialogueText, boolean nvlMode, List<String> nvlLines,
                                   String activeVoicePath, SceneController.StageSnapshot stageSnapshot) {
            this(currentLabel, statementIndex, callStack, statusName, activeSpeakerId, activeSpeakerName,
                    activeDialogueText, nvlMode, nvlLines, activeVoicePath, stageSnapshot, null);
        }

        /** Defensively copies call stack and NVL line lists. */
        public SavedScriptPosition {
            callStack = callStack != null ? List.copyOf(callStack) : List.of();
            nvlLines = nvlLines != null ? List.copyOf(nvlLines) : List.of();
        }
    }
}

package de.swfdtf.state;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Copy of a save for bug reports without personal data ({@code #2289}): sensitive variables are masked, and title,
 * dialogue preview, history, voice bookmark and screenshot, which may quote them, are dropped.
 */
public final class DiagnosticSaveRedactor {

    /** Replacement for a sensitive value. */
    public static final String MASK = "‹redacted›";

    private DiagnosticSaveRedactor() {
    }

    /**
     * Redacts a save.
     *
     * @param data      original; not changed
     * @param sensitive names of variables with personal data, for example the player name
     * @return loadable save with the same position and other variables
     */
    public static SaveSlotData redact(SaveSlotData data, Set<String> sensitive) {
        Map<String, Object> variables = new LinkedHashMap<>(data.variables());
        sensitive.forEach(name -> variables.computeIfPresent(name, (key, value) -> MASK));
        SaveSlotData.SaveMetadata old = data.metadata();
        SaveSlotData.SaveMetadata metadata = old == null ? null : new SaveSlotData.SaveMetadata(old.slotId(), "",
                old.savedAt(), old.currentLabel(), "", old.playtimeSeconds(), old.gameVersion(), 0, 0, new byte[0]);
        SaveSlotData.SavedScriptPosition position = data.scriptPosition();
        if (position != null) {
            position = new SaveSlotData.SavedScriptPosition(position.currentLabel(), position.statementIndex(),
                    position.callStack(), position.statusName(), position.activeSpeakerId(), null, null,
                    position.nvlMode(), List.of(), position.activeVoicePath(), position.stageSnapshot(),
                    position.stage3d());
        }
        return new SaveSlotData(metadata, variables, position, List.of(), null, data.activeMods(), null);
    }
}

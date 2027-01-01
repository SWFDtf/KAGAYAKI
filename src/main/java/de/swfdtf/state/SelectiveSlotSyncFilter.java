package de.swfdtf.state;

import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.nio.file.PathMatcher;
import java.util.List;
import java.util.Map;

/** Decides which save slots may be synced: no developer-tainted, ephemeral or glob-excluded ones ({@code #2281}). */
public final class SelectiveSlotSyncFilter {

    private final List<PathMatcher> excluded;

    /**
     * Creates a filter.
     *
     * @param excludeGlobs glob patterns on the slot id, for example {@code debug-*}
     */
    public SelectiveSlotSyncFilter(List<String> excludeGlobs) {
        this.excluded = excludeGlobs.stream()
                .map(glob -> FileSystems.getDefault().getPathMatcher("glob:" + glob))
                .toList();
    }

    /**
     * Tests a slot.
     *
     * @param slotId    slot id
     * @param variables slot variables
     * @return {@code true} if the slot may be uploaded
     */
    public boolean mayUpload(String slotId, Map<String, ?> variables) {
        if (Boolean.TRUE.equals(variables.get("developerTainted"))
                || Boolean.TRUE.equals(variables.get("ephemeral"))) {
            return false;
        }
        return excluded.stream().noneMatch(matcher -> matcher.matches(Path.of(slotId)));
    }
}

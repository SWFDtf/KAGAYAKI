package de.swfdtf.state;

import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** Decides which save slots may be synced: no developer-tainted, ephemeral or glob-excluded ones ({@code #2281}). */
public final class SelectiveSlotSyncFilter {

    private final List<Pattern> excluded;

    /**
     * Creates a filter.
     *
     * @param excludeGlobs patterns on the slot id with {@code *} and {@code ?}, for example {@code debug-*}
     */
    public SelectiveSlotSyncFilter(List<String> excludeGlobs) {
        this.excluded = excludeGlobs.stream().map(SelectiveSlotSyncFilter::compile).toList();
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
        return excluded.stream().noneMatch(pattern -> pattern.matcher(slotId).matches());
    }

    /** Slot ids are plain strings, so no file system rules: {@code *} also crosses {@code /}. */
    private static Pattern compile(String glob) {
        StringBuilder regex = new StringBuilder();
        for (char c : glob.toCharArray()) {
            regex.append(c == '*' ? ".*" : c == '?' ? "." : Pattern.quote(String.valueOf(c)));
        }
        return Pattern.compile(regex.toString(), Pattern.DOTALL);
    }
}

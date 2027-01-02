package de.swfdtf.state;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/** Warns about runaway state growth while there is still memory left ({@code #2340}). */
public final class SaveSizeAnomalyGuard {

    /** Diagnostic code of the warnings. */
    public static final String CODE = "KSTATE042";

    private final int maxKeys;
    private final int maxElements;
    private final long maxBytes;

    /**
     * Creates a guard.
     *
     * @param maxKeys     allowed number of keys
     * @param maxElements allowed entries per list or map
     * @param maxBytes    allowed encoded size
     */
    public SaveSizeAnomalyGuard(int maxKeys, int maxElements, long maxBytes) {
        this.maxKeys = maxKeys;
        this.maxElements = maxElements;
        this.maxBytes = maxBytes;
    }

    /**
     * Checks the state of one save tick. Costs one look per key.
     *
     * @param state        live state
     * @param encodedBytes size of the last encoded payload
     * @return warnings, empty if within limits
     */
    public List<String> check(Map<String, ?> state, long encodedBytes) {
        List<String> warnings = new ArrayList<>();
        if (state.size() > maxKeys) {
            warnings.add(CODE + ": " + state.size() + " keys, limit " + maxKeys);
        }
        if (encodedBytes > maxBytes) {
            warnings.add(CODE + ": payload of " + encodedBytes + " bytes, limit " + maxBytes);
        }
        state.forEach((key, value) -> {
            int size = value instanceof Collection<?> c ? c.size() : value instanceof Map<?, ?> m ? m.size() : 0;
            if (size > maxElements) {
                warnings.add(CODE + ": '" + key + "' holds " + size + " entries, limit " + maxElements);
            }
        });
        return warnings;
    }
}

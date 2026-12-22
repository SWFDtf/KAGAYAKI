package de.swfdtf.web;

import de.swfdtf.parser.VJavaExecutable;

import java.util.HashMap;
import java.util.Map;

/** Register der zur Build-Zeit übersetzten {@code @->{ … }<<}-Blöcke ({@code #5435}). */
public final class WebBlockRegistry {

    private static final Map<String, VJavaExecutable> BLOCKS = new HashMap<>();

    private WebBlockRegistry() {
    }

    /**
     * Trägt einen Block ein.
     *
     * @param blockId    Block-ID
     * @param executable übersetzter Block
     */
    public static void register(String blockId, VJavaExecutable executable) {
        BLOCKS.put(blockId, executable);
    }

    /**
     * Sucht einen Block.
     *
     * @param blockId Block-ID
     * @return Block oder {@code null}
     */
    public static VJavaExecutable get(String blockId) {
        return BLOCKS.get(blockId);
    }
}

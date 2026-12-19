package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * Prüft {@link ScriptTextNormalizer} gegen das Akzeptanzkriterium von {@code #5501}.
 */
class ScriptTextNormalizerTest {

    private static final String LF_SOURCE = "label start\nsay \"Hallo\"\nerror here\n";

    @Test
    void crlfScriptHasIdenticalLineNumbersAsLfScript() {
        byte[] crlf = LF_SOURCE.replace("\n", "\r\n").getBytes(StandardCharsets.UTF_8);

        String normalized = ScriptTextNormalizer.normalize(crlf);

        assertEquals(LF_SOURCE, normalized);
        assertEquals(3, normalized.split("\n").length);
        assertEquals("error here", normalized.split("\n")[2]);
    }

    @Test
    void utf8BomIsStrippedAndNoCarriageReturnRemains() {
        byte[] withBom = ("﻿" + LF_SOURCE.replace("\n", "\r\n")).getBytes(StandardCharsets.UTF_8);

        String normalized = ScriptTextNormalizer.normalize(withBom);

        assertFalse(normalized.startsWith("﻿"));
        assertFalse(normalized.contains("\r"));
        assertEquals(LF_SOURCE, normalized);
    }

    @Test
    void utf8IsDecodedRegardlessOfPlatformDefault() {
        byte[] umlaut = "größe\r\n".getBytes(StandardCharsets.UTF_8);

        assertArrayEquals("größe\n".getBytes(StandardCharsets.UTF_8),
                ScriptTextNormalizer.normalize(umlaut).getBytes(StandardCharsets.UTF_8));
    }
}

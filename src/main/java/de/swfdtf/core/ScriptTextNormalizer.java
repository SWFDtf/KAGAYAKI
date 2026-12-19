package de.swfdtf.core;

import java.nio.charset.StandardCharsets;
import java.util.Objects;

/**
 * Normalisiert {@code .vjava}-Quelltext ({@code #5501}): Dekodierung stets als UTF-8, ein führendes BOM wird entfernt,
 * Zeilenenden CRLF und CR werden zu LF. Dadurch stimmen Zeilennummern in Fehlermeldungen unabhängig von der
 * Plattform und der Speicherart überein.
 */
public final class ScriptTextNormalizer {

    private static final char BOM = '﻿';

    private ScriptTextNormalizer() {
    }

    /**
     * Normalisiert Rohbytes eines Skripts.
     *
     * @param raw Dateiinhalt als Bytes
     * @return normalisierter Text mit LF-Zeilenenden ohne BOM
     */
    public static String normalize(byte[] raw) {
        Objects.requireNonNull(raw, "raw");
        return normalize(new String(raw, StandardCharsets.UTF_8));
    }

    /**
     * Normalisiert bereits dekodierten Text.
     *
     * @param text Quelltext
     * @return Text mit LF-Zeilenenden ohne führendes BOM
     */
    public static String normalize(String text) {
        Objects.requireNonNull(text, "text");
        String withoutBom = !text.isEmpty() && text.charAt(0) == BOM ? text.substring(1) : text;
        return withoutBom.replace("\r\n", "\n").replace('\r', '\n');
    }
}

package de.swfdtf.web.sub.de.swfdtf.parser;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.time.temporal.TemporalAccessor;
import java.util.Date;
import java.util.Locale;

/** Web-Fassung: feste Locales, Datums-Skeletons erscheinen im Format MEDIUM. */
public final class IcuPlatform {

    private IcuPlatform() {
    }

    public static Locale locale(String language) {
        String lower = language == null ? "" : language.toLowerCase(Locale.ROOT);
        return lower.startsWith("en") ? Locale.US
                : lower.startsWith("ja") ? Locale.JAPAN
                : lower.startsWith("fr") ? Locale.FRANCE
                : Locale.GERMANY;
    }

    static TemporalAccessor temporal(Date date) {
        return Instant.ofEpochMilli(date.getTime()).atZone(ZoneOffset.UTC);
    }

    static DateTimeFormatter skeleton(String skeleton) {
        return DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM);
    }
}

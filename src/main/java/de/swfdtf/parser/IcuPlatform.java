package de.swfdtf.parser;

import de.swfdtf.state.LocalizationAdvancedServices;
import de.swfdtf.state.ReflectionAccess;

import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.time.temporal.TemporalAccessor;
import java.util.Date;
import java.util.Locale;

/**
 * Die plattformabhängigen Teile der ICU-Formatierung. Der Web-Build ersetzt diese Klasse, weil TeaVM
 * {@code forLanguageTag}, {@code Date.toInstant} und {@code ofLocalizedPattern} nicht kennt.
 */
public final class IcuPlatform {

    private IcuPlatform() {
    }

    /**
     * Locale zu einem Sprachnamen der Engine.
     *
     * @param language z. B. {@code deutsch} oder {@code en_US}
     * @return Locale
     */
    public static Locale locale(String language) {
        return LocalizationAdvancedServices.RegionalLocaleResolver.toJavaLocale(language);
    }

    static TemporalAccessor temporal(Date date) {
        return date.toInstant().atZone(ZoneOffset.UTC);
    }

    static DateTimeFormatter skeleton(String skeleton) {
        // Android hat kein ofLocalizedPattern; Skeletons fallen dort auf das Format MEDIUM zurück.
        return ReflectionAccess.isAndroidRuntime()
                ? fallback(skeleton)
                : DateTimeFormatter.ofLocalizedPattern(skeleton);
    }

    static DateTimeFormatter fallback(String skeleton) {
        boolean time = skeleton.matches(".*[HhmsjkKaS].*");
        boolean date = skeleton.matches(".*[yMdEGQLwDF].*");
        if (time && date) {
            return DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT);
        }
        return time ? DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
                : DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM);
    }
}

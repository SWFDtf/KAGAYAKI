package de.swfdtf.core;

import java.nio.ByteBuffer;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalLong;

/**
 * Betriebssystem-Aufrufe per Foreign Function API statt eigener JNI-Hilfsbibliothek ({@code #5526}): libc
 * ({@code sysctlbyname}), IOKit (macOS), D-Bus ({@code libdbus-1}) und DWM ({@code dwmapi.dll}).
 *
 * <p>Jede Methode liefert auf Plattformen ohne die jeweilige Bibliothek eine leere Antwort. Der erste native Aufruf
 * meldet ohne {@code --enable-native-access} eine JDK-Warnung. Zustandslos und thread-sicher.</p>
 */
public final class ForeignPlatformCalls {

    private static final String OS = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
    private static final String IOKIT = "/System/Library/Frameworks/IOKit.framework/IOKit";
    private static final String[] DBUS = {
        "libdbus-1.so.3", "/opt/homebrew/lib/libdbus-1.3.dylib", "/usr/local/lib/libdbus-1.3.dylib"};

    private ForeignPlatformCalls() {
    }

    /**
     * Physischer Arbeitsspeicher laut {@code sysctlbyname("hw.memsize")}.
     *
     * @return Bytes, leer außerhalb von macOS oder bei Fehler
     */
    public static OptionalLong physicalMemoryBytes() {
        if (!isMac()) {
            return OptionalLong.empty();
        }
        Object arena = ForeignAccess.confinedArena();
        try (AutoCloseable scope = (AutoCloseable) arena) {
            Object name = ForeignAccess.utf8(arena, "hw.memsize");
            Object value = ForeignAccess.allocate(arena, Long.BYTES, Long.BYTES);
            Object length = ForeignAccess.allocate(arena, Long.BYTES, Long.BYTES);
            ForeignAccess.view(length).putLong(0, Long.BYTES);
            Object empty = ForeignAccess.allocate(arena, Long.BYTES, Long.BYTES);
            int status = (int) ForeignAccess.call(
                    ForeignAccess.function(null, "sysctlbyname", 'i', "ppppj"), name, value, length, empty, 0L);
            return status == 0 ? OptionalLong.of(ForeignAccess.view(value).getLong(0)) : OptionalLong.empty();
        } catch (Exception e) {
            throw new IllegalStateException("sysctlbyname fehlgeschlagen", e);
        }
    }

    /**
     * Restlaufzeit laut IOKit ({@code IOPSGetTimeRemainingEstimate}).
     *
     * @return Sekunden; {@code -1} unbekannt, {@code -2} Netzbetrieb; leer außerhalb von macOS
     */
    public static OptionalDouble powerTimeRemainingSeconds() {
        if (!isMac()) {
            return OptionalDouble.empty();
        }
        Object result = ForeignAccess.call(
                ForeignAccess.function(IOKIT, "IOPSGetTimeRemainingEstimate", 'd', ""));
        return OptionalDouble.of((double) result);
    }

    /**
     * Version der installierten D-Bus-Bibliothek ({@code dbus_get_version}).
     *
     * @return z. B. {@code 1.16.2}, leer ohne {@code libdbus-1}
     */
    public static Optional<String> dbusVersion() {
        for (String library : DBUS) {
            try {
                Object arena = ForeignAccess.confinedArena();
                try (AutoCloseable scope = (AutoCloseable) arena) {
                    Object parts = ForeignAccess.allocate(arena, 3L * Integer.BYTES, Integer.BYTES);
                    ByteBuffer view = ForeignAccess.view(parts);
                    ForeignAccess.call(ForeignAccess.function(library, "dbus_get_version", 'v', "ppp"),
                            parts, slice(parts, Integer.BYTES), slice(parts, 2L * Integer.BYTES));
                    return Optional.of(view.getInt(0) + "." + view.getInt(4) + "." + view.getInt(8));
                }
            } catch (IllegalStateException | IllegalArgumentException e) {
                // Bibliothek unter diesem Namen nicht vorhanden: nächsten Kandidaten versuchen.
                continue;
            } catch (Exception e) {
                throw new IllegalStateException("dbus_get_version fehlgeschlagen", e);
            }
        }
        return Optional.empty();
    }

    /**
     * Ob die Desktop-Komposition aktiv ist ({@code DwmIsCompositionEnabled}).
     *
     * @return Ergebnis, leer außerhalb von Windows oder bei Fehler
     */
    public static Optional<Boolean> dwmCompositionEnabled() {
        if (!OS.contains("win")) {
            return Optional.empty();
        }
        Object arena = ForeignAccess.confinedArena();
        try (AutoCloseable scope = (AutoCloseable) arena) {
            Object flag = ForeignAccess.allocate(arena, Integer.BYTES, Integer.BYTES);
            int status = (int) ForeignAccess.call(
                    ForeignAccess.function("dwmapi", "DwmIsCompositionEnabled", 'i', "p"), flag);
            return status == 0 ? Optional.of(ForeignAccess.view(flag).getInt(0) != 0) : Optional.empty();
        } catch (Exception e) {
            throw new IllegalStateException("DwmIsCompositionEnabled fehlgeschlagen", e);
        }
    }

    private static Object slice(Object segment, long offset) {
        try {
            return Class.forName("java.lang.foreign.MemorySegment").getMethod("asSlice", long.class)
                    .invoke(segment, offset);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static boolean isMac() {
        return OS.contains("mac");
    }
}

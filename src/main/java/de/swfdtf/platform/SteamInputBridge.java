package de.swfdtf.platform;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.function.Supplier;
import java.util.function.ToLongFunction;

/**
 * Steam-Input-Brücke ({@code #2435}) ohne harte Steam-Laufzeitabhängigkeit.
 *
 * <p>{@link #open(Supplier, HidTransportService)} fragt den Lader nach einer {@link SteamInputNative}-Bindung
 * (Standard: {@link FfmSteamInputNative#loadDefault()}, die {@code steam_api64} dynamisch per FFM bindet). Fehlt die
 * Bibliothek, liefert der Lader nichts oder schlägt {@code Init} fehl, arbeitet die Brücke im Modus
 * {@link Backend#GLFW_HID_FALLBACK}: alle Abfragen liefern leere Ergebnisse, nichts wirft, und
 * {@link #fallbackHid()} nennt den HID-Transport, über den der Aufrufer die Eingabe wie bisher (GLFW/HID,
 * {@code DualSenseReportCodec}) bezieht. Im Steam-Modus werden Action-Set- und Aktions-Handles je Name einmal
 * aufgelöst und zwischengespeichert; ein Handle {@code 0} (unbekannter Name) wird als leer gemeldet.
 * Nicht thread-sicher (Steam Input gehört auf den Hauptthread).</p>
 */
public final class SteamInputBridge implements AutoCloseable {

    /** Aktives Eingabe-Backend. */
    public enum Backend {
        /** Steam Input über die native Bibliothek. */
        STEAM_INPUT,
        /** Steam nicht verfügbar: natives GLFW/HID. */
        GLFW_HID_FALLBACK
    }

    private final SteamInputNative steam;
    private final HidTransportService fallbackHid;
    private final Map<String, Long> actionSets = new HashMap<>();
    private final Map<String, Long> digitalActions = new HashMap<>();
    private final Map<String, Long> analogActions = new HashMap<>();

    private SteamInputBridge(SteamInputNative steam, HidTransportService fallbackHid) {
        this.steam = steam;
        this.fallbackHid = fallbackHid;
    }

    /**
     * Öffnet die Brücke mit dem Standard-Lader ({@code steam_api64} per FFM).
     *
     * @param fallbackHid HID-Transport für den Fallback (darf {@code null} sein)
     * @return Brücke (nie {@code null})
     */
    public static SteamInputBridge open(HidTransportService fallbackHid) {
        return open(FfmSteamInputNative::loadDefault, fallbackHid);
    }

    /**
     * Öffnet die Brücke mit einem eigenen Lader.
     *
     * @param loader liefert die Steam-Bindung oder leer
     * @param fallbackHid HID-Transport für den Fallback (darf {@code null} sein)
     * @return Brücke (nie {@code null}); bei fehlender Bibliothek oder fehlgeschlagenem {@code Init} im Fallback
     */
    public static SteamInputBridge open(Supplier<Optional<SteamInputNative>> loader,
            HidTransportService fallbackHid) {
        Objects.requireNonNull(loader, "loader");
        Optional<SteamInputNative> loaded;
        try {
            loaded = loader.get();
        } catch (RuntimeException | LinkageError e) {
            loaded = Optional.empty();
        }
        if (loaded.isPresent()) {
            SteamInputNative candidate = loaded.get();
            boolean ready;
            try {
                ready = candidate.init();
            } catch (RuntimeException | LinkageError e) {
                ready = false;
            }
            if (ready) {
                return new SteamInputBridge(candidate, fallbackHid);
            }
            closeQuietly(candidate);
        }
        return new SteamInputBridge(null, fallbackHid);
    }

    /**
     * Liefert das aktive Backend.
     *
     * @return Backend
     */
    public Backend backend() {
        return steam != null ? Backend.STEAM_INPUT : Backend.GLFW_HID_FALLBACK;
    }

    /**
     * Liefert den HID-Transport für den Fallback.
     *
     * @return Transport oder leer
     */
    public Optional<HidTransportService> fallbackHid() {
        return Optional.ofNullable(fallbackHid);
    }

    /** Verarbeitet einen Steam-Input-Frame (im Fallback ohne Wirkung). */
    public void runFrame() {
        if (steam != null) {
            steam.runFrame();
        }
    }

    /**
     * Löst ein Action-Set auf; das Ergebnis wird zwischengespeichert.
     *
     * @param name Name des Action-Sets
     * @return Handle oder leer (Fallback oder unbekannter Name)
     */
    public OptionalLong actionSetHandle(String name) {
        return resolve(actionSets, name, steam == null ? null : steam::actionSetHandle);
    }

    /**
     * Löst eine digitale Aktion auf.
     *
     * @param name Aktionsname
     * @return Handle oder leer
     */
    public OptionalLong digitalActionHandle(String name) {
        return resolve(digitalActions, name, steam == null ? null : steam::digitalActionHandle);
    }

    /**
     * Löst eine analoge Aktion auf.
     *
     * @param name Aktionsname
     * @return Handle oder leer
     */
    public OptionalLong analogActionHandle(String name) {
        return resolve(analogActions, name, steam == null ? null : steam::analogActionHandle);
    }

    /**
     * Aktiviert ein Action-Set über seinen Namen für einen Controller.
     *
     * @param controller Controller-Handle
     * @param actionSetName Name des Action-Sets
     * @return {@code true}, wenn das Set aufgelöst und aktiviert wurde
     */
    public boolean activateActionSet(long controller, String actionSetName) {
        OptionalLong handle = actionSetHandle(actionSetName);
        if (handle.isEmpty()) {
            return false;
        }
        steam.activateActionSet(controller, handle.getAsLong());
        return true;
    }

    /**
     * Liest eine digitale Aktion.
     *
     * @param controller Controller-Handle
     * @param actionName Aktionsname
     * @return Zustand oder leer
     */
    public Optional<SteamInputNative.DigitalActionData> digital(long controller, String actionName) {
        OptionalLong handle = digitalActionHandle(actionName);
        return handle.isEmpty() ? Optional.empty()
                : Optional.of(steam.digitalActionData(controller, handle.getAsLong()));
    }

    /**
     * Liest eine analoge Aktion.
     *
     * @param controller Controller-Handle
     * @param actionName Aktionsname
     * @return Zustand oder leer
     */
    public Optional<SteamInputNative.AnalogActionData> analog(long controller, String actionName) {
        OptionalLong handle = analogActionHandle(actionName);
        return handle.isEmpty() ? Optional.empty()
                : Optional.of(steam.analogActionData(controller, handle.getAsLong()));
    }

    /**
     * Liest die Bewegungsdaten eines Controllers.
     *
     * @param controller Controller-Handle
     * @return Daten oder leer im Fallback
     */
    public Optional<SteamInputNative.MotionData> motion(long controller) {
        return steam == null ? Optional.empty() : Optional.of(steam.motionData(controller));
    }

    /**
     * Liefert die verbundenen Steam-Controller.
     *
     * @return Handles (im Fallback leer)
     */
    public long[] controllers() {
        return steam == null ? new long[0] : steam.connectedControllers();
    }

    @Override
    public void close() {
        if (steam != null) {
            steam.close();
        }
    }

    private static OptionalLong resolve(Map<String, Long> cache, String name,
            ToLongFunction<String> resolver) {
        if (resolver == null) {
            return OptionalLong.empty();
        }
        Long handle = cache.computeIfAbsent(name, resolver::applyAsLong);
        return handle == 0 ? OptionalLong.empty() : OptionalLong.of(handle);
    }

    private static void closeQuietly(SteamInputNative candidate) {
        try {
            candidate.close();
        } catch (RuntimeException | LinkageError e) {
            // Fallback wird ohnehin aktiv
        }
    }
}

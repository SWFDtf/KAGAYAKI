package de.swfdtf.platform;

import java.lang.invoke.MethodHandle;
import java.util.List;
import java.util.Optional;

/**
 * GOG-Galaxy-Adapter ({@code #2836}): Authentifizierung, Cloud-Save-Synchronisation und Errungenschaften über die
 * Galaxy-Bibliothek ({@code Galaxy64.dll}, {@code libGalaxy64.so}, {@code libGalaxy64.dylib}) per Java-21-FFM.
 * Fehlt die Bibliothek, lässt sich der Client nicht anmelden oder fehlt ein Symbol, liefert {@link #initialize()}
 * {@code false}; {@link StorefrontServices#select} schaltet dann sauber auf den lokalen
 * {@link OfflineStorefrontService} zurück.
 *
 * <p><b>Bindungsvertrag:</b> Das GOG-Galaxy-SDK selbst hat nur eine C++-Schnittstelle. Dieser Adapter bindet daher
 * eine C-Flat-Schicht mit den Symbolen {@code GalaxyFlat_Init(clientId, clientSecret)},
 * {@code GalaxyFlat_SignIn()}, {@code GalaxyFlat_ProcessData()}, {@code GalaxyFlat_UserId()},
 * {@code GalaxyFlat_SetAchievement(id)}, {@code GalaxyFlat_GetAchievement(id, bool*)},
 * {@code GalaxyFlat_CloudWrite(name, data, size)}, {@code GalaxyFlat_CloudSize(name)},
 * {@code GalaxyFlat_CloudRead(name, buffer, size)} und {@code GalaxyFlat_Shutdown()}, wie sie ein dünner
 * C-Shim vor dem SDK exportieren muss. Der Workshop wird nicht unterstützt.</p>
 */
public final class GalaxyStorefrontProvider implements StoreSdkBridge, AutoCloseable {

    /** Kandidaten für den Bibliotheksnamen (Windows, Linux, macOS). */
    public static final List<String> LIBRARY_CANDIDATES =
            List.of("Galaxy64.dll", "libGalaxy64.so", "libGalaxy64.dylib");

    private final FfmLibrary library;
    private final String clientId;
    private final String clientSecret;
    private boolean ready;
    private MethodHandle processData;
    private MethodHandle shutdown;
    private MethodHandle userId;
    private MethodHandle setAchievement;
    private MethodHandle getAchievement;
    private MethodHandle cloudWrite;
    private MethodHandle cloudSize;
    private MethodHandle cloudRead;

    private GalaxyStorefrontProvider(FfmLibrary library, String clientId, String clientSecret) {
        this.library = library;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
    }

    /**
     * Lädt die Galaxy-Bibliothek aus den Standardkandidaten.
     *
     * @param clientId     Galaxy-Client-ID des Spiels
     * @param clientSecret Galaxy-Client-Secret des Spiels
     * @return Adapter; {@link #initialize()} liefert {@code false}, wenn keine Bibliothek ladbar ist
     */
    public static GalaxyStorefrontProvider loadDefault(String clientId, String clientSecret) {
        return load(LIBRARY_CANDIDATES, clientId, clientSecret);
    }

    /**
     * Lädt die erste ladbare Bibliothek aus den Kandidaten.
     *
     * @param candidates   Namen oder Pfade
     * @param clientId     Galaxy-Client-ID
     * @param clientSecret Galaxy-Client-Secret
     * @return Adapter; {@link #initialize()} liefert {@code false}, wenn keine Bibliothek ladbar ist
     */
    public static GalaxyStorefrontProvider load(List<String> candidates, String clientId, String clientSecret) {
        return new GalaxyStorefrontProvider(FfmLibrary.open(candidates).orElse(null), clientId, clientSecret);
    }

    @Override
    public StorefrontKind kind() {
        return StorefrontKind.GOG;
    }

    @Override
    public synchronized boolean initialize() {
        if (ready) {
            return true;
        }
        if (library == null) {
            return false;
        }
        try {
            Object address = ForeignFunctions.layout("address");
            Object bool = ForeignFunctions.layout("boolean");
            Object i32 = ForeignFunctions.layout("int");
            Object i64 = ForeignFunctions.layout("long");
            MethodHandle init = library.bind("GalaxyFlat_Init", bool, address, address);
            MethodHandle signIn = library.bind("GalaxyFlat_SignIn", bool);
            processData = library.bind("GalaxyFlat_ProcessData", null);
            shutdown = library.bind("GalaxyFlat_Shutdown", null);
            userId = library.bind("GalaxyFlat_UserId", i64);
            setAchievement = library.bind("GalaxyFlat_SetAchievement", bool, address);
            getAchievement = library.bind("GalaxyFlat_GetAchievement", bool, address, address);
            cloudWrite = library.bind("GalaxyFlat_CloudWrite", bool, address, address, i32);
            cloudSize = library.bind("GalaxyFlat_CloudSize", i32, address);
            cloudRead = library.bind("GalaxyFlat_CloudRead", i32, address, address, i32);
            Object arena = ForeignFunctions.confinedArena();
            try {
                boolean initialized = (Boolean) FfmLibrary.invoke(init, ForeignFunctions.utf8(arena, clientId),
                        ForeignFunctions.utf8(arena, clientSecret));
                if (!initialized) {
                    return false;
                }
            } finally {
                FfmLibrary.close(arena);
            }
            if (!(Boolean) FfmLibrary.invoke(signIn)) {
                FfmLibrary.invoke(shutdown);
                return false;
            }
            ready = true;
            return true;
        } catch (StoreSdkException | LinkageError e) {
            return false;
        }
    }

    /**
     * Verarbeitet ausstehende Galaxy-Ereignisse (einmal pro Frame).
     *
     * @throws StoreSdkException wenn das SDK nicht initialisiert ist
     */
    public synchronized void pump() {
        requireReady();
        FfmLibrary.invoke(processData);
    }

    @Override
    public synchronized String userId() {
        requireReady();
        return Long.toUnsignedString((Long) FfmLibrary.invoke(userId));
    }

    @Override
    public synchronized void setAchievement(String storeAchievementId) {
        requireReady();
        Object arena = ForeignFunctions.confinedArena();
        try {
            if (!(Boolean) FfmLibrary.invoke(setAchievement, ForeignFunctions.utf8(arena, storeAchievementId))) {
                throw new StoreSdkException("Errungenschaft abgelehnt: " + storeAchievementId);
            }
        } finally {
            FfmLibrary.close(arena);
        }
    }

    @Override
    public synchronized boolean achievement(String storeAchievementId) {
        requireReady();
        Object arena = ForeignFunctions.confinedArena();
        try {
            Object out = ForeignFunctions.allocate(arena, 1);
            if (!(Boolean) FfmLibrary.invoke(getAchievement, ForeignFunctions.utf8(arena, storeAchievementId),
                    out)) {
                throw new StoreSdkException("Errungenschaft unbekannt: " + storeAchievementId);
            }
            return ForeignFunctions.bytes(out)[0] != 0;
        } finally {
            FfmLibrary.close(arena);
        }
    }

    @Override
    public synchronized void cloudWrite(String name, byte[] data) {
        requireReady();
        Object arena = ForeignFunctions.confinedArena();
        try {
            Object buffer = ForeignFunctions.allocate(arena, Math.max(1, data.length));
            ForeignFunctions.write(buffer, data);
            if (!(Boolean) FfmLibrary.invoke(cloudWrite, ForeignFunctions.utf8(arena, name), buffer, data.length)) {
                throw new StoreSdkException("Cloud-Save fehlgeschlagen: " + name);
            }
        } finally {
            FfmLibrary.close(arena);
        }
    }

    @Override
    public synchronized Optional<byte[]> cloudRead(String name) {
        requireReady();
        Object arena = ForeignFunctions.confinedArena();
        try {
            Object path = ForeignFunctions.utf8(arena, name);
            int size = (Integer) FfmLibrary.invoke(cloudSize, path);
            if (size < 0) {
                return Optional.empty();
            }
            Object buffer = ForeignFunctions.allocate(arena, Math.max(1, size));
            int read = (Integer) FfmLibrary.invoke(cloudRead, path, buffer, size);
            byte[] all = ForeignFunctions.bytes(buffer);
            byte[] result = new byte[Math.max(0, Math.min(read, size))];
            System.arraycopy(all, 0, result, 0, result.length);
            return Optional.of(result);
        } finally {
            FfmLibrary.close(arena);
        }
    }

    @Override
    public boolean overlayActive() {
        return false;
    }

    @Override
    public List<StorefrontService.WorkshopItem> subscribedItems() {
        return List.of();
    }

    @Override
    public StorefrontService.WorkshopItem publishItem(String title, byte[] content) {
        throw new UnsupportedOperationException("GOG-Galaxy-Workshop wird nicht unterstützt");
    }

    /**
     * Beendet das SDK (idempotent).
     */
    @Override
    public synchronized void close() {
        if (ready) {
            ready = false;
            FfmLibrary.invoke(shutdown);
        }
    }

    private void requireReady() {
        if (!ready) {
            throw new StoreSdkException("Galaxy-SDK nicht initialisiert");
        }
    }
}

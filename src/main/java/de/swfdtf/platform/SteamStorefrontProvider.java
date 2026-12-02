package de.swfdtf.platform;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.nio.ByteBuffer;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * Steamworks-Adapter ({@code #2835}): bindet die C-Flat-API der {@code steam_api64}-Bibliothek
 * ({@code SteamAPI_*}) über Java-21-FFM ohne JNI-C-Wrapper für Achievements, Stats, Cloud-Speicher samt Quote und
 * Overlay-Callbacks. Als {@link StoreSdkBridge} fügt er sich in {@link SdkStorefrontService} und
 * {@link StorefrontServices} ein; fehlt die Bibliothek oder liefert {@code SteamAPI_Init} {@code false}, meldet
 * {@link #initialize()} {@code false} und der Offline-Fallback übernimmt.
 *
 * <p>{@link #pump()} ruft {@code SteamAPI_RunCallbacks()} auf und gehört einmal pro Frame in die Hauptschleife.
 * Das Overlay wird über ein natives {@code CCallbackBase}-Objekt (vtable aus FFM-Upcall-Stubs) für
 * {@code GameOverlayActivated_t} ({@code 331}) verfolgt. Der Workshop wird nicht unterstützt
 * ({@link #subscribedItems()} leer, {@link #publishItem} wirft {@link UnsupportedOperationException}).
 * Nicht thread-sicher außer {@link #overlayActive()}; alle Steam-Aufrufe gehören auf den Hauptthread.</p>
 */
public final class SteamStorefrontProvider implements StoreSdkBridge, AutoCloseable {

    /** Kandidaten für den Bibliotheksnamen (Windows, macOS, Linux). */
    public static final List<String> LIBRARY_CANDIDATES =
            List.of("steam_api64", "libsteam_api.dylib", "libsteam_api.so");

    /** Callback-ID von {@code GameOverlayActivated_t}. */
    static final int OVERLAY_CALLBACK_ID = 331;

    private static final List<String> USER_STATS = List.of("SteamAPI_SteamUserStats_v013",
            "SteamAPI_SteamUserStats_v012", "SteamAPI_SteamUserStats_v011", "SteamAPI_SteamUserStats_v010");
    private static final List<String> USER = List.of("SteamAPI_SteamUser_v023", "SteamAPI_SteamUser_v021",
            "SteamAPI_SteamUser_v020");
    private static final List<String> REMOTE_STORAGE = List.of("SteamAPI_SteamRemoteStorage_v016",
            "SteamAPI_SteamRemoteStorage_v014");
    private static final int CALLBACK_SIZE = 12;

    /**
     * Cloud-Quote des Nutzers.
     *
     * @param totalBytes     Gesamtkontingent in Bytes
     * @param availableBytes noch freie Bytes
     */
    public record CloudQuota(long totalBytes, long availableBytes) {

        /**
         * Belegte Bytes.
         *
         * @return Gesamtkontingent abzüglich frei
         */
        public long usedBytes() {
            return totalBytes - availableBytes;
        }
    }

    private final FfmLibrary library;
    private volatile boolean overlayActive;
    private boolean ready;
    private Object stats;
    private Object user;
    private Object storage;
    private Object callbackObject;
    private MethodHandle runCallbacks;
    private MethodHandle shutdown;
    private MethodHandle setAchievement;
    private MethodHandle getAchievement;
    private MethodHandle storeStats;
    private MethodHandle setStat;
    private MethodHandle getStat;
    private MethodHandle getSteamId;
    private MethodHandle fileWrite;
    private MethodHandle fileRead;
    private MethodHandle fileSize;
    private MethodHandle fileExists;
    private MethodHandle getQuota;
    private MethodHandle unregister;

    private SteamStorefrontProvider(FfmLibrary library) {
        this.library = library;
    }

    /**
     * Lädt {@code steam_api64} aus den Standardkandidaten.
     *
     * @return Adapter; {@link #initialize()} liefert {@code false}, wenn Steam nicht vorhanden ist
     */
    public static SteamStorefrontProvider loadDefault() {
        return new SteamStorefrontProvider(FfmLibrary.open(LIBRARY_CANDIDATES).orElse(null));
    }

    /**
     * Lädt eine bestimmte Bibliothek (Tests, portable Installationen).
     *
     * @param pathOrName Pfad oder Name der Bibliothek
     * @return Adapter; {@link #initialize()} liefert {@code false}, wenn sie nicht ladbar ist
     */
    public static SteamStorefrontProvider load(String pathOrName) {
        return new SteamStorefrontProvider(FfmLibrary.open(List.of(pathOrName)).orElse(null));
    }

    /**
     * Bindet an eine beliebige Symboltabelle.
     *
     * @param symbols liefert zu einem Symbolnamen die Adresse ({@code MemorySegment}) oder leer
     * @return Adapter
     */
    public static SteamStorefrontProvider load(Function<String, Optional<Object>> symbols) {
        return new SteamStorefrontProvider(FfmLibrary.of(symbols).orElse(null));
    }

    @Override
    public StorefrontKind kind() {
        return StorefrontKind.STEAM;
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
            MethodHandle init = library.bind("SteamAPI_Init", bool);
            if (!(Boolean) FfmLibrary.invoke(init)) {
                return false;
            }
            runCallbacks = library.bind("SteamAPI_RunCallbacks", null);
            shutdown = library.bind("SteamAPI_Shutdown", null);
            stats = accessor(USER_STATS);
            user = accessor(USER);
            storage = accessor(REMOTE_STORAGE);
            setAchievement = library.bind("SteamAPI_ISteamUserStats_SetAchievement", bool, address, address);
            getAchievement = library.bind("SteamAPI_ISteamUserStats_GetAchievement", bool, address, address,
                    address);
            storeStats = library.bind("SteamAPI_ISteamUserStats_StoreStats", bool, address);
            setStat = library.bind("SteamAPI_ISteamUserStats_SetStatInt32", bool, address, address, i32);
            getStat = library.bind("SteamAPI_ISteamUserStats_GetStatInt32", bool, address, address, address);
            getSteamId = library.bind("SteamAPI_ISteamUser_GetSteamID", i64, address);
            fileWrite = library.bind("SteamAPI_ISteamRemoteStorage_FileWrite", bool, address, address, address, i32);
            fileRead = library.bind("SteamAPI_ISteamRemoteStorage_FileRead", i32, address, address, address, i32);
            fileSize = library.bind("SteamAPI_ISteamRemoteStorage_GetFileSize", i32, address, address);
            fileExists = library.bind("SteamAPI_ISteamRemoteStorage_FileExists", bool, address, address);
            getQuota = library.bind("SteamAPI_ISteamRemoteStorage_GetQuota", bool, address, address, address);
            registerOverlayCallback();
            if (library.has("SteamAPI_ISteamUserStats_RequestCurrentStats")) {
                FfmLibrary.invoke(library.bind("SteamAPI_ISteamUserStats_RequestCurrentStats", bool, address),
                        stats);
            }
            ready = true;
            return true;
        } catch (StoreSdkException | ReflectiveOperationException | LinkageError e) {
            return false;
        }
    }

    private Object accessor(List<String> candidates) {
        String name = library.firstPresent(candidates)
                .orElseThrow(() -> new StoreSdkException("Interface-Accessor fehlt: " + candidates.get(0)));
        return FfmLibrary.invoke(library.bind(name, ForeignFunctions.layout("address")));
    }

    private void registerOverlayCallback() throws ReflectiveOperationException {
        if (!library.has("SteamAPI_RegisterCallback")) {
            return;
        }
        Object address = ForeignFunctions.layout("address");
        Object bool = ForeignFunctions.layout("boolean");
        Object i32 = ForeignFunctions.layout("int");
        Object i64 = ForeignFunctions.layout("long");
        Class<?> seg = ForeignFunctions.segmentClass();
        MethodHandles.Lookup lookup = MethodHandles.lookup();
        MethodHandle run = lookup.findVirtual(SteamStorefrontProvider.class, "onCallback",
                MethodType.methodType(void.class, Object.class, Object.class)).bindTo(this)
                .asType(MethodType.methodType(void.class, seg, seg));
        MethodHandle runWithResult = lookup.findVirtual(SteamStorefrontProvider.class, "onCallbackWithResult",
                MethodType.methodType(void.class, Object.class, Object.class, boolean.class, long.class))
                .bindTo(this).asType(MethodType.methodType(void.class, seg, seg, boolean.class, long.class));
        MethodHandle size = lookup.findVirtual(SteamStorefrontProvider.class, "callbackSize",
                MethodType.methodType(int.class, Object.class)).bindTo(this)
                .asType(MethodType.methodType(int.class, seg));
        Object linker = library.linker();
        Object[] stubs = {
            ForeignFunctions.upcall(linker, run, null, address, address),
            ForeignFunctions.upcall(linker, runWithResult, null, address, address, bool, i64),
            ForeignFunctions.upcall(linker, size, i32, address)
        };
        Object arena = ForeignFunctions.globalArena();
        Object vtable = ForeignFunctions.allocate(arena, 8L * stubs.length);
        ByteBuffer table = FfmLibrary.buffer(vtable, 8L * stubs.length);
        for (int i = 0; i < stubs.length; i++) {
            table.putLong(i * 8, FfmLibrary.address(stubs[i]));
        }
        // CCallbackBase: vptr (0), m_nCallbackFlags (8), m_iCallback (12)
        callbackObject = ForeignFunctions.allocate(arena, 16);
        ByteBuffer object = FfmLibrary.buffer(callbackObject, 16);
        object.putLong(0, FfmLibrary.address(vtable));
        object.putInt(12, OVERLAY_CALLBACK_ID);
        FfmLibrary.invoke(library.bind("SteamAPI_RegisterCallback", null, address, i32), callbackObject,
                OVERLAY_CALLBACK_ID);
        if (library.has("SteamAPI_UnregisterCallback")) {
            unregister = library.bind("SteamAPI_UnregisterCallback", null, address);
        }
    }

    // Wird per Upcall-Stub von Steam aufgerufen (CCallbackBase::Run).
    @SuppressWarnings("unused")
    private void onCallback(Object self, Object parameter) {
        overlayActive = FfmLibrary.buffer(parameter, CALLBACK_SIZE).get(0) != 0;
    }

    // Wird per Upcall-Stub von Steam aufgerufen (CCallbackBase::Run mit Call-Result).
    @SuppressWarnings("unused")
    private void onCallbackWithResult(Object self, Object parameter, boolean ioFailure, long apiCall) {
        if (!ioFailure) {
            onCallback(self, parameter);
        }
    }

    // Wird per Upcall-Stub von Steam aufgerufen (CCallbackBase::GetCallbackSizeBytes).
    @SuppressWarnings("unused")
    private int callbackSize(Object self) {
        return CALLBACK_SIZE;
    }

    /**
     * Ruft {@code SteamAPI_RunCallbacks()} auf (einmal pro Frame): liefert Overlay- und Statistik-Callbacks aus.
     *
     * @throws StoreSdkException wenn das SDK nicht initialisiert ist
     */
    public synchronized void pump() {
        requireReady();
        FfmLibrary.invoke(runCallbacks);
    }

    @Override
    public synchronized String userId() {
        requireReady();
        return Long.toUnsignedString((Long) FfmLibrary.invoke(getSteamId, user));
    }

    @Override
    public synchronized void setAchievement(String storeAchievementId) {
        requireReady();
        Object arena = ForeignFunctions.confinedArena();
        try {
            Object name = ForeignFunctions.utf8(arena, storeAchievementId);
            if (!(Boolean) FfmLibrary.invoke(setAchievement, stats, name)) {
                throw new StoreSdkException("SetAchievement abgelehnt: " + storeAchievementId);
            }
            if (!(Boolean) FfmLibrary.invoke(storeStats, stats)) {
                throw new StoreSdkException("StoreStats fehlgeschlagen");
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
            Object name = ForeignFunctions.utf8(arena, storeAchievementId);
            Object out = ForeignFunctions.allocate(arena, 1);
            if (!(Boolean) FfmLibrary.invoke(getAchievement, stats, name, out)) {
                throw new StoreSdkException("GetAchievement abgelehnt: " + storeAchievementId);
            }
            return ForeignFunctions.bytes(out)[0] != 0;
        } finally {
            FfmLibrary.close(arena);
        }
    }

    /**
     * Schreibt einen ganzzahligen Statistikwert und überträgt ihn an Steam.
     *
     * @param name  Statistikname
     * @param value Wert
     * @throws StoreSdkException wenn Steam den Wert ablehnt
     */
    public synchronized void setIntStat(String name, int value) {
        requireReady();
        Object arena = ForeignFunctions.confinedArena();
        try {
            if (!(Boolean) FfmLibrary.invoke(setStat, stats, ForeignFunctions.utf8(arena, name), value)
                    || !(Boolean) FfmLibrary.invoke(storeStats, stats)) {
                throw new StoreSdkException("Stat abgelehnt: " + name);
            }
        } finally {
            FfmLibrary.close(arena);
        }
    }

    /**
     * Liest einen ganzzahligen Statistikwert.
     *
     * @param name Statistikname
     * @return Wert
     * @throws StoreSdkException wenn die Statistik unbekannt ist
     */
    public synchronized int intStat(String name) {
        requireReady();
        Object arena = ForeignFunctions.confinedArena();
        try {
            Object out = ForeignFunctions.allocate(arena, 4);
            if (!(Boolean) FfmLibrary.invoke(getStat, stats, ForeignFunctions.utf8(arena, name), out)) {
                throw new StoreSdkException("Stat unbekannt: " + name);
            }
            return FfmLibrary.buffer(out, 4).getInt(0);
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
            if (!(Boolean) FfmLibrary.invoke(fileWrite, storage, ForeignFunctions.utf8(arena, name), buffer,
                    data.length)) {
                throw new StoreSdkException("FileWrite fehlgeschlagen: " + name);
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
            if (!(Boolean) FfmLibrary.invoke(fileExists, storage, path)) {
                return Optional.empty();
            }
            int size = (Integer) FfmLibrary.invoke(fileSize, storage, path);
            Object buffer = ForeignFunctions.allocate(arena, Math.max(1, size));
            int read = (Integer) FfmLibrary.invoke(fileRead, storage, path, buffer, size);
            byte[] all = ForeignFunctions.bytes(buffer);
            byte[] result = new byte[Math.max(0, Math.min(read, size))];
            System.arraycopy(all, 0, result, 0, result.length);
            return Optional.of(result);
        } finally {
            FfmLibrary.close(arena);
        }
    }

    /**
     * Liefert die Steam-Cloud-Quote des Nutzers.
     *
     * @return Gesamt- und freie Bytes
     * @throws StoreSdkException wenn Steam die Quote nicht liefert
     */
    public synchronized CloudQuota cloudQuota() {
        requireReady();
        Object arena = ForeignFunctions.confinedArena();
        try {
            Object total = ForeignFunctions.allocate(arena, 8);
            Object available = ForeignFunctions.allocate(arena, 8);
            if (!(Boolean) FfmLibrary.invoke(getQuota, storage, total, available)) {
                throw new StoreSdkException("GetQuota fehlgeschlagen");
            }
            return new CloudQuota(FfmLibrary.buffer(total, 8).getLong(0),
                    FfmLibrary.buffer(available, 8).getLong(0));
        } finally {
            FfmLibrary.close(arena);
        }
    }

    @Override
    public boolean overlayActive() {
        return overlayActive;
    }

    @Override
    public List<StorefrontService.WorkshopItem> subscribedItems() {
        return List.of();
    }

    @Override
    public StorefrontService.WorkshopItem publishItem(String title, byte[] content) {
        throw new UnsupportedOperationException("Steam-Workshop-Upload wird nicht unterstützt");
    }

    /**
     * Meldet das Callback ab und ruft {@code SteamAPI_Shutdown()} auf (idempotent).
     */
    @Override
    public synchronized void close() {
        if (!ready) {
            return;
        }
        ready = false;
        if (unregister != null) {
            FfmLibrary.invoke(unregister, callbackObject);
        }
        FfmLibrary.invoke(shutdown);
    }

    private void requireReady() {
        if (!ready) {
            throw new StoreSdkException("Steam-SDK nicht initialisiert");
        }
    }
}

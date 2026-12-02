package de.swfdtf.platform;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Vertrags-Testsuite aller {@link StoreSdkBridge}-Adapter ({@code #2837}): Achievements und Cloud-Speicher müssen
 * unter Steam, Galaxy, Epic (EOS) und der Referenz identisch reagieren. Konkrete Unterklassen liefern über
 * {@link #create()} einen frischen, initialisierbaren Adapter mit den bekannten Achievements {@code ACH_A} und
 * {@code ACH_B}.
 */
abstract class StoreSdkBridgeContract {

    private StoreSdkBridge bridge;

    /**
     * Erzeugt einen frischen Adapter.
     *
     * @return Adapter (noch nicht initialisiert)
     * @throws Exception bei Aufbaufehlern
     */
    abstract StoreSdkBridge create() throws Exception;

    /**
     * Initialisiert den Adapter.
     *
     * @return initialisierter Adapter
     * @throws Exception bei Aufbaufehlern
     */
    final StoreSdkBridge ready() throws Exception {
        if (bridge == null) {
            bridge = create();
            assertTrue(bridge.initialize(), "initialize()");
        }
        return bridge;
    }

    @AfterEach
    void closeBridge() throws Exception {
        if (bridge instanceof AutoCloseable closeable) {
            closeable.close();
        }
    }

    @Test
    void initializeProvidesUserIdAndKind() throws Exception {
        StoreSdkBridge sdk = ready();
        assertNotNull(sdk.kind());
        assertFalse(sdk.userId().isBlank());
    }

    @Test
    void achievementUnlockIsVisibleAndIdempotent() throws Exception {
        StoreSdkBridge sdk = ready();
        assertFalse(sdk.achievement("ACH_A"));
        sdk.setAchievement("ACH_A");
        sdk.setAchievement("ACH_A");
        assertTrue(sdk.achievement("ACH_A"));
        assertFalse(sdk.achievement("ACH_B"));
    }

    @Test
    void cloudSaveRoundTripsOverwritesAndReportsMissing() throws Exception {
        StoreSdkBridge sdk = ready();
        assertEquals(Optional.empty(), sdk.cloudRead("missing.sav"));
        byte[] first = "chapter=1".getBytes(StandardCharsets.UTF_8);
        sdk.cloudWrite("slot1.sav", first);
        assertArrayEquals(first, sdk.cloudRead("slot1.sav").orElseThrow());
        byte[] second = new byte[200];
        for (int i = 0; i < second.length; i++) {
            second[i] = (byte) (i * 7);
        }
        sdk.cloudWrite("slot1.sav", second);
        assertArrayEquals(second, sdk.cloudRead("slot1.sav").orElseThrow());
        sdk.cloudWrite("empty.sav", new byte[0]);
        assertEquals(0, sdk.cloudRead("empty.sav").orElseThrow().length);
    }

    @Test
    void cloudSaveIsDefensivelyCopied() throws Exception {
        StoreSdkBridge sdk = ready();
        byte[] data = {1, 2, 3};
        sdk.cloudWrite("copy.sav", data);
        data[0] = 99;
        byte[] read = sdk.cloudRead("copy.sav").orElseThrow();
        assertEquals(1, read[0]);
        read[1] = 99;
        assertEquals(2, sdk.cloudRead("copy.sav").orElseThrow()[1]);
    }

    @Test
    void overlayIsInactiveAndWorkshopListIsNotNullInitially() throws Exception {
        StoreSdkBridge sdk = ready();
        assertFalse(sdk.overlayActive());
        assertNotNull(sdk.subscribedItems());
    }
}

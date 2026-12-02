package de.swfdtf.platform;

import java.util.Set;

/** Vertrags-Testsuite gegen die Referenz-Bridge ({@code #2837}). */
class SimulatedStoreSdkBridgeContractTest extends StoreSdkBridgeContract {
    @Override
    StoreSdkBridge create() {
        return new SimulatedStoreSdkBridge(StorefrontKind.EPIC, "sim-user", Set.of("ACH_A", "ACH_B"));
    }
}

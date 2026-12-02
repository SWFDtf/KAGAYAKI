package de.swfdtf.platform;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Vertrags-Testsuite gegen den Steam-Adapter mit nativer Mock-Bibliothek ({@code #2837}, Vergleich). */
class StoreSdkBridgeContractSteamTest extends StoreSdkBridgeContract {

    @TempDir
    Path work;

    @BeforeAll
    static void requireCompiler() {
        assumeTrue(NativeMockLibrary.available(), "kein C-Compiler / FFM");
    }

    @Override
    StoreSdkBridge create() throws Exception {
        return SteamStorefrontProvider.load(
                NativeMockLibrary.compile(work, "steam_api_mock", SteamMockSource.C).toString());
    }
}

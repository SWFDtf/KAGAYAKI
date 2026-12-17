package de.swfdtf;

import de.swfdtf.tools.VpatchTransaction;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class StandaloneMainPatchRecoveryTest {

    @Test
    void gameStartRestoresTheStateBeforeAnInterruptedPatch(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("game.vpak"), "neu");
        Files.writeString(dir.resolve("game.vpak" + VpatchTransaction.BACKUP_SUFFIX), "alt");
        Files.writeString(dir.resolve(VpatchTransaction.JOURNAL), "VPJ1\nF game.vpak\n");

        StandaloneMain.recoverInterruptedPatch(dir);

        assertEquals("alt", Files.readString(dir.resolve("game.vpak")));
        assertFalse(Files.exists(dir.resolve(VpatchTransaction.JOURNAL)));
    }
}

package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft {@link TextureBudgetPolicy} gegen das Akzeptanzkriterium von {@code #5483}.
 */
class TextureBudgetPolicyTest {

    @Test
    void eightKBackgroundLoadsAsFourKOnFourKLimitWithoutError() {
        TextureBudgetPolicy policy = new TextureBudgetPolicy(4096);

        TextureBudgetPolicy.Decision decision = policy.plan("bg/8k.png", 8192, 4608);

        assertEquals(4096, decision.targetWidth());
        assertEquals(2304, decision.targetHeight());
        assertEquals(1, decision.mipSkip());
        assertTrue(decision.downscaled());
    }

    @Test
    void assetWithinLimitIsUnchangedAndNotLogged() {
        TextureBudgetPolicy policy = new TextureBudgetPolicy(4096);

        TextureBudgetPolicy.Decision decision = policy.plan("ui/small.png", 1920, 1080);

        assertEquals(1920, decision.targetWidth());
        assertEquals(1080, decision.targetHeight());
        assertFalse(decision.downscaled());
        assertTrue(policy.downscaledAssets().isEmpty());
    }

    @Test
    void downscaledAssetsAreLoggedWithId() {
        TextureBudgetPolicy policy = new TextureBudgetPolicy(4096);

        policy.plan("bg/8k.png", 8192, 4608);
        policy.plan("ui/small.png", 512, 512);

        assertEquals(1, policy.downscaledAssets().size());
        assertEquals("bg/8k.png", policy.downscaledAssets().get(0).assetId());
    }

    @Test
    void invalidArgumentsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new TextureBudgetPolicy(0));
        assertThrows(IllegalArgumentException.class, () -> new TextureBudgetPolicy(4096).plan("x", 0, 10));
    }
}

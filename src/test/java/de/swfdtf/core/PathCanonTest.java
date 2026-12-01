package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.text.Normalizer;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link PathCanon} ({@code #5433}).
 */
class PathCanonTest {

    @Test
    void canonicalUnifiesSeparatorsSegmentsAndUnicodeNfc() {
        String nfd = Normalizer.normalize("bilder/Café.png", Normalizer.Form.NFD);

        assertEquals("assets/bg/Bg.png", PathCanon.canonical("assets\\bg//./Bg.png"));
        assertEquals("assets/Bg.png", PathCanon.canonical("/assets/tmp/../Bg.png"));
        assertEquals("bilder/Café.png", PathCanon.canonical(nfd));
        assertTrue(Normalizer.isNormalized(PathCanon.canonical(nfd), Normalizer.Form.NFC));
        assertThrows(IllegalArgumentException.class, () -> PathCanon.canonical("../geheim.txt"));
    }

    @Test
    void bgAndBgLowerInSameFolderCollide() {
        List<PathCanon.CaseCollision> collisions = PathCanon.findCaseCollisions(
                List.of("assets/Bg.png", "assets/bg.png", "assets/other.png", "assets\\other.png"));

        assertEquals(1, collisions.size());
        assertEquals("assets", collisions.get(0).directory());
        assertEquals(List.of("assets/Bg.png", "assets/bg.png"), collisions.get(0).paths());
    }

    @Test
    void unicodeFormVariantsCollideButDifferentFoldersDoNot() {
        String nfc = "Café.png";
        String nfd = Normalizer.normalize(nfc, Normalizer.Form.NFD);

        assertEquals(1, PathCanon.findCaseCollisions(List.of(nfc, nfd)).size());
        assertTrue(PathCanon.findCaseCollisions(List.of("a/bg.png", "b/Bg.png")).isEmpty());
    }

    @Test
    void scanOfArchiveSourceFindsCollision() throws Exception {
        InMemoryVfsSource archive = new InMemoryVfsSource("vpak");
        archive.write("images/Bg.png", new byte[] {1});
        archive.write("images/bg.png", new byte[] {2});

        assertEquals(1, PathCanon.scan(archive).size());
    }
}

package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5269}: Vervollständigung innerhalb eines Java-Blocks {@code @->{ … }<<} liefert
 * Java-Methoden der Engine-API; außerhalb des Blocks bleibt die Liste leer.
 */
class EmbeddedJavaDelegateTest {

    /** Stellvertretende Engine-API. */
    public static final class FakeEngineApi {

        /** Spielt einen Ton ab. */
        public void playSound(String name) {
        }

        /** Setzt einen Schalter. */
        public void setFlag(String name, boolean value) {
        }

        private void hidden() {
        }
    }

    @Test
    void completionInsideJavaBlockOffersEngineApiMethods() {
        EmbeddedJavaDelegate delegate = new EmbeddedJavaDelegate();
        delegate.engineApi(FakeEngineApi.class);
        String text = "label start:\n    @->{ pl }<<\n";
        JsonArray items = delegate.items(text, 1, 11);
        assertEquals(1, items.size(), items.toString());
        JsonObject item = items.get(0).getAsJsonObject();
        assertEquals("playSound", item.get("label").getAsString());
        assertEquals("Engine-API FakeEngineApi", item.get("detail").getAsString());
    }

    @Test
    void nothingOutsideJavaBlockOrWithoutApi() {
        EmbeddedJavaDelegate delegate = new EmbeddedJavaDelegate();
        String text = "label start:\n    @->{ pl }<<\n    $ x = 1\n";
        assertEquals(0, delegate.items(text, 1, 11).size(), "ohne konfigurierte API");
        delegate.engineApi(FakeEngineApi.class);
        assertFalse(EmbeddedJavaDelegate.isInside(text, 2, 6), "nach }<< kein Java-Block");
        assertEquals(0, delegate.items(text, 2, 6).size());
        assertTrue(EmbeddedJavaDelegate.isInside(text, 1, 11));
    }

    @Test
    void onlyPublicDeclaredMethodsAreOffered() {
        assertEquals(Set.of("playSound", "setFlag"), EmbeddedJavaDelegate.methodNames(FakeEngineApi.class));
    }
}

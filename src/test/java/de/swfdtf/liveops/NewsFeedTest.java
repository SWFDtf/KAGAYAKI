package de.swfdtf.liveops;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.swfdtf.ui.NewsFeedPanel;
import de.swfdtf.ui.Screen;
import de.swfdtf.ui.TextWidget;
import de.swfdtf.ui.UiNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Signierter Neuigkeiten-Feed ({@code #5851}): Signatur, Cache, Einwilligung und keine Tracking-Pixel. */
class NewsFeedTest {

    private static final String PAYLOAD = "{\"items\":["
            + "{\"id\":\"n1\",\"title\":\"Neues Update\",\"date\":\"2026-12-01\","
            + "\"body\":\"Hallo <img src=\\\"https://tracker.example/pixel.gif\\\"> Welt https://example.com/x\"},"
            + "{\"id\":\"n2\",\"title\":\"Event\",\"date\":\"2026-12-10\",\"body\":\"Text\"}]}";

    @TempDir
    Path tmp;

    private static KeyPair keys() throws GeneralSecurityException {
        return KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
    }

    private static byte[] signed(String payload, String keyId, KeyPair keys) {
        try {
            return RemoteConfig.signDocument(payload, keyId, keys.getPrivate());
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    private static NewsFeed feed(KeyPair keys, Path dir) {
        return new NewsFeed(Map.of("live-1", keys.getPublic()), dir);
    }

    private static ConsentManager granted() {
        ConsentManager consent = new ConsentManager(1);
        consent.grant(ConsentCategory.ANNOUNCEMENTS, 0L);
        return consent;
    }

    private static Screen panelScreen(List<NewsItem> items) {
        Screen screen = new Screen("news");
        screen.setRoot(NewsFeedPanel.panel(items));
        screen.layout(1920, 1080);
        return screen;
    }

    private static long itemCount(Screen screen) {
        return screen.getRoot().getChildren().stream().filter(n -> NewsFeedPanel.ITEM_ID.equals(n.getId())).count();
    }

    private static String withPayload(byte[] envelope, String payload) {
        JsonObject doc = JsonParser.parseString(new String(envelope, StandardCharsets.UTF_8)).getAsJsonObject();
        doc.addProperty("payload", Base64.getEncoder().encodeToString(payload.getBytes(StandardCharsets.UTF_8)));
        return doc.toString();
    }

    @Test
    void validSignedFeedIsShownAndItsTextIsStrippedOfMarkupAndLinks() throws Exception {
        KeyPair keys = keys();
        List<NewsItem> items = feed(keys, tmp).parse(signed(PAYLOAD, "live-1", keys)).orElseThrow();

        assertEquals(2, items.size());
        assertEquals("Neues Update", items.get(0).title());
        assertEquals("Hallo Welt", items.get(0).body());
        Screen screen = panelScreen(items);
        assertEquals(2, itemCount(screen));
        UiNode first = screen.getRoot().getChildren().get(0);
        assertTrue(first.getBounds().width() > 0 && first.getBounds().height() > 0);
        assertTrue(((TextWidget) first).getSourceText().contains("Neues Update"));
    }

    @Test
    void feedWithoutAValidSignatureOrFormatIsNotShown() throws Exception {
        KeyPair trusted = keys();
        KeyPair attacker = keys();
        NewsFeed feed = feed(trusted, tmp);
        byte[] genuine = signed(PAYLOAD, "live-1", trusted);

        assertEquals(Optional.empty(), feed.parse(signed(PAYLOAD, "live-1", attacker)));
        assertEquals(Optional.empty(), feed.parse(signed(PAYLOAD, "unbekannt", trusted)));
        assertEquals(Optional.empty(), feed.parse("{\"keyId\":\"live-1\",\"payload\":\"AAAA\"}"
                .getBytes(StandardCharsets.UTF_8)));
        assertEquals(Optional.empty(), feed.parse("kein json".getBytes(StandardCharsets.UTF_8)));
        assertEquals(Optional.empty(), feed.parse(new byte[NewsFeed.MAX_ENVELOPE_BYTES + 1]));

        String forged = withPayload(genuine, PAYLOAD.replace("Neues Update", "Gefälscht"));
        assertEquals(Optional.empty(), feed.parse(forged.getBytes(StandardCharsets.UTF_8)));
        assertEquals(0, itemCount(panelScreen(feed.parse(forged.getBytes(StandardCharsets.UTF_8))
                .orElse(List.of()))));
    }

    @Test
    void forgedFetchNeverReplacesAGoodCache() throws Exception {
        KeyPair keys = keys();
        ConsentManager consent = granted();
        NewsFeed feed = feed(keys, tmp);
        AtomicInteger requests = new AtomicInteger();

        LiveOpsTransport good = request -> {
            requests.incrementAndGet();
            return signed(PAYLOAD, "live-1", keys);
        };
        assertEquals(2, feed.refresh(new ConsentGatedTransport(consent, good), "/v1/news").size());
        assertEquals(1, requests.get());
        assertEquals(2, feed.loadCached().size());

        LiveOpsTransport forged = request -> signed(PAYLOAD.replace("Event", "Fälschung"), "unbekannt", keys);
        List<NewsItem> afterForgery = feed.refresh(new ConsentGatedTransport(consent, forged), "/v1/news");
        assertEquals("Event", afterForgery.get(1).title());
        assertEquals("Event", feed.loadCached().get(1).title());
    }

    @Test
    void withoutConsentNoRequestIsSentAndNothingIsShownFromNoCache() throws Exception {
        KeyPair keys = keys();
        AtomicInteger requests = new AtomicInteger();
        LiveOpsTransport transport = request -> {
            requests.incrementAndGet();
            return signed(PAYLOAD, "live-1", keys);
        };

        List<NewsItem> items = feed(keys, tmp).refresh(new ConsentGatedTransport(new ConsentManager(1), transport),
                "/v1/news");

        assertEquals(List.of(), items);
        assertEquals(0, requests.get());
    }

    @Test
    void tamperedCacheFileIsNotDisplayed() throws Exception {
        KeyPair keys = keys();
        NewsFeed feed = feed(keys, tmp);
        feed.refresh(new ConsentGatedTransport(granted(), request -> signed(PAYLOAD, "live-1", keys)), "/v1/news");
        assertEquals(2, feed.loadCached().size());

        Path cache = tmp.resolve("news-feed.json");
        String envelope = new String(Files.readAllBytes(cache), StandardCharsets.UTF_8);
        Files.writeString(cache, withPayload(envelope.getBytes(StandardCharsets.UTF_8),
                PAYLOAD.replace("Neues Update", "Manipuliert")));

        assertEquals(List.of(), feed.loadCached());
    }

    @Test
    void theFeedCausesExactlyOneRequestAndNoTrackingPixelOrLinkSurvives() throws Exception {
        KeyPair keys = keys();
        AtomicInteger requests = new AtomicInteger();
        LiveOpsTransport transport = request -> {
            requests.incrementAndGet();
            return signed(PAYLOAD, "live-1", keys);
        };

        List<NewsItem> items = feed(keys, tmp).refresh(new ConsentGatedTransport(granted(), transport), "/v1/news");

        assertEquals(1, requests.get());
        String all = items.get(0).title() + " " + items.get(0).body();
        assertFalse(all.contains("tracker.example") || all.contains("example.com") || all.contains("<"), all);
    }
}

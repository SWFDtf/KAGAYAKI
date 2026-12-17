package de.swfdtf.liveops;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * {@link ModProvider} über die REST-API von mod.io ({@code #5848}): {@code GET me/subscribed} und der Download über
 * {@code modfile.download.binary_url}. Das Zugriffstoken geht nur an die API-Adresse, nie an die Download-Adresse.
 */
public final class ModIoProvider implements ModProvider {

    private static final int PAGE = 100;
    private static final int MAX_PAGES = 20;
    private static final int MAX_JSON_BYTES = 4 << 20;

    private final URI base;
    private final long gameId;
    private final String token;
    private final HttpClient api = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final HttpClient files = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL).build();

    /**
     * Erzeugt den Anbieter.
     *
     * @param base API-Wurzel mit abschließendem {@code /}, z. B. {@code https://api.mod.io/v1/}
     * @param gameId Spiel-ID
     * @param token OAuth-Zugriffstoken des Nutzers oder {@code null}
     */
    public ModIoProvider(URI base, long gameId, String token) {
        this.base = Objects.requireNonNull(base, "base");
        this.gameId = gameId;
        this.token = token;
    }

    @Override
    public List<ModListing> subscribed() throws IOException {
        List<ModListing> listings = new ArrayList<>();
        for (int page = 0; page < MAX_PAGES; page++) {
            HttpRequest.Builder request = HttpRequest.newBuilder(base.resolve("me/subscribed?game_id=" + gameId
                    + "&_limit=" + PAGE + "&_offset=" + page * PAGE)).timeout(Duration.ofSeconds(30));
            if (token != null) {
                request.header("Authorization", "Bearer " + token);
            }
            byte[] body = send(api, request.build(), MAX_JSON_BYTES);
            int count = 0;
            try {
                JsonObject root = JsonParser.parseString(new String(body, StandardCharsets.UTF_8)).getAsJsonObject();
                for (JsonElement element : root.getAsJsonArray("data")) {
                    count++;
                    JsonObject mod = element.getAsJsonObject();
                    JsonObject file = mod.getAsJsonObject("modfile");
                    listings.add(new ModListing(mod.get("name_id").getAsString(),
                            ModManifest.Version.parse(file.get("version").getAsString()),
                            file.getAsJsonObject("filehash").get("md5").getAsString(),
                            file.getAsJsonObject("download").get("binary_url").getAsString()));
                }
            } catch (RuntimeException e) {
                throw new IOException("unerwartete Antwort von mod.io", e);
            }
            if (count < PAGE) {
                break;
            }
        }
        return listings;
    }

    @Override
    public byte[] download(ModListing listing) throws IOException {
        URI url = URI.create(listing.location());
        boolean sameOrigin = Objects.equals(url.getScheme(), base.getScheme())
                && Objects.equals(url.getAuthority(), base.getAuthority());
        if (!sameOrigin && !"https".equals(url.getScheme())) {
            throw new IOException("Download-Adresse abgelehnt: " + url);
        }
        return send(files, HttpRequest.newBuilder(url).timeout(Duration.ofMinutes(5)).build(),
                ModInstaller.MAX_PACKAGE_BYTES);
    }

    private static byte[] send(HttpClient client, HttpRequest request, int limit) throws IOException {
        try {
            HttpResponse<InputStream> response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());
            try (InputStream in = response.body()) {
                if (response.statusCode() != 200) {
                    throw new IOException("mod.io antwortete mit HTTP " + response.statusCode());
                }
                byte[] body = in.readNBytes(limit + 1);
                if (body.length > limit) {
                    throw new IOException("Antwort zu groß");
                }
                return body;
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Anfrage unterbrochen", e);
        }
    }
}

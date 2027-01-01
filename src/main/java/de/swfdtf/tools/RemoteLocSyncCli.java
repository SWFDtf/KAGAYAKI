package de.swfdtf.tools;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.tools.PoPotBridge.PoEntry;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

/**
 * Gleicht ein Projekt mit einer Weblate-Komponente ab ({@code #2680}): Quelltexte hochladen, wenn sie sich
 * geändert haben, und nur geprüfte ({@code approved}) Übersetzungen nach {@code tl/<lang>/weblate.vjava} holen.
 *
 * <p>Aufruf: {@code RemoteLocSyncCli push|pull <projekt> <komponenten-url> <sprachkürzel> [<sprache>] [--dry-run]},
 * die Komponenten-URL in der Form {@code https://server/api/translations/projekt/komponente}. Das Token steht
 * in der Umgebungsvariable {@code WEBLATE_TOKEN} und wird nirgends gespeichert.</p>
 */
public final class RemoteLocSyncCli {

    /** Zuletzt hochgeladener Stand im Projektordner. */
    static final String STATE_FILE = ".weblate-source.po";
    private static final int APPROVED = 30;

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(20)).build();
    private final String component;
    private final String token;

    /**
     * Verbindet mit einer Komponente.
     *
     * @param component Komponenten-URL
     * @param token     API-Token
     */
    public RemoteLocSyncCli(String component, String token) {
        this.component = component.replaceAll("/+$", "");
        this.token = token;
    }

    /**
     * Lädt die Quelltexte hoch, falls sie vom letzten Stand abweichen.
     *
     * @param project    Projektordner
     * @param sourceCode Sprachkürzel der Ausgangssprache auf dem Server
     * @param dryRun     nur den Unterschied melden
     * @return Unterschied als {@code +}/{@code -}-Zeilen, leer wenn nichts zu tun ist
     * @throws IOException          bei Lese-, Netz- oder Serverfehlern
     * @throws InterruptedException bei Abbruch
     */
    public List<String> push(Path project, String sourceCode, boolean dryRun)
            throws IOException, InterruptedException {
        List<PoEntry> entries = PoProjectExchange.export(ProjectScanner.scan(project), "", sourceCode).stream()
                .map(e -> new PoEntry(e.msgctxt(), e.msgid(), e.msgidPlural(),
                        e.msgidPlural() == null ? List.of(e.msgid()) : IntStream.range(0, e.msgstr().size())
                                .mapToObj(i -> i == 0 ? e.msgid() : e.msgidPlural()).toList(),
                        e.translatorComment()))
                .toList();
        String po = PoPotBridge.write(entries, sourceCode);
        Path state = project.resolve(STATE_FILE);
        String before = Files.isRegularFile(state) ? Files.readString(state) : "";
        List<String> diff = diff(before.isEmpty() ? List.of() : PoPotBridge.parse(before), entries);
        if (!diff.isEmpty() && !dryRun) {
            upload(sourceCode, po);
            Files.writeString(state, po, StandardCharsets.UTF_8);
        }
        return diff;
    }

    /**
     * Holt die geprüften Übersetzungen.
     *
     * @param project  Projektordner
     * @param code     Sprachkürzel auf dem Server
     * @param language Sprachordner im Projekt
     * @param dryRun   nur den Unterschied melden
     * @return Zeilen der Datei, die neu sind oder wegfallen
     * @throws IOException          bei Lese-, Netz- oder Serverfehlern
     * @throws InterruptedException bei Abbruch
     */
    public List<String> pull(Path project, String code, String language, boolean dryRun)
            throws IOException, InterruptedException {
        Map<String, JsonObject> approved = new LinkedHashMap<>();
        String url = component + "/" + code + "/units/?q=state:approved";
        while (url != null) {
            JsonObject page = JsonParser.parseString(send(request(url).GET())).getAsJsonObject();
            for (JsonElement element : page.getAsJsonArray("results")) {
                JsonObject unit = element.getAsJsonObject();
                if (unit.get("state").getAsInt() == APPROVED) {
                    approved.put(unit.get("context").getAsString(), unit);
                }
            }
            JsonElement next = page.get("next");
            url = next == null || next.isJsonNull() ? null : nextPage(component, url, next.getAsString());
        }
        List<PoEntry> entries = new ArrayList<>();
        for (PoEntry local : PoProjectExchange.export(ProjectScanner.scan(project), "", code)) {
            JsonObject unit = approved.get(local.msgctxt());
            if (unit != null && unit.getAsJsonArray("source").get(0).getAsString().equals(local.msgid())) {
                List<String> target = unit.getAsJsonArray("target").asList().stream()
                        .map(JsonElement::getAsString).toList();
                entries.add(new PoEntry(local.msgctxt(), local.msgid(), local.msgidPlural(), target,
                        local.translatorComment()));
            }
        }
        String text = PoProjectExchange.toVJava(entries, language, code);
        Path file = project.resolve("tl").resolve(language).resolve("weblate.vjava");
        List<String> before = Files.isRegularFile(file) ? Files.readAllLines(file) : List.of();
        List<String> after = text.lines().toList();
        List<String> diff = new ArrayList<>();
        before.stream().filter(line -> !after.contains(line)).forEach(line -> diff.add("- " + line.strip()));
        after.stream().filter(line -> !before.contains(line)).forEach(line -> diff.add("+ " + line.strip()));
        if (!diff.isEmpty() && !dryRun) {
            Files.createDirectories(file.getParent());
            Files.writeString(file, text, StandardCharsets.UTF_8);
        }
        return diff;
    }

    /** Das Token geht nur an den eingestellten Server und nie über ein schwächeres Schema. */
    static String nextPage(String component, String current, String next) throws IOException {
        URI target = URI.create(current).resolve(next);
        URI home = URI.create(component);
        if (!home.getScheme().equalsIgnoreCase(target.getScheme())
                || !home.getAuthority().equalsIgnoreCase(target.getAuthority())) {
            throw new IOException("Folgeseite liegt auf einem anderen Server: " + next);
        }
        return target.toString();
    }

    private static List<String> diff(List<PoEntry> before, List<PoEntry> after) {
        List<String> old = before.stream().filter(e -> !e.msgid().isEmpty())
                .map(RemoteLocSyncCli::line).toList();
        List<String> now = after.stream().map(RemoteLocSyncCli::line).toList();
        List<String> diff = new ArrayList<>();
        old.stream().filter(line -> !now.contains(line)).forEach(line -> diff.add("- " + line));
        now.stream().filter(line -> !old.contains(line)).forEach(line -> diff.add("+ " + line));
        return diff;
    }

    private static String line(PoEntry e) {
        return e.msgctxt() + " " + e.msgid() + (e.msgidPlural() == null ? "" : " | " + e.msgidPlural());
    }

    private void upload(String code, String po) throws IOException, InterruptedException {
        String boundary = "kagayaki-" + Long.toHexString(System.nanoTime());
        String body = "--" + boundary + "\r\nContent-Disposition: form-data; name=\"method\"\r\n\r\nreplace\r\n"
                + "--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"source.po\"\r\n"
                + "Content-Type: text/x-gettext-translation\r\n\r\n" + po + "\r\n--" + boundary + "--\r\n";
        send(request(component + "/" + code + "/file/")
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8)));
    }

    private HttpRequest.Builder request(String url) {
        return HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(60))
                .header("Authorization", "Token " + token);
    }

    private String send(HttpRequest.Builder builder) throws IOException, InterruptedException {
        HttpResponse<String> response =
                http.send(builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() / 100 != 2) {
            throw new IOException("Weblate antwortet " + response.statusCode() + " für " + response.uri());
        }
        return response.body();
    }

    /**
     * Kommandozeile.
     *
     * @param args siehe Klassenbeschreibung
     * @throws IOException          bei Lese-, Netz- oder Serverfehlern
     * @throws InterruptedException bei Abbruch
     */
    public static void main(String[] args) throws IOException, InterruptedException {
        List<String> values = new ArrayList<>(List.of(args));
        boolean dryRun = values.remove("--dry-run");
        String token = System.getenv("WEBLATE_TOKEN");
        boolean push = values.size() == 4 && values.get(0).equals("push");
        boolean pull = values.size() == 5 && values.get(0).equals("pull");
        if (token == null || !push && !pull) {
            System.err.println("Aufruf: RemoteLocSyncCli push|pull <projekt> <komponenten-url> <kürzel> [<sprache>]"
                    + " [--dry-run], Token in WEBLATE_TOKEN");
            System.exit(2);
        }
        RemoteLocSyncCli cli = new RemoteLocSyncCli(values.get(2), token);
        Path project = Path.of(values.get(1));
        (push ? cli.push(project, values.get(3), dryRun) : cli.pull(project, values.get(3), values.get(4), dryRun))
                .forEach(System.out::println);
    }
}

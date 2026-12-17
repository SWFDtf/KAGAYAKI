package de.swfdtf.ai;

import de.swfdtf.assets.AssetMeta;
import de.swfdtf.assets.ImportSettings;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Erzeugt lokale Platzhalter-Sprachausgabe und Storyboardbilder ({@code #6046}, {@code #6047}) und kennzeichnet sie
 * im Sidecar ({@code .vmeta}) als Platzhalter.
 *
 * <p>Nur lokale Anbieter werden verwendet; entfernte Anbieter werden übergangen. Das Sidecar speichert die Art
 * ({@link #KIND_SETTING}) und den SHA-256 der Datei zum Erzeugungszeitpunkt ({@link #HASH_SETTING}). Ändert sich die
 * Datei danach, gilt sie als ersetzt; siehe {@link PlaceholderAudit}.
 */
public final class PlaceholderMedia {

    /** Sidecar-Schlüssel für die Platzhalterart ({@link PlaceholderKind#name()}). */
    public static final String KIND_SETTING = "ai.placeholder.kind";
    /** Sidecar-Schlüssel für den SHA-256 der Datei zum Erzeugungszeitpunkt (hexadezimal). */
    public static final String HASH_SETTING = "ai.placeholder.sha256";

    private final AiProviderRegistry registry;

    /**
     * Erstellt den Erzeuger.
     *
     * @param registry Anbieterregistrierung mit mindestens einem lokalen Anbieter je Fähigkeit
     */
    public PlaceholderMedia(AiProviderRegistry registry) {
        this.registry = Objects.requireNonNull(registry, "registry");
    }

    /**
     * Erzeugt eine Platzhalter-Sprachausgabe als WAV-Datei.
     *
     * @param target Zieldatei; das übergeordnete Verzeichnis muss existieren
     * @param text zu sprechender Text
     * @param voice Stimmenkennung, vom Anbieter ausgewertet
     * @param timestamp Erzeugungszeitpunkt
     * @return die geschriebene Zieldatei
     * @throws IOException bei E/A-Fehlern oder Anbieterfehlern
     * @throws AiAccessDeniedException wenn kein lokaler Sprachsynthese-Anbieter freigegeben ist
     */
    public Path generateVoice(Path target, String text, String voice, Instant timestamp) throws IOException {
        Objects.requireNonNull(voice, "voice");
        AiRequest request = new AiRequest(AiCapability.SPEECH_SYNTHESIS, text, Map.of("voice", voice));
        return generate(target, request, PlaceholderKind.VOICE, timestamp);
    }

    /**
     * Erzeugt ein grobes Storyboardbild als PPM-Datei.
     *
     * @param target Zieldatei; das übergeordnete Verzeichnis muss existieren
     * @param sceneSketch Beschreibung der Szene, aus der das Bild entsteht
     * @param timestamp Erzeugungszeitpunkt
     * @return die geschriebene Zieldatei
     * @throws IOException bei E/A-Fehlern oder Anbieterfehlern
     * @throws AiAccessDeniedException wenn kein lokaler Bildanbieter freigegeben ist
     */
    public Path generateStoryboardImage(Path target, String sceneSketch, Instant timestamp) throws IOException {
        return generate(target, AiRequest.of(AiCapability.IMAGE_GENERATION, sceneSketch),
                PlaceholderKind.STORYBOARD_IMAGE, timestamp);
    }

    private Path generate(Path target, AiRequest request, PlaceholderKind kind, Instant timestamp)
            throws IOException {
        AiProvider local = registry.providersFor(request.capability()).stream()
                .filter(provider -> !provider.remote())
                .findFirst()
                .orElseThrow(() -> new AiAccessDeniedException(
                        "Kein lokaler KI-Anbieter für " + request.capability()));
        AiResponse response = registry.generate(local.id(), request);
        String importer = "ai.placeholder." + kind.name().toLowerCase(Locale.ROOT);
        AiProvenance.writeAsset(target, response, timestamp, importer);
        Path sidecar = AssetMeta.sidecarOf(target);
        AssetMeta meta = AssetMeta.read(sidecar);
        ImportSettings settings = meta.settings()
                .with(KIND_SETTING, kind.name())
                .with(HASH_SETTING, PlaceholderAudit.sha256Hex(response.data()));
        new AssetMeta(meta.guid(), meta.importerId(), settings).write(sidecar);
        return target;
    }
}

package de.swfdtf.ai;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Lokaler, deterministischer Referenz-Anbieter ohne Netzwerkzugriff ({@code #6022}).
 *
 * <p>Text: reproduzierbare Antwort aus der Eingabe; Bild: 8×8-PPM ({@code image/x-portable-pixmap}), dessen Farben
 * aus dem SHA-256 des Prompts stammen; Sprachsynthese: 16-Bit-Mono-WAV mit einem Sinuston; Spracherkennung:
 * normalisiertes Transkript der Eingabe. Dient als headless Stand-in für lokale Modelle (z. B. llama.cpp).</p>
 */
public final class LocalMockAiProvider implements AiProvider {

    /** Modellname der Antworten. */
    public static final String MODEL = "kagayaki-local-mock";

    /** Modellversion der Antworten. */
    public static final String MODEL_VERSION = "1.0.0";

    private static final int SAMPLE_RATE = 8_000;

    private final String id;
    private final Set<AiCapability> capabilities;
    private final AtomicLong requests = new AtomicLong();

    /**
     * Erzeugt einen Anbieter mit allen Fähigkeiten.
     *
     * @param id Anbieter-ID
     */
    public LocalMockAiProvider(String id) {
        this(id, EnumSet.allOf(AiCapability.class));
    }

    /**
     * Erzeugt einen Anbieter mit ausgewählten Fähigkeiten.
     *
     * @param id Anbieter-ID
     * @param capabilities angebotene Fähigkeiten
     */
    public LocalMockAiProvider(String id, Set<AiCapability> capabilities) {
        this.id = Objects.requireNonNull(id, "id");
        this.capabilities = Set.copyOf(capabilities);
    }

    @Override
    public String id() {
        return id;
    }

    @Override
    public boolean remote() {
        return false;
    }

    @Override
    public Set<AiCapability> capabilities() {
        return capabilities;
    }

    /**
     * Anzahl bisher bearbeiteter Anfragen.
     *
     * @return Zähler
     */
    public long requestCount() {
        return requests.get();
    }

    @Override
    public AiResponse generate(AiRequest request) {
        if (!supports(request.capability())) {
            throw new IllegalArgumentException(id + " bietet " + request.capability() + " nicht an");
        }
        requests.incrementAndGet();
        return switch (request.capability()) {
            case TEXT_GENERATION -> response(request, "text/plain; charset=utf-8",
                    ("Antwort[" + MODEL + "]: " + request.input()).getBytes(StandardCharsets.UTF_8));
            case IMAGE_GENERATION -> response(request, "image/x-portable-pixmap", image(request.input()));
            case SPEECH_SYNTHESIS -> response(request, "audio/wav", speech(request.input()));
            case SPEECH_RECOGNITION -> response(request, "text/plain; charset=utf-8",
                    request.input().strip().toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8));
        };
    }

    private AiResponse response(AiRequest request, String contentType, byte[] data) {
        return new AiResponse(id, MODEL, MODEL_VERSION, request.capability(), contentType, data);
    }

    private static byte[] image(String prompt) {
        byte[] hash = sha256(prompt.getBytes(StandardCharsets.UTF_8));
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.writeBytes("P6\n8 8\n255\n".getBytes(StandardCharsets.US_ASCII));
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                int base = (y * 8 + x) % 10 * 3;
                out.write(hash[base] ^ (x * 32));
                out.write(hash[base + 1] ^ (y * 32));
                out.write(hash[base + 2]);
            }
        }
        return out.toByteArray();
    }

    private static byte[] speech(String text) {
        int samples = SAMPLE_RATE / 10;
        double freq = 220.0 + (text.length() % 32) * 10.0;
        ByteBuffer buf = ByteBuffer.allocate(44 + samples * 2).order(ByteOrder.LITTLE_ENDIAN);
        buf.put("RIFF".getBytes(StandardCharsets.US_ASCII)).putInt(36 + samples * 2);
        buf.put("WAVEfmt ".getBytes(StandardCharsets.US_ASCII)).putInt(16).putShort((short) 1).putShort((short) 1);
        buf.putInt(SAMPLE_RATE).putInt(SAMPLE_RATE * 2).putShort((short) 2).putShort((short) 16);
        buf.put("data".getBytes(StandardCharsets.US_ASCII)).putInt(samples * 2);
        for (int i = 0; i < samples; i++) {
            buf.putShort((short) Math.round(Math.sin(2.0 * Math.PI * freq * i / SAMPLE_RATE) * 8_000.0));
        }
        return buf.array();
    }

    private static byte[] sha256(byte[] data) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(data);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}

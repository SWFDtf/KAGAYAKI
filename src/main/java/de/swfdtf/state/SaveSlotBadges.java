package de.swfdtf.state;

import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.TreeSet;

/**
 * Player badges such as stickers, route icons or a favourite star, stored in the authenticated metadata of a
 * {@link SealedSaveEnvelope}, so that they travel with the file ({@code #2391}).
 */
public final class SaveSlotBadges {

    private SaveSlotBadges() {
    }

    /**
     * Encodes badges.
     *
     * @param badges badge ids without line breaks
     * @return metadata bytes
     */
    public static byte[] encode(Set<String> badges) {
        if (badges.stream().anyMatch(badge -> badge.isEmpty() || badge.contains("\n"))) {
            throw new IllegalArgumentException("invalid badge id");
        }
        return String.join("\n", new TreeSet<>(badges)).getBytes(StandardCharsets.UTF_8);
    }

    /**
     * Reads the badges of a sealed file without the key. Only {@link SealedSaveEnvelope#open} proves them
     * unchanged.
     *
     * @param file sealed save
     * @return badge ids
     * @throws SealedSaveEnvelope.OpenException if the file is damaged
     */
    public static Set<String> peek(byte[] file) throws SealedSaveEnvelope.OpenException {
        String text = new String(SealedSaveEnvelope.peekMetadata(file), StandardCharsets.UTF_8);
        return text.isEmpty() ? Set.of() : Set.of(text.split("\n"));
    }
}

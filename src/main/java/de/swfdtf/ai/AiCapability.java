package de.swfdtf.ai;

/**
 * Fähigkeiten, die ein {@link AiProvider} anbieten kann ({@code #6022}).
 */
public enum AiCapability {
    /** Text-/Sprachmodell (Dialogentwürfe, Übersetzungen …). */
    TEXT_GENERATION,
    /** Bildmodell (Hintergründe, Sprite-Entwürfe …). */
    IMAGE_GENERATION,
    /** Sprachsynthese (Text → Audio). */
    SPEECH_SYNTHESIS,
    /** Spracherkennung (Audio → Text). */
    SPEECH_RECOGNITION
}

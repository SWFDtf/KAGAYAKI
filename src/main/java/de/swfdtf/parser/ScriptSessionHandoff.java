package de.swfdtf.parser;

import java.io.IOException;
import java.nio.file.Files;
import java.util.Objects;

/**
 * Spielzustand einer laufenden {@link ScriptSession} für die Geräteübergabe ({@code #5603}): nutzt das normale
 * {@code .ksav}-Format mit Position, Variablen, Verlauf, Bühne und Voice-Lesezeichen.
 *
 * <p>Nur auf Daten eines per {@code SessionHandoff} authentifizierten Geräts anwenden.</p>
 */
public final class ScriptSessionHandoff {

    private static final String SLOT = "handoff";

    private ScriptSessionHandoff() {
    }

    /**
     * Liest den aktuellen Zustand aus.
     *
     * @param session Quellsitzung
     * @return Inhalt des Spielstands
     * @throws IOException wenn das Speichern scheitert
     */
    public static byte[] capture(ScriptSession session) throws IOException {
        Objects.requireNonNull(session, "session");
        session.saveToSlot(SLOT, "Geräteübergabe", 0, 0, null);
        return Files.readAllBytes(session.getSaveManager().getSavesDir().resolve(SLOT + ".ksav"));
    }

    /**
     * Stellt den Zustand in der Zielsitzung desselben Projekts her.
     *
     * @param session Zielsitzung
     * @param state   Ergebnis von {@link #capture(ScriptSession)}
     * @throws IOException wenn der Spielstand nicht gelesen werden kann
     */
    public static void apply(ScriptSession session, byte[] state) throws IOException {
        Objects.requireNonNull(session, "session");
        Objects.requireNonNull(state, "state");
        Files.createDirectories(session.getSaveManager().getSavesDir());
        Files.write(session.getSaveManager().getSavesDir().resolve(SLOT + ".ksav"), state);
        session.loadFromSlot(SLOT);
    }
}

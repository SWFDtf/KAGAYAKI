package de.swfdtf.tools;

import de.swfdtf.parser.ScriptRuntime;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.TreeMap;
import java.util.function.Supplier;

/**
 * Aufzeichnung von RNG-Seed, Frame-Deltas, Eingaben und Choices als {@code .kagrec} mit deterministischem Replay
 * und Scrubbing ({@code #1266}).
 *
 * <p>Aufzeichnen und Abspielen wenden jedes Ereignis über dieselbe Funktion auf die Laufzeit an.</p>
 */
public final class KagRecording {

    private static final int MAGIC = 0x4B414752;

    /** Ereignisart. */
    public enum Kind {
        /** Frame; {@code a} = Delta in Nanosekunden. */
        FRAME,
        /** Taste; {@code a} = GLFW-Keycode, {@code b} = Aktion. */
        KEY,
        /** Maus; {@code a} = x, {@code b} = y, {@code c} = Aktion (1 = Klick). */
        MOUSE,
        /** Menüwahl; {@code a} = Optionsindex. */
        CHOICE
    }

    /**
     * Ein Ereignis.
     *
     * @param kind Art
     * @param a    erster Wert
     * @param b    zweiter Wert
     * @param c    dritter Wert
     */
    public record Event(Kind kind, long a, int b, int c) {
    }

    /**
     * Stand der Laufzeit nach einem Replay.
     *
     * @param hash SHA-256 über Variablen, Position und Status
     */
    public record StateSnapshot(String hash) {
        /**
         * Erfasst den aktuellen Stand.
         *
         * @param runtime Laufzeit
         * @return Snapshot
         */
        public static StateSnapshot of(ScriptRuntime runtime) {
            String text = new TreeMap<>(runtime.getStateStore().snapshotMap()) + "|" + runtime.getCurrentLabel()
                    + "|" + runtime.getStatementIndex() + "|" + runtime.getCallStackLabels() + "|"
                    + runtime.getStatus();
            try {
                return new StateSnapshot(HexFormat.of().formatHex(
                        MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8))));
            } catch (NoSuchAlgorithmException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    private final long seed;
    private final String entryLabel;
    private final List<Event> events = new ArrayList<>();

    /**
     * Leere Aufzeichnung.
     *
     * @param seed       RNG-Seed der Laufzeit
     * @param entryLabel Startlabel
     */
    public KagRecording(long seed, String entryLabel) {
        this.seed = seed;
        this.entryLabel = entryLabel;
    }

    /**
     * Startet eine frische Laufzeit mit Seed und Startlabel.
     *
     * @param runtime unbenutzte Laufzeit
     */
    public void start(ScriptRuntime runtime) {
        runtime.setRandomSeed(seed);
        runtime.start(entryLabel);
    }

    /**
     * Zeichnet ein Ereignis auf und wendet es an.
     *
     * @param runtime laufende Laufzeit
     * @param event   Ereignis
     */
    public void record(ScriptRuntime runtime, Event event) {
        apply(runtime, event);
        events.add(event);
    }

    private static void apply(ScriptRuntime runtime, Event e) {
        switch (e.kind()) {
            case FRAME -> runtime.update(e.a() / 1e9);
            // Leertaste, Enter und Linksklick schalten den Dialog weiter.
            case KEY -> advanceIfDialogue(runtime, e.b() == 1 && (e.a() == 32 || e.a() == 257));
            case MOUSE -> advanceIfDialogue(runtime, e.c() == 1);
            case CHOICE -> runtime.choose((int) e.a());
        }
    }

    private static void advanceIfDialogue(ScriptRuntime runtime, boolean pressed) {
        if (pressed && runtime.getStatus() == ScriptRuntime.Status.WAITING_DIALOGUE) {
            runtime.advance();
        }
    }

    /**
     * Ereignisse in Aufnahmereihenfolge.
     *
     * @return Kopie
     */
    public List<Event> events() {
        return List.copyOf(events);
    }

    /**
     * Spielt bis vor das Ereignis {@code upTo} ab (Scrubbing: beliebige Position, jeweils ab Start).
     *
     * @param factory liefert eine frische Laufzeit
     * @param upTo    Anzahl anzuwendender Ereignisse
     * @return Laufzeit an dieser Position
     */
    public ScriptRuntime replay(Supplier<ScriptRuntime> factory, int upTo) {
        ScriptRuntime runtime = factory.get();
        start(runtime);
        events.subList(0, upTo).forEach(e -> apply(runtime, e));
        return runtime;
    }

    /**
     * Spielt die ganze Aufzeichnung ab.
     *
     * @param factory liefert eine frische Laufzeit
     * @return Endstand
     */
    public StateSnapshot replayToEnd(Supplier<ScriptRuntime> factory) {
        return StateSnapshot.of(replay(factory, events.size()));
    }

    /**
     * Schreibt die {@code .kagrec}-Datei.
     *
     * @param file Ziel
     */
    public void save(Path file) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeInt(MAGIC);
            out.writeLong(seed);
            out.writeUTF(entryLabel);
            out.writeInt(events.size());
            for (Event e : events) {
                out.writeByte(e.kind().ordinal());
                out.writeLong(e.a());
                out.writeInt(e.b());
                out.writeInt(e.c());
            }
            out.flush();
            Files.write(file, bytes.toByteArray());
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    /**
     * Liest eine {@code .kagrec}-Datei.
     *
     * @param file Quelle
     * @return Aufzeichnung
     * @throws IllegalArgumentException bei fremdem oder beschädigtem Inhalt
     */
    public static KagRecording load(Path file) {
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(Files.readAllBytes(file)))) {
            if (in.readInt() != MAGIC) {
                throw new IllegalArgumentException("Keine .kagrec-Datei: " + file);
            }
            KagRecording recording = new KagRecording(in.readLong(), in.readUTF());
            for (int n = in.readInt(); n > 0; n--) {
                recording.events.add(new Event(Kind.values()[in.readByte()], in.readLong(), in.readInt(),
                        in.readInt()));
            }
            return recording;
        } catch (IOException | IndexOutOfBoundsException ex) {
            throw new IllegalArgumentException("Beschädigte .kagrec-Datei: " + file, ex);
        }
    }
}

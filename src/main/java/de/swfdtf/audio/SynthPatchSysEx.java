package de.swfdtf.audio;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.sound.midi.InvalidMidiDataException;
import javax.sound.midi.SysexMessage;

/**
 * Archives {@link PolyBlepSynth.Patch} parameters as MIDI system-exclusive messages and {@code .syx} banks
 * ({@code #2179}). Layout: {@code F0 7D 'K' 'G' version}, the 7-bit packed parameters, a checksum, {@code F7}.
 * The manufacturer id {@code 7D} is the one reserved for non-commercial use.
 */
public final class SynthPatchSysEx {

    private static final byte[] HEADER = {(byte) 0xF0, 0x7D, 'K', 'G', 1};

    private SynthPatchSysEx() {
    }

    /**
     * Encodes one patch.
     *
     * @param name  patch name
     * @param patch parameters
     * @return complete message including {@code F0} and {@code F7}
     */
    public static byte[] encode(String name, PolyBlepSynth.Patch patch) {
        ByteArrayOutputStream raw = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(raw)) {
            byte[] text = name.getBytes(StandardCharsets.UTF_8);
            out.writeShort(text.length);
            out.write(text);
            out.writeByte(patch.waveform().ordinal());
            out.writeDouble(patch.pulseWidth());
            out.writeByte(patch.filter1().ordinal());
            out.writeDouble(patch.cutoff1Hz());
            out.writeByte(patch.filter2().ordinal());
            out.writeDouble(patch.cutoff2Hz());
            out.writeDouble(patch.resonance());
            writeEnvelope(out, patch.ampEnv());
            writeEnvelope(out, patch.filterEnv());
            out.writeDouble(patch.filterEnvOctaves());
            writeEnvelope(out, patch.pitchEnv());
            out.writeDouble(patch.pitchEnvSemitones());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        ByteArrayOutputStream message = new ByteArrayOutputStream();
        message.writeBytes(HEADER);
        byte[] data = raw.toByteArray();
        int sum = 0;
        for (int i = 0; i < data.length; i += 7) {
            int count = Math.min(7, data.length - i);
            int high = 0;
            for (int j = 0; j < count; j++) {
                high |= ((data[i + j] >> 7) & 1) << j;
            }
            message.write(high);
            sum += high;
            for (int j = 0; j < count; j++) {
                message.write(data[i + j] & 0x7F);
                sum += data[i + j] & 0x7F;
            }
        }
        message.write(-sum & 0x7F);
        message.write(0xF7);
        return message.toByteArray();
    }

    /**
     * A decoded patch.
     *
     * @param name  patch name
     * @param patch parameters
     */
    public record Named(String name, PolyBlepSynth.Patch patch) {
    }

    /**
     * Decodes one message.
     *
     * @param message complete message
     * @return name and parameters
     * @throws IllegalArgumentException if it is foreign or damaged
     */
    public static Named decode(byte[] message) {
        if (message.length < HEADER.length + 2 || message[message.length - 1] != (byte) 0xF7) {
            throw new IllegalArgumentException("not a patch message");
        }
        for (int i = 0; i < HEADER.length; i++) {
            if (message[i] != HEADER[i]) {
                throw new IllegalArgumentException("not a patch message");
            }
        }
        int sum = 0;
        for (int i = HEADER.length; i < message.length - 1; i++) {
            sum += message[i] & 0x7F;
        }
        if ((sum & 0x7F) != 0) {
            throw new IllegalArgumentException("checksum mismatch");
        }
        ByteArrayOutputStream raw = new ByteArrayOutputStream();
        int end = message.length - 2;
        for (int i = HEADER.length; i < end; i += 8) {
            int high = message[i];
            for (int j = 0; j < 7 && i + 1 + j < end; j++) {
                raw.write(message[i + 1 + j] | (((high >> j) & 1) << 7));
            }
        }
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(raw.toByteArray()))) {
            byte[] text = new byte[in.readUnsignedShort()];
            in.readFully(text);
            PolyBlepSynth.Patch patch = new PolyBlepSynth.Patch(
                    PolyBlepSynth.Waveform.values()[in.readByte()], in.readDouble(),
                    PolyBlepSynth.FilterMode.values()[in.readByte()], in.readDouble(),
                    PolyBlepSynth.FilterMode.values()[in.readByte()], in.readDouble(), in.readDouble(),
                    readEnvelope(in), readEnvelope(in), in.readDouble(), readEnvelope(in), in.readDouble());
            return new Named(new String(text, StandardCharsets.UTF_8), patch);
        } catch (IOException e) {
            throw new IllegalArgumentException("truncated patch message", e);
        }
    }

    private static void writeEnvelope(DataOutputStream out, PolyBlepSynth.Dadsr env) throws IOException {
        out.writeDouble(env.delay());
        out.writeDouble(env.attack());
        out.writeDouble(env.decay());
        out.writeDouble(env.sustain());
        out.writeDouble(env.release());
    }

    private static PolyBlepSynth.Dadsr readEnvelope(DataInputStream in) throws IOException {
        return new PolyBlepSynth.Dadsr(in.readDouble(), in.readDouble(), in.readDouble(), in.readDouble(),
                in.readDouble());
    }

    /**
     * Wraps a message for sending to a MIDI device.
     *
     * @param message complete message
     * @return {@code javax.sound.midi} message
     */
    public static SysexMessage toMidi(byte[] message) {
        try {
            return new SysexMessage(message, message.length);
        } catch (InvalidMidiDataException e) {
            throw new IllegalArgumentException(e);
        }
    }

    /**
     * Writes several patches into one {@code .syx} file.
     *
     * @param file  target
     * @param bank  patches in order
     * @throws IOException on write errors
     */
    public static void writeBank(Path file, List<Named> bank) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (Named entry : bank) {
            out.writeBytes(encode(entry.name(), entry.patch()));
        }
        Files.write(file, out.toByteArray());
    }

    /**
     * Reads a {@code .syx} bank.
     *
     * @param file source
     * @return patches in file order
     * @throws IOException on read errors
     */
    public static List<Named> readBank(Path file) throws IOException {
        byte[] data = Files.readAllBytes(file);
        List<Named> bank = new ArrayList<>();
        int start = 0;
        for (int i = 0; i < data.length; i++) {
            if (data[i] == (byte) 0xF7) {
                bank.add(decode(java.util.Arrays.copyOfRange(data, start, i + 1)));
                start = i + 1;
            }
        }
        return bank;
    }
}

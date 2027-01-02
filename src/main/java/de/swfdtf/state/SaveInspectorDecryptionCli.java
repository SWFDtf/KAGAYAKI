package de.swfdtf.state;

import com.google.gson.JsonObject;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Base64;

/**
 * Decrypts a {@link SealedSaveEnvelope} for bug analysis ({@code #2287}).
 *
 * <p>Usage: {@code decrypt --key-file <file> [--format json] <save>}. The key file holds a
 * {@link RecoveryKeyCode}.</p>
 */
public final class SaveInspectorDecryptionCli {

    /** Wrong arguments ({@code EX_USAGE}). */
    public static final int USAGE = 64;

    /** Manipulated or unreadable data ({@code EX_DATAERR}). */
    public static final int DATA_ERROR = 65;

    private SaveInspectorDecryptionCli() {
    }

    /**
     * Command line without {@code System.exit}.
     *
     * @param args arguments
     * @param out  JSON output
     * @param err  error output
     * @return exit code
     */
    public static int run(String[] args, PrintStream out, PrintStream err) {
        boolean json = args.length == 6 && "--format".equals(args[3]) && "json".equals(args[4]);
        if (!(args.length == 4 || json) || !"decrypt".equals(args[0]) || !"--key-file".equals(args[1])) {
            err.println("usage: decrypt --key-file <file> [--format json] <save>");
            return USAGE;
        }
        try {
            byte[] key = RecoveryKeyCode.decode(Files.readString(Path.of(args[2]), StandardCharsets.UTF_8));
            byte[] file = Files.readAllBytes(Path.of(args[args.length - 1]));
            // The operator supplies the key, so its id is taken from the file.
            int keyId = file.length >= 8 ? ByteBuffer.wrap(file).getInt(4) : 0;
            CrossSaveCipher.Opened opened = SealedSaveEnvelope.open(file, keyId, key);
            Arrays.fill(key, (byte) 0);
            JsonObject result = new JsonObject();
            result.addProperty("keyId", keyId);
            result.addProperty("metadata", new String(opened.header(), StandardCharsets.UTF_8));
            result.addProperty("payloadBase64", Base64.getEncoder().encodeToString(opened.payload()));
            out.println(result);
            return 0;
        } catch (SealedSaveEnvelope.OpenException | IllegalArgumentException | IOException e) {
            err.println(e.getMessage());
            return DATA_ERROR;
        }
    }

    /**
     * Process entry.
     *
     * @param args see {@link #run}
     */
    public static void main(String[] args) {
        System.exit(run(args, System.out, System.err));
    }
}

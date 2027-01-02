package de.swfdtf.state;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Lossless conversion between {@code KStateV2} images and typed NDJSON, one line per key ({@code #2326}). It also
 * serves as git text converter for {@code .kstate} files ({@code #2375}): {@code <file>} prints the NDJSON,
 * {@code --install <repository>} configures the diff driver there.
 */
public final class BinaryJsonDualCodecBridge {

    private BinaryJsonDualCodecBridge() {
    }

    /**
     * To text.
     *
     * @param image {@code KStateV2} bytes
     * @return NDJSON in key order; floating point numbers as their exact bits
     */
    public static String toNdjson(byte[] image) {
        StringBuilder out = new StringBuilder();
        new KStateV2Codec().decode(image).values().forEach((key, value) -> {
            JsonObject line = new JsonObject();
            line.addProperty("key", key);
            switch (value) {
                case null -> line.addProperty("type", "null");
                case Boolean b -> add(line, "boolean", b.toString());
                case Integer i -> add(line, "int", i.toString());
                case Long l -> add(line, "long", l.toString());
                case Float f -> {
                    add(line, "float", Float.toString(f));
                    line.addProperty("bits", Integer.toHexString(Float.floatToRawIntBits(f)));
                }
                case Double d -> {
                    add(line, "double", Double.toString(d));
                    line.addProperty("bits", Long.toHexString(Double.doubleToRawLongBits(d)));
                }
                case String s -> add(line, "string", s);
                case byte[] bytes -> add(line, "bytes", Base64.getEncoder().encodeToString(bytes));
                case BigDecimal decimal -> add(line, "decimal", decimal.toString());
                default -> throw new IllegalStateException("unexpected type " + value.getClass());
            }
            out.append(line).append('\n');
        });
        return out.toString();
    }

    /**
     * Back to binary.
     *
     * @param ndjson text from {@link #toNdjson}
     * @return {@code KStateV2} bytes
     * @throws IllegalArgumentException if a line is not valid
     */
    public static byte[] fromNdjson(String ndjson) {
        Map<String, Object> values = new LinkedHashMap<>();
        ndjson.lines().filter(text -> !text.isBlank()).forEach(text -> {
            JsonObject line = JsonParser.parseString(text).getAsJsonObject();
            String type = line.get("type").getAsString();
            JsonElement element = line.get("value");
            String value = element == null ? "" : element.getAsString();
            values.put(line.get("key").getAsString(), switch (type) {
                case "null" -> null;
                case "boolean" -> Boolean.valueOf(value);
                case "int" -> Integer.valueOf(value);
                case "long" -> Long.valueOf(value);
                case "float" -> Float.intBitsToFloat(Integer.parseUnsignedInt(line.get("bits").getAsString(), 16));
                case "double" -> Double.longBitsToDouble(Long.parseUnsignedLong(line.get("bits").getAsString(), 16));
                case "string" -> value;
                case "bytes" -> Base64.getDecoder().decode(value);
                case "decimal" -> new BigDecimal(value);
                default -> throw new IllegalArgumentException("unknown type: " + type);
            });
        });
        return new KStateV2Codec().encode(values);
    }

    /**
     * Makes {@code git diff} show keys instead of "Binary files differ".
     *
     * @param repository work tree
     * @param converter  shell command that takes a file and prints text
     * @throws IOException if git fails
     */
    public static void installDiffDriver(Path repository, String converter) throws IOException {
        Path attributes = repository.resolve(".gitattributes");
        String rule = "*.kstate diff=kstate";
        if (!Files.exists(attributes) || !Files.readString(attributes, StandardCharsets.UTF_8).contains(rule)) {
            Files.writeString(attributes, rule + "\n", StandardCharsets.UTF_8, StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND);
        }
        Process git = new ProcessBuilder(List.of("git", "config", "diff.kstate.textconv", converter))
                .directory(repository.toFile()).inheritIO().start();
        try {
            if (!git.waitFor(30, TimeUnit.SECONDS) || git.exitValue() != 0) {
                git.destroyForcibly();
                throw new IOException("git config failed");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("interrupted", e);
        }
    }

    /**
     * Command line without {@code System.exit}.
     *
     * @param args see class description
     * @param out  output
     * @return 0 done, 1 error, 2 wrong usage
     */
    public static int run(String[] args, PrintStream out) {
        try {
            if (args.length == 2 && "--install".equals(args[0])) {
                String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
                installDiffDriver(Path.of(args[1]), quote(java) + " -cp "
                        + quote(System.getProperty("java.class.path")) + " "
                        + BinaryJsonDualCodecBridge.class.getName());
                return 0;
            }
            if (args.length != 1) {
                out.println("usage: <file.kstate> | --install <repository>");
                return 2;
            }
            out.print(toNdjson(Files.readAllBytes(Path.of(args[0]))));
            return 0;
        } catch (IOException | RuntimeException e) {
            out.println(e.getMessage());
            return 1;
        }
    }

    /**
     * Process entry.
     *
     * @param args see class description
     */
    public static void main(String[] args) {
        System.exit(run(args, System.out));
    }

    private static void add(JsonObject line, String type, String value) {
        line.addProperty("type", type);
        line.addProperty("value", value);
    }

    private static String quote(String text) {
        return "'" + text.replace("'", "'\\''") + "'";
    }
}

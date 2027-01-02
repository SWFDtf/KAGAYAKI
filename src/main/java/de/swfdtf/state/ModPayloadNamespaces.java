package de.swfdtf.state;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.PublicKey;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Separate save namespaces per mod, with an optional signature per payload ({@code #2290}).
 *
 * <p>A mod only receives its {@link Namespace}; that handle has no access to core variables or other mods.
 * This separates data, it is no sandbox for Java code.</p>
 */
public final class ModPayloadNamespaces {

    private final Map<String, Map<String, byte[]>> segments = new HashMap<>();
    private final Map<String, PublicKey> trusted = new HashMap<>();

    /** Creates an empty set. */
    public ModPayloadNamespaces() {
    }

    /**
     * Requires signed writes for a mod.
     *
     * @param modId mod id
     * @param key   its Ed25519 key
     */
    public void requireSignature(String modId, PublicKey key) {
        trusted.put(modId, Objects.requireNonNull(key, "key"));
    }

    /**
     * Handle for one mod.
     *
     * @param modId mod id, not blank
     * @return namespace
     */
    public Namespace namespace(String modId) {
        if (modId.isBlank()) {
            throw new IllegalArgumentException("mod id must not be blank");
        }
        return new Namespace(modId);
    }

    /** Access to one mod segment. */
    public final class Namespace {

        private final String modId;

        private Namespace(String modId) {
            this.modId = modId;
        }

        /**
         * Stores a value.
         *
         * @param name      variable name
         * @param value     bytes
         * @param signature signature over {@link #signedBytes}, or {@code null} for unsigned mods
         */
        public void put(String name, byte[] value, byte[] signature) {
            PublicKey key = trusted.get(modId);
            byte[] copy = value.clone();
            if (key != null && (signature == null || !Ed25519.verify(key, signedBytes(name, copy), signature))) {
                throw new SecurityException("invalid signature for mod " + modId);
            }
            segments.computeIfAbsent(modId, id -> new HashMap<>()).put(name, copy);
        }

        /**
         * The bytes a mod signs.
         *
         * @param name  variable name
         * @param value bytes
         * @return length-prefixed mod id, name and value
         */
        public byte[] signedBytes(String name, byte[] value) {
            byte[] mod = modId.getBytes(StandardCharsets.UTF_8);
            byte[] variable = name.getBytes(StandardCharsets.UTF_8);
            return ByteBuffer.allocate(8 + mod.length + variable.length + value.length)
                    .putInt(mod.length).put(mod).putInt(variable.length).put(variable).put(value).array();
        }

        /**
         * Reads a value.
         *
         * @param name variable name
         * @return copy of the value
         */
        public Optional<byte[]> get(String name) {
            return Optional.ofNullable(segments.getOrDefault(modId, Map.of()).get(name)).map(byte[]::clone);
        }
    }
}

package de.swfdtf.core;

import de.swfdtf.core.api.PluginCapability;
import de.swfdtf.core.api.PluginSecurityException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * Signierte Plugin-Vertrauensstufen ({@code #2850}): bewertet die abgetrennten Ed25519-Signaturen
 * ({@code <jar>.sig}, {@link PackageSignatureVerifier}) aller Modul-JARs eines Plugins und gibt gefährliche
 * Capabilities nur ab einer Mindeststufe frei.
 *
 * <p>Stufen: {@link TrustLevel#OFFICIAL_SIGNED}, wenn jedes JAR gegen den offiziellen Trust-Store gültig ist;
 * {@link TrustLevel#COMMUNITY_SIGNED}, wenn jedes JAR mindestens gegen den Community-Trust-Store gültig ist;
 * sonst {@link TrustLevel#UNSIGNED} (fehlende, abgelaufene oder ungültige Signatur). Standardregeln:
 * {@code ffi.native} und {@code net.raw} erfordern {@link TrustLevel#OFFICIAL_SIGNED}; alle übrigen
 * Capabilities sind auf jeder Stufe erlaubt.</p>
 */
public final class PluginTrustPolicy {

    /** Vertrauensstufe eines Plugins (aufsteigend geordnet). */
    public enum TrustLevel {
        /** Keine oder keine gültige Signatur. */
        UNSIGNED,
        /** Von einem Community-Herausgeber signiert. */
        COMMUNITY_SIGNED,
        /** Von einem offiziellen Herausgeber signiert. */
        OFFICIAL_SIGNED
    }

    /**
     * Bewertung eines Plugins.
     *
     * @param pluginId   Plugin-Kennung
     * @param level      ermittelte Vertrauensstufe
     * @param signers    Herausgeber je Modul-JAR (leer bei {@link TrustLevel#UNSIGNED})
     * @param violations Policy-Verletzungen (leer = zulässig)
     */
    public record Decision(String pluginId, TrustLevel level, List<String> signers, List<String> violations) {

        /**
         * Kopiert die Listen.
         *
         * @param pluginId   Plugin-Kennung
         * @param level      Vertrauensstufe
         * @param signers    Herausgeber
         * @param violations Verletzungen
         */
        public Decision {
            signers = List.copyOf(signers);
            violations = List.copyOf(violations);
        }

        /**
         * Ob das Plugin laut Policy geladen werden darf.
         *
         * @return {@code true} ohne Verletzungen
         */
        public boolean allowed() {
            return violations.isEmpty();
        }
    }

    private final PackageSignatureVerifier official;
    private final PackageSignatureVerifier community;
    private final Map<PluginCapability, TrustLevel> minimumLevels = new EnumMap<>(PluginCapability.class);

    /**
     * Erzeugt eine Policy mit den Standardregeln ({@code ffi.native}, {@code net.raw} → offiziell signiert).
     *
     * @param official  Prüfer mit den offiziellen Wurzelschlüsseln
     * @param community Prüfer mit den Community-Wurzelschlüsseln oder {@code null}
     */
    public PluginTrustPolicy(PackageSignatureVerifier official, PackageSignatureVerifier community) {
        this.official = Objects.requireNonNull(official, "official");
        this.community = community;
        minimumLevels.put(PluginCapability.FFI_NATIVE, TrustLevel.OFFICIAL_SIGNED);
        minimumLevels.put(PluginCapability.NET_RAW, TrustLevel.OFFICIAL_SIGNED);
    }

    /**
     * Setzt die Mindeststufe für eine Capability.
     *
     * @param capability Capability
     * @param minimum    Mindeststufe
     * @return diese Policy
     */
    public PluginTrustPolicy require(PluginCapability capability, TrustLevel minimum) {
        minimumLevels.put(Objects.requireNonNull(capability), Objects.requireNonNull(minimum));
        return this;
    }

    /**
     * Mindeststufe einer Capability.
     *
     * @param capability Capability
     * @return Mindeststufe ({@link TrustLevel#UNSIGNED}, falls frei)
     */
    public TrustLevel minimumLevel(PluginCapability capability) {
        return minimumLevels.getOrDefault(capability, TrustLevel.UNSIGNED);
    }

    /**
     * Bewertet ein Plugin anhand seines Manifests und der Signaturen in {@code modules/}.
     *
     * @param manifest  Plugin-Manifest
     * @param pluginDir Plugin-Verzeichnis
     * @return Bewertung
     * @throws IOException wenn das Modulverzeichnis nicht lesbar ist
     */
    public Decision evaluate(PluginModuleLayerLoader.Manifest manifest, Path pluginDir) throws IOException {
        List<String> signers = new ArrayList<>();
        TrustLevel level = classify(pluginDir.resolve(PluginModuleLayerLoader.MODULES_DIR), signers);
        List<String> violations = new ArrayList<>();
        for (PluginCapability capability : manifest.capabilities()) {
            TrustLevel minimum = minimumLevel(capability);
            if (level.compareTo(minimum) < 0) {
                violations.add("Policy-Verletzung: Plugin '" + manifest.id() + "' ist " + level
                        + ", fordert aber Capability '" + capability.id() + "', die mindestens " + minimum
                        + " erfordert");
            }
        }
        return new Decision(manifest.id(), level, level == TrustLevel.UNSIGNED ? List.of() : signers, violations);
    }

    /**
     * Bewertet ein Plugin und weist es bei Policy-Verletzungen ab.
     *
     * @param manifest  Plugin-Manifest
     * @param pluginDir Plugin-Verzeichnis
     * @return Bewertung eines zulässigen Plugins
     * @throws IOException             wenn das Modulverzeichnis nicht lesbar ist
     * @throws PluginSecurityException bei der ersten Policy-Verletzung (Meldung nennt Stufe und Capability)
     */
    public Decision enforce(PluginModuleLayerLoader.Manifest manifest, Path pluginDir) throws IOException {
        Decision decision = evaluate(manifest, pluginDir);
        if (!decision.allowed()) {
            PluginCapability first = manifest.capabilities().stream()
                    .filter(c -> decision.level().compareTo(minimumLevel(c)) < 0).findFirst().orElseThrow();
            throw new PluginSecurityException(manifest.id(), first, String.join("; ", decision.violations()));
        }
        return decision;
    }

    private TrustLevel classify(Path modulesDir, List<String> signers) throws IOException {
        if (!Files.isDirectory(modulesDir)) {
            return TrustLevel.UNSIGNED;
        }
        List<Path> jars;
        try (Stream<Path> stream = Files.list(modulesDir)) {
            jars = stream.filter(p -> p.getFileName().toString().endsWith(".jar")).sorted().toList();
        }
        if (jars.isEmpty()) {
            return TrustLevel.UNSIGNED;
        }
        TrustLevel level = TrustLevel.OFFICIAL_SIGNED;
        for (Path jar : jars) {
            TrustLevel jarLevel = classifyJar(jar, signers);
            if (jarLevel.compareTo(level) < 0) {
                level = jarLevel;
            }
        }
        return level;
    }

    private TrustLevel classifyJar(Path jar, List<String> signers) {
        if (!Files.isRegularFile(PackageSignatureVerifier.signatureFileFor(jar))) {
            return TrustLevel.UNSIGNED;
        }
        try {
            signers.add(official.verifyFile(jar).publisher());
            return TrustLevel.OFFICIAL_SIGNED;
        } catch (SecurityException ignored) {
            // Nicht offiziell signiert: Community-Trust-Store prüfen.
        }
        if (community != null) {
            try {
                signers.add(community.verifyFile(jar).publisher());
                return TrustLevel.COMMUNITY_SIGNED;
            } catch (SecurityException ignored) {
                // Weder offiziell noch Community: unsigniert.
            }
        }
        return TrustLevel.UNSIGNED;
    }
}

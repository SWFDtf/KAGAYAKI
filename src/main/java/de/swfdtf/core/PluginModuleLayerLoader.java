package de.swfdtf.core;

import de.swfdtf.core.api.IsolatedPlugin;
import de.swfdtf.core.api.PluginCapability;
import de.swfdtf.core.api.PluginContext;

import java.io.IOException;
import java.io.Reader;
import java.lang.module.Configuration;
import java.lang.module.ModuleFinder;
import java.lang.module.ResolvedModule;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Lädt Plugins isoliert in je einen eigenen {@link ModuleLayer} ({@code #2822}) und prüft sie vorher mit dem
 * {@link PluginBytecodeVerifier} gegen ihre Manifest-Capabilities ({@code #2823}).
 *
 * <p>Aufbau eines Plugin-Verzeichnisses:</p>
 * <pre>
 * &lt;plugin&gt;/kagayaki-plugin.properties   id, version, module, entry, capabilities
 * &lt;plugin&gt;/modules/*.jar                   Plugin-Modul plus eigene Bibliotheksmodule (z. B. com.google.gson)
 * </pre>
 *
 * <p>Klassenlader-Graph: Jede Schicht erhält einen eigenen Lader, dessen Eltern-Lader ausschließlich das Paket
 * {@value #API_PACKAGE} des Hosts sichtbar macht; alles andere ({@code de.swfdtf.*}-Interna, die Gson-Version des
 * Hosts) bleibt unsichtbar. Die Schicht hat nur die Boot-Schicht als Elternteil, sodass zwei Plugins gleichnamige
 * Module in verschiedenen Versionen mitbringen können. Kanten: Das Plugin-Modul liest das API-Modul des Hosts
 * ({@code Controller.addReads}), und das Einstiegspaket wird genau dem Host exportiert
 * ({@code Controller.addExports}).</p>
 */
public final class PluginModuleLayerLoader implements AutoCloseable {

    /** Dateiname des Plugin-Manifests. */
    public static final String MANIFEST_FILE = "kagayaki-plugin.properties";

    /** Unterverzeichnis mit den Modul-JARs eines Plugins. */
    public static final String MODULES_DIR = "modules";

    /** Einziges Host-Paket, das Plugins sehen. */
    public static final String API_PACKAGE = "de.swfdtf.core.api";

    private static final String LOG_CATEGORY = "PluginLayer";

    /**
     * Plugin-Manifest.
     *
     * @param id           eindeutige Plugin-Kennung
     * @param version      Plugin-Version
     * @param module       Name des Wurzelmoduls
     * @param entryClass   voll qualifizierter Name der {@link IsolatedPlugin}-Implementierung
     * @param capabilities gewährte Capabilities
     */
    public record Manifest(
            String id,
            String version,
            String module,
            String entryClass,
            Set<PluginCapability> capabilities
    ) {

        /**
         * Validiert und kopiert die Felder.
         *
         * @param id           eindeutige Plugin-Kennung
         * @param version      Plugin-Version
         * @param module       Name des Wurzelmoduls
         * @param entryClass   Einstiegsklasse
         * @param capabilities gewährte Capabilities
         */
        public Manifest {
            requireText(id, "id");
            requireText(version, "version");
            requireText(module, "module");
            requireText(entryClass, "entry");
            capabilities = capabilities.isEmpty()
                    ? Set.of() : Collections.unmodifiableSet(EnumSet.copyOf(capabilities));
        }

        /**
         * Liest ein Manifest im Properties-Format ({@code capabilities} kommagetrennt, z. B.
         * {@code fs.read, net.http}).
         *
         * @param file Manifest-Datei
         * @return Manifest
         * @throws IOException wenn die Datei fehlt oder unvollständig ist
         */
        public static Manifest read(Path file) throws IOException {
            Properties props = new Properties();
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                props.load(reader);
            }
            Set<PluginCapability> caps = EnumSet.noneOf(PluginCapability.class);
            String raw = props.getProperty("capabilities", "").trim();
            if (!raw.isEmpty()) {
                for (String token : raw.split(",")) {
                    caps.add(PluginCapability.fromId(token.trim()));
                }
            }
            try {
                return new Manifest(props.getProperty("id"), props.getProperty("version"),
                        props.getProperty("module"), props.getProperty("entry"), caps);
            } catch (IllegalArgumentException ex) {
                throw new IOException("Ungültiges Plugin-Manifest " + file + ": " + ex.getMessage(), ex);
            }
        }

        private static void requireText(String value, String key) {
            if (value == null || value.isBlank()) {
                throw new IllegalArgumentException("Pflichtfeld fehlt: " + key);
            }
        }
    }

    /**
     * Ein geladenes, gestartetes Plugin samt seiner Schicht.
     *
     * @param manifest       Manifest
     * @param layer          eigene Modulschicht
     * @param module         Wurzelmodul in der Schicht
     * @param plugin         gestartete Plugin-Instanz
     * @param verifiedClasses Anzahl vom Verifier geprüfter Klassendateien
     */
    public record LoadedPlugin(
            Manifest manifest,
            ModuleLayer layer,
            Module module,
            IsolatedPlugin plugin,
            int verifiedClasses
    ) {

        /**
         * Liefert den Klassenlader der Plugin-Schicht.
         *
         * @return Klassenlader des Wurzelmoduls
         */
        public ClassLoader classLoader() {
            return module.getClassLoader();
        }

        /**
         * Lädt eine Klasse aus Sicht des Plugins (z. B. dessen Gson-Version).
         *
         * @param className voll qualifizierter Klassenname
         * @return Klasse aus der Plugin-Schicht
         * @throws ClassNotFoundException wenn das Plugin die Klasse nicht sieht
         */
        public Class<?> loadVisibleClass(String className) throws ClassNotFoundException {
            return Class.forName(className, false, classLoader());
        }
    }

    /** Eltern-Lader jeder Plugin-Schicht: macht ausschließlich {@value #API_PACKAGE} des Hosts sichtbar. */
    private static final class HostApiClassLoader extends ClassLoader {

        private final ClassLoader hostLoader;

        HostApiClassLoader(ClassLoader hostLoader) {
            super("kagayaki-plugin-api", ClassLoader.getPlatformClassLoader());
            this.hostLoader = hostLoader;
        }

        @Override
        protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            int lastDot = name.lastIndexOf('.');
            if (lastDot > 0 && name.substring(0, lastDot).equals(API_PACKAGE)) {
                return hostLoader.loadClass(name);
            }
            if (name.startsWith("java.") || name.startsWith("javax.")) {
                return super.loadClass(name, resolve);
            }
            throw new ClassNotFoundException(name + " ist für Plugins nicht sichtbar (nur " + API_PACKAGE + ")");
        }
    }

    private final EngineLogger logger;
    private final PackageSignatureVerifier signatureVerifier;
    private final PluginTrustPolicy trustPolicy;
    private final Map<Class<?>, Object> services = new LinkedHashMap<>();
    private final Map<String, LoadedPlugin> loaded = new LinkedHashMap<>();
    private final HostApiClassLoader apiLoader = new HostApiClassLoader(IsolatedPlugin.class.getClassLoader());

    /**
     * Erzeugt einen Loader.
     *
     * @param logger Host-Log für Diagnose und {@link PluginContext#log(String)}
     */
    public PluginModuleLayerLoader(EngineLogger logger) {
        this(logger, null);
    }

    /**
     * Erzeugt einen Loader, der vor dem Auflösen jedes Modul-JAR gegen seine abgetrennte Ed25519-Signatur
     * ({@code <jar>.sig}) prüft ({@code #3225}).
     *
     * @param logger            Host-Log
     * @param signatureVerifier Signaturprüfer oder {@code null} (keine Signaturpflicht)
     */
    public PluginModuleLayerLoader(EngineLogger logger, PackageSignatureVerifier signatureVerifier) {
        this(logger, signatureVerifier, null);
    }

    /**
     * Erzeugt einen Loader, der zusätzlich die Vertrauensstufen-Policy ({@code #2850}) vor allem anderen
     * durchsetzt: Fordert ein Plugin eine Capability oberhalb seiner Signatur-Stufe an, wird es abgewiesen.
     *
     * @param logger            Host-Log
     * @param signatureVerifier Signaturprüfer oder {@code null} (keine Signaturpflicht)
     * @param trustPolicy       Vertrauensstufen-Policy oder {@code null}
     */
    public PluginModuleLayerLoader(EngineLogger logger, PackageSignatureVerifier signatureVerifier,
                                   PluginTrustPolicy trustPolicy) {
        this.logger = Objects.requireNonNull(logger, "logger");
        this.signatureVerifier = signatureVerifier;
        this.trustPolicy = trustPolicy;
    }

    /**
     * Registriert einen Host-Dienst, den Plugins über {@link PluginContext#service(Class)} als Capability-Proxy
     * erhalten.
     *
     * @param type           Dienst-Interface (Methoden ggf. mit {@code RequiresCapability} annotiert)
     * @param implementation Implementierung
     * @param <T>            Diensttyp
     */
    public synchronized <T> void registerService(Class<T> type, T implementation) {
        if (!type.isInterface()) {
            throw new IllegalArgumentException("Host-Dienste müssen Interfaces sein: " + type);
        }
        services.put(type, Objects.requireNonNull(implementation, "implementation"));
    }

    /**
     * Lädt alle Plugin-Verzeichnisse (mit Manifest) unterhalb von {@code pluginsRoot} in alphabetischer Reihenfolge.
     *
     * @param pluginsRoot Wurzelverzeichnis
     * @return geladene Plugins
     * @throws IOException wenn ein Verzeichnis nicht gelesen werden kann
     */
    public List<LoadedPlugin> loadAll(Path pluginsRoot) throws IOException {
        List<Path> dirs;
        try (Stream<Path> stream = Files.list(pluginsRoot)) {
            dirs = stream.filter(d -> Files.isRegularFile(d.resolve(MANIFEST_FILE))).sorted().toList();
        }
        List<LoadedPlugin> result = new ArrayList<>();
        for (Path dir : dirs) {
            result.add(load(dir));
        }
        return result;
    }

    /**
     * Lädt, verifiziert und startet ein Plugin in einer eigenen Modulschicht.
     *
     * @param pluginDir Plugin-Verzeichnis mit Manifest und {@code modules/}
     * @return geladenes Plugin
     * @throws IOException                                wenn Manifest oder Module nicht lesbar sind
     * @throws de.swfdtf.core.api.PluginSecurityException wenn der Bytecode nicht gewährte Capabilities nutzt oder
     *                                                    die Vertrauensstufen-Policy verletzt ist
     * @throws SecurityException                          wenn Signaturen gefordert sind und ein Modul-JAR
     *                                                    unsigniert oder manipuliert ist
     * @throws IllegalStateException                      wenn die Kennung bereits geladen ist oder die
     *                                                    Einstiegsklasse ungültig ist
     */
    public LoadedPlugin load(Path pluginDir) throws IOException {
        Manifest manifest = Manifest.read(pluginDir.resolve(MANIFEST_FILE));
        synchronized (this) {
            if (loaded.containsKey(manifest.id())) {
                throw new IllegalStateException("Plugin bereits geladen: " + manifest.id());
            }
        }
        if (trustPolicy != null) {
            PluginTrustPolicy.Decision decision = trustPolicy.enforce(manifest, pluginDir);
            logger.info(LOG_CATEGORY, "Plugin '" + manifest.id() + "' Vertrauensstufe " + decision.level());
        }
        if (signatureVerifier != null) {
            verifyModuleSignatures(pluginDir.resolve(MODULES_DIR));
        }
        ModuleFinder finder = ModuleFinder.of(pluginDir.resolve(MODULES_DIR));
        ModuleLayer boot = ModuleLayer.boot();
        Configuration configuration = boot.configuration()
                .resolve(finder, ModuleFinder.of(), Set.of(manifest.module()));

        int verified = 0;
        for (ResolvedModule resolved : configuration.modules()) {
            verified += PluginBytecodeVerifier.verifyModule(manifest.id(), resolved.reference(),
                    manifest.capabilities());
        }

        ModuleLayer.Controller controller = ModuleLayer.defineModulesWithOneLoader(
                configuration, List.of(boot), apiLoader);
        ModuleLayer layer = controller.layer();
        Module root = layer.findModule(manifest.module()).orElseThrow();
        Module hostApi = IsolatedPlugin.class.getModule();
        for (Module module : layer.modules()) {
            controller.addReads(module, hostApi);
        }
        String entryPackage = packageOf(manifest.entryClass());
        if (!root.getPackages().contains(entryPackage)) {
            throw new IllegalStateException("Einstiegsklasse liegt nicht im Wurzelmodul: " + manifest.entryClass());
        }
        controller.addExports(root, entryPackage, PluginModuleLayerLoader.class.getModule());

        IsolatedPlugin plugin = instantiate(manifest, root);
        plugin.start(new Context(manifest));
        LoadedPlugin result = new LoadedPlugin(manifest, layer, root, plugin, verified);
        synchronized (this) {
            loaded.put(manifest.id(), result);
        }
        logger.info(LOG_CATEGORY, "Plugin '" + manifest.id() + "' v" + manifest.version()
                + " in eigener Modulschicht geladen (" + layer.modules().size() + " Module, "
                + verified + " Klassen verifiziert)");
        return result;
    }

    private void verifyModuleSignatures(Path modulesDir) throws IOException {
        List<Path> jars;
        try (Stream<Path> stream = Files.list(modulesDir)) {
            jars = stream.filter(p -> p.getFileName().toString().endsWith(".jar")).sorted().toList();
        }
        for (Path jar : jars) {
            signatureVerifier.verifyFile(jar);
        }
    }

    /**
     * Liefert ein geladenes Plugin.
     *
     * @param id Plugin-Kennung
     * @return Plugin oder {@code null}
     */
    public synchronized LoadedPlugin get(String id) {
        return loaded.get(id);
    }

    /**
     * Liefert alle geladenen Plugins in Ladereihenfolge.
     *
     * @return unveränderliche Liste
     */
    public synchronized List<LoadedPlugin> plugins() {
        return List.copyOf(loaded.values());
    }

    /**
     * Stoppt alle Plugins in umgekehrter Ladereihenfolge; Fehler einzelner Plugins werden protokolliert.
     */
    @Override
    public synchronized void close() {
        List<LoadedPlugin> all = new ArrayList<>(loaded.values());
        Collections.reverse(all);
        for (LoadedPlugin plugin : all) {
            try {
                plugin.plugin().stop();
            } catch (RuntimeException ex) {
                logger.warn(LOG_CATEGORY, "Plugin '" + plugin.manifest().id() + "' stop fehlgeschlagen: "
                        + ex.getMessage());
            }
        }
        loaded.clear();
    }

    private static IsolatedPlugin instantiate(Manifest manifest, Module root) {
        try {
            Class<?> entry = Class.forName(manifest.entryClass(), true, root.getClassLoader());
            if (entry.getModule() != root || !IsolatedPlugin.class.isAssignableFrom(entry)) {
                throw new IllegalStateException("Einstiegsklasse ist kein IsolatedPlugin des Wurzelmoduls: "
                        + manifest.entryClass());
            }
            return (IsolatedPlugin) entry.getConstructor().newInstance();
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException("Einstiegsklasse nicht instanziierbar: " + manifest.entryClass(), ex);
        }
    }

    private static String packageOf(String className) {
        int dot = className.lastIndexOf('.');
        return dot < 0 ? "" : className.substring(0, dot);
    }

    private final class Context implements PluginContext {

        private final Manifest manifest;

        Context(Manifest manifest) {
            this.manifest = manifest;
        }

        @Override
        public String pluginId() {
            return manifest.id();
        }

        @Override
        public Set<PluginCapability> grantedCapabilities() {
            return manifest.capabilities();
        }

        @Override
        public <T> T service(Class<T> serviceType) {
            Object implementation;
            synchronized (PluginModuleLayerLoader.this) {
                implementation = services.get(serviceType);
            }
            if (implementation == null) {
                throw new IllegalArgumentException("Kein Host-Dienst: " + serviceType.getName());
            }
            return CapabilityServiceProxy.wrap(serviceType, serviceType.cast(implementation), manifest.id(),
                    manifest.capabilities());
        }

        @Override
        public void log(String message) {
            logger.info(LOG_CATEGORY, "[" + manifest.id() + "] " + message);
        }
    }
}

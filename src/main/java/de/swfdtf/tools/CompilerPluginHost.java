package de.swfdtf.tools;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.ServiceLoader;

/**
 * Compiler-Plugin-API ({@code #5344}): Plugins registrieren eigene KIR-Passes, Diagnosen und Codegen-Hooks.
 *
 * <p>Plugins werden per {@link #register(Plugin)} oder als {@link ServiceLoader}-Dienst
 * ({@code META-INF/services/de.swfdtf.tools.CompilerPluginHost$Plugin}) geladen. Die Passes laufen hinter den
 * Standard-Passes; der KIR-Explorer des Studios verwendet {@link #passManager()} und zeigt sie deshalb an.
 * Nicht threadsicher.</p>
 */
public final class CompilerPluginHost {

    /** Ein Compiler-Plugin. */
    public interface Plugin {
        /**
         * Liefert die eindeutige Kennung.
         *
         * @return Kennung
         */
        String id();

        /**
         * Meldet die Erweiterungen an.
         *
         * @param registry Anmeldestelle
         */
        void register(Registry registry);
    }

    /** Anmeldestelle für Erweiterungen eines Plugins. */
    public interface Registry {
        /**
         * Fügt einen Pass an die Pipeline an.
         *
         * @param pass Pass mit eindeutigem Namen
         */
        void pass(IrPass pass);

        /**
         * Meldet eine Diagnose an.
         *
         * @param check Prüfung
         */
        void diagnostic(Check check);

        /**
         * Meldet einen Codegen-Hook an.
         *
         * @param hook Hook
         */
        void codegen(CodegenHook hook);
    }

    /** Prüft ein Modul. */
    @FunctionalInterface
    public interface Check {
        /**
         * Untersucht das Modul.
         *
         * @param module KIR-Modul
         * @return Meldungen
         */
        List<Diagnostic> check(KagayakiIr.Module module);
    }

    /** Codegen-Zielsprache. */
    public enum Target {
        /** {@link IrToJsEmitter}. */
        JAVASCRIPT,
        /** {@link IrToWasmEmitter}. */
        WASM
    }

    /** Greift in die Codeerzeugung ein. */
    public interface CodegenHook {
        /**
         * Ändert das Modul unmittelbar vor der Codeerzeugung.
         *
         * @param module optimiertes Modul
         * @param target Ziel
         * @return Modul, das übersetzt wird
         */
        default KagayakiIr.Module beforeCodegen(KagayakiIr.Module module, Target target) {
            return module;
        }

        /**
         * Ändert den erzeugten JavaScript-Text.
         *
         * @param source Quelltext
         * @return neuer Quelltext
         */
        default String afterJavaScript(String source) {
            return source;
        }
    }

    /**
     * Meldung eines Plugins.
     *
     * @param plugin  Kennung des Plugins (vom Host gesetzt)
     * @param anchor  Position oder {@code null}
     * @param message Text
     */
    public record Diagnostic(String plugin, KagayakiIr.Anchor anchor, String message) {
    }

    private record Owned(String plugin, Check check) {
    }

    private final List<String> plugins = new ArrayList<>();
    private final List<IrPass> passes = new ArrayList<>();
    private final List<Owned> checks = new ArrayList<>();
    private final List<CodegenHook> hooks = new ArrayList<>();

    /** Erzeugt einen Host ohne Plugins. */
    public CompilerPluginHost() {
    }

    /**
     * Erzeugt einen Host mit allen per {@link ServiceLoader} auffindbaren Plugins.
     *
     * @param loader Klassenlader, in dem gesucht wird
     * @return Host
     */
    public static CompilerPluginHost discover(ClassLoader loader) {
        CompilerPluginHost host = new CompilerPluginHost();
        ServiceLoader.load(Plugin.class, loader).forEach(host::register);
        return host;
    }

    /**
     * Registriert ein Plugin. Schlägt die Anmeldung fehl, bleibt der Host unverändert.
     *
     * @param plugin Plugin
     * @throws IllegalArgumentException bei doppelter Plugin-Kennung oder doppeltem Pass-Namen
     */
    public void register(Plugin plugin) {
        String id = Objects.requireNonNull(plugin.id(), "id");
        if (plugins.contains(id)) {
            throw new IllegalArgumentException("Plugin doppelt registriert: " + id);
        }
        List<IrPass> newPasses = new ArrayList<>();
        List<Owned> newChecks = new ArrayList<>();
        List<CodegenHook> newHooks = new ArrayList<>();
        plugin.register(new Registry() {
            @Override
            public void pass(IrPass pass) {
                newPasses.add(Objects.requireNonNull(pass, "pass"));
            }

            @Override
            public void diagnostic(Check check) {
                newChecks.add(new Owned(id, Objects.requireNonNull(check, "check")));
            }

            @Override
            public void codegen(CodegenHook hook) {
                newHooks.add(Objects.requireNonNull(hook, "hook"));
            }
        });
        IrPassManager probe = passManager();
        newPasses.forEach(probe::register);
        plugins.add(id);
        passes.addAll(newPasses);
        checks.addAll(newChecks);
        hooks.addAll(newHooks);
    }

    /**
     * Liefert die Kennungen der registrierten Plugins.
     *
     * @return Kennungen in Registrierreihenfolge
     */
    public List<String> plugins() {
        return List.copyOf(plugins);
    }

    /**
     * Baut einen Passmanager aus Standard- und Plugin-Passes.
     *
     * @return neuer, konfigurierter Passmanager
     */
    public IrPassManager passManager() {
        IrPassManager manager = IrPassManager.standard();
        List<String> pipeline = new ArrayList<>(manager.pipeline());
        for (IrPass pass : passes) {
            manager.register(pass);
            pipeline.add(pass.name());
        }
        manager.configure(pipeline);
        return manager;
    }

    /**
     * Führt alle Plugin-Diagnosen aus.
     *
     * @param module KIR-Modul
     * @return Meldungen mit der Kennung des meldenden Plugins
     */
    public List<Diagnostic> diagnose(KagayakiIr.Module module) {
        List<Diagnostic> out = new ArrayList<>();
        for (Owned owned : checks) {
            owned.check().check(module)
                    .forEach(d -> out.add(new Diagnostic(owned.plugin(), d.anchor(), d.message())));
        }
        return out;
    }

    /**
     * Optimiert mit {@link #passManager()} und erzeugt Code; Codegen-Hooks wirken vorher und nachher.
     *
     * @param module KIR-Modul
     * @param target Ziel
     * @return JavaScript als UTF-8 bzw. das WebAssembly-Binärmodul
     */
    public byte[] generate(KagayakiIr.Module module, Target target) {
        KagayakiIr.Module current = passManager().run(module).module();
        for (CodegenHook hook : hooks) {
            current = hook.beforeCodegen(current, target);
        }
        IrVerifier.verifyOrThrow(current);
        if (target == Target.WASM) {
            return IrToWasmEmitter.emit(current);
        }
        String source = IrToJsEmitter.emit(current);
        for (CodegenHook hook : hooks) {
            source = hook.afterJavaScript(source);
        }
        return source.getBytes(StandardCharsets.UTF_8);
    }
}

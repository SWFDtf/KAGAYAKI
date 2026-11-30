package de.swfdtf.tools;

import java.io.File;
import java.lang.reflect.Array;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Minion-Prozess des {@link MutationTestingGate} ({@code #3227}): führt die zugeordneten JUnit-Tests je Mutant in
 * einem frischen Child-First-Klassenlader aus und meldet {@code RESULT <id> KILLED|SURVIVED|TIMED_OUT} auf
 * stdout. Nach einem Timeout beendet sich der Prozess (der hängende Thread lässt sich nicht stoppen); das Gate
 * startet dann einen neuen Minion für die restlichen Mutanten.
 *
 * <p>Die JUnit-Platform-Launcher-API wird per Reflection angesprochen, da sie nur zur Testlaufzeit
 * ({@code testRuntimeOnly}) auf dem Klassenpfad liegt.</p>
 */
public final class MutationMinion {

    private MutationMinion() {
    }

    /**
     * Einstieg.
     *
     * @param args {@code <mutantenWurzel> <timeoutMs> <testKlassen,...> <id>...} ({@code baseline} = unmutiert)
     * @throws Exception bei Infrastrukturfehlern
     */
    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]);
        long timeout = Long.parseLong(args[1]);
        List<String> testClasses = List.of(args[2].split(","));
        List<URL> base = new ArrayList<>();
        for (String entry : System.getProperty("java.class.path").split(File.pathSeparator)) {
            Path p = Path.of(entry);
            if (Files.isDirectory(p)) {
                base.add(p.toUri().toURL());
            }
        }
        for (int i = 3; i < args.length; i++) {
            String id = args[i];
            System.out.println("START " + id);
            System.out.flush();
            List<URL> urls = new ArrayList<>();
            if (!id.equals("baseline")) {
                urls.add(root.resolve(id).toUri().toURL());
            }
            urls.addAll(base);
            ChildFirstLoader loader = new ChildFirstLoader(urls.toArray(URL[]::new),
                    MutationMinion.class.getClassLoader());
            AtomicReference<Object> outcome = new AtomicReference<>();
            Thread worker = new Thread(() -> {
                try {
                    outcome.set(runTests(loader, testClasses));
                } catch (Throwable t) {
                    outcome.set(t);
                }
            }, "mutant-" + id);
            worker.setDaemon(true);
            worker.setContextClassLoader(loader);
            worker.start();
            worker.join(timeout);
            if (worker.isAlive()) {
                System.out.println("RESULT " + id + " TIMED_OUT");
                System.out.flush();
                Runtime.getRuntime().halt(3);
            }
            Object value = outcome.get();
            String status;
            if (value instanceof long[] counts) {
                status = counts[0] == 0 || counts[1] > 0 ? "KILLED" : "SURVIVED";
                if (counts[0] == 0) {
                    System.out.println("Keine Tests gefunden: " + testClasses);
                }
            } else {
                System.out.println("Infrastrukturfehler: " + value);
                status = "KILLED";
            }
            System.out.println("RESULT " + id + " " + status);
            System.out.flush();
        }
        System.exit(0);
    }

    /** Liefert {@code [gefundene Tests, fehlgeschlagene Tests]}. */
    private static long[] runTests(ClassLoader loader, List<String> testClasses) throws Exception {
        Class<?> selectors = Class.forName("org.junit.platform.engine.discovery.DiscoverySelectors");
        Class<?> builderType = Class.forName("org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder");
        Class<?> selectorType = Class.forName("org.junit.platform.engine.DiscoverySelector");
        Class<?> factory = Class.forName("org.junit.platform.launcher.core.LauncherFactory");
        Class<?> listenerType = Class.forName("org.junit.platform.launcher.listeners.SummaryGeneratingListener");
        Class<?> requestType = Class.forName("org.junit.platform.launcher.LauncherDiscoveryRequest");
        Class<?> executionListener = Class.forName("org.junit.platform.launcher.TestExecutionListener");

        Method selectClass = selectors.getMethod("selectClass", Class.class);
        Object array = Array.newInstance(selectorType, testClasses.size());
        for (int i = 0; i < testClasses.size(); i++) {
            Array.set(array, i, selectClass.invoke(null, loader.loadClass(testClasses.get(i))));
        }
        Object builder = builderType.getMethod("request").invoke(null);
        builder = builderType.getMethod("selectors", array.getClass()).invoke(builder, array);
        Object request = builderType.getMethod("build").invoke(builder);
        Object launcher = factory.getMethod("create").invoke(null);
        Object listener = listenerType.getConstructor().newInstance();
        Object listeners = Array.newInstance(executionListener, 1);
        Array.set(listeners, 0, listener);
        Class.forName("org.junit.platform.launcher.Launcher").getMethod("execute", requestType, listeners.getClass())
                .invoke(launcher, request, listeners);
        Object summary = listenerType.getMethod("getSummary").invoke(listener);
        Class<?> summaryType = Class.forName("org.junit.platform.launcher.listeners.TestExecutionSummary");
        long found = (long) summaryType.getMethod("getTestsFoundCount").invoke(summary);
        long failed = (long) summaryType.getMethod("getTotalFailureCount").invoke(summary);
        return new long[]{found, failed};
    }

    /** Lädt {@code de.swfdtf.*} zuerst aus den eigenen URLs (Mutant vor Produktion vor Tests). */
    private static final class ChildFirstLoader extends URLClassLoader {

        ChildFirstLoader(URL[] urls, ClassLoader parent) {
            super(urls, parent);
        }

        @Override
        protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            if (!name.startsWith("de.swfdtf.") || name.equals(MutationMinion.class.getName())) {
                return super.loadClass(name, resolve);
            }
            synchronized (getClassLoadingLock(name)) {
                Class<?> loaded = findLoadedClass(name);
                if (loaded == null) {
                    try {
                        loaded = findClass(name);
                    } catch (ClassNotFoundException e) {
                        loaded = super.loadClass(name, false);
                    }
                }
                if (resolve) {
                    resolveClass(loaded);
                }
                return loaded;
            }
        }
    }
}

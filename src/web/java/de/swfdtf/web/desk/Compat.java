package de.swfdtf.web.desk;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.reflect.TypeToken;
import de.swfdtf.web.sub.de.swfdtf.core.ProjectDescriptorJson;

import java.io.IOException;
import java.io.Reader;
import java.io.StringWriter;
import java.lang.reflect.Type;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.AbstractExecutorService;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;

/** Ziele der beim Bauen umgeschriebenen Aufrufe ({@code build.DesktopWebPlugin}). */
public final class Compat {

    private Compat() {
    }

    /** Records sind im Browser gewöhnliche Klassen. */
    public static boolean isRecord(Class<?> type) {
        return false;
    }

    /** {@code java.text.Bidi} läuft im Browser nicht: rechtsläufige Schrift wird noch nicht umsortiert. */
    public static boolean requiresBidi(char[] text, int start, int limit) {
        return false;
    }

    /** Nur für Fehlertexte; anonyme Klassen gelten als gewöhnliche. */
    public static boolean isAnonymousClass(Class<?> type) {
        return false;
    }

    /** Es gibt keine virtuellen Fäden. */
    public static boolean isVirtual(Thread thread) {
        return false;
    }

    /** Ohne Wirkung. */
    public static void onSpinWait() {
        Thread.yield();
    }

    /** Wie {@code Matcher.appendReplacement} für {@link StringBuilder}. */
    public static Matcher appendReplacement(Matcher matcher, StringBuilder target, String replacement) {
        StringBuffer buffer = new StringBuffer();
        matcher.appendReplacement(buffer, replacement);
        target.append(buffer);
        return matcher;
    }

    /** Wie {@code Matcher.appendTail} für {@link StringBuilder}. */
    public static StringBuilder appendTail(Matcher matcher, StringBuilder target) {
        StringBuffer buffer = new StringBuffer();
        matcher.appendTail(buffer);
        return target.append(buffer);
    }

    /** Ersatz für {@code ConcurrentHashMap.newKeySet}. */
    public static Set<Object> newKeySet() {
        return Collections.newSetFromMap(new ConcurrentHashMap<>());
    }

    /** Vorgeladen wird im Browser nichts. */
    public static Object join(CompletableFuture<?> future) {
        return null;
    }

    /** Wie {@code Files.createDirectories}; TeaVM wirft bei vorhandenen Ordnern. */
    public static Path createDirectories(Path directory, FileAttribute<?>[] attributes) {
        directory.toFile().mkdirs();
        return directory;
    }

    /** Wie {@code Files.readString}. */
    public static String readString(Path path) throws IOException {
        return readString(path, StandardCharsets.UTF_8);
    }

    /** Wie {@code Files.readString}. */
    public static String readString(Path path, Charset charset) throws IOException {
        return new String(Files.readAllBytes(path), charset);
    }

    /** Threadpools laufen im Browser sofort im aufrufenden Faden. */
    public static ExecutorService pool(int threads, ThreadFactory factory) {
        return new Direct();
    }

    private static final class Direct extends AbstractExecutorService {
        private boolean closed;

        @Override
        public void execute(Runnable command) {
            command.run();
        }

        @Override
        public void shutdown() {
            closed = true;
        }

        @Override
        public List<Runnable> shutdownNow() {
            closed = true;
            return List.of();
        }

        @Override
        public boolean isShutdown() {
            return closed;
        }

        @Override
        public boolean isTerminated() {
            return closed;
        }

        @Override
        public boolean awaitTermination(long timeout, TimeUnit unit) {
            return true;
        }
    }

    /** Gespeichertes JSON bleibt vorerst ungelesen (Reader). */
    public static Object unreadable(Gson gson, Reader reader, Class<?> type) {
        return null;
    }

    /** Wie oben, generischer Typ. */
    public static Object unreadable(Gson gson, Reader reader, Type type) {
        return null;
    }

    /** Wie oben, Text. */
    public static Object unreadable(Gson gson, String json, Class<?> type) {
        return null;
    }

    /** Wie oben, Text und generischer Typ. */
    public static Object unreadable(Gson gson, String json, Type type) {
        return null;
    }

    /** Wie oben, {@code TypeToken}. */
    public static Object unreadable(Gson gson, Reader reader, TypeToken<?> type) {
        return null;
    }

    /** Wie oben, Text und {@code TypeToken}. */
    public static Object unreadable(Gson gson, String json, TypeToken<?> type) {
        return null;
    }

    /** Wie oben, aus dem Baummodell. */
    public static Object unreadable(Gson gson, JsonElement json, Class<?> type) {
        return null;
    }

    /** Wie oben, Baummodell und generischer Typ. */
    public static Object unreadable(Gson gson, JsonElement json, Type type) {
        return null;
    }

    /** Wie oben, Baummodell und {@code TypeToken}. */
    public static Object unreadable(Gson gson, JsonElement json, TypeToken<?> type) {
        return null;
    }

    /** {@code project.vjava.json} ohne Gson-Reflexion. */
    public static Object descriptor(Gson gson, Reader reader, Class<?> type) throws IOException {
        StringWriter text = new StringWriter();
        char[] chunk = new char[4096];
        for (int read = reader.read(chunk); read >= 0; read = reader.read(chunk)) {
            text.write(chunk, 0, read);
        }
        return ProjectDescriptorJson.read(gson, text.toString());
    }
}

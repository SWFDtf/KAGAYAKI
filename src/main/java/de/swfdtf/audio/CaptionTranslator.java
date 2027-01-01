package de.swfdtf.audio;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

/**
 * Asynchrone Übersetzung eingehender Untertitel ({@code #2180}). Der Aufrufer kehrt sofort zurück; Ergebnisse
 * laufen über den gewählten Executor, bei Fehlern bleibt der Originaltext.
 */
public final class CaptionTranslator {

    /** Plugin-Schnittstelle eines Übersetzungsdienstes. */
    @FunctionalInterface
    public interface Provider {

        /**
         * Übersetzt blockierend; wird nie auf dem Render-Thread aufgerufen.
         *
         * @param text     Original
         * @param language Zielsprache, z. B. {@code de}
         * @return Übersetzung
         */
        String translate(String text, String language);
    }

    private final Provider provider;
    private final Executor executor;

    /**
     * Erzeugt den Hook.
     *
     * @param provider Dienst
     * @param executor Hintergrund-Ausführung
     */
    public CaptionTranslator(Provider provider, Executor executor) {
        this.provider = provider;
        this.executor = executor;
    }

    /**
     * Übersetzt einen Untertitel.
     *
     * @param text     Original
     * @param language Zielsprache
     * @param sink     erhält Übersetzung oder Original, auf dem Executor
     * @return erledigt, wenn {@code sink} gelaufen ist
     */
    public CompletableFuture<Void> submit(String text, String language, Consumer<String> sink) {
        return CompletableFuture.supplyAsync(() -> provider.translate(text, language), executor)
                .exceptionally(error -> text)
                .thenAccept(sink);
    }
}

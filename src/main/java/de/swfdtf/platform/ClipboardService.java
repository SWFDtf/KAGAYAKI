package de.swfdtf.platform;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * Asynchrone Sicht auf die Plattform-Zwischenablage ({@code #5504}).
 *
 * <p>Die Signaturen sind asynchron, weil die Web-Clipboard-API es ist. Auf dem Desktop läuft der Zugriff über
 * den übergebenen Executor (bei GLFW: der Haupt-Thread). Im Web-Build übernimmt
 * {@code web.platform.WebClipboard} diese Aufgabe, in den App-Hüllen über {@code window.KagayakiHost}.</p>
 */
public final class ClipboardService {

    private final PlatformClipboard clipboard;
    private final Executor executor;

    /**
     * Erzeugt den Dienst.
     *
     * @param clipboard Backend
     * @param executor  Thread, auf dem das Backend benutzt werden darf
     */
    public ClipboardService(PlatformClipboard clipboard, Executor executor) {
        this.clipboard = clipboard;
        this.executor = executor;
    }

    /**
     * Kopiert Text.
     *
     * @param text Inhalt
     * @return abgeschlossen, sobald der Text abgelegt ist
     */
    public CompletableFuture<Void> copy(String text) {
        return CompletableFuture.runAsync(() -> clipboard.setText(text), executor);
    }

    /**
     * Liest Text.
     *
     * @return Text oder leer
     */
    public CompletableFuture<Optional<String>> paste() {
        return CompletableFuture.supplyAsync(clipboard::getText, executor);
    }
}

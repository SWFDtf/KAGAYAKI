package de.swfdtf.platform;

import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Headless Referenz-Zwischenablage ({@code #5422}). Eine native Anbindung (GLFW {@code glfwSetClipboardString},
 * {@code navigator.clipboard}, {@code UIPasteboard}, {@code ClipboardManager}) implementiert
 * {@link PlatformClipboard} direkt.
 */
public final class InMemoryPlatformClipboard implements PlatformClipboard {

    private final AtomicReference<String> text = new AtomicReference<>();

    /** Erzeugt eine leere Zwischenablage. */
    public InMemoryPlatformClipboard() {
    }

    @Override
    public Optional<String> getText() {
        return Optional.ofNullable(text.get());
    }

    @Override
    public void setText(String value) {
        text.set(Objects.requireNonNull(value, "text"));
    }
}

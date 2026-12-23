package de.swfdtf.core;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Wechselt das {@link RenderDevice} einer laufenden Szene ohne Neustart ({@code #5613}, Prototyp). Alle über den
 * Umschalter erzeugten Targets werden auf dem neuen Gerät neu aufgebaut und ihr Inhalt übernommen. Der Szenenzustand
 * selbst liegt außerhalb des Geräts und bleibt unberührt. Ein Vulkan-Backend gibt es noch nicht.
 */
public final class RenderBackendSwitcher {

    private final Consumer<RenderDevice> release;
    private final Map<String, RenderTarget> targets = new LinkedHashMap<>();
    private RenderDevice device;

    /**
     * Erzeugt den Umschalter.
     *
     * @param initial erstes Gerät
     * @param release gibt die nativen Ressourcen eines abgelösten Geräts frei
     */
    public RenderBackendSwitcher(RenderDevice initial, Consumer<RenderDevice> release) {
        this.device = Objects.requireNonNull(initial, "initial");
        this.release = Objects.requireNonNull(release, "release");
    }

    /**
     * Aktives Gerät.
     *
     * @return Gerät
     */
    public RenderDevice device() {
        return device;
    }

    /**
     * Legt ein benanntes Target an.
     *
     * @param name   Name
     * @param width  Breite
     * @param height Höhe
     * @param format Format
     */
    public void createTarget(String name, int width, int height, RenderTargetFormat format) {
        targets.put(Objects.requireNonNull(name, "name"), device.createRenderTarget(width, height, format));
    }

    /**
     * Liefert das aktuelle Target; nach einem Wechsel ist es ein neues Objekt.
     *
     * @param name Name
     * @return Target
     * @throws IllegalArgumentException bei unbekanntem Namen
     */
    public RenderTarget target(String name) {
        RenderTarget target = targets.get(name);
        if (target == null) {
            throw new IllegalArgumentException("Unbekanntes Target: " + name);
        }
        return target;
    }

    /**
     * Führt Befehle auf einem benannten Target aus.
     *
     * @param name     Target
     * @param commands Befehle
     */
    public void submit(String name, RenderCommandBuffer commands) {
        device.submit(commands, target(name));
    }

    /**
     * Wechselt das Gerät. Scheitert der Aufbau, bleibt das alte Gerät unverändert aktiv.
     *
     * @param factory erzeugt das neue Gerät
     */
    public void switchTo(Supplier<? extends RenderDevice> factory) {
        RenderDevice next = Objects.requireNonNull(factory.get(), "device");
        Map<String, RenderTarget> rebuilt = new LinkedHashMap<>();
        try {
            targets.forEach((name, old) -> {
                RenderTarget fresh = next.createRenderTarget(old.width(), old.height(), old.format());
                System.arraycopy(old.raw(), 0, fresh.raw(), 0, old.raw().length);
                rebuilt.put(name, fresh);
            });
        } catch (RuntimeException e) {
            release.accept(next);
            throw e;
        }
        targets.putAll(rebuilt);
        RenderDevice previous = device;
        device = next;
        release.accept(previous);
    }
}

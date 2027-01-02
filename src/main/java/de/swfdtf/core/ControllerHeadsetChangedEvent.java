package de.swfdtf.core;

/**
 * Headset am Controller an- oder abgesteckt ({@code #2584}).
 *
 * @param plugged angesteckt
 */
public record ControllerHeadsetChangedEvent(boolean plugged) implements EngineEvent {
}

package de.swfdtf.core.api;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Markiert eine öffentliche Methode mit genau einem Record-Parameter als Empfänger von IPC-Ereignissen des
 * {@link PluginEventBus} ({@code #2848}). Das Thema ist der einfache Name des Parameter-Records
 * (z. B. {@code QuestCompletedEvent}); Sender und Empfänger brauchen keine gemeinsame Klasse, nur gleich benannte
 * Records mit kompatiblen Komponenten.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface PluginEventListener {
}

package de.swfdtf.core;

import java.util.function.Consumer;

/**
 * Gemeinsamer Vertrag für begrenzte, lock-freie Ringpuffer ohne {@code synchronized}-Blöcke ({@code #3433}).
 *
 * <p>Implementierungen trennen Producer- und Consumer-Indizes über Cache-Line-Padding (128 Byte für
 * x86-64 und Apple Silicon), um False Sharing zwischen Audio-, Input- und Render-Threads auszuschließen.</p>
 *
 * @param <E> Elementtyp (nicht {@code null})
 */
public interface LockFreeRingBuffer<E> {

    /**
     * Fügt ein Element ein, sofern Kapazität frei ist.
     *
     * @param element einzufügendes Element (nicht {@code null})
     * @return {@code true} bei Erfolg, {@code false} wenn der Ringpuffer voll ist
     * @throws NullPointerException wenn {@code element} {@code null} ist
     */
    boolean offer(E element);

    /**
     * Entnimmt das älteste Element in FIFO-Reihenfolge.
     *
     * @return ältestes Element oder {@code null}, wenn der Ringpuffer leer ist
     */
    E poll();

    /**
     * Liest das älteste Element, ohne es zu entnehmen.
     *
     * @return ältestes Element oder {@code null}, wenn der Ringpuffer leer ist
     */
    E peek();

    /**
     * Entnimmt bis zu {@code limit} vorliegende Elemente und übergibt sie an {@code consumer}.
     *
     * @param consumer Empfänger der Elemente
     * @param limit    maximale Anzahl zu entnehmender Elemente (&gt;= 0)
     * @return Anzahl tatsächlich übergebener Elemente
     * @throws NullPointerException     wenn {@code consumer} {@code null} ist
     * @throws IllegalArgumentException wenn {@code limit < 0}
     */
    int drain(Consumer<? super E> consumer, int limit);

    /**
     * Liefert die feste Nutzkapazität des Ringpuffers in Elementen (Zweierpotenz).
     *
     * @return Kapazität
     */
    int capacity();

    /**
     * Liefert die aktuelle (unter Nebenläufigkeit näherungsweise) Elementanzahl.
     *
     * @return Anzahl gespeicherter Elemente in {@code [0, capacity()]}
     */
    int size();

    /**
     * Prüft, ob der Ringpuffer leer ist.
     *
     * @return {@code true}, wenn aktuell keine Elemente vorliegen
     */
    boolean isEmpty();
}

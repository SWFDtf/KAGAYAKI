package de.swfdtf.state;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Objects;

/**
 * Unveränderlicher, inhaltsadressierter Story-Checkpoint im {@link MerkleTimelineDag} ({@code #2224}).
 *
 * <p>Die Knoten-ID ist der {@code BLAKE3}-Hash über Payload-Hash, Eltern-Links (in gegebener Reihenfolge)
 * und die Choice-Edge-Metadaten. Zwei Knoten mit identischem Inhalt und identischer Herkunft sind daher
 * derselbe Knoten.</p>
 *
 * @param id          Inhaltsadresse des Knotens
 * @param payloadHash Inhaltsadresse des Spielzustands-Payloads
 * @param parents     Eltern-Knoten (leer für die Wurzel, zwei oder mehr für Merges)
 * @param edge        Choice-Kante, über die der Knoten erreicht wurde
 */
public record TimelineNode(ContentHash id, ContentHash payloadHash, List<ContentHash> parents, ChoiceEdge edge) {

    /**
     * Validiert und kopiert die Eltern-Liste.
     *
     * @param id          Inhaltsadresse des Knotens
     * @param payloadHash Inhaltsadresse des Payloads
     * @param parents     Eltern-Knoten
     * @param edge        Choice-Kante
     */
    public TimelineNode {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(payloadHash, "payloadHash");
        parents = List.copyOf(parents);
        Objects.requireNonNull(edge, "edge");
    }

    /**
     * Erzeugt einen Knoten und berechnet dessen Inhaltsadresse.
     *
     * @param payloadHash Payload-Hash
     * @param parents     Eltern-Knoten
     * @param edge        Choice-Kante
     * @return neuer Knoten
     */
    public static TimelineNode create(ContentHash payloadHash, List<ContentHash> parents, ChoiceEdge edge) {
        return new TimelineNode(computeId(payloadHash, parents, edge), payloadHash, parents, edge);
    }

    /**
     * Berechnet die kanonische Knoten-ID.
     *
     * @param payloadHash Payload-Hash
     * @param parents     Eltern-Knoten
     * @param edge        Choice-Kante
     * @return BLAKE3-Inhaltsadresse
     */
    public static ContentHash computeId(ContentHash payloadHash, List<ContentHash> parents, ChoiceEdge edge) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream(128);
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeBytes("KTN1");
            out.write(payloadHash.toBytes());
            out.writeInt(parents.size());
            for (ContentHash parent : parents) {
                out.write(parent.toBytes());
            }
            out.writeUTF(edge.choiceId());
            out.writeInt(edge.optionIndex());
            out.writeUTF(edge.label());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return ContentHash.of(bytes.toByteArray());
    }

    /**
     * Metadaten der Auswahl-Kante, über die ein Checkpoint erreicht wurde.
     *
     * @param choiceId    ID des Auswahlmenüs (leer, wenn keine Auswahl)
     * @param optionIndex gewählter Index ({@code -1}, wenn keine Auswahl)
     * @param label       freie Beschreibung (z. B. Label/Kapitel)
     */
    public record ChoiceEdge(String choiceId, int optionIndex, String label) {

        /**
         * Validiert die Kante.
         *
         * @param choiceId    ID des Auswahlmenüs
         * @param optionIndex gewählter Index
         * @param label       Beschreibung
         */
        public ChoiceEdge {
            Objects.requireNonNull(choiceId, "choiceId");
            Objects.requireNonNull(label, "label");
            if (optionIndex < -1) {
                throw new IllegalArgumentException("optionIndex muss >= -1 sein: " + optionIndex);
            }
        }

        /**
         * Kante ohne Auswahl (Wurzel, linearer Fortschritt oder Merge).
         *
         * @param label Beschreibung
         * @return Kante ohne Auswahl
         */
        public static ChoiceEdge none(String label) {
            return new ChoiceEdge("", -1, label);
        }
    }
}

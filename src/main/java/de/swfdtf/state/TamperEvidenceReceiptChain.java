package de.swfdtf.state;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

/** Hash chain over local checkpoints: every receipt includes the one before ({@code #2333}). */
public final class TamperEvidenceReceiptChain {

    /**
     * One link.
     *
     * @param index    position, from 0
     * @param saveHash hash of the checkpoint
     * @param hash     hash over previous link, position and checkpoint
     */
    public record Receipt(long index, ContentHash saveHash, ContentHash hash) {
    }

    private final List<Receipt> receipts = new ArrayList<>();

    /** Creates an empty chain. */
    public TamperEvidenceReceiptChain() {
    }

    /**
     * Appends a checkpoint.
     *
     * @param save bytes of the checkpoint
     * @return receipt; keep the newest one elsewhere to detect a rewritten or shortened chain
     */
    public Receipt append(byte[] save) {
        ContentHash saveHash = ContentHash.of(save);
        ContentHash previous = receipts.isEmpty() ? null : receipts.get(receipts.size() - 1).hash();
        Receipt receipt = new Receipt(receipts.size(), saveHash, link(previous, receipts.size(), saveHash));
        receipts.add(receipt);
        return receipt;
    }

    /**
     * All links.
     *
     * @return copy
     */
    public List<Receipt> receipts() {
        return List.copyOf(receipts);
    }

    /**
     * Checks a stored chain.
     *
     * @param chain links in order
     * @param head  expected newest hash
     * @return {@code true} if nothing was inserted, removed or changed
     */
    public static boolean verify(List<Receipt> chain, ContentHash head) {
        ContentHash previous = null;
        for (int i = 0; i < chain.size(); i++) {
            Receipt receipt = chain.get(i);
            if (receipt.index() != i || !receipt.hash().equals(link(previous, i, receipt.saveHash()))) {
                return false;
            }
            previous = receipt.hash();
        }
        return previous != null && previous.equals(head);
    }

    private static ContentHash link(ContentHash previous, long index, ContentHash saveHash) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        if (previous != null) {
            bytes.writeBytes(previous.toBytes());
        }
        bytes.writeBytes(ByteBuffer.allocate(Long.BYTES).putLong(index).array());
        bytes.writeBytes(saveHash.toBytes());
        return ContentHash.of(bytes.toByteArray());
    }
}

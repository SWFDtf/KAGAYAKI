package de.swfdtf.assets;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;

/** Testhilfe: umhüllt einen Importer und zählt die tatsächlichen Läufe. */
final class CountingImporter implements AssetImporter {

    private final AssetImporter delegate;
    private final AtomicInteger runs = new AtomicInteger();

    CountingImporter(AssetImporter delegate) {
        this.delegate = delegate;
    }

    int runs() {
        return runs.get();
    }

    @Override
    public String id() {
        return delegate.id();
    }

    @Override
    public int version() {
        return delegate.version();
    }

    @Override
    public void importAsset(byte[] source, ImportSettings settings, ImportContext context) {
        runs.incrementAndGet();
        delegate.importAsset(source, settings, context);
    }

    /** Erzeugt ein kleines binäres PPM (P6) mit {@code seed}-abhängigen Pixeln. */
    static byte[] ppm(int width, int height, int seed) {
        byte[] header = ("P6\n" + width + " " + height + "\n255\n").getBytes(StandardCharsets.US_ASCII);
        byte[] data = new byte[header.length + width * height * 3];
        System.arraycopy(header, 0, data, 0, header.length);
        for (int i = header.length; i < data.length; i++) {
            data[i] = (byte) (seed * 31 + i * 7);
        }
        return data;
    }
}

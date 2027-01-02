package de.swfdtf.state;

import java.nio.ByteBuffer;

/** Example plugin for {@link StateCodecProvider}, found through {@code META-INF/services}. */
public final class HexGridCodecExample implements StateCodecProvider<HexGridCodecExample.Hex> {

    record Hex(int q, int r) {
    }

    @Override
    public Class<Hex> type() {
        return Hex.class;
    }

    @Override
    public String typeTag() {
        return "example:hex";
    }

    @Override
    public StateCodec<Hex> codec() {
        return new StateCodec<>() {
            @Override
            public byte[] encode(Hex value) {
                return ByteBuffer.allocate(8).putInt(value.q()).putInt(value.r()).array();
            }

            @Override
            public Hex decode(byte[] data) {
                ByteBuffer in = ByteBuffer.wrap(data);
                return new Hex(in.getInt(), in.getInt());
            }
        };
    }
}

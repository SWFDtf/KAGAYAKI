package de.swfdtf.web.simd;

import java.io.ByteArrayOutputStream;

/**
 * Erzeugt das WebAssembly-SIMD-Modul des Mixer-Kerns ({@code #5518}) als Bytefolge; ohne externen Assembler.
 *
 * <p>Exporte: {@code memory} (64 Seiten) und {@code mix(src, left, right, frames, frac, step, gainL, gainR)}.
 * {@code mix} liest die Mono-Quelle ab Byteadresse {@code src} an den Positionen {@code frac + i * step}
 * (linear interpoliert), wendet die Kanalpegel an und addiert auf die beiden Ausgabepuffer (f32, planar).
 * {@code frames} muss ein Vielfaches von 4 sein.</p>
 */
public final class SimdMixerModule {

    private static final int I32 = 0x7F;
    private static final int F32 = 0x7D;
    private static final int V128 = 0x7B;

    // Parameter und lokale Variablen von mix.
    private static final int SRC = 0;
    private static final int LEFT = 1;
    private static final int RIGHT = 2;
    private static final int FRAMES = 3;
    private static final int FRAC = 4;
    private static final int STEP = 5;
    private static final int GAIN_L = 6;
    private static final int GAIN_R = 7;
    private static final int I = 8;
    private static final int INDEX = 9;
    private static final int PHASE = 10;
    private static final int ADDR = 11;
    private static final int S0 = 12;
    private static final int S1 = 13;
    private static final int SAMPLE = 14;

    private final ByteArrayOutputStream code = new ByteArrayOutputStream();

    private SimdMixerModule() {
    }

    /**
     * Baut das Modul.
     *
     * @return gültiges WebAssembly-Binärmodul
     */
    public static byte[] bytes() {
        SimdMixerModule function = new SimdMixerModule();
        function.body();
        ByteArrayOutputStream module = new ByteArrayOutputStream();
        put(module, 0x00, 0x61, 0x73, 0x6D, 0x01, 0x00, 0x00, 0x00);
        section(module, 1, 1, 0x60, 8, I32, I32, I32, I32, F32, F32, F32, F32, 0);
        section(module, 3, 1, 0);
        section(module, 5, 1, 0x00, 64);
        section(module, 7, 2, 6, 'm', 'e', 'm', 'o', 'r', 'y', 0x02, 0, 3, 'm', 'i', 'x', 0x00, 0);
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        put(body, 3, 1, I32, 4, V128, 2, V128);
        byte[] instructions = function.code.toByteArray();
        body.write(instructions, 0, instructions.length);
        ByteArrayOutputStream codeSection = new ByteArrayOutputStream();
        put(codeSection, 1);
        leb(codeSection, body.size());
        byte[] content = body.toByteArray();
        codeSection.write(content, 0, content.length);
        module.write(10);
        leb(module, codeSection.size());
        byte[] all = codeSection.toByteArray();
        module.write(all, 0, all.length);
        return module.toByteArray();
    }

    private void body() {
        // index = (0,1,2,3)
        op(0xFD, 0x0C);
        for (int lane = 0; lane < 4; lane++) {
            put(code, lane, 0, 0, 0);
        }
        set(INDEX);
        op(0x03, 0x40); // loop
        // phase = frac + float(index) * step
        get(INDEX);
        simd(250); // f32x4.convert_i32x4_s
        get(STEP);
        simd(19); // f32x4.splat
        simd(230); // f32x4.mul
        get(FRAC);
        simd(19);
        simd(228); // f32x4.add
        set(PHASE);
        // addr = src + trunc(phase) * 4
        get(PHASE);
        simd(248); // i32x4.trunc_sat_f32x4_s
        op(0x41, 2);
        simd(171); // i32x4.shl
        get(SRC);
        simd(17); // i32x4.splat
        simd(174); // i32x4.add
        set(ADDR);
        for (int lane = 0; lane < 4; lane++) {
            loadLane(S0, lane, 0);
            loadLane(S1, lane, 4);
        }
        // sample = s0 + (s1 - s0) * (phase - float(trunc(phase)))
        get(S0);
        get(S1);
        get(S0);
        simd(229); // f32x4.sub
        get(PHASE);
        get(PHASE);
        simd(248);
        simd(250);
        simd(229);
        simd(230);
        simd(228);
        set(SAMPLE);
        accumulate(LEFT, GAIN_L);
        accumulate(RIGHT, GAIN_R);
        // index += 4; i += 4; br_if i < frames
        get(INDEX);
        op(0xFD, 0x0C);
        for (int lane = 0; lane < 4; lane++) {
            put(code, 4, 0, 0, 0);
        }
        simd(174);
        set(INDEX);
        get(I);
        op(0x41, 4, 0x6A);
        op(0x22, I); // local.tee
        get(FRAMES);
        op(0x48, 0x0D, 0); // i32.lt_s, br_if 0
        op(0x0B, 0x0B);
    }

    private void loadLane(int target, int lane, int offset) {
        get(ADDR);
        simd(27); // i32x4.extract_lane
        put(code, lane);
        get(target);
        simd(86); // v128.load32_lane
        put(code, 2, offset, lane);
        set(target);
    }

    private void accumulate(int out, int gain) {
        outputAddress(out);
        outputAddress(out);
        simd(0); // v128.load
        put(code, 4, 0);
        get(SAMPLE);
        get(gain);
        simd(19);
        simd(230);
        simd(228);
        simd(11); // v128.store
        put(code, 4, 0);
    }

    private void outputAddress(int out) {
        get(out);
        get(I);
        op(0x41, 2, 0x74, 0x6A); // i32.const 2, i32.shl, i32.add
    }

    private void get(int local) {
        op(0x20, local);
    }

    private void set(int local) {
        op(0x21, local);
    }

    private void simd(int opcode) {
        code.write(0xFD);
        leb(code, opcode);
    }

    private void op(int... values) {
        put(code, values);
    }

    private static void put(ByteArrayOutputStream out, int... values) {
        for (int value : values) {
            out.write(value);
        }
    }

    private static void section(ByteArrayOutputStream out, int id, int... content) {
        out.write(id);
        leb(out, content.length);
        put(out, content);
    }

    private static void leb(ByteArrayOutputStream out, int value) {
        int rest = value;
        while (rest >= 0x80) {
            out.write(rest & 0x7F | 0x80);
            rest >>>= 7;
        }
        out.write(rest);
    }
}

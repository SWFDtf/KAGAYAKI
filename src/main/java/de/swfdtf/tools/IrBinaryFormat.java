package de.swfdtf.tools;

import de.swfdtf.tools.KagayakiIr.Anchor;
import de.swfdtf.tools.KagayakiIr.Block;
import de.swfdtf.tools.KagayakiIr.BoolConst;
import de.swfdtf.tools.KagayakiIr.Branch;
import de.swfdtf.tools.KagayakiIr.FloatConst;
import de.swfdtf.tools.KagayakiIr.Instruction;
import de.swfdtf.tools.KagayakiIr.IntConst;
import de.swfdtf.tools.KagayakiIr.Jump;
import de.swfdtf.tools.KagayakiIr.Opcode;
import de.swfdtf.tools.KagayakiIr.Operand;
import de.swfdtf.tools.KagayakiIr.PhiInput;
import de.swfdtf.tools.KagayakiIr.Return;
import de.swfdtf.tools.KagayakiIr.Terminator;
import de.swfdtf.tools.KagayakiIr.Type;
import de.swfdtf.tools.KagayakiIr.ValueRef;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.Deflater;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterInputStream;

/**
 * Binärformat für KIR-Module ({@code #5342}): Kopf {@code "KIRB"} plus Versionsbyte, danach Deflate-komprimierte
 * Nutzdaten mit Stringtabelle, Varint-Zahlen, relativen Wertreferenzen und Zeilendeltas. Struktur, Operanden und
 * Positionen liegen in getrennten Teilströmen, das komprimiert deutlich besser. Der Round-Trip ist
 * verlustfrei: {@code decode(encode(m)).equals(m)}. Für inkrementelle Builds und Remote-Caches: eine fremde Version
 * oder beschädigte Daten werfen {@link IrFormatException}, der Aufrufer baut dann neu.
 */
public final class IrBinaryFormat {

    /** Formatversion im Kopf. */
    public static final int VERSION = 1;

    private static final byte[] MAGIC = {'K', 'I', 'R', 'B'};
    /** Obergrenze der entpackten Größe (Schutz vor Dekompressionsbomben aus Remote-Caches). */
    private static final int MAX_PAYLOAD = 64 << 20;

    private IrBinaryFormat() {
    }

    /** Ungültige oder inkompatible Binärdaten. */
    public static final class IrFormatException extends RuntimeException {

        private static final long serialVersionUID = 1L;

        /**
         * Erzeugt die Ausnahme.
         *
         * @param message Beschreibung
         */
        public IrFormatException(String message) {
            super(message);
        }
    }

    /**
     * Kodiert ein Modul.
     *
     * @param module Modul
     * @return Binärdaten
     * @throws IllegalArgumentException wenn eine Instruktion ohne {@code call}/{@code builtin} einen Namen trägt
     */
    public static byte[] encode(KagayakiIr.Module module) {
        Writer body = new Writer(module.sourceFile());
        body.module(module);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.writeBytes(MAGIC);
        out.write(VERSION);
        Deflater deflater = new Deflater(Deflater.BEST_COMPRESSION, true);
        try (DeflaterOutputStream zip = new DeflaterOutputStream(out, deflater)) {
            DataOutputStream table = new DataOutputStream(zip);
            Writer.varint(table, body.strings.size());
            for (String s : body.strings.keySet()) {
                table.writeUTF(s);
            }
            for (ByteArrayOutputStream part : List.of(body.operands, body.anchors)) {
                Writer.varint(table, part.size());
                part.writeTo(zip);
            }
            body.bytes.writeTo(zip);
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        } finally {
            deflater.end();
        }
        return out.toByteArray();
    }

    /**
     * Dekodiert ein Modul.
     *
     * @param data Binärdaten aus {@link #encode}
     * @return Modul
     * @throws IrFormatException bei falschem Kopf, fremder Version oder beschädigten Daten
     */
    public static KagayakiIr.Module decode(byte[] data) {
        if (data.length < MAGIC.length + 1 || !Arrays.equals(data, 0, MAGIC.length, MAGIC, 0, MAGIC.length)) {
            throw new IrFormatException("Keine KIR-Binärdatei");
        }
        if (data[MAGIC.length] != VERSION) {
            throw new IrFormatException("Nicht unterstützte KIR-Binärversion " + data[MAGIC.length]);
        }
        java.util.zip.Inflater inflater = new java.util.zip.Inflater(true);
        try (InflaterInputStream zip = new InflaterInputStream(
                new ByteArrayInputStream(data, MAGIC.length + 1, data.length - MAGIC.length - 1), inflater)) {
            byte[] payload = zip.readNBytes(MAX_PAYLOAD + 1);
            if (payload.length > MAX_PAYLOAD) {
                throw new IrFormatException("KIR-Binärdaten zu groß");
            }
            return new Reader(payload).module();
        } catch (IOException | IndexOutOfBoundsException ex) {
            throw new IrFormatException("KIR-Binärdaten beschädigt: " + ex);
        } finally {
            inflater.end();
        }
    }

    private static final class Writer {
        private final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        private final ByteArrayOutputStream operands = new ByteArrayOutputStream();
        private final ByteArrayOutputStream anchors = new ByteArrayOutputStream();
        private final DataOutputStream structure = new DataOutputStream(bytes);
        private final DataOutputStream operandOut = new DataOutputStream(operands);
        private final DataOutputStream anchorOut = new DataOutputStream(anchors);
        /** Aktueller Teilstrom. */
        private DataOutputStream out = structure;
        private final Map<String, Integer> strings = new LinkedHashMap<>();
        private final String moduleFile;
        private int line;
        private int value;
        private int previousBlock;
        private int block;

        Writer(String moduleFile) {
            this.moduleFile = moduleFile;
        }

        static void varint(DataOutputStream out, long v) throws IOException {
            long rest = v;
            while ((rest & ~0x7FL) != 0) {
                out.writeByte((int) (rest & 0x7F) | 0x80);
                rest >>>= 7;
            }
            out.writeByte((int) rest);
        }

        private void u(long v) {
            try {
                varint(out, v);
            } catch (IOException ex) {
                throw new UncheckedIOException(ex);
            }
        }

        private void s(long v) {
            u((v << 1) ^ (v >> 63));
        }

        private void string(String s) {
            u(s == null ? 0 : strings.computeIfAbsent(s, k -> strings.size()) + 1);
        }

        void module(KagayakiIr.Module m) {
            string(m.name());
            string(m.sourceFile());
            u(m.functions().size());
            for (KagayakiIr.Function f : m.functions()) {
                string(f.name());
                u(f.params().size());
                for (KagayakiIr.Param p : f.params()) {
                    s(p.id());
                    u(p.type().ordinal());
                    value = p.id();
                }
                u(f.returnType().ordinal());
                anchor(f.anchor());
                u(f.blocks().size());
                previousBlock = -1;
                for (Block b : f.blocks()) {
                    block(b);
                }
            }
        }

        private void block(Block b) {
            s((long) b.id() - previousBlock - 1);
            previousBlock = b.id();
            block = b.id();
            u(b.predecessors().size());
            b.predecessors().forEach(p -> s((long) p - block));
            u(b.instructions().size());
            for (Instruction in : b.instructions()) {
                boolean named = in.opcode() == Opcode.CALL || in.opcode() == Opcode.BUILTIN;
                if (!named && in.callee() != null) {
                    throw new IllegalArgumentException("Name an " + in.opcode().mnemonic() + " nicht kodierbar");
                }
                // Kopfbyte: Opcode (4 Bit), Typ (2 Bit), "nächste Wertnummer", "feste Operandenzahl".
                boolean next = in.result() == value + 1;
                boolean fixed = in.opcode() == Opcode.PHI
                        ? in.operands().isEmpty()
                                && in.incoming().stream().map(PhiInput::block).toList().equals(b.predecessors())
                        : in.operands().size() == in.opcode().arity() && in.incoming().isEmpty();
                u(in.opcode().ordinal() | in.type().ordinal() << 4 | (next ? 0x40 : 0) | (fixed ? 0x80 : 0));
                if (!next) {
                    s((long) in.result() - value - 1);
                }
                value = in.result();
                if (named) {
                    string(in.callee());
                }
                if (!fixed) {
                    u(in.operands().size());
                }
                in.operands().forEach(this::operand);
                if (!fixed) {
                    u(in.incoming().size());
                }
                for (PhiInput pi : in.incoming()) {
                    if (!fixed) {
                        s(pi.block());
                    }
                    operand(pi.value());
                }
                anchor(in.anchor());
            }
            terminator(b.terminator());
        }

        private void terminator(Terminator t) {
            switch (t) {
                case Jump j -> {
                    u(0);
                    s((long) j.target() - block);
                }
                case Branch b -> {
                    u(1);
                    operand(b.condition());
                    s((long) b.ifTrue() - block);
                    s((long) b.ifFalse() - block);
                }
                case Return r -> {
                    u(r.value() == null ? 3 : 2);
                    if (r.value() != null) {
                        operand(r.value());
                    }
                }
            }
            anchor(t.anchor());
        }

        private void operand(Operand o) {
            DataOutputStream outer = out;
            out = operandOut;
            value(o);
            out = outer;
        }

        private void value(Operand o) {
            switch (o) {
                case ValueRef v -> {
                    long delta = (long) value - v.id();
                    u(((delta << 1) ^ (delta >> 63)) << 3);
                }
                case IntConst c -> {
                    u(1);
                    s(c.value());
                }
                case FloatConst c -> {
                    u(2);
                    // Bytes gedreht: "runde" Werte haben hinten Nullen und werden so kurze Varints.
                    u(Long.reverseBytes(Double.doubleToRawLongBits(c.value())));
                }
                case BoolConst c -> u(c.value() ? 4 : 3);
            }
        }

        private void anchor(Anchor a) {
            DataOutputStream outer = out;
            out = anchorOut;
            position(a);
            out = outer;
        }

        private void position(Anchor a) {
            if (a == null) {
                u(0);
                return;
            }
            boolean same = a.file() != null && a.file().equals(moduleFile);
            long delta = (long) a.line() - line;
            u(((delta << 1) ^ (delta >> 63)) << 2 | (same ? 1 : 2));
            if (!same) {
                string(a.file());
            }
            line = a.line();
            s(a.column());
        }
    }

    private static final class Reader {
        private final DataInputStream structure;
        private DataInputStream operandIn;
        private DataInputStream anchorIn;
        /** Aktueller Teilstrom. */
        private DataInputStream in;
        private int previousBlock;
        private int block;
        private final List<String> strings = new ArrayList<>();
        private String moduleFile;
        private int line;
        private int value;

        Reader(byte[] payload) {
            structure = new DataInputStream(new ByteArrayInputStream(payload));
            in = structure;
        }

        private DataInputStream part() throws IOException {
            int length = count();
            byte[] part = in.readNBytes(length);
            if (part.length != length) {
                throw new IrFormatException("KIR-Binärdaten abgeschnitten");
            }
            return new DataInputStream(new ByteArrayInputStream(part));
        }

        private long u() throws IOException {
            long v = 0;
            for (int shift = 0; shift < 70; shift += 7) {
                int b = in.readUnsignedByte();
                v |= (long) (b & 0x7F) << shift;
                if (b < 0x80) {
                    return v;
                }
            }
            throw new IrFormatException("Zahl zu lang");
        }

        private long s() throws IOException {
            long v = u();
            return (v >>> 1) ^ -(v & 1);
        }

        private int i() throws IOException {
            return (int) s();
        }

        private int count() throws IOException {
            long n = u();
            if (n < 0 || n > MAX_PAYLOAD) {
                throw new IrFormatException("Ungültige Anzahl " + n);
            }
            return (int) n;
        }

        private String string() throws IOException {
            int index = count();
            return index == 0 ? null : strings.get(index - 1);
        }

        private <T extends Enum<T>> T constant(T[] values) throws IOException {
            return values[count()];
        }

        KagayakiIr.Module module() throws IOException {
            for (int n = count(); n > 0; n--) {
                strings.add(in.readUTF());
            }
            operandIn = part();
            anchorIn = part();
            String name = string();
            moduleFile = string();
            List<KagayakiIr.Function> functions = new ArrayList<>();
            for (int n = count(); n > 0; n--) {
                functions.add(function());
            }
            if (in.read() >= 0 || operandIn.read() >= 0 || anchorIn.read() >= 0) {
                throw new IrFormatException("Überzählige Daten");
            }
            return new KagayakiIr.Module(name, moduleFile, functions);
        }

        private KagayakiIr.Function function() throws IOException {
            String name = string();
            List<KagayakiIr.Param> params = new ArrayList<>();
            for (int n = count(); n > 0; n--) {
                value = i();
                params.add(new KagayakiIr.Param(value, constant(Type.values())));
            }
            Type ret = constant(Type.values());
            Anchor anchor = anchor();
            List<Block> blocks = new ArrayList<>();
            previousBlock = -1;
            for (int n = count(); n > 0; n--) {
                blocks.add(block());
            }
            return new KagayakiIr.Function(name, params, ret, anchor, blocks);
        }

        private Block block() throws IOException {
            int id = previousBlock + 1 + i();
            previousBlock = id;
            block = id;
            List<Integer> preds = new ArrayList<>();
            for (int n = count(); n > 0; n--) {
                preds.add(id + i());
            }
            List<Instruction> body = new ArrayList<>();
            for (int n = count(); n > 0; n--) {
                int head = count();
                Opcode op = Opcode.values()[head & 0x0F];
                Type type = Type.values()[head >> 4 & 0x03];
                value = value + 1 + ((head & 0x40) != 0 ? 0 : i());
                int result = value;
                String callee = op == Opcode.CALL || op == Opcode.BUILTIN ? string() : null;
                boolean fixed = (head & 0x80) != 0;
                List<Operand> operands = new ArrayList<>();
                for (int k = fixed ? Math.max(0, op.arity()) : count(); k > 0; k--) {
                    operands.add(operand());
                }
                List<PhiInput> incoming = new ArrayList<>();
                boolean fromPreds = fixed && op == Opcode.PHI;
                int phiInputs = fromPreds ? preds.size() : fixed ? 0 : count();
                for (int k = 0; k < phiInputs; k++) {
                    int from = fromPreds ? preds.get(k) : i();
                    incoming.add(new PhiInput(from, operand()));
                }
                body.add(new Instruction(result, type, op, callee, operands, incoming, anchor()));
            }
            return new Block(id, preds, body, terminator());
        }

        private Terminator terminator() throws IOException {
            int kind = count();
            switch (kind) {
                case 0 -> {
                    int target = block + i();
                    return new Jump(target, anchor());
                }
                case 1 -> {
                    Operand c = operand();
                    int ifTrue = block + i();
                    int ifFalse = block + i();
                    return new Branch(c, ifTrue, ifFalse, anchor());
                }
                case 2 -> {
                    Operand v = operand();
                    return new Return(v, anchor());
                }
                case 3 -> {
                    return new Return(null, anchor());
                }
                default -> throw new IrFormatException("Unbekannter Terminator " + kind);
            }
        }

        private Operand operand() throws IOException {
            DataInputStream outer = in;
            in = operandIn;
            Operand result = value();
            in = outer;
            return result;
        }

        private Operand value() throws IOException {
            long code = u();
            int kind = (int) (code & 0x07);
            long delta = (code >>> 4) ^ -(code >>> 3 & 1);
            return switch (kind) {
                case 0 -> new ValueRef((int) (value - delta));
                case 1 -> new IntConst(s());
                case 2 -> new FloatConst(Double.longBitsToDouble(Long.reverseBytes(u())));
                case 3, 4 -> new BoolConst(kind == 4);
                default -> throw new IrFormatException("Unbekannter Operand " + kind);
            };
        }

        private Anchor anchor() throws IOException {
            DataInputStream outer = in;
            in = anchorIn;
            Anchor result = position();
            in = outer;
            return result;
        }

        private Anchor position() throws IOException {
            long code = u();
            if (code == 0) {
                return null;
            }
            String file = (code & 0x03) == 1 ? moduleFile : string();
            line += (int) ((code >>> 3) ^ -(code >>> 2 & 1));
            return new Anchor(file, line, i());
        }
    }
}

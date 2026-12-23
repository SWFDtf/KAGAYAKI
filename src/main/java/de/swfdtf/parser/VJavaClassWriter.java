package de.swfdtf.parser;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Minimaler Class-File-Writer (JVM-Spezifikation Kap. 4, Version 65 = Java 21) für den vJava-Bytecode-Emitter
 * ({@code #1026}).
 *
 * <p>Die Class-File-API {@code java.lang.classfile} ist erst ab Java 24 final (in 22/23 Preview) und steht unter
 * Java 21 nicht zur Verfügung; externe Bibliotheken (ASM) sind ausgeschlossen. Dieser Writer deckt genau den
 * benötigten Umfang ab: Konstantenpool mit Deduplizierung ({@code Utf8}, {@code Class}, {@code NameAndType},
 * {@code Methodref}, {@code Long}, {@code Double}), öffentliche statische Methoden, {@code Code}-Attribut mit
 * Sprungmarken und 16-Bit-Offsets sowie {@code StackMapTable} aus {@code full_frame}-Einträgen mit leerem
 * Operandenstapel.</p>
 */
public final class VJavaClassWriter {

    /** Verifikationstyp {@code Integer} (auch boolean). */
    public static final int ITEM_INTEGER = 1;
    /** Verifikationstyp {@code Double}. */
    public static final int ITEM_DOUBLE = 3;
    /** Verifikationstyp {@code Long}. */
    public static final int ITEM_LONG = 4;

    /** Zugriffsflag {@code ACC_PUBLIC}. */
    public static final int ACC_PUBLIC = 0x0001;
    /** Zugriffsflag {@code ACC_STATIC}. */
    public static final int ACC_STATIC = 0x0008;
    /** Zugriffsflag {@code ACC_FINAL}. */
    public static final int ACC_FINAL = 0x0010;
    /** Zugriffsflag {@code ACC_SUPER}. */
    public static final int ACC_SUPER = 0x0020;

    private static final int CLASS_FILE_MAJOR_VERSION = 65;

    private final String internalName;
    private final List<byte[]> pool = new ArrayList<>();
    private final Map<String, Integer> poolIndex = new HashMap<>();
    private int poolCount = 1;
    private int sourceAttributeName;
    private int sourceFileIndex;
    private final List<MethodWriter> methods = new ArrayList<>();
    private final int thisClass;
    private final int superClass;

    /**
     * Erzeugt einen Writer für eine öffentliche finale Klasse mit Oberklasse {@code java.lang.Object}.
     *
     * @param internalName interner Klassenname, z. B. {@code vjava/gen/Module_main}
     */
    public VJavaClassWriter(String internalName) {
        this.internalName = internalName;
        this.thisClass = classRef(internalName);
        this.superClass = classRef("java/lang/Object");
    }

    /**
     * Liefert den internen Klassennamen.
     *
     * @return Name
     */
    public String internalName() {
        return internalName;
    }

    // ---- Konstantenpool ----

    private int add(String key, int slots, byte[] entry) {
        Integer existing = poolIndex.get(key);
        if (existing != null) {
            return existing;
        }
        int index = poolCount;
        pool.add(entry);
        poolCount += slots;
        poolIndex.put(key, index);
        return index;
    }

    /**
     * Fügt einen {@code CONSTANT_Utf8}-Eintrag hinzu.
     *
     * @param value Text
     * @return Pool-Index
     */
    public int utf8(String value) {
        return add("U" + value, 1, bytes(out -> {
            out.writeByte(1);
            out.writeUTF(value);
        }));
    }

    /**
     * Fügt einen {@code CONSTANT_String}-Eintrag hinzu ({@code #1170}, für {@code ldc}).
     *
     * @param value Text
     * @return Pool-Index
     */
    public int stringConstant(String value) {
        int text = utf8(value);
        return add("S" + value, 1, bytes(out -> {
            out.writeByte(8);
            out.writeShort(text);
        }));
    }

    /**
     * Fügt einen {@code CONSTANT_Class}-Eintrag hinzu.
     *
     * @param internal interner Name
     * @return Pool-Index
     */
    public int classRef(String internal) {
        int name = utf8(internal);
        return add("C" + internal, 1, bytes(out -> {
            out.writeByte(7);
            out.writeShort(name);
        }));
    }

    /**
     * Fügt einen {@code CONSTANT_Methodref}-Eintrag hinzu.
     *
     * @param owner      interner Name der Klasse
     * @param name       Methodenname
     * @param descriptor Methodendeskriptor
     * @return Pool-Index
     */
    public int methodRef(String owner, String name, String descriptor) {
        int cls = classRef(owner);
        int n = utf8(name);
        int d = utf8(descriptor);
        int nat = add("N" + name + ":" + descriptor, 1, bytes(out -> {
            out.writeByte(12);
            out.writeShort(n);
            out.writeShort(d);
        }));
        return add("M" + owner + "." + name + descriptor, 1, bytes(out -> {
            out.writeByte(10);
            out.writeShort(cls);
            out.writeShort(nat);
        }));
    }

    /**
     * Fügt einen {@code CONSTANT_Long}-Eintrag hinzu (belegt zwei Pool-Plätze).
     *
     * @param value Wert
     * @return Pool-Index
     */
    public int longConstant(long value) {
        return add("J" + value, 2, bytes(out -> {
            out.writeByte(5);
            out.writeLong(value);
        }));
    }

    /**
     * Fügt einen {@code CONSTANT_Double}-Eintrag hinzu (belegt zwei Pool-Plätze; Schlüssel über Rohbits).
     *
     * @param value Wert
     * @return Pool-Index
     */
    public int doubleConstant(double value) {
        long bits = Double.doubleToRawLongBits(value);
        return add("D" + bits, 2, bytes(out -> {
            out.writeByte(6);
            out.writeLong(bits);
        }));
    }

    @FunctionalInterface
    private interface Emitter {
        void write(DataOutputStream out) throws IOException;
    }

    private static byte[] bytes(Emitter e) {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bos)) {
            e.write(out);
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
        return bos.toByteArray();
    }

    // ---- Methoden ----

    /**
     * Beginnt eine neue Methode.
     *
     * @param access     Zugriffsflags
     * @param name       Name
     * @param descriptor Deskriptor
     * @return Methoden-Writer
     */
    public MethodWriter method(int access, String name, String descriptor) {
        MethodWriter mw = new MethodWriter(this, access, utf8(name), utf8(descriptor));
        methods.add(mw);
        return mw;
    }

    /**
     * Setzt das Attribut {@code SourceFile} der Klasse ({@code #1075}).
     *
     * @param name Dateiname ohne Pfad
     */
    public void sourceFile(String name) {
        sourceAttributeName = utf8("SourceFile");
        sourceFileIndex = utf8(name);
    }

    /** Sprungmarke innerhalb einer Methode. */
    public static final class Label {
        private int position = -1;

        /** Erzeugt eine noch nicht gesetzte Marke. */
        public Label() {
        }

        /**
         * Liefert die Byte-Position (oder {@code -1}, solange nicht gesetzt).
         *
         * @return Position
         */
        public int position() {
            return position;
        }
    }

    /** Bytecode-Puffer einer Methode mit Sprungkorrektur, Stapeltiefenverfolgung und StackMap-Frames. */
    public static final class MethodWriter {
        private final VJavaClassWriter owner;
        private final int access;
        private final int nameIndex;
        private final int descriptorIndex;
        private final ByteArrayOutputStream code = new ByteArrayOutputStream();
        private final List<int[]> fixups = new ArrayList<>();
        private final List<Label> fixupLabels = new ArrayList<>();
        private final List<Label> frameLabels = new ArrayList<>();
        private int[] frameLocals = new int[0];
        private final List<int[]> lines = new ArrayList<>();
        private final List<int[]> localVariables = new ArrayList<>();
        private int stack;
        private int maxStack;
        private int maxLocals;

        MethodWriter(VJavaClassWriter owner, int access, int nameIndex, int descriptorIndex) {
            this.owner = owner;
            this.access = access;
            this.nameIndex = nameIndex;
            this.descriptorIndex = descriptorIndex;
        }

        /**
         * Liefert die aktuelle Byte-Position.
         *
         * @return Position
         */
        public int position() {
            return code.size();
        }

        /**
         * Ordnet den ab hier emittierten Befehlen eine Quellzeile zu ({@code LineNumberTable}).
         *
         * @param line 1-basierte Zeile
         */
        public void line(int line) {
            if (line > 0 && line <= 0xffff && (lines.isEmpty() || lines.get(lines.size() - 1)[1] != line)) {
                if (!lines.isEmpty() && lines.get(lines.size() - 1)[0] == code.size()) {
                    lines.remove(lines.size() - 1);
                }
                lines.add(new int[]{code.size(), line});
            }
        }

        /**
         * Trägt eine über die ganze Methode gültige lokale Variable ein ({@code LocalVariableTable}).
         *
         * @param name       Quellname
         * @param descriptor Felddeskriptor
         * @param slot       Slot
         */
        public void localVariable(String name, String descriptor, int slot) {
            localVariables.add(new int[]{owner.utf8(name), owner.utf8(descriptor), slot});
        }

        /**
         * Emittiert einen Opcode ohne Operanden.
         *
         * @param opcode     Opcode
         * @param stackDelta Änderung der Stapeltiefe in Slots
         */
        public void op(int opcode, int stackDelta) {
            code.write(opcode);
            adjust(stackDelta);
        }

        /**
         * Emittiert einen Lade-/Speicherbefehl mit 1-Byte-Slotindex.
         *
         * @param opcode     Opcode ({@code iload}, {@code lstore}, …)
         * @param slot       Slot (0–255)
         * @param stackDelta Änderung der Stapeltiefe
         * @throws IllegalArgumentException bei Slot größer 255
         */
        public void var(int opcode, int slot, int stackDelta) {
            if (slot > 255) {
                throw new IllegalArgumentException("Slot > 255 wird nicht unterstützt");
            }
            code.write(opcode);
            code.write(slot);
            adjust(stackDelta);
        }

        /**
         * Emittiert {@code ldc2_w} für eine {@code long}-Konstante.
         *
         * @param value Wert
         */
        public void ldc2(long value) {
            u1u2(0x14, owner.longConstant(value));
            adjust(2);
        }

        /**
         * Emittiert {@code ldc2_w} für eine {@code double}-Konstante.
         *
         * @param value Wert
         */
        public void ldc2(double value) {
            u1u2(0x14, owner.doubleConstant(value));
            adjust(2);
        }

        /**
         * Emittiert {@code invokestatic}.
         *
         * @param ownerClass interner Klassenname
         * @param name       Methodenname
         * @param descriptor Deskriptor
         * @param stackDelta Änderung der Stapeltiefe (Ergebnis minus Argumente)
         */
        public void invokeStatic(String ownerClass, String name, String descriptor, int stackDelta) {
            u1u2(0xb8, owner.methodRef(ownerClass, name, descriptor));
            adjust(stackDelta);
        }

        /**
         * Emittiert {@code ldc_w} für eine String-Konstante ({@code #1170}).
         *
         * @param value Text
         */
        public void ldcString(String value) {
            u1u2(0x13, owner.stringConstant(value));
            adjust(1);
        }

        /**
         * Emittiert einen Sprungbefehl mit 16-Bit-Offset auf eine Marke.
         *
         * @param opcode     Sprung-Opcode ({@code goto}, {@code ifeq}, …)
         * @param target     Ziel
         * @param stackDelta Änderung der Stapeltiefe
         */
        public void jump(int opcode, Label target, int stackDelta) {
            int at = code.size();
            code.write(opcode);
            fixups.add(new int[]{at, code.size()});
            fixupLabels.add(target);
            code.write(0);
            code.write(0);
            adjust(stackDelta);
        }

        /**
         * Setzt eine Marke an die aktuelle Position; der Operandenstapel ist an Marken stets leer.
         *
         * @param label Marke
         */
        public void mark(Label label) {
            label.position = code.size();
            stack = 0;
        }

        /**
         * Registriert an einer Marke einen {@code full_frame} mit den Methoden-Locals und leerem Stapel.
         *
         * @param label Marke
         */
        public void frame(Label label) {
            frameLabels.add(label);
        }

        /**
         * Setzt die Verifikationstypen aller lokalen Variablen für die StackMap-Frames.
         *
         * @param locals Verifikationstypen ({@link #ITEM_INTEGER}, {@link #ITEM_LONG}, {@link #ITEM_DOUBLE})
         */
        public void frameLocals(int[] locals) {
            this.frameLocals = locals.clone();
        }

        /**
         * Setzt die Anzahl lokaler Slots.
         *
         * @param locals Slot-Anzahl
         */
        public void maxLocals(int locals) {
            this.maxLocals = locals;
        }

        /**
         * Liefert die maximale Stapeltiefe.
         *
         * @return Tiefe
         */
        public int maxStack() {
            return maxStack;
        }

        private void adjust(int delta) {
            stack += delta;
            if (stack > maxStack) {
                maxStack = stack;
            }
        }

        private void u1u2(int opcode, int index) {
            code.write(opcode);
            code.write((index >>> 8) & 0xff);
            code.write(index & 0xff);
        }

        byte[] toBytes() {
            byte[] bytecode = code.toByteArray();
            for (int i = 0; i < fixups.size(); i++) {
                int at = fixups.get(i)[0];
                int patch = fixups.get(i)[1];
                Label l = fixupLabels.get(i);
                if (l.position < 0) {
                    throw new IllegalStateException("Ungesetzte Sprungmarke");
                }
                int offset = l.position - at;
                if (offset < Short.MIN_VALUE || offset > Short.MAX_VALUE) {
                    throw new IllegalStateException("Sprungweite überschreitet 16 Bit");
                }
                bytecode[patch] = (byte) (offset >> 8);
                bytecode[patch + 1] = (byte) offset;
            }
            int codeName = owner.utf8("Code");
            int smtName = frameLabels.isEmpty() ? 0 : owner.utf8("StackMapTable");
            int lntName = lines.isEmpty() ? 0 : owner.utf8("LineNumberTable");
            int lvtName = localVariables.isEmpty() ? 0 : owner.utf8("LocalVariableTable");
            return bytes(out -> {
                out.writeShort(access);
                out.writeShort(nameIndex);
                out.writeShort(descriptorIndex);
                out.writeShort(1);
                byte[] smt = stackMapTable();
                int attrLen = 2 + 2 + 4 + bytecode.length + 2 + 2 + (smt.length > 0 ? 6 + smt.length : 0)
                        + (lines.isEmpty() ? 0 : 8 + 4 * lines.size())
                        + (localVariables.isEmpty() ? 0 : 8 + 10 * localVariables.size());
                out.writeShort(codeName);
                out.writeInt(attrLen);
                out.writeShort(maxStack);
                out.writeShort(maxLocals);
                out.writeInt(bytecode.length);
                out.write(bytecode);
                out.writeShort(0);
                out.writeShort((smt.length > 0 ? 1 : 0) + (lines.isEmpty() ? 0 : 1)
                        + (localVariables.isEmpty() ? 0 : 1));
                if (smt.length > 0) {
                    out.writeShort(smtName);
                    out.writeInt(smt.length);
                    out.write(smt);
                }
                if (!lines.isEmpty()) {
                    out.writeShort(lntName);
                    out.writeInt(2 + 4 * lines.size());
                    out.writeShort(lines.size());
                    for (int[] entry : lines) {
                        out.writeShort(entry[0]);
                        out.writeShort(entry[1]);
                    }
                }
                if (!localVariables.isEmpty()) {
                    out.writeShort(lvtName);
                    out.writeInt(2 + 10 * localVariables.size());
                    out.writeShort(localVariables.size());
                    for (int[] entry : localVariables) {
                        out.writeShort(0);
                        out.writeShort(bytecode.length);
                        out.writeShort(entry[0]);
                        out.writeShort(entry[1]);
                        out.writeShort(entry[2]);
                    }
                }
            });
        }

        private byte[] stackMapTable() {
            if (frameLabels.isEmpty()) {
                return new byte[0];
            }
            List<Integer> offsets = new ArrayList<>();
            for (Label l : frameLabels) {
                if (!offsets.contains(l.position)) {
                    offsets.add(l.position);
                }
            }
            offsets.sort(Integer::compare);
            return bytes(out -> {
                out.writeShort(offsets.size());
                int previous = -1;
                for (int offset : offsets) {
                    out.writeByte(255);
                    out.writeShort(previous < 0 ? offset : offset - previous - 1);
                    previous = offset;
                    out.writeShort(frameLocals.length);
                    for (int t : frameLocals) {
                        out.writeByte(t);
                    }
                    out.writeShort(0);
                }
            });
        }
    }

    /**
     * Serialisiert die Klasse.
     *
     * @return Class-File-Bytes
     */
    public byte[] toByteArray() {
        List<byte[]> methodBytes = new ArrayList<>();
        for (MethodWriter mw : methods) {
            methodBytes.add(mw.toBytes());
        }
        return bytes(out -> {
            out.writeInt(0xCAFEBABE);
            out.writeShort(0);
            out.writeShort(CLASS_FILE_MAJOR_VERSION);
            out.writeShort(poolCount);
            for (byte[] e : pool) {
                out.write(e);
            }
            out.writeShort(ACC_PUBLIC | ACC_FINAL | ACC_SUPER);
            out.writeShort(thisClass);
            out.writeShort(superClass);
            out.writeShort(0);
            out.writeShort(0);
            out.writeShort(methodBytes.size());
            for (byte[] m : methodBytes) {
                out.write(m);
            }
            if (sourceFileIndex == 0) {
                out.writeShort(0);
            } else {
                out.writeShort(1);
                out.writeShort(sourceAttributeName);
                out.writeInt(2);
                out.writeShort(sourceFileIndex);
            }
        });
    }
}

package de.swfdtf.audio;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Minimaler Leser für NetCDF-Classic-Dateien (CDF-1 und CDF-2 mit 64-Bit-Offsets), wie sie als SOFA-Container
 * verwendet werden ({@code #2050}). Unterstützt Dimensionen, Attribute und Variablen ohne Record-Dimension.
 * NetCDF-4/HDF5-Dateien (Signatur {@code \u0089HDF}) und CDF-5 werden mit einer klaren Fehlermeldung abgelehnt.
 */
final class NetcdfClassicReader implements SofaSource {

    private static final int NC_BYTE = 1;
    private static final int NC_CHAR = 2;
    private static final int NC_SHORT = 3;
    private static final int NC_INT = 4;
    private static final int NC_FLOAT = 5;
    private static final int NC_DOUBLE = 6;

    /** Variable mit Form, Datenposition und Attributen. */
    record Variable(String name, int type, int[] shape, long begin, Map<String, Object> attributes) { }

    private final ByteBuffer buf;
    private final Map<String, Object> attributes = new LinkedHashMap<>();
    private final Map<String, Variable> variables = new LinkedHashMap<>();
    private final boolean offset64;
    private int[] dimLengths = new int[0];

    private NetcdfClassicReader(byte[] data) throws IOException {
        if (data.length >= 4 && (data[0] & 0xFF) == 0x89 && data[1] == 'H' && data[2] == 'D' && data[3] == 'F') {
            throw new IOException("NetCDF-4/HDF5-Datei: dafür ist ein HDF5-Leser nötig (nur NetCDF Classic)");
        }
        if (data.length < 8 || data[0] != 'C' || data[1] != 'D' || data[2] != 'F') {
            throw new IOException("keine NetCDF-Datei");
        }
        int version = data[3];
        if (version != 1 && version != 2) {
            throw new IOException("NetCDF-Version " + version + " wird nicht unterstützt (nur CDF-1/CDF-2)");
        }
        this.offset64 = version == 2;
        this.buf = ByteBuffer.wrap(data);
        buf.position(4);
        buf.getInt();
        readDimensions();
        readAttributes(attributes);
        readVariables();
    }

    static NetcdfClassicReader parse(byte[] data) throws IOException {
        try {
            return new NetcdfClassicReader(data);
        } catch (java.nio.BufferUnderflowException | IllegalArgumentException e) {
            throw new IOException("beschädigter NetCDF-Header", e);
        }
    }

    private String readName() {
        int n = buf.getInt();
        if (n < 0 || n > buf.remaining()) {
            throw new IllegalArgumentException("ungültige Namenslänge");
        }
        byte[] b = new byte[n];
        buf.get(b);
        skipPadding(n);
        return new String(b, StandardCharsets.UTF_8);
    }

    private void skipPadding(int n) {
        buf.position(buf.position() + ((4 - n % 4) % 4));
    }

    private void readDimensions() {
        int tag = buf.getInt();
        int count = buf.getInt();
        if (tag == 0) {
            return;
        }
        if (tag != 0x0A || count < 0) {
            throw new IllegalArgumentException("dim_list erwartet");
        }
        dimLengths = new int[count];
        for (int i = 0; i < count; i++) {
            readName();
            dimLengths[i] = buf.getInt();
        }
    }

    private void readAttributes(Map<String, Object> into) {
        int tag = buf.getInt();
        int count = buf.getInt();
        if (tag == 0) {
            return;
        }
        if (tag != 0x0C || count < 0) {
            throw new IllegalArgumentException("att_list erwartet");
        }
        for (int i = 0; i < count; i++) {
            String name = readName();
            int type = buf.getInt();
            int n = buf.getInt();
            Object value;
            switch (type) {
                case NC_CHAR -> {
                    byte[] b = new byte[n];
                    buf.get(b);
                    skipPadding(n);
                    int end = n;
                    while (end > 0 && b[end - 1] == 0) {
                        end--;
                    }
                    value = new String(b, 0, end, StandardCharsets.UTF_8);
                }
                case NC_DOUBLE -> {
                    double[] d = new double[n];
                    for (int k = 0; k < n; k++) {
                        d[k] = buf.getDouble();
                    }
                    value = d;
                }
                default -> {
                    int size = typeSize(type);
                    buf.position(buf.position() + n * size);
                    skipPadding(n * size);
                    value = null;
                }
            }
            into.put(name, value);
        }
    }

    private void readVariables() {
        int tag = buf.getInt();
        int count = buf.getInt();
        if (tag == 0) {
            return;
        }
        if (tag != 0x0B || count < 0) {
            throw new IllegalArgumentException("var_list erwartet");
        }
        for (int i = 0; i < count; i++) {
            String name = readName();
            int ndims = buf.getInt();
            int[] shape = new int[ndims];
            for (int d = 0; d < ndims; d++) {
                int id = buf.getInt();
                shape[d] = dimLengths[id];
                if (d == 0 && shape[d] == 0) {
                    throw new IllegalArgumentException("Record-Variable " + name + " wird nicht unterstützt");
                }
            }
            Map<String, Object> varAttrs = new LinkedHashMap<>();
            readAttributes(varAttrs);
            int type = buf.getInt();
            buf.getInt();
            long begin = offset64 ? buf.getLong() : buf.getInt() & 0xFFFFFFFFL;
            variables.put(name, new Variable(name, type, shape, begin, varAttrs));
        }
    }

    private static int typeSize(int type) {
        return switch (type) {
            case NC_BYTE, NC_CHAR -> 1;
            case NC_SHORT -> 2;
            case NC_INT, NC_FLOAT -> 4;
            case NC_DOUBLE -> 8;
            default -> throw new IllegalArgumentException("unbekannter nc_type " + type);
        };
    }

    boolean hasVariable(String name) {
        return variables.containsKey(name);
    }

    @Override
    public int[] shape(String name) {
        Variable v = variables.get(name);
        return v == null ? null : v.shape();
    }

    @Override
    public String variableAttribute(String variable, String attribute) {
        Variable v = variables.get(variable);
        return v != null && v.attributes().get(attribute) instanceof String s ? s : null;
    }

    @Override
    public void close() {
        // nichts freizugeben: der Leser hält nur das Byte-Array
    }

    Variable variable(String name) {
        return variables.get(name);
    }

    @Override
    public String globalString(String name) {
        return attributes.get(name) instanceof String s ? s : null;
    }

    /** Liest eine numerische Variable vollständig als {@code double[]} (C-Ordnung, letzte Dimension schnellste). */
    @Override
    public double[] readDoubles(String name) throws IOException {
        Variable v = variables.get(name);
        if (v == null) {
            throw new IOException("Variable fehlt: " + name);
        }
        long total = 1;
        for (int s : v.shape()) {
            total *= s;
        }
        int size = typeSize(v.type());
        if (v.begin() + total * size > buf.capacity()) {
            throw new IOException("Variable " + name + " ragt über das Dateiende");
        }
        double[] out = new double[(int) total];
        ByteBuffer b = buf.duplicate();
        b.position((int) v.begin());
        for (int i = 0; i < out.length; i++) {
            out[i] = switch (v.type()) {
                case NC_BYTE -> b.get();
                case NC_SHORT -> b.getShort();
                case NC_INT -> b.getInt();
                case NC_FLOAT -> b.getFloat();
                case NC_DOUBLE -> b.getDouble();
                default -> throw new IOException("nicht numerischer Typ in " + name);
            };
        }
        return out;
    }
}

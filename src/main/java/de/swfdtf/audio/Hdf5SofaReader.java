package de.swfdtf.audio;

import io.jhdf.HdfFile;
import io.jhdf.api.Attribute;
import io.jhdf.api.Dataset;

import java.io.IOException;
import java.nio.file.Path;

/**
 * SOFA-Leser für HDF5-/NetCDF-4-Container ({@code #2050}) auf Basis von jHDF (MIT).
 *
 * <p>Die veröffentlichten HRTF-Sätze (MIT KEMAR, SADIE II) liegen als NetCDF-4 und damit als HDF5 vor. jHDF liest
 * kontiguierliche und gekachelte Datensätze (inklusive Deflate/Shuffle/LZF/LZ4); SOFA-Variablen sind Datensätze im
 * Wurzelverzeichnis, globale Attribute hängen an der Wurzelgruppe.</p>
 */
final class Hdf5SofaReader implements SofaSource {

    private final HdfFile file;

    private Hdf5SofaReader(HdfFile file) {
        this.file = file;
    }

    /**
     * Öffnet eine HDF5-Datei.
     *
     * @param path Dateipfad
     * @return Leser
     * @throws IOException wenn die Datei kein lesbares HDF5 ist
     */
    static Hdf5SofaReader open(Path path) throws IOException {
        try {
            return new Hdf5SofaReader(new HdfFile(path));
        } catch (RuntimeException e) {
            throw new IOException("HDF5/NetCDF-4-Datei nicht lesbar: " + e.getMessage(), e);
        }
    }

    private Dataset dataset(String name) {
        try {
            return file.getDatasetByPath("/" + name);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static String text(Object value) {
        if (value instanceof String s) {
            return s;
        }
        if (value instanceof String[] a && a.length > 0) {
            return a[0];
        }
        if (value instanceof char[] c) {
            return new String(c);
        }
        if (value instanceof byte[] b) {
            return new String(b, java.nio.charset.StandardCharsets.UTF_8);
        }
        return null;
    }

    @Override
    public String globalString(String name) {
        Attribute a = file.getAttribute(name);
        return a == null ? null : text(a.getData());
    }

    @Override
    public int[] shape(String name) {
        Dataset d = dataset(name);
        return d == null ? null : d.getDimensions();
    }

    @Override
    public String variableAttribute(String variable, String attribute) {
        Dataset d = dataset(variable);
        Attribute a = d == null ? null : d.getAttribute(attribute);
        return a == null ? null : text(a.getData());
    }

    @Override
    public double[] readDoubles(String name) throws IOException {
        Dataset d = dataset(name);
        if (d == null) {
            throw new IOException("Variable fehlt: " + name);
        }
        Object data;
        try {
            data = d.getDimensions().length == 0 ? d.getData() : d.getDataFlat();
        } catch (RuntimeException e) {
            throw new IOException("HDF5-Variable nicht lesbar: " + name, e);
        }
        if (data instanceof double[] v) {
            return v;
        }
        if (data instanceof Number n) {
            return new double[] {n.doubleValue()};
        }
        double[] out;
        if (data instanceof float[] v) {
            out = new double[v.length];
            for (int i = 0; i < v.length; i++) {
                out[i] = v[i];
            }
        } else if (data instanceof int[] v) {
            out = new double[v.length];
            for (int i = 0; i < v.length; i++) {
                out[i] = v[i];
            }
        } else if (data instanceof long[] v) {
            out = new double[v.length];
            for (int i = 0; i < v.length; i++) {
                out[i] = v[i];
            }
        } else if (data instanceof short[] v) {
            out = new double[v.length];
            for (int i = 0; i < v.length; i++) {
                out[i] = v[i];
            }
        } else if (data instanceof byte[] v) {
            out = new double[v.length];
            for (int i = 0; i < v.length; i++) {
                out[i] = v[i];
            }
        } else {
            throw new IOException("nicht numerischer Typ in " + name);
        }
        return out;
    }

    @Override
    public void close() {
        file.close();
    }
}

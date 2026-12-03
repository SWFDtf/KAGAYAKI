package de.swfdtf.audio;

import java.io.IOException;

/**
 * Lesesicht auf einen SOFA-Container ({@code #2050}): gemeinsame Schnittstelle des NetCDF-Classic-Lesers und des
 * HDF5-Lesers ({@link Hdf5SofaReader}) für {@link SofaHrirProfile}.
 */
interface SofaSource extends AutoCloseable {

    /**
     * Globales Textattribut.
     *
     * @param name Attributname
     * @return Wert oder {@code null}
     */
    String globalString(String name);

    /**
     * Form einer Variablen.
     *
     * @param name Variablenname
     * @return Dimensionslängen oder {@code null}, wenn die Variable fehlt
     */
    int[] shape(String name);

    /**
     * Textattribut einer Variablen.
     *
     * @param variable  Variablenname
     * @param attribute Attributname
     * @return Wert oder {@code null}
     */
    String variableAttribute(String variable, String attribute);

    /**
     * Liest eine numerische Variable vollständig (C-Ordnung, letzte Dimension am schnellsten).
     *
     * @param name Variablenname
     * @return Werte
     * @throws IOException bei fehlender oder nicht numerischer Variable
     */
    double[] readDoubles(String name) throws IOException;

    /**
     * Gibt Ressourcen frei.
     */
    @Override
    void close();
}

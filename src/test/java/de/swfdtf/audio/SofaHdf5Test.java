package de.swfdtf.audio;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Tests für den HDF5-/NetCDF-4-Pfad von {@link SofaHrirProfile} ({@code #2050}) über jHDF.
 *
 * <p>Die HDF5-Testdatei stammt aus {@link Hdf5TestFile} (echter HDF5-Container, analytisches Kopfmodell); eine
 * Original-Datei MIT KEMAR oder SADIE II liegt nicht vor. Zusätzlich wird – falls lokal vorhanden – die echte
 * NetCDF-4-SOFA-Datei gelesen, die VLC mitliefert (nicht Teil des Repositories).</p>
 */
class SofaHdf5Test {

    private static final byte[] FILE = Hdf5TestFile.modelFile(10.0, -40.0, 80.0, 10.0, false, 0.0);
    private static final Path VLC_SOFA = Path.of(
            "/Applications/VLC.app/Contents/MacOS/share/hrtfs/dodeca_and_7channel_3DSL_HRTF.sofa");

    @Test
    void hdf5FileLoadsFromBytesAndPathAndMatchesTheClassicProfile(@TempDir Path dir) throws IOException {
        assertEquals(0x89, FILE[0] & 0xFF);
        assertEquals('H', FILE[1]);
        SofaHrirProfile fromBytes = SofaHrirProfile.parse(FILE);
        Path file = dir.resolve("model.sofa");
        Files.write(file, FILE);
        SofaHrirProfile fromPath = SofaHrirProfile.load(file);
        SofaHrirProfile classic = SofaHrirProfile.parse(SofaTestFile.modelFile(2, 10.0, -40.0, 80.0, 10.0, false, 0.0));
        assertEquals(SofaTestFile.FS, fromBytes.sampleRate());
        assertEquals(SofaTestFile.N, fromBytes.length());
        assertEquals(36 * 13, fromBytes.measurementCount());
        for (double[] angle : new double[][] {{30.0, 20.0}, {123.4, -17.8}, {271.0, 63.0}}) {
            float[][] a = fromBytes.hrir(angle[0], angle[1]);
            float[][] b = fromPath.hrir(angle[0], angle[1]);
            float[][] c = classic.hrir(angle[0], angle[1]);
            for (int ear = 0; ear < 2; ear++) {
                assertTrue(Arrays.equals(a[ear], b[ear]), "Bytes- und Pfad-Laden liefern dasselbe");
                for (int n = 0; n < SofaTestFile.N; n++) {
                    assertEquals(c[ear][n], a[ear][n], 1.0e-7, "HDF5 == NetCDF Classic, n=" + n);
                }
            }
        }
        try (var files = Files.list(Path.of(System.getProperty("java.io.tmpdir")))) {
            assertTrue(files.noneMatch(p -> p.getFileName().toString().startsWith("kagayaki-sofa")),
                    "Zwischendatei wird gelöscht");
        }
    }

    @Test
    void storedDataIsReturnedAtMeasurementPoints() throws IOException {
        SofaHrirProfile p = SofaHrirProfile.parse(FILE);
        float[][] h = p.hrir(30.0, 20.0);
        double[] left = SofaTestFile.modelHrir(30.0, 20.0, 0);
        double[] right = SofaTestFile.modelHrir(30.0, 20.0, 1);
        for (int n = 0; n < SofaTestFile.N; n++) {
            assertEquals(left[n], h[0][n], 1e-6);
            assertEquals(right[n], h[1][n], 1e-6);
        }
    }

    @Test
    void circlingSourceProducesCorrectItdTrajectoryFromHdf5() throws IOException {
        SofaHrirProfile p = SofaHrirProfile.parse(FILE);
        double worst = 0;
        for (double el : new double[] {0.0, 20.0, 15.0}) {
            for (double az = 0.0; az < 360.0; az += 5.0) {
                float[][] ir = SofaBinauralTest.impulseResponse(p, az, el);
                double measured = SofaBinauralTest.measuredItd(ir[0], ir[1]);
                double expected = SofaTestFile.modelItdSamples(az, el);
                worst = Math.max(worst, Math.abs(measured - expected));
                assertEquals(expected, p.itdSeconds(az, el) * SofaTestFile.FS, 0.6, "az=" + az + " el=" + el);
            }
        }
        assertTrue(worst <= 0.6, "größte ITD-Abweichung " + worst + " Samples");
    }

    @Test
    void pinnaNotchTracksElevationFromHdf5() throws IOException {
        SofaHrirProfile p = SofaHrirProfile.parse(FILE);
        for (double el : new double[] {-40.0, -20.0, 0.0, 20.0, 40.0, 60.0, 80.0}) {
            float[][] ir = SofaBinauralTest.impulseResponse(p, 0.0, el);
            assertEquals(SofaTestFile.modelNotchHz(el), SofaBinauralTest.notchHz(ir[0]), 100.0, "el=" + el);
        }
    }

    @Test
    void cartesianPositionsAndDataDelayWorkInHdf5() throws IOException {
        SofaHrirProfile a = SofaHrirProfile.parse(FILE);
        SofaHrirProfile b = SofaHrirProfile.parse(Hdf5TestFile.modelFile(10.0, -40.0, 80.0, 10.0, true, 0.0));
        float[][] ha = a.hrir(110.0, 40.0);
        float[][] hb = b.hrir(110.0, 40.0);
        for (int n = 0; n < SofaTestFile.N; n++) {
            assertEquals(ha[0][n], hb[0][n], 1e-5);
            assertEquals(ha[1][n], hb[1][n], 1e-5);
        }
        SofaHrirProfile delayed = SofaHrirProfile.parse(Hdf5TestFile.modelFile(10.0, -40.0, 80.0, 10.0, false, 12.0));
        assertEquals(a.length() + 12, delayed.length());
    }

    @Test
    void rejectsTruncatedCorruptAndNonSofaHdf5() {
        IOException truncated = assertThrows(IOException.class,
                () -> SofaHrirProfile.parse(Arrays.copyOf(FILE, 200)));
        assertTrue(truncated.getMessage().contains("HDF5"));
        byte[] corrupt = FILE.clone();
        corrupt[60] ^= 0x55;
        assertThrows(IOException.class, () -> SofaHrirProfile.parse(corrupt));
        byte[] wrong = Hdf5TestFile.write(1, new double[3], new double[2 * SofaTestFile.N], 0.0, "spherical",
                "GeneralFIR");
        assertThrows(IOException.class, () -> SofaHrirProfile.parse(wrong));
    }

    @Test
    void readsARealNetcdf4SofaFileWhenAvailable() throws IOException {
        assumeTrue(Files.isRegularFile(VLC_SOFA), "keine lokale NetCDF-4-SOFA-Datei");
        SofaHrirProfile p = SofaHrirProfile.load(VLC_SOFA);
        assertTrue(p.sampleRate() >= 8000);
        assertTrue(p.length() > 16);
        assertTrue(p.measurementCount() > 8);
        float[][] left = SofaBinauralTest.impulseResponse(p, 90.0, 0.0);
        float[][] right = SofaBinauralTest.impulseResponse(p, 270.0, 0.0);
        double itdLeft = SofaBinauralTest.measuredItd(left[0], left[1]);
        double itdRight = SofaBinauralTest.measuredItd(right[0], right[1]);
        assertTrue(itdLeft > 3.0, "Quelle links: linkes Ohr eher, ITD " + itdLeft);
        assertTrue(itdRight < -3.0, "Quelle rechts: rechtes Ohr eher, ITD " + itdRight);
    }
}

package de.swfdtf.platform;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Headless Referenz-Implementierung der {@link HidTransportService}-SPI ({@code #2424}) mit simulierten Geräten.
 *
 * <p>Jedes geöffnete Handle besitzt eine eigene {@link HidNativeArena}; Reports laufen wie bei einem FFM-Backend
 * über ein natives Segment (Gerät → Segment → Java-Puffer). {@link HidDevice#close()} schließt die Arena; die
 * Leck-Bilanz liefert {@link #liveNativeBytes()}.</p>
 */
public final class SimulatedHidTransportService implements HidTransportService {

    /** Mindestgröße des nativen Report-Puffers je Handle (64-Byte-Reports + Report-ID). */
    public static final int MIN_NATIVE_REPORT_BYTES = 65;

    private final Map<String, VirtualDevice> devices = new LinkedHashMap<>();
    private final List<Handle> openHandles = new ArrayList<>();

    /** Erzeugt einen Service ohne Geräte. */
    public SimulatedHidTransportService() {
    }

    /**
     * Steckt ein simuliertes Gerät an.
     *
     * @param info       Gerätebeschreibung (Pfad eindeutig)
     * @param descriptor Report-Deskriptor
     * @return Steuerobjekt des Geräts (Report-Quelle und -Senke)
     */
    public synchronized VirtualDevice addDevice(HidDeviceInfo info, byte[] descriptor) {
        Objects.requireNonNull(info, "info");
        if (devices.containsKey(info.path())) {
            throw new IllegalArgumentException("Pfad bereits belegt: " + info.path());
        }
        VirtualDevice d = new VirtualDevice(info, descriptor.clone());
        devices.put(info.path(), d);
        return d;
    }

    @Override
    public String backendName() {
        return "simulated";
    }

    @Override
    public synchronized List<HidDeviceInfo> enumerate() {
        List<HidDeviceInfo> out = new ArrayList<>();
        for (VirtualDevice d : devices.values()) {
            out.add(d.info);
        }
        return List.copyOf(out);
    }

    @Override
    public synchronized HidDevice open(String path) {
        VirtualDevice d = devices.get(path);
        if (d == null) {
            throw new IllegalArgumentException("Unbekanntes HID-Gerät: " + path);
        }
        int size = MIN_NATIVE_REPORT_BYTES;
        try {
            size = Math.max(size, HidReportDescriptor.parse(d.descriptor).maxReportLength());
        } catch (IllegalArgumentException ex) {
            // Unlesbarer Deskriptor: Standardgröße genügt für den Transport.
        }
        Handle h = new Handle(d, size);
        openHandles.add(h);
        return h;
    }

    @Override
    public synchronized int openHandleCount() {
        return openHandles.size();
    }

    @Override
    public synchronized long liveNativeBytes() {
        long sum = 0;
        for (Handle h : openHandles) {
            sum += h.arena.allocatedBytes();
        }
        return sum;
    }

    @Override
    public void close() {
        List<Handle> copy;
        synchronized (this) {
            copy = new ArrayList<>(openHandles);
        }
        for (Handle h : copy) {
            h.close();
        }
    }

    private synchronized void release(Handle h) {
        openHandles.remove(h);
    }

    /** Simuliertes Gerät: Quelle für Input-Reports, Senke für Output-/Feature-Reports. */
    public static final class VirtualDevice {

        private final HidDeviceInfo info;
        private final byte[] descriptor;
        private final ArrayDeque<byte[]> inputQueue = new ArrayDeque<>();
        private final List<byte[]> outputReports = new ArrayList<>();
        private final Map<Integer, byte[]> featureReports = new HashMap<>();

        private VirtualDevice(HidDeviceInfo info, byte[] descriptor) {
            this.info = info;
            this.descriptor = descriptor;
        }

        /**
         * Gerätebeschreibung.
         *
         * @return Info
         */
        public HidDeviceInfo info() {
            return info;
        }

        /**
         * Stellt einen Input-Report bereit (wie ein Interrupt-IN-Transfer).
         *
         * @param report Report-Bytes
         */
        public synchronized void pushInputReport(byte[] report) {
            inputQueue.addLast(report.clone());
            notifyAll();
        }

        /**
         * Anzahl wartender Input-Reports.
         *
         * @return Anzahl
         */
        public synchronized int pendingInputReports() {
            return inputQueue.size();
        }

        /**
         * Bisher empfangene Output-Reports.
         *
         * @return Kopien in Empfangsreihenfolge
         */
        public synchronized List<byte[]> outputReports() {
            List<byte[]> out = new ArrayList<>();
            for (byte[] r : outputReports) {
                out.add(r.clone());
            }
            return out;
        }

        /**
         * Setzt den Inhalt eines Feature-Reports ({@code report[0]} = Report-ID).
         *
         * @param report Report
         */
        public synchronized void setFeatureReport(byte[] report) {
            featureReports.put(Byte.toUnsignedInt(report[0]), report.clone());
        }

        /**
         * Aktueller Inhalt eines Feature-Reports.
         *
         * @param reportId Report-ID
         * @return Kopie oder {@code null}
         */
        public synchronized byte[] featureReport(int reportId) {
            byte[] r = featureReports.get(reportId);
            return r == null ? null : r.clone();
        }

        private synchronized byte[] takeInput(int timeoutMs) {
            long deadline = System.nanoTime() + Math.max(0, timeoutMs) * 1_000_000L;
            while (inputQueue.isEmpty() && timeoutMs != 0) {
                long waitNanos = deadline - System.nanoTime();
                if (timeoutMs > 0 && waitNanos <= 0) {
                    return null;
                }
                try {
                    if (timeoutMs < 0) {
                        wait();
                    } else {
                        wait(Math.max(1L, waitNanos / 1_000_000L));
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    return null;
                }
            }
            return inputQueue.pollFirst();
        }

        private synchronized void receiveOutput(byte[] report) {
            outputReports.add(report);
        }
    }

    private final class Handle implements HidDevice {

        private final VirtualDevice device;
        private final HidNativeArena arena = new HidNativeArena();
        private final HidNativeArena.Segment nativeReport;
        private volatile boolean open = true;

        Handle(VirtualDevice device, int nativeBytes) {
            this.device = device;
            this.nativeReport = arena.allocate(nativeBytes);
        }

        @Override
        public HidDeviceInfo info() {
            return device.info;
        }

        @Override
        public byte[] reportDescriptor() {
            ensureOpen();
            return device.descriptor.clone();
        }

        @Override
        public int read(byte[] buffer, int timeoutMs) {
            ensureOpen();
            byte[] report = device.takeInput(timeoutMs);
            if (report == null) {
                return 0;
            }
            int n = Math.min(Math.min(buffer.length, report.length), nativeReport.byteSize());
            nativeReport.copyFrom(report, 0, n);
            nativeReport.copyTo(buffer, 0, n);
            return n;
        }

        @Override
        public int write(byte[] report) {
            ensureOpen();
            int n = Math.min(report.length, nativeReport.byteSize());
            nativeReport.copyFrom(report, 0, n);
            byte[] sent = new byte[n];
            nativeReport.copyTo(sent, 0, n);
            device.receiveOutput(sent);
            return n;
        }

        @Override
        public int getFeatureReport(byte[] buffer) {
            ensureOpen();
            byte[] r = device.featureReport(Byte.toUnsignedInt(buffer[0]));
            if (r == null) {
                return -1;
            }
            int n = Math.min(Math.min(buffer.length, r.length), nativeReport.byteSize());
            nativeReport.copyFrom(r, 0, n);
            nativeReport.copyTo(buffer, 0, n);
            return n;
        }

        @Override
        public int sendFeatureReport(byte[] report) {
            ensureOpen();
            int n = Math.min(report.length, nativeReport.byteSize());
            nativeReport.copyFrom(report, 0, n);
            byte[] stored = new byte[n];
            nativeReport.copyTo(stored, 0, n);
            device.setFeatureReport(stored);
            return n;
        }

        @Override
        public boolean isOpen() {
            return open;
        }

        @Override
        public void close() {
            if (!open) {
                return;
            }
            open = false;
            arena.close();
            release(this);
        }

        private void ensureOpen() {
            if (!open) {
                throw new IllegalStateException("HID-Handle geschlossen: " + device.info.path());
            }
        }
    }
}

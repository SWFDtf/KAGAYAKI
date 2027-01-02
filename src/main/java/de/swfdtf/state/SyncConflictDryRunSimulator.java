package de.swfdtf.state;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeSet;

/** Three-way comparison of two save directories that only reads ({@code #2279}). */
public final class SyncConflictDryRunSimulator {

    /**
     * Audit result; paths are sorted.
     *
     * @param takeLocal  changed only locally
     * @param takeRemote changed only remotely
     * @param same       changed on both sides in the same way
     * @param conflicts  changed on both sides differently
     */
    public record Report(List<String> takeLocal, List<String> takeRemote, List<String> same, List<String> conflicts) {
    }

    private SyncConflictDryRunSimulator() {
    }

    /**
     * Simulates a sync.
     *
     * @param base   manifest of the last common state
     * @param local  local save directory
     * @param remote directory holding the other side
     * @return what a sync would do; a deletion counts as a change
     * @throws IOException on read errors
     */
    public static Report simulate(CloudSyncManifest.ManifestDocument base, Path local, Path remote)
            throws IOException {
        Map<String, String> ancestor = hashes(base);
        Map<String, String> ours = hashes(CloudSyncManifest.buildFromDirectory(local, "dry-run"));
        Map<String, String> theirs = hashes(CloudSyncManifest.buildFromDirectory(remote, "dry-run"));
        TreeSet<String> paths = new TreeSet<>(ancestor.keySet());
        paths.addAll(ours.keySet());
        paths.addAll(theirs.keySet());
        Report report = new Report(new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        for (String path : paths) {
            boolean localChanged = !Objects.equals(ancestor.get(path), ours.get(path));
            boolean remoteChanged = !Objects.equals(ancestor.get(path), theirs.get(path));
            if (localChanged && remoteChanged) {
                (Objects.equals(ours.get(path), theirs.get(path)) ? report.same() : report.conflicts()).add(path);
            } else if (localChanged) {
                report.takeLocal().add(path);
            } else if (remoteChanged) {
                report.takeRemote().add(path);
            }
        }
        return report;
    }

    private static Map<String, String> hashes(CloudSyncManifest.ManifestDocument manifest) {
        Map<String, String> hashes = new HashMap<>();
        for (CloudSyncManifest.SaveFileEntry entry : manifest.entries()) {
            hashes.put(entry.relativePath(), entry.sha256Hex());
        }
        return hashes;
    }
}

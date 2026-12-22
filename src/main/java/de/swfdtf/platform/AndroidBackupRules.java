package de.swfdtf.platform;

import java.util.List;

/**
 * Erzeugt die Auto-Backup-Regeln für den Spielstandspeicher ({@code #5471}): {@code backup_rules.xml}
 * ({@code fullBackupContent}, Android bis 11) und {@code data_extraction_rules.xml} (Android 12+).
 *
 * <p>Gesichert wird ausschließlich das Spielstandverzeichnis {@value ScopedSaveStore#SAVES_DIR} im
 * App-Speicher ({@code domain="file"}); Caches und alle übrigen Dateien bleiben außen vor. Die Regeln gelten
 * für Cloud-Backup und Gerät-zu-Gerät-Übertragung gleichermaßen.</p>
 */
public final class AndroidBackupRules {

    private AndroidBackupRules() {
    }

    /**
     * Pfade (Domäne {@code file}), die im Backup enthalten sind.
     *
     * @return Pfade relativ zum App-Dateiverzeichnis
     */
    public static List<String> includedFilePaths() {
        return List.of(ScopedSaveStore.SAVES_DIR + "/");
    }

    /**
     * Inhalt von {@code res/xml/backup_rules.xml}.
     *
     * @return XML
     */
    public static String fullBackupContentXml() {
        return "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<full-backup-content>\n"
                + "    <include domain=\"file\" path=\"" + includedFilePaths().get(0) + "\"/>\n"
                + "</full-backup-content>\n";
    }

    /**
     * Inhalt von {@code res/xml/data_extraction_rules.xml}.
     *
     * @return XML
     */
    public static String dataExtractionRulesXml() {
        String include = "        <include domain=\"file\" path=\"" + includedFilePaths().get(0) + "\"/>\n";
        return "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<data-extraction-rules>\n"
                + "    <cloud-backup>\n" + include + "    </cloud-backup>\n"
                + "    <device-transfer>\n" + include + "    </device-transfer>\n"
                + "</data-extraction-rules>\n";
    }
}

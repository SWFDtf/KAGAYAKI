package de.swfdtf.assets;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;

/**
 * Dekorator, der nach dem eigentlichen Import alle extern referenzierten Dateien prüft ({@code #5640}) und
 * Warnungen als Artefakt {@value #ARTIFACT} (eine {@link ImportWarning#toLine() Zeile} je Warnung) ablegt.
 *
 * <p>Der Pfad der Quelldatei (für relative Referenzen und die Quellstelle) kommt aus der Einstellung
 * {@value #KEY_SOURCE}. Der Import selbst wird nicht verändert; ohne Warnungen entsteht kein Artefakt.</p>
 */
public final class ReferenceCheckedImporter implements AssetImporter {

    /** Quellformat, dessen Referenzen geprüft werden. */
    public enum Kind {
        /** glTF 2.0 / GLB. */
        GLTF,
        /** Tiled TMX/TMJ. */
        TILED,
        /** Live2D {@code model3.json}. */
        LIVE2D
    }

    /** Artefaktname der Warnungen. */
    public static final String ARTIFACT = "import.warnings";

    /** Einstellung: Pfad der Quelldatei relativ zum Projektstamm. */
    public static final String KEY_SOURCE = "import.source";

    private final AssetImporter delegate;
    private final Kind kind;
    private final MissingReferenceScanner.FileAccess files;

    /**
     * Erzeugt den Dekorator.
     *
     * @param delegate eigentlicher Importer
     * @param kind Quellformat
     * @param files Dateizugriff für die Prüfung
     */
    public ReferenceCheckedImporter(AssetImporter delegate, Kind kind, MissingReferenceScanner.FileAccess files) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.kind = Objects.requireNonNull(kind, "kind");
        this.files = Objects.requireNonNull(files, "files");
    }

    @Override
    public String id() {
        return delegate.id();
    }

    @Override
    public int version() {
        return delegate.version();
    }

    @Override
    public void importAsset(byte[] source, ImportSettings settings, ImportContext context) {
        delegate.importAsset(source.clone(), settings, context);
        String path = settings.get(KEY_SOURCE, "");
        List<ImportWarning> warnings = switch (kind) {
            case GLTF -> MissingReferenceScanner.scanGltf(source, path, files);
            case TILED -> MissingReferenceScanner.scanTiled(source, path, files);
            case LIVE2D -> MissingReferenceScanner.scanLive2d(source, path, files);
        };
        if (!warnings.isEmpty()) {
            StringBuilder text = new StringBuilder();
            for (ImportWarning warning : warnings) {
                text.append(warning.toLine()).append('\n');
            }
            context.writeArtifact(ARTIFACT, text.toString().getBytes(StandardCharsets.UTF_8));
        }
    }
}

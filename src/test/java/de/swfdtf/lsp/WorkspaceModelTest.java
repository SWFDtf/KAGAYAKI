package de.swfdtf.lsp;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link WorkspaceModel} ({@code #5245}). */
class WorkspaceModelTest {

    private static Path write(Path file, String text) throws IOException {
        Files.createDirectories(file.getParent());
        return Files.writeString(file, text);
    }

    @Test
    void changingTheProjectFileUpdatesModuleResolution(@TempDir Path dir) throws IOException {
        Path app = dir.resolve("app");
        write(app.resolve("src/main.vjava"), "module main\nfrom util import hilfe\nlabel start:\n    return\n");
        write(app.resolve("assets/bg.png"), "x");
        write(dir.resolve("lib/kagayaki.project"), "{\"sourceRoots\": [\"code\"]}");
        String util = write(dir.resolve("lib/code/util.vjava"), "module util\nexport def hilfe():\n    return 1\n")
                .toUri().toString();
        Path project = write(app.resolve("kagayaki.project"), "{\"sourceRoots\": [\"src\"]}");
        AnalysisDatabase db = new AnalysisDatabase();
        WorkspaceModel model = new WorkspaceModel(app, db, uri -> false);

        assertEquals(Set.of("main"), model.modules().keySet());
        assertEquals(Set.of("util"), model.unresolvedImports());
        assertTrue(model.assets().isEmpty());
        assertFalse(model.reload(), "ohne Änderung");

        Files.writeString(project, "{\"sourceRoots\": [\"src\"], \"dependencies\": [\"../lib\"], "
                + "\"assetDirs\": [\"assets\"]}");
        assertTrue(model.reload());
        assertEquals(Set.of("main", "util"), model.modules().keySet());
        assertEquals(Set.of("util"), model.importGraph().get("main"));
        assertEquals(Set.of(), model.unresolvedImports());
        assertEquals(util, db.moduleIndex().get("util"));
        assertEquals(1, model.assets().size());

        Files.writeString(project, "{ kaputt");
        assertFalse(model.reload());
        assertFalse(model.problems().isEmpty());
        assertEquals(util, db.moduleIndex().get("util"), "altes Modell bleibt bei Formatfehlern");

        Files.writeString(project, "{\"sourceRoots\": [\"src\"]}");
        assertTrue(model.reload());
        assertEquals(Set.of("util"), model.unresolvedImports());
        assertFalse(db.moduleIndex().containsKey("util"));
    }
}

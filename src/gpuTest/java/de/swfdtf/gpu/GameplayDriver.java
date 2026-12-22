package de.swfdtf.gpu;

import de.swfdtf.core.EngineApplication;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.ui.GameRuntimeCoordinator;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;

/** Test-Helfer: echtes Demo-Spiel („Schneewittchen“) starten und wie ein Spieler weiterklicken. */
public final class GameplayDriver {

    private GameplayDriver() {
    }

    /**
     * Kopiert das Demo-Projekt, damit keine Spielstände im Repository entstehen.
     *
     * @param target Zielverzeichnis
     * @return Zielverzeichnis
     * @throws IOException bei Kopierfehlern
     */
    public static Path copyDemo(Path target) throws IOException {
        Path source = Path.of("demo", "project");
        Files.walkFileTree(source, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                String name = dir.getFileName().toString();
                if (name.equals("build") || name.equals("dist") || name.equals("saves")) {
                    return FileVisitResult.SKIP_SUBTREE;
                }
                Files.createDirectories(target.resolve(source.relativize(dir).toString()));
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                Files.copy(file, target.resolve(source.relativize(file).toString()));
                return FileVisitResult.CONTINUE;
            }
        });
        return target;
    }

    /**
     * Startet die Skript-Sitzung.
     *
     * @param app initialisierte Engine
     * @return Sitzung
     */
    public static ScriptSession start(EngineApplication app) {
        ScriptSession session = ((GameRuntimeCoordinator) app.getGameHost()).getSession();
        session.start();
        return session;
    }

    /**
     * Ein Frame Spielbetrieb; alle 30 Frames ein Klick (bzw. die erste Menüoption).
     *
     * @param app     Engine
     * @param session Sitzung
     * @param frame   laufende Frame-Nummer
     */
    public static void step(EngineApplication app, ScriptSession session, long frame) {
        if (frame % 30 == 29) {
            try {
                if (frame % 90 == 89) {
                    session.choose(0);
                } else {
                    session.advance();
                }
            } catch (IllegalStateException | IllegalArgumentException | IndexOutOfBoundsException e) {
                // Kein Menü bzw. Ende des Skripts: von vorn beginnen.
                session.advance();
            }
        }
        app.stepOnce(1.0 / 60.0);
    }
}

package de.swfdtf.web.stage3d;

import de.swfdtf.web.build.WebBuild;
import de.swfdtf.web.harness.WebPages;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import javax.imageio.ImageIO;

/** Kleines 3D-Projekt fuer die Browser-Tests, ueber den echten {@code webBuild}-Weg gebaut. */
final class Stage3DTestProject {

    private static final String SCRIPT = """
            object3d kiste:
                box 1 2.4 1
                color "#e01010"
                on_click jump kiste_an

            object3d marke:
                billboard 1.2 1.2
                texture "marke.png"

            object3d schluessel:
                mesh "schluessel.glb"
                scale 2

            room3d raum:
                floor 30 30 color "#206020"
                sky3d "#2040c0"
                spawn3d kiste at 0 0 -4
                spawn3d marke at -2 0.4 -4
                spawn3d schluessel at 2 1 -4

            label start:
                scene3d raum
                zone3d tor at 4 0 -2 size 2 2 8 jump durch
                explore3d

            label kiste_an:
                "Die Kiste ist offen {action:interact}."
                explore3d

            label durch:
                "Durch das Tor."
                set3d player position 0 0 0
                explore3d
            """;

    private Stage3DTestProject() {
    }

    /** Baut nach {@code build/web/<name>/demo-vn/}; {@code mode} wie bei {@link WebBuild}. */
    static Path build(String name, String mode) throws IOException {
        Path project = WebPages.workDir(name + "-project");
        Files.createDirectories(project.resolve("assets/images"));
        Files.createDirectories(project.resolve("assets/models"));
        Files.writeString(project.resolve("main.vjava"), SCRIPT);
        Files.writeString(project.resolve("project.vjava.json"), "{\"title\": \"3D-Test\"}");
        Files.copy(Path.of("3d-dem/assets/models/schluessel.glb"), project.resolve("assets/models/schluessel.glb"),
                StandardCopyOption.REPLACE_EXISTING);
        BufferedImage mark = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = mark.createGraphics();
        g.setColor(Color.YELLOW);
        g.fillRect(16, 16, 32, 32);
        g.dispose();
        ImageIO.write(mark, "png", project.resolve("assets/images/marke.png").toFile());
        Path out = WebPages.workDir(name);
        WebBuild.main(new String[] {out.toString(), project.toString(), mode});
        return out.resolve("demo-vn");
    }
}

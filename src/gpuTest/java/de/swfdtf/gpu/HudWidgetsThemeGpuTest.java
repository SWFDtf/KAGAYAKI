package de.swfdtf.gpu;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.math.Rect2f;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.parser.VJavaParser;
import de.swfdtf.ui.CompassBarWidget;
import de.swfdtf.ui.DataTableWidget;
import de.swfdtf.ui.InventoryMatrixWidget;
import de.swfdtf.ui.RadialMenuWidget;
import de.swfdtf.ui.Screen;
import de.swfdtf.ui.ScreenAstBuilder;
import de.swfdtf.ui.UiNode;
import de.swfdtf.ui.UiThemeTokenSheet;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.lwjgl.opengl.GL11;

import java.nio.ByteBuffer;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Rendert die Widgets aus {@code #1837}–{@code #1840} und den Theme-Wechsel {@code #1842} mit echter GL-Pipeline. */
class HudWidgetsThemeGpuTest {

    private static final String SCRIPT = """
            theme red:
                --color-accent = "#ff0000"
            theme green:
                --color-accent = "#00ff00"
            screen swatch():
                frame:
                    xsize 400
                    ysize 300
                    background "var(--color-accent)"
            """;

    @Test
    @Timeout(value = 60, unit = TimeUnit.SECONDS)
    void themeSwitchIsVisibleInTheVeryNextFrame() {
        try (GlTestContext gl = GlTestContext.create(1280, 720); FontManager fonts = new FontManager()) {
            RenderPipeline2D pipeline = new RenderPipeline2D();
            pipeline.init(1280, 720);
            try {
                VJavaAst.ScriptFileAst ast = VJavaParser.parse(Path.of("swatch.vjava"), SCRIPT);
                UiThemeTokenSheet sheet = new UiThemeTokenSheet();
                sheet.load(ast.configValues());
                sheet.activate("red");
                Screen screen = ScreenAstBuilder.build(ast.screens().get(0), null, action -> { }, sheet);
                screen.layout(1280.0f, 720.0f);
                Rect2f frame = screen.getRoot().getChildren().get(0).getBounds();
                int x = Math.round(frame.x() + frame.width() * 0.5f);
                int y = Math.round(frame.y() + frame.height() * 0.5f);

                int[] before = renderAndRead(pipeline, fonts, screen.getRoot(), x, y);
                sheet.activate("green");
                int[] after = renderAndRead(pipeline, fonts, screen.getRoot(), x, y);

                assertTrue(before[0] > 200 && before[1] < 60, "rot: " + before[0] + "," + before[1]);
                assertTrue(after[1] > 200 && after[0] < 60, "grün: " + after[0] + "," + after[1]);
                gl.assertNoGlError();
            } finally {
                pipeline.dispose();
            }
        }
    }

    @Test
    @Timeout(value = 60, unit = TimeUnit.SECONDS)
    void hudWidgetsRenderWithoutGlError() {
        try (GlTestContext gl = GlTestContext.create(1280, 720); FontManager fonts = new FontManager()) {
            RenderPipeline2D pipeline = new RenderPipeline2D();
            pipeline.init(1280, 720);
            try {
                CompassBarWidget compass = new CompassBarWidget();
                compass.putMarker("m", CompassBarWidget.MarkerKind.NPC, new Vector3f(0.0f, 0.0f, -5.0f));
                compass.layout(new Rect2f(0.0f, 0.0f, 1280.0f, 60.0f));
                int[] needle = renderAndRead(pipeline, fonts, compass, 640, 30);
                assertTrue(needle[2] > 200, "Mittelnadel sichtbar: " + needle[2]);

                RadialMenuWidget radial = new RadialMenuWidget(List.of(
                        new RadialMenuWidget.Item("A", null, List.of()),
                        new RadialMenuWidget.Item("B", null, List.of())));
                radial.layout(new Rect2f(0.0f, 0.0f, 600.0f, 600.0f));
                radial.open();
                radial.applyStick(0.0f, -1.0f);
                int[] sector = renderAndRead(pipeline, fonts, radial, 300, 218);
                assertTrue(sector[2] > 180, "gewählter Sektor in Akzentfarbe: " + sector[2]);

                InventoryMatrixWidget inventory = new InventoryMatrixWidget(10, 6, 40.0f);
                inventory.place(new InventoryMatrixWidget.Item("armor", "gear", 2, 3, 1, 1), 0, 0);
                inventory.layout(new Rect2f(0.0f, 0.0f, 400.0f, 240.0f));
                int[] item = renderAndRead(pipeline, fonts, inventory, 60, 100);
                assertTrue(item[2] > 200, "Item sichtbar: " + item[2]);

                DataTableWidget table = new DataTableWidget(new DataTableWidget.Model() {
                    @Override
                    public int rowCount() {
                        return 100;
                    }

                    @Override
                    public double number(int row, int column) {
                        return row;
                    }

                    @Override
                    public String text(int row, int column) {
                        return "r" + row;
                    }
                }, List.of(new DataTableWidget.Column("N", DataTableWidget.ColumnType.NUMBER, 120.0f)));
                table.layout(new Rect2f(0.0f, 0.0f, 400.0f, 200.0f));
                table.getBody().scrollToRow(3);
                table.layout(table.getBounds());
                int[] header = renderAndRead(pipeline, fonts, table, 300, 14);
                assertEquals(0x32, header[2], 3, "Kopfzeile bleibt über dem gescrollten Inhalt");
                gl.assertNoGlError();
            } finally {
                pipeline.dispose();
            }
        }
    }

    private static int[] renderAndRead(
            RenderPipeline2D pipeline, FontManager fonts, UiNode node, int x, int y) {
        pipeline.beginFrame(1280, 720);
        node.render(pipeline, fonts, null, 0.0);
        ByteBuffer pixel = ByteBuffer.allocateDirect(4);
        GL11.glReadPixels(x, 720 - y, 1, 1, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixel);
        pipeline.endFrame();
        return new int[] {pixel.get(0) & 0xff, pixel.get(1) & 0xff, pixel.get(2) & 0xff};
    }
}

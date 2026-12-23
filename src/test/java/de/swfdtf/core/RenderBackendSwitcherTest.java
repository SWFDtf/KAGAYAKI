package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Umschalter-Logik ohne GPU ({@code #5613}). */
class RenderBackendSwitcherTest {

    @Test
    void keepsContentAndSurvivesFailedSwitch() {
        List<RenderDevice> released = new ArrayList<>();
        RenderDevice first = new Gl33RenderDevice();
        RenderBackendSwitcher switcher = new RenderBackendSwitcher(first, released::add);
        switcher.createTarget("scene", 4, 4, RenderTargetFormat.RGBA16F);
        RenderCommandBuffer commands = new RenderCommandBuffer();
        commands.clear(0.25f, 0.5f, 0.75f, 1.0f);
        switcher.submit("scene", commands);
        float[] before = switcher.target("scene").pixels();

        assertThrows(IllegalStateException.class, () -> switcher.switchTo(() -> {
            throw new IllegalStateException("kein Treiber");
        }));
        assertSame(first, switcher.device());

        switcher.switchTo(Gl33RenderDevice::new);
        assertArrayEquals(before, switcher.target("scene").pixels());
        assertSame(first, released.get(0));
    }
}

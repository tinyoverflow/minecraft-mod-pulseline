package me.tinyoverflow.pulseline.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import me.tinyoverflow.pulseline.bar.Look;
import me.tinyoverflow.pulseline.bar.Style;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class SceneTest {
    private static final double WIDTH = 122, HEIGHT = 92;

    private static Scene scene(Style style, double size, double gap) {
        return Scene.of(new Look(style, true, true, Look.Death.BREAK, Look.Fire.CENTER, Look.Effect.HOP, gap, 0, 5, Look.Tempo.NORMAL, size, true), WIDTH, HEIGHT);
    }

    /** Distance between the origins of bar and mob, compared to the mob. */
    private static double distance(Scene scene, Style style) {
        return (style.painter.isBeside() ? scene.mobX() - scene.barX() : HEIGHT - scene.barY()) / scene.zoom();
    }

    @ParameterizedTest @EnumSource(Style.class) void everySizeLooksDifferent(Style style) {
        for (int size = 50; size <= 200; size += 10) {
            var scene = scene(style, size / 100.0, .2);
            assertEquals(size / 100.0, scene.barScale() / scene.zoom(), 1e-9);
        }
    }

    @ParameterizedTest @EnumSource(Style.class) void everyDistanceLooksDifferent(Style style) {
        for (int gap = 1; gap <= 20; gap++) {
            assertEquals(1.5, distance(scene(style, 1, gap / 20.0), style) - distance(scene(style, 1, (gap - 1) / 20.0), style), 1e-9);
        }
    }

    @ParameterizedTest @EnumSource(Style.class) void everythingFits(Style style) {
        for (double size : new double[] {.5, 1, 2}) for (double gap : new double[] {0, .2, 1}) {
            var scene = scene(style, size, gap);
            assertTrue(scene.barY() - style.painter.getTop() * scene.barScale() >= -1e-9, "Top");
            assertTrue(scene.barX() - style.painter.getHalfWidth() * scene.barScale() >= -1e-9, "Left");
            assertTrue(scene.barX() + style.painter.getHalfWidth() * scene.barScale() <= WIDTH + 1e-9, "Right");
        }
    }
}

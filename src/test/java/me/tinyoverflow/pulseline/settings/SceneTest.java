package me.tinyoverflow.pulseline.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import me.tinyoverflow.pulseline.bar.Canvas;
import me.tinyoverflow.pulseline.bar.HealthBar;
import me.tinyoverflow.pulseline.bar.Look;
import me.tinyoverflow.pulseline.bar.Origin;
import me.tinyoverflow.pulseline.bar.Style;
import org.joml.Matrix3x2f;
import org.joml.Vector2f;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class SceneTest {
    private static final double WIDTH = 122, HEIGHT = 100;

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

    /** Remembers how far up something was drawn. */
    private static final class Top extends Canvas {
        private double text = 999, all = 999;

        private Top() { super(new Matrix3x2f()); }

        private double at(float x, float y) { return pose.transformPosition(x, y, new Vector2f()).y; }

        @Override protected void draw(int color, float left, float top, float right, float bottom) {
            if (color >>> 24 > 60) all = Math.min(all, at(left, top));
        }

        @Override protected void write(String letters, float x, float y, int color, int outline, float width) {
            text = Math.min(text, at(x, y - width));
            all = Math.min(all, text);
        }

        @Override protected int measure(String letters) { return letters.length() * 6; }
    }

    /** While it pops up it is a little larger than normal for a moment. */
    @ParameterizedTest @EnumSource(Style.class) void nothingIsCutOffAtTheTop(Style style) {
        for (double size : new double[] {.5, 1, 1.5, 2}) for (double gap : new double[] {0, .2, 1}) for (int texts = 0; texts < 4; texts++) {
            var look = new Look(style, texts % 2 == 1, texts > 1, Look.Death.BREAK, Look.Fire.CENTER, Look.Effect.HOP, gap, 0, 5, Look.Tempo.NORMAL, size, true);
            var scene = Scene.of(look, WIDTH, HEIGHT);
            var bar = new HealthBar(look, "Zombie", Origin.OVERWORLD, 20, 20);
            var canvas = new Top();
            canvas.translate(0, scene.barY()).scale(scene.barScale(), scene.barScale());
            bar.hit(15, true);
            for (int i = 0; i < 120; i++) {
                bar.step(1 / 60.0);
                bar.draw(canvas);
            }
            assertTrue(canvas.text >= 1, "Text at " + canvas.text + ": " + look);
            assertTrue(canvas.all >= 0, "Bar at " + canvas.all + ": " + look);
        }
    }
}

package me.tinyoverflow.pulseline.bar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Comparator;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class HealthBarTest {
    private static final Look LOOK = new Look(Style.BOOK, true, true, Look.Death.BREAK, Look.Fire.CENTER, Look.Effect.HOP, .2, 0, 5, Look.Tempo.NORMAL, 1, true);

    private static HealthBar bar(Look look) { return new HealthBar(look, "Zombie", Origin.OVERWORLD, 20, 20); }

    private static PixelCanvas canvas() { return new PixelCanvas(text -> text.length() * 6); }

    private static PixelCanvas paint(HealthBar bar) {
        var canvas = canvas();
        bar.look().style().painter.paint(canvas, bar);
        return canvas;
    }

    private static int colorAt(PixelCanvas canvas, int x, int y) {
        return canvas.pixels().stream().filter(it -> it.x() == x && it.y() == y).findFirst().map(PixelCanvas.Pixel::color).orElse(0);
    }

    @Test void appearsWithTheHitAndLeavesAfterAWhile() {
        var bar = bar(LOOK);
        assertEquals(0, bar.shown());
        bar.hit(15, false);
        bar.step(1);
        assertEquals(1, bar.shown(), .02);
        bar.step(3.9);
        assertFalse(bar.isFinished());
        bar.step(1.5);
        assertTrue(bar.isFinished());
    }

    @Test void whiteGrowsStaysAndRunsAway() {
        var bar = bar(LOOK);
        bar.hit(10, false);
        assertEquals(new HealthBar.Loss(20, 20), bar.loss());
        bar.step(.25);
        assertEquals(10, bar.loss().color(), 1e-6);
        assertEquals(20, bar.loss().white(), 1e-6);
        bar.step(1);
        assertEquals(20, bar.loss().white(), 1e-3);
        bar.step(.25);
        assertEquals(10, bar.loss().white(), 1e-3);
    }

    @Test void aSecondHitContinuesFromWhereItIs() {
        var bar = bar(LOOK);
        bar.hit(15, false);
        bar.step(.5);
        bar.hit(10, false);
        assertEquals(15, bar.loss().color(), 1e-6);
        assertEquals(20, bar.loss().white(), 1e-6);
    }

    @Test void healingHasNoWhitePart() {
        var bar = bar(LOOK);
        bar.hit(5, false);
        bar.step(3);
        bar.change(15, 20);
        bar.step(.1);
        assertEquals(bar.loss().color(), bar.loss().white(), 1e-6);
        assertTrue(bar.loss().color() > 5 && bar.loss().color() < 15);
        bar.step(1);
        assertEquals(15, bar.loss().color(), 1e-6);
        assertEquals("15/20", bar.value());
    }

    @Test void theMaximumCanChange() {
        var bar = bar(LOOK);
        bar.change(20, 40);
        assertEquals("20/40", bar.value());
        bar.change(10, 10);
        assertEquals(1, bar.share(), 1e-6);
        assertTrue(bar.loss().white() <= 10);
    }

    @Test void isNeverZeroWhileAlive() {
        var bar = bar(LOOK);
        bar.hit(.2, false);
        assertEquals("1/20", bar.value());
        bar.hit(0, false);
        assertEquals("0/20", bar.value());
    }

    @Test void waitsAfterDeath() {
        var look = new Look(Style.BOOK, true, true, Look.Death.BREAK, Look.Fire.CENTER, Look.Effect.HOP, .2, 2, 5, Look.Tempo.FAST, 1, true);
        var bar = bar(look);
        bar.hit(0, false);
        bar.step(1.9);
        assertFalse(bar.isFinished());
        bar.step(1);
        assertTrue(bar.isFinished());
    }

    @Test void keepsItsLookWhenDead() {
        var bar = bar(LOOK);
        bar.hit(0, false);
        bar.setLook(LOOK.withDeath(Look.Death.BURN));
        assertEquals(Look.Death.BREAK, bar.look().death());
    }

    @Test void withoutAnimationsItIsJustThere() {
        var bar = bar(LOOK);
        bar.setAnimated(false);
        bar.hit(10, true);
        assertEquals(new HealthBar.Loss(10, 10), bar.loss());
        bar.step(.01);
        assertEquals(1, bar.shown());
        bar.hit(0, false);
        bar.step(.05);
        assertTrue(bar.isFinished());
    }

    /** Draws everything a bar can go through. Nothing may be cut off, so every pixel has to be inside of what is captured. */
    @ParameterizedTest @EnumSource(Style.class) void everyStyleSurvivesAFight(Style style) {
        for (var death : Look.Death.values()) for (var fire : Look.Fire.values()) for (double max : new double[] {1, 20, 500}) {
            var bar = new HealthBar(LOOK.withStyle(style).withDeath(death).withFire(fire), "Zombie", Origin.NETHER, max, max);
            for (double life = max * .75; life >= 0; life -= max * .25) {
                bar.hit(life, true);
                for (int i = 0; i < 6; i++) {
                    bar.step(.05);
                    bar.draw(canvas());
                }
            }
            assertTrue(bar.isDead());
            for (int i = 0; i < 60; i++) {
                bar.step(.05);
                bar.draw(canvas());
            }
            assertTrue(bar.isFinished(), style + " " + death);
            for (var pixel : paint(bar).pixels()) {
                assertTrue(Math.abs(pixel.x()) < 100 && pixel.y() > -40 && pixel.y() < 30, pixel.toString());
            }
        }
    }

    @Test void theBookHasTheSameMarginEverywhereWithoutText() {
        var canvas = paint(bar(LOOK.withName(false).withValue(false)));
        int border = 0xff5a4330;
        var frame = canvas.pixels().stream().filter(it -> it.color() == border).toList();
        // The shadow is one pixel further at the right and two at the bottom.
        var sign = canvas.pixels().stream().filter(it -> it.color() == 0xff6d4324).toList();
        assertEquals(5, min(frame, true) - min(sign, true));
        assertEquals(5, min(frame, false) - min(sign, false));
    }

    private static int min(List<PixelCanvas.Pixel> pixels, boolean x) {
        return pixels.stream().map(it -> x ? it.x() : it.y()).min(Comparator.naturalOrder()).orElseThrow();
    }

    @Test void thePaperOfTheScrollDoesNotMove() {
        var full = bar(LOOK.withStyle(Style.SCROLL).withName(false).withValue(false));
        full.touch();
        full.step(2);
        var half = bar(LOOK.withStyle(Style.SCROLL).withName(false).withValue(false));
        half.hit(10, false);
        half.step(2);
        for (int x = -18; x < 18; x++) for (int y : new int[] {-4, -3, 6, 7, 8}) assertEquals(colorAt(paint(full), x, y), colorAt(paint(half), x, y), x + ", " + y);
    }

    @Test void longNamesMakeTheBookWider() {
        var bar = new HealthBar(LOOK, "A very long name of a mob", Origin.OVERWORLD, 20, 20);
        var canvas = paint(bar);
        int right = canvas.pixels().stream().mapToInt(PixelCanvas.Pixel::x).max().orElseThrow();
        assertTrue(canvas.letters().stream().allMatch(it -> it.x() + it.width() < right), "Text outside of the paper");
    }

    @Test void damageIsAWholeNumber() {
        assertEquals("1", HitEffects.format(.2));
        assertEquals("7", HitEffects.format(6.6));
    }
}

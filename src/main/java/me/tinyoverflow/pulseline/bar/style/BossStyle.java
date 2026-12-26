package me.tinyoverflow.pulseline.bar.style;

import me.tinyoverflow.pulseline.bar.Canvas;
import me.tinyoverflow.pulseline.bar.Colors;
import me.tinyoverflow.pulseline.bar.HealthBar;
import me.tinyoverflow.pulseline.bar.Origin;
import me.tinyoverflow.pulseline.bar.Painter;

/** Big, for strong opponents. */
public final class BossStyle extends Painter {
    private static final int DARK = 0xff150e0c;

    public BossStyle() { super(62); }

    @Override public int getTop() { return 12; }

    private static void gem(Canvas c, double x, int y, int radius, int color, int light) {
        for (int i = -radius; i <= radius; i++) {
            int half = radius - Math.abs(i);
            c.rect(i < 0 ? light : color, x - half - .5, y + i, half * 2 + 1, 1);
        }
    }

    @Override
    public void paint(Canvas c, HealthBar bar) {
        Origin metal = bar.origin();
        boolean alive = bar.life() > 0;
        double danger = bar.share() < .3 && !bar.isDead() ? bar.isAnimated() ? .5 + .5 * Math.sin(bar.age() * 7) : .5 : 0;
        c.rect(Colors.fade(0xffe63223, .15 * danger), -70, -7, 140, 22);
        c.rect(DARK, -64, -4, 128, 16);
        c.rect(metal.dark, -63, -3, 126, 14);
        c.rect(metal.color, -63, -3, 126, 2);
        c.rect(metal.light, -63, -3, 126, 1);
        c.rect(metal.color, -63, 9, 126, 1);
        c.rect(DARK, -59, -1, 118, 10);
        fill(c, bar, -58, 0, 116, 8, Colors.mix(0xffb3262b, 0xffff5a3c, danger * .5));
        for (int i = 1; i < 10; i++) c.rect(0x80140a08, -58 + Math.round(11.6 * i), 0, 1, i == 5 ? 8 : 3);
        for (int side = -1; side <= 1; side += 2) {
            gem(c, side * 64, 4, 10, DARK, DARK);
            gem(c, side * 64, 4, 9, metal.dark, metal.color);
            gem(c, side * 64, 4, 6, DARK, DARK);
            gem(c, side * 64, 4, 4, alive ? 0xffa3201f : 0xff4a3a38, alive ? 0xffff6a55 : 0xff6a5a58);
            for (int i = 0; i < 3; i++) {
                c.rect(DARK, side * (46 - i * 9) - 3, -7 + i, 7, 3);
                c.rect(i == 0 ? metal.light : metal.color, side * (46 - i * 9) - 2, -6 + i, 5, 2);
            }
        }
        gem(c, 0, -5, 7, DARK, DARK);
        gem(c, 0, -5, 6, metal.dark, metal.light);
        gem(c, 0, -5, 3, alive ? Colors.mix(0xffa3201f, 0xffff6a55, danger) : 0xff4a3a38, alive ? 0xffff8a78 : 0xff6a5a58);
        if (bar.look().value()) centered(c, bar.value(), 0, 1, Colors.WHITE, 0xff3a1210);
        if (bar.look().name()) {
            int w = c.width(bar.name());
            centered(c, bar.name(), 0, -22, 0xfff6e7bd, 0xff1b1210);
            for (int side = -1; side <= 1; side += 2) {
                double x = side > 0 ? w / 2 + 5 : -w / 2 - 25;
                c.rect(0xff1b1210, x, -20, 20, 3);
                c.rect(metal.color, x + 1, -19, 18, 1);
                gem(c, side * (w / 2 + 7), -19, 2, metal.color, metal.light);
            }
        }
    }
}

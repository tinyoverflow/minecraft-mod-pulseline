package me.tinyoverflow.pulseline.bar.style;

import me.tinyoverflow.pulseline.bar.Canvas;
import me.tinyoverflow.pulseline.bar.HealthBar;
import me.tinyoverflow.pulseline.bar.Origin;
import me.tinyoverflow.pulseline.bar.Painter;

/** The liquid splashes with every hit. */
public final class PotionStyle extends Painter {
    private static final int RADIUS = 10;
    private static final int CENTER = 1;
    private static final int DARK = 0xff1a2830;
    private static final int GLASS = 0xff8fb2bd;

    public PotionStyle() { super(10); }

    @Override public int getTop() { return 19; }

    @Override
    protected void hit(HealthBar bar) {
        boolean dead = bar.isDead();
        var random = bar.random();
        for (int k = 0; k < (dead ? 16 : 5); k++) {
            bar.spark(dead ? bar.look().delay() : .05, .6, (random.nextDouble() - .5) * 8, dead ? 0 : -16, (random.nextDouble() - .5) * 60, -30 - random.nextDouble() * 30, 90,
                dead ? k % 2 == 0 ? GLASS : 0xffc4dde4 : 0xffcc322d, k % 3 == 0 ? 2 : 1);
        }
    }

    /** Half of the width of the bottle at this height. */
    private static int half(int y) {
        return (int) Math.round(Math.sqrt(Math.max(0, (RADIUS + .4) * (RADIUS + .4) - (y - CENTER) * (y - CENTER))));
    }

    private static double level(HealthBar bar, double life) {
        return (2 * RADIUS + 1) * life / bar.max();
    }

    @Override
    public void paint(Canvas c, HealthBar bar) {
        Origin metal = bar.origin();
        HealthBar.Loss loss = bar.loss();
        int bottom = CENTER + RADIUS;
        for (int y = CENTER - RADIUS - 1; y <= bottom + 1; y++) {
            int half = Math.abs(y - CENTER) > RADIUS ? 4 : half(y) + 1;
            c.rect(DARK, -half, y, half * 2, 1);
        }
        c.rect(DARK, -5, -15, 10, 6);
        c.rect(DARK, -4, -19, 8, 4);
        for (int y = CENTER - RADIUS; y <= bottom; y++) c.rect(GLASS, -half(y), y, half(y) * 2, 1);
        c.rect(GLASS, -4, -14, 8, 5);
        double tilt = bar.isAnimated() ? Math.sin(bar.lossTime() * 15) * Math.exp(-bar.lossTime() * 2.2) * .24 * bar.power() : 0;
        for (int x = -RADIUS; x < RADIUS; x++) {
            // The part of this column that is inside of the bottle.
            int from = CENTER - RADIUS;
            while (from <= CENTER && (x < -half(from) || x >= half(from))) from++;
            int to = 2 * CENTER - from + 1;
            double wave = tilt * (x + .5) + (bar.isAnimated() ? Math.sin(bar.age() * 3 + x * .7) * .35 : 0);
            int red = Math.clamp(Math.round(bottom + 1 - level(bar, loss.color()) - (loss.color() > 0 ? wave : 0)), from, to);
            int white = Math.clamp(Math.round(bottom + 1 - level(bar, loss.white()) - (loss.white() > 0 ? wave : 0)), from, red);
            c.rect(0xfff9dcd6, x, white, 1, red - white);
            if (red >= to) continue;
            c.rect(0xffff8374, x, red, 1, 1);
            for (int y = red + 1; y < to;) {
                boolean shade = x > half(y) - 4 || y > bottom - 3;
                int end = y + 1;
                while (end < to && (x > half(end) - 4 || end > bottom - 3) == shade) end++;
                c.rect(shade ? 0xff9c211f : 0xffcc322d, x, y, 1, end - y);
                y = end;
            }
        }
        if (bar.isAnimated()) for (int i = 0; i < 4; i++) {
            double y = bottom - 1 - (bar.age() * (5 + i) + i * 5) % 16;
            if (y > bottom + 2 - level(bar, loss.color())) c.rect(0xffff9c8c, -5 + i * 3, Math.round(y), 1, 1);
        }
        c.rect(0xffe9f7fb, -7, -4, 1, 5);
        c.rect(0xffe9f7fb, -6, -6, 2, 2);
        c.rect(0xffc4dde4, -3, -13, 1, 4);
        c.rect(metal.color, -5, -10, 10, 2);
        c.rect(metal.light, -5, -10, 10, 1);
        c.rect(metal.dark, 4, -9, 1, 1);
        c.rect(0xff9a6a40, -3, -18, 6, 4);
        c.rect(0xffc08d5a, -3, -18, 6, 1);
        c.rect(0xff6d4324, 2, -17, 1, 3);
        above(c, bar, -29);
    }
}

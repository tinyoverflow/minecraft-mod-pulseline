package me.tinyoverflow.pulseline.bar.style;

import me.tinyoverflow.pulseline.bar.Canvas;
import me.tinyoverflow.pulseline.bar.HealthBar;
import me.tinyoverflow.pulseline.bar.Origin;
import me.tinyoverflow.pulseline.bar.Painter;

/** Burns down with the life. The scale next to it shows how long it was. */
public final class CandleStyle extends Painter {
    private static final int FULL = 19;
    private static final int BASE = 7;
    private static final int DARK = 0xff1b1210;
    private static final int SHINE = 0xffe98579;
    /** Left end and width of each row, from the bottom to the top. */
    private static final double[][] FLAME = {{-1, 2}, {-2, 4}, {-3, 6}, {-3, 6}, {-2, 5}, {-1, 3}, {-.5, 2}, {0, 1}};

    public CandleStyle() { super(12); }

    @Override public int getTop() { return 24; }

    @Override
    protected void hit(HealthBar bar) {
        if (!bar.isDead()) return;
        int top = BASE - (int) Math.round(FULL * bar.lossFrom() / bar.max());
        for (int k = 0; k < 14; k++) {
            bar.spark(k * .05, .8, (k % 3 - 1) * .7, top - 3, Math.sin(k * 1.7) * 5, -22 - k % 4 * 3, 0, k % 2 == 0 ? 0xffb5aea6 : 0xff8d8680, k % 3 == 0 ? 1 : 2);
        }
    }

    @Override
    public void paint(Canvas c, HealthBar bar) {
        Origin metal = bar.origin();
        HealthBar.Loss loss = bar.isDead() ? new HealthBar.Loss(bar.lossFrom(), bar.lossFrom()) : bar.loss();
        int white = (int) Math.round(FULL * loss.white() / bar.max());
        int wax = Math.min(white, (int) Math.round(FULL * loss.color() / bar.max()));
        int top = BASE - white;
        boolean burns = bar.life() > 0;
        double age = bar.isAnimated() ? bar.age() : 0;
        if (burns) for (int radius : new int[] {15, 10}) {
            double size = radius + Math.sin(age * 9) * .8;
            for (int y = -radius; y < radius; y++) {
                double half = Math.sqrt(Math.max(0, size * size - (y + .5) * (y + .5)));
                c.rect(0x24ffc460, -half, top - 5 + y, half * 2, 1);
            }
        }
        c.rect(DARK, 10, BASE - FULL - 1, 3, FULL + 1);
        c.rect(metal.color, 11, BASE - FULL, 1, FULL);
        for (int i = 0; i <= 4; i++) c.rect(metal.light, 9, BASE - Math.round(FULL * i / 4f) - (i == 0 ? 1 : 0), 3, 1);
        c.rect(DARK, -13, 6, 26, 6);
        c.rect(metal.color, -12, 7, 24, 2);
        c.rect(metal.light, -12, 7, 24, 1);
        c.rect(metal.dark, -9, 9, 18, 2);
        if (white > 0) {
            c.rect(0xff2a100e, -6, top - 1, 12, white + 1);
            c.rect(0xfff7d6d0, -5, top, 10, white);
            c.rect(0xffb8322c, -5, BASE - wax, 10, wax);
            c.rect(0xffdc6257, -5, BASE - wax, 2, wax);
            c.rect(0xff86201d, 3, BASE - wax, 2, wax);
        }
        if (wax > 1) {
            c.rect(SHINE, -5, BASE - wax, 10, 1);
            double[][] drops = {{-6, .55}, {1, .3}, {5, .7}};
            for (double[] drop : drops) {
                long length = Math.round(Math.min(wax - 1, 3 + FULL * drop[1] * .6));
                c.rect(0xffcf4b42, drop[0], BASE - wax, 1, length);
                c.rect(SHINE, drop[0], BASE - wax + length - 1, 1, 1);
            }
        }
        c.rect(0xff2a1c18, -.5, top - 3, 1, 3);
        if (burns) flame(c, bar, top, age);
        above(c, bar, -29);
    }

    private static void flame(Canvas c, HealthBar bar, int top, double age) {
        double lean = bar.isAnimated() ? Math.sin(bar.lossTime() * 18) * Math.exp(-bar.lossTime() * 3) * 3 + Math.sin(age * 7) * .5 : 0;
        int tall = Math.sin(age * 13) > .2 ? 1 : 0;
        for (int i = 0; i < FLAME.length; i++) {
            c.rect(i == 3 ? 0xffff9f35 : i == 7 ? 0xffe0562b : 0xffff8a2b, Math.round(FLAME[i][0] + lean * i / 6), top - 3 - i - (i > 3 ? tall : 0), FLAME[i][1], 1 + (i == 4 ? tall : 0));
        }
        c.rect(0xffffd35c, Math.round(-1 + lean * .3), top - 6, 3, 3);
        c.rect(0xfffff3c4, Math.round(lean * .2), top - 5, 1, 2);
    }
}

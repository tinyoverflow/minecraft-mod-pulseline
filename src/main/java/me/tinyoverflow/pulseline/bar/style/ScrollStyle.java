package me.tinyoverflow.pulseline.bar.style;

import me.tinyoverflow.pulseline.bar.Canvas;
import me.tinyoverflow.pulseline.bar.Colors;
import me.tinyoverflow.pulseline.bar.HealthBar;
import me.tinyoverflow.pulseline.bar.Origin;
import me.tinyoverflow.pulseline.bar.Painter;

/** The paper lies still, and its two rolls move over it and cover it. Their distance is the life. */
public final class ScrollStyle extends Painter {
    private static final int FULL = 86;

    public ScrollStyle() { super(46); }

    @Override public boolean unrolls() { return true; }
    @Override public int getTop() { return 10; }

    @Override
    public void paint(Canvas c, HealthBar bar) {
        Origin metal = bar.origin();
        // The dead mob rolled up its scroll, but the part it lost stays to fall apart.
        HealthBar.Loss loss = bar.isDead() ? new HealthBar.Loss(0, bar.lossFrom()) : bar.loss();
        double open = Math.clamp(bar.shown(), 0, 1.04);
        int life = (int) Math.round(FULL / 2.0 * loss.color() / bar.max() * open);
        int end = (int) Math.round(FULL / 2.0 * loss.white() / bar.max() * open);
        int roll = 4 + (int) Math.round(3 * Math.clamp(1 - end * 2.0 / FULL, 0, 1));
        int color = Colors.ofLife(loss.color() / bar.max());
        c.rect(0x40000000, -end + 1, 10, end * 2, 1);
        c.clip(-end, -5, end * 2, 15, () -> {
            c.rect(0xff6d4324, -50, -5, 100, 15);
            c.rect(0xfff3e6c4, -50, -4, 100, 13);
            c.rect(0xfffaf3de, -50, -4, 100, 1);
            c.rect(0xffd9c394, -50, 8, 100, 1);
            for (int i = 0; i < 10; i++) c.rect(0xffe6d6ae, i * 37 % FULL - 43, i % 2 == 0 ? 7 : -3, 3, 1);
            c.rect(0xff5a4330, -50, -1, 100, 7);
            c.rect(bar.isDead() ? 0xffcdb98d : Colors.mix(color, Colors.WHITE, .82), -50, 0, 100, 5);
            c.rect(color, -life, 0, life * 2, 5);
            c.rect(0x52ffffff, -50, 0, 100, 1);
            c.rect(0x42000000, -50, 4, 100, 1);
            c.rect(0x385a3c1e, -end, -4, 2, 13);
            c.rect(0x385a3c1e, end - 2, -4, 2, 13);
        });
        for (int x : new int[] {-end - roll, end}) {
            c.rect(0xff6d4324, x - 1, -8, roll + 2, 20);
            c.rect(0xffe3cfa0, x, -7, roll, 18);
            c.rect(0xfffaf3de, x + 1, -7, 1, 18);
            c.rect(0xffb99a66, x + roll - 1, -7, 1, 18);
            c.rect(metal.dark, x, -10, roll, 2);
            c.rect(metal.light, x, -10, roll, 1);
            c.rect(metal.dark, x, 12, roll, 2);
            c.rect(metal.color, x, 12, roll, 1);
        }
        above(c, bar, -20);
    }
}

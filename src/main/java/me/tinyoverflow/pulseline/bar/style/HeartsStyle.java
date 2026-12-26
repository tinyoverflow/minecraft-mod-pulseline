package me.tinyoverflow.pulseline.bar.style;

import me.tinyoverflow.pulseline.bar.Canvas;
import me.tinyoverflow.pulseline.bar.Colors;
import me.tinyoverflow.pulseline.bar.HealthBar;
import me.tinyoverflow.pulseline.bar.Origin;
import me.tinyoverflow.pulseline.bar.Painter;

/** At most ten hearts. Those that were hit burst from right to left. */
public final class HeartsStyle extends Painter {
    private static final String[] HEART = {"011000110", "111101111", "111111111", "111111111", "011111110", "001111100", "000111000", "000010000"};

    /** Life now and before in halves of hearts. */
    private record Row(int count, double x, int now, int before) {
        static Row of(HealthBar bar) {
            int count = (int) Math.clamp(Math.ceil(bar.max() / 2), 1, 10);
            double half = bar.max() / count / 2;
            return new Row(count, -(count * 10 - 1) / 2.0, (int) Math.ceil(bar.life() / half - 1e-6), (int) Math.ceil(bar.lifeBefore() / half - 1e-6));
        }

        int now(int heart) { return Math.clamp(now - 2L * heart, 0, 2); }
        int before(int heart) { return Math.clamp(before - 2L * heart, 0, 2); }

        /** Seconds after the hit. */
        double burst(int heart) { return .1 + ((before + 1) / 2 - 1 - heart) * .08; }
    }

    public HeartsStyle() { super(40); }

    @Override
    protected void hit(HealthBar bar) {
        Row row = Row.of(bar);
        for (int i = 0; i < row.count; i++) if (row.before(i) > row.now(i)) for (int k = 0; k < 9; k++) {
            double angle = k / 9.0 * Math.PI * 2 + i;
            bar.spark(bar.isDead() ? 0 : row.burst(i), .5, row.x + i * 10 + 4.5, 6, Math.cos(angle) * 34, Math.sin(angle) * 34 - 12, 70, k % 3 == 0 ? 0xffffb3a6 : 0xffd63a3a, k % 2 == 0 ? 1 : 2);
        }
    }

    @Override
    public void paint(Canvas c, HealthBar bar) {
        Row row = Row.of(bar);
        int edge = bar.origin() == Origin.OVERWORLD ? 0xff1b1210 : bar.origin().dark;
        for (int i = 0; i < row.count; i++) {
            boolean bursting = !bar.isDead() && row.before(i) > row.now(i) && bar.lossTime() < row.burst(i);
            boolean trembles = bar.isAnimated() && !bar.isDead() && bar.share() <= .25;
            c.push().translate(row.x + i * 10 + 4.5, 6 + (trembles ? Math.round(Math.sin(bar.age() * 26 + i * 2.1) * .8) : 0));
            if (bursting) {
                double size = 1 + .45 * bar.lossTime() / row.burst(i);
                c.scale(size, size);
            }
            c.stamp(HEART, edge, -5.5, -4, 9);
            c.stamp(HEART, edge, -3.5, -4, 9);
            c.stamp(HEART, edge, -4.5, -5, 9);
            c.stamp(HEART, edge, -4.5, -3, 9);
            c.stamp(HEART, 0xff4a2c28, -4.5, -4, 9);
            int halves = bursting ? row.before(i) : row.now(i);
            if (halves > 0) {
                c.stamp(HEART, bursting ? Colors.WHITE : 0xffd63a3a, -4.5, -4, halves == 2 ? 9 : 5);
                if (!bursting) c.rect(0xffff9c8c, -3.5, -3, 2, 2);
                if (!bursting && halves == 2) c.rect(0xffa02524, 2.5, 0, 1, 1);
            }
            c.pop();
        }
        above(c, bar, -10);
    }
}

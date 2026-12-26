package me.tinyoverflow.pulseline.bar.style;

import me.tinyoverflow.pulseline.bar.Canvas;
import me.tinyoverflow.pulseline.bar.Colors;
import me.tinyoverflow.pulseline.bar.HealthBar;
import me.tinyoverflow.pulseline.bar.Look;
import me.tinyoverflow.pulseline.bar.Origin;
import me.tinyoverflow.pulseline.bar.Painter;
import me.tinyoverflow.pulseline.bar.Scrap;

/** A bookmark next to the mob. Every hit tears off a piece at the bottom. */
public final class RibbonStyle extends Painter {
    private static final int FULL = 36;
    private static final int TOP = -17;
    private static final int DARK = 0xff1b1210;

    public RibbonStyle() { super(8); }

    @Override public boolean isBeside() { return true; }
    @Override public int getTop() { return 20; }

    private static boolean fallsApart(HealthBar bar) {
        return bar.look().death() == Look.Death.BREAK;
    }

    @Override
    protected void hit(HealthBar bar) {
        if (bar.isDead() && !fallsApart(bar)) return;
        double share = bar.lifeBefore() / bar.max();
        double height = FULL * (bar.lifeBefore() - bar.life()) / bar.max();
        boolean whole = share >= 1;
        bar.scrap(new Scrap(0, TOP + FULL * bar.share() + height / 2, bar.random().nextBoolean() ? 1 : -1, canvas -> {
            for (int x = -5; x < 5; x++) {
                double cut = (x * 7 + 50) % 4;
                canvas.rect(color(Colors.ofLife(share), x), x, -height / 2 - cut, 1, height + (whole ? cut - tip(x) : 0));
            }
        }));
    }

    /** How much shorter it is than in the middle, for the point at the end. */
    private static double tip(int x) { return (5 - Math.abs(x + .5)) * .9; }

    /** With a seam at both sides. */
    private static int color(int color, int x) {
        return x == -5 || x == 4 ? Colors.mix(color, Colors.BLACK, .45) : x == -3 || x == 2 ? Colors.mix(color, Colors.WHITE, .45) : x > 2 ? Colors.mix(color, Colors.BLACK, .18) : color;
    }

    @Override
    public void paint(Canvas c, HealthBar bar) {
        Origin metal = bar.origin();
        double life = bar.isDead() && !fallsApart(bar) ? bar.lifeBefore() : bar.isDead() ? 0 : bar.life();
        c.rect(DARK, -.5, TOP, 1, FULL + 3);
        c.rect(DARK, -3, TOP + FULL + 2, 6, 5);
        c.rect(metal.color, -2, TOP + FULL + 3, 4, 3);
        c.rect(metal.light, -2, TOP + FULL + 3, 4, 1);
        if (life > 0) {
            double length = Math.max(5, FULL * life / bar.max());
            boolean torn = life < bar.max();
            int color = !bar.isDead() && bar.lossTime() < .08 ? Colors.WHITE : Colors.ofLife(life / bar.max());
            double swing = bar.isAnimated() ? Math.sin(bar.lossTime() * 11) * Math.exp(-bar.lossTime() * 2.5) * 5 : 0;
            for (int y = 0; y < length; y++) {
                double wave = bar.isAnimated() ? Math.sin(bar.age() * 2 - y * .14) * 1.3 : 0;
                long moved = Math.round((wave + swing) * y / FULL);
                for (int x = -5; x < 5; x++) if (y < length - (torn ? (x * 7 + 50) % 4 : tip(x))) c.rect(color(color, x), x + moved, TOP + y, 1, 1);
            }
        }
        c.rect(DARK, -10, -20, 20, 4);
        c.rect(metal.color, -9, -19, 18, 2);
        c.rect(metal.light, -9, -19, 18, 1);
        c.rect(metal.light, -10, -20, 2, 4);
        c.rect(metal.dark, 8, -20, 2, 4);
        if (bar.look().name()) centered(c, bar.name(), 0, -30, Colors.WHITE, 0xff1d1a1a);
        if (bar.look().value()) centered(c, bar.value(), 0, 27, Colors.WHITE, 0xff1d1a1a);
    }
}

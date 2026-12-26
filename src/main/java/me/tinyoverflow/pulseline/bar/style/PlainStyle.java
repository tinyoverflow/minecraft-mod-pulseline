package me.tinyoverflow.pulseline.bar.style;

import me.tinyoverflow.pulseline.bar.Canvas;
import me.tinyoverflow.pulseline.bar.Colors;
import me.tinyoverflow.pulseline.bar.HealthBar;
import me.tinyoverflow.pulseline.bar.Origin;
import me.tinyoverflow.pulseline.bar.Painter;

/** Narrow, it hides the least. */
public final class PlainStyle extends Painter {
    public PlainStyle() { super(26); }

    @Override
    public void paint(Canvas c, HealthBar bar) {
        above(c, bar, -4);
        c.rect(bar.origin() == Origin.OVERWORLD ? 0xff15120f : bar.origin().color, -27, 5, 54, 6);
        c.rect(0xff3b342e, -26, 6, 52, 4);
        fill(c, bar, -26, 6, 52, 4, Colors.ofLife(bar.loss().color() / bar.max()));
    }
}

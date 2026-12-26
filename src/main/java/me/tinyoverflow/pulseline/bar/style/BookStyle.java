package me.tinyoverflow.pulseline.bar.style;

import me.tinyoverflow.pulseline.bar.Canvas;
import me.tinyoverflow.pulseline.bar.Colors;
import me.tinyoverflow.pulseline.bar.HealthBar;
import me.tinyoverflow.pulseline.bar.Origin;
import me.tinyoverflow.pulseline.bar.Painter;

/** A paper sign like in the books of the other mods. */
public final class BookStyle extends Painter {
    private static final int BORDER = 0xff5a4330;

    public BookStyle() { super(46); }

    @Override public int getTop() { return 14; }

    @Override
    public void paint(Canvas c, HealthBar bar) {
        Origin metal = bar.origin();
        boolean name = bar.look().name();
        boolean value = bar.look().value();
        boolean text = name || value;
        // Without text there are 5 pixels between the bar and each edge.
        int h = text ? 25 : 17;
        int side = text ? 6 : 5;
        int low = text ? 4 : 5;
        int needed = 14 + (name ? c.width(bar.name()) : 0) + (value ? c.width(bar.value()) : 0) + (name && value ? 8 : 0);
        int w = Math.max(92, needed + needed % 2);
        int x = -w / 2;
        int y = 11 - h;
        c.rect(0x47000000, x + 1, y + 2, w, h);
        c.rect(0xff6d4324, x, y, w, h);
        c.rect(0xfff3e6c4, x + 1, y + 1, w - 2, h - 2);
        c.rect(0xfffaf3de, x + 1, y + 1, w - 2, 1);
        c.rect(0xffd9c394, x + 1, y + h - 2, w - 2, 1);
        for (int i = 0; i < 9; i++) c.rect(0xffe6d6ae, x + 5 + i * 37 % (w - 10), y + 3 + i * 7 % (h - 6), 3, 1);
        for (int left : new int[] {x, x + w - 4}) for (int top : new int[] {y, y + h - 4}) {
            c.rect(metal.color, left, top, 4, 4);
            c.rect(metal.light, left, top, 4, 1);
            c.rect(metal.dark, left, top + 3, 4, 1);
        }
        if (name && value) {
            c.text(bar.name(), x + 7, y + 4, 0xff8f3a26);
            c.text(bar.value(), x + w - 7 - c.width(bar.value()), y + 4, BORDER);
        } else if (text) {
            String only = name ? bar.name() : bar.value();
            c.text(only, -Math.round(c.width(only) / 2.0), y + 4, name ? 0xff8f3a26 : BORDER);
        }
        int top = y + h - low - 7;
        c.rect(BORDER, x + side, top, w - side * 2, 7);
        c.rect(0xffcdb98d, x + side + 1, top + 1, w - side * 2 - 2, 5);
        fill(c, bar, x + side + 1, top + 1, w - side * 2 - 2, 5, Colors.ofLife(bar.loss().color() / bar.max()));
    }
}

package me.tinyoverflow.pulseline.bar.style;

import me.tinyoverflow.pulseline.bar.Canvas;
import me.tinyoverflow.pulseline.bar.Colors;
import me.tinyoverflow.pulseline.bar.HealthBar;
import me.tinyoverflow.pulseline.bar.Origin;
import me.tinyoverflow.pulseline.bar.Painter;

/** A dark frame with a beating heart. */
public final class RpgStyle extends Painter {
    private static final int DARK = 0xff150e0c;
    private static final String[] HEART = {"001100011000", "011110111100", "111111111110", "111111111110", "111111111110", "011111111100", "001111111000", "000111110000", "000011100000", "000001000000"};

    public RpgStyle() { super(46); }

    @Override
    public void paint(Canvas c, HealthBar bar) {
        Origin metal = bar.origin();
        int w = 94;
        int x = -w / 2;
        if (bar.look().name()) centered(c, bar.name(), 4, -11, 0xfff6e7bd, 0xff1b1210);
        c.rect(DARK, x + 6, -1, w - 6, 13);
        c.rect(metal.dark, x + 7, 0, w - 8, 11);
        c.rect(metal.color, x + 7, 0, w - 8, 1);
        c.rect(0xff2a1a17, x + 8, 1, w - 10, 9);
        fill(c, bar, x + 13, 2, w - 16, 7, 0xffc3302c);
        for (int i = 1; i < 4; i++) c.rect(0x8c140a08, x + 13 + Math.round((w - 16) * i / 4f), 2, 1, 7);
        c.rect(DARK, x + w - 3, 2, 5, 7);
        c.rect(metal.color, x + w - 2, 3, 3, 5);
        c.rect(metal.light, x + w - 2, 3, 3, 1);
        if (bar.look().value()) centered(c, bar.value(), 5, 2, Colors.WHITE, 0xff3a1210);
        boolean alive = bar.life() > 0;
        double beat = bar.isAnimated() ? 1 + Math.max(0, Math.sin(bar.age() * (bar.share() < .35 ? 13 : 5))) * .13 : 1;
        c.push().translate(x + 6, 5.5).scale(beat, beat);
        c.stamp(HEART, DARK, -6.5, -5, 12);
        c.stamp(HEART, DARK, -4.5, -5, 12);
        c.stamp(HEART, DARK, -5.5, -6, 12);
        c.stamp(HEART, DARK, -5.5, -4, 12);
        c.stamp(HEART, alive ? 0xffd63a3a : 0xff5a4a48, -5.5, -5, 12);
        c.rect(alive ? 0xffff9c8c : 0xff8a7a78, -3.5, -3, 2, 2);
        c.pop();
    }
}

package me.tinyoverflow.pulseline.bar;

import java.util.List;

/** A bar that breaks, burns or turns into dust. It consists of the pixels it had when the mob died. */
final class Remains {
    /** After that nothing is left, at tempo 1. */
    static final double DURATION = 1.2;
    private static final double BREAK = .75;

    private final Look look;
    private final List<PixelCanvas.Pixel> pixels;
    private final List<PixelCanvas.Letter> letters;
    private double left = Double.MAX_VALUE, right = -Double.MAX_VALUE, top = Double.MAX_VALUE, bottom = -Double.MAX_VALUE;
    /** The way of the fire: where it begins and ends. */
    private double start = Double.MAX_VALUE, stop = -Double.MAX_VALUE;

    Remains(HealthBar bar, Canvas canvas) {
        look = bar.look();
        var capture = new PixelCanvas(canvas::measure);
        look.style().painter.paint(capture, bar);
        pixels = capture.pixels();
        letters = capture.letters();
        for (var pixel : pixels) {
            left = Math.min(left, pixel.x());
            right = Math.max(right, pixel.x());
            top = Math.min(top, pixel.y());
            bottom = Math.max(bottom, pixel.y());
        }
        for (var pixel : pixels) {
            double way = way(pixel.x(), pixel.y());
            start = Math.min(start, way);
            stop = Math.max(stop, way);
        }
    }

    void draw(Canvas canvas, double time) {
        if (time > DURATION) return;
        switch (look.death()) {
            case BREAK -> split(canvas, time);
            case BURN -> burn(canvas, time);
            case DUST -> dust(canvas, time);
        }
    }

    /** Where the crack is at this height. */
    private static double crack(double y) {
        double place = Math.abs(((y + 40) / 8 % 2 + 2) % 2 - 1);
        return 2 - 4 * place;
    }

    private void split(Canvas canvas, double time) {
        if (time > BREAK) return;
        for (int side = -1; side <= 1; side += 2) {
            canvas.push().translate(side * time * 22, time * time * 90).rotate(side * time * 1.1).fade(1 - time / BREAK);
            for (var it : pixels) if (it.x() + .5 > crack(it.y()) == side > 0) canvas.rect(it.color(), it.x(), it.y(), 1, 1);
            for (var it : letters) if (it.centerX() > crack(it.centerY()) == side > 0) letter(canvas, it, it.x(), it.y(), it.color());
            canvas.pop();
        }
    }

    private static void letter(Canvas canvas, PixelCanvas.Letter it, double x, double y, int color) {
        canvas.outlined(it.text(), x, y, color, it.outline(), it.outlineWidth());
    }

    /** Falls apart from left to right and blows away. */
    private void dust(Canvas canvas, double time) {
        for (var it : pixels) {
            double gone = blown(time, it.x(), it.n());
            if (gone >= 1) continue;
            double size = 1 - gone * .4;
            canvas.rect(Colors.fade(it.color(), 1 - gone * gone), it.x() + driftX(gone, it.m()), it.y() + driftY(gone, it.n(), it.m()), size, size);
        }
        for (var it : letters) {
            double gone = blown(time, it.centerX(), it.n());
            if (gone >= 1) continue;
            canvas.push().fade(1 - gone * gone);
            letter(canvas, it, it.x() + driftX(gone, it.m()), it.y() + driftY(gone, it.n(), it.m()), it.color());
            canvas.pop();
        }
    }

    private double blown(double time, double x, double n) {
        return Math.max(0, (time - Math.clamp((x - left) / Math.max(1, right - left), 0, 1) * .35 - n * .12) / .6);
    }

    private static double driftX(double gone, double m) { return gone * gone * (24 + m * 34); }

    private static double driftY(double gone, double n, double m) { return -gone * gone * (6 + n * 30) + Math.sin(gone * 6 + m * 6) * 3 * gone; }

    private double way(double x, double y) {
        return switch (look.fire()) {
            // The distance to a point in the lower part, so the upper corners burn first.
            case CENTER -> -Math.hypot((x - (left + right) / 2) / Math.max(1, (right - left) / 2), (y - top - (bottom - top) * .72) / Math.max(1, (bottom - top) * .72)) * 24;
            case UP -> -y;
            case DOWN -> y;
            case LEFT -> -x;
            case RIGHT -> x;
        };
    }

    /** The embers eat their way through the bar, and sparks rise from it. */
    private void burn(Canvas canvas, double time) {
        boolean center = look.fire() == Look.Fire.CENTER;
        boolean vertical = center || look.fire() == Look.Fire.UP || look.fire() == Look.Fire.DOWN;
        double glow = center ? 4 : vertical ? 5 : 8;
        double coal = glow * 1.6;
        double pace = (stop - start + glow) / .65;
        for (var it : pixels) {
            double rest = rest(it.x(), it.y(), it.n(), center, vertical) + glow * .5 - time * pace;
            if (rest > coal) canvas.rect(it.color(), it.x(), it.y(), 1, 1);
            else if (rest > glow) canvas.rect(Colors.fade(0xff3a1c10, (it.color() >>> 24) / 255.0), it.x(), it.y(), 1, 1);
            else if (rest > 0) canvas.rect(it.n() > .5 ? 0xffffd35c : rest > glow * .45 ? 0xffd9481c : 0xffff8a2b, it.x(), it.y(), 1, 1);
            else if (it.m() > .8) {
                double gone = -rest / pace / .5;
                if (gone < 1) canvas.rect(Colors.fade(it.n() > .6 ? 0xffffd35c : it.n() > .25 ? 0xffff7a26 : 0xff6b5a50, 1 - gone),
                    it.x() + Math.sin(gone * 7 + it.n() * 9) * 4 + (it.n() - .5) * 8 * gone, it.y() - gone * (18 + it.n() * 26), 1, 1);
            }
        }
        for (var it : letters) {
            // A letter above the bar burns together with its edge.
            double rest = rest(Math.clamp(it.centerX(), left, right), Math.clamp(it.centerY(), top, bottom), it.n(), center, vertical) + glow * .5 - time * pace;
            if (rest > 0) letter(canvas, it, it.x(), it.y(), rest > coal ? it.color() : rest > glow ? 0xff3a1c10 : 0xffff8a2b);
        }
    }

    private double rest(double x, double y, double n, boolean center, boolean vertical) {
        double wave = center ? Math.sin(x * .23 + y * .31) * 1.3 + Math.sin(x * .11 - y * .47 + 1) * 1.5
            : vertical ? Math.sin(x * .21) * 1.6 + Math.sin(x * .083 + 1) * 2.2 : Math.sin(y * .55) * 3 + Math.sin(y * .23 + x * .1) * 4;
        return way(x, y) - start + wave + n * (vertical ? 2.5 : 5);
    }
}

package me.tinyoverflow.pulseline.bar;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** The numbers that pop out of a mob, and the sparks of critical hits. The middle of the mob is at the origin. */
public final class HitEffects {
    private static final double LIFE = 1.15;

    private static final class Number {
        private final String text;
        private final boolean critical;
        private final Look.Effect effect;
        private final int side;
        private final double x;
        private double time;

        private Number(String text, boolean critical, Look.Effect effect, int side, double x) {
            this.text = text;
            this.critical = critical;
            this.effect = effect;
            this.side = side;
            this.x = x;
        }
    }

    private final Random random = new Random();
    private final List<Number> numbers = new ArrayList<>();
    private final List<Spark> sparks = new ArrayList<>();
    private boolean animated = true;
    private double spread = 1;

    public void setAnimated(boolean animated) { this.animated = animated; }

    /** How far the numbers fly to the side, 1 is normal. */
    public void setSpread(double spread) { this.spread = spread; }

    /** @param beside the bar hangs at the left, so the numbers fly to the right */
    public void add(double damage, boolean critical, Look.Effect effect, boolean beside) {
        if (effect != Look.Effect.OFF) {
            int side = beside || random.nextBoolean() ? 1 : -1;
            double distance = switch (effect) {
                case HOP -> 16;
                case RISE -> 40;
                default -> 4;
            };
            numbers.add(new Number(format(damage) + (critical ? "!" : ""), critical, effect, side, side * (distance + random.nextDouble() * 8)));
        }
        if (critical && animated) for (int i = 0; i < 12; i++) {
            double angle = i / 12.0 * Math.PI * 2;
            sparks.add(new Spark(0, .45, 0, 0, Math.cos(angle) * 85, Math.sin(angle) * 85, 0, i % 2 == 0 ? Colors.WHITE : 0xfff6d583, 2));
        }
    }

    /** Whole numbers. Even the smallest scratch counts as one. */
    static String format(double damage) {
        return String.valueOf(Math.max(1, Math.round(damage)));
    }

    public void step(double seconds) {
        numbers.removeIf(it -> (it.time += seconds) >= LIFE);
        sparks.removeIf(it -> !it.step(seconds));
    }

    public boolean isFinished() {
        return numbers.isEmpty() && sparks.isEmpty();
    }

    public void draw(Canvas canvas) {
        for (Spark spark : sparks) spark.draw(canvas);
        for (Number number : numbers) draw(canvas, number);
    }

    private void draw(Canvas canvas, Number number) {
        double t = number.time;
        double x = number.x;
        double y = 0;
        double size = number.critical ? 2.6 : 1.7;
        double alpha = Math.clamp((1.1 - t) / .3, 0, 1);
        double turn = 0;
        if (animated) switch (number.effect) {
            case HOP -> {
                x += number.side * 62 * t;
                y = -85 * t + 150 * t * t;
                size *= t < .12 ? .4 + t / .12 * .9 : 1.3 - Math.clamp((t - .12) / .15, 0, 1) * .3;
                turn = number.side * t * .18;
            }
            case RISE -> {
                double open = 1 - Math.clamp(t / 1.1, 0, 1);
                y = -44 * (1 - open * open);
                x += Math.sin(t * 5) * 3 * number.side;
                size *= Math.clamp(t / .12, 0, 1);
            }
            default -> {
                double fall = Math.clamp(t / .14, 0, 1);
                size *= 3.2 - 2.2 * fall * fall;
                alpha *= Math.clamp(fall * 1.5, 0, 1);
                if (t > .14 && t < .4) x += Math.sin(t * 90) * (number.critical ? 2.4 : 1) * (1 - (t - .14) / .26);
                if (t > .6) y = (t - .6) * (t - .6) * 60;
                turn = number.side * -.09;
            }
        }
        canvas.push().fade(alpha).translate(x * spread, y).rotate(turn).scale(size, size);
        canvas.outlined(number.text, -canvas.width(number.text) / 2.0, -3.5, number.critical ? 0xffffd35c : Colors.WHITE, number.critical ? 0xff7a1f14 : 0xff2a1c18, .65);
        canvas.pop();
    }
}

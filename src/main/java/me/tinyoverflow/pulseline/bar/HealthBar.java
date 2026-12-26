package me.tinyoverflow.pulseline.bar;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** The bar of one mob with everything that moves in it. Time only passes in {@link #step}. */
public final class HealthBar {
    /** White builds up from the right, stays and runs away. In seconds. */
    static final double GROW = .25, HOLD = 1, RUN = .25;
    /** Long ago. */
    private static final double PAST = 99;
    private static final double STEP = 1 / 120.0;

    /** @param color where the colored part ends, white where the white part ends */
    public record Loss(double color, double white) {}

    private final Random random = new Random();
    private final List<Spark> sparks = new ArrayList<>();
    private final List<Scrap> scraps = new ArrayList<>();
    private Look look;
    private String name;
    private Origin origin;
    private double max;
    private double life;
    private double lifeBefore;
    private double from;
    private double colorFrom;
    private double lossTime = PAST;
    private double idle = PAST;
    private double shake = PAST;
    private double power;
    private double shown;
    private double speed;
    private double age;
    private double dead = -1;
    private boolean animated = true;
    private Remains remains;

    public HealthBar(Look look, String name, Origin origin, double max, double life) {
        this.look = look;
        this.name = name;
        this.origin = origin;
        this.max = Math.max(max, .01);
        this.life = lifeBefore = from = colorFrom = Math.clamp(life, 0, this.max);
    }

    /** Changes of the settings apply at once, except to the end of a mob that is already dead. */
    public void setLook(Look look) {
        if (!isDead()) this.look = look;
    }

    public void setName(String name) { this.name = name; }

    public void setOrigin(Origin origin) { this.origin = origin; }

    /** Without animations everything is just there or not. */
    public void setAnimated(boolean animated) { this.animated = animated; }

    public Look look() { return look; }
    public String name() { return name; }
    public Origin origin() { return look.origin() ? origin : Origin.OVERWORLD; }
    public double max() { return max; }
    public double life() { return life; }
    public double share() { return life / max; }
    public double lifeBefore() { return lifeBefore; }
    /** The life at the beginning of the current loss. */
    public double lossFrom() { return from; }
    public double lossTime() { return lossTime; }
    public double power() { return power; }
    public double age() { return age; }
    public double shown() { return shown; }
    public boolean isDead() { return dead >= 0; }
    public boolean isAnimated() { return animated; }
    public Random random() { return random; }

    /** For example 7/20. Never 0 as long as the mob is alive. */
    public String value() {
        return (long) Math.ceil(life - 1e-3) + "/" + (long) Math.ceil(max - 1e-3);
    }

    /** Shows the bar for a while. */
    public void touch() { idle = 0; }

    /** Hides the bar, for example because the mob is gone. */
    public void leave() { idle = PAST; }

    /** The mob has less life than before. */
    public void hit(double newLife, boolean critical) {
        if (isDead()) return;
        Loss loss = loss();
        from = loss.white();
        colorFrom = loss.color();
        lifeBefore = life;
        life = Math.clamp(newLife, 0, max);
        lossTime = idle = shake = 0;
        power = critical ? 3 : 1.5;
        if (life <= 0) {
            dead = 0;
            shown = 1;
            speed = 0;
        }
        if (animated) look.style().painter.hit(this);
        else lossTime = PAST;
    }

    /** The mob has more life than before, or another maximum. That does not show the bar if it is hidden. */
    public void change(double newLife, double newMax) {
        if (isDead()) return;
        Loss loss = loss();
        max = Math.max(newMax, .01);
        double target = Math.clamp(newLife, 0, max);
        if (target != life) {
            lifeBefore = life;
            life = target;
            colorFrom = Math.min(loss.color(), max);
            lossTime = 0;
        }
        from = Math.clamp(loss.white(), 0, max);
        if (from < life) from = life;
    }

    public Loss loss() {
        // The rest of the life has to be gone when the bar falls apart.
        double time = isDead() ? lossTime * GROW / Math.clamp(look.delay(), .001, GROW) : lossTime;
        double color = life;
        if (time < GROW) {
            double open = 1 - time / GROW;
            color = life + (colorFrom - life) * open * open;
        }
        double run = Math.clamp((time - GROW - HOLD) / RUN, 0, 1);
        double white = from <= life ? color : from + (life - from) * run * run;
        return new Loss(color, white);
    }

    public void step(double seconds) {
        for (double left = seconds; left > 1e-9; left -= STEP) move(Math.min(left, STEP));
    }

    private void move(double seconds) {
        age += seconds;
        idle += seconds;
        lossTime += seconds;
        shake += seconds;
        double target = isDead() || idle < look.stay() ? 1 : 0;
        if (animated) {
            speed += ((target - shown) * 260 - speed * 20) * seconds;
            shown += speed * seconds;
        } else {
            shown = target;
        }
        if (target == 0 && shown < .02) shown = speed = 0;
        if (isDead()) dead += seconds;
        else if (animated && look.origin() && origin != Origin.OVERWORLD && shown > .7 && random.nextDouble() < seconds * 9) {
            sparks.add(new Spark(0, .9, (random.nextDouble() * 2 - 1) * (look.style().painter.getHalfWidth() + 3), 4 + random.nextDouble() * 7,
                (random.nextDouble() - .5) * 8, -12 - random.nextDouble() * 12, 0, random.nextBoolean() ? origin.color : origin.light, random.nextDouble() < .3 ? 2 : 1));
        }
        sparks.removeIf(it -> !it.step(seconds));
        scraps.removeIf(it -> !it.step(seconds));
    }

    public void spark(double delay, double life, double x, double y, double speedX, double speedY, double gravity, int color, double size) {
        sparks.add(new Spark(delay, life, x, y, speedX, speedY, gravity, color, size));
    }

    public void scrap(Scrap scrap) { scraps.add(scrap); }

    /** Nothing to see anymore. */
    public boolean isFinished() {
        if (!isDead()) return idle >= look.stay() && shown == 0;
        double end = end();
        return !animated ? dead > look.delay() : end > Remains.DURATION && sparks.isEmpty() && scraps.isEmpty();
    }

    /** Time since it began to fall apart, 0 before that. */
    private double end() {
        return dead > look.delay() ? (dead - look.delay()) * look.tempo().speed : 0;
    }

    /** The middle of the bar is at the origin. */
    public void draw(Canvas canvas) {
        for (Spark spark : sparks) spark.draw(canvas);
        double end = isDead() ? end() : 0;
        if (end > 0) {
            if (animated) {
                if (remains == null) remains = new Remains(this, canvas);
                remains.draw(canvas, end);
            }
        } else if (shown > .01) {
            canvas.push();
            double wobble = Math.clamp(1 - shake / .25, 0, 1);
            if (animated) canvas.translate(Math.sin(shake * 70) * wobble * power, 0);
            if (look.style().painter.unrolls()) canvas.scale(1, Math.clamp(shown * 2.5, 0, 1));
            else canvas.scale(shown, shown);
            canvas.fade(shown);
            look.style().painter.paint(canvas, this);
            canvas.pop();
        }
        for (Scrap scrap : scraps) scrap.draw(canvas);
    }
}

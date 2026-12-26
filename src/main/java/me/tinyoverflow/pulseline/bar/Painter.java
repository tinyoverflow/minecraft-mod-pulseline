package me.tinyoverflow.pulseline.bar;

/**
 * Draws one style. The middle of the bar is at x = 0, and it ends about 12 pixels below y = 0.
 * Has no state of its own, everything is in the bar.
 */
public abstract class Painter {
    private static final int DARK = 0xff1d1a1a;

    private final int halfWidth;

    /** @param halfWidth how far particles rise next to the middle */
    protected Painter(int halfWidth) {
        this.halfWidth = halfWidth;
    }

    public abstract void paint(Canvas canvas, HealthBar bar);

    /** Hangs next to the mob instead of above it. */
    public boolean isBeside() { return false; }

    /** Unrolls instead of growing. */
    public boolean unrolls() { return false; }

    /** Space needed above y = 0, without the name. */
    public int getTop() { return 0; }

    /** Adds what flies away after a hit, also after the last one. */
    protected void hit(HealthBar bar) {}

    public final int getHalfWidth() { return halfWidth; }

    /** Name and life next to each other above the bar. */
    protected static void above(Canvas canvas, HealthBar bar, double y) {
        String text = (bar.look().name() ? bar.name() : "") + (bar.look().name() && bar.look().value() ? " " : "") + (bar.look().value() ? bar.value() : "");
        centered(canvas, text, 0, y, Colors.WHITE, DARK);
    }

    protected static void centered(Canvas canvas, String text, double x, double y, int color, int outline) {
        canvas.outlined(text, x - Math.round(canvas.width(text) / 2.0), y, color, outline, 1);
    }

    /** The life with its white loss, and a little light and shadow. */
    protected static void fill(Canvas canvas, HealthBar bar, double x, double y, double w, double h, int color) {
        HealthBar.Loss loss = bar.loss();
        double life = w * loss.color() / bar.max();
        double lost = w * loss.white() / bar.max();
        if (lost > life + .05) canvas.rect(Colors.mix(color, Colors.WHITE, .82), x, y, lost, h);
        canvas.rect(color, x, y, life, h);
        canvas.rect(0x52ffffff, x, y, Math.max(life, lost), 1);
        canvas.rect(0x42000000, x, y + h - 1, Math.max(life, lost), 1);
    }
}

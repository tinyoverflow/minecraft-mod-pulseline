package me.tinyoverflow.pulseline.bar;

import java.util.ArrayDeque;
import java.util.Deque;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fStack;

/** What the bars are drawn on: the screen, or single pixels that fall apart later. */
public abstract class Canvas {
    protected final Matrix3x2fStack pose = new Matrix3x2fStack(16);
    private final Deque<Double> alphas = new ArrayDeque<>();
    private double alpha = 1;
    /** Left, top, right and bottom in the coordinates of the bar, or null. */
    private double[] clip;

    protected Canvas(Matrix3x2f start) {
        pose.set(start);
    }

    public final Canvas push() {
        pose.pushMatrix();
        alphas.push(alpha);
        return this;
    }

    public final void pop() {
        pose.popMatrix();
        alpha = alphas.pop();
    }

    public final Canvas translate(double x, double y) {
        pose.translate((float) x, (float) y);
        return this;
    }

    public final Canvas scale(double x, double y) {
        pose.scale((float) x, (float) y);
        return this;
    }

    public final Canvas rotate(double angle) {
        pose.rotate((float) angle);
        return this;
    }

    public final Canvas fade(double alpha) {
        this.alpha *= Math.clamp(alpha, 0, 1);
        return this;
    }

    /** Only for rectangles, and nothing may be moved in between. */
    public final void clip(double x, double y, double w, double h, Runnable draw) {
        clip = new double[] {x, y, x + w, y + h};
        draw.run();
        clip = null;
    }

    public final void rect(int color, double x, double y, double w, double h) {
        double right = x + w;
        double bottom = y + h;
        if (clip != null) {
            x = Math.max(x, clip[0]);
            y = Math.max(y, clip[1]);
            right = Math.min(right, clip[2]);
            bottom = Math.min(bottom, clip[3]);
        }
        int faded = Colors.fade(color, alpha);
        if (right > x && bottom > y && faded >>> 24 != 0) draw(faded, (float) x, (float) y, (float) right, (float) bottom);
    }

    /** A picture out of ones, one character for each pixel. */
    public final void stamp(String[] rows, int color, double x, double y, int columns) {
        for (int j = 0; j < rows.length; j++) {
            String row = rows[j].substring(0, Math.min(columns, rows[j].length()));
            for (int from = row.indexOf('1'); from >= 0;) {
                int to = row.indexOf('0', from);
                if (to < 0) to = row.length();
                rect(color, x + from, y + j, to - from, 1);
                from = row.indexOf('1', to);
            }
        }
    }

    public final void text(String text, double x, double y, int color) {
        write(text, x, y, color, 0, 0);
    }

    /** @param width of the outline */
    public final void outlined(String text, double x, double y, int color, int outline, double width) {
        write(text, x, y, color, outline, width);
    }

    private void write(String text, double x, double y, int color, int outline, double width) {
        // The game takes very low values for solid.
        if (!text.isEmpty() && alpha > .02) write(text, (float) x, (float) y, Colors.fade(color, alpha), Colors.fade(outline, alpha), (float) width);
    }

    /** Without the gap after the last letter. */
    public final int width(String text) {
        return Math.max(0, measure(text) - 1);
    }

    protected abstract void draw(int color, float left, float top, float right, float bottom);

    /** @param width 0 for no outline */
    protected abstract void write(String text, float x, float y, int color, int outline, float width);

    protected abstract int measure(String text);
}

package me.tinyoverflow.pulseline.bar;

import java.util.function.Consumer;

/** A torn off piece that falls down and turns. */
public final class Scrap {
    private static final double LIFE = .9;

    private final double x, y;
    private final int side;
    private final Consumer<Canvas> piece;
    private double time;

    /**
     * @param side 1 or -1, where it flies to
     * @param piece draws it around the origin
     */
    public Scrap(double x, double y, int side, Consumer<Canvas> piece) {
        this.x = x;
        this.y = y;
        this.side = side;
        this.piece = piece;
    }

    boolean step(double seconds) {
        time += seconds;
        return time < LIFE;
    }

    void draw(Canvas canvas) {
        double share = time / LIFE;
        canvas.push().fade(1 - share * share).translate(x + side * time * 16, y + time * time * 75).rotate(side * time * 2.4);
        piece.accept(canvas);
        canvas.pop();
    }
}

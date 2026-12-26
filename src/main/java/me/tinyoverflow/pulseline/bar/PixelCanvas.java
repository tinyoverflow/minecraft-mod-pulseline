package me.tinyoverflow.pulseline.bar;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;
import org.joml.Matrix3x2f;
import org.joml.Vector2f;

/** Takes a bar apart into pixels and letters. */
public final class PixelCanvas extends Canvas {
    static final int WIDTH = 320;
    static final int HEIGHT = 100;
    private static final int LEFT = WIDTH / 2;
    private static final int TOP = 50;

    /** @param n a number from 0 to 1 that looks random but is always the same at this place, just like m */
    public record Pixel(int x, int y, int color, double n, double m) {}

    /** @param x left end, like y in the coordinates of the bar */
    public record Letter(String text, float x, float y, int width, int color, int outline, float outlineWidth, double n, double m) {
        double centerX() { return x + width / 2.0; }
        double centerY() { return y + 3.5; }
    }

    private final int[] colors = new int[WIDTH * HEIGHT];
    private final List<Letter> letters = new ArrayList<>();
    private final ToIntFunction<String> measure;

    public PixelCanvas(ToIntFunction<String> measure) {
        super(new Matrix3x2f());
        this.measure = measure;
    }

    @Override
    protected void draw(int color, float left, float top, float right, float bottom) {
        Vector2f from = pose.transformPosition(left, top, new Vector2f());
        Vector2f to = pose.transformPosition(right, bottom, new Vector2f());
        // A pixel counts if its center is covered.
        int x1 = Math.min(WIDTH, (int) Math.ceil(to.x - .5f) + LEFT);
        int y1 = Math.min(HEIGHT, (int) Math.ceil(to.y - .5f) + TOP);
        for (int y = Math.max(0, (int) Math.ceil(from.y - .5f) + TOP); y < y1; y++) {
            for (int x = Math.max(0, (int) Math.ceil(from.x - .5f) + LEFT); x < x1; x++) colors[y * WIDTH + x] = Colors.over(color, colors[y * WIDTH + x]);
        }
    }

    @Override
    protected void write(String text, float x, float y, int color, int outline, float width) {
        Vector2f at = pose.transformPosition(x, y, new Vector2f());
        int[] characters = text.codePoints().toArray();
        for (int i = 0; i < characters.length; i++) {
            String letter = Character.toString(characters[i]);
            float place = at.x + measure(new String(characters, 0, i));
            if (!letter.isBlank()) letters.add(new Letter(letter, place, at.y, measure(letter), color, outline, width, noise(place, at.y), noise(at.y, place)));
        }
    }

    @Override
    protected int measure(String text) {
        return measure.applyAsInt(text);
    }

    private static double noise(double x, double y) {
        double value = Math.sin(x * 12.9898 + y * 78.233) * 43758.5453;
        return value - Math.floor(value);
    }

    public List<Letter> letters() {
        return letters;
    }

    /** Without what is nearly invisible, like the shine around a flame. */
    public List<Pixel> pixels() {
        var result = new ArrayList<Pixel>();
        for (int i = 0; i < colors.length; i++) {
            int x = i % WIDTH - LEFT;
            int y = i / WIDTH - TOP;
            if (colors[i] >>> 24 > 40) result.add(new Pixel(x, y, colors[i], noise(x, y), noise(y * 3.1, x * 1.7)));
        }
        return result;
    }
}

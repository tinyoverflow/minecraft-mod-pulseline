package me.tinyoverflow.pulseline.bar;

/** Calculates with colors as {@code 0xAARRGGBB}. */
public final class Colors {
    public static final int WHITE = 0xffffffff;
    public static final int BLACK = 0xff000000;

    private Colors() {}

    /** @param share 0 is all of a, 1 is all of b */
    public static int mix(int a, int b, double share) {
        int result = 0;
        for (int shift = 0; shift < 32; shift += 8) {
            result |= (int) Math.round((a >>> shift & 255) * (1 - share) + (b >>> shift & 255) * share) << shift;
        }
        return result;
    }

    public static int fade(int color, double alpha) {
        return color & 0xffffff | (int) Math.round((color >>> 24) * Math.clamp(alpha, 0, 1)) << 24;
    }

    /** Puts one color on top of another. */
    public static int over(int top, int bottom) {
        double a = (top >>> 24) / 255.0;
        double b = (bottom >>> 24) / 255.0 * (1 - a);
        if (a + b == 0) return 0;
        return mix(top | BLACK, bottom | BLACK, b / (a + b)) & 0xffffff | (int) Math.round((a + b) * 255) << 24;
    }

    /** From green over yellow to red. */
    public static int ofLife(double share) {
        return share > .5 ? mix(0xffdba53f, 0xff5fae3c, Math.clamp((share - .5) / .25, 0, 1)) : mix(0xffc93a32, 0xffdba53f, Math.clamp((share - .2) / .3, 0, 1));
    }
}

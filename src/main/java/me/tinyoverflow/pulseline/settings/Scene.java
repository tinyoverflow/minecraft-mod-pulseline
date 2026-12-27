package me.tinyoverflow.pulseline.settings;

import me.tinyoverflow.pulseline.bar.Look;
import me.tinyoverflow.pulseline.bar.Style;

/**
 * Where mob and bar are in the preview. If they need more room than there is, the whole scene gets smaller,
 * so that the bar always has the right size and distance compared to the mob.
 *
 * @param zoom of everything, at most 1
 * @param mobX middle of the mob from the left
 * @param barX origin of the bar from the left
 * @param barY origin of the bar from the top
 * @param barScale size of the bar including the zoom
 */
record Scene(double zoom, double mobX, double barX, double barY, double barScale) {
    static final int MOB_WIDTH = 110;
    static final int MOB_HEIGHT = 58;
    private static final int BLOCK = 30;
    /** From the middle of the mob to its side, for bars that hang there. */
    private static final int SIDE = 26;
    /** Room at the left and right for what flies away. */
    private static final int MARGIN = 12;
    /** Always free at the top. */
    private static final int TOP = 4;
    /** While a bar pops up it is larger than normal for a moment. */
    private static final double POP = 1.1;

    static Scene of(Look look, double width, double height) {
        var painter = look.style().painter;
        double size = look.size();
        double gap = look.gap() * BLOCK;
        // The book has its text inside. The others keep the room without a text too, for what flies up there.
        double above = (painter.getTop() + (look.style() == Style.BOOK ? 0 : 11)) * size * POP;
        boolean beside = painter.isBeside();
        double left = beside ? SIDE + gap + painter.getHalfWidth() * size : (painter.getHalfWidth() + MARGIN) * size;
        double right = beside ? SIDE : left;
        // From the origin of the bar to the feet of the mob.
        double below = beside ? MOB_HEIGHT - 14 : MOB_HEIGHT + gap + 11 * size;
        double zoom = Math.min(1, Math.min(width / (left + right), (height - TOP) / (above + below)));
        double mobX = (width + (left - right) * zoom) / 2;
        return new Scene(zoom, mobX, beside ? mobX - (SIDE + gap) * zoom : mobX, height - below * zoom, size * zoom);
    }
}

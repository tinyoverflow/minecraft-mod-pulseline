package me.tinyoverflow.pulseline;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import java.util.Arrays;
import me.tinyoverflow.pulseline.bar.Canvas;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.joml.Matrix3x2f;
import org.joml.Vector2f;
import org.jspecify.annotations.Nullable;

/** Draws on the screen. All rectangles between two texts go to the game as one piece, because a bar that falls apart has thousands. */
public final class GuiCanvas extends Canvas {
    /** x and y of four corners. */
    private static final int CORNERS = 8;

    private final GuiGraphicsExtractor graphics;
    private final Font font;
    private final Vector2f corner = new Vector2f();
    private float[] corners = new float[64 * CORNERS];
    private int[] colors = new int[64];
    private int count;
    private float left, top, right, bottom;

    public GuiCanvas(GuiGraphicsExtractor graphics, Font font) {
        super(new Matrix3x2f(graphics.pose()));
        this.graphics = graphics;
        this.font = font;
    }

    @Override
    protected void draw(int color, float left, float top, float right, float bottom) {
        if (count == colors.length) {
            colors = Arrays.copyOf(colors, count * 2);
            corners = Arrays.copyOf(corners, count * 2 * CORNERS);
        }
        if (count == 0) {
            this.left = this.top = Float.MAX_VALUE;
            this.right = this.bottom = -Float.MAX_VALUE;
        }
        corner(0, left, top);
        corner(1, left, bottom);
        corner(2, right, bottom);
        corner(3, right, top);
        colors[count++] = color;
    }

    private void corner(int index, float x, float y) {
        pose.transformPosition(x, y, corner);
        corners[count * CORNERS + index * 2] = corner.x;
        corners[count * CORNERS + index * 2 + 1] = corner.y;
        left = Math.min(left, corner.x);
        top = Math.min(top, corner.y);
        right = Math.max(right, corner.x);
        bottom = Math.max(bottom, corner.y);
    }

    /** Has to be called at the end. */
    public void flush() {
        if (count == 0) return;
        int x = (int) Math.floor(left);
        int y = (int) Math.floor(top);
        ScreenRectangle scissor = graphics.scissorStack.peek();
        ScreenRectangle bounds = new ScreenRectangle(x, y, (int) Math.ceil(right) - x, (int) Math.ceil(bottom) - y);
        if (scissor != null) bounds = scissor.intersection(bounds);
        if (bounds != null) graphics.guiRenderState.addGuiElement(new Rectangles(Arrays.copyOf(corners, count * CORNERS), Arrays.copyOf(colors, count), scissor, bounds));
        count = 0;
    }

    @Override
    protected void write(String text, float x, float y, int color, int outline, float width) {
        flush();
        if (width > 0) for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) if (i != 0 || j != 0) write(text, x + i * width, y + j * width, outline);
        write(text, x, y, color);
    }

    private void write(String text, float x, float y, int color) {
        graphics.pose().pushMatrix();
        graphics.pose().set(pose).translate(x, y);
        graphics.text(font, text, 0, 0, color, false);
        graphics.pose().popMatrix();
    }

    @Override
    protected int measure(String text) {
        return font.width(text);
    }

    private record Rectangles(float[] corners, int[] colors, @Nullable ScreenRectangle scissorArea, ScreenRectangle bounds) implements GuiElementRenderState {
        @Override
        public void buildVertices(VertexConsumer consumer) {
            for (int i = 0; i < colors.length * 4; i++) consumer.addVertex(corners[i * 2], corners[i * 2 + 1], 0).setColor(colors[i / 4]);
        }

        @Override public RenderPipeline pipeline() { return RenderPipelines.GUI; }
        @Override public TextureSetup textureSetup() { return TextureSetup.noTexture(); }
    }
}

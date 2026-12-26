package me.tinyoverflow.pulseline;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/** Where points of the world are on the screen in this frame, in the pixels of the interface. */
record View(Matrix4f matrix, Vec3 camera, Vec3 right, float zoom, int width, int height) {
    /** @param pixels of the interface per block at that distance */
    record Point(double x, double y, double pixels) {}

    static View of(Minecraft client, int width, int height) {
        CameraRenderState camera = client.gameRenderer.gameRenderState().levelRenderState.cameraRenderState;
        // The world shakes when walking or being hit, and the bars have to follow.
        var shaking = new PoseStack();
        client.gameRenderer.bobHurt(camera, shaking);
        if (client.options.bobView().get()) client.gameRenderer.bobView(camera, shaking);
        Matrix4f matrix = new Matrix4f(camera.projectionMatrix).mul(shaking.last().pose()).mul(camera.viewRotationMatrix);
        double yaw = Math.toRadians(camera.yRot);
        return new View(matrix, camera.pos, new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw)), Math.abs(camera.projectionMatrix.m11()), width, height);
    }

    /** Null behind the camera. */
    Point find(Vec3 place) {
        Vec3 offset = place.subtract(camera);
        Vector4f point = matrix.transform(new Vector4f((float) offset.x, (float) offset.y, (float) offset.z, 1));
        if (point.w < .05f) return null;
        return new Point((point.x / point.w + 1) / 2 * width, (1 - point.y / point.w) / 2 * height, zoom * height / 2 / point.w);
    }
}

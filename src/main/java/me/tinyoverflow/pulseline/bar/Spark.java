package me.tinyoverflow.pulseline.bar;

/** One flying pixel. A negative time means that it comes later. */
final class Spark {
    private final double life, x, y, speedX, speedY, gravity, size;
    private final int color;
    private double time;

    Spark(double delay, double life, double x, double y, double speedX, double speedY, double gravity, int color, double size) {
        this.time = -delay;
        this.life = life;
        this.x = x;
        this.y = y;
        this.speedX = speedX;
        this.speedY = speedY;
        this.gravity = gravity;
        this.color = color;
        this.size = size;
    }

    /** False when it is gone. */
    boolean step(double seconds) {
        time += seconds;
        return time < life;
    }

    void draw(Canvas canvas) {
        if (time < 0) return;
        canvas.rect(Colors.fade(color, Math.min(1, (1 - time / life) * 2)), x + speedX * time - size / 2, y + speedY * time + gravity * time * time - size / 2, size, size);
    }
}

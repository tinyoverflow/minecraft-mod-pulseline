package me.tinyoverflow.pulseline.settings;

import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.Animations;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.api.widget.BookEntity;
import me.tinyoverflow.bookbinder.api.widget.BookWidget;
import me.tinyoverflow.bookbinder.api.widget.EntityView;
import me.tinyoverflow.bookbinder.api.widget.Length;
import me.tinyoverflow.pulseline.GuiCanvas;
import me.tinyoverflow.pulseline.Mobs;
import me.tinyoverflow.pulseline.bar.HealthBar;
import me.tinyoverflow.pulseline.bar.HitEffects;
import me.tinyoverflow.pulseline.bar.Look;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;

/** A mob on the note that is hit again and again, drawn exactly like in the world. */
final class Preview extends BookWidget {
    private static final int HEIGHT = 92;
    private static final int MOB_WIDTH = 110;
    private static final int MOB_HEIGHT = 58;
    /** Pixels per block, for the distance between mob and bar. */
    private static final int BLOCK = 20;

    /** What the player should see most of. */
    enum Focus { FIGHT, DEATH }

    private final Supplier<Look> look;
    private final EntityType<?> type;
    private final Focus focus;
    /** Full life of this kind of mob. */
    private final double life;
    private final EntityView mob;
    private Look last;
    private HealthBar bar;
    private HitEffects effects;
    private int hits;
    private double next;
    private double hurt = 9;
    private double dead;
    private long lastFrame = System.nanoTime();

    Preview(EntityType<?> type, Focus focus, Supplier<Look> look) {
        super(new Area(0, 0, 120, HEIGHT));
        this.look = look;
        this.type = type;
        this.focus = focus;
        life = lifeOf(type);
        mob = new EntityView(new Area(0, 0, MOB_WIDTH, MOB_HEIGHT), () -> BookEntity.of(type)).setPose(state -> {
            state.hasRedOverlay = hurt < .4 || bar.isDead();
            state.deathTime = bar.isDead() ? (float) Math.min(20, dead * 20) : 0;
        });
        setWidth(Length.FILL);
        spawn();
    }

    @SuppressWarnings("unchecked")
    private static double lifeOf(EntityType<?> type) {
        return DefaultAttributes.hasSupplier(type) ? DefaultAttributes.getSupplier((EntityType<? extends LivingEntity>) type).getValue(Attributes.MAX_HEALTH) : 20;
    }

    private void spawn() {
        last = look.get();
        bar = new HealthBar(last, type.getDescription().getString(), Mobs.originOf(type), life, life);
        effects = new HitEffects();
        // Otherwise the numbers leave the note.
        effects.setSpread(.45);
        hits = 0;
        next = .4;
        dead = 0;
        hurt = 9;
    }

    private void hit() {
        hits++;
        boolean critical = hits % 3 == 0;
        double damage = Math.max(1, Math.round((critical ? 6 : 2 + hits % 2) * life / 20));
        boolean last = hits >= (focus == Focus.DEATH ? 2 : 6) || bar.life() <= damage;
        double before = bar.life();
        bar.hit(last ? 0 : before - damage, critical);
        effects.add(before - bar.life(), critical, bar.look().effect(), bar.look().style().painter.isBeside());
        hurt = 0;
        next = focus == Focus.DEATH ? .6 : 1.1;
    }

    private void step(double seconds) {
        // Another value, for example the one below the mouse. A dead mob keeps its look, so there has to be a new one.
        if (!look.get().equals(last)) {
            if (focus == Focus.DEATH || bar.isDead()) spawn();
            last = look.get();
        }
        boolean moves = Animations.areEnabled();
        bar.setLook(last);
        bar.setAnimated(moves);
        bar.step(seconds);
        effects.setAnimated(moves);
        effects.step(seconds);
        hurt += seconds;
        if (bar.isDead()) {
            dead += seconds;
            if (bar.isFinished() && dead > 1.2) spawn();
        } else if ((next -= seconds) <= 0) {
            hit();
        }
    }

    @Override
    public void draw(Pen pen, float delta) {
        long now = System.nanoTime();
        step(Math.min((now - lastFrame) / 1e9, .1));
        lastFrame = now;
        Area area = getArea();
        double center = area.x() + area.w() / 2.0;
        int top = area.y() + area.h() - MOB_HEIGHT;
        if (dead < 1) {
            mob.setArea(new Area((int) center - MOB_WIDTH / 2, top, MOB_WIDTH, MOB_HEIGHT));
            mob.draw(pen, delta);
        }
        pen.clip(area, () -> {
            var canvas = new GuiCanvas(pen.getGraphics(), pen.getFont());
            var painter = bar.look().style().painter;
            // The size only shows how it compares, a big bar still has to fit.
            double scale = Math.min(bar.look().size(), (double) area.w() / (2 * (painter.getHalfWidth() + 12)));
            boolean beside = painter.isBeside();
            double gap = bar.look().gap() * BLOCK;
            double y = beside ? top + 14 : Math.max(top - 11 * scale - gap, area.y() + (painter.getTop() + 11) * scale);
            canvas.push().translate(Math.round(beside ? center - 30 - gap : center), Math.round(y)).scale(scale, scale);
            bar.draw(canvas);
            canvas.pop();
            canvas.push().translate(center, top + MOB_HEIGHT / 2.0);
            effects.draw(canvas);
            canvas.pop();
            canvas.flush();
        });
    }
}

package me.tinyoverflow.pulseline.settings;

import java.util.List;
import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.Animations;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.Pen;
import me.tinyoverflow.bookbinder.api.widget.BookEntity;
import me.tinyoverflow.bookbinder.api.widget.BookWidget;
import me.tinyoverflow.bookbinder.api.widget.EntityView;
import me.tinyoverflow.bookbinder.api.widget.Length;
import me.tinyoverflow.pulseline.Fights;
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
    private static final int HEIGHT = 100;

    /** Seconds after each hit. In the long ones the white part runs away, in the short ones it grows further. */
    private static final double[] PAUSES = {.8, 2.4, 1.2, .5, 2.6};

    /** What the player should see most of. */
    enum Focus { FIGHT, DEATH }

    private final Supplier<Look> look;
    /** One after the other, the next one comes when one has died. */
    private final List<EntityType<?>> types;
    private final Focus focus;
    private int current;
    /** Full life of this kind of mob. */
    private double life;
    private EntityView mob;
    private Look last;
    private HealthBar bar;
    private HitEffects effects;
    private int hits;
    private double next;
    private double hurt = 9;
    private double dead;
    private long lastFrame = Fights.clock.getAsLong();

    Preview(EntityType<?> type, Focus focus, Supplier<Look> look) {
        this(List.of(type), focus, look);
    }

    Preview(List<EntityType<?>> types, Focus focus, Supplier<Look> look) {
        super(new Area(0, 0, 120, HEIGHT));
        this.look = look;
        this.types = types;
        this.focus = focus;
        setWidth(Length.FILL);
        show(0);
    }

    @SuppressWarnings("unchecked")
    private static double lifeOf(EntityType<?> type) {
        return DefaultAttributes.hasSupplier(type) ? DefaultAttributes.getSupplier((EntityType<? extends LivingEntity>) type).getValue(Attributes.MAX_HEALTH) : 20;
    }

    private void show(int index) {
        current = index;
        EntityType<?> type = types.get(index);
        life = lifeOf(type);
        mob = new EntityView(new Area(0, 0, Scene.MOB_WIDTH, Scene.MOB_HEIGHT), () -> BookEntity.of(type)).setPose(state -> {
            state.hasRedOverlay = hurt < .4 || bar.isDead();
            state.deathTime = bar.isDead() ? (float) Math.min(20, dead * 20) : 0;
        });
        spawn();
    }

    private void spawn() {
        EntityType<?> type = types.get(current);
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
        // Nobody wants to wait long for the next kind.
        int most = focus == Focus.DEATH ? 2 : types.size() > 1 ? 3 : 6;
        boolean last = hits >= most || bar.life() <= damage;
        double before = bar.life();
        bar.hit(last ? 0 : before - damage, critical);
        effects.add(before - bar.life(), critical, bar.look().effect(), bar.look().style().painter.isBeside());
        hurt = 0;
        next = focus == Focus.DEATH ? .6 : PAUSES[(hits - 1) % PAUSES.length];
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
            if (bar.isFinished() && dead > 1.2) show((current + 1) % types.size());
        } else if ((next -= seconds) <= 0) {
            hit();
        }
    }

    @Override
    public void draw(Pen pen, float delta) {
        long now = Fights.clock.getAsLong();
        step(Math.min((now - lastFrame) / 1e9, .1));
        lastFrame = now;
        Area area = getArea();
        // Everything gets smaller if it does not fit, like from further away.
        var scene = Scene.of(bar.look(), area.w(), area.h());
        int width = (int) Math.round(Scene.MOB_WIDTH * scene.zoom());
        int height = (int) Math.round(Scene.MOB_HEIGHT * scene.zoom());
        int bottom = area.y() + area.h();
        if (dead < 1) {
            mob.setArea(new Area((int) Math.round(area.x() + scene.mobX() - width / 2.0), bottom - height, width, height));
            mob.draw(pen, delta);
        }
        pen.clip(area, () -> {
            var canvas = new GuiCanvas(pen.getGraphics(), pen.getFont());
            canvas.push().translate(half(area.x() + scene.barX()), half(area.y() + scene.barY())).scale(scene.barScale(), scene.barScale());
            bar.draw(canvas);
            canvas.pop();
            canvas.push().translate(area.x() + scene.mobX(), bottom - height / 2.0).scale(scene.barScale(), scene.barScale());
            effects.draw(canvas);
            canvas.pop();
            canvas.flush();
        });
    }

    /** Finer than whole pixels, so that a small step of a slider moves the bar as well. */
    private static double half(double value) {
        return Math.round(value * 2) / 2.0;
    }
}

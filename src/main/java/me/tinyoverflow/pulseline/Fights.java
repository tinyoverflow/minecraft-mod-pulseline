package me.tinyoverflow.pulseline;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.LongSupplier;
import me.tinyoverflow.bookbinder.api.Animations;
import me.tinyoverflow.pulseline.bar.HealthBar;
import me.tinyoverflow.pulseline.bar.HitEffects;
import me.tinyoverflow.pulseline.bar.Look;
import me.tinyoverflow.pulseline.settings.Config;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** All mobs the player attacked, with their bars. */
public final class Fights {
    public static final Fights INSTANCE = new Fights();
    /** Nanoseconds, replaced when pictures are taken. */
    public static LongSupplier clock = System::nanoTime;
    /** Size of a pixel of the bar in blocks, like in the names above mobs. */
    private static final double PIXEL = .025;
    /** The bars do not get bigger than this when a mob is close, and not smaller far away. */
    private static final double BIGGEST = 1, SMALLEST = .3;
    private static final int EDGE = 4;

    private static final class Fight {
        private final Mob mob;
        private final HealthBar bar;
        private final HitEffects effects = new HitEffects();
        private float life;
        /** Whose damage comes next. */
        private boolean showsDamage = true;
        private boolean critical;
        private boolean covered;
        /** 0 is hidden by something, 1 is visible. */
        private double sight = 1;

        private Fight(Mob mob, Look look) {
            this.mob = mob;
            life = mob.getHealth();
            bar = new HealthBar(look, Mobs.nameOf(mob), Mobs.originOf(mob.getType()), mob.getMaxHealth(), life);
        }

        private boolean isFinished() {
            return bar.isFinished() && effects.isFinished();
        }
    }

    private final Map<Integer, Fight> fights = new HashMap<>();
    private ClientLevel level;
    private long lastFrame;

    private Fights() {}

    /** The server says that a mob was hurt. Its new life comes a moment later. */
    public void hurt(Mob mob, DamageSource source) {
        var player = Minecraft.getInstance().player;
        boolean own = player != null && source.getEntity() == player;
        Fight fight = fights.get(mob.getId());
        if (fight != null && (fight.mob != mob || fight.isFinished() && !fight.bar.isDead())) fight = null;
        if (fight == null) {
            Look look = own ? Config.look(Mobs.classOf(mob)) : null;
            if (look == null) return;
            fight = new Fight(mob, look);
            fights.put(mob.getId(), fight);
        }
        // Fire, poison and falls belong to nobody and count too, but not the hits of others.
        fight.showsDamage = own || source.getEntity() == null;
        fight.critical = own && source.getDirectEntity() instanceof AbstractArrow arrow && arrow.isCritArrow();
        if (own) fight.bar.touch();
    }

    /** Comes after {@link #hurt} and before the new life. */
    public void critical(int id) {
        Fight fight = fights.get(id);
        if (fight != null && fight.showsDamage) fight.critical = true;
    }

    public boolean showsName(Entity entity) {
        Fight fight = fights.get(entity.getId());
        return fight != null && fight.mob == entity && fight.bar.look().name() && fight.bar.shown() > .1;
    }

    /** The bars, for tests. */
    public List<HealthBar> bars() {
        return fights.values().stream().map(it -> it.bar).toList();
    }

    public void tick(Minecraft client) {
        // Without the interface no time passes, for example after F1.
        if (client.level != level || !client.isPaused() && clock.getAsLong() - lastFrame > 2_000_000_000L) fights.clear();
        level = client.level;
        if (level == null || client.isPaused()) return;
        Vec3 camera = client.gameRenderer.mainCamera().position();
        for (Fight fight : fights.values()) update(fight, camera);
        fights.values().removeIf(it -> it.isFinished() || !it.bar.isDead() && Config.look(Mobs.classOf(it.mob)) == null);
    }

    private void update(Fight fight, Vec3 camera) {
        Mob mob = fight.mob;
        HealthBar bar = fight.bar;
        if (bar.isDead()) return;
        if (mob.isRemoved() && mob.getHealth() > 0) {
            bar.leave();
            return;
        }
        bar.setName(Mobs.nameOf(mob));
        // The dragon stays at a bit of life while it dies.
        boolean dying = mob instanceof EnderDragon dragon && dragon.getPhaseManager().getCurrentPhase().getPhase() == EnderDragonPhase.DYING;
        float life = dying ? 0 : mob.getHealth();
        if (mob.getMaxHealth() != (float) bar.max()) bar.change(fight.life, mob.getMaxHealth());
        if (life < fight.life - 1e-3) {
            bar.hit(life, fight.critical);
            if (fight.showsDamage) fight.effects.add(fight.life - life, fight.critical, bar.look().effect(), bar.look().style().painter.isBeside());
            fight.critical = false;
        } else if (life > fight.life + 1e-3) {
            bar.change(life, mob.getMaxHealth());
        }
        fight.life = life;
        fight.covered = isCovered(mob, camera, mob.getEyePosition()) && isCovered(mob, camera, mob.position().add(0, mob.getBbHeight() / 2, 0));
    }

    private boolean isCovered(Mob mob, Vec3 camera, Vec3 place) {
        return level.clip(new ClipContext(camera, place, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mob)).getType() != HitResult.Type.MISS;
    }

    public void draw(GuiGraphicsExtractor graphics, DeltaTracker time) {
        Minecraft client = Minecraft.getInstance();
        long now = clock.getAsLong();
        double seconds = client.isPaused() ? 0 : Math.min((now - lastFrame) / 1e9, .25);
        lastFrame = now;
        if (fights.isEmpty() || client.level != level || level == null) return;
        View view = View.of(client, graphics.guiWidth(), graphics.guiHeight());
        // What is close covers what is far away.
        var sorted = new ArrayList<>(fights.values());
        sorted.sort(Comparator.comparingDouble((Fight it) -> it.mob.distanceToSqr(view.camera())).reversed());
        var canvas = new GuiCanvas(graphics, client.font);
        for (Fight fight : sorted) {
            Look look = Config.look(Mobs.classOf(fight.mob));
            if (look != null) fight.bar.setLook(look);
            fight.bar.setAnimated(Animations.areEnabled());
            fight.effects.setAnimated(Animations.areEnabled());
            fight.bar.step(seconds);
            fight.effects.step(seconds);
            fight.sight = Math.clamp(fight.sight + (fight.covered ? -seconds : seconds) / .15, 0, 1);
            if (fight.sight > 0 && !fight.mob.isInvisibleTo(client.player)) draw(canvas, fight, view, time, client.getWindow().getGuiScale());
        }
        canvas.flush();
    }

    private void draw(GuiCanvas canvas, Fight fight, View view, DeltaTracker time, int guiScale) {
        Mob mob = fight.mob;
        Look look = fight.bar.look();
        Vec3 feet = mob.getPosition(level.tickRateManager().isEntityFrozen(mob) ? 1 : time.getGameTimeDeltaPartialTick(true));
        Vec3 middle = feet.add(0, mob.getBbHeight() / 2, 0);
        View.Point center = view.find(middle);
        if (center == null) return;
        double scale = Math.clamp(center.pixels() * PIXEL, SMALLEST, BIGGEST) * look.size();
        boolean beside = look.style().painter.isBeside();
        View.Point place = view.find(beside ? feet.add(0, mob.getBbHeight(), 0).subtract(view.right().scale(mob.getBbWidth() / 2 + look.gap())) : feet.add(0, mob.getBbHeight() + look.gap(), 0));
        if (place != null) {
            double x = place.x() - (beside ? 14 * scale : 0);
            double y = place.y() + (beside ? 20 : -13) * scale;
            // A big mob right in front of the player ends above the screen.
            double top = EDGE + (look.style().painter.getTop() + (look.name() || look.value() ? 11 : 0)) * scale;
            if (center.y() > 0) y = Math.max(y, top);
            canvas.push().fade(fight.sight).translate(snap(x, guiScale), snap(y, guiScale)).scale(scale, scale);
            fight.bar.draw(canvas);
            canvas.pop();
        }
        canvas.push().fade(fight.sight).translate(snap(center.x(), guiScale), snap(center.y(), guiScale)).scale(scale, scale);
        fight.effects.draw(canvas);
        canvas.pop();
    }

    /** To whole pixels of the screen, otherwise the edges flicker. */
    private static double snap(double value, int guiScale) {
        return Math.round(value * guiScale) / (double) guiScale;
    }
}

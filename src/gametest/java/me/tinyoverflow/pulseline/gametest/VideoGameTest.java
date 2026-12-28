package me.tinyoverflow.pulseline.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.Area;
import me.tinyoverflow.bookbinder.api.BookbinderScreen;
import me.tinyoverflow.bookbinder.api.settings.BookbinderSettings;
import me.tinyoverflow.bookbinder.api.widget.BookOverlay;
import me.tinyoverflow.bookbinder.api.widget.BookWidget;
import me.tinyoverflow.bookbinder.api.widget.EntryView;
import me.tinyoverflow.bookbinder.api.widget.SettingRow;
import me.tinyoverflow.bookbinder.api.widget.SliderRow;
import me.tinyoverflow.pulseline.Fights;
import me.tinyoverflow.pulseline.MobClass;
import me.tinyoverflow.pulseline.bar.Look;
import me.tinyoverflow.pulseline.bar.Style;
import me.tinyoverflow.pulseline.gametest.film.Film;
import me.tinyoverflow.pulseline.gametest.film.Stage;
import me.tinyoverflow.pulseline.settings.Config;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** Plays the video of the mod and records it to the file in VIDEO. */
public final class VideoGameTest implements FabricClientGameTest {
    private static final String SEED = "8956165";
    private static final int FLOOR = 65;
    private static final String CALM = "NoAI:1b,Silent:1b,PersistenceRequired:1b";

    private ClientGameTestContext context;
    private TestSingleplayerContext game;
    private Film film;

    @Override
    public void runTest(ClientGameTestContext context) {
        this.context = context;
        if (System.getenv("SEEDS") != null) {
            Stage.look(context, System.getenv("SEEDS"), () -> Shaders.use(context));
            return;
        }
        String file = System.getenv("VIDEO");
        if (file == null) return;
        film = new Film(context);
        Fights.clock = Film::now;
        int height = Integer.parseInt(System.getenv().getOrDefault("VIDEO_HEIGHT", "1080"));
        try (var world = Stage.create(context, SEED)) {
            game = world;
            context.getInput().resizeWindow(height * 16 / 9, height);
            context.runOnClient(client -> {
                client.options.guiScale().set(height / 360);
                client.resizeGui();
                me.tinyoverflow.bookbinder.internal.Config.get().setDesign(me.tinyoverflow.bookbinder.api.Design.LIGHT);
            });
            Stage.clear(context, game, FLOOR);
            Shaders.use(context);
            run("gamemode survival @a");
            run("item replace entity @p weapon.mainhand with " + weapon("stone_axe", 1));
            // Otherwise the first zombie would be one
            run("advancement grant @a everything");
            context.waitTicks(20);
            context.runOnClient(client -> client.gui.toastManager().clear());
            // The video is often watched on a small screen
            context.runOnClient(client -> Config.SIZE.set(150));
            if (System.getenv("VIDEO_THUMBNAIL") != null) {
                thumbnail(Path.of(file));
                return;
            }
            view(2.5, 5, 172, -4);
            summon("zombie", -1.5, 0, -12, CALM + ",attributes:[{id:\"armor\",base:0},{id:\"attack_damage\",base:0},{id:\"movement_speed\",base:0.3},{id:\"knockback_resistance\",base:0.35}]");
            context.waitTicks(200);
            film.start(Path.of(file));
            try {
                zombie();
                kinds();
                settings();
                candle();
                boss();
                film.fadeOut(1.2);
                film.stop();
            } catch (Throwable error) {
                // Minecraft can crash while it closes the world, and hide this one
                error.printStackTrace();
                Film.abort();
                throw error;
            }
        }
    }

    private void run(String command) { game.getServer().runCommand(command); }

    /** Faster than a sword, and without its big white sweep in front of the bars. */
    private static String weapon(String item, int damage) {
        String modifier = "{type:\"%s\",id:\"base_%s\",amount:%s,operation:\"add_value\",slot:\"mainhand\"}";
        return item + "[attribute_modifiers=[" + modifier.formatted("attack_damage", "attack_damage", damage) + "," + modifier.formatted("attack_speed", "attack_speed", -1) + "]]";
    }

    private void view(double x, double z, int yaw, int pitch) {
        run("tp @a " + x + " " + FLOOR + " " + z + " " + yaw + " " + pitch);
        context.waitTicks(60);
    }

    /** The button on the head keeps the sun away. */
    private void summon(String type, double x, double y, double z, String more) {
        run("summon " + type + " " + x + " " + (FLOOR + y) + " " + z + " {" + more + ",equipment:{head:{id:\"stone_button\"}}}");
    }

    private static Mob mob(Minecraft client, String type) {
        for (var it : client.level.entitiesForRendering()) if (it instanceof Mob mob && mob.isAlive() && mob.getType().toShortString().equals(type)) return mob;
        return null;
    }

    /** The upper part of the mob, so its bar is in the picture. Stays at the last place when it is gone. */
    private static Supplier<Vec3> at(String type, double height) {
        var last = new Vec3[1];
        return () -> {
            var client = Minecraft.getInstance();
            Mob mob = mob(client, type);
            if (mob != null) last[0] = mob.getPosition(client.getDeltaTracker().getGameTimeDeltaPartialTick(true)).add(0, height, 0);
            return last[0];
        };
    }

    /** Waits until the mob is close enough and the sword is ready again. */
    private void ready(String type) {
        film.until(client -> client.hitResult instanceof EntityHitResult hit && hit.getEntity() == mob(client, type) && client.player.getAttackStrengthScale(-1) >= 1 && mob(client, type).hurtTime == 0, 300);
    }

    private void strike(String type, boolean critical) {
        ready(type);
        float before = context.computeOnClient(client -> mob(client, type).getHealth());
        if (critical) {
            context.getInput().holdKey(options -> options.keyJump);
            film.hold(.1);
            context.getInput().releaseKey(options -> options.keyJump);
            film.until(client -> client.player.getDeltaMovement().y < -.12, 40);
        }
        context.getInput().pressKey(options -> options.keyAttack);
        film.hold(.15);
        System.out.println("HIT " + type + " " + before + " -> " + context.<Float, RuntimeException>computeOnClient(client -> mob(client, type) instanceof LivingEntity mob ? mob.getHealth() : 0f));
    }

    /** Until it is dead. Now and then a hit does nothing. */
    private void finish(String type) {
        for (int hit = 0; hit < 6 && context.computeOnClient(client -> mob(client, type) != null); hit++) strike(type, false);
        context.runOnClient(client -> { if (mob(client, type) != null) throw new AssertionError(type + " is alive"); });
    }

    private void zombie() {
        film.look(new Vec3(-1, FLOOR + 2, -10), 5);
        film.walk(2, 3.2, .012);
        film.fadeIn(1.6);
        film.title(true);
        film.hold(3.4);
        film.title(false);
        film.hold(.9);
        film.voice("intro");
        film.cue(1);
        film.look(at("zombie", 1.4), 2);
        film.walk(1, -1, .05);
        film.cue(5);
        run("data merge entity @e[type=zombie,limit=1] {NoAI:0b,Silent:0b}");
        film.pause(.2);
        film.voice("bar");
        strike("zombie", false);
        film.say(null, "Every mob you attack shows its health");
        // Always backing off a little, so there is space for its bar
        film.walk(1.6, 5, .045);
        for (int hit = 0; hit < 3; hit++) strike("zombie", false);
        film.voice("number");
        for (int hit = 0; hit < 3; hit++) strike("zombie", false);
        film.voice("crit");
        film.say(null, "Gold numbers are critical hits");
        strike("zombie", true);
        finish("zombie");
        film.hold(.2);
        film.voice("dead");
        film.pause(.6);
    }

    private void kinds() {
        film.cut(() -> {
            run("kill @e[type=!player]");
            run("item replace entity @p weapon.mainhand with " + weapon("stone_axe", 2));
            view(4, 2.5, 165, 2);
            summon("cow", 2.8, 0, -3, "PersistenceRequired:1b,Rotation:[60f,0f],attributes:[{id:\"movement_speed\",base:0.0},{id:\"knockback_resistance\",base:1}]");
            summon("enderman", -1, 0, -7, CALM + ",Rotation:[-20f,0f]");
            summon("blaze", -5, .4, -4.5, CALM + ",Rotation:[-50f,0f]");
            context.waitTicks(20);
        });
        film.say(null, "Each kind of mob has its own bar");
        film.look(at("cow", 1));
        film.walk(3.3, -.4, .07);
        film.fadeIn();
        film.voice("cow");
        strike("cow", false);
        strike("cow", false);
        film.pause(.3);
        film.look(at("enderman", 2.3), 1.4);
        // Around the cow
        film.walk(-.2, -2, .1);
        film.arrive();
        film.walk(-.5, -4.6, .1);
        film.voice("ender");
        // Otherwise it comes back and stands in front of the others
        run("tp @e[type=cow] 9 " + FLOOR + " 6");
        strike("enderman", false);
        strike("enderman", true);
        strike("enderman", false);
        film.pause(0);
        strike("enderman", true);
        film.hold(.3);
        film.look(at("blaze", 1.2), 1.3);
        film.walk(-3.2, -2.8, .1);
        film.voice("blaze");
        strike("blaze", false);
        strike("blaze", true);
        strike("blaze", false);
        strike("blaze", true);
        film.pause(.3);
    }

    private void settings() {
        film.cut(() -> {
            run("kill @e[type=!player]");
            view(1, 1, 176, 0);
            summon("zombie", -1, 0, -6.5, CALM + ",attributes:[{id:\"armor\",base:0},{id:\"attack_damage\",base:0},{id:\"movement_speed\",base:0.3},{id:\"knockback_resistance\",base:0.35}]");
            context.waitTicks(20);
            context.runOnClient(client -> Config.SIZE.set(100));
            context.setScreen(() -> BookbinderSettings.createScreen(null, "pulseline"));
            context.waitTicks(20);
        });
        film.say(null, null);
        film.fadeIn();
        film.voice("set");
        film.cue(1.2);
        point(60, 131);
        film.click();
        film.pause(.2);
        film.voice("styles");
        var style = open(1);
        // Every style for a moment, with its preview on the note
        for (int i = 0; i < 9; i++) {
            pointEntry(style, i, 9);
            film.hold(.4);
        }
        film.pause(.2);
        film.voice("pick");
        pointEntry(style, Style.CANDLE.ordinal(), 9);
        film.hold(.4);
        film.click();
        film.pause(.5);
        film.voice("burn");
        var death = open(4);
        pointEntry(death, Look.Death.BURN.ordinal(), 3);
        film.hold(.3);
        film.click();
        film.pause(1.6);
        point(60, 131);
        scroll(-1);
        category(5);
        film.voice("move");
        film.cue(.4);
        var effect = open(0);
        for (var it : List.of(Look.Effect.HOP, Look.Effect.RISE, Look.Effect.SLAM)) {
            pointEntry(effect, it.ordinal(), 4);
            film.hold(1.1);
        }
        film.click();
        film.pause(1.2);
        film.voice("size");
        point(60, 110);
        scroll(1);
        category(0);
        Area size = context.computeOnClient(client -> tree(((BookbinderScreen) client.gui.screen()).getTab().right().widgets()).stream().filter(it -> it instanceof SliderRow).toList().getFirst().getArea());
        slide(size, 100);
        context.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
        slide(size, 200);
        film.hold(.6);
        slide(size, 150);
        context.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
        film.pause(1.2);
        context.runOnClient(client -> {
            if (Config.EFFECT.get() != Look.Effect.SLAM || Config.SIZE.get() != 150) throw new AssertionError(Config.EFFECT.get() + " " + Config.SIZE.get());
            var group = Config.CLASSES.get(MobClass.HOSTILE);
            if (group.style.get() != Style.CANDLE || group.death.get() != Look.Death.BURN) throw new AssertionError(group.style.get() + " " + group.death.get());
        });
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitTicks(2);
    }

    private void candle() {
        film.voice("again");
        film.look(at("zombie", 1.5), 1.4);
        run("data merge entity @e[type=zombie,limit=1] {NoAI:0b,Silent:0b}");
        film.walk(.6, -1, .06);
        strike("zombie", false);
        film.walk(.9, 1.8, .035);
        strike("zombie", true);
        strike("zombie", false);
        strike("zombie", false);
        strike("zombie", true);
        finish("zombie");
        film.hold(.5);
        film.voice("melt");
        film.pause(.9);
    }

    private void boss() {
        film.cut(() -> {
            run("kill @e[type=!player]");
            run("time set 11900");
            run("item replace entity @p weapon.mainhand with " + weapon("netherite_axe", 7));
            run("attribute @p attack_damage base set 3");
            run("attribute @p entity_interaction_range base set 4.6");
            view(2.5, 3.5, 155, -8);
            summon("wither", -1, .3, -6.5, CALM + ",Health:96f,Rotation:[-20f,0f],attributes:[{id:\"armor\",base:0}]");
            context.waitTicks(40);
        });
        film.look(at("wither", 2.9), 2);
        film.walk(1.6, .9, .04);
        film.fadeIn(1.3);
        film.say(null, "Bosses get the big one");
        film.voice("boss");
        film.cue(1);
        film.walk(.1, -2.4, .11);
        for (int hit = 0; hit < 7; hit++) {
            strike("wither", hit % 2 == 1);
            if (hit == 3) film.walk(-.7, -2.5, .05);
        }
        finish("wither");
        film.hold(.5);
        film.voice("win");
        film.pause(1);
        film.look(new Vec3(-12, FLOOR + 5, -14), 3);
        film.walk(1, -2.5, .025);
        film.voice("end");
        film.cue(1.4);
        film.say(null, "Client-side: works on any server");
        film.cue(6);
        film.title(true);
        film.pause(2.2);
    }

    /** A scene for the thumbnail: a wither and a zombie with their bars. */
    private void thumbnail(Path file) {
        run("attribute @p entity_interaction_range base set 30");
        summon("wither", 3.4, .4, -6, CALM + ",Health:170f,Rotation:[25f,0f]");
        summon("zombie", .3, 0, -3.4, CALM + ",Health:15f,Rotation:[-5f,0f]");
        view(.5, 1.5, 180, -4);
        film.start(file);
        film.fadeIn(.1);
        for (String type : new String[] {"wither", "zombie"}) {
            film.look(at(type, type.equals("wither") ? 2.6 : 1.5), .5);
            film.settle();
            strike(type, false);
        }
        run("gamemode spectator @a");
        context.runOnClient(client -> client.gui.hud.getBossOverlay().reset());
        double[][] views = {{.7, 0, .4, 168, 5}, {.7, 0, .2, 166, 4}, {.4, 0, .4, 170, 4}, {.4, 0, .2, 167, 4}};
        for (double[] it : views) {
            run("tp @a " + it[0] + " " + (FLOOR + it[1]) + " " + it[2] + " " + it[3] + " " + it[4]);
            film.look(new Vec3(it[0] - 10 * Math.sin(Math.toRadians(it[3])), FLOOR + 1.62 - 10 * Math.tan(Math.toRadians(it[4])), it[2] + 10 * Math.cos(Math.toRadians(it[3]))), .3);
            film.hold(.6);
        }
        film.stop();
    }

    private static List<BookWidget> tree(List<? extends BookWidget> widgets) {
        return widgets.stream().<BookWidget>mapMulti((it, all) -> {
            all.accept(it);
            tree(it.getChildren()).forEach(all);
        }).toList();
    }

    /** Opens a category on the left page. Only those that are shown count. */
    private void category(int index) {
        Area area = context.computeOnClient(client -> tree(((BookbinderScreen) client.gui.screen()).getTab().left().widgets()).stream()
            .<EntryView<?>>mapMulti((it, all) -> { if (it instanceof EntryView<?> view) all.accept(view); }).map(it -> entry(it, index)).findFirst().orElseThrow());
        point(area.x() + 34, area.getCenterY());
        film.click();
        film.hold(.3);
    }

    private void scroll(int direction) {
        for (int step = 0; step < 4; step++) {
            context.getInput().scroll(direction);
            film.hold(.08);
        }
        film.hold(.2);
    }

    private static <T> Area entry(EntryView<T> view, int index) { return view.getEntryArea(view.getEntries().get(index)); }

    /** Moves the mouse to a value of the slider for the size. */
    private void slide(Area area, int percent) {
        point(area.x() + 9.5 + (area.w() - 19) * (percent - 50) / 150.0, area.y() + 20);
    }

    /** Opens the choices of a row on the right page. */
    private BookOverlay open(int row) {
        var setting = context.computeOnClient(client -> tree(((BookbinderScreen) client.gui.screen()).getTab().right().widgets()).stream().filter(it -> it instanceof SettingRow && it.isVisible()).toList().get(row));
        Area area = context.computeOnClient(client -> setting.getArea());
        point(area.x() + area.w() - 34, area.getCenterY());
        film.click();
        var sheet = context.computeOnClient(client -> setting.getOverlay());
        context.waitFor(client -> sheet.acceptsClick(true));
        film.hold(.2);
        return sheet;
    }

    private void pointEntry(BookOverlay sheet, int index, int count) {
        Area area = context.computeOnClient(client -> sheet.getArea());
        point(area.getCenterX() + 6, area.y() + area.h() * (index + .5) / count);
    }

    private void point(double x, double y) {
        double[] at = context.computeOnClient(client -> {
            var book = (BookbinderScreen) client.gui.screen();
            double scale = client.getWindow().getGuiScale();
            return new double[] {book.screenX(x) * scale, book.screenY(y) * scale};
        });
        film.point(at[0], at[1]);
    }
}

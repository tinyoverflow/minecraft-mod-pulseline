package me.tinyoverflow.pulseline.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import me.tinyoverflow.bookbinder.api.BookbinderScreen;
import me.tinyoverflow.bookbinder.api.settings.BookbinderSettings;
import me.tinyoverflow.pulseline.Fights;
import me.tinyoverflow.pulseline.bar.Look;
import me.tinyoverflow.pulseline.bar.Style;
import me.tinyoverflow.pulseline.settings.Config;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** Takes the pictures for the page of the mod. Only runs if GALLERY is set, and stops after the title if it is "title". */
public class GalleryGameTest implements FabricClientGameTest {
    /** Height of the grass of the flat world. */
    private static final int FLOOR = -60;
    private ClientGameTestContext context;
    private TestSingleplayerContext game;
    private volatile long now = System.nanoTime();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (System.getenv("GALLERY") == null) return;
        this.context = context;
        Fights.clock = () -> now;
        context.getInput().resizeWindow(2560, 1440);
        context.runOnClient(client -> {
            client.options.guiScale().set(5);
            client.resizeGui();
        });
        try (var world = context.worldBuilder().create()) {
            game = world;
            for (String command : List.of("gamerule send_command_feedback false", "gamerule advance_time false", "gamerule advance_weather false", "gamerule spawn_mobs false", "gamerule mob_drops false", "gamerule show_advancement_messages false", "time set 10200")) run(command);
            meadow();
            // Spectators have no hotbar and no crosshair. Hiding the interface would also hide the bars.
            run("gamemode spectator @a");
            Shaders.use(context);
            title();
            if (System.getenv("GALLERY").equals("title")) return;
            fight();
            styles();
            deaths();
            settings();
        }
    }

    private void run(String command) { game.getServer().runCommand(command); }

    /** Milliseconds for the bars. Every tick is 20 of them, however long the computer needs for the picture. */
    private void pause(int time) {
        for (int i = 0; i < time / 20; i++) {
            now += 20_000_000L;
            context.waitTick();
        }
    }

    private void clear() {
        run("kill @e[type=!player]");
        // Until the smoke is gone
        for (int i = 0; i < 50; i++) {
            now += 200_000_000L;
            context.waitTick();
        }
        if (!context.computeOnClient(client -> Fights.INSTANCE.bars().isEmpty())) throw new AssertionError("Still a bar");
    }

    /** They look south to the player, and the button keeps the sun away. */
    private void summon(String type, double x, double y, double z, int turn, String tag) {
        run("summon " + type + " " + x + " " + (FLOOR + y) + " " + z + " {NoAI:1b,Silent:1b,PersistenceRequired:1b,Rotation:[" + turn + "f,0f],equipment:{head:{id:\"stone_button\"}},Tags:[\"" + tag + "\"]}");
    }

    private void hurt(String tag, double damage) {
        run("damage @e[tag=" + tag + ",limit=1] " + damage + " minecraft:player_attack by @p");
    }

    /** A clearing in front of a forest, with the rest of an old wall. */
    private void meadow() {
        run("tp @a 0.5 " + FLOOR + " 0.5 180 -3");
        context.waitTicks(60);
        var random = new Random(4);
        for (int x = -36; x <= 36; x += 4) for (int z = 0; z < 3; z++) {
            run("place feature minecraft:" + (random.nextInt(4) == 0 ? "birch" : "oak") + " " + (x + random.nextInt(3)) + " " + FLOOR + " " + (-13 - Math.abs(x) / 6 - z * 6 - random.nextInt(3)));
        }
        String[] stones = {"stone_bricks", "mossy_stone_bricks", "cracked_stone_bricks", "mossy_cobblestone"};
        for (int x = -9; x <= 9; x++) {
            int height = Math.abs(x) < 3 ? 0 : 1 + random.nextInt(3);
            for (int y = 0; y < height; y++) run("setblock " + x + " " + (FLOOR + y) + " -10 minecraft:" + stones[random.nextInt(4)]);
        }
        for (int i = 0; i < 110; i++) {
            run("setblock " + (random.nextInt(31) - 15) + " " + FLOOR + " " + (-2 - random.nextInt(10)) + " minecraft:" + new String[] {"short_grass", "short_grass", "fern", "dandelion", "cornflower", "oxeye_daisy"}[random.nextInt(6)] + " keep");
        }
        run("kill @e[type=item]");
    }

    private void mobs() {
        summon("skeleton", -5.8, 0, -6.3, -25, "a");
        summon("zombie", -2.7, 0, -5.2, -15, "b");
        summon("cow", 3, 0, -6, 50, "c");
        summon("blaze", 5.4, .4, -7, 25, "d");
        context.waitTicks(20);
    }

    private void title() {
        run("tp @a 0.5 " + FLOOR + " 0.5 180 5");
        mobs();
        // A longer time ago, so only the last hit has a number.
        for (String[] hit : new String[][] {{"a", "5"}, {"b", "9"}, {"c", "2"}, {"d", "13"}}) hurt(hit[0], Double.parseDouble(hit[1]));
        pause(1600);
        hurt("a", 4);
        hurt("b", 6);
        hurt("c", 3);
        hurt("d", 5);
        // Until they are no longer red
        pause(240);
        context.takeScreenshot("title-pulseline");
        clear();
    }

    /** As the player sees it, with a sword in the hand. */
    private void fight() {
        run("gamemode survival @a");
        run("tp @a 0.5 " + FLOOR + " 0.5 180 12");
        run("item replace entity @p weapon.mainhand with diamond_sword");
        summon("zombie", .5, 0, -2.4, 0, "a");
        summon("skeleton", -2.6, 0, -4.5, -20, "b");
        summon("cow", 3.4, 0, -4.5, 60, "c");
        context.waitTicks(30);
        hurt("b", 12);
        hurt("c", 4);
        hurt("a", 6);
        pause(1500);
        context.getInput().holdKeyFor(options -> options.keyJump, 1);
        context.waitFor(client -> client.player.getDeltaMovement().y < -.28);
        context.getInput().pressKey(options -> options.keyAttack);
        pause(260);
        context.takeScreenshot("fight");
        run("gamemode spectator @a");
        run("clear @a");
        clear();
    }

    private void styles() {
        run("tp @a 0.5 " + FLOOR + " -1.8 180 2");
        context.runOnClient(client -> Config.MODE.set(Config.Mode.UNIFORM));
        String[] mobs = {"zombie", "creeper", "skeleton", "cow", "wolf", "blaze", "witch", "pig", "ravager"};
        for (Style style : Style.values()) {
            context.runOnClient(client -> Config.ALL.style.set(style));
            summon(mobs[style.ordinal() % mobs.length], .5, 0, -5.5, 0, "a");
            context.waitTicks(10);
            int strength = style == Style.BOSS ? 12 : 1;
            hurt("a", 2 * strength);
            pause(1400);
            hurt("a", 3 * strength);
            pause(240);
            context.takeScreenshot("style-" + style.name().toLowerCase(Locale.ROOT));
            clear();
        }
    }

    private void deaths() {
        context.runOnClient(client -> {
            Config.ALL.style.set(Style.RPG);
            Config.TEMPO.set(Look.Tempo.SLOW);
        });
        for (var death : Look.Death.values()) {
            context.runOnClient(client -> Config.ALL.death.set(death));
            summon("zombie", .5, 0, -5.5, 0, "a");
            context.waitTicks(10);
            hurt("a", 6);
            pause(900);
            hurt("a", 50);
            pause(380);
            context.takeScreenshot("death-" + death.name().toLowerCase(Locale.ROOT));
            clear();
        }
        context.runOnClient(client -> {
            Config.ALL.death.set(Look.Death.BREAK);
            Config.TEMPO.set(Look.Tempo.NORMAL);
            Config.MODE.set(Config.Mode.CLASSES);
        });
    }

    private void settings() {
        context.runOnClient(client -> me.tinyoverflow.bookbinder.internal.Config.get().setDesign(me.tinyoverflow.bookbinder.api.Design.LIGHT));
        context.setScreen(() -> BookbinderSettings.createScreen(null, "pulseline"));
        for (String[] page : new String[][] {{"general", "59"}, {"hostile", "131"}}) {
            click(60, Integer.parseInt(page[1]));
            hover(-500, -500);
            context.waitTicks(40);
            context.takeScreenshot("settings-" + page[0]);
        }
        context.setScreen(() -> null);
    }

    private void hover(double x, double y) {
        double[] position = context.computeOnClient(client -> {
            var book = (BookbinderScreen) client.gui.screen();
            int scale = client.getWindow().getGuiScale();
            return new double[] {book.screenX(x) * scale, book.screenY(y) * scale};
        });
        context.getInput().setCursorPos(position[0], position[1]);
        context.waitTick();
    }

    private void click(double x, double y) {
        hover(x, y);
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTick();
    }
}

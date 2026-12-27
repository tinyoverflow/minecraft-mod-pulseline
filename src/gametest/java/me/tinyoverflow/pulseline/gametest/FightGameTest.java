package me.tinyoverflow.pulseline.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import java.util.Locale;
import me.tinyoverflow.bookbinder.api.settings.BookbinderSettings;
import me.tinyoverflow.pulseline.Fights;
import me.tinyoverflow.pulseline.bar.HealthBar;
import me.tinyoverflow.pulseline.bar.Look;
import me.tinyoverflow.pulseline.bar.Style;
import me.tinyoverflow.pulseline.settings.Config;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** Fights against real mobs. They stand still and are hurt with commands, which is the same for the client. */
public class FightGameTest implements FabricClientGameTest {
    private ClientGameTestContext context;
    private TestSingleplayerContext game;

    @Override
    public void runTest(ClientGameTestContext context) {
        this.context = context;
        context.getInput().resizeWindow(1280, 720);
        context.runOnClient(client -> {
            client.options.guiScale().set(2);
            client.resizeGui();
        });
        try (var world = context.worldBuilder().create()) {
            game = world;
            for (String command : List.of("gamerule advance_time false", "time set noon", "gamerule spawn_mobs false", "tp @p 0 100 0 0 5", "fill -12 99 -6 12 99 14 grass_block", "fill -12 100 -6 12 110 14 air")) run(command);
            world.getConnection().waitForChunksRender();
            classes();
            styles();
            deaths();
            numbers();
            details();
            settings();
        }
    }

    private void run(String command) { game.getServer().runCommand(command); }

    private void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private List<HealthBar> bars() { return context.computeOnClient(client -> Fights.INSTANCE.bars()); }

    /** The bars follow the clock, but the ticks of a test are faster. */
    private void waitForNoBars() { context.waitFor(client -> Fights.INSTANCE.bars().isEmpty(), 1000); }

    /** Milliseconds on the clock. */
    private void pause(int time) {
        long end = System.nanoTime() + time * 1_000_000L;
        while (System.nanoTime() < end) context.waitTick();
    }

    private void clear() {
        run("kill @e[type=!player]");
        context.waitTicks(25);
        waitForNoBars();
    }

    private void summon(String type, double x, double z, String tag) {
        run("summon " + type + " " + x + " 100 " + z + " {NoAI:1b,Silent:1b,PersistenceRequired:1b,Rotation:[180f,0f],equipment:{head:{id:\"stone_button\"}},Tags:[\"" + tag + "\"]}");
    }

    private void hurt(String tag, double damage) {
        run("damage @e[tag=" + tag + ",limit=1] " + damage + " minecraft:player_attack by @p");
    }

    private void classes() {
        summon("cow", 3.6, 7, "a");
        summon("wolf", 1.2, 5, "b");
        summon("zombie", -1.2, 6, "c");
        summon("wither", -6.5, 11, "d");
        context.waitTicks(10);
        check(bars().isEmpty(), "A bar without a hit");
        hurt("a", 3);
        hurt("b", 3);
        hurt("c", 7);
        hurt("d", 90);
        context.waitTicks(2);
        pause(250);
        context.takeScreenshot("classes");
        check(bars().size() == 4, "Bars: " + bars().size());
        check(bars().stream().anyMatch(it -> it.value().equals("7/10")), "The cow");
        check(bars().stream().anyMatch(it -> it.look().style() == Style.BOSS && it.life() < 230), "The wither");
        // After a while they are gone.
        waitForNoBars();
        clear();
    }

    private void styles() {
        context.runOnClient(client -> Config.MODE.set(Config.Mode.UNIFORM));
        for (Style style : Style.values()) {
            context.runOnClient(client -> Config.ALL.style.set(style));
            summon(style == Style.POTION ? "blaze" : style == Style.CANDLE ? "enderman" : style == Style.PLAIN ? "drowned" : "zombie", 0, 4, "a");
            context.waitTicks(5);
            hurt("a", 3);
            pause(1000);
            hurt("a", 5);
            context.waitTicks(2);
            pause(180);
            context.takeScreenshot("style-" + style.name().toLowerCase(Locale.ROOT));
            check(bars().size() == 1 && bars().getFirst().look().style() == style, "No bar in this style: " + style + " " + bars().size());
            clear();
        }
    }

    private void deaths() {
        context.runOnClient(client -> {
            Config.ALL.style.set(Style.BOOK);
            Config.TEMPO.set(Look.Tempo.SLOW);
        });
        for (var death : Look.Death.values()) {
            context.runOnClient(client -> Config.ALL.death.set(death));
            summon("zombie", 0, 4, "a");
            context.waitTicks(5);
            hurt("a", 6);
            pause(600);
            hurt("a", 50);
            context.waitTicks(2);
            pause(330);
            context.takeScreenshot("death-" + death.name().toLowerCase(Locale.ROOT));
            check(bars().size() == 1 && bars().getFirst().isDead(), "The mob is not dead");
            clear();
        }
        context.runOnClient(client -> {
            Config.ALL.death.set(Look.Death.BREAK);
            Config.TEMPO.set(Look.Tempo.NORMAL);
        });
    }

    private void numbers() {
        // A real hit with a jump, so it is critical.
        summon("iron_golem", 0, 2.5, "a");
        run("item replace entity @p weapon.mainhand with diamond_sword");
        run("gamemode survival @p");
        context.waitTicks(30);
        context.getInput().holdKeyFor(options -> options.keyJump, 1);
        context.waitTicks(8);
        context.getInput().pressKey(options -> options.keyAttack);
        context.waitTicks(4);
        context.takeScreenshot("critical");
        check(bars().size() == 1, "The real hit has no bar");
        check(bars().getFirst().power() == 3, "Not critical: " + bars().getFirst().value());
        run("gamemode creative @p");
        clear();
    }

    private void details() {
        // Hits of others do not matter, not even from the own wolf.
        summon("zombie", 0, 4, "a");
        summon("cow", 2, 4, "b");
        context.waitTicks(5);
        run("damage @e[tag=a,limit=1] 3 minecraft:mob_attack by @e[tag=b,limit=1]");
        run("damage @e[tag=b,limit=1] 3 minecraft:on_fire");
        context.waitTicks(5);
        check(bars().isEmpty(), "A bar for the hit of someone else");
        // For a moment after a hit a mob cannot be hurt again.
        context.waitTicks(20);
        // Healing, and a wall in between.
        hurt("a", 10);
        context.waitTicks(5);
        double life = bars().getFirst().life();
        run("data merge entity @e[tag=a,limit=1] {Health:19f}");
        run("fill -3 100 2 3 104 2 stone");
        context.waitTicks(10);
        check(bars().getFirst().life() > life, "Not healed");
        context.takeScreenshot("behind-a-wall");
        run("fill -3 100 2 3 104 2 air");
        // A mob that is taken away without dying.
        run("tp @e[tag=a,limit=1] 0 -200 0");
        waitForNoBars();
        clear();
        // Switched off for its class.
        context.runOnClient(client -> {
            Config.MODE.set(Config.Mode.CLASSES);
            Config.CLASSES.get(me.tinyoverflow.pulseline.MobClass.HOSTILE).enabled.set(false);
        });
        summon("zombie", 0, 4, "a");
        context.waitTicks(5);
        hurt("a", 5);
        context.waitTicks(5);
        check(bars().isEmpty(), "A bar although they are switched off");
        context.runOnClient(client -> Config.CLASSES.get(me.tinyoverflow.pulseline.MobClass.HOSTILE).enabled.set(true));
        clear();
        // A big mob right in front of the player, and its name is not there twice.
        run("summon ghast 0 101 6 {NoAI:1b,Silent:1b,CustomName:\"Fridolin\",CustomNameVisible:1b,Tags:[\"a\"]}");
        context.waitTicks(5);
        hurt("a", 4);
        context.waitTicks(10);
        context.takeScreenshot("big");
        clear();
        run("summon ender_dragon 0 104 13 {NoAI:1b,Silent:1b,Tags:[\"a\"]}");
        context.waitTicks(5);
        hurt("a", 30);
        context.waitTicks(10);
        context.takeScreenshot("dragon");
        run("kill @e[type=!player]");
        context.waitFor(client -> Fights.INSTANCE.bars().stream().allMatch(HealthBar::isDead), 100);
        waitForNoBars();
        context.waitTicks(250);
    }

    private void settings() {
        // German, because its words are longer.
        context.runOnClient(client -> {
            client.options.languageCode = "de_de";
            client.getLanguageManager().setSelected("de_de");
        });
        context.computeOnClient(net.minecraft.client.Minecraft::reloadResourcePacks);
        context.waitFor(client -> client.gui.overlay() == null, 1200);
        context.setScreen(() -> BookbinderSettings.createScreen(null, "pulseline"));
        // Pages: general, passive, neutral, hostile, bosses.
        int[] rows = {59, 93, 112, 131, 150};
        for (int i = 0; i < rows.length; i++) {
            click(60, rows[i]);
            pause(900);
            context.takeScreenshot("settings-" + i);
        }
        // Nothing of the preview may be cut off, however big the bar is.
        for (int[] values : new int[][] {{100, 4}, {110, 4}, {150, 4}, {200, 4}, {100, 12}, {100, 20}, {200, 20}, {50, 0}}) {
            context.runOnClient(client -> {
                Config.SIZE.set(values[0]);
                Config.GAP.set(values[1]);
            });
            click(60, 59);
            pause(900);
            context.takeScreenshot("preview-" + values[0] + "-" + values[1]);
            click(60, 150);
        }
        context.runOnClient(client -> {
            Config.SIZE.set(100);
            Config.GAP.set(4);
        });
        pause(900);
        // A mob from each world, one after the other.
        click(60, 59);
        hover(290, 60);
        for (int i = 0; i < 9; i++) {
            pause(1500);
            context.takeScreenshot("origin-" + i);
        }
        click(60, 150);
        pause(900);
        // The style at the page of the bosses, and its list.
        click(290, 60);
        pause(500);
        context.takeScreenshot("settings-styles");
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        // The dying preview.
        hover(290, 132);
        pause(1300);
        context.takeScreenshot("settings-death");
        hover(60, 150);
        context.getInput().scroll(-20);
        pause(900);
        for (int y : new int[] {134, 169}) {
            click(60, y);
            pause(900);
            context.takeScreenshot("settings-end");
        }
        context.setScreen(() -> null);
        // With the interface hidden nothing may happen.
        summon("zombie", 0, 4, "a");
        context.waitTicks(5);
        context.getInput().pressKey(InputConstants.KEY_F1);
        hurt("a", 3);
        pause(300);
        context.takeScreenshot("hidden");
        context.getInput().pressKey(InputConstants.KEY_F1);
        clear();
    }

    private void hover(double x, double y) {
        double[] position = context.computeOnClient(client -> {
            var book = (me.tinyoverflow.bookbinder.api.BookbinderScreen) client.gui.screen();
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

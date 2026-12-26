package me.tinyoverflow.pulseline.settings;

import java.util.EnumMap;
import java.util.Map;
import me.tinyoverflow.bookbinder.api.settings.SettingValue;
import me.tinyoverflow.bookbinder.api.settings.SettingsFile;
import me.tinyoverflow.pulseline.MobClass;
import me.tinyoverflow.pulseline.Pulseline;
import me.tinyoverflow.pulseline.bar.Look;
import me.tinyoverflow.pulseline.bar.Style;

/** What the player has chosen, stored in {@code config/pulseline.json}. */
public final class Config {
    public enum Mode { UNIFORM, CLASSES }

    /** What can differ between the classes of mobs. */
    public static final class Group {
        public final SettingValue<Boolean> enabled;
        public final SettingValue<Style> style;
        public final SettingValue<Boolean> name;
        public final SettingValue<Boolean> value;
        public final SettingValue<Look.Death> death;
        public final SettingValue<Look.Fire> fire;

        private Group(String key, Style style) {
            enabled = FILE.toggle(key + ".enabled", true);
            this.style = FILE.choice(key + ".style", style);
            name = FILE.toggle(key + ".name", true);
            value = FILE.toggle(key + ".value", true);
            death = FILE.choice(key + ".death", Look.Death.BREAK);
            fire = FILE.choice(key + ".fire", Look.Fire.CENTER);
        }

        /** Also if it is switched off. */
        public Look look() {
            return new Look(style.get(), name.get(), value.get(), death.get(), fire.get(), EFFECT.get(), GAP.get() / 20.0, DELAY.get() / 10.0, STAY.get(), TEMPO.get(), SIZE.get() / 100.0, ORIGIN.get());
        }
    }

    private static final SettingsFile FILE = SettingsFile.of(Pulseline.ID);
    public static final SettingValue<Mode> MODE = FILE.choice("mode", Mode.CLASSES);
    /** Only for the uniform mode. */
    public static final SettingValue<Boolean> BIG_BOSSES = FILE.toggle("bigBarForBosses", true);
    public static final SettingValue<Boolean> ORIGIN = FILE.toggle("colorByOrigin", true);
    /** Percent. */
    public static final SettingValue<Integer> SIZE = FILE.number("size", 100);
    /** Twentieths of a block. */
    public static final SettingValue<Integer> GAP = FILE.number("gap", 4);
    public static final SettingValue<Look.Effect> EFFECT = FILE.choice("damageNumbers", Look.Effect.HOP);
    public static final SettingValue<Look.Tempo> TEMPO = FILE.choice("tempo", Look.Tempo.NORMAL);
    /** Tenths of a second. */
    public static final SettingValue<Integer> DELAY = FILE.number("delayAfterDeath", 0);
    /** Seconds. */
    public static final SettingValue<Integer> STAY = FILE.number("visibleWithoutHit", 5);
    public static final Group ALL = new Group("all", Style.RPG);
    public static final Map<MobClass, Group> CLASSES = new EnumMap<>(Map.of(
        MobClass.PASSIVE, new Group("passive", Style.HEARTS),
        MobClass.NEUTRAL, new Group("neutral", Style.BOOK),
        MobClass.HOSTILE, new Group("hostile", Style.RPG),
        MobClass.BOSS, new Group("boss", Style.BOSS)));

    private Config() {}

    /** Null if these mobs have no bar. */
    public static Look look(MobClass kind) {
        if (MODE.get() == Mode.UNIFORM) {
            Look look = ALL.look();
            return kind == MobClass.BOSS && BIG_BOSSES.get() ? look.withStyle(Style.BOSS) : look;
        }
        Group group = CLASSES.get(kind);
        return group.enabled.get() ? group.look() : null;
    }
}

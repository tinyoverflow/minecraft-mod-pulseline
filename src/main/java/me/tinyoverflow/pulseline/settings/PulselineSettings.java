package me.tinyoverflow.pulseline.settings;

import java.util.List;
import java.util.Locale;
import java.util.function.BiFunction;
import java.util.function.BooleanSupplier;
import java.util.function.IntFunction;
import me.tinyoverflow.bookbinder.api.BookbinderMod;
import me.tinyoverflow.bookbinder.api.UpdateSource;
import me.tinyoverflow.bookbinder.api.settings.Setting;
import me.tinyoverflow.bookbinder.api.settings.SettingValue;
import me.tinyoverflow.bookbinder.api.settings.SettingsCategory;
import me.tinyoverflow.bookbinder.api.settings.SettingsChapter;
import me.tinyoverflow.bookbinder.api.widget.NumberRange;
import me.tinyoverflow.pulseline.MobClass;
import me.tinyoverflow.pulseline.bar.Look;
import me.tinyoverflow.pulseline.bar.Style;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;

/** The chapter in the book with all settings. */
public final class PulselineSettings implements BookbinderMod {
    private static boolean uniform() { return Config.MODE.get() == Config.Mode.UNIFORM; }
    private static boolean classes() { return !uniform(); }

    private static Component text(String key, Object... arguments) {
        return Component.translatable("pulseline.settings." + key, arguments);
    }

    private static <E extends Enum<E>> Setting<E> choice(String key, SettingValue<E> value) {
        return Setting.choice(text(key), List.of(value.getDefault().getDeclaringClass().getEnumConstants()), it -> text(key + "." + lower(it)), value)
            .setDescription(it -> text(key + "." + lower(it) + ".description"));
    }

    private static Setting<Boolean> toggle(String key, SettingValue<Boolean> value) {
        return Setting.toggle(text(key), value).setDescription(text(key + ".description"));
    }

    private static Setting<Integer> slider(String key, int min, int max, int step, IntFunction<Component> format, SettingValue<Integer> value) {
        return Setting.slider(text(key), new NumberRange(min, max, step), format, value).setDescription(text(key + ".description"));
    }

    private static String lower(Enum<?> value) { return value.name().toLowerCase(Locale.ROOT); }

    /** With the decimal separator of the language. */
    private static String number(String format, double value) {
        return String.format(Locale.ROOT, format, value).replace(".", text("decimal").getString());
    }

    /** The bar that the shared settings change, for a mob you often fight. */
    private static Look common() {
        return uniform() ? Config.ALL.look() : Config.CLASSES.get(MobClass.HOSTILE).look();
    }

    /** @param change puts the shown value into the look */
    private static <T> Setting<T> preview(Setting<T> setting, EntityType<?> mob, Preview.Focus focus, BiFunction<Look, T, Look> change) {
        return setting.setPreview(shown -> new Preview(mob, focus, () -> change.apply(common(), shown.get())));
    }

    @Override
    public UpdateSource getUpdates() {
        return UpdateSource.github("tinyoverflow/minecraft-mod-pulseline").withModrinth("DRFFFbT8");
    }

    @Override
    public SettingsChapter createSettings() {
        var chapter = new SettingsChapter();
        chapter.addCategory("general", text("general")).setDescription(text("general.description"))
            .setPreview(() -> new Preview(EntityTypes.ZOMBIE, Preview.Focus.FIGHT, PulselineSettings::common))
            .add(
                preview(choice("mode", Config.MODE), EntityTypes.ZOMBIE, Preview.Focus.FIGHT, (look, mode) -> (mode == Config.Mode.UNIFORM ? Config.ALL : Config.CLASSES.get(MobClass.HOSTILE)).look()),
                preview(toggle("big_bosses", Config.BIG_BOSSES), EntityTypes.WITHER, Preview.Focus.FIGHT, (look, big) -> big ? look.withStyle(Style.BOSS) : look).setVisible(PulselineSettings::uniform),
                toggle("origin", Config.ORIGIN).setPreview(shown -> new Preview(List.of(EntityTypes.ZOMBIE, EntityTypes.BLAZE, EntityTypes.ENDERMAN), Preview.Focus.FIGHT, PulselineSettings::common)),
                preview(slider("size", 50, 200, 10, it -> Component.literal(it + " %"), Config.SIZE), EntityTypes.ZOMBIE, Preview.Focus.FIGHT, (look, size) -> look),
                preview(slider("gap", 0, 20, 1, it -> text("blocks", number("%.2f", it / 20.0)), Config.GAP), EntityTypes.ZOMBIE, Preview.Focus.FIGHT, (look, gap) -> look));
        group(chapter, "all", Config.ALL, EntityTypes.ZOMBIE, PulselineSettings::uniform);
        for (MobClass kind : MobClass.values()) {
            group(chapter, lower(kind), Config.CLASSES.get(kind), switch (kind) {
                case PASSIVE -> EntityTypes.COW;
                case NEUTRAL -> EntityTypes.WOLF;
                case HOSTILE -> EntityTypes.ZOMBIE;
                case BOSS -> EntityTypes.WITHER;
            }, PulselineSettings::classes);
        }
        chapter.addCategory("damage", text("damage")).setGroup(text("motion")).setDescription(text("damage.description"))
            .add(preview(choice("effect", Config.EFFECT), EntityTypes.ZOMBIE, Preview.Focus.FIGHT, Look::withEffect));
        chapter.addCategory("times", text("times")).setGroup(text("motion")).setDescription(text("times.description"))
            .setPreview(() -> new Preview(EntityTypes.ZOMBIE, Preview.Focus.DEATH, PulselineSettings::common))
            .add(
            slider("stay", 1, 15, 1, it -> text("seconds", it), Config.STAY),
            preview(slider("delay", 0, 30, 1, it -> it == 0 ? text("at_once") : text("seconds", number("%.1f", it / 10.0)), Config.DELAY), EntityTypes.ZOMBIE, Preview.Focus.DEATH, (look, delay) -> look),
            preview(choice("tempo", Config.TEMPO), EntityTypes.ZOMBIE, Preview.Focus.DEATH, Look::withTempo));
        return chapter;
    }

    private static void group(SettingsChapter chapter, String key, Config.Group group, EntityType<?> mob, BooleanSupplier visible) {
        SettingsCategory category = chapter.addCategory(key, text(key)).setGroup(text("look")).setDescription(text(key + ".description")).setVisible(visible)
            .setPreview(() -> new Preview(mob, Preview.Focus.FIGHT, group::look));
        BooleanSupplier on = () -> group == Config.ALL || group.enabled.get();
        if (group != Config.ALL) category.add(toggle("enabled", group.enabled));
        category.add(
            part(choice("style", group.style), mob, group, Preview.Focus.FIGHT, Look::withStyle).setVisible(on),
            part(toggle("name", group.name), mob, group, Preview.Focus.FIGHT, Look::withName).setVisible(on),
            part(toggle("value", group.value), mob, group, Preview.Focus.FIGHT, Look::withValue).setVisible(on),
            part(choice("death", group.death), mob, group, Preview.Focus.DEATH, Look::withDeath).setVisible(on),
            part(choice("fire", group.fire), mob, group, Preview.Focus.DEATH, Look::withFire).setVisible(() -> on.getAsBoolean() && group.death.get() == Look.Death.BURN));
    }

    private static <T> Setting<T> part(Setting<T> setting, EntityType<?> mob, Config.Group group, Preview.Focus focus, BiFunction<Look, T, Look> change) {
        return setting.setPreview(shown -> new Preview(mob, focus, () -> change.apply(group.look(), shown.get())));
    }
}

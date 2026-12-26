package me.tinyoverflow.pulseline;

import java.util.Set;
import me.tinyoverflow.pulseline.bar.Origin;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.monster.Enemy;

/** What kind of mob something is. It depends on the kind only, not on whether it is angry right now. */
public final class Mobs {
    /** Other mods put their bosses in there. */
    private static final TagKey<EntityType<?>> BOSSES = TagKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("c", "bosses"));
    private static final Set<EntityType<?>> BOSS = Set.of(EntityTypes.ENDER_DRAGON, EntityTypes.WITHER, EntityTypes.WARDEN, EntityTypes.ELDER_GUARDIAN);
    /** They fight back although the game does not mark them as neutral. */
    private static final Set<EntityType<?>> NEUTRAL = Set.of(EntityTypes.LLAMA, EntityTypes.TRADER_LLAMA, EntityTypes.PANDA, EntityTypes.DOLPHIN, EntityTypes.GOAT);
    private static final Set<EntityType<?>> NETHER = Set.of(EntityTypes.BLAZE, EntityTypes.GHAST, EntityTypes.HAPPY_GHAST, EntityTypes.HOGLIN, EntityTypes.MAGMA_CUBE, EntityTypes.PIGLIN,
        EntityTypes.PIGLIN_BRUTE, EntityTypes.STRIDER, EntityTypes.WITHER, EntityTypes.WITHER_SKELETON, EntityTypes.ZOGLIN, EntityTypes.ZOMBIFIED_PIGLIN);
    private static final Set<EntityType<?>> END = Set.of(EntityTypes.ENDERMAN, EntityTypes.ENDERMITE, EntityTypes.ENDER_DRAGON, EntityTypes.SHULKER);
    private static final Set<EntityType<?>> WATER = Set.of(EntityTypes.DROWNED, EntityTypes.ELDER_GUARDIAN, EntityTypes.GUARDIAN, EntityTypes.TURTLE, EntityTypes.NAUTILUS, EntityTypes.ZOMBIE_NAUTILUS);
    /** Monsters of other mods with that much life count as bosses. */
    private static final double BOSS_LIFE = 150;

    private Mobs() {}

    public static MobClass classOf(Mob mob) {
        EntityType<?> type = mob.getType();
        boolean hostile = mob instanceof Enemy || type.getCategory() == MobCategory.MONSTER;
        boolean vanilla = EntityType.getKey(type).getNamespace().equals(Identifier.DEFAULT_NAMESPACE);
        if (BOSS.contains(type) || type.builtInRegistryHolder().is(BOSSES) || !vanilla && hostile && mob.getMaxHealth() >= BOSS_LIFE) return MobClass.BOSS;
        if (NEUTRAL.contains(type) || mob instanceof NeutralMob) return MobClass.NEUTRAL;
        return hostile ? MobClass.HOSTILE : MobClass.PASSIVE;
    }

    public static Origin originOf(EntityType<?> type) {
        if (NETHER.contains(type)) return Origin.NETHER;
        if (END.contains(type)) return Origin.END;
        if (WATER.contains(type)) return Origin.WATER;
        return switch (type.getCategory()) {
            case WATER_CREATURE, WATER_AMBIENT, UNDERGROUND_WATER_CREATURE, AXOLOTLS -> Origin.WATER;
            default -> Origin.OVERWORLD;
        };
    }

    /** Without the pictures that some servers put into names with fonts of their own. */
    public static String nameOf(Mob mob) {
        String name = Names.clean(mob.getDisplayName().getString());
        return name.isEmpty() ? mob.getType().getDescription().getString() : name;
    }
}

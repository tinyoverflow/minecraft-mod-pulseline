package me.tinyoverflow.pulseline.bar;

/**
 * Everything the player can choose about a bar.
 *
 * @param gap distance to the mob in blocks
 * @param delay seconds between the death and the end of the bar
 * @param stay seconds without a hit after which the bar disappears
 * @param size 1 is normal
 * @param origin whether the bar shows where the mob comes from
 */
public record Look(Style style, boolean name, boolean value, Death death, Fire fire, Effect effect, double gap, double delay, double stay, Tempo tempo, double size, boolean origin) {
    public enum Death { BREAK, BURN, DUST }

    public enum Fire { CENTER, LEFT, RIGHT, UP, DOWN }

    public enum Effect { HOP, RISE, SLAM, OFF }

    public enum Tempo {
        SLOW(1), NORMAL(1.7), FAST(2.8);

        public final double speed;

        Tempo(double speed) { this.speed = speed; }
    }

    public Look withStyle(Style value) { return new Look(value, name, this.value, death, fire, effect, gap, delay, stay, tempo, size, origin); }
    public Look withName(boolean value) { return new Look(style, value, this.value, death, fire, effect, gap, delay, stay, tempo, size, origin); }
    public Look withValue(boolean value) { return new Look(style, name, value, death, fire, effect, gap, delay, stay, tempo, size, origin); }
    public Look withDeath(Death value) { return new Look(style, name, this.value, value, fire, effect, gap, delay, stay, tempo, size, origin); }
    public Look withFire(Fire value) { return new Look(style, name, this.value, death, value, effect, gap, delay, stay, tempo, size, origin); }
    public Look withEffect(Effect value) { return new Look(style, name, this.value, death, fire, value, gap, delay, stay, tempo, size, origin); }
    public Look withTempo(Tempo value) { return new Look(style, name, this.value, death, fire, effect, gap, delay, stay, value, size, origin); }
}

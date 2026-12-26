package me.tinyoverflow.pulseline;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class NamesTest {
    @Test void keepsNormalNames() { assertEquals("Großer Wächter", Names.clean("Großer Wächter")); }
    @Test void removesColors() { assertEquals("Zombie", Names.clean("§c§lZombie§r")); }
    @Test void removesPicturesOfServers() { assertEquals("Lv. 5 Zombie", Names.clean("\ue001 Lv. 5 Zombie\uf8ff")); }
    @Test void canBeEmpty() { assertEquals("", Names.clean("\ue001")); }
    @Test void shortensVeryLongNames() {
        String name = Names.clean("🐉".repeat(60));
        assertEquals(40, name.codePointCount(0, name.length()));
        assertEquals("…", name.substring(name.length() - 1));
    }
}

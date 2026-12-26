package me.tinyoverflow.pulseline.bar;

/** Where a mob comes from. The metal parts of its bar have that color. */
public enum Origin {
    OVERWORLD(0xffdba53f, 0xfff6d583, 0xff92681f),
    NETHER(0xffe8602c, 0xffffc05a, 0xff8a2415),
    END(0xffa66bd6, 0xffe2bdf8, 0xff55307a),
    WATER(0xff3fb8b0, 0xffb0f5ea, 0xff1c6a72);

    public final int color;
    public final int light;
    public final int dark;

    Origin(int color, int light, int dark) {
        this.color = color;
        this.light = light;
        this.dark = dark;
    }
}

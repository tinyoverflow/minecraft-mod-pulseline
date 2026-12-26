package me.tinyoverflow.pulseline.bar;

import me.tinyoverflow.pulseline.bar.style.BookStyle;
import me.tinyoverflow.pulseline.bar.style.BossStyle;
import me.tinyoverflow.pulseline.bar.style.CandleStyle;
import me.tinyoverflow.pulseline.bar.style.HeartsStyle;
import me.tinyoverflow.pulseline.bar.style.PlainStyle;
import me.tinyoverflow.pulseline.bar.style.PotionStyle;
import me.tinyoverflow.pulseline.bar.style.RibbonStyle;
import me.tinyoverflow.pulseline.bar.style.RpgStyle;
import me.tinyoverflow.pulseline.bar.style.ScrollStyle;

public enum Style {
    BOOK(new BookStyle()),
    RPG(new RpgStyle()),
    PLAIN(new PlainStyle()),
    SCROLL(new ScrollStyle()),
    HEARTS(new HeartsStyle()),
    POTION(new PotionStyle()),
    CANDLE(new CandleStyle()),
    RIBBON(new RibbonStyle()),
    BOSS(new BossStyle());

    public final Painter painter;

    Style(Painter painter) {
        this.painter = painter;
    }
}

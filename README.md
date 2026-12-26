<img src="gallery/icon.gif" alt="" width="128">

# Pulseline

**How much life does it have left?** Pulseline shows a health bar above every mob you attack, and the damage of every hit pops out as a number. The bar appears with your first hit and disappears when the fight is over.

You choose how it looks: nine styles from a slim bar to a scroll that rolls up, one style for all mobs or a different one for passive, neutral and hostile mobs and bosses. It runs entirely on your client, so the server needs nothing installed.

> [!NOTE]
> Pulseline is not released yet.

## Features

- **Nine styles:** book, role-playing, plain, scroll, hearts, potion, candle, bookmark and the big bar for bosses.
- **By class or uniform:** passive, neutral and hostile mobs and bosses each have their own bar, or all share one. Mobs from other mods are sorted into a class automatically.
- **Damage numbers** hop, rise or slam. Critical hits are bigger and golden.
- **An end with style:** the bar breaks, burns or turns to dust when the mob dies. You choose which way the fire spreads.
- **Color by origin:** orange metal for the Nether, violet for the End, turquoise for the water.
- **Size, distance and times** are up to you, and so is whether the name and the life as a number are shown.
- **Live preview:** next to every setting a real mob takes hits, so you see what you get.
- English and German.

Bars never show through walls, and hidden mobs stay hidden. Only your own hits start a bar. Minecraft's own boss bar stays as it is.

## Settings

Open them with the button in the mod list. This works with or without [Mod Menu](https://modrinth.com/mod/modmenu).

## Requirements

Minecraft 26.3, [Fabric Loader](https://fabricmc.net/use/) and [Fabric API](https://modrinth.com/mod/fabric-api).

## Building

```sh
tools/bookbinder.sh   # builds the library Bookbinder, once per version
./gradlew build
```

## License

Pulseline is licensed under the [GNU Lesser General Public License, version 3](COPYING.LESSER) only.

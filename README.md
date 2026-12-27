<img src="https://raw.githubusercontent.com/tinyoverflow/minecraft-mod-pulseline/main/gallery/title.png" alt="Pulseline" width="100%">

**How much life does it have left?** Pulseline shows a health bar above every mob you attack, and the damage of every hit pops out as a number.

> [!NOTE]
> Pulseline is not released yet.

![A fight with a zombie, a skeleton and a cow, each with its own health bar](https://raw.githubusercontent.com/tinyoverflow/minecraft-mod-pulseline/main/gallery/fight.jpg)

It runs entirely on your client. The server needs nothing installed, so it works in singleplayer, on vanilla servers and on large networks alike.

## How it works

1. Attack a mob. Its bar appears with your first hit.
2. Every hit shows its damage as a number. Critical hits are bigger and golden.
3. When the mob dies, its bar breaks, burns or turns to dust. If you leave it alone, the bar disappears after a few seconds.

## Nine styles

![Nine mobs, each with a bar in a different style](https://raw.githubusercontent.com/tinyoverflow/minecraft-mod-pulseline/main/gallery/styles.jpg)

From left to right: **book**, **role-playing** and **plain**, then **scroll**, **hearts** and **potion**, and at the bottom **candle**, **bookmark** and the **big bar** for bosses.

Use one style for all mobs, or a different one for each class: passive, neutral and hostile mobs, and bosses. Mobs from other mods are sorted into a class automatically.

## When a mob dies

![A bar that breaks in two, one that burns and one that turns to dust](https://raw.githubusercontent.com/tinyoverflow/minecraft-mod-pulseline/main/gallery/deaths.jpg)

The bar **breaks**, **burns** or **turns to dust**. For the fire you also choose which way it spreads, and for all of them how fast they are.

## Features

- **By class or uniform:** each class has its own bar, or all share one. You can also turn the bar off for a class.
- **Damage numbers:** they hop, rise or slam, or you turn them off.
- **Color by origin:** orange metal for the Nether, violet for the End, turquoise for the water.
- **Your size, distance and times:** also choose whether the bar shows the name, and the life as a number.
- **Live preview:** next to every setting a real mob takes hits, so you see what you get.
- **Languages:** English and German.

| General settings | One class of mobs |
| --- | --- |
| ![The general settings, with a zombie as a preview on a note next to the book](https://raw.githubusercontent.com/tinyoverflow/minecraft-mod-pulseline/main/gallery/settings-general.png) | ![The settings for hostile mobs, with the same preview](https://raw.githubusercontent.com/tinyoverflow/minecraft-mod-pulseline/main/gallery/settings-hostile.png) |

## Good to know

- Only your own hits start a bar.
- Bars never show through walls, and invisible mobs stay hidden.
- Minecraft's own boss bar stays as it is.

## Settings

Open them with the button in the mod list. This works with or without [Mod Menu](https://modrinth.com/mod/modmenu).

## Requirements

- Minecraft 26.3 with [Fabric Loader](https://fabricmc.net/use/)
- [Fabric API](https://modrinth.com/mod/fabric-api)

Pulseline is built with [Bookbinder](https://github.com/tinyoverflow/minecraft-mod-bookbinder), which is already included.

## Your data

Everything stays on your computer. Pulseline sends nothing to anyone. It only saves your settings, in the `config` folder of your game directory.

## License

Copyright © 2026 tinyoverflow. Pulseline is open source under the [GNU Lesser General Public License, version 3](https://github.com/tinyoverflow/minecraft-mod-pulseline/blob/main/COPYING.LESSER). You may use it, share it, change it and put it in modpacks. If you pass on a changed version, its source code must be available under the same license.

<!-- modrinth:end -->

## Building

You need JDK 25.

```sh
tools/bookbinder.sh             # once per version of Bookbinder
./gradlew build                 # jar in build/libs
./gradlew runClientGameTest     # tests in a real client, needs a display
```

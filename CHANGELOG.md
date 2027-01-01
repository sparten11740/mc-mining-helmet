# Changelog

## 1.5.0 (2027-01-01)

On Forge and NeoForge, mining helmets now also fit in the Curios head slot, so you can wear another helmet and still have your lamp. The light, its color and the H key work as usual. A mining helmet in that slot doesn't show on your head and gives no protection. If you wear one in the normal head slot too, only that one lights up. Curios is optional.

## 1.4.0 (2026-12-25)

All three mining helmets can now look like Minecraft's own, with a lamp on the front. To get that look, turn on "Vanilla-Style Mining Helmets" under Options → Resource Packs. The pack comes with the mod. It's off by default, so your helmets still look as they did in 1.3.0.

Resource packs that only change the helmets' textures still work. If your pack has its own helmet model, change `tintindex` from 0 to 2 for the lamp's glass and from 1 to 3 for the bulb. The glass takes the dye color, and the bulb stays white.

If you keep the old numbers, the glass loses its dye color on Minecraft 1.20.1 and 1.21.1. On Fabric for those two versions, it also stops glowing. The old numbers still work on newer versions.

## 1.3.0 (2026-12-25)

Other players' lamps now cast a visible cone of light in the air. You see your own cone only in third person. The cones show up to about 40 blocks away unless you use a shader pack. To hide them, turn off Light Beams in Luminel's settings.

The NeoForge file for 26.4 now also runs on Minecraft 26.4.1. Until now, only Fabric had a file for 26.4.1.

If you use Luminel, update it to 1.6.0 or later. Older versions no longer work with this release. Without Luminel, your lamp still gives off a simpler light with no visible cone. Servers don't need Luminel.

## 1.2.0 (2026-12-24)

Diamond and netherite helmets can now become mining helmets too. Craft either one with a lantern, or upgrade a diamond mining helmet to netherite in a smithing table. They protect, wear out, repair, and enchant like the originals.

The iron mining helmet still never wears out. In an anvil, it now takes enchanted books such as Protection or Respiration.

On Minecraft 26.4 and later, dispensers put the helmet on again instead of dropping it.

Update Mining Helmet on the client and the server together.

## 1.1.0 (2026-12-23)

New and existing mining helmets now give 2 armor points when worn, the same as an iron helmet. They still don't wear out.

When the lamp is on, it now looks lit in the helmet's inventory icon.

## 1.0.0 (2026-12-22)

Craft a mining helmet with an iron helmet and a lantern. The helmet keeps the iron helmet's enchantments. Press H to switch the lamp on or off. Craft the helmet with dyes to color its light, and wash them out in a cauldron.

With Luminel on your client, each lamp casts a beam where the wearer looks and a soft glow around their feet. You can see other players' lamps up to 64 blocks away. The Particles setting controls the dust in the beam. Where Luminel can't draw, you see only your own lamp's white light. On servers without the mod, the lamp does nothing and the creative inventory doesn't list the helmet.

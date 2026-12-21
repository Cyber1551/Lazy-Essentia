<p align="center"><img src="docs/images/logo.png" alt="Lazy Essentia" width="160"></p>

# Lazy Essentia

[![MCVersion](https://img.shields.io/badge/Available%20for-MC%201.7%20-informational)](https://www.curseforge.com/minecraft/mc-mods/lazy-essentia) [![License](https://img.shields.io/badge/License-LGPLv3-orange.svg?style=flat-square)](LICENSE)
---

Essentia logistics for Thaumcraft 4 without tubes or golems.

Jars stack into tall storage columns. An Emitter on your alembics sends essentia straight to those jars, and a
Receiver on a machine pulls what it needs back out.

**Requires:** Minecraft 1.7.10, Forge and Thaumcraft 4.2.3.5. Nothing else.

## What it adds

### Stackable Jars

<img src="docs/images/jars.png" alt="Stackable jars">

- Warded and void versions that look just like Thaumcraft's jars.
- Stack up to 8 on top of each other (configurable) and they act as one tall jar.
- The bottom jar's label sets the aspect for the whole stack; unlabelled jars above simply follow it.
- A void jar on top caps the stack and destroys overflow once every jar below is full.
- Phials, tubes, golems and goggles all treat the stack as one jar. Sneak with goggles on to see total and capacity.

### Essentia Emitter

<img src="docs/images/emitter.png" alt="Essentia Emitter">

- Sits on top of an alembic stack, or against any machine's essentia output.
- Sends essentia wirelessly to jars in range, labelled jars first, the same order Thaumcraft's golems use.
- Its connector only shows once it is attached to something it can drain.
- A redstone signal pauses it.
- Four tiers with a range of 8, 12, 16 and 20 blocks.

### Essentia Receiver

<img src="docs/images/receiver.png" alt="Essentia Receiver">

- Sits on a Thaumatorium, or against any machine that takes essentia.
- Pulls exactly what the machine asks for from jars in range.
- Its connector only shows once it is attached to something it can feed.
- A redstone signal pauses it.
- Same four tiers and ranges as the Emitter.

## Getting them

All research is in the Alchemy tab of the Thaumonomicon.

- **Stackable Jars** are made on the arcane worktable.
- **Essentia Emitters** are made by infusion, each tier from the one before it. Tier I needs an Essentia Mirror and a
  Mnemonic Matrix; tier IV needs late-game items such as a Nether Star and a Primordial Pearl.
- **Essentia Receivers** have no recipe. Right-click a placed Emitter with a wand, without sneaking, to turn it into a
  Receiver of the same tier. It costs 10 Ordo and 10 Perditio vis. Do it again to turn it back.

<img src="docs/images/wand.png" alt="An Emitter before and after a wand strike turns it into a Receiver">

The Stackable Warded Jar and the Essentia Emitter I, as a recipe viewer shows them:

<img src="docs/images/jar-recipe.png" alt="Arcane crafting recipe for the Stackable Warded Jar" width="400"> <img src="docs/images/emitter-recipe.png" alt="Infusion recipe for the Essentia Emitter I" width="400">

The Thaumonomicon has the rest.

## Compatibility

Works with plain Thaumcraft 4 on Minecraft 1.7.10. Built for and tested in GT New Horizons 2.9, where it also works
with machines from Thaumic Horizons, Thaumic Tinkerer, Gadomancy, Forbidden Magic and other addons that use standard
essentia connections. Recipes use only Thaumcraft and vanilla items, so modpacks can retune them with the usual tools.

## Good to know

- Machines that can accept any aspect infinitely, such as the Centrifuge, the Essentia Crystallizer and the Essentia Dynamo, are not fed by a Receiver.
- Emitters and Receivers never attach to tubes, jars, essentia reservoirs, essentia mirrors or each other. They only move essentia to and from those through the air.
- Clicking an alembic with a stackable jar in hand does not fill the jar. Use a phial, a tube or an Emitter.
- A Receiver can take up to 5 seconds to notice a jar that was just placed or filled.
- Machines that draw for as long as they are set up, like the Terraformer and the Aura Pylon, keep drawing from a
  Receiver. Use redstone to stop them.
- To place an Emitter or Receiver against a machine with a GUI, sneak while placing.
- Emitters and Receivers can be placed anywhere and never drop on their own.
- Sneak while looking at one with Goggles of Revealing on to see an outline of its range.

## Configuration

Settings live in `config/lazyessentia.cfg`.

| Key | Default | Meaning |
| --- | --- | --- |
| `tierRanges` | 8, 12, 16, 20 | Range in blocks for tiers I to IV, for both blocks. Exactly 4 entries, each 1 to 32. |
| `emitterInterval` | 5 | Ticks between emitter passes. |
| `emitterTransferAmount` | 1 | Essentia moved from each alembic, or of each aspect of another machine, per pass. |
| `emitterReserve` | 1 | Essentia left in each alembic while more of that aspect is coming. |
| `emitterReserveReleaseTicks` | 100 | Ticks after the furnace last held an aspect before that reserve is sent too. |
| `emitterFillUnlabelled` | true | Whether the emitter also fills unlabelled containers. |
| `emitterDenyList` | (empty) | Tile entity class names the emitter never attaches to. Subclasses match too. |
| `receiverInterval` | 5 | Ticks between receiver pulls. |
| `receiverDenyList` | (empty) | Tile entity class names the receiver never feeds. Subclasses match too. |
| `maxStackHeight` | 8 | Most jars in one stack, 0 to 256. 0 means no limit. |

## License

LGPL-3.0. See [LICENSE](LICENSE).

Full behaviour details, recipe tables and the list of tested machines are in [docs/DETAILS.md](docs/DETAILS.md).

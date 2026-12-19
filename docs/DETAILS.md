# Lazy Essentia: details

The full behaviour, recipes and limits. For an overview see the [README](../README.md).

Distilling stays completely stock; the mod only moves essentia. All blocks are also in the Lazy Essentia creative tab.

## Stackable Warded Jar / Stackable Void Jar

Stack jars placed on top of each other behave as one tall jar (a "run").

- The bottom jar of a run decides it. A jar above joins when the run doesn't already end in a void jar, the jar has no
  label or the run's label, it is empty or holds the run's aspect, and the run has fewer than `maxStackHeight` jars
  (8 by default). Otherwise it starts a new run.
  - Unlabelled jars can sit on a labelled jar and take its label's rules.
  - A labelled jar on an unlabelled one, or a different label, starts a new run.
  - Jars holding different aspects don't merge until one is empty.
  - A jar over the height cap starts a new run on top, following the same rules from there. Placing is never blocked.
- Phials, tubes (top jar only), golems, the infusion altar, the emitter and the receiver all see the whole run.
- A void stack jar caps the run beneath it. It fills last; once the whole run is full, more of the run's aspect is
  voided. A jar placed above a void jar starts a new run.
- Breaking a jar drops it with its own contents and label. The rest of the run re-settles within half a second.
- They look exactly like stock jars in the world; the item name and tooltip tell them apart. Looking at one jar of a
  run outlines every jar of that run.
- With goggles on, looking at any jar of a run shows the whole run's total; sneak to also see "total / capacity"
  (a `+` marks a run capped by a void jar).
- Essentia golems fill every jar of a tall run from the ground, upper jars included; a marker on one jar of the run is
  enough.

## Essentia Emitter (tiers I-IV)

Sends essentia from a machine through the air to containers in range, with the infusion trail effect. Place it
against the machine: the connector points at the block that was clicked.

- **On top of an alembic stack** (connector down onto an alembic): works the whole column below, up to 5 alembics. It
  holds no essentia itself. While the furnace is still producing an aspect, each alembic keeps 1 of it so the furnace
  keeps feeding every alembic. The last point is sent once the furnace has been without that aspect for a short while.
- **Against any other essentia output** (any side a tube could pull from): each pass it takes what the machine holds,
  one at a time, up to `emitterTransferAmount` per aspect, and sends it to the best container with room. No reserve.
  If a container ever accepts less than it said it would, the rest waits inside the emitter (saved with the world)
  and is delivered before anything more is taken. Nothing is lost.
- Never attaches to tubes, jars (stock, stack and other mods' jars), the Essentia Reservoir, essentia mirrors, another
  emitter or receiver, or anything in `emitterDenyList`. Placement there is refused.
- Targets: any Thaumcraft-style jar (including stack jars and other mods' jars) and the Essentia Reservoir.
- Order, as Thaumcraft's alchemy golems use: labelled jars holding the aspect, empty labelled jars, full labelled void
  jars, then unlabelled containers. Nearest first within each step; void jars last.
- It pops off as an item when the block it points at no longer outputs essentia on that side (for example when the
  alembic below is removed).
- A redstone-powered emitter sends nothing until the signal is removed.

Tested in game with the GTNH 2.9.3 versions of the addons: alembics, the Advanced Alchemical Furnace nozzle, the
Centrifuge (on top), the Flux Scrubber, the Crucible of Souls, the Large Essentia Smeltery output hatch and the
Apimancer's Drainer.

## Essentia Receiver (tiers I-IV)

Supplies a machine with the essentia it needs from any essentia source in range, the same way the infusion matrix
draws. Place it against the machine, or against any block and attach the machine to it afterwards (the Arcane Lamps
hang on their essentia source).

- **On top of a Thaumatorium** (in its top mnemonic-matrix slot, connector down): pulls the aspect the current recipe
  still needs straight into the Thaumatorium. It stops when the Receiver is redstone-powered or the Thaumatorium has
  no input item, and never pulls more than the recipe needs.
- **Against any other machine**: only machines that name the aspect they want are fed. The receiver keeps one
  essentia of that aspect ready, and the machine pulls it on its own schedule, as it would from a tube. When the
  machine names a different aspect (a new recipe), the held essentia goes back to storage in range (by the emitter's
  order); if nothing has room, it waits. A redstone-powered receiver stops restocking; the machine can still take
  what is already held.
- Machines that accept any aspect (the Essentia Crystallizer, the Centrifuge's input, the Essentia Dynamo) name none,
  so they are never fed, and the receiver never attaches to them.
- The connector appears only when the receiver is attached to a machine it can feed, so you can tell on placement.
  Against anything else (a wall, a Centrifuge) it is a bare cube. It attaches only to machines that accept essentia on
  that side, so never to an alembic or another machine that only produces essentia.
- Only the connector side connects: tubes on the other sides neither connect to it nor drain it. Never feeds tubes,
  jars, the Essentia Reservoir, essentia mirrors, another emitter or receiver, or anything in `receiverDenyList`.
- The connector turns to an adjacent machine when it isn't pointing at one. It pops off only when the block it points
  at is gone and no machine touches it. Breaking it returns the held essentia to storage in range if anything has
  room; otherwise that one essentia is lost, as with a broken tube.

Tested in game with the GTNH 2.9.3 versions of the addons: the Thaumatorium, the Arcane Lamps of Growth and Fertility,
the Arcane Bore (its base), the Infernal Furnace nozzle, the Soulforge, Blood Infuser, Repairer, Wrath Cage, Soul
Brazier, Aura Pylon and Terraformer. Should also work, not yet tested in game: the Flesh Vat in the mode where it names
an aspect.

Gadomancy's Block Protector is not a receiver target: it is a jar underneath, so the receiver would draw its essentia
straight back out. An Essentia Emitter in range fills it with Ordo like an Ordo-labelled jar.

Tiers differ in range only.

## Recipes and research

Only Thaumcraft and vanilla Minecraft items are used. All entries are in the Alchemy tab of the Thaumonomicon.

| Research | Position | Parents (hidden) | Unlocks |
| --- | --- | --- | --- |
| `LE_STACKJAR` Stackable Jars | 6, -4 | Warded Jars (Thaumium, Essentia Tubes) | Both stackable jars |
| `LE_RELAY1` Essentia Emitter and Receiver | 12, -2 | Thaumatorium (Essentia Mirror) | Tier I |
| `LE_RELAY2` Attuned Emitter and Receiver | 12, -4 | `LE_RELAY1` | Tier II |
| `LE_RELAY3` Greater Emitter and Receiver | 12, -6 | `LE_RELAY2` (Void Metal) | Tier III |
| `LE_RELAY4` Eldritch Emitter and Receiver | 12, -8 | `LE_RELAY3` (Oculus); 2 warp | Tier IV |

Stackable jars (arcane worktable, shaped: tube above and below the jar, Thaumium ingot left and right):

| Result | Ingredients | Vis |
| --- | --- | --- |
| Stackable Warded Jar | Warded Jar, 2 Essentia Tubes, 2 Thaumium Ingots | Aqua 10, Ordo 10 |
| Stackable Void Jar | Void Jar, 2 Essentia Tubes, 2 Thaumium Ingots | Aqua 10, Ordo 10, Perditio 10 |

Essentia Emitter (infusion). Tier I adds an Arcane Bellows on a pedestal; every tier adds Motus.

| Tier | Centre | Pedestals | Essentia | Instability |
| --- | --- | --- | --- | --- |
| I | Mnemonic Matrix | Essentia Mirror, 2 Filtered Essentia Tubes, 2 Thaumium Ingots, Arcane Bellows | Aqua 16, Permutatio 16, Iter 16, Machina 8, Motus 8 | 3 |
| II | Tier I Emitter | Essentia Mirror, 2 Ender Pearls, 2 Quicksilver, 2 Salis Mundus | Aqua 32, Permutatio 32, Iter 32, Machina 16, Praecantatio 16, Motus 16 | 5 |
| III | Tier II Emitter | 2 Essentia Mirrors, 2 Void Seeds, 2 Eyes of Ender, 2 Salis Mundus, Primal Charm | Aqua 48, Permutatio 48, Iter 48, Praecantatio 32, Sensus 32, Motus 24 | 7 |
| IV | Tier III Emitter | Nether Star, Eldritch Eye, Primordial Pearl, 2 Primal Charms, 2 Essentia Mirrors, 4 Void Metal Ingots | Aqua 64, Permutatio 64, Iter 64, Praecantatio 64, Sensus 64, Alienis 64, Motus 32 | 10 |

The Essentia Receiver has no recipe; it is only made by conversion. Right-click a placed Emitter with a wand (not
sneaking) to turn it into a Receiver of the same tier, facing the same way; do it again to turn it back. Each strike
costs 10 Ordo and 10 Perditio vis from the wand (Thaumcraft's crafting discounts apply) and does nothing if the wand
is short. Essentia the old block held is handled as if it were broken. An Emitter that ends up on something it cannot
draw from drops as an item, as it would on its own.

Packs can re-price any of these with the usual recipe tools (for example by removing and re-adding them in a script).

## Known limits

- **Receiver search pauses:** after a search finds nothing, Thaumcraft waits 5 seconds before searching again from the
  same spot. A receiver can therefore take up to 5 seconds to notice a jar that was just filled or placed.
- **Receiver reach upward:** Thaumcraft's search reaches one block less upward than downward and sideways.
- **Alembics and stack jars:** clicking an alembic with a stack jar in hand doesn't fill the jar, because Thaumcraft
  only accepts its own jar there. Use a phial, a tube or the emitter.
- Each emitter only sees containers in loaded chunks and refreshes its list about once a second.
- **Terraformer and Aura Pylon:** they keep drawing for as long as they are set up, exactly as on a tube. Use redstone
  on the receiver or `receiverDenyList` to stop them.
- **Machines with a GUI or right-click action:** sneak-click to place an emitter or receiver against them.
- **Receiver next to a full machine:** a machine that is full but still names an aspect (the Lamp of Fertility, the
  Soul Brazier) leaves 1 essentia in the receiver. It goes back to a jar when the receiver is broken.
- **Receiver on a machine that stops naming an aspect:** the held essentia stays in the receiver until the machine
  names an aspect again (then it is used or returned), or until the receiver is broken.

## Code style

Format with `./gradlew spotlessApply` (the build runs `spotlessCheck`). The formatter profile is
`gtnhShared/spotless.eclipseformat.xml`, read locally because `gtnh.settings.blowdryerTag` is `LOCAL`; IntelliJ's
project code style in `.idea/codeStyles` matches it.

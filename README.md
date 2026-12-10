# EFF - Energy Force Field

A Paper plugin that turns any doorway, wall gap, or open area into a Star
Trek style energy shield, controlled through an in-game GUI. Raise it and
it becomes a solid, invisible barrier that crackles with `sculk_charge_pop`
particles and hums; lower it and the space opens back up exactly as it was
before.

Now available on Modrinth: 

https://modrinth.com/plugin/energy-force-field

## Requirements

- Paper (or a Paper fork) for Minecraft / Paper API **26.2** or newer (what
  used to be called "1.26.2") - tested on 26.3
- Optional: [RedstoneGenerator](#redstone-generator-power-optional) - fields
  then need generator power, and can be wired to its switches
- Optional: the UD Refined resource pack for the [menu skin](#menu-skin-resource-pack)
- JDK 25 to build
- Maven 3.9+

## Building

```
mvn clean package
```

The compiled plugin jar will be at `target/EFF-1.5.0.jar`. Drop it into
your server's `plugins/` folder and (re)start the server.

## Quick start (GUI)

1. `/eff_tools` (aliases: `/eff`, `/efftools`) - opens the **Energy Force
   Field Tools** menu:

   | Item | Tag | Does |
   |---|---|---|
   | Lightning Rod | Create / Delete | Select corners, create, and delete rectangular fields |
   | End Crystal | Remote On / Off | Toggle whichever field you're looking at, within a 10 block radius |
   | Beacon | Force Field Generator | Place it to create a spherical *bubble* field centered on itself - see [Beacon Bubble Fields](#beacon-bubble-fields) below |
   | Book | - | Right-click while held to open the "My Energy Force Fields" list GUI |
   | Enchanted Book | Admin only | Right-click while held to open **every** field on the server - only appears here if you have `forcefield.admin` |

   Click (or shift-click) an item to take it, same as pulling something out
   of a chest - the slot refills a moment later so you can grab everything
   in one visit instead of reopening the menu each time.

2. With the **Create/Delete rod** in hand: right-click marks corner 1 by
   placing a real rod (the same block the tool itself is made of, Lightning
   Rod by default) in the empty space you're aiming at - it stays there,
   visible, so you can see exactly where the corner will be. Right-click
   again to mark corner 2 the same way. With both rods down, right-click
   *either rod* to build the field (auto-named after you, e.g.
   `Energy F.F. - Ton-1`, `Energy F.F. - Ton-2`, ... - see
   [Field names](#field-names)) - both rods disappear and you're handed 2 **Force Field
   Lecterns** linked to it, see
   [Lecterns](#lecterns-the-physical-onoff-switch) below.
   <br><br>
   Marked a corner in the wrong spot? Left-click that rod directly (instead
   of an empty spot) to remove it - the other corner (if already marked) is
   left completely alone, so you only ever have to redo the one that's
   wrong. No need to swap tools; punching a rod while holding something
   else still works too as a fallback, but isn't necessary anymore.
   <br><br>
   Left-clicking anywhere that *isn't* one of your placed rods deletes the
   nearest field of yours instead - it asks for a second left-click within
   5 seconds to confirm.

3. With the **Remote On/Off** (End Crystal) in hand: right-click to toggle
   whichever field you're actually looking at, within a 10 block radius by
   default (`crystal-remote-range`). This is a genuine
   line-of-sight check (a ray cast from your eyes), not just "nearest field"
   - so if two fields are both in range but only one is in front of you,
   right-clicking always hits the one you're aiming at. Only works on
   fields you own (or any field, if you're an admin) - unlike lecterns, the
   remote ignores a field's public/private setting.

4. The **book** is a pickable item, same as the rod - take it from the
   tools menu, then right-click while holding it (anytime, not just from
   the menu) to open the **My Energy Force Fields** list: one icon (a
   Netherite Nautilus Armor by default) per field you own, with paper
   Previous/Next buttons if you have more than 45. Click a field to open
   its management menu:

   | Item | Tag | Does |
   |---|---|---|
   | Amethyst Cluster | Redstone Generator | First slot, only with [RedstoneGenerator](#redstone-generator-power-optional): the generator powering or wired to this field - status, energy, load, time left, location, switch state |
   | Name Tag | Rename | Prompts you to type a new name for that field in chat |
   | Compass | Location | Shows the field's world/coordinates and points your compass at it |
   | Oak Door | Access: Public/Private | Toggles whether anyone can flip this field with its lecterns, or just you/admins |
   | Lever | Remote On / Off | Toggles that field, right from the menu |
   | Lectern | Get Replacement Lecterns | Gives you 2 more lecterns linked to this field |
   | Barrier | Delete | Deletes that field immediately |
   | Paper | Back to list | Returns to the field list |

   Clicking **Rename** closes the menu and asks you to type the new name
   in chat (or `cancel`) within 30 seconds by default. Names must be 1-32
   characters - letters, numbers, spaces, dots, `-` and `_` (no leading,
   trailing or double spaces) - and not already used by another field.

   Everything here is generated fresh each time you open it, so it's
   always current.

5. Players with `forcefield.admin` also get the **Enchanted Book** ("All
   Energy Force Fields"), also pickable and right-click-to-open. It lists
   *every* field on the server, not just your own, with each icon's lore
   showing its owner. Opening a field from here gives the same buttons as
   above, plus one more:

   | Item | Tag | Does |
   |---|---|---|
   | Player Head | Change Owner | Prompts you to type an online player's exact username in chat to transfer that field to them |

   Both the Rename and Change Owner prompts work the same way: click,
   type your answer in chat (or `cancel`), and it applies within 30
   seconds by default. Change Owner accepts a currently online player's
   exact username, **or** the reserved name `Ancients` - a placeholder
   owner for fields that shouldn't belong to any real player (ancient
   ruins, server lore builds, that kind of thing). Handing a field to
   `Ancients` requires being an actual server operator, not just holding
   `forcefield.admin` - a permissions plugin can grant that node to
   non-op admins too, and this is meant to sit a step above that. From
   then on the field can only be managed by `forcefield.admin` (no real
   player owns it, so ownership checks never pass), and it can be handed
   back to a real player the normal way at any time.

## Lecterns (the physical on/off switch)

Instead of a portable remote, each field is toggled with **Force Field
Lecterns** - real Lectern blocks you place yourself, e.g. one on each side
of a doorway.

- **Right-click** a placed one to raise/lower the field it's linked to
  (subject to public/private access, below).
- **Double-left-click** one (two left-clicks in quick succession, within
  `lectern-double-click-window-ms` - 400ms by default) to open an **edit
  menu** for its field, with the same buttons as the book's field detail
  menu (Rename, Location, Public/Private, Remote On/Off, Get Replacement
  Lecterns, Delete field), plus a **Remove This Lectern** button that
  breaks just the one you clicked, leaving the field itself untouched.
  Opening this menu always requires being the field's owner or an admin,
  even if the field is public - toggling and managing are different things.
- A single left-click by itself does nothing (it's just waiting to see if a
  second one follows). Creative mode is an exception: a single left-click
  always instantly breaks any block in creative, lecterns included, so the
  double-click gesture only really applies in survival.

Setup and maintenance:

- Creating a field (via the rod) automatically gives you `lecterns-per-field`
  lecterns (2 by default) linked to it. Place them wherever makes sense -
  they don't need to touch the field itself.
- Every field starts **private**: only its owner (or an admin) can toggle it,
  from a lectern or anywhere else. Flip the **Oak Door** ("Access") button
  to make it **public**, and anyone can toggle it from its lecterns too -
  handy for a shared airlock or a door the whole crew can use.
- Lecterns aren't specially protected - they can be broken like any other
  block (by you, another player, an explosion, ...). If one is destroyed, or
  you just want to move it, use **Get Replacement Lecterns** (in the field
  detail GUI, or a surviving lectern's own edit menu) for two fresh ones.
- Lecterns are linked to their field by a stable internal id, not its name -
  renaming a field never breaks an already-placed lectern. (Lecterns placed
  by a version of EFF from before this existed only knew the field by name;
  the very next time one of those is clicked, EFF quietly upgrades it to the
  id-based link automatically - unless the field has *already* been renamed
  since that lectern was placed, in which case the old name is gone for good
  and that lectern can't be recovered. Get a replacement for it instead.)
- A lectern only ever does one thing: control the single field it's linked
  to. Placing an ordinary, un-tagged lectern anywhere else on your server
  still works exactly like vanilla.

While raised, a field is filled with invisible `BARRIER` blocks: nothing
can walk, fly, or shoot through it, it can't be broken or blown up, and it
periodically crackles and hums. Lowering it restores every block to
exactly what was captured when the field was created - so it's safe to
draw one over an existing door, window, or decorated arch.

## Beacon Bubble Fields

The **Force Field Generator** (a tagged Beacon block, `forcefield.tool.beacon`)
makes a spherical shield instead of a rectangular one: place it anywhere and
it generates a round "bubble" centered on itself. Unlike a rod field, a
bubble is a **hollow shell**, not a solid-filled ball - a solid sphere at the
larger presets would be tens of millions of blocks and would stall the
server, so only the outer surface (about a block thick) is ever touched.

Unlike a rod field's invisible `BARRIER` blocks, a bubble's shell is made of
a real, visible block - translucent blue stained glass by default
(`beacon-field-shell-material`) - so the dome itself is clearly visible from
a distance, on top of its ambient shimmer. While raised, it also shoots a
vertical particle beam straight up from the beacon to the top of its own
bubble, then stops there (`beacon-beam-*` in config.yml) as a "powered on"
indicator - a real vanilla beacon beam needs an actual pyramid underneath it
and a clear shot to the sky, checked deep in Minecraft's own code rather than
anything a plugin can switch on, so this is a particle stand-in that works
anywhere - indoors, underground, in the Nether - with no world changes
required. Turn it off with `beacon-beam-enabled: false` if you'd rather not
have it.

Raising happens in two stages: the beam extends from nothing up to its full
length first (`beacon-beam-charge-blocks-per-tick`, quick by default - a
"charging up" flourish), and only once it's fully extended does the shell
itself actually start forming.

### Beacon limit and merging bubbles

Each player can have at most `beacon-field-max-per-player` beacons placed at
once (2 by default). If you place a second beacon **inside one of your own
existing bubbles, or close enough that its bubble would overlap one**, it
doesn't create a separate field - it merges into that same field as a second
component. A beacon that joins an underwater bubble counts as underwater too
(capped radius, dry inside), even when it's placed in the drained part. Merging never disturbs the existing
bubble's own state, and the new beacon always starts off, exactly like a
brand new field does - there's no forced lowering, no reforming, nothing
happens to what's already up. Merging only ever happens within your own
fields; placing a beacon inside someone else's bubble has no special effect.
A merged pair still counts as 2 beacons against your limit.

**Ops:** `/eff bypass` turns the limit off for yourself (run it again to turn
it back on). It also lifts the underwater size cap
(`beacon-field-underwater-max-radius`) for the generators you place or resize
- Medium and Large work underwater too, but a big underwater bubble drains
(and saves) a lot of water, so expect a longer raise and a bigger fields.yml. It's saved on you, so it stays on through relogs and restarts,
and only works while you're an op. Generators placed while bypassing stay
when you turn it off - you just can't place more until you're under the limit.

**Each beacon in a merged field has its own independent lever, radius, and
Delete button** - turning one on or off, resizing it, or deleting it never
touches the other. Whenever both happen to be raised at the same time, the
shell wherever their two spheres overlap is automatically removed, so the
two bubbles open into one connected space instead of sitting sealed against
each other; turning one back off simply reseals that opening, and the
remaining bubble becomes a complete sphere again on its own. So the usual
flow for a merged pair is: place the second beacon, right-click it to pick
its size, then hit its own On/Off lever whenever you're ready - the first
bubble is never interrupted in the meantime.

Right-click a placed beacon to open its own small control menu:

| Item | Does |
|---|---|
| Lever | Raise/lower *this beacon's own* bubble - a merged neighbor keeps its own state |
| Amethyst Bud (small) | Set *this beacon's own* radius to `beacon-field-radius-small` (50 blocks by default) |
| Amethyst Bud (medium) | Set *this beacon's own* radius to `beacon-field-radius-medium` (150 blocks by default) |
| Amethyst Cluster (large) | Set *this beacon's own* radius to `beacon-field-radius-large` (250 blocks by default) |
| Barrier | Delete *this beacon's own* bubble (and break this beacon) - deletes the whole field only if it's the last beacon left |

`/forcefield toggle <name>`, redstone links, and the regular field list/
detail GUI still work as a single master switch that raises or lowers every
beacon in a field together, for anything that doesn't know about individual
beacons.

A few things behave differently from a rod field because of the shape and
scale involved:

- The shell is filled/restored gradually, a batch of blocks per tick
  instead of all at once, so raising or lowering a large bubble doesn't
  freeze the server for a moment. Raising fills top-down, one horizontal
  band at a time (`sphere-raise-blocks-per-tick`, 1000 by default - a couple
  of seconds at radius 50, roughly half a minute at radius 250) and is
  deliberately much slower than lowering (`sphere-lower-blocks-per-tick`,
  8000 by default): the shell is genuinely open wherever it hasn't formed
  yet, so this is a real window for anyone - friend or foe - to get in or
  out before it seals, not just an animation. Already-placed shell blocks
  are fully protected (unbreakable) from the instant they go down, even
  while the rest is still filling in.
- **Changing the radius applies live** if the beacon's currently raised -
  the shell transitions straight from the old size to the new one (the same
  restore/fill machinery a merged neighbor's wall reseal uses) without ever
  fully coming down, so there's no need to click the lever again afterward.
  The size buttons stay open after picking one too, so you can immediately
  hit On/Off in the same menu instead of having to re-right-click the
  beacon.
- **A beacon placed underwater** (water on the beacon block itself or any of
  its 6 neighbors, checked once at placement) drains its own interior when
  raised - the water empties out along with the shell forming - and lets it
  flow back in as it lowers. Kelp and seagrass drain (and grow back) right
  along with the water, not just left standing in the newly-dry bubble - they
  don't use a separate waterlogged flag like most aquatic plants, so the
  plant block itself is treated as drainable too, and its exact state
  (including kelp's growth stage) is restored on refill. Because the drain
  touches the field's entire interior volume rather than just its shell, an
  underwater beacon's radius is capped (`beacon-field-underwater-max-radius`,
  25 blocks by default) - the size buttons clamp down to it even if a larger
  preset is clicked, and this is permanent for that beacon since underwater
  status is fixed at placement. Drain/refill speed has its own settings
  (`beacon-underwater-drain-blocks-per-tick` /
  `beacon-underwater-refill-blocks-per-tick`), separate from the shell's own
  raise/lower speed.
- The beacon *is* the field's generator. A real explosion (TNT, creeper,
  etc.) still can't touch it - that's always blocked, same as before. The
  owner (or an admin) can punch it down directly, same as the GUI's own
  **Delete** button, and gets the item back. Anyone else punching it is only
  let through if that beacon's own bubble is currently raised, and it's a
  trap when they are: the beacon (and the field with it) still comes down,
  but instead of walking off with a very expensive block, they get an
  explosion animation and are instantly killed on the spot - only them,
  nothing around them is actually harmed, and the beacon drops nothing.
  Punching an already-*lowered* field that isn't theirs stays fully
  protected, exactly like before this existed - there's no trap to spring on
  an inactive field. There's still no separate "replacement beacon" item
  like lecterns have, since there's nothing to replace.
- The ambient shimmer scales with the bubble's actual surface area
  (`beacon-ambient-blocks-per-particle`, capped by
  `beacon-ambient-particle-cap`) instead of the flat `ambient-particle-count`
  used by rod fields - a fixed particle count would look sparse-to-invisible
  spread across a sphere that can be tens of thousands of blocks around.
- A beacon field also shows up in the regular field list/detail GUI (book or
  admin book) alongside your rod fields, and can be renamed, made public,
  toggled, or given lecterns from there too, exactly like any other field -
  its own control menu just adds the size presets that only make sense for a
  sphere. The list groups the two types together (every rod field, then
  every beacon field, alphabetical within each) and gives beacon fields their
  own icon (`beacon-fields-list-icon-material`) and a Radius line instead of
  a Volume line, since a bubble's actual footprint is its hollow shell, not
  its much larger bounding box.
- Large radii are still a genuinely large number of blocks even hollow (the
  250-block preset's shell is roughly 785,000 blocks), so placing one deep in
  unexplored terrain can trigger a burst of chunk generation. Lower the
  presets in `config.yml` if that's a concern on your server.

## Ownership

Every field created via the rod (GUI or `/forcefield create`) is owned by
the player who made it. The rod, the remote crystal, and the field
list/detail GUI only let you delete/toggle your own fields unless you have
`forcefield.admin`, which can manage everyone's. Lecterns are the one
exception - they follow the same rule unless a field is marked Public (see
[Lecterns](#lecterns-the-physical-onoff-switch)). The regular book's list
only ever shows your own fields; admins can see and manage every field (and
reassign its owner) from the admin book instead.

A field can also be owned by nobody real at all - server operators can
reassign a field to the reserved placeholder owner `Ancients` from the
admin book's Change Owner prompt. No player ever matches that ownership,
so from that point on only `forcefield.admin` can manage it; it's meant
for fields that are part of the world rather than any particular player's
base.

## Chat commands (for admins / precise control)

All commands are under `/forcefield` (aliases: `/ff`, `/shield`) - handy
for naming a field explicitly, or managing fields you don't own.

| Command | Effect |
|---|---|
| `wand` | Get the Create/Delete rod |
| `create <name> [confirm]` | Create a zone from your current rod selection, with an explicit name |
| `remove <name>` | Delete a zone (lowers it first if raised) |
| `toggle <name> [on\|off]` | Raise/lower a zone, or flip its current state |
| `list` | List all zones and their state |
| `info <name>` | Show a zone's world, corners, volume, state, owner, and redstone link |
| `link <name>` | Next block you left-click with the rod becomes this zone's redstone trigger |
| `unlink <name>` | Remove a zone's redstone trigger |
| `reload` | Reload config.yml and fields.yml from disk |
| `checkupdate` | Check GitHub for a newer published release right now |

Names can contain spaces (`/ff toggle Energy F.F. - Ton-1 on`) - Tab
completes them one word at a time.

Selections over `max-volume-without-confirm` blocks (5000 by default)
require `/forcefield create <name> confirm`; the rod's quick-create is
always capped at this size with no override, as a safety net.

## Update checks

On startup (and any time an admin runs `/forcefield checkupdate`), EFF asks
GitHub for the latest published release of this plugin and compares it
against its own `version:` (in plugin.yml). If GitHub has something newer, it
logs a console warning (or replies directly, for `checkupdate`) naming the
version and linking to it - nothing is ever downloaded or installed
automatically. Configure via:

```yaml
update-check-enabled: true
update-check-repo: "Kuwago87/Energy-Force-Field"
```

Set `update-check-enabled: false` to skip the startup check entirely (the
`checkupdate` command still works either way). The comparison only looks at
numeric version segments (a leading `v`/`V` and any trailing suffix like
`-Beta` are ignored), so this stays meaningful only if `version:` in
plugin.yml is kept in sync with whatever tag gets published on GitHub for
each release. It only ever warns when GitHub's latest release is genuinely
*higher* than the running version - equal or lower (e.g. a dev build ahead
of the last published tag) stays silent.

If you're upgrading an existing server whose config.yml predates this
feature, EFF adds `update-check-enabled`/`update-check-repo` to your
existing file automatically the first time it starts up (defaulting to
enabled) - it only appends those two missing lines, it doesn't touch or
reformat anything else already in your config.

## Redstone control

`/forcefield link <name>` puts you into link mode; left-click a lever,
button, or any other redstone-emitting block with the rod, and the zone
will automatically raise when it's powered and lower when it isn't -
handy for a sci-fi control panel next to the door.

## Field names

New fields are named automatically from the owner's name:

| Created with | Name (player `Tony`) |
|---|---|
| Rod (box field) | `Energy F.F. - Ton-1`, `Energy F.F. - Ton-2`, ... |
| Force Field Generator (beacon) | `Energy F.F. Generator - Ton-1`, ... |

`%player%` is the first 3 letters of the owner's name and `%number%` the
lowest number not in use, so a deleted field's number is reused. Change the
patterns in config.yml:

```yaml
naming:
  field: "Energy F.F. - %player%-%number%"
  generator: "Energy F.F. Generator - %player%-%number%"
```

Existing fields keep their names. Names with dots are stored safely in
fields.yml (it uses its own internal path separator).

## Redstone Generator power (optional)

When the **RedstoneGenerator** plugin is installed
(soft dependency - EFF runs fine without it), fields need power:

- A field can only be raised while a **running generator** (switched on, with
  fuel) has a zone that covers it - otherwise you get a "no power" message.
- If its generator is switched off or runs out of fuel, a raised field
  **lowers by itself** and the owner is told.
- **Energy load**: every raised field draws energy per second from the
  generator that powers it (the one wired to it first, otherwise the covering
  generator with the most energy). Lowered fields cost nothing.

  | Raised | Energy / second (`power-draw.*`) |
  |---|---|
  | Rod field | `field` (0.5) + `field-per-1000-blocks` (0.05) per 1000 blocks of its box |
  | Beacon, small / medium / large | `generator-small` (0.75) / `generator-medium` (1.0) / `generator-large` (1.5) |

- **Switches / contraptions**: a field's lectern (the whole field) or a
  beacon (just that bubble) can be linked to a generator as a contraption,
  then switched by a lever, button, pressure plate or observer in a control
  room - RedstoneGenerator's *Edit continuous links* / *Edit control links*.
  Only the field's owner or an admin (with `forcefield.modify`) can link it.
- **Two-way sync**: toggling a wired field by hand (lectern, remote, menu
  lever, command) moves its switch to match. It's refused when the generator
  is off or a pressure plate is held down.
- The field menus show the powering generator in their **first slot**
  (amethyst cluster): running / off / out of fuel, energy, load, time left,
  location and switch state.

Turn the whole link off with:

```yaml
redstone-generator:
  enabled: false
```

## Menu skin (resource pack)

The field menu and the beacon menu can draw a custom window from your
resource pack (`assets/eff/font/gui.json` pointing at
`textures/gui/container/eff_force_field_generator.png`, 176-wide 1x art on a
256x256 canvas). The window title becomes a glyph from that font with the
field's name on top. Players **without** the pack see a missing-character box
in the title, so push the pack to everyone (server.properties
`resource-pack=`) or turn it off:

```yaml
gui:
  filler: false        # grey panes in empty slots (off while the skin draws them)
  skin:
    enabled: true
    font: "eff:gui"
    glyph: "\uE000"
    shift: "\uF808"   # moves the art to the window's left edge
    show-name: true
    name-shift: 169    # steps back so the name starts at the left
    name-color: "#ffffff"
```

## Permissions

Every op-run server works exactly as before with zero setup - all nodes below
default to `op`. If you're running a permissions plugin (LuckPerms, etc.) and
want non-op groups to use EFF without risking grief, grant the specific nodes
you trust that group with instead of handing out `forcefield.admin`.

| Node | Default | Grants |
|---|---|---|
| `forcefield.*` | false | Every EFF permission - equivalent to `forcefield.admin` |
| `forcefield.admin` | op | Manage *any* zone regardless of owner (chat commands, GUI, admin book), reassign ownership, link/unlink redstone, reload config - implies `forcefield.use` |
| `forcefield.use` | op | Umbrella node: opens `/eff_tools` and implies every node below, so a plain op/no-permissions-plugin server needs nothing else |
| `forcefield.tool.rod` | false | Pick up and use the Create/Delete rod |
| `forcefield.tool.crystal` | false | Pick up and use the Remote On/Off crystal |
| `forcefield.tool.beacon` | false | Pick up and use the Force Field Generator (bubble fields) |
| `forcefield.tool.book` | false | Pick up and use the "My Energy Force Fields" book |
| `forcefield.create` | false | Create new zones (rod quick-create, `/forcefield create`) |
| `forcefield.delete` | false | Delete your own zones (rod, GUI Delete button, `/forcefield remove`) |
| `forcefield.rename` | false | Rename your own zones |
| `forcefield.modify` | false | Toggle your own zones on/off (remote, lever, lecterns, `/forcefield toggle`), change public/private access, get replacement lecterns |

Item nodes and action nodes are independent, so you can hand a group the rod
without letting them delete anything, or let a group toggle zones from
lecterns without giving them the remote - whatever combination fits. Every
action is still checked against ownership (or `forcefield.admin`) on top of
these nodes: even with `forcefield.modify`, a player can't toggle a zone they
don't own unless it's public or they're an admin.

## Configuration (`config.yml`)

- `create-delete-rod-material` / `on-off-crystal-material` / `beacon-field-material` / `fields-book-material` / `admin-fields-book-material` - items used for the rod, remote crystal, Force Field Generator, pickable book, and admin book
- `beacon-field-shell-material` - the block a beacon field's shell is made of when raised (blue stained glass by default, visible unlike a rod field's invisible barrier) - fully solid and protected regardless of what you pick, just changes the look
- `beacon-fields-list-icon-material` - the icon used for beacon fields specifically in the "My Energy Force Fields" list GUI (a Beacon by default, distinct from rod fields' icon)
- `crystal-remote-range` - how far (in blocks) the On/Off remote's line-of-sight check reaches
- `beacon-field-radius-small` / `beacon-field-radius-medium` / `beacon-field-radius-large` - the three preset radii (in blocks) offered by a beacon field's own control GUI (50/150/250 by default); it starts at the small radius when first placed
- `beacon-field-underwater-max-radius` - the hard radius cap (in blocks) for a beacon placed underwater, since draining its interior scales with the cube of the radius (25 by default); overrides all three presets above for that beacon
- `beacon-underwater-drain-blocks-per-tick` / `beacon-underwater-refill-blocks-per-tick` - how many interior blocks an underwater beacon drains/refills per tick (2000 / 4000 by default)
- `beacon-field-max-per-player` - how many Force Field Generators one player can have placed at once (2 by default); placing one inside your own existing bubble merges it in instead of using a new slot on top of that limit (see [Beacon limit and merging bubbles](#beacon-limit-and-merging-bubbles))
- `sphere-raise-blocks-per-tick` / `sphere-lower-blocks-per-tick` - how many of a beacon field's shell blocks are placed/restored per tick (1000 raising / 8000 lowering by default) - raising is intentionally slower so the shell's top-down fill gives players a real window to get in or out before it seals
- `beacon-ambient-blocks-per-particle` / `beacon-ambient-particle-cap` - controls how dense a beacon field's ambient shimmer is (one particle per this-many shell blocks per pass, up to the cap) - lower the first number for a more visible shimmer
- `beacon-beam-enabled` / `beacon-beam-particle` / `beacon-beam-spacing` - the vertical particle beam a raised beacon field shoots upward (from the beacon to the top of its own bubble) as a "powered on" indicator
- `beacon-beam-charge-blocks-per-tick` - how fast the beam extends to full length before the shell starts forming (a "charging up" flourish that happens first)
- `lecterns-per-field` - how many Force Field Lecterns you get when creating a field, and how many the "Get Replacement Lecterns" button hands out (2 by default; set to 0 to stop giving them out automatically)
- `lectern-double-click-window-ms` - how quickly two left-clicks on the same lectern must land to count as a double-click and open its edit menu
- `fields-list-icon-material` - icon used for each field entry in the list GUI (defaults to `NETHERITE_NAUTILUS_ARMOR`)
- `toggle-tool-range` - how far the rod's right-click delete will reach to find a field
- `delete-confirm-window-ms` - how long a delete confirmation stays valid
- `rename-window-ms` - how long you have to type a new name in chat after clicking Rename before it's dropped and treated as normal chat
- `owner-change-window-ms` - same, but for the admin book's Change Owner prompt
- `max-volume-without-confirm` - safety cap described above
- `ambient-interval-ticks` / `ambient-particle-count` / `ambient-sound-radius` - how often, how dense, and how far the shimmer/hum effect on raised fields runs
- `edge-outline-interval-ticks` - how often the top/bottom edge of a raised field is re-traced; kept short by default so the boundary stays continuously visible instead of flickering
- `edge-particle-spacing` - gap (in blocks) between each particle along a cuboid field's wireframe; the main way to make a fixed-size particle like `END_ROD` (which has no adjustable size of its own, unlike `DUST`) read as a tighter, thinner line instead of a string of dots - lower it for crisper edges
- `resist-feedback-cooldown-ms` - throttle for the "the field resists you" feedback
- `effects.*` - particle/sound names for activation, deactivation, ambient shimmer, edge outline, and resist feedback (defaults to the crackling `SCULK_CHARGE_POP` particle throughout). Each one is validated on startup and falls back to a safe default (with a console warning) if your server doesn't recognize it - the plugin will never fail to load because of a bad effect name.
- **Custom-colored particles**: set any `effects.*-particle` key (or `beacon-beam-particle`) to `DUST` and its matching `*-particle-color` (hex RGB, e.g. `"3399FF"`) / `*-particle-size` keys take over - any exact color, no resource pack needed. `edge-particle` is separate from `ambient-particle` specifically so the wireframe (see below) can be a different, usually brighter, color than the hazier face shimmer.
- **A sci-fi holographic-containment look** (a glowing wireframe cage around a translucent energy wall) is achievable purely through config: set `wall-particle`, `ambient-particle`, and `edge-particle` all to `DUST`, give `edge-particle-color` something bright like white or cyan (`"AEEFFF"`) and `ambient-particle-color` a softer, saturated color like blue (`"3399FF"`), and raise `ambient-particle-count` for a denser haze. It reads best on a **rod (cuboid) field**, since its wall is already invisible (`BARRIER`) - the only thing visible is the glowing edges and the particle veil, rather than a solid glass panel getting in the way.
- `redstone-generator.enabled` - use RedstoneGenerator power when it's installed (see [Redstone Generator power](#redstone-generator-power-optional))
- `power-draw.*` - energy per second raised fields take from their generator
- `naming.field` / `naming.generator` - name patterns for new fields (see [Field names](#field-names))
- `gui.*` - the resource pack menu skin (see [Menu skin](#menu-skin-resource-pack))
- `messages.*` - every player-facing message, with `&`-style colour codes and `%placeholder%` substitution

## Notes

- Raising a field only turns its currently *empty/passable* blocks into
  barriers - solid blocks caught inside the selection (a door frame, the
  floor, the ceiling, decorations, ...) are left completely untouched, so
  they stay visible and don't get overwritten. They're still fully
  protected while the field is up, exactly like the barrier/shell blocks
  themselves - breaking one back out would otherwise open a real,
  permanent gap straight through an otherwise-sealed field.
- Barrier blocks are invisible in survival by design (that's the Star
  Trek look) - in creative mode players can see their outline with F3+B
  enabled, same as any other barrier block.
- A zone's "shields down" state is captured once, at creation time.
  Toggling only ever swaps between that captured state and a wall of
  barriers - it never re-captures, so the baseline stays exactly what you
  designed.
- Zones persist in `plugins/EFF/fields.yml`, including owner, which
  blocks to restore, and any redstone link, so they survive restarts.

## Changes in 1.5.0

- **`/eff bypass`** (ops): ignore the Force Field Generator limit and the
  underwater size cap for yourself.
- **Merging bubbles**: a generator now merges into your field when its bubble
  would overlap one of yours (not only when placed inside), and one that joins
  an underwater field drains like the rest of it - fixes underwater bubbles
  that stayed walled off from each other.
- **Aethieus Core** (optional soft dependency): the menu skin and the lectern
  model only show while Aethieus Core sends players the Aethieus resource
  pack; without it EFF keeps the plain look instead of missing textures.
- EFF's items show up in the CustomBlocks `/cb` menu and the Aethieus
  creative tab.

## Changes in 1.4.0

- **RedstoneGenerator power** (optional soft dependency): fields need a
  running generator, lower when it stops, and draw energy while raised.
- **Switch linking**: lecterns and beacons can be wired to RedstoneGenerator
  switches (control rooms, contraptions), with two-way sync when a wired
  field is toggled by hand.
- **Menus**: redesigned field and beacon menus with a generator info slot
  (amethyst cluster) and an optional resource pack skin; the beacon menu's
  Large size icon is now a large amethyst bud.
- **Field names**: new `Energy F.F. - Ton-1` / `Energy F.F. Generator - Ton-1`
  scheme (configurable); names may contain spaces and dots, in commands too.
- Existing config.yml files get the new sections (`redstone-generator`,
  `power-draw`, `gui`, `naming`) added automatically.

## Metrics (bStats)

EFF reports anonymous usage stats via [bStats](https://bstats.org/plugin/bukkit/EFF/33044)
- things like player count, server version, and Java
version, the same as most Bukkit/Paper plugins. No personal data is
collected. This can be turned off server-wide in `plugins/bStats/config.yml`
(`enabled: false`) without affecting anything else in EFF.

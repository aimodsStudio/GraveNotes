# GraveNotes

**Forge 1.20.1** · Java 17 · MIT

GraveNotes keeps a death journal for every player. On each death it saves the exact coordinates, dimension, cause, time and the items that were in the inventory, prints a clickable summary to chat, and lets you light a temporary beam over the grave so you can find your stuff without a minimap mod.

*По-русски: при каждой смерти мод пишет сводку в JSON-журнал в папке мира, показывает кликабельную запись в чате, умеет на время зажечь луч над местом смерти и показать, какие вещи лежали в инвентаре.*

## Features

- **Death journal**: `X Y Z`, dimension (Overworld / Nether / End / modded), cause of death, time, lost items. Saved to `<world>/gravenotes/<player-uuid>.json`.
- **`/deaths`**: the last 10 deaths, each line clickable.
  - click the line or **[Beam]**: light a beam at the death spot (60 s by default)
  - **[Items]**: show what was in the inventory before dying (hover an item for its tooltip)
  - **[Copy]**: copy the coordinates to the clipboard
- **Beam**: drawn like a vanilla beacon beam, from the bottom of the world to the sky, only in the matching dimension. Needs the mod on the client.
- **Item history**: `/deaths view <id>` lists hotbar, inventory, armor and offhand, so you can decide whether the run is worth it. Notes when `keepInventory` was on or you fell into the void.

## Commands

| Command | What it does |
|---|---|
| `/deaths` | Last 10 deaths |
| `/deaths view <id>` | Items you had before dying |
| `/deaths beacon <id>` | Light the beam over that death |
| `/deaths stop` | Remove all beams |
| `/deaths clear` / `clear confirm` | Erase your own journal (asks to confirm) |

No operator rights needed; players only see their own journal.

## Installing

- **Server**: drop the jar into `mods/`. Vanilla clients can still join; they get the journal, chat entries and commands but no beam.
- **Client / singleplayer**: drop the jar into `mods/` to see the beam.

## Config

`<world>/serverconfig/gravenotes-server.toml`

| Option | Default | |
|---|---|---|
| `beamSeconds` | 60 | How long the beam stays |
| `maxRecordsPerPlayer` | 100 | Oldest entries are dropped |
| `announceInChat` | true | Print the summary right after death |
| `recordItems` | true | Record the inventory |

## Journal format

```json
{
  "version": 1,
  "player": "Steve",
  "nextId": 2,
  "deaths": [
    {
      "id": 1,
      "time": 1766130900000,
      "dimension": "minecraft:the_nether",
      "x": 120, "y": 64, "z": -45,
      "causeText": "Steve was slain by Zombie Piglin",
      "causeJson": "{...}",
      "keepInventory": false,
      "voidDeath": false,
      "items": [
        { "id": "minecraft:diamond_sword", "count": 1, "name": "Diamond Sword", "slot": "hotbar", "nbt": "{Damage:12}" }
      ]
    }
  ]
}
```

## Limits

- Only vanilla inventory slots are recorded (hotbar, main, armor, offhand). Items in Curios / backpack mods are not.
- The beam is client-rendered, so it needs the mod on the client.
- Times are shown in the server's time zone.

## Building

```
gradle wrapper --gradle-version 8.1.1   # once, generates ./gradlew
./gradlew build                         # jar in build/libs/
./gradlew runClient
```

Requires JDK 17.

# Block Bistro

A Fabric mod prototype for Minecraft Java Edition 26.2. The long-term idea is a
cooperative restaurant game inside Minecraft: prepare food, satisfy a queue of
customers, manage their patience, and spend the profits on upgrades.

## Play the first vertical slice

This milestone builds the restaurant and its setup phase. Burger is the first
custom menu item; cooking and customer AI are the next milestone.

1. Create a world and enable commands.
2. Stand where you want the center of the room, face the desired entrance, and
   run `/bistro create`.
3. Choose Burger in the menu screen.
4. Place the Bread Container, Burger Fridge, Stove Top, Sink, two Bistro Tables,
   and Trash Can anywhere inside the 24x24 room.
5. Run `/bistro start`. The command reports anything that is still missing.
6. Until cooking and customers are implemented, use
   `/give @s block_bistro:burger`, hold it, and run `/bistro serve` to test day
   completion and coin rewards.

Crouch-right-click one side of a table to enable or disable that seat. A normal
right-click is reserved for serving a seated customer.

Available commands:

- `/bistro create` generates the room and opens menu selection.
- `/bistro start` validates setup and opens the next restaurant day.
- `/bistro status` shows the current phase, setup, day, and coins.
- `/bistro serve` is the temporary Burger-serving test command.
- `/bistro close` ends the current day early.

Restaurant state is currently kept in memory and resets when the world/server is
closed. Persistence will be added with the later economy milestone.

## Open in VS Code

1. Install a JDK 25 distribution. Minecraft 26.2 requires Java 25.
2. Install the recommended Java and Gradle extensions when VS Code prompts you.
3. Open this folder, then use **Java: Configure Java Runtime** from the command
   palette and select the JDK 25 installation.
4. Run the `runClient` task to launch a development copy of Minecraft.

You can also run these commands from VS Code's terminal:

```sh
./gradlew runClient
./gradlew build
```

The distributable mod JAR is created in `build/libs`.

## Suggested roadmap

1. **Burger cooking:** frozen patties, stove progress/burning, buns, and plating.
2. **Customers:** entrance pathfinding, visible orders, patience, and table seating.
3. **Dirty dishes:** used plates, manual sink washing, and reusable clean plates.
4. **Restaurant days:** persistent money, failure conditions, and between-day shop.
5. **Automation and multiplayer polish:** conveyors, upgrades, HUD, sounds, and
   server-authoritative synchronization.

Keep each step playable before starting the next one. The temporary serving
command becomes the game-rules layer beneath the later blocks and entities.

## License

CC0-1.0. This personal prototype began from Fabric's CC0 example-mod template.

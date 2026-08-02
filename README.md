# Block Bistro

A Fabric mod prototype for Minecraft Java Edition 26.2. The long-term idea is a
cooperative restaurant game inside Minecraft: prepare food, satisfy a queue of
customers, survive a timed service, and spend the profits on upgrades.

## Play the first vertical slice

The prototype deliberately uses vanilla foods before adding custom blocks or
customers. This keeps the first milestone testable while the core loop is still
changing.

1. Create a world and enable commands.
2. Run `/bistro start`.
3. Obtain and hold the requested vanilla food in your main hand.
4. Run `/bistro serve`.
5. Serve the goal before the two-minute day ends.

Available commands:

- `/bistro start` opens the next restaurant day.
- `/bistro status` shows the order, goal, coins, and time remaining.
- `/bistro serve` consumes the requested item and pays its reward.
- `/bistro close` ends the current day early.

## Open in Windsurf

1. Install a JDK 25 distribution. Minecraft 26.2 requires Java 25.
2. Install the recommended Java and Gradle extensions when Windsurf prompts you.
3. Open this folder, then use **Java: Configure Java Runtime** from the command
   palette and select the JDK 25 installation.
4. Run the `runClient` task to launch a development copy of Minecraft.

You can also run these commands from Windsurf's terminal:

```sh
./gradlew runClient
./gradlew build
```

The distributable mod JAR is created in `build/libs`.

## Suggested roadmap

1. **Kitchen interaction:** chopping board, hob, plate, and serving counter.
2. **Recipe state:** ingredients progress through raw, chopped, cooked, and plated.
3. **Customers:** entity queue, visible orders, patience, and table seating.
4. **Restaurant days:** persistent money, failure conditions, and between-day shop.
5. **Automation and multiplayer polish:** conveyors, upgrades, HUD, sounds, and
   server-authoritative synchronization.

Keep each step playable before starting the next one. The current command-based
slice becomes the game-rules layer beneath the later blocks and entities.

## License

CC0-1.0. This personal prototype began from Fabric's CC0 example-mod template.

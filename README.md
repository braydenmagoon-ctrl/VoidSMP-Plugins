# Void SMP Plugins

This repository currently contains the **VoidVisuals** Paper plugin project.

## VoidVisuals (Paper 1.21.11 / Java 21)

- `/vv distance <2-32>` sets the executing player's personal view distance using the Paper API.
- `/vv glow on|off` toggles glowing for players on the configured scoreboard teams.
- `/vv reload` reloads the configuration.
- Glow is disabled by default.
- Team IDs default to `red` and `yellow`; change them in `config.yml` to match the exact scoreboard team IDs on your server.

Permission: `voidvisuals.admin` (default: OP).

## Build

GitHub Actions builds the plugin on pushes to `main` and via manual dispatch. Download the JAR from the workflow run's Artifacts section.

Compatibility note: The glow outline color is controlled by the player's scoreboard team color on Java clients. Bedrock rendering through Geyser must be tested on your actual server; identical appearance on every Bedrock client is not guaranteed.

The view-distance command sets a per-player Paper view distance. It cannot exceed the server's configured maximum view distance and does not override client-side Bedrock render limits.

# VoidAdminTools

Standalone Paper 1.21.11 / Java 21 plugin for the Void SMP server.

## Features

### Creator combat health

`/creatorhealth [player]` (alias: `/ophealth`)

Applies the configurable combat preset:
- Strength III
- Resistance I
- 10 minutes by default

The target defaults to the command sender when no player is specified. Console must specify a player.

Permission: `voidadmintools.health` (operators by default).

Levels and duration can be changed in `plugins/VoidAdminTools/config.yml`.

### Inventory lock

`/freeze <player>` (alias: `/invlock`) locks a player's inventory and item interactions.

`/unfreeze <player>` (alias: `/invunlock`) unlocks it again.

While locked, the player cannot:
- Open inventories or containers
- Move or swap inventory items
- Drop or pick up items
- Use items or consume food

**This is an inventory lock, not a movement freeze.** The player can still move and chat.

Locks are stored by UUID in the config and survive restarts/rejoins.

Permissions:
- `voidadmintools.freeze`
- `voidadmintools.unfreeze`

Both default to operators, but you can grant them to a LuckPerms staff group so staff do not need OP.

Example LuckPerms commands:

```
/lp group admin permission set voidadmintools.freeze true
/lp group admin permission set voidadmintools.unfreeze true
```

Health permission can also be granted separately:

```
/lp group admin permission set voidadmintools.health true
```

## Install

1. Build with GitHub Actions or run `mvn -f void-admin-tools/pom.xml clean package`.
2. Put `VoidAdminTools-1.0.0.jar` into the Paper server's `plugins` folder.
3. Restart the server.
4. Test `/creatorhealth`, `/freeze player`, and `/unfreeze player`.

No dependency on VoidVisuals or VoidVoiceAddon.

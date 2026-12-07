# VoidVoice Addon 1.1.0

A Paper companion plugin for the Void SMP voice website.

## What it changes

- Installs the Void SMP Christmas-season website theme into SimpleVoice-Geyser's web folder.
- Applies the browser microphone capture fix by disabling browser noise suppression, echo cancellation, and automatic gain control when the installed SVG JavaScript still enables them.
- Registers a player's current Minecraft name, display name, and player-list name as aliases for their existing SimpleVoice-Geyser account UUID. It refreshes aliases on join and after common `/nick` commands.
- Keeps SimpleVoice-Geyser responsible for voice authentication, WebSocket connections, and audio routing.
- Java players continue using the native Simple Voice Chat mod. Bedrock players continue using the website.

The nickname integration uses reflection against SimpleVoice-Geyser's current in-memory username index. It is version-sensitive, so check the console and test with one nicknamed account before rolling it out to everyone.

## Requirements

- Paper 1.21.11 (Java 21)
- Simple Voice Chat 2.6.x or newer
- SimpleVoice-Geyser installed and working
- Geyser for Bedrock players

## Install

1. Download the `VoidVoiceAddon-1.1.0` JAR from the GitHub Actions artifact.
2. Put it in the server's `plugins` folder.
3. Restart the server. Do not use `/reload`.
4. Run `/voidvoice status`.

The addon backs up the original website page and, if it needs to change the microphone JavaScript, backs up that file too:

```
plugins/SimpleVoice-Geyser/web/index.html.voidvoice-backup
plugins/SimpleVoice-Geyser/web/js/audio/audio.js.voidvoice-backup
```

## Commands

- `/voidvoice status` — reports the website, theme, web TCP port, and integration status.
- `/voidvoice refresh` — reinstalls the theme and reapplies the microphone fix.

Permission: `voidvoice.admin` (operators by default).

## Ports

The website uses the SimpleVoice-Geyser `server.port` setting over TCP. The Simple Voice Chat audio port is separate and uses UDP. A website tunnel only exposes the website; it does not tunnel the UDP audio port.

## Important limitation

This addon does not yet implement persistent one-time browser sign-in. That requires a server-issued session token in SimpleVoice-Geyser's WebSocket authentication flow. It does not store player passwords in browser storage.

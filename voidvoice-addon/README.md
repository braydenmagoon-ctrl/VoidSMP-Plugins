# VoidVoice Addon

A small Paper companion plugin that applies the **Void SMP** visual theme to the existing **SimpleVoice-Geyser** web voice page.

## Important: what this plugin does

- Installs the Void SMP purple/black theme into SimpleVoice-Geyser's supported web override folder.
- Keeps the existing SimpleVoice-Geyser page and its working Java/Bedrock audio integration.
- Adds `/voidvoice status` and `/voidvoice refresh` for checking or reinstalling the theme.
- Does **not** implement a second voice server or replace SimpleVoice-Geyser.

SimpleVoice-Geyser continues to handle voice authentication, microphone capture, WebSocket audio, groups, and audio routing. Java players with the Simple Voice Chat mod continue to use that mod. Bedrock players still need to open the voice page in a browser (or use a supported SVG app); the addon cannot remove the browser permission step or add microphone access inside Xbox Minecraft.

## Requirements

- Paper 1.21.11 (Java 21)
- Simple Voice Chat 2.6.x or newer
- SimpleVoice-Geyser installed and working
- Geyser for Bedrock players

## Install

1. Download `VoidVoiceAddon-1.0.0.jar` from the GitHub Actions artifact.
2. Put the JAR in your server's `plugins` folder.
3. Restart the server. Do not use `/reload`.
4. Run `/voidvoice status`.

On first start, the addon creates:

```
plugins/SimpleVoice-Geyser/web/css/voidvoice.css
plugins/SimpleVoice-Geyser/web/index.html.voidvoice-backup
```

It adds a stylesheet reference to SimpleVoice-Geyser's `web/index.html`. The original page is backed up before it is changed.

## Commands

- `/voidvoice status` — shows whether the SVG page and theme are installed, plus the configured web TCP port.
- `/voidvoice refresh` — rewrites the addon's CSS and makes sure the theme link is present.

Permission: `voidvoice.admin` (operators by default).

## Ports and HTTPS

The website port is the SimpleVoice-Geyser `server.port` setting and uses **TCP**. The Simple Voice Chat audio port is separate and uses **UDP**. Both must be reachable. For microphone access on remote browsers, serve the website through HTTPS using a reverse proxy/tunnel that points to the actual SimpleVoice-Geyser web TCP port.

A Cloudflare Quick Tunnel only exposes the web page. It does not tunnel the Simple Voice Chat UDP audio port.

## Updating SimpleVoice-Geyser

The addon modifies SimpleVoice-Geyser's local `web/index.html`. The SVG updater therefore treats that file as locally customized and preserves it during updates. To refresh the upstream page after a major SVG update:

1. Stop the server.
2. Delete `plugins/SimpleVoice-Geyser/web/index.html` (the addon backup remains available).
3. Start the server. SimpleVoice-Geyser extracts its current bundled page, then VoidVoiceAddon inserts the theme link again.

Do not delete `index.html.voidvoice-backup` unless you no longer need the original pre-theme copy.

## Build locally

From the repository root:

```bash
mvn -f voidvoice-addon/pom.xml clean package
```

The output is in `voidvoice-addon/target/VoidVoiceAddon-1.0.0.jar`.

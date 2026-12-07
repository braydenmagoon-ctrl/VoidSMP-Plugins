# Void SMP Voice — Complete Build

This branch builds the modified SimpleVoice-Geyser server plugin and the VoidVoice nickname/theme addon together.

## Included

- **One-time browser sign-in:** after a successful voice-password login, the website receives a random 256-bit session token and remembers it on that browser for 30 days. Return visits connect automatically; the player does not re-enter their voice password.
- **Server-side token validation:** only a SHA-256 digest is stored in `plugins/SimpleVoice-Geyser/web_sessions.properties`. The token is tied to the player's real server UUID. The server re-checks that the player is online, has `svg.vc.join`, passes the Bedrock requirement, and has a usable voice connection.
- **No password storage in the browser:** only the opaque token and account name are saved in browser local storage.
- **Forget this device:** the website can clear the remembered browser session. Clearing browser data also removes the token.
- **Nickname support:** the companion addon registers the player's current Minecraft name, display name, and player-list name against their existing account UUID.
- **Void SMP theme and mic patch:** the custom site CSS and browser audio-capture settings are included.
- **Java voice chat stays native:** Java players continue using the Simple Voice Chat mod. Browser joining still uses the existing SVG WebSocket path.

## Build

GitHub Actions workflow: **Build Complete Void SMP Voice**. It checks out the upstream SimpleVoice-Geyser source at pinned commit `2798f7eb0fab2bb71e0aa2e01612d7a4c467ab28`, applies the overlay in this folder, and builds for Java 21.

Artifact: `VoidSMP-Voice-Complete`, containing:
- `Void-SimpleVoice-Geyser-0.1.5.jar`
- `VoidVoiceAddon-1.1.0.jar`
- `SHA256SUMS.txt`

## Install on the server

1. Back up `plugins/SimpleVoice-Geyser/` first. Keep its existing account/config data.
2. Stop the Minecraft server.
3. Remove the old SimpleVoice-Geyser JAR from `plugins/`.
4. Put `Void-SimpleVoice-Geyser-0.1.5.jar` and `VoidVoiceAddon-1.1.0.jar` in `plugins/`.
5. Keep Simple Voice Chat, Geyser, and Floodgate installed. Java players keep the native Simple Voice Chat mod; Bedrock players use the website.
6. Start the server and run `/voidvoice status`.

Do not put the `accounts.json` file in GitHub or share it. Do not delete the old plugin data folder when replacing the JAR.

## Session behavior

A saved browser session lasts 30 days from first sign-in. It survives server restarts. It is tied to the Minecraft UUID, not a nickname, so changing a nickname does not change the account identity. If the token expires or becomes invalid, the website clears it and returns to the normal password form. Use **Forget saved sign-in** to remove the token from that browser.

The token is a bearer credential: anyone who obtains it could use that browser session until expiry. Keep browser accounts and server files private.

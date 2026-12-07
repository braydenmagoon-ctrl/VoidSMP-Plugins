# VoidVoice persistent browser sessions — implementation plan

This document records the server-side changes required for secure one-time Bedrock web login.

## Security requirements

- Never store a player's password or bcrypt hash in browser storage.
- After a successful username/password login, issue a cryptographically random opaque bearer token.
- Store only SHA-256(token) on the server, keyed to the authenticated Minecraft UUID.
- Store the raw token in browser localStorage only after explicit successful authentication; send it over HTTPS/WSS only.
- Token lifetime: 30 days. Provide a visible Sign out action that revokes the server-side token.
- Re-check that the player is online, Bedrock policy passes, and `svg.vc.join` permission remains granted on every WebSocket authentication.
- Resolve the identity from the token's server-side UUID, never from a browser-supplied UUID or nickname.
- Support multiple devices by issuing separate tokens. Revoke expired tokens and revoke all tokens for a UUID when its account password is changed.
- Use constant-time comparison for token digests. Rate-limit both password and token authentication.
- Do not log raw tokens, passwords, or password hashes.

## Why the companion addon alone cannot safely implement this

SimpleVoice-Geyser's WebSocket `JoinPacket` currently reads `username`, `password`, and `proxyToken`, then delegates to its core `ConnectionAuthenticator`. The current proxy token is short-lived and one-use; it is not a persistent end-user session. The companion plugin cannot securely issue or validate an opaque token without a supported authentication hook in the core plugin.

## Required upstream core changes

1. Add a `BrowserSessionStore` to the SimpleVoice-Geyser core. Persist token digests, UUIDs, creation time, and expiry in a private server-side file under the plugin data directory. Write atomically.
2. Add `issue(UUID)`, `resolveAndConsume?()`, and `revoke(UUID, tokenDigest)` methods. Sessions are reusable until expiry or revocation, unlike one-use proxy tokens.
3. Add `rememberMe` to the successful password-auth request. Only after normal password authentication, issue a token and include it in a dedicated success packet field.
4. Add a token authentication path to `ConnectionAuthenticator` that resolves the token to a UUID and then re-runs the same online-player, Bedrock, permission, and voice-chat checks.
5. Add a `sessionToken` field to the join packet. When present, authenticate it instead of password credentials; never trust username/UUID values from the browser for token auth.
6. Update the web client to prefer the saved token, fall back to username/password when absent or rejected, save the newly issued token only after server confirmation, and include a Sign out control that revokes the token.
7. Ensure Java mod clients continue to use native Simple Voice Chat and do not route through browser sessions.

## Validation

- Login once, close and reopen the browser, and reconnect without entering a password.
- Change the player's nickname and reconnect; the same UUID must authenticate.
- Revoke the token and confirm the browser must sign in again.
- Confirm expired tokens are rejected.
- Confirm an offline player, non-Bedrock player when Bedrock is required, or player without `svg.vc.join` permission is still rejected.
- Confirm Java native voice chat remains unchanged.

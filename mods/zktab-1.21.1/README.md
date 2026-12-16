# zktab

Fabric mod for Minecraft 1.21.1:

- **Client:** draws a custom banner at the top of the player tab list.
- **Dedicated server:** optional join gate. On login the server asks your website whether that UUID/name may enter. The site is the source of truth (no `whitelist.json` sync). Put the same jar on the client (banner) and on the dedicated server (gate).

## Banner texture

Put your image here:

`src/main/resources/assets/zktab/textures/gui/tab_banner.png`

Keep width ≤ 2048 px (recommended ~1536×512) so it loads on GPUs with a 2048 texture limit.

## Join gate (dedicated server)

The gate runs only on a dedicated Fabric server (`EnvType.SERVER`), not in singleplayer or LAN. It checks **once per login attempt**, never every tick.

1. Set `white-list=false` in `server.properties`. Vanilla whitelist is not used.
2. Drop the jar into the server `mods` folder (Fabric Loader + Fabric API).
3. Start once so `config/zktab.json` is created.
4. Set `joinGateEnabled` to `true`, fill `apiUrl` / `apiToken`, restart.

If the site is down, the timeout fires, or the JSON is invalid, the player is **not** allowed in (`failClosed`, default `true`). Successful allow/deny answers are cached for `cacheTtlSeconds` (default 30) so reconnects during a brief outage can still use a fresh allow.

Bans applied on the site take effect on the next login (or after the cache TTL). Already-online players are not kicked.

### `config/zktab.json`

| Field | Default | Meaning |
| --- | --- | --- |
| `joinGateEnabled` | `false` | Master switch. Leave off until the API exists. |
| `apiUrl` | example URL | Full `POST` URL for the join check. |
| `apiToken` | `""` | Sent as `Authorization: Bearer …`. Never logged. |
| `timeoutMs` | `3000` | HTTP connect/request timeout (clamped 500–15000). |
| `cacheTtlSeconds` | `30` | TTL for successful API decisions. `0` disables cache. |
| `failClosed` | `true` | Deny when the API is unreachable or the body is invalid. |
| `deniedMessage` | English text | Kick text if the site denies without `message`. |
| `authUnavailableMessage` | English text | Kick text when the API fails. |
| `missingProfileMessage` | English text | Kick text if the login profile is missing. |

### API contract

`POST {apiUrl}`

Headers: `Content-Type: application/json`, `Authorization: Bearer {apiToken}` (omitted if the token is blank).

Request:

```json
{
  "uuid": "069a79f4-44e9-4726-a5be-fca466c87b00",
  "name": "Notch"
}
```

Response **200**:

```json
{
  "allow": true,
  "status": "staff",
  "message": null
}
```

`allow` is the only field the mod uses to let someone in. `status` is for server logs. `message` is the kick text when `allow` is `false`.

| `status` | Typical `allow` | Meaning |
| --- | --- | --- |
| `whitelist_off` | `true` | Site whitelist is off (still return `banned` if they are banned). |
| `staff` | `true` | Staff bypass. |
| `whitelisted` | `true` | Player is on the list. |
| `banned` | `false` | Banned. |
| `not_whitelisted` | `false` | Not on the list. |

HTTP 401/4xx/5xx, timeouts, and unparseable JSON are treated as unavailable (deny when `failClosed` is true).

Example:

```bash
curl -sS -X POST "https://example.com/api/v1/minecraft/join-check" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer YOUR_TOKEN" \
  -d "{\"uuid\":\"069a79f4-44e9-4726-a5be-fca466c87b00\",\"name\":\"Notch\"}"
```

## Build

```bash
./gradlew build
```

The jar is written to `build/libs/`. Client installs go in the client `mods` folder; the join gate needs the jar on the dedicated server. Fabric Loader + Fabric API required.

## License

This project is available under the CC0 license.

# skinzk

Fabric-мод для Minecraft 1.21.1: на офлайн-сервере подставляет скины с сайта. Сервер запрашивает `GET {apiBaseUrl}/v1/skins/{username}` и раздаёт PNG клиентам.

**Версия:** 1.0.0 · **id:** `skinzk`

Нужны Fabric Loader ≥ 0.19.3, Fabric API и Java 21.

## Конфиг

При первом запуске создаётся `config/skinzk.json`.

| Поле | По умолчанию | Назначение |
| --- | --- | --- |
| `enabled` | `true` | Включить загрузку скинов |
| `apiBaseUrl` | `https://worldofcraft8.ru` | Корень сайта, без хвостового `/` |
| `timeoutMs` | `5000` | Таймаут HTTP (500–15000) |
| `refreshSeconds` | `0` | Как часто обновлять скин; `0` — без периодического обновления |

Ответ API — `image/png`. Повторный запрос шлёт `If-None-Match`, если прошлый ответ пришёл с ETag.

## Сборка

```powershell
.\gradlew.bat build
```

Jar: `build/libs/ZKskins-1.0.0.jar`. Кладите его и на клиент, и на сервер.

## Лицензия

[CC0-1.0](LICENSE)

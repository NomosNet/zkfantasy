# ZKcore

Fabric-мод для Minecraft 1.21.1: один jar на клиент и dedicated-сервер. Сервер должен быть с `online-mode=false`. Mojang-сессии нет: ник и UUID приходят из лаунчера, UUID совпадает с offline UUID сайта (`OfflinePlayer:` + ник).

Нужны Fabric Loader, Fabric API и Java 21.

## Установка

1. Соберите мод: `gradlew.bat build`.
2. Скопируйте `build/libs/zkcore-1.0.0.jar` в `mods/` **и клиента, и сервера**. Не кладите `-sources` jar и не ставьте рядом старые `zkjoin`, `zktab`, `skinzk`.
3. В `server.properties` оставьте `online-mode=false`. Ванильный whitelist не используется.
4. При первом запуске появится `config/zkcore.json`. Укажите корень сайта и ключ сервера.

```json
{
  "apiUrl": "https://example.com",
  "apiKey": "",
  "timezone": "Europe/Moscow",
  "timeoutMs": 5000,
  "skinsEnabled": true,
  "skinRefreshSeconds": 0,
  "tabEnabled": true
}
```

`apiUrl` — корень сайта без хвостового `/`. Пустой `apiKey` не подставляется: consume сразу отказ.

| Поле | Значение |
| --- | --- |
| `apiKey` | Заголовок `X-Game-Server-Key` для consume |
| `timezone` | Часовой пояс даты для операторов, по умолчанию `Europe/Moscow` |
| `timeoutMs` | Таймаут HTTP, 500–15000 |
| `skinsEnabled` | Качать скины с сайта |
| `skinRefreshSeconds` | `0` — только при входе и по команде |
| `tabEnabled` | Баннер и строка FPS / TPS / Ping. Читается из конфига **клиента** |

## Вход

Лаунчер перед запуском пишет `zk-join-ticket.json` в корень инстанса (рядом с `options.txt`) и стартует игру с offline-сессией. Тикет живёт **90 секунд** и одноразовый. Клиентский мод читает поле `ticket`, отправляет его на канал `zklauncher:join_ticket` и сразу удаляет файл. Поля `username` и `uuid` из файла мод не шлёт.

На dedicated-сервере игрок замирает на точке входа. Сервер вызывает `POST {apiUrl}/v1/internal/join-ticket/consume` с ником и UUID **игрового профиля сервера** (это offline UUID). Ответ не 200, нет пакета или пауза дольше 10 секунд — кик «Зайдите через официальный лаунчер». В одиночной игре и LAN заморозки нет.

Игрок с правом уровня 2 после тикета остаётся замороженным. В чат пишется «Введите вашего любимое животное», верный ответ — сегодняшняя дата `дд.мм.гггг` в `timezone`. Три ошибки или 120 секунд — тихий дисконнект. Чат наружу не уходит.

Бан и вайтлист сайт проверяет, когда выдаёт тикет. Уже зашедшего игрока мод не кикает.

Пока игрок заморожен, сервер отбрасывает движение, инвентарь, команды, удары и урон.

## Скины

`GET {apiUrl}/v1/skins/{username}` — PNG 64×64, 64×32 или 128×128, не больше 256 КБ. Сайт ищет ник без учёта регистра. Картинка рассылается клиентам с модом. Команда оператора: `/zkcore skins reload` и `/zkcore skins reload <ник>`.

## Таб

Над списком игроков рисуется `assets/zkcore/textures/gui/tab_banner.png`. В подвале строка `FPS | TPS | Ping`. Флаг `tabEnabled` выключает и баннер, и строку.

## Сборка

```powershell
.\gradlew.bat build
```

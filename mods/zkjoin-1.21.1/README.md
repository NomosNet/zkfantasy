# zkjoin

Fabric-мод для Minecraft 1.21.1: один jar на клиент и dedicated-сервер. На `online-mode=false` без тикета из официального лаунчера зайти нельзя. Ванильный OP (уровень 2+) не получает команды, пока не пройдёт личную проверку.

Нужны Fabric Loader, Fabric API и Java 21.

## Установка

1. Соберите мод: `./gradlew build` (Windows: `gradlew.bat build`).
2. Скопируйте `build/libs/zkjoin-1.0.2.jar` в `mods/` **и клиента, и сервера**. Не кладите `-sources` jar.
3. На сервере при первом запуске появится `config/zkjoin.json`. Заполните URL и ключ API:

```json
{
  "apiUrl": "https://example.com",
  "apiKey": "nOKPbYbhxOgZYRA0SQrktWnEkKNY3uPG",
  "timezone": "Europe/Moscow"
}
```

`apiUrl` — корень сайта без хвостового `/`. Сервер вызывает `POST {apiUrl}/v1/internal/join-ticket/consume` с заголовком `X-Game-Server-Key`.

## Тикет лаунчера

Лаунчер сам пишет `zk-join-ticket.json` в корень игрового инстанса (рядом с `options.txt`):

```json
{
  "ticket": "...",
  "username": "...",
  "uuid": "...",
  "expiresAt": "..."
}
```

Клиентский мод читает файл в ответ на login-запрос сервера и сразу удаляет его. Талон уходит на логине, до входа в мир. Если файла нет или клиент без мода, сервер отключает игрока на логине.

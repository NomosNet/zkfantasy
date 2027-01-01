# zkfantasy

Политический сервер Minecraft **1.21.1** на Fabric: позднее средневековье и фэнтези. Игрок выбирает расу, входит в королевство, держит землю и воюет отрядами. Сезон решают границы и договоры.

## С чего читать

| Папка | Что внутри |
| --- | --- |
| [idea](idea/README.md) | Восемь рас, тело игрока, школы магии, встречи мира, правила, баланс и план модов |
| [idea/concepts](idea/concepts/README.md) | Концепты и готовые модели спецюнитов |
| [idea/Идеи.excalidraw](idea/Идеи.excalidraw) | Доска идей |
| [map](map/HOW-TO-RUN.md) | Датапак карты NovoAtlas и запуск мира |
| [mods](mods) | Исходники модов сервера и клиента |

Расы: [люди](idea/races/01-lyudi.md), [эльфы](idea/races/02-elfy.md), [демоны](idea/races/03-demony.md), [гномы](idea/races/04-gnomy.md), [нежить](idea/races/05-nezhyt.md), [атланты](idea/races/06-atlanty.md), [зверолюди](idea/races/07-zverolyudi.md), [орки](idea/races/08-orki.md).

## Моды

Сборка из папки мода: `gradlew.bat build`. Готовый файл лежит в `build/libs/`. Версии Loader, Fabric API и Java указаны в README конкретного мода. Общий ориентир — Minecraft 1.21.1 и Java 21.

| Мод | Зачем |
| --- | --- |
| [Nomosiki](mods/Nomosiki-1.21.1/README.md) | Армия, отряды, фракции, дипломатия, тактическое командование |
| [Nomos-city](mods/Nomos-city-1.21.1) | Провинции: владелец, уровень, религия, найм гарнизона |
| [ZK Workers](mods/Nomos-workers-1.21.1/README.md) | Жители у блоков профессий и курьеры между сундуками |
| [zk-ship](mods/Nomoship-1.21.1/README.md) | Корабль из блоков, ход и стрельба с палубы |
| [ZKcore](mods/ZKcore-1.21.1/README.md) | Вход по билету лаунчера на сервере с `online-mode=false` |
| [zkjoin](mods/zkjoin-1.21.1/README.md) | Одноразовый билет входа и проверка операторов |
| [zktab](mods/zktab-1.21.1/README.md) | Баннер в списке игроков и допуск через сайт |
| [skinzk](mods/ZKskins-1.21.1/README.md) | Скины с сайта на офлайн-сервере |
| [ZKstats](mods/ZKstats-1.21.1/README.md) | Суточная отправка статистики и состава фракций на сайт |
| [ZK Chat](mods/zkchat-1.21.1) | Локальный чат, глобальный через `!`, фильтр мата |
| [zkban](mods/zkban/README.md) | Зажигалка не поджигает блоки, ведро лавы нельзя вылить |

Зависимость Nomosiki `libs/siege-machines-1.21.1-fabric-1.39.jar` нужна для сборки и лежит в репозитории намеренно.

# Как запустить карту NovoAtlas 8000×8000

Карта — это datapack `polit-map`. Он **подменяет обычный Overworld**: игроки спавнятся сразу на Японии, телепорт не нужен. Чанки пишутся в `world/region/`.

Нужен **новый мир**. Если Overworld уже сгенерирован ванилью, пакет его не перерисует — получится смесь генераций.

## Что поставить

Minecraft **1.21.1**, загрузчик **Fabric**.

1. [Fabric installer](https://fabricmc.net/use/installer/) для 1.21.1
2. [Fabric API](https://modrinth.com/mod/fabric-api) той же версии
3. [NovoAtlas Fabric 1.1.0+1.21.1](https://modrinth.com/mod/novoatlas/version/1.1.0+1.21.1) — файл `novoatlas-fabric-1.1.0+1.21.1.jar`

Для предгенерации на сервере: [Chunky (Fabric)](https://modrinth.com/mod/chunky).

JAR-ы кладите в `mods/` клиента или сервера.

## Положить datapack

**Одиночная игра**

1. Создать мир → датапаки → открыть папку.
2. Скопировать туда всю папку `polit-map` (или zip с `pack.mcmeta` в корне).
3. Включить пакет **до** создания мира.

**Сервер**

1. Не запускайте сервер с пустым `world` заранее. Старую папку `world` лучше удалить.
2. Создайте `world/datapacks/polit-map/` и положите пакет туда **до первого старта**.
3. Запустите сервер. Проверка: `/datapack list` показывает `polit-map`.

После смены картинок heightmap/biome map мир тоже нужно создавать заново (или удалить `world/region/`). Иначе останутся старые чанки.

## Граница и спавн

Центр карты — `(0, 0)`, север — верх картинки. `(0, 0)` может оказаться океаном: найдите сушу и поставьте спавн.

```
/worldborder center 0 0
/worldborder set 8000
/setworldspawn
```

## Прогрузка Chunky

Карта 8000×8000, центр в нуле. Радиус 4000 покрывает всю Японию:

```
/chunky world world
/chunky center 0 0
/chunky radius 4000
/chunky start
```

Чанки появятся в `world/region/`. Снаружи карты — пустота (`the_void`).

## Пересобрать карту

По умолчанию карта собирается с `input/v6.png` (превью островов как в v6), без автонарезки проливов.

```
python tools/build_map.py
```

Старый набросок с легендой: `python tools/build_map.py --from-sketch --sketch input/sketch.png`.

Опции: `--size 8000 --out polit-map --seed 22`.

Нужны Python-пакеты: `pillow`, `numpy`, `scipy`.

Превью: `input/previews/biomes.png` и `input/previews/height.png`. Палитра: `input/biome_palette.json`.

## Что уже заложено в генерацию

- Пещеры выключены (`novoatlas:no_caves`, `enable_carvers: false`).
- Деревни и прочие ванильные постройки выключены (пустые `structure_set`). Уже сгенерированные чанки с деревнями нужно стереть (`world/region/` или новый мир).
- Реки и озёра — понижение heightmap ниже уровня моря (63).
- «Осенний лес» с легенды — `minecraft:old_growth_birch_forest`.
- Кюсю и Сикоку отделены от Хонсю водой: между островами нужно плыть.
- Тёмного леса мало: оставлены только плотные рощи.

## Если мир пустой, плоский или смешанный с ванилью

- Нет Fabric API или NovoAtlas не для 1.21.1.
- Datapack не был активен в момент **первой** генерации мира.
- Мир уже существовал до пакета — нужен новый `world`.
- Heightmap и biome map разного размера — скрипт пишет оба 8000×8000.
- Снаружи границы карты (дальше ~4000 блоков от нуля) генератор ставит `minecraft:the_void`.

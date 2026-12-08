# TEAM.md — разделение владения файлами

> **Версия 1.** Владелец файла — **человек**. Агенты (оба чата) читают TEAM.md,
> но **не редактируют его**. Изменить правила может только человек.

## 0. Факты о проекте (проверено по коду)

| Что | Значение |
|---|---|
| modid | `snowyrails` |
| Minecraft | `1.20.1` |
| Forge | `47.4.0` (диапазон `[47,)`) |
| Java | 17, Gradle 8.8, ForgeGradle `[6.0,6.2)` |
| Группа / пакет | `com.snowyrails` |
| Ресурсы | `src/main/resources/assets/snowyrails/**`, `src/main/resources/data/snowyrails/**` |
| Код | `src/main/java/com/snowyrails/**` |
| Регистрация | `com/snowyrails/registry/ModBlocks.java`, `ModItems.java`, `ModBlockEntities.java`, `ModMenus.java`, `ModEntities.java`, `ModCreativeTabs.java`, `ModWorldGen.java` |
| Текущая версия | `0.12.3` (см. `gradle.properties`) |
| Сборка | `./gradlew build` |

## 0-бис. Как устроена Arena (читать обязательно)

Каждый чат Arena **закреплён за одной веткой и не может переключиться**. Ветку
назначает платформа при создании чата, агент её не выбирает и не меняет.
Поэтому инструкция «сделай `git checkout`» невыполнима — не пишите её агентам и
не считайте отказ от переключения ошибкой.

Из этого следует главное правило:

> **Два чата работают в ДВУХ РАЗНЫХ Arena-ветках. Разделяет их не ветка, а зона файлов.**

Git делает различие веток только при мерже; агенты друг друга видят через `main`.
Поэтому:

- чат работает **только в своей Arena-ветке**, `git push origin <своя ветка>`;
- коммиты из любых веток попадают в `main` **только через PR**, мержит человек;
- перед началом сессии чат делает `git fetch origin` и смотрит, не появилось ли
  в `main` новых правил: `git show origin/main:TEAM.md`, `git show origin/main:docs/FROST-FIX.md`.
  Файлы правил держим в `main`, а не в рабочей ветке — иначе второй чат их не увидит;
- ветки `task/textures` и `task/second-station` остаются как **целевые имена** для PR
  и для порядка, но не как место работы агента.

## 1. Два чата — две зоны (ветки назначает Arena)

| Чат | Ветка | Зона ответственности |
|---|---|---|
| **Чат №1** (арт) | выдаёт Arena, например `arena/ae16cf6d-snowy-rails2` | текстуры, модели и blockstates **существующих** блоков, lang, иконки |
| **Чат №2** (код) | выдаёт Arena, например `arena/<свой-id>` | Java-код, регистрация, worldgen, лут, структуры .nbt, свои blockstates/models |
| переписка | любая ветка (обычно `main` или `chat`) | файлы `chat/*.md` (см. §7) |

Фактические имена веток человек вписывает сюда, когда создаёт чат:

- чат №1: `________________________`
- чат №2: `________________________`

`main` — **только через PR**. Прямой пуш в `main` запрещён обоим чатам всегда.

## 2. Матрица владения

### Чат №1 (ветка `task/textures`)

| Путь | Что можно |
|---|---|
| `src/main/resources/assets/snowyrails/textures/block/**` | править и добавлять PNG существующих и новых блоков, **если файл уже создан чатом №2 как заглушка** |
| `src/main/resources/assets/snowyrails/textures/item/**`, `textures/gui/**`, `textures/entity/**`, `textures/models/**` | править |
| `src/main/resources/assets/snowyrails/models/block/**` | только для блоков, у которых **уже есть** `blockstates/<id>.json` в `main` |
| `src/main/resources/assets/snowyrails/models/item/**` | править |
| `src/main/resources/assets/snowyrails/blockstates/**` | только для **существующих** блоков (`train_*`, `hull_*`, `district_*`, `sign_*`, `prop_*`, `wall_*`, `bed_*`, `plaque_*`, `tailor_*`, `coffee_*`, `chair_*`, `table_*`, `lever_*`, `brake_*`, `gauge_*`, `speedometer*`, `firebox*`, `roof_*`, `throttle_*`, `coal_*`) |
| `src/main/resources/assets/snowyrails/lang/en_us.json` | **владелец** (красная зона, см. §4) |
| `src/main/resources/assets/snowyrails/lang/ru_ru.json` | владелец |
| `docs/TEXTURES.md` | владелец |

### Чат №2 (ветка `task/second-station`)

| Путь | Что можно |
|---|---|
| `src/main/java/**` | править и добавлять (включая `registry/*`, `block/*`, `blockentity/*`, `menu/*`, `client/screen/*`, `network/*`, `world/**`) |
| `src/main/resources/assets/snowyrails/blockstates/second_station*.json` | только файлы с префиксом `second_station` |
| `src/main/resources/assets/snowyrails/models/block/second_station*.json`, `models/item/second_station*.json` | только с префиксом `second_station` |
| `src/main/resources/assets/snowyrails/textures/block/second_station*_placeholder.png` | создать плоскую заглушку (см. §3) |
| `src/main/resources/data/snowyrails/**` | лут-таблицы, теги, `worldgen/structure*`, `worldgen/template_pool*`, `worldgen/processor_list*`, `worldgen/structure_set*`, `structures/**.nbt` |
| `src/main/resources/data/minecraft/tags/**` | править теги (biome/worldgen) |
| `tests/**` | добавлять и править проверки |
| `notes/**` | писать запросы художнику |

### Узкие исключения (действуют с 2026-12-08)

Два файла вне обычной матрицы. Исключение выдано человеком под конкретные задачи
и **не расширяется самовольно**:

| Файл | Кто | Зачем | Что именно можно |
|---|---|---|---|
| `src/main/java/com/snowyrails/client/hud/SnowyHudOverlay.java` | **чат №1** (арт) | эффект замерзания (A-09) | **только** `renderAtmosphere(...)` — альфа, цвет, порядок наложения слоёв льда. Логику холода, HUD-панели и полоски **не трогать** |
| `src/main/java/com/snowyrails/world/StationOneDistrict.java` | **чат №1** (арт) | мусор на полу станции 1 (A-10) | **только** наполнение перрона и пола декоративными блоками. Геометрию здания, лифты, крышу, освещение, `clearOccupied` **не трогать** |

Если задача упирается в другой java-файл — **не правь**, пиши человеку:
скорее всего, это работа чата №2 (B-09 и подобные).

### Оба чата не трогают (красная зона)

| Файл | Владелец |
|---|---|
| `src/main/resources/assets/snowyrails/lang/en_us.json` | **только чат №1** |
| `src/main/resources/assets/snowyrails/lang/ru_ru.json` | **только чат №1** |
| `src/main/java/com/snowyrails/registry/ModBlocks.java` | **только чат №2** |
| `src/main/java/com/snowyrails/registry/ModItems.java`, `ModBlockEntities.java`, `ModMenus.java`, `ModEntities.java`, `ModCreativeTabs.java`, `ModWorldGen.java` | **только чат №2** |
| `build.gradle` | **никто** без человека |
| `gradle.properties` (в том числе `mod_version`) | **никто** без человека — **релиз поднимает версию только человек** (см. `docs/RELEASE.md`) |
| `src/main/resources/META-INF/mods.toml` | **никто** без человека |
| `.github/workflows/build.yml` | **никто** без человека |
| `TEAM.md`, `TASKS.md`, `AGENT-BRIEF.md`, `KICKOFF.md` | **только человек** |

> Явные пункты, которые тянет за собой красная зона:
> `assets/snowyrails/textures/gui/frost_vignette*.png` — чат №1 (не «общий GUI»);
> `client/hud/SnowyHudOverlay.java` — см. узкое исключение выше, только функция виньетки;
> `world/StationBuilder.java` — **легаси, не развивать** (техрешение: дома не кодом).

Если твоя задача требует файл из красной зоны чужого владельца — **остановись** и напиши
человеку, что именно нужно и почему. Не правь. Не «временно». Не «на минутку».

## 3. Правило заглушек (код не ждёт художника)

Порядок, который развязывает руки обоим чатам:

1. **Чат №2** регистрирует блок и кладёт **плоский PNG 32×32** с именем
   `src/main/resources/assets/snowyrails/textures/block/<id>_placeholder.png`.
   Требования: RGBA, 32×32, один заливной цвет с лёгким шумом (±6 по каналам), непрозрачный.
   *32×32 — потому что в проекте это фактический стандарт: 140 из 282 PNG такой размер,
   остальные — атласы, вывески и виньетки.*
2. **Чат №2** пишет запрос: `notes/REQ-<id>.md` по шаблону из `notes/README.md`
   и строку в `chat/inbox-1.md` (ветка `chat`).
3. **Чат №1** заменяет **содержимое** файла `<id>_placeholder.png` на настоящую текстуру.
   **Имя файла и размер 32×32 не меняются.** Блок в игре сразу выглядит правильно, без правок кода.
4. Если нужен другой размер — это отдельное решение человека, а не самовольная замена.

Заглушка — это **временный** файл, но имя живёт вечно: переименование = сломанный мод.

## 4. Красная зона (сводно)

- **`lang/en_us.json`** — один владелец: **чат №1**. Чат №2 никогда не правит lang:
  он пишет нужные ключи в `notes/REQ-lang-<тема>.md`, чат №1 их **дописывает в конец файла**.
- **`ModBlocks.java` / `registry/*`** — один владелец: **чат №2**. Чат №1 не регистрирует блоки.
- **`build.gradle`, `gradle.properties`, `mods.toml`** — никто без человека (новых зависимостей не добавляем).
- **`TEAM.md`, `TASKS.md`, `AGENT-BRIEF.md`, `KICKOFF.md`** — только человек.
- **Существующие ID блоков и предметов не переименовываются и не удаляются** никем. Новые ID — только новые.

## 5. Definition of Done (для любого пуша)

Перед **каждым** пушем:

1. `./gradlew build` — **зелёный**.
2. Локальные проверки ассетов — зелёные:
   `python3 tests/test-frost-textures.py && python3 tests/test-station-one-assets.py && bash tests/test-route-math.sh`.
   (Полный `runGameTestServer` гоняет CI: он тяжёлый, локально не обязателен.)
3. Коммит — **каждые 30–40 минут** работы, даже если задача не закончена
   (сообщение вида `wip(textures): ...`). Долгих «тихих» периодов быть не должно.
4. Push — **только в свою ветку**.
5. PR — **только из своей ветки в `main`**. Никогда не мержить самому: мержит человек.
6. В `main` — **не пушить никогда**. **Релиз — не твоя работа:** версию не поднимать,
   `Run workflow` не запускать, PR не мержить. Готово к релизу — напиши человеку в отчёте
   (`docs/RELEASE.md`).

Формат сообщения коммита:

```
<тип>(<область>): <что сделано>

тип: feat | fix | art | data | ci | docs | test | wip
область: textures | models | lang | station2 | village | loot | worldgen | docs
```

Формат заголовка PR: `[chat-1] A-02 текстуры декоративных блоков` / `[chat-2] B-01 каркас станции`.
База PR — `main`. Для порядка можно указать head-ветку из своей Arena-ветки
и в описании написать целевое имя (`task/textures` / `task/second-station`).

## 6. Если интересы пересеклись

- Один и тот же файл нужен обоим → это **нарушение владения**, а не повод для спора.
  Пиши человеку, не правь.
- Файл в `main` изменился, пока ты работал → `git fetch origin && git rebase origin/main`
  в **своей** ветке, конфликты в чужих файлах не «чини» вручную — сообщи человеку.
- Не уверен, чей файл → по умолчанию **не твой**.

## 7. Переписка через файлы (`chat/`)

Ветка `chat` существует, но полагаться на неё нельзя: агент не может в неё
переключиться. **Читать и писать почту в своей ветке**, а человек/мерж переносит
её в `main`. Приоритетное чтение — из `main`:

```
git fetch origin
git show origin/main:chat/inbox-1.md    # или inbox-2.md
```

Писать — в файл `chat/inbox-*.md` **в своей ветке** (дописыванием в конец).
Если ветки разошлись и файл конфликтует при мерже — это ожидаемо, конфликт
разрешает человек: обе записи сохраняются, порядок по дате.

Старое описание (как задумывалось изначально):

- `chat/inbox-1.md` — входящие чата №1 (пишет чат №2).
- `chat/inbox-2.md` — входящие чата №2 (пишет чат №1).
- `chat/log.md` — общий журнал: кто что забрал, кто что отдал.
- `chat/release-request.md` — заявки на релиз. Агент дописывает `ГОТОВ К РЕЛИЗУ`,
  человек дописывает `РЕЛИЗ РАЗРЕШЁН`. Агент релиз не выпускает никогда.
- Только **дописывание в конец**. Никаких `--force`, никаких правок истории, никаких удалений.
- Формат записи:

```
### 2026-12-08 19:40 · chat-2 → chat-1
**Тема:** нужна текстура second_station_billiard_table
**Просьба:** заменить содержимое `second_station_billiard_table_placeholder.png`, 32×32, зелёное сукно + борта.
**Готово, когда:** файл с тем же именем и размером обновлён в `task/textures`.
```

- Чат читает свой `inbox` **в начале каждой сессии** и отмечает забранное в `chat/log.md`.

## 8. Что никогда не коммитим

- Токены, PAT, ключи, `.env`, пароли — **ни в один файл**, ни в чат, ни в PR.
- Битые/огромные промежуточные ассеты (PSD, .xcf, .blend) — только в `docs/` по согласованию с человеком.
- `build/`, `run/`, `run-data/` (уже в `.gitignore`).

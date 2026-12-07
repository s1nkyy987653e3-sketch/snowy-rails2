# Snowy Rails

Сюжетный мод про выживание на поезде в вечной зиме для **Minecraft 1.20.1 (Forge)** с последующей интеграцией **Valkyrien Skies 2**.

## Технический стек
- **Minecraft:** `1.20.1`
- **Mod Loader:** Forge `47.4.0` (совместимость: `[47,)`, рекомендуется `47.3.0–47.4.0` для Valkyrien Skies 2)
- **Java:** JDK 17
- **Mod ID:** `snowyrails`

## Текущий этап
- **Этап 1:** Базовая структура проекта, GitHub Actions CI/CD (автосборка `.jar` и публикация в **Releases** при каждом `push`), креативная вкладка **Snowy Rails** и тестовый предмет `snowyrails:test_ticket` (*Билет на поезд (Тест)*).

## Локальная сборка
```bash
./gradlew build
```
Готовый `.jar` появится в `build/libs/snowyrails-1.20.1-<version>.jar`.

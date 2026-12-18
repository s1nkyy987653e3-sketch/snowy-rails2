# REQ-second_station_wall_carpet

- Блок: `snowyrails:second_station_wall_carpet`.
- Ветка кода: `arena/ae16cf6d-snowy-rails2`.
- Текстуры: повторно используются **существующие** шесть файлов
  `textures/block/wall_carpet_<col>_<row>.png`; новый PNG не нужен. Не менять
  поездной ковёр ради деревенского блока.
- Модели: `models/block/second_station_wall_carpet_<col>_<row>.json`;
  blockstate: `blockstates/second_station_wall_carpet.json`.
- Пропорции/форма: настенный ковёр 3×2 из тонких плиток, без зелёной обшивки
  поезда. `row=0` — нижний ряд, `row=1` — верхний; `col=0..2` — слева направо.
- Просьба: проверить стыки, ориентацию и читаемость повторно использованного
  советского орнамента в доме; отдельная перерисовка не обязательна.
- Приоритет: обычный.
- Готово, когда: согласована ориентация и `python3 tests/test-station-two-assets.py`
  проходит; сборка CI зелёная.
- Проверит в игре: человек.

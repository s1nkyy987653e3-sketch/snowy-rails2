# 0.46.7 — управление и доступ к грузу

Пакет объединяет накопленные после0.46.6 исправления; предыдущие2серверных
прогона управления/transformreach описаны в [рабочих заметках](TRAIN-CONTROL-ACCESS.md).

## Изменения

1. Общий TrainControlAccess для игровых действий: живой не удалённый игрок в
 нужном уровне, не spectator/incapacitated, точная сохранённая позиция штатного
 control, loadedcurrentblock, finiteShipInteractionReach. Проверка в applyScroll,
 turnKey и fireboxuse. Служебные/adminsetterы отдельно, формат пакетов не менялся.
 Чужой поставленный рычаг не меняет общие настройки существующего поезда.
2. applyScroll перечитывает текущий BlockState: staleсостояние не перезаписывает
 чужой replacement или новое направление рычага. Deltaнормализован до1шага.
3. ShipInteractionReach больше не подменяет localHeight радиоцентром0.35при
 обращении к VStransform. Обе ветки используют одинаковую точку. Invalidinputs
 отвергаются до lookup. Прямой shipyardseatпуть сохранён.
4. setStackInSlotавтоматического handler копирует входящий ItemStack: вызывающий
 код больше не сохраняет переданную ссылку на содержимое слота. Это согласовано
 с уже существовавшим copy в insertItem. КонтрактgetStackInSlotне менялся;
 стороннему коду по-прежнему нельзя мутировать возвращаемый им стек напрямую.
5. Электрический lockне добавлялся к обычным ящикам и ручным верстакам.
 Engineoffне должен отнимать ручной доступ. Блокировки mansion/survivor,
 livecontainer/generationguardсохранены.

##19новых обязательных Forge-тестов относительно0.46.6

-7управления: exactsavedlever/foreignlever/no-train, distance/directentry,
 dead/spectator/replacement, livefacing/normaliseddelta, safeignition,
 movedanchor/NBT, freezeallcontrols/refuel, distant/nearbyrefuel без автостарта.
-7transform/menu: реальный reflectionadapterс requestedheight/7mграницей,
 moving/oldposition/missing/throw/NaN/Infinity, invalidinputsбез lookup,
 directseat, настоящий packetapplyи savedanchor, workbenchowner/block,
 unloadedsourceбез загрузки чанка. Матрица синтетическая, translation-based.
-5cargo: настоящий container menu/BEдоступ с изменением transform и сохранностью
 именованного груза; прямой settersstackownership/NBT; смена BEв той же позиции
 отзывает старые menu/handler; freeze/death/spectatorсохраняют груз; engineoff
 не мешает manualstorage/workbench и не запускает двигатель.

Тестовый codeне входит в productionJAR. Нормальный engineoffдоступ проверяется
на unlockedобычном ящике, а не отменяет mansion/survivorзамки. NBTroundtripне
полный restartJVM. Меню проверяют stillValid, а не реальный GUIклиента.

## Результат проверки

Локальный quick-check зелёный;3Java-набора локально пропущены без JDK, полный
прогонCI выполнен:

- [CI49925634275](https://github.com/s1nkyy987653e3-sketch/snowy-rails2/actions/runs/49925634275): **success**.
- Исходный коммит `2d00bbf34e66126cc9670b28e8a0b2230e0857fb`.
- Java17/build, полный набор228зарегистрированных Forge-тестов, обязательные
 маркеры всех19новых, standaloneJVMпроверки, строгая проверкаJAR и публикация.
 Итоговый полный прогон прошёл с первой попытки. Промежуточный7c1462aотменён
 после отправки итогового пакета и не объявлялся успехом.
- [Релизv0.46.7-build.434-2d00bbf](https://github.com/s1nkyy987653e3-sketch/snowy-rails2/releases/tag/v0.46.7-build.434-2d00bbf).
- JAR`snowyrails-1.20.1-0.46.7.jar`: **13,001,942байт**.
- SHA-256: `7793e4d16a5a7d7130db024a906604647fc355d5e27b7bd7280cfc011d8a0005`.
 АннотацияCI совпала с GitHubassetdigest. Это не подпись и не повторная локальная
 загрузка. Ровно3актива: JAR, `.sha256`, `.build.json`.
- Защищённый экспорт дома, ассеты/рецепты/сетевой формат/wrapperне менялись.


## Открытые ограничения

Нет установленного настоящего VS2/графического клиента, реальной поездки с
пассажиром, живого кооператива или полной матрицы VS2/Kotlin/шейдеров. Тесты
проверяют серверные pathsи reflectiveadapterна синтетических объектах, не
физическую устойчивость и GUIсети. Непрерывное survivalпрохождение не выполнено.

Перед установкой — полный бэкап, одинаковый JARна сервере и клиентах.
Ручной checkна копии мира: короткая поездка, управление у ключа/рычагов/топки,
открытый груз/верстак при перемещении, отход от поезда, engineoffдоступ,
перезапуск и сохранность именованного груза.1.0не объявляется.

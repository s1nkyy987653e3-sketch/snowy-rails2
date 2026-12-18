# Безопасная загрузка и удаление поезда после0.46.8

## Изменения

- Сохранённая скорость проверялась только на finite;1e100проходило до движения.
 Теперь legalrange[-4,14]задаёт TrainMotion.validSpeed. Loadневалидной скорости
 паркует speed0/throttle0/brakeon, помечает SavedDataдля записи. Fuel/engine/
 cooling/identity/cat/позиция сохраняются, RouteSavedDataне затрагивается.
 Live.setCurrentSpeedи controllerstepтакже не принимают невозможные скорости.
 Это предел заданной скорости контроллера, не ограничение внешней скорости VS2.
- Статическое удаление доверяло любым savedbounds, включая огромный/inverted/
 overflowдиапазон. Теперь preflightограничивает размеры32×32×128, координаты
 миром/высотой и близостью к savedorigin; repairanchorрельсов тоже проверяется.
 Это щедрее штатного blueprint7×8×58, но не поддержка произвольных мегапоездов.
 Невалидная геометрия не чинится угадыванием: операция отклоняется до sideeffects.
 Saveddataостаётся для восстановления из бэкапа/ручной диагностики.
- SavedVSshipбез availablebridgeне считается статичным: удаление/пересоздание
 отказывается. Admincommandsвозвращают причину отказа. Реальные VSdeletefailure/
 transactionrollbackне решены этим guard.

##6новых обязательных Forge-тестов

- NaN/±Infinity/±DoubleMAX/немного выше14илиниже-4: load→safecontrols,
 повторный NBTroundtrip, intactfuel/cat/identity/cooling/position/route.
- Legal[-4..14]roundtripс controls, liveinvalidsetter, productionstepи1000шагов
 разгона/реверса в допустимом диапазоне.
- Реальные removeExistingTrainи spawnTrainна corruptINT_MIN..INT_MAXbounds:
 refusalдо изменения сохранения и loadedcargoBE/содержимого.
- Preflightvalidblueprint, inverted/oversized/remote/out-of-worldbounds,
 no-trainневмешательство.
- Реальный removeExistingTrainодноблочной staticfixtureдопустим; сохранение
 очищено и блок удалён. Fixtureне проверяет полный blueprintdespawn.
- VSid42при unavailablebridge: реальное removalотклонено, saveне изменён.

Локальный quick-checkзелёный;3Java-набора локально пропущены безJDK.
Итоговый [CI49965297451](https://github.com/s1nkyy987653e3-sketch/snowy-rails2/actions/runs/49965297451)
на `fe7d15909fc788c63d3e47d2ad276dd75ad85da8`: **success**.
Java17/build, полный набор242зарегистрированных Forge-тестов, обязательные
маркеры6новых и строгая проверкаJARпрошли. Промежуточные прогоны отменялись
после новых коммитов, не объявлялись успехом. Новый релиз пока
не публиковался, опубликованная версия0.46.8. Не выполнены настоящая VS2поездка,
полный процессный restart, полное survivalпрохождение. NBTroundtripне restart.

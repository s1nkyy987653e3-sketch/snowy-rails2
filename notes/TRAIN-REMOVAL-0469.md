# 0.46.9 — безопасный отказ удаления и пересоздания

Пакет включает ранее зелёную [защиту save](TRAIN-SAVE-SAFETY.md) после0.46.8
и ещё10связанных removal/placement/passengerпроверок.

## Продовые изменения

1. TrainMotion.validSpeedограничивает командную скорость[-4,14]. Невалидный
 loadпаркует speed/throttle/brakeи сохраняет остальные данные; live setters/
 motionstepне пропускают невозможное конечное значение. Это не ограничитель
 внешней физической скорости VS2. RouteSavedDataне сбрасывается.
2. Staticremovalпроверяет ограниченный размер32×32×128, world/buildlimits,
 близость к originи repairanchorрельсов; весь footprintдолжен быть FULLloaded.
 Отказ до высадки/media/block/cat/savechanges, без принудительной загрузки.
 Операция не пытается угадать правильные повреждённые границы.
3. SavedVSshipпри unavailablebridgeили unresolvedlookupне превращается в
 статическую очистку. Missinglookupне доказывает отсутствие корабля.
4. deleteShipвозвращает APIack: noAPI/false/exception→false. Совместимый fallback
 выбирается по типам аргументов; после начала внешнего вызова другой deletepath
 не пробуется. Успехinvokeне означает завершение асинхронной физики.
5. Faileddeleteне вызывает clearTrain/удаление кота: сохраняются id/fuel/engine/
 catиroute, speed/throttle0/brakeon. Команда тяги снимается, staticзапрашивается;
 до вызова уже могли произойти dismount/mediaoff. **Это не rollback.** Если
 внешнее удаление успело случиться и затем бросило исключение, запись сохранена
 как неопределённое состояние; следующий missinglookupне считается успехом.
6. Placementinitialtrack/blueprintпроверяется longарифметикой до удаления старого
 train/route. Customsnowypresetпо-прежнему нормализует запрос к штатному0/ground/0.
 Out-of-world/height/overflow/другое измерениеотклоняются. Deployerиadmincommands
 показывают отказ; команды не сообщают успех после runtimeотказа.
7. Staticremovalбольше не запускает layTrackSegmentс worldgen/decorations.
 Существующие BaseRailBlockв колее на railYсохраняют type/shape/state. Только
 пустые клетки над gravel/sleeperв loadedchunksвосстанавливаются общим
 repairLoadedRails. Пользовательские beds/окружение не перестраиваются.
 Само removeпо-прежнему разрушает содержимое удаляемого кузова по назначению.
8. Dismountтолько принадлежащих seat: matchingVSidили staticanchorв savedbounds.
 Совпадение shipId=-1не делает все worldchairsсобственностью статического поезда.

##16новых обязательных Forge-тестов относительно0.46.8

Шесть save/removalguardпроверок описаны в TRAIN-SAVE-SAFETY.md.
Ещё10:

- FailVSdelete→retainedcat/save/fuel/route, parkedcontrols, один вызов;
 acknowledgedretry→clearTrain/catremoved.
- Missinglookupотказывается до save/catchangesи до deleteAPI.
- Booleanfalseне разрешает spawnTrainудалить/перестроить маршрут.
- Exceptionпосле externalmutationне повторяет вызов и не забывает save;
 повторный missinglookupтакже отказывает.
- Assembler24flags/false/exception/ackбез fallbackповтора.
- InvalidplacementINTlimits/buildheightне вызывает deleteи не трогает прошлыйsave.
- Unloadedstaticfootprintне грузится и не забывается.
- Существующие poweredrail/state/custombedсохраняются; штатныйrailgapлечится;
 внешнееgoldshoulderне превращается в новую насыпь.
- Настоящий staticremoveс двумя registeredFakePlayersна chairs: ownedснимается,
 outsideостаётся сидеть и его кресло не удаляется.
- Seatownershipпо VSid, отказforeignid/VSseatдляstatic, сохранённый staticanchor
 послеNBTи вне зависимости от runtimeпозиции entity.

Старая mediaremovalfixtureобновлена: syntheticlookupдаёт объект и явный ack,
а не ложно принимает missinglookupза успешное удаление.

## Проверка

Локальный quick-checkзелёный;3Java-набора локально пропущены безJDK.
Полный результат итоговогоCIи публикации будет записан после прогона.

## Открытые ограничения

Нет настоящего установленного VS2, клиента/пассажирской поездки/сетевого coop,
реального VSdeletecompletionили полного restartJVM. Assembler/worlddeleteAPI
синтетические. Staticfixtureне полный blueprintdespawn. Серверные операции
не атомарны между save/world/VS; отказ после частичного внешнего sideeffect
не может гарантировать откат. Автоматическое забывание missingidне добавлялось.
Поддержка произвольного megatrainразмера не заявляется.

Перед обновлением — полный бэкап и одинаковыйJARклиентов/сервера. Не удаляйте
рабочий поезд ради обновления.1.0не объявляется.

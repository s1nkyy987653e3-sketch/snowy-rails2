# 0.46.8 — завершение медиасессий и запоздавший крафт

## Изменения после0.46.7

1. TrainBuilder.removeExistingTrain раньше глобально останавливал радио
 измерения, но общей TVcleanupне имел. Теперь перед удалением вызываются
 ServerRadioManager.stopTrain/ServerTvManager.stopTrain: только runtimeentries
 внутри TrainPower.aboard. Loadedблоки гасятся; unloadedruntimeentryудаляется
 без загрузки чанка. Внешние устройства остаются. Глобальный stopAllсохранён
 для других lifecycleопераций, но не вызывается удалением поезда.
2. TrainPower.sync раньше прекращал воспроизведение лишь при обходе loaded
 блоков. Unloadedentriesмогли оставаться в ACTIVEпосле остановки, а при новом
 включении engineполучить прежние условия для replay. Теперь off-stateснимает
 обе runtimeсистемы независимо от loadedchunksдо визуального обхода. Повторная
 syncчинит устаревшее off-stateсостояние; nofuel/on-saveтакже не running.
3. Изменений формата сохранений/пакетов/рецептов нет. Ключ/топливо/рычаги и
1200tickcoolingне переопределяются cleanup. Poweredобычная syncне прерывает
 playback. Нет поезда — нет права на очистку чужих устройств.

##8новых обязательных Forge-тестов

Первые4описаны в [рабочих заметках](MENU-MEDIA-LIFECYCLE.md):

- CraftRecipeC2SPacket.executeпосле смены syntheticshiptransform: никаких
 изменений inventory/progression; возвращение к актуальному месту крафтит
 реальный4batchammo_bullet. Не самодельная копия арифметики рецепта.
- Freezeи закрытие меню отвергают запоздалый craft; восстановление допуска
 снова позволяет craft. Клиентская очередь/GUIне воспроизводились.
- Настоящие radio/TVhandleAction→engineoff→delayedplay→engineon→freshplay:
 нет restart/replayбез нового допустимого запроса, runtime/LITсоответствуют.
- Ограниченная traincleanupне трогает outsideисточники; реальный removeExisting
 с syntheticVSlookupбез корабля удаляет unloadedentriesи savedtrainбез chunkload.

Ещё4проверки TrainPower.sync/setEngineс заранее заполненными runtimeреестрами:

- Shutdownнезагруженного источника удаляет только ownedradio/TV, не грузит
 source/outsideчанки; cooling1200, повторный engineonне воскрешает playback.
- Off-stateNBTroundtrip+syncчинит staleentries;10повторов не меняют save;
 повторно внедрённая staleentryснимается следующей sync.
- LegacyengineOnприcoal0: syncснимает playback, не переписывая engine/fuelполя.
- Runningperiodicsyncи no-trainничего не удаляют и не загружают дальний source.

## Результаты

Локальный quick-check зелёный;3Java-набора локально пропущены без JDK.
- Итоговый [CI49931737145](https://github.com/s1nkyy987653e3-sketch/snowy-rails2/actions/runs/49931737145): **success**.
- Исходный коммит: `11b836ed815f415a52397b453a606be75a5f03a6`.
- Java17/build, полный набор236зарегистрированных Forge-тестов, обязательные
 маркеры8новых, standaloneJVMпроверки, строгая проверкаJAR/публикация прошли.
 Итоговый полный прогон прошёл с первой попытки. Промежуточный4dac25cотменён
 после отправки окончательного пакета, не объявлялся успехом.
- [Релизv0.46.8-build.441-11b836e](https://github.com/s1nkyy987653e3-sketch/snowy-rails2/releases/tag/v0.46.8-build.441-11b836e).
- JAR`snowyrails-1.20.1-0.46.8.jar`: **13,002,404байт**.
- SHA-256: `152c5839b6ad3a33347bd9efbc4da4dd147fe2ed1e8dd035e6211ba230a68426`.
 АннотацияCI совпала с GitHubassetdigest, не подпись/повторная локальная загрузка.
 Ровно3актива: JAR, `.sha256`, `.build.json`.
- Защищённый экспорт дома, ресурсы/рецепты/сетевой формат/wrapperне менялись.


## Граница доказательств

Нет установленного настоящего VS2, графического клиента, кооператива, runtime
декодирования MP4/Vorbis/OpenAL. Фиктивное filenameне означает воспроизведение.
ACTIVEseedчерез testreflectionпроверяет серверную очистку, а не восстановление
реального аудиопотока. NBTroundtripне полный JVMrestart; удаление отсутствующего
syntheticshipне доказывает реальный VSdelete. Нет непрерывного survivalрейса.

Рекомендуется полный бэкап и одинаковый JARна сервере и клиентах. Проверка на
копии мира: включить радио/ТВпоезда и отдельное внешнее устройство; выключить
ключ; вновь включить — поездные mediaне должны сами возобновиться. Проверить
сохранение/перезапуск. Не удалять рабочий поезд ради теста.1.0не объявляется.

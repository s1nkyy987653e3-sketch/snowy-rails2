# Меню и завершение медиасессий после0.46.7

## Изменение

Удаление поезда раньше вызывало глобальный stopAllрадио измерения, но не
аналогичную очисткуTV. BlockonRemoveмог помогать при обычном разрушении,
однако полагаться на него при VSdeleteнельзя. Теперь до удаления корабля
обе системы снимают только runtimeentriesв shipyardграницах TrainPower.aboard.
Loadedисточники гасятся, unloadedentriesудаляются без forcechunkload.
Внешние радио/TVне затрагиваются. Глобальный stopAllдля lifecycleпо-прежнему
сохранён, но TrainBuilderего больше не вызывает.

##4обязательных новых Forge-теста

- Реальный CraftRecipeC2SPacket.execute после движения synthetictransform:
 latepacketне меняет inventory/progression; возвращение к текущей позиции
 допускает4craftbatchпо реальному рецептуammo_bullet.
- Freezeи закрытие menu: запоздавший executeне меняет инвентарь; восстановленный
 допустимый menu снова крафтит. Это не сетевой GUIтест.
- Реальные Radio/TVhandleAction → TrainPower.setEngineoff → delayedrestart:
 runtime/LITвыключены, delayedactionне включает; ignitiononне replayит сам,
 свежий playerrequestвключает. ФайлTVфиктивный: декодирования/клиента нет.
- Радио/TVcleanupна loadedисточниках не трогает outsideисточники. Затем реальный
 TrainBuilder.removeExistingTrainна syntheticVSlookupс отсутствующим кораблём
 убирает unloadedownedruntimeentriesи очищает saveбез загрузки дальнего чанка.
 Отсутствующий syntheticshipне подтверждает настоящий VSdelete.

Итоговый [CI49927987697](https://github.com/s1nkyy987653e3-sketch/snowy-rails2/actions/runs/49927987697)
на `96b2463fb6db7c803ca55e5ca01b6c76354490f6`: **success**.
Java17/build, полный набор232зарегистрированных Forge-тестов, обязательные
маркеры4новых и строгая проверкаJAR прошли. Локальный quick-checkзелёный;
3Java-набора локально пропущены без JDK, вCIпрошли. Промежуточный80f1c34
отменён после исправления порядка аргументов syntheticTVactionв тесте,
он не объявлялся успешным. Новый релиз не публиковался.

Версия опубликованного
релиза пока0.46.7; новые изменения ещё не в releaseJAR. Нет настоящего VS2,
клиента/кооператива, runtimeвидео/аудиодекодирования или полногоJVMrestart.

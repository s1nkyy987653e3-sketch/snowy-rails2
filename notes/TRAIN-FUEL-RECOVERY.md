# 0.46.10 — восстановление топлива и отсутствующий VS runtime

Пакет0.46.10после опубликованного0.46.9. Девять новых Forgeтестов.
Итоговый releaseпрогон будет указан ниже; ранниеCIотносятся к исходным изменениям.

## Найдено и изменено

- Savedship с shipId>=0 и unavailableVSbridge раньше попадал в staticfallback:
  speedобнулялся, но двигатель расходовал уголь, routeинициализировался и мог
  стримить мир. Теперь ранний возврат до burn/route/audio/tether, как при
  missing/invalidshiplookup. Сохраняются engine/throttle/brake/fuel/id/progress,
  командная скорость0. Это pause, не удаление и не ремонт зависимостей.
- Нулевой уголь по-прежнему обрабатывается **до** pause: двигатель выключается,
  throttle0/brakeon, запускается охлаждение. Дозаправка сама не включает ключ.
- Lowfuelwarning ранее дополнительно зависел от двух глобальных флагов.
  Они могли пережить пересоздание и подавить предупреждение следующего поезда.
  Само пересечение `previous>threshold && next<=threshold` уже исключает спам.
  Флаги убраны: ниже порога повторов нет, новый спуск через порог предупреждает.

## Четыре новых обязательных Forge GameTest

1.100реальных вызовов onLevelTickс зарегистрированным FakePlayerи выключенным
 bridge: fuel5000сохраняется, speed0, controls/engineсохраняются, routeне
 инициализируется, trackне растёт, NBT-roundtripсохраняетid/fuel/progress.
2. Пустой fireboxвыключает двигатель до missingbridgepause, паркуетcontrols,
 сохраняет1200tickcoolingdeadline, не инициализируетroute.
3. Последний уголь сгорает в реальном tick4idlephaseстатического поезда:
 shutdown/outofcoalnotification, cooling; настоящий loadfuelне перезапускает
 двигатель, следующий tickне расходует новыйуголь, explicitkeyonбезопасен.
4. Реальные сообщения к FakePlayer: одинwarningна первом пересечении каждого
 порога, отсутствиеповтораниже; replacementTrainSavedDataпослеNBTполучает
 собственное предупреждение при новом пересечении без resetRuntimeState.

## Проверка

Локальный quick-checkзелёный,3JavaнабораSKIPбезлокальногоJDK.
[CI49975887745](https://github.com/s1nkyy987653e3-sketch/snowy-rails2/actions/runs/49975887745)
на `969b7f50a03ebd893556d5e48d8116ac2fd927c1` завершился **success**:
BuildmodJAR, headlessForge, VerifybuiltJARи workflowartifact—success;
PublishGitHubRelease—skipped, как и требуется для проверки без выпуска.
В testsource256GameTestаннотаций (252предыдущих +4новых), все четыре новых
passmarkersобязательны для зелёного шага. Это не256клиентских сценариев.
Контрольная сумма testbuildиз CIannotation:
`3a166e079c52db1a63c845a1cac135a913cacf84e1205a039d97cca4705b50c7`.
Он не является опубликованным JAR0.46.9; latestreleaseне заменялся.

## Границы

Не проверены настоящий VS2, физическая остановка при пропаже его runtime,
клиентская доставка actionbar, multiplayerи полный JVMrestart. Вызовы100ticks
синхронные, это не измерение TPS/реальноговремени. NBT-roundtripне рестарт.
Состояние fuel/controlсохраняется при missingbridgeтакжекакпри missinglookup:
восстановление зависимостей может возобновить ранее заданную тягу. Это не
принудительный сброс ключа или throttle. Statictrainпродолжает существовавшую
логику котла; стоимость топливных режимов не менялась.

## Следующий связанный блок: runtime cleanup и реальные загруженные приборы

При unavailablebridgeстарый clearPhysTarget/releaseLevelне вызывал даже
сохранившийся dimensionresolver. Поэтому старый listenerмог до expiryкоманды
продолжать подавать силу, а unloadне отсоединял его registryentry. Теперь
cleanupпробует cachedresolverвне зависимости от available; создание новых
команд/регистрация по-прежнему требуют available. Если resolverотсутствует
или бросает исключение, cleanupостаётся no-opдля неизвестногоdimension:
не добавлялось стирание чужих миров или угадывание VSdimensionпо vanillaid.

Пять новых обязательных Forgeпроверок поверх256:

- clearпри unavailableотзывает ownedtargetи callbackбольше не подаётforce;
  foreigndimensionне стирается, свежая команда после recoveryработает.
- unloadпри unavailableснимает registryentry/target; старый proxyне работает,
  восстановленная регистрация требует новой команды, а не наследует старую.
- Последний уголь в реальном tickвыключает загруженные лампу/фару/углемер/
  топку/ключ, включая POWEREDлампы; внешняя фара сохраняется. Explicitrestart
  включает приборы при throttle0/brakeon.
- То же выключение загруженных приборов для пустого savedVSshipбезbridge,
  то есть ранний pauseне обходит shutdown.
- Реальный onLevelTickпоследовательно проходит missingbridge→missinglookup→
  resolvedship. Только восстановление обоих условий разрешает новый teleport,
  ускорение от0, нормальный phase4fuelburnи acknowledgedjourneyprogress.
  ПредыдущийphysTargetснимается ещё при первом unavailabletick.

Полный [CI49977647210](https://github.com/s1nkyy987653e3-sketch/snowy-rails2/actions/runs/49977647210)
на `680f12244d0f52a5349fcf9575952605a7ca71e5` завершился **success**:
build, Forgeс обязательными markersи JARverification. В исходниках261GameTest
(252в0.46.9 +9). Releaseне публиковался; следующий releaseпрогон проверяет
ту же productionлогику и тесты с новой версией/документацией. Это синтетические VSAPIи
загруженные серверные блоки, не установленный VS2или клиентская поездка.
Внешний уже начавшийся forcecallпо-прежнему невозможно отозвать задним числом.

## Опубликованный итог0.46.10

[Финальный CI49978659389](https://github.com/s1nkyy987653e3-sketch/snowy-rails2/actions/runs/49978659389) — **success**: сборка, headless Forge, проверка JAR и публикация.
Исходный коммит: `015366a8ff93f276186b18b1b33d2b1441466c9d`.
В наборе261GameTest-аннотация, включая9новых обязательных тестов относительно0.46.9.

[Релиз v0.46.10-build.464-015366a](https://github.com/s1nkyy987653e3-sketch/snowy-rails2/releases/tag/v0.46.10-build.464-015366a).
JAR: `snowyrails-1.20.1-0.46.10.jar`, **13,004,427байт**.
SHA-256: `f0cccdf120ddba10989eda845033323ee5d496de994cba8f5f663f004c8b1b13`.
CI annotation совпала с GitHub asset digest. Это сверка метаданных, а не независимое
скачивание или криптографическая подпись. Проверено наличие ровно трёх assets:
JAR, `.sha256` и `.build.json`.

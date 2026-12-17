# Восстановление топлива и отсутствующий VS runtime после 0.46.9

Изменения пока не включены в опубликованный JAR0.46.9. Версия не повышена.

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

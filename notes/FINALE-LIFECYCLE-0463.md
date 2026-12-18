# 0.46.3 — accepted death → actual player arrival → saved finale

## Найденные дефекты и production-правки

YetiBossEntity.Handler.onDeath исполнял handleDeath из LivingDeathEvent ещё до
принятия смерти Minecraft. Другой обработчик с более поздним приоритетом мог
отменить событие, когда маршрут уже получил победу, стена исчезла и boss bar снят.
Прежний fallback после super.die проверял isDeadOrDying (health<=0), что также
не отличало отмену события без мгновенного восстановления здоровья.

Зачёт теперь выполняется только после super.die по vanilla committed `dead` flag.
Публичный read-only hasAcceptedDeath не меняет здоровье; handleDeath отвергает
непринятую смерть/чужой level. Снятие boss bar происходит также только после принятия.
Никаких изменений урона/AI/боеприпасов/здоровья/лут-таблиц/сложности. Обычный,
не маршрутный йети не даёт победу. onGuardianDefeated идемпотентен и на уровне
маршрута: дополнительный страж не повторяет эффекты уже сохранённой победы.

CampaignCompletion.tryCompleteLoadedArrival выделяет существующий production-путь
из периодического события. Сам event сохраняет phase/overworld/20-tick gate.
Решение по-прежнему читает реальных level.players(), прогресс и RouteSavedData,
а не принимает готовое булево «игрок прибыл». Метод делает ту же once-only запись
и те же сообщения; никаких новых пакетов/наград/телепортов/блокировок ввода/чанков.
Это выделение для интеграционного теста, не новая альтернативная система финала.

## Восемь новых Forge GameTests

1. Поздняя LOWEST-отмена настоящего lethal hurt с восстановлением здоровья:
   нет победы, физическая стена остаётся, boss bar сохраняет наблюдателя.
2. Отмена смерти с health=0: isDeadOrDying=true, accepted=false, fallback не даёт победу.
3. Настоящий принятый lethal hurt: победа → cleanup старого завала/рельс → NBT reload;
   никакого повторного обязательного босса/dirty-записи от повторного death hook.
4. Живой страж и принятая смерть обычного йети не открывают финал.
5. Уже выигранный маршрут не повторяет victory-handler от нового стража.
6. Реальный зарегистрированный level-player: unbuilt/undefeated/stage2/spectator/
   health0/outside/above отвергаются, живой внутри на stage3 принимается once-only.
7. Два level-player, один внутри/другой снаружи → общий финал → NBT route/progress
   reload → тот же SyncJourney snapshot → второй товарищ не повторяет завершение.
8. Удалённое помеченное депо без прибывших: никакого FULL-чанка/зачёта.

Cancel-listener зарегистрирован только вокруг синхронного hurt и снимается finally;
временные level-player, боссы и saved-data fixtures также снимаются/восстанавливаются.
Это Forge FakePlayer с no-op соединением, а не сетевой клиент/кооперативная сессия.

## Продолжение уже существующего generated-depot test

Не строит второе гигантское депо: использует реальное StationBuilder.buildCampaignStation4
из depotApproachPreservesWiresAndTrainClearance. BlockWalkProbe проверяет путь от
точки уже внутри штатного расчищенного портала (x0,y1,z-48) до arrival-area центра.
Сохраняется прежняя синтетическая terrace/cleared-railway fixture; внешний подход
z<-48/путь от поезда этим не проверяются.

Зарегистрированный survival FakePlayer сначала снаружи; stage3/реальные warm-boxes
получены fixture. One-HP неподвижный guardian получает настоящий lethal hurt
(не прямой вызов victory-hook и НЕ сыгранный бой), затем внешний игрок всё ещё
не завершает маршрут. Позиция игрока назначается в конец collision-witness:
настоящий WarmthDetector находит тепло,30реальных cold-tick восстанавливают30тиков
шкалы, production-arrival записывает финал. NBT route/progress reload сохраняет
completed snapshot и не повторяет завершение. Отдельный обязательный CI-marker
`generatedDepotWalkHeatAcceptedDeathAndArrival`.

## Что остаётся открытым

Нет client launch/render, фактической ходьбы/поездки VS2/сыгранного боя, сетевых
доставок сообщений/звука, FPS/TPS, полного перезапуска мира/JVM или crash-atomic
сохранения разных файлов. Lethal hurt genericKill/one-HP — проверка жизненного цикла,
не баланс и не гарантия победы оружием. Прогресс stage3 задан fixture; прежняя
ресурсная цепочка проверяет крафт отдельно. Ручные P0/P1 не объявляются закрытыми.

Опубликован `v0.46.3-build.409-a19272d`; CI49736568321успешен с первого
полного прогона:170Forge-тестов, Java17/сборка, standaloneJVM, строгая проверкаJAR
и публикация. Все8новых тестов и generated-depot continuation обязательны в marker-gate.
Annotation: `generatedFinale portalPath=reachable warmth=realColdTicks lethalHit=accepted
arrival=actualLevelPlayer reload=preserved noDriveOrFight=true`.
JAR12,988,595байт; SHA-256 `e92d6478e3b7a83cc49185310800c4b20d1b0ba9150602981a6cb3d7447ef24d`
совпал с GitHubassetdigest; ровно3ожидаемых asset JAR/.sha256/.build.json.
Это сверка digestAPI против CI, не локальная повторная загрузка или клиентская приёмка.

Основание lifecycle-проверки: Forge1.20.1патч LivingEntity.die возвращается до
vanilla death-commit, если ForgeHooks.onLivingDeath отменил событие:
https://github.com/MinecraftForge/MinecraftForge/blob/1.20.1/patches/minecraft/net/minecraft/world/entity/LivingEntity.java.patch
Регрессии проверяют это на фактическом Forge47.4.0, не только чтением патча.

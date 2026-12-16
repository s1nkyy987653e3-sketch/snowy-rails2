# Проверка полномочий управления поездом

Продолжение после0.46.6; версия релиза пока не изменялась.

Найдено: LeverScrollC2SPacket проверял расстояние/тип блока, но не штатную
позицию рычага сохранённого поезда. Другой доступный рычаг мог менять общий
throttle/brake. Прямые applyScroll не проверяли допуск самостоятельно и могли
записать старое BlockState поверх актуального. turnKey проверял штатную позицию,
но не имел полного собственного live-player/reach/incapacitation допуска.

TrainControlAccess проверяет игрока/уровень/alive/removed/spectator/incapacitation,
наличие поезда, точный текущий local→ship anchor, загруженный текущий блок и
существующий ShipInteractionReach. Проверки стоят у мутирующих applyScroll,
turnKey и firebox use. Служебный TrainPower.setEngine/admin setters не ограничены
игровым reach. Рычаг перечитывает текущий state; delta нормализуется до одного шага.
Формат сетевого пакета не менялся.

Семь новых обязательных Forge-тестов: штатные/чужие рычаги; удалённый поезд;
прямой вызов издалека, dead/spectator, replacement block; старая facing и
огромный/нулевой delta; ключ distance/dead/spectator/missingblock и штатный старт;
перенос savedanchor/NBT; freeze всех управляющих действий; firebox distance и
реальное расходование одного угля без автостарта.

Текущие проверки reach повторно используют существующий ship-transform helper;
новая ручная поездка/клиент/VS2 здесь не выполнены. NBTroundtrip не является
перезапуском JVM. Итоговый [CI49901478776](https://github.com/s1nkyy987653e3-sketch/snowy-rails2/actions/runs/49901478776)
на коммите `a52f10658bc604f01b7987afab70ea6bf098f99a`: **success**.
Java17/build, полный набор216зарегистрированных Forge-тестов, обязательные
маркеры7новых и строгая проверка JAR прошли. Локальный quick-check зелёный;
3Java-набора локально пропущены без JDK, вCIпрошли.
Новый релиз намеренно не публиковался; latest остаётся0.46.6. Artifactсборки
ветки не следует путать с опубликованным релизом. Ресурсы/рецепты/сетевой формат
и защищённый экспорт дома не менялись.

## Продолжение: transform reach

Найдено расхождение: direct-путь использовал localHeight, а transformed-путь
всегда вызывал radio-centre0.35. Теперь positionToWorld получает ровно ту же
точку, что direct-path; non-finiteheight/limitи nullотвергаются до VSlookup.
Поведение прямого shipyardseat-доступа сохранено.

Семь дополнительных Forge-тестов вызывают настоящий reflection-path адаптера
на синтетической Matrix4d: requestedheight/граница7м, движение/старое место,
исчезновение/throw/NaN/Infinitytransform, invalidinputsбез lookup, directseat,
настоящий packetapplyс savedanchor, настоящий workbenchstillValidс owner/block,
unloadedsourceбез transformlookupили загрузки чанка. Это не установленный VS2,
не реальная поездка и не клиентская проверка. Итоговый [CI49905311580](https://github.com/s1nkyy987653e3-sketch/snowy-rails2/actions/runs/49905311580)
на коммите `2c3dcdb9510c63481df6469bc7e91b99a86a7090`: **success**.
СборкаJava17, полный набор223зарегистрированных Forge-тестов, обязательные
маркеры7новых transformтестов и проверкаJAR прошли. Промежуточный прогон
5e9c77bотменён после нового коммита; он не назван успехом.
Локальный quick-check зелёный;3Java-набора без локального JDKпроверены вCI.
Релиз0.46.6не изменялся. Нет новой клиентской/реальной VS2проверки.

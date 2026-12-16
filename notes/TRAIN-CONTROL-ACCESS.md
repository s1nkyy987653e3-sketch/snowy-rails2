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
перезапуском JVM. Результат полного CI записывается после его завершения.

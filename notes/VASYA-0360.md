# 0.36.0 — Вася, alien merchant in station3 «Шестёрочка»

Reference image71: pale green alien, huge glossy dark eyes, black expedition
anorak/hood and trousers with chest/sleeve patches. Original geometry/texture,
no copied photo pixels. Custom PlayerModel subclass, stepped alien jaw/forehead,
raised eye sockets/tilted black eyes/highlights, nostrils/lip, hood shell/piping,
drawstrings/aglets, collar/zip/pull, raised chest pocket/flap/expedition patch,
Norwegian flag, arm badges, elbow/cuff/fabric folds, gloves, cargo pockets, knee
panels, boots/soles/laces. Approximately150individual cuboids with articulated
humanoid bones, 2048px original woven atlas,256logical UVsize. No changes to other
survivor models/skins; renderer chooses Vasya only from synchronized identity.

Synced+saved boolean Vasya, only station-trader role enables custom appearance.
Visible name «Вася». Existing ordinary trader interaction/menu/catalogue and
invulnerability/no-collision/no-AI behavior preserved. Entity network data changed:
protocol24, update BOTH server and clients. No extra entity/item registrations.

StationTraders new station3 UUID slot vasya-v1; uses CityLayout.Shop.SIX counter:
(minX+2,bedY+1,15000+shop.z), facesnorth behind north-facing checkout. Built-station
and loaded/valid floor checks; no room rebuild/teleport. UUID prevents duplicate
spawn on chunk reload; existing late-loading old city merchants still discarded.
Remove only CITY_TRADER_NOTICE at exact old notice position, no player replacements.
User request supersedes previous station3 absence; ordinary civilians still absent.

Forge merchant test now covers all4stations, Vasya name/isolation/save-reload,
shop-specific spawn, immunity/catalogue/UUID persistence. New static model/atlas,
synced-data, spawn and renderer checks in CI. No graphical-client visual test.
No landscape, weapon, audio or mansion changes.

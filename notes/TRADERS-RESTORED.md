# 0.23.1 — restore station traders only

Station traders at 1,2,4; station 3 absent and the custom notice stays. Civilian
population policy is unchanged: extra residents only at station 4. Traders on
station 1/2 are exempt from early-station civilian removal.

Station 1/2 use restored-v1 SavedData UUID slots because their old UUIDs may point
to entities already deleted by 0.23.0. New traders carry DoublesStationRevision=1.
Any late-loaded old station 1/2 trader without that revision removes itself,
preventing old and restored generations from coexisting after chunk reload.
The retired generation's trade stock is reset; station 4 retains its old UUID and
stock. No repeated respawning, forced loading or station rebuild is introduced.

# TEXTURES.md — инвентаризация ассетов

> Засеяно автоматически по состоянию основной ветки (коммит `8c00372`, v0.12.3).
> Владелец файла — **чат №1** (дорожка арта, задача A-01).
> Колонки «что это» и «нужна ли переделка» заполняет человек/чат №1 вручную.

## Сводка

| Папка | PNG | 16×16 | 32×32 | 64×64 | прочее |
|---|---|---|---|---|---|
| `block` | 225 | 39 | 139 | 33 | 14 |
| `entity` | 6 | 0 | 0 | 5 | 1 |
| `gui` | 4 | 0 | 0 | 1 | 3 |
| `item` | 39 | 38 | 1 | 0 | 0 |
| `models/armor` | 8 | 0 | 0 | 0 | 8 |
| **всего** | **282** | | | | |

Стандарт проекта — **32×32** (140 из 282 файлов). 16×16 только у мелких иконок/деталей.
Заглушки делаем тоже 32×32, чтобы не выбиваться и не переделывать UV.

Плоских одноцветных файлов (кандидатов в «недоделанные заглушки») в проекте **нет**,
кроме `block/gauge_needle.png` (4×4 белая маска стрелки) — это не заглушка.

## `block` — 225 PNG

| Файл | Размер | КБ | Что это | Нужна переделка |
|---|---|---|---|---|
| `bed_blanket_blue.png` | 32×32 | 1.4 | | |
| `bed_blanket_red.png` | 32×32 | 1.4 | | |
| `bed_pillow.png` | 16×16 | 0.3 | | |
| `brake_handle.png` | 16×16 | 0.1 | | |
| `chair_velvet.png` | 16×16 | 0.2 | | |
| `chair_wood.png` | 16×16 | 0.2 | | |
| `coal_gauge_face.png` | 32×32 | 0.4 | | |
| `coffee_mug.png` | 16×16 | 0.1 | | |
| `coffee_top.png` | 16×16 | 0.1 | | |
| `district_asphalt.png` | 32×32 | 2.4 | | |
| `district_bed_blanket.png` | 32×32 | 1.7 | | |
| `district_bed_blanket_red.png` | 32×32 | 1.6 | | |
| `district_bench_wood.png` | 32×32 | 1.9 | | |
| `district_cabinet_front.png` | 32×32 | 1.5 | | |
| `district_dresser_front.png` | 32×32 | 1.3 | | |
| `district_elevator_lower_left.png` | 32×32 | 1.4 | | |
| `district_elevator_lower_right.png` | 32×32 | 1.5 | | |
| `district_elevator_panel.png` | 64×64 | 5.1 | | |
| `district_elevator_upper_left.png` | 32×32 | 1.3 | | |
| `district_elevator_upper_right.png` | 32×32 | 1.4 | | |
| `district_entry_sign.png` | 64×64 | 5.2 | | |
| `district_exit_sign.png` | 64×64 | 4.8 | | |
| `district_floor_1.png` | 64×64 | 5.0 | | |
| `district_floor_10.png` | 64×64 | 5.4 | | |
| `district_floor_11.png` | 64×64 | 5.1 | | |
| `district_floor_12.png` | 64×64 | 5.2 | | |
| `district_floor_13.png` | 64×64 | 5.3 | | |
| `district_floor_14.png` | 64×64 | 5.2 | | |
| `district_floor_2.png` | 64×64 | 5.2 | | |
| `district_floor_3.png` | 64×64 | 5.3 | | |
| `district_floor_4.png` | 64×64 | 5.1 | | |
| `district_floor_5.png` | 64×64 | 5.2 | | |
| `district_floor_6.png` | 64×64 | 5.3 | | |
| `district_floor_7.png` | 64×64 | 5.1 | | |
| `district_floor_8.png` | 64×64 | 5.3 | | |
| `district_floor_9.png` | 64×64 | 5.3 | | |
| `district_fridge_bottom.png` | 32×32 | 1.2 | | |
| `district_fridge_joint.png` | 32×32 | 1.2 | | |
| `district_fridge_lower_back.png` | 32×32 | 1.4 | | |
| `district_fridge_lower_front.png` | 32×32 | 1.1 | | |
| `district_fridge_lower_left.png` | 32×32 | 1.3 | | |
| `district_fridge_lower_right.png` | 32×32 | 1.3 | | |
| `district_fridge_side.png` | 32×32 | 2.0 | | |
| `district_fridge_top.png` | 32×32 | 1.2 | | |
| `district_fridge_upper_back.png` | 32×32 | 1.3 | | |
| `district_fridge_upper_front.png` | 32×32 | 1.0 | | |
| `district_fridge_upper_left.png` | 32×32 | 1.3 | | |
| `district_fridge_upper_right.png` | 32×32 | 1.3 | | |
| `district_kitchen_cabinet_front.png` | 32×32 | 1.5 | | |
| `district_kitchen_drawer_front.png` | 32×32 | 1.3 | | |
| `district_kitchen_side.png` | 32×32 | 1.6 | | |
| `district_kitchen_top.png` | 32×32 | 1.6 | | |
| `district_panel.png` | 32×32 | 1.5 | | |
| `district_panel_cracked.png` | 32×32 | 1.5 | | |
| `district_panel_cracked_down.png` | 32×32 | 1.5 | | |
| `district_panel_cracked_east.png` | 32×32 | 1.5 | | |
| `district_panel_cracked_south.png` | 32×32 | 1.5 | | |
| `district_panel_cracked_up.png` | 32×32 | 1.5 | | |
| `district_panel_cracked_west.png` | 32×32 | 1.5 | | |
| `district_panel_down.png` | 32×32 | 1.5 | | |
| `district_panel_east.png` | 32×32 | 1.5 | | |
| `district_panel_plain.png` | 32×32 | 1.5 | | |
| `district_panel_plain_down.png` | 32×32 | 1.5 | | |
| `district_panel_plain_east.png` | 32×32 | 1.5 | | |
| `district_panel_plain_south.png` | 32×32 | 1.5 | | |
| `district_panel_plain_up.png` | 32×32 | 1.5 | | |
| `district_panel_plain_west.png` | 32×32 | 1.5 | | |
| `district_panel_ribbed.png` | 32×32 | 1.5 | | |
| `district_panel_ribbed_down.png` | 32×32 | 1.5 | | |
| `district_panel_ribbed_east.png` | 32×32 | 1.5 | | |
| `district_panel_ribbed_south.png` | 32×32 | 1.6 | | |
| `district_panel_ribbed_up.png` | 32×32 | 1.5 | | |
| `district_panel_ribbed_west.png` | 32×32 | 1.5 | | |
| `district_panel_south.png` | 32×32 | 1.5 | | |
| `district_panel_spalled.png` | 32×32 | 1.6 | | |
| `district_panel_spalled_down.png` | 32×32 | 1.6 | | |
| `district_panel_spalled_east.png` | 32×32 | 1.5 | | |
| `district_panel_spalled_south.png` | 32×32 | 1.6 | | |
| `district_panel_spalled_up.png` | 32×32 | 1.6 | | |
| `district_panel_spalled_west.png` | 32×32 | 1.5 | | |
| `district_panel_stained.png` | 32×32 | 1.6 | | |
| `district_panel_stained_down.png` | 32×32 | 1.5 | | |
| `district_panel_stained_east.png` | 32×32 | 1.6 | | |
| `district_panel_stained_south.png` | 32×32 | 1.5 | | |
| `district_panel_stained_up.png` | 32×32 | 1.6 | | |
| `district_panel_stained_west.png` | 32×32 | 1.6 | | |
| `district_panel_up.png` | 32×32 | 1.4 | | |
| `district_panel_west.png` | 32×32 | 1.5 | | |
| `district_parking_line_top.png` | 32×32 | 2.6 | | |
| `district_plaster.png` | 32×32 | 1.8 | | |
| `district_plaster_down.png` | 32×32 | 1.3 | | |
| `district_plaster_east.png` | 32×32 | 1.7 | | |
| `district_plaster_graffiti_alive.png` | 64×64 | 3.7 | | |
| `district_plaster_graffiti_forgotten.png` | 64×64 | 3.2 | | |
| `district_plaster_graffiti_heart.png` | 64×64 | 3.9 | | |
| `district_plaster_graffiti_here.png` | 64×64 | 3.8 | | |
| `district_plaster_graffiti_vasya.png` | 64×64 | 3.7 | | |
| `district_plaster_peeling.png` | 32×32 | 1.8 | | |
| `district_plaster_peeling_down.png` | 32×32 | 1.3 | | |
| `district_plaster_peeling_east.png` | 32×32 | 1.9 | | |
| `district_plaster_peeling_graffiti_alive.png` | 64×64 | 3.7 | | |
| `district_plaster_peeling_graffiti_forgotten.png` | 64×64 | 3.2 | | |
| `district_plaster_peeling_graffiti_heart.png` | 64×64 | 4.0 | | |
| `district_plaster_peeling_graffiti_here.png` | 64×64 | 4.0 | | |
| `district_plaster_peeling_graffiti_vasya.png` | 64×64 | 3.7 | | |
| `district_plaster_peeling_south.png` | 32×32 | 1.8 | | |
| `district_plaster_peeling_up.png` | 32×32 | 1.3 | | |
| `district_plaster_peeling_west.png` | 32×32 | 1.8 | | |
| `district_plaster_plain.png` | 32×32 | 1.5 | | |
| `district_plaster_plain_down.png` | 32×32 | 1.2 | | |
| `district_plaster_plain_east.png` | 32×32 | 1.6 | | |
| `district_plaster_plain_graffiti_alive.png` | 64×64 | 3.5 | | |
| `district_plaster_plain_graffiti_forgotten.png` | 64×64 | 3.1 | | |
| `district_plaster_plain_graffiti_heart.png` | 64×64 | 3.9 | | |
| `district_plaster_plain_graffiti_here.png` | 64×64 | 3.7 | | |
| `district_plaster_plain_graffiti_vasya.png` | 64×64 | 3.6 | | |
| `district_plaster_plain_south.png` | 32×32 | 1.5 | | |
| `district_plaster_plain_up.png` | 32×32 | 1.2 | | |
| `district_plaster_plain_west.png` | 32×32 | 1.6 | | |
| `district_plaster_south.png` | 32×32 | 1.7 | | |
| `district_plaster_up.png` | 32×32 | 1.3 | | |
| `district_plaster_west.png` | 32×32 | 1.7 | | |
| `district_residential_wood.png` | 32×32 | 1.6 | | |
| `district_rust.png` | 32×32 | 2.4 | | |
| `district_sink_top.png` | 32×32 | 0.9 | | |
| `district_sofa_fabric.png` | 32×32 | 2.0 | | |
| `district_sofa_fabric_green.png` | 32×32 | 1.9 | | |
| `district_station_sign.png` | 64×64 | 5.0 | | |
| `firebox_front_off.png` | 16×16 | 0.2 | | |
| `firebox_front_on.png` | 16×16 | 0.3 | | |
| `firebox_side.png` | 16×16 | 0.2 | | |
| `gauge_casing.png` | 16×16 | 0.2 | | |
| `gauge_needle.png` | 4×4 | 0.1 | | |
| `hull_bedside_rug.png` | 32×32 | 0.9 | | |
| `hull_bellows.png` | 32×32 | 1.2 | | |
| `hull_boiler.png` | 32×32 | 1.0 | | |
| `hull_boiler_band.png` | 32×32 | 0.8 | | |
| `hull_boiler_bulkhead.png` | 32×32 | 0.9 | | |
| `hull_brass_trim.png` | 32×32 | 1.2 | | |
| `hull_ceiling.png` | 32×32 | 0.8 | | |
| `hull_chassis.png` | 32×32 | 1.2 | | |
| `hull_crimson.png` | 32×32 | 1.0 | | |
| `hull_floor_hearth.png` | 32×32 | 0.9 | | |
| `hull_floor_linoleum.png` | 32×32 | 1.2 | | |
| `hull_floor_wood.png` | 32×32 | 1.3 | | |
| `hull_floor_workshop.png` | 32×32 | 0.9 | | |
| `hull_green.png` | 32×32 | 1.0 | | |
| `hull_green_stripe.png` | 32×32 | 1.1 | | |
| `hull_pillar.png` | 32×32 | 1.0 | | |
| `hull_roof.png` | 32×32 | 1.3 | | |
| `hull_runner_carpet.png` | 32×32 | 0.7 | | |
| `hull_snow_top.png` | 32×32 | 1.8 | | |
| `hull_star_plate.png` | 48×48 | 1.4 | | |
| `hull_wood_beam.png` | 32×32 | 0.9 | | |
| `hull_wood_panel.png` | 32×32 | 1.2 | | |
| `lever_base.png` | 16×16 | 0.2 | | |
| `plaque_express.png` | 64×32 | 1.2 | | |
| `plaque_loco.png` | 64×32 | 1.2 | | |
| `prop_brass_shiny.png` | 16×16 | 0.4 | | |
| `prop_bread.png` | 16×16 | 0.4 | | |
| `prop_cast_iron.png` | 16×16 | 0.4 | | |
| `prop_enamel_white.png` | 16×16 | 0.3 | | |
| `prop_flower.png` | 16×16 | 0.4 | | |
| `prop_foliage.png` | 16×16 | 0.4 | | |
| `prop_kettle_blue.png` | 16×16 | 0.3 | | |
| `prop_leather.png` | 16×16 | 0.4 | | |
| `prop_scarf_red.png` | 16×16 | 0.4 | | |
| `prop_silver.png` | 16×16 | 0.4 | | |
| `prop_tea_amber.png` | 16×16 | 0.3 | | |
| `prop_terracotta.png` | 16×16 | 0.4 | | |
| `prop_toolbox_red.png` | 16×16 | 0.3 | | |
| `prop_ushanka.png` | 16×16 | 0.4 | | |
| `roof_red_beacon.png` | 16×16 | 0.4 | | |
| `sign_bedroom.png` | 64×40 | 1.6 | | |
| `sign_cab_rules.png` | 64×40 | 1.1 | | |
| `sign_exit.png` | 48×24 | 0.5 | | |
| `sign_kitchen.png` | 64×40 | 1.6 | | |
| `sign_poster_warmth.png` | 48×48 | 1.1 | | |
| `sign_route_map.png` | 48×48 | 1.4 | | |
| `sign_stop_kran.png` | 32×32 | 0.2 | | |
| `sign_workshop.png` | 64×40 | 1.8 | | |
| `speedometer_face.png` | 32×32 | 0.4 | | |
| `table_top.png` | 16×16 | 0.2 | | |
| `tailor_station_front.png` | 16×16 | 0.2 | | |
| `tailor_station_side.png` | 16×16 | 0.2 | | |
| `tailor_station_top.png` | 16×16 | 0.3 | | |
| `throttle_handle.png` | 16×16 | 0.1 | | |
| `train_bookshelf.png` | 32×32 | 0.3 | | |
| `train_bulb_off.png` | 16×16 | 0.1 | | |
| `train_bulb_on.png` | 16×16 | 0.1 | | |
| `train_clock.png` | 32×32 | 0.4 | | |
| `train_coal_bin.png` | 32×32 | 0.9 | | |
| `train_coal_top.png` | 32×32 | 1.4 | | |
| `train_coat_rail.png` | 32×16 | 0.5 | | |
| `train_counter_front.png` | 32×32 | 0.7 | | |
| `train_crate.png` | 32×32 | 0.8 | | |
| `train_door_lower.png` | 32×32 | 0.4 | | |
| `train_door_upper.png` | 32×32 | 0.7 | | |
| `train_forge_front.png` | 32×32 | 1.1 | | |
| `train_green_shade.png` | 16×16 | 0.4 | | |
| `train_headlight.png` | 32×32 | 1.0 | | |
| `train_icicles.png` | 32×32 | 0.4 | | |
| `train_kitchen_cabinet.png` | 32×32 | 0.7 | | |
| `train_ladder.png` | 16×16 | 0.1 | | |
| `train_locker_front.png` | 32×32 | 0.8 | | |
| `train_locker_side.png` | 32×32 | 0.8 | | |
| `train_radio_front.png` | 32×24 | 0.5 | | |
| `train_radio_front_on.png` | 32×24 | 0.6 | | |
| `train_sink_top.png` | 32×32 | 0.3 | | |
| `train_snowplow.png` | 32×32 | 1.2 | | |
| `train_stove_front.png` | 32×32 | 0.8 | | |
| `train_taillight.png` | 16×16 | 0.1 | | |
| `train_tool_rack.png` | 32×32 | 0.9 | | |
| `train_wheel.png` | 32×32 | 0.4 | | |
| `train_window.png` | 32×32 | 0.4 | | |
| `train_window_curtain.png` | 32×32 | 0.3 | | |
| `train_workbench_front.png` | 16×16 | 0.2 | | |
| `train_workbench_side.png` | 16×16 | 0.2 | | |
| `train_workbench_top.png` | 16×16 | 0.2 | | |
| `wall_carpet_0_0.png` | 32×32 | 1.6 | | |
| `wall_carpet_0_1.png` | 32×32 | 1.6 | | |
| `wall_carpet_1_0.png` | 32×32 | 1.6 | | |
| `wall_carpet_1_1.png` | 32×32 | 1.6 | | |
| `wall_carpet_2_0.png` | 32×32 | 1.6 | | |
| `wall_carpet_2_1.png` | 32×32 | 1.6 | | |

## `entity` — 6 PNG

| Файл | Размер | КБ | Что это | Нужна переделка |
|---|---|---|---|---|
| `bandit_0.png` | 64×64 | 2.4 | | |
| `bandit_1.png` | 64×64 | 2.6 | | |
| `survivor_0.png` | 64×64 | 2.5 | | |
| `survivor_1.png` | 64×64 | 2.6 | | |
| `survivor_2.png` | 64×64 | 2.5 | | |
| `train_cat.png` | 64×32 | 0.4 | | |

## `gui` — 4 PNG

| Файл | Размер | КБ | Что это | Нужна переделка |
|---|---|---|---|---|
| `frost_vignette.png` | 256×256 | 50.1 | | |
| `frost_vignette_heavy.png` | 256×256 | 76.0 | | |
| `hud_icons.png` | 64×64 | 1.3 | | |
| `warm_vignette.png` | 192×192 | 17.1 | | |

## `item` — 39 PNG

| Файл | Размер | КБ | Что это | Нужна переделка |
|---|---|---|---|---|
| `ammo_bullet.png` | 16×16 | 0.2 | | |
| `arctic_boots.png` | 16×16 | 0.2 | | |
| `arctic_hood.png` | 16×16 | 0.2 | | |
| `arctic_pants.png` | 16×16 | 0.2 | | |
| `arctic_parka.png` | 16×16 | 0.2 | | |
| `army_medkit.png` | 16×16 | 0.2 | | |
| `bandage.png` | 16×16 | 0.2 | | |
| `coal_briquette.png` | 16×16 | 0.2 | | |
| `copper_wiring.png` | 16×16 | 0.2 | | |
| `crowbar.png` | 16×16 | 0.1 | | |
| `cryo_alloy.png` | 16×16 | 0.2 | | |
| `expedition_boots.png` | 16×16 | 0.2 | | |
| `expedition_helmet.png` | 16×16 | 0.2 | | |
| `expedition_pants.png` | 16×16 | 0.2 | | |
| `expedition_suit.png` | 16×16 | 0.2 | | |
| `fire_axe.png` | 16×16 | 0.2 | | |
| `gun_atlas.png` | 32×32 | 0.5 | | |
| `heating_coil.png` | 16×16 | 0.2 | | |
| `hunting_rifle.png` | 16×16 | 0.2 | | |
| `ice_pick.png` | 16×16 | 0.2 | | |
| `insulated_boots.png` | 16×16 | 0.2 | | |
| `insulated_coat.png` | 16×16 | 0.2 | | |
| `insulated_hat.png` | 16×16 | 0.2 | | |
| `insulated_pants.png` | 16×16 | 0.2 | | |
| `medkit.png` | 16×16 | 0.2 | | |
| `polar_membrane.png` | 16×16 | 0.2 | | |
| `reinforced_cloth.png` | 16×16 | 0.2 | | |
| `scrap_metal.png` | 16×16 | 0.2 | | |
| `scrap_pistol.png` | 16×16 | 0.2 | | |
| `starter_boots.png` | 16×16 | 0.2 | | |
| `starter_coat.png` | 16×16 | 0.2 | | |
| `starter_hat.png` | 16×16 | 0.2 | | |
| `starter_pants.png` | 16×16 | 0.2 | | |
| `test_ticket.png` | 16×16 | 0.2 | | |
| `thermal_lining.png` | 16×16 | 0.2 | | |
| `thick_fabric.png` | 16×16 | 0.2 | | |
| `train_coal.png` | 16×16 | 0.2 | | |
| `train_deployer.png` | 16×16 | 0.2 | | |
| `wolf_pelt.png` | 16×16 | 0.2 | | |

## `models/armor` — 8 PNG

| Файл | Размер | КБ | Что это | Нужна переделка |
|---|---|---|---|---|
| `arctic_layer_1.png` | 64×32 | 0.3 | | |
| `arctic_layer_2.png` | 64×32 | 0.2 | | |
| `expedition_layer_1.png` | 64×32 | 0.3 | | |
| `expedition_layer_2.png` | 64×32 | 0.2 | | |
| `insulated_layer_1.png` | 64×32 | 0.3 | | |
| `insulated_layer_2.png` | 64×32 | 0.2 | | |
| `starter_layer_1.png` | 64×32 | 0.3 | | |
| `starter_layer_2.png` | 64×32 | 0.2 | | |

## Что нужно от чата №1 по этому файлу

- Заполнить колонки «Что это» и «Нужна переделка».
- Отметить текстуры, которые дублируются по смыслу (кандидаты на объединение).
- Отметить текстуры, которые не используются ни одной моделью (поиск по `models/**`).
- Сверить палитру новых ассетов с существующими, чтобы деревня не выбивалась из поезда.

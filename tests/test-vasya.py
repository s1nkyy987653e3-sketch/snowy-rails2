from pathlib import Path
import struct
r=Path('src/main/java/com/snowyrails')
s=(r/'entity/SurvivorEntity.java').read_text()
for token in ['EntityDataSerializers.BOOLEAN','define(DATA_VASYA, false)','putBoolean("Vasya",isVasya())','setVasya(tag.getBoolean("Vasya"))','Component.literal("Вася")','station==3&&!isVasya()']:
 assert token in s,token
spawn=(r/'world/StationTraders.java').read_text()
for token in ['CityLayout.Shop.SIX','x=shop.minX()+2;z=15000+shop.z()','if(station==3)trader.setVasya(true)','key+=",vasya-v1"','existing instanceof SurvivorEntity','CITY_TRADER_NOTICE','setNoAi(true)','setInvulnerable(true)']:
 assert token in spawn,token
renderer=(r/'client/render/SurvivorRenderer.java').read_text()
assert 'entity.isVasya()?vasya:human' in renderer and 'finally {this.model=human;}' in renderer
assert 'if(entity.isVasya())return VASYA' in renderer
m=(r/'client/render/VasyaModel.java').read_text()
for token in ['hood_back','hood_crown','hood_piping_','forehead','cheekbones','jaw','chin','socket','gloss','round_top','round_base','reflection','small_reflection','mouth_line','nose_bridge','high_collar','zip_channel','zip_pull','pocket_flap','expedition_label','norway_flag','drawstring_','cord_tip_','sleeve_badge','elbow_patch','cuff','cargo_pocket','knee_panel','sole','lace_']:
 assert token in m,token
assert 'LayerDefinition.create(mesh,256,256)' in m
png=Path('src/main/resources/assets/snowyrails/textures/entity/vasya.png').read_bytes()
assert png[:8]==b'\x89PNG\r\n\x1a\n' and struct.unpack('>II',png[16:24])==(2048,2048)
print('Vasya: bespoke alien/hood/outfit geometry, 2048px atlas, synchronized saved identity, shop-only spawn, isolated renderer, legacy notice removal')

for token in ['upper_lid_','lower_lid_','eye_crease_','brow_ridge_','forehead_crease_','hood_edge_stitch_','cord_eyelet_hole_','zip_tooth_l_','zip_tooth_r_','zip_pull_hole','pocket_stitch_top_','pocket_side_stitch_','back_yoke_seam','finger_panel_','wrist_buckle','cargo_flap','cargo_snap','boot_toe_cap','heel_panel','tread_l_','lace_eyelet_','drink_can','can_facets_x','ring_tab','tab_hole','gripping_finger_']:
 assert token in m,token
assert 'PartPose.offsetAndRotation' in m and 'super.setupAnim' in m
assert 'leftArm.xRot-=.18F' in m
assert 'textures/entity/vasya.png' in renderer
# The can is cosmetic bone-attached geometry, not a dropped item/entity or trade reward.
assert 'addFreshEntity' not in m and 'ItemStack' not in m
print('Vasya detail pass: contoured eyelids/creases, stitched garment, zipper teeth, gloves/cargo hardware/boot tread, articulated cosmetic drinks can')

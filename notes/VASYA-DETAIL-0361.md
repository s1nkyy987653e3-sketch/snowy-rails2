# 0.36.1 — Vasya close-up detail pass

Only Vasya client geometry/texture changed; shop position, synced identity,
merchant menu/stock, invulnerability, save keys and all other NPCs unchanged.
No protocol change (still24); compatible server data with0.36.0.

- Segmented angled upper/lower eyelids, brow/cheek ridges, eye/forehead creases,
  highlighted chin, hood neck binding.
- Visible hood stitches, metal cord eyelets with dark centers and aglet rings.
- Individual zipper teeth, pull cutout, raised pocket flap/snaps/stitching.
  Correct pocket/label/zip depth connections from previous model to avoid floating
  label and shallow disconnected zipper section. Back yoke/hem seams and folds.
- Glove finger panels/seams, wrist strap/buckle, embroidered sleeve badge edges.
- Cargo flap/snaps, toe/heel boot panels, individual side tread lugs/lace eyelets.
- Cosmetic faceted black drinks can in left hand, silver rolled rims/recessed lid,
  pull ring/hole, angular white mark, fingers gripping can. Bone-attached only,
  no item/entity/loot change. Small left arm pose offset keeps it clear of coat.
- Same2048px atlas size: ripstop pattern/directional cloth folds, mottled skin,
  dark-eye reflection gradient and individually stitched patches.

Static regression checks all detail groups and can-only model scope. Standard
Java compilation+Forge server tests retained. No graphical client; material/shader
appearance and pose/clipping require live visual verification.

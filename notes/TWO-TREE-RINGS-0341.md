# 0.34.1 — two additive tree rings, no terrain work

Screenshot69 shows partially cut hill/floating snow. User explicitly rejects all
sculpting/path design. Remove approach grading, resurfacing, old trail cleanup,
curved math and curved corridor worldgen foundation reservation completely.
Only two circles of candidate spruces centered(-122,0), radii34/42,32/40 candidates.
Leave straight positive-X gap aligned entrance/train(z=-1); trunks excluded within
6blocks of gap axis so crowns leave >=6block opening. No path blocks placed.
Terrain untouched: reject entire tree if any potential occupied cell would be
replaced, including leaves/snow, BEs; write only trunks/crowns into preflight air.
Trees follow current ground height; no fill/cut/clear. Startup prep retained.
New TwoTreeRingsVersion1 migration adds rings once; no legacy grading resumes.
Old generated forest/hill cuts/floating blocks are NOT automatically removed or
reconstructed: no safe provenance or original-state backup. Recommend backup
restore/new world to see only new layout. Existing legacy trees may obstruct gap;
we deliberately do not remove them under user's no-breaking instruction.
House original foundation/interior behavior unchanged. Weapon/audio unchanged.
Static no-edit guards, pure Java circles/gap tests, Forge occupied-snow rejection
and unchanged-support checks, plus delayed relight retained. No graphical client.

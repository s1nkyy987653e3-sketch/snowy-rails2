from pathlib import Path
s=Path('src/main/java/com/snowyrails/train/TrainBuilder.java').read_text()
start=s.index('if(flatWorld&&originX==0&&bedY==SnowyPlainsChunkGenerator.GROUND_Y)')
end=s.index('        BlockState gravel =',start)
branch=s[start:end]
assert 'repairLoadedRails(level,originX,bedY,zStart,zEnd)' in branch
assert 'return;' in branch and 'setBlock' not in branch and 'Blocks.AIR' not in branch
assert 'level.getChunk' in branch # normal forward generation retained
assert end<s.index('if (clearCorridor)',end)
print('Generated winter railway: no destructive corridor/bed/shoulder rewrite; missing rails only, classic/off-axis path retained')

"""Proportion correction shared by the base asset generator and standalone updates."""
import json,math
from pathlib import Path
PARTS=['car_front','car_hood','car_cabin','car_seats','car_rear']
OLD_HEIGHTS=[11,12,22,23,12]
WIDTH_SCALE=2/3
HEIGHT_SCALE=26/23
LENGTH_SCALE=.9

def resize(name,model):
 if name not in PARTS:return model
 index=PARTS.index(name);top=max(e['to'][1]for e in model['elements'])
 if math.isclose(top,OLD_HEIGHTS[index]*HEIGHT_SCALE,abs_tol=1e-5):return model
 assert math.isclose(top,OLD_HEIGHTS[index],abs_tol=1e-5),(name,top)
 for e in model['elements']:
  assert 'rotation' not in e,'Update rotation origins too before adding rotated car parts'
  for key in ['from','to']:
   x,y,z=e[key]
   e[key]=[round(8+(x-8)*WIDTH_SCALE,6),round(y*HEIGHT_SCALE,6),round((index*16+z)*LENGTH_SCALE-index*16,6)]
 return model

if __name__=='__main__':
 root=Path(__file__).resolve().parents[1]/'src/main/resources/assets/snowyrails/models/block'
 for name in PARTS:
  p=root/f'holiday_{name}.json';model=resize(name,json.loads(p.read_text()));p.write_text(json.dumps(model,indent=2)+'\n')
 print('Car corrected: width2 blocks, roof1.625 blocks, length approximately4.55 blocks; five joints remain aligned')

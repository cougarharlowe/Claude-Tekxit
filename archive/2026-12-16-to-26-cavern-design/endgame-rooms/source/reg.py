"""Read the block registry from the pack's level.dat copy."""
import gzip, struct, sys, re, json
sys.path.insert(0,'/home/user/cavern/v7')
import pbs
b=open('/mnt/project-files/tekxit-update/schematic-review/pc-copies/analysis/level.dat','rb').read()
r=pbs.parse(gzip.decompress(b))
reg=r['FML']['Registries']['minecraft:blocks']['ids']
names=sorted(e['K'] for e in reg)
json.dump(names,open('blocks.json','w'))
print(len(names))

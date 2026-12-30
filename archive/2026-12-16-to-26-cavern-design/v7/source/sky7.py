from stills import *
R='/home/user/cavern/ref/'
sh=[dict(size=[1080,680],show=fl(6),pos=[150,24,480],at=[205,36,385],fov=48,lc=[200,35,400],lr=130,out=R+'sky-a.png'),dict(size=[1080,680],show=fl(6)+fl(5),pos=[330,29,395],at=[295,36,340],fov=62,lc=[300,30,350],lr=110,out=R+'sky-b.png'),dict(size=[1080,680],show=fl(6),pos=[60,28,330],at=[110,35,270],fov=55,lc=[100,35,280],lr=110,out=R+'sky-c.png')]
job(sh,out='/tmp/sky.json',bg=0x1b262c)

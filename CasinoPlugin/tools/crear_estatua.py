import json,base64,io,uuid,random
from PIL import Image
random.seed(7)
T=64
img=Image.new('RGBA',(T,T),(0,0,0,0))
# cuadros de 16x16: piedra, oro, piedra oscura, rojo
colores=[(128,128,136),(244,194,52),(78,78,88),(170,34,44)]
for i,c in enumerate(colores):
    for x in range(16):
        for y in range(16):
            d=random.randint(-14,14)+(18 if y<2 else 0)
            img.putpixel((i*16+x,y),tuple(max(0,min(255,v+d)) for v in c)+(255,))
b=io.BytesIO(); img.save(b,'PNG')
PIEDRA,ORO,OSCURO,ROJO=range(4)
piezas=[('base',(-10,0,-10),(10,3,10),OSCURO),('pedestal',(-8,3,-8),(8,11,8),PIEDRA),('borde',(-9,11,-9),(9,13,9),OSCURO),
('piernaI',(-5,13,-2),(-1,21,2),ORO),('piernaD',(1,13,-2),(5,21,2),ORO),('torso',(-6,21,-3),(6,31,3),ORO),
('cinturon',(-6.2,21,-3.2),(6.2,23,3.2),ROJO),('brazoI',(-9,23,-2),(-6,31,2),ORO),('brazoD',(6,23,-2),(9,31,2),ORO),
('manoI',(-8,23,-6),(-4,26,-2),ORO),('manoD',(4,23,-6),(8,26,-2),ORO),('moneda',(-4,22,-7),(4,30,-5),ORO),
('siete_a',(-2,27,-7.5),(2,28.5,-7),ROJO),('siete_b',(-1.8,25.5,-7.5),(-0.3,27,-7),ROJO),('siete_c',(-0.8,23.2,-7.5),(0.7,25.5,-7),ROJO),('cabeza',(-5,31,-5),(5,40,5),ORO),
('ojoI',(-3,35,-5.3),(-1,36.5,-5),OSCURO),('ojoD',(1,35,-5.3),(3,36.5,-5),OSCURO),('corona',(-4,40,-4),(4,42,4),ROJO)]
els=[]
for n,f,t,c in piezas:
    dx,dy,dz=[t[i]-f[i] for i in range(3)]
    uv=lambda w,h:[c*16,0,c*16+min(16,w),min(16,h)]
    faces={'north':uv(dx,dy),'south':uv(dx,dy),'east':uv(dz,dy),'west':uv(dz,dy),'up':uv(dx,dz),'down':uv(dx,dz)}
    els.append({"name":n,"box_uv":False,"type":"cube","uuid":str(uuid.uuid5(uuid.NAMESPACE_DNS,'est'+n)),"from":list(f),"to":list(t),
      "origin":[0,0,0],"faces":{k:{"uv":v,"texture":0} for k,v in faces.items()}})
json.dump({"meta":{"format_version":"4.10","model_format":"free","box_uv":False},"name":"estatua_casino","resolution":{"width":T,"height":T},
"elements":els,"outliner":[e['uuid'] for e in els],"textures":[{"name":"estatua_casino.png","id":"0","width":T,"height":T,"uv_width":T,"uv_height":T,
"uuid":str(uuid.uuid5(uuid.NAMESPACE_DNS,'esttex')),"source":"data:image/png;base64,"+base64.b64encode(b.getvalue()).decode()}]},
open('modelos/estatua_casino.bbmodel','w'),indent=1)

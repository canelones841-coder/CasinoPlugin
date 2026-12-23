"""Convierte los .bbmodel de modelos/ en el resource pack (carpeta resourcepack/).
Uso: python3 tools/convertir.py   (necesita Pillow)"""
import json,base64,io,itertools,os,shutil
from PIL import Image
S=0.5
AX={'x':0,'y':1,'z':2}
NORMAL={'east':(1,0,0),'west':(-1,0,0),'up':(0,1,0),'down':(0,-1,0),'south':(0,0,1),'north':(0,0,-1)}
BYN={v:k for k,v in NORMAL.items()}
# esquinas de cada cara en orden: arriba-izq, arriba-der, abajo-der, abajo-izq (vista desde fuera)
CORN={'north':[(1,1,0),(0,1,0),(0,0,0),(1,0,0)],'south':[(0,1,1),(1,1,1),(1,0,1),(0,0,1)],
'west':[(0,1,0),(0,1,1),(0,0,1),(0,0,0)],'east':[(1,1,1),(1,1,0),(1,0,0),(1,0,1)],
'up':[(0,1,0),(1,1,0),(1,1,1),(0,1,1)],'down':[(0,0,1),(1,0,1),(1,0,0),(0,0,0)]}

def rot90(p,axis):
    x,y,z=p
    return {'x':(x,-z,y),'y':(z,y,-x),'z':(-y,x,z)}[axis]

def cuarto(fr,to,faces,origin,axis):
    """Gira 90 grados un cubo moviendo sus vertices y caras."""
    g=lambda p:tuple(a+b for a,b in zip(rot90([p[i]-origin[i] for i in range(3)],axis),origin))
    a,b=g(fr),g(to)
    nf=[min(a[i],b[i]) for i in range(3)]; nt=[max(a[i],b[i]) for i in range(3)]
    out={}
    for name,f in faces.items():
        nn=BYN[tuple(rot90(NORMAL[name],axis))]
        viejo=[g([to[i] if c[i] else fr[i] for i in range(3)]) for c in CORN[name]]
        nuevo=[[nt[i] if c[i] else nf[i] for i in range(3)] for c in CORN[nn]]
        k=next(i for i in range(4) if all(abs(viejo[0][j]-nuevo[i][j])<1e-6 for j in range(3)))
        out[nn]={**f,'rotation':(f.get('rotation',0)+90*k)%360}
    return nf,nt,out

def elemento(e,off,pivot,tw,th,liso):
    fr,to=list(e['from']),list(e['to'])
    inf=e.get('inflate',0) or 0
    fr=[v-inf for v in fr]; to=[v+inf for v in to]
    faces={k:dict(v) for k,v in e['faces'].items() if v.get('texture') is not None}
    origin=e.get('origin',[0,0,0]); rot=e.get('rotation') or [0,0,0]
    # el formato de items solo admite un eje: se usa el giro principal
    i=max(range(3),key=lambda k:abs(rot[k])); axis='xyz'[i]; ang=rot[i]
    while ang>45: fr,to,faces=cuarto(fr,to,faces,origin,axis); ang-=90
    while ang<-45:
        for _ in range(3): fr,to,faces=cuarto(fr,to,faces,origin,axis)
        ang+=90
    m=lambda p:[round(S*(p[k]-pivot[k])+off[k],4) for k in range(3)]
    o={'from':m(fr),'to':m(to),'faces':{}}
    assert all(-16<=v<=32 for v in o['from']+o['to']),(e['name'],o)
    for k,f in faces.items():
        uv=f['uv']
        if liso: uv=liso
        o['faces'][k]={'uv':[round(uv[0]*16/tw,4),round(uv[1]*16/th,4),round(uv[2]*16/tw,4),round(uv[3]*16/th,4)],'texture':'#0'}
        if f.get('rotation'): o['faces'][k]['rotation']=f['rotation']
    if abs(ang)>1e-6: o['rotation']={'origin':m(origin),'axis':axis,'angle':round(ang,3)}
    return o

P='resourcepack/assets/casino'
def escribir(ruta,dato):
    os.makedirs(os.path.dirname(ruta),exist_ok=True); json.dump(dato,open(ruta,'w'))

def modelo(nombre,els,tex,display):
    escribir(f'{P}/models/item/{nombre}.json',{'textures':{'0':f'casino:item/{tex}','particle':f'casino:item/{tex}'},'elements':els,'display':display})
    escribir(f'{P}/items/{nombre}.json',{'model':{'type':'minecraft:model','model':f'casino:item/{nombre}'}})

def textura(d,nombre,parche=False):
    img=Image.open(io.BytesIO(base64.b64decode(d['textures'][0]['source'].split(',')[1]))).convert('RGBA')
    if parche:
        for x in range(248,256):
            for y in range(248,256): img.putpixel((x,y),(240,232,214,255))
    os.makedirs(f'{P}/textures/item',exist_ok=True); img.save(f'{P}/textures/item/{nombre}.png')

shutil.rmtree('resourcepack',ignore_errors=True)
d=json.load(open('modelos/lucky-sevens-slot-machine.bbmodel'))
tw,th=d['resolution']['width'],d['resolution']['height']
textura(d,'maquina',parche=True)
palanca=lambda n:n.startswith('lever_arm') or n.startswith('lever_knob')
cab=[];pal=[]
for e in d['elements']:
    n=e['name']
    if palanca(n): pal.append(elemento(e,(8,8,8),(12.6,20,2),tw,th,None))
    else: cab.append(elemento(e,(8,0,8),(0,0,0),tw,th,[249,249,255,255] if n.startswith('reel') and n.endswith('_glow') else None))
gui={'gui':{'rotation':[20,200,0],'scale':[0.6,0.6,0.6],'translation':[0,-3,0]},'ground':{'scale':[0.4,0.4,0.4]}}
modelo('maquina',cab,'maquina',gui)
modelo('palanca',pal,'maquina',{})

c=json.load(open('modelos/moneda_casino.bbmodel'))
textura(c,'moneda')
S=1
modelo('moneda',[elemento(e,(8,0,8),(0,0,0),32,32,None) for e in c['elements']],'moneda',
  {'gui':{'scale':[1.25,1.25,1.25]},'ground':{'scale':[0.5,0.5,0.5]},
   'thirdperson_righthand':{'scale':[0.45,0.45,0.45]},'firstperson_righthand':{'scale':[0.6,0.6,0.6]}})
S=0.5
t=json.load(open('modelos/estatua_casino.bbmodel'))
textura(t,'estatua')
modelo('estatua',[elemento(e,(8,0,8),(0,0,0),64,64,None) for e in t['elements']],'estatua',gui)
escribir('resourcepack/pack.mcmeta',{'pack':{'description':'Casino: maquina y moneda','min_format':75,'max_format':104}})
print('ok',len(cab),len(pal))

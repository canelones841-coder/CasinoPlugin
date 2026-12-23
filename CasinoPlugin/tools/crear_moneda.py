import json,base64,io,uuid,math
from PIL import Image,ImageDraw
T=32
img=Image.new('RGBA',(T,T),(0,0,0,0)); d=ImageDraw.Draw(img)
d.rectangle([0,0,23,23],fill=(176,112,20,255))
d.ellipse([0,0,23,23],fill=(150,92,14,255))
d.ellipse([1,1,22,22],fill=(255,214,70,255))
d.ellipse([3,3,20,20],fill=(232,168,32,255))
d.ellipse([4,4,19,19],fill=(250,196,48,255))
seven=[(7,6),(16,6),(16,9),(12,18),(9,18),(13,9),(7,9)]
d.polygon([(x+1,y+1) for x,y in seven],fill=(120,20,20,255))
d.polygon(seven,fill=(214,40,40,255))
for x,y in [(5,8),(6,6),(8,4)]: img.putpixel((x,y),(255,246,190,255))
d.rectangle([24,0,31,31],fill=(196,134,24,255))
for y in range(0,32,2): d.line([24,y,31,y],fill=(255,208,64,255))
b=io.BytesIO(); img.save(b,'PNG')
# disco: filas de un circulo de diametro 12 (x 2..14)
rows=[(2,3,6),(3,4,4),(4,5,3),(5,11,2),(11,12,3),(12,13,4),(13,14,6)]
els=[]
for i,(y0,y1,x0) in enumerate(rows):
    x1=16-x0
    u=lambda x:(x-2)*2
    v=lambda y:(14-y)*2
    face=[u(x0),v(y1),u(x1),v(y0)]
    back=[u(16-x1),v(y1),u(16-x0),v(y0)]
    faces={'north':face,'south':back,'east':[24,0,28,(y1-y0)*2],'west':[24,0,28,(y1-y0)*2],'up':[24,0,32,4],'down':[24,0,32,4]}
    els.append({"name":f"disco{i}","box_uv":False,"type":"cube","uuid":str(uuid.uuid5(uuid.NAMESPACE_DNS,f'moneda{i}')),
      "from":[x0-8,y0,-1],"to":[x1-8,y1,1],"origin":[0,8,0],"faces":{k:{"uv":f,"texture":0} for k,f in faces.items()}})
m={"meta":{"format_version":"4.10","model_format":"free","box_uv":False},"name":"moneda_casino","resolution":{"width":T,"height":T},
"elements":els,"outliner":[e['uuid'] for e in els],
"textures":[{"name":"moneda_casino.png","id":"0","width":T,"height":T,"uv_width":T,"uv_height":T,"uuid":str(uuid.uuid5(uuid.NAMESPACE_DNS,'tex')),
"source":"data:image/png;base64,"+base64.b64encode(b.getvalue()).decode()}]}
json.dump(m,open('modelos/moneda_casino.bbmodel','w'),indent=1)

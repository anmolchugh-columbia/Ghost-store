"""Create original code-drawn launcher art using only the Python standard library."""
from pathlib import Path
import struct,zlib
GLYPHS={'B':['11110','10001','10001','11110','10001','10001','11110'],'L':['10000','10000','10000','10000','10000','10000','11111'],'A':['01110','10001','10001','11111','10001','10001','10001'],'C':['01111','10000','10000','10000','10000','10000','01111'],'K':['10001','10010','10100','11000','10100','10010','10001'],'I':['11111','00100','00100','00100','00100','00100','11111'],'N':['10001','11001','11001','10101','10011','10011','10001'],'E':['11111','10000','10000','11110','10000','10000','11111'],'R':['11110','10001','10001','11110','10100','10010','10001'],'Y':['10001','10001','01010','00100','00100','00100','00100'],'/':['00001','00010','00010','00100','01000','01000','10000'],' ':['00000']*7}
def chunk(t,data):return struct.pack('!I',len(data))+t+data+struct.pack('!I',zlib.crc32(t+data)&0xffffffff)
for name,w,h,scale in [('banner',320,180,5),('icon',192,192,3)]:
 pixels=[[(8,14,22) if not 0<(x+y*.6)%170<35 else (16,44,61) for x in range(w)] for y in range(h)]
 for text,y,color in [('BLACKLINE',int(h*.29),(242,247,252)),('/ RALLY',int(h*.57),(69,225,237))]:
  x=(w-(len(text)*6-1)*scale)//2
  for letter in text:
   for gy,row in enumerate(GLYPHS[letter]):
    for gx,v in enumerate(row):
     if v=='1':
      for dy in range(scale):
       for dx in range(scale):pixels[y+gy*scale+dy][x+gx*scale+dx]=color
   x+=6*scale
 data=b''.join(b'\0'+bytes(c for pixel in row for c in pixel) for row in pixels)
 png=b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('!2I5B',w,h,8,2,0,0,0))+chunk(b'IDAT',zlib.compress(data))+chunk(b'IEND',b'')
 out=Path(__file__).parent/'res/drawable'/f'{name}.png';out.parent.mkdir(parents=True,exist_ok=True);out.write_bytes(png)

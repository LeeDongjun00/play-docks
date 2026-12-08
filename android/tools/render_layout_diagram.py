"""Render a layout diagram from ExportY700Layout's actual compiled geometry."""
import json, sys
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

source, output = map(Path, sys.argv[1:3])
components = json.loads(source.read_text(encoding='utf-8-sig'))
im = Image.new('RGB', (3040, 2000), '#080e16')
d = ImageDraw.Draw(im)
font_path = 'C:/Windows/Fonts/segoeui.ttf'
font = ImageFont.truetype(font_path, 38)
small = ImageFont.truetype(font_path, 28)
large = ImageFont.truetype(font_path, 58)
labels = {'BUTTON_RETURN_TO_MAIN':'HOME','BUTTON_L':'L','BUTTON_R':'R','BUTTON_SELECT':'SELECT','BUTTON_START':'START','BUTTON_PAUSE':'PAUSE','BUTTON_SWAP_SCREENS':'SWAP','BUTTON_QUICK_SAVE':'SAVE','BUTTON_QUICK_LOAD':'LOAD','BUTTON_MICROPHONE_TOGGLE':'MIC','BUTTON_FAST_FORWARD_TOGGLE':'FAST'}
for c in components:
    name=c['component'];x,y,w,h=[c[k] for k in ['x','y','width','height']]
    if name.endswith('SCREEN'):
        d.rounded_rectangle((x,y,x+w,y+h),radius=8,fill='#101c28',outline='#2c4052',width=2)
        d.text((x+w/2,y+h/2-24), 'TOP SCREEN' if name=='TOP_SCREEN' else 'TOUCH SCREEN',font=large,fill='#d4e5ee',anchor='mm')
        d.text((x+w/2,y+h/2+52),f'{w} × {h}  /  4:3',font=font,fill='#597689',anchor='mm')
    elif name=='BUTTONS':
        for label,px,py in [('X',.5,.18),('Y',.18,.5),('B',.5,.82),('A',.82,.5)]:
            cx=x+w*px;cy=y+h*py;r=w*.17
            d.ellipse((cx-r,cy-r,cx+r,cy+r),fill='#172331',outline='#3e576c',width=3)
            d.text((cx,cy),label,font=large,anchor='mm',fill='#57ddca' if label=='A' else '#e4edf5')
    elif name=='DPAD':
        d.rounded_rectangle((x+w*.36,y+4,x+w*.64,y+h-4),radius=8,fill='#172331',outline='#3e576c',width=2)
        d.rounded_rectangle((x+4,y+h*.36,x+w-4,y+h*.64),radius=8,fill='#172331',outline='#3e576c',width=2)
        d.rectangle((x+w*.38,y+h*.37,x+w*.62,y+h*.63),fill='#172331')
        for label,px,py in [('▲',.5,.18),('◀',.18,.5),('▼',.5,.82),('▶',.82,.5)]:
            cx=x+w*px;cy=y+h*py;r=18
            points = {'▲':[(cx,cy-r),(cx-r,cy+r),(cx+r,cy+r)],'▼':[(cx,cy+r),(cx-r,cy-r),(cx+r,cy-r)],'◀':[(cx-r,cy),(cx+r,cy-r),(cx+r,cy+r)],'▶':[(cx+r,cy),(cx-r,cy-r),(cx-r,cy+r)]}
            d.polygon(points[label],fill='#57ddca')
    else:
        d.ellipse((x,y,x+w,y+h),fill='#172331',outline='#3e576c',width=2)
        d.text((x+w/2,y+h/2),labels.get(name,name),font=small if len(labels.get(name,''))>2 else large,anchor='mm',fill='#cfdee8')
d.text((36,1952),'Y700  /  LANDSCAPE',font=small,fill='#4f6e82')
d.text((3004,1952),'LAYOUT DIAGRAM · NOT A DEVICE SCREENSHOT',font=small,fill='#4f6e82',anchor='ra')
im.resize((1520,1000),Image.Resampling.LANCZOS).save(output)
print(output)

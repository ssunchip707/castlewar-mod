"""임시 거인 스킨(64x64, 플레이어 스킨 배치) 생성. GPT 텍스처가 오면 교체."""
import random, sys, os
from PIL import Image

OUT = sys.argv[1]
K = {  # id: (skin, hair or None, eye, style)
 # pure_small: 직접 만든 GeckoLib 모델 텍스처 사용 (tools/titan_model)
 'pure_medium': (0xD9A385, None, 0x302010, 'grin'),
 'pure_large': (0xC98F72, 0x3A2A1A, 0x302010, 'grin'),
 'pure_fat': (0xF0C2A8, 0x8A6A40, 0x302010, 'grin'),
 'abnormal_runner': (0xD8A890, 0x222222, 0x101010, 'wide'),
 'abnormal_crawler': (0xCFA088, 0x6A4A30, 0x101010, 'wide'),
 'attack_titan': (0xB9785C, 0x2A1A10, 0x33AA55, 'teeth'),
 'female_titan': (0xE6B9A0, 0xE8D070, 0x4488CC, 'calm'),
 'jaw_titan': (0x8A5A44, 0xD8C8A0, 0xFFE070, 'teeth'),
 'cart_titan': (0x9C7A64, 0x5A3A2A, 0x101010, 'calm'),
 'warhammer_titan': (0xDDD6CC, 0xF4F0EA, 0x99CCFF, 'mask'),
 'armored_titan': (0xD8D2C4, None, 0xFFB040, 'armor'),
 'beast_titan': (0x8A6A4E, 0x6A4A30, 0x202020, 'fur'),
 'colossal_titan': (0xB0453A, None, 0xFFFFFF, 'muscle'),
 'founding_titan': (0xE0D8C8, 0x2A1A10, 0x202020, 'bone'),
}
def rgb(c, f=1.0):
    return (max(0,min(255,int(((c>>16)&255)*f))), max(0,min(255,int(((c>>8)&255)*f))), max(0,min(255,int((c&255)*f))), 255)
REGIONS = [(0,0,32,16),(16,16,40,32),(40,16,56,32),(0,16,16,32),(16,48,32,64),(32,48,48,64)]
for kid,(skin,hair,eye,style) in K.items():
    rnd = random.Random(kid)
    im = Image.new('RGBA',(64,64),(0,0,0,0))
    px = im.load()
    for (x0,y0,x1,y1) in REGIONS:
        for x in range(x0,x1):
            for y in range(y0,y1):
                f = 1.0 + (rnd.random()-0.5)*0.08
                if style=='fur': f = 0.8 + rnd.random()*0.35
                if style=='muscle' and (x%3==0): f = 0.75
                if style in ('armor','mask','bone') and ((x//4+y//4)%2==0): f = 0.88
                px[x,y] = rgb(skin,f)
    # 머리카락: 머리 윗면 + 옆/뒤 윗부분
    if hair is not None:
        for x in range(8,16):
            for y in range(0,8): px[x,y]=rgb(hair,0.9+rnd.random()*0.2)
        for x in range(0,32):
            for y in range(8,16):
                side = x<8 or x>=16
                if (side and y<13) or (8<=x<16 and y<9):
                    px[x,y]=rgb(hair,0.85+rnd.random()*0.25)
        if style in ('calm','teeth') and kid in ('female_titan','attack_titan','jaw_titan'):
            for x in range(24,32):
                for y in range(8,16): px[x,y]=rgb(hair,0.85+rnd.random()*0.25)
    # 얼굴 (앞면 8..15, 8..15)
    white=(240,240,230,255); dark=(40,20,20,255); teeth=(250,245,225,255)
    for ex in (9,13):
        px[ex,11]=white; px[ex+1,11]=rgb(eye)
    if style in ('grin','wide'):
        for x in range(9,15): px[x,13]=dark
        for x in range(9,15,1): px[x,14]=teeth if x%2==0 else dark
        if style=='wide':
            px[8,13]=dark; px[15,13]=dark
    elif style=='teeth':
        for x in range(9,15): px[x,13]=teeth if x%2 else dark; px[x,14]=dark
    elif style=='calm':
        for x in range(10,14): px[x,14]=rgb(skin,0.6)
    elif style in ('mask','armor'):
        for x in range(8,16): px[x,12]=rgb(skin,0.6)
        for x in range(10,14): px[x,14]=rgb(skin,0.5)
    elif style=='muscle':
        for x in range(9,15): px[x,13]=teeth; px[x,14]=teeth
    elif style=='bone':
        for x in range(9,15): px[x,13]=teeth if x%2 else dark
    # 코 그림자
    px[11,12]=rgb(skin,0.8); px[12,12]=rgb(skin,0.8)
    # 몸통 아래 (바지선 없음, 살짝 어둡게)
    for x in range(20,28):
        for y in range(28,32): px[x,y]=rgb(skin,0.85)
    im.save(os.path.join(OUT, kid+'.png'))
print('ok', len(K))

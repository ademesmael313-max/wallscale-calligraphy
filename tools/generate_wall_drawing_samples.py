#!/usr/bin/env python3
"""Generate original monochrome wall-drawing templates for pen tracing.

All drawings are original SVG line art composed in this file. SVG paths are
preserved as editable masters; large PNGs are used by the wall-scale tiler.
Requires npm ci --prefix tools for @resvg/resvg-js.
"""
from __future__ import annotations
import json
import os
import subprocess
from pathlib import Path
from xml.sax.saxutils import escape

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / 'app/src/main/assets/wall_drawings'
THUMBS = ROOT / 'app/src/main/res/drawable-nodpi'
CATALOG = ROOT / 'app/src/main/java/com/wallscale/calligraphy/WallDrawingCatalog.kt'
NODE_ENV = os.environ.copy()
NODE_ENV['NODE_PATH'] = str(ROOT / 'tools/node_modules') + os.pathsep + NODE_ENV.get('NODE_PATH', '')
W, H = 1600, 1800
INK = '#252321'
PAPER = '#FFFEFB'

DESIGNS = [
('wildflower_bouquet','Wildflower Bouquet','Botanical · flowers'),
('monstera_leaf','Monstera Leaf','Botanical · tropical'),
('fern_frond','Fern Frond','Botanical · foliage'),
('olive_branch','Olive Branch','Botanical · branches'),
('butterfly_pair','Butterfly Pair','Nature · insects'),
('birds_on_branch','Birds on a Branch','Nature · birds'),
('mountain_sunrise','Mountain Sunrise','Landscape · mountains'),
('rolling_waves','Rolling Waves','Landscape · ocean'),
('little_sailboat','Little Sailboat','Landscape · coastal'),
('rainbow_clouds','Rainbow and Clouds','Playful · sky'),
('flower_vase','Flowers in a Vase','Botanical · still life'),
('potted_plant','Potted Plant','Botanical · home'),
('woodland_mushrooms','Woodland Mushrooms','Nature · woodland'),
('desert_cactus','Desert Cactus','Nature · desert'),
('sitting_cat','Sitting Cat','Animals · cat'),
('koi_pond','Koi Pond','Animals · fish'),
('woodland_deer','Woodland Deer','Animals · forest'),
('city_rooftops','City Rooftops','Architecture · city'),
('arched_doorway','Arched Doorway','Architecture · entryway'),
('citrus_branch','Citrus Branch','Botanical · fruit'),
('jungle_leaves','Jungle Leaves','Botanical · tropical'),
('swan_on_pond','Swan on a Pond','Animals · birds'),
('hot_air_balloon','Hot Air Balloon','Playful · sky'),
('geometric_sunroom','Geometric Sunroom','Architecture · geometry'),
]

def path(d, width=9):
    return f'<path d="{d}" fill="none" stroke="{INK}" stroke-width="{width}" stroke-linecap="round" stroke-linejoin="round"/>'

def circle(cx,cy,r,width=8):
    return f'<circle cx="{cx}" cy="{cy}" r="{r}" fill="none" stroke="{INK}" stroke-width="{width}"/>'

def ellipse(cx,cy,rx,ry,width=8,rot=0):
    return f'<ellipse cx="{cx}" cy="{cy}" rx="{rx}" ry="{ry}" transform="rotate({rot} {cx} {cy})" fill="none" stroke="{INK}" stroke-width="{width}"/>'

def draw(slug):
    a=[]
    if slug=='wildflower_bouquet':
        a += [path('M800 1370 C770 1120 790 820 800 470'),path('M790 1100 C650 1010 590 850 570 690'),path('M800 1190 C960 1070 1035 900 1050 740'),path('M786 950 C675 900 640 795 630 735'),path('M835 1000 C915 925 960 845 975 780')]
        for cx,cy,r in [(800,425,95),(570,650,72),(1050,700,86),(630,700,56),(975,745,58)]:
            for ang in range(0,360,60):
                a.append(ellipse(cx,cy-r*.62,r*.29,r*.55,6,ang))
            a.append(circle(cx,cy,24,7))
        a += [path('M720 1060 C640 1010 600 1040 610 1110 C675 1120 715 1095 720 1060z'),path('M875 1090 C950 1020 1000 1040 1005 1110 C940 1140 900 1120 875 1090z'),path('M650 880 C565 830 525 860 540 925 C605 940 640 920 650 880z')]
    elif slug=='monstera_leaf':
        a += [path('M800 1390 C780 1120 805 800 800 410 C1110 510 1290 820 1240 1110 C1200 1340 970 1450 800 1390z',11)]
        for d in ['M800 1360 C850 1110 1000 790 1195 590','M820 1240 C1010 1240 1120 1170 1200 1050','M835 1110 C1000 1080 1100 1000 1160 900','M815 970 C960 925 1040 850 1080 760','M805 820 C900 760 950 690 980 620','M810 1190 C690 1180 600 1110 540 1010','M800 1010 C680 970 610 900 570 810','M800 850 C720 790 680 720 665 650']:
            a.append(path(d,7))
        for d in ['M905 1110 C900 1040 945 1010 985 1045','M1005 940 C990 865 1030 830 1070 860','M895 790 C885 720 920 690 955 715','M700 1090 C710 1025 680 995 640 1015','M700 900 C710 835 680 805 645 820']:
            a.append(path(d,8))
    elif slug=='fern_frond':
        a.append(path('M770 1430 C800 1160 800 850 840 390',12))
        for i in range(12):
            y=1320-i*73; length=95+i*16
            a.append(path(f'M{790+i*3} {y} C{790-length*.55:.0f} {y-20} {790-length:.0f} {y-95} {790-length-20:.0f} {y-145}'))
            a.append(path(f'M{800+i*3} {y-3} C{800+length*.55:.0f} {y-25} {800+length:.0f} {y-100} {820+length:.0f} {y-150}'))
    elif slug=='olive_branch':
        a += [path('M310 1340 C560 1110 800 850 1290 390',12)]
        for i in range(11):
            t=i/10; x=380+840*t; y=1270-800*t
            a.append(ellipse(x-55,y-38,77,28,7,-35))
            a.append(ellipse(x+42,y+30,76,27,7,145))
            a.append(path(f'M{x-110} {y-55} Q{x-50} {y-42} {x} {y}',4))
            a.append(path(f'M{x} {y} Q{x+40} {y+15} {x+112} {y+60}',4))
            if i%2==0:a.append(ellipse(x+68,y+76,13,22,6,-25))
    elif slug=='butterfly_pair':
        for cx,cy,s in [(580,740,1.0),(1050,1080,.78)]:
            a.append(path(f'M{cx} {cy-120*s} C{cx-20*s} {cy-40*s} {cx-18*s} {cy+60*s} {cx} {cy+130*s}',8))
            a.append(path(f'M{cx-5*s} {cy-10*s} C{cx-95*s} {cy-155*s} {cx-245*s} {cy-105*s} {cx-180*s} {cy+15*s} C{cx-125*s} {cy+90*s} {cx-55*s} {cy+35*s} {cx-5*s} {cy+20*s} C{cx-115*s} {cy+40*s} {cx-145*s} {cy+190*s} {cx-45*s} {cy+145*s}'))
            a.append(path(f'M{cx+5*s} {cy-10*s} C{cx+95*s} {cy-155*s} {cx+245*s} {cy-105*s} {cx+180*s} {cy+15*s} C{cx+125*s} {cy+90*s} {cx+55*s} {cy+35*s} {cx+5*s} {cy+20*s} C{cx+115*s} {cy+40*s} {cx+145*s} {cy+190*s} {cx+45*s} {cy+145*s}'))
            a.append(path(f'M{cx-5*s} {cy-100*s} Q{cx-80*s} {cy-200*s} {cx-110*s} {cy-150*s} M{cx+5*s} {cy-100*s} Q{cx+80*s} {cy-200*s} {cx+110*s} {cy-150*s}',5))
    elif slug=='birds_on_branch':
        a += [path('M280 1280 C550 1150 850 1210 1320 890',15),path('M540 1185q-120-180-235-150M880 1135q100-160 230-190')]
        for cx,cy,s in [(570,800,1),(1020,700,.82)]:
            a += [path(f'M{cx-110*s} {cy+25*s} C{cx-90*s} {cy-85*s} {cx+25*s} {cy-105*s} {cx+110*s} {cy-10*s} C{cx+75*s} {cy+105*s} {cx-55*s} {cy+130*s} {cx-110*s} {cy+25*s}z',8),path(f'M{cx-40*s} {cy-35*s} Q{cx+20*s} {cy-100*s} {cx+85*s} {cy-20*s} Q{cx+15*s} {cy+30*s} {cx-40*s} {cy-35*s}z',6),path(f'M{cx+105*s} {cy-12*s} l{60*s} {15*s} l{-60*s} {18*s}',6),circle(cx-45*s,cy-5*s,6,5),path(f'M{cx-15*s} {cy+110*s}l-10 40m45-40 10 40',5)]
    elif slug=='mountain_sunrise':
        a += [circle(800,590,145,9),path('M190 1260 L520 800 L700 1040 L1010 610 L1420 1260',12),path('M260 1260 L570 900 L690 1050 L1015 690 L1360 1260',7),path('M190 1260 Q400 1210 590 1260 T990 1260 T1420 1260',9),path('M260 1350 Q470 1300 680 1350 T1100 1350 T1400 1340',6)]
        for x,y in [(400,590),(1230,520),(370,770),(1280,850)]:
            a.append(path(f'M{x-25} {y}q25-22 50 0q-25 22-50 0m25-14v28',5))
        for x in range(590,1010,60): a.append(path(f'M{x} 1090v100',5))
    elif slug=='rolling_waves':
        a += [path('M150 990 C330 820 500 820 690 990 S1050 1160 1450 900',12),path('M150 1120 C350 950 520 950 710 1120 S1080 1280 1450 1030',9),path('M170 1260 C360 1100 550 1100 750 1260 S1120 1390 1430 1190',7)]
        for x,y in [(380,740),(1170,700)]:
            a += [path(f'M{x-65} {y}q65-65 130 0q-65 65-130 0',6),circle(x,y,8,5)]
        for x,y,r in [(400,1390,34),(500,1440,22),(1180,1410,30),(1280,1360,20)]:a.append(circle(x,y,r,6))
    elif slug=='little_sailboat':
        a += [path('M500 1110 L500 560 L940 1080 Z',11),path('M530 1080 L900 1030 L1010 1080 Z',9),path('M390 1120 Q700 1210 1050 1120 Q1250 1080 1390 1130',10),path('M300 1250 Q510 1330 720 1250 T1140 1250 T1430 1250',7),path('M360 1370 Q560 1440 770 1370 T1190 1370 T1430 1370',6),circle(1180,520,75,7)]
    elif slug=='rainbow_clouds':
        for r in [430,365,300,235]: a.append(path(f'M{800-r} 1000 A{r} {r} 0 0 1 {800+r} 1000',10 if r==430 else 7))
        for cx,cy in [(370,1020),(1230,1020)]:
            a += [circle(cx-65,cy,65,8),circle(cx,cy-40,85,8),circle(cx+75,cy,62,8),path(f'M{cx-125} {cy+35} Q{cx} {cy+70} {cx+130} {cy+35}',8)]
        for x,y in [(470,650),(1130,650),(530,490),(1070,490)]:a.append(path(f'M{x} {y-24}l8 18 20 3-15 12 5 20-18-11-18 11 5-20-15-12 20-3z',5))
    elif slug=='flower_vase':
        a += [path('M600 1020 L640 1410 Q800 1480 960 1410 L1000 1020 Q800 1090 600 1020z',10),path('M610 1080 Q800 1130 990 1080',6)]
        for cx,cy in [(680,690),(800,520),(930,700),(570,820),(1050,850)]:
            a.append(path(f'M800 1050 Q{(800+cx)//2} 880 {cx} {cy+70}',7))
            for ang in range(0,360,72):a.append(ellipse(cx,cy-48,27,57,5,ang))
            a.append(circle(cx,cy,18,6))
        a += [path('M720 900q-100-80-130-10q80 65 130 10z'),path('M875 870q110-90 145-15q-80 75-145 15z')]
    elif slug=='potted_plant':
        a += [path('M600 1060 L670 1430 Q800 1480 930 1430 L1000 1060 Z',10),path('M600 1060h400',8),path('M800 1070V470',10)]
        for i,(y,side) in enumerate([(980,-1),(880,1),(780,-1),(680,1),(580,-1)]):
            x=800+side*(90+i*15)
            a.append(path(f'M800 {y+120} Q{x} {y+70} {x} {y} Q{x+side*120} {y-70} {x+side*175} {y+10} Q{x+side*130} {y+115} 800 {y+120}z',7))
            a.append(path(f'M800 {y+115} Q{x+side*60} {y+55} {x+side*135} {y+12}',4))
    elif slug=='woodland_mushrooms':
        for cx,base,s in [(480,1280,1),(800,1340,1.35),(1130,1270,.9)]:
            top=base-250*s
            a += [path(f'M{cx-115*s} {top+120*s} Q{cx} {top-20*s} {cx+115*s} {top+120*s} Q{cx} {top+165*s} {cx-115*s} {top+120*s}z',9),path(f'M{cx-55*s} {top+135*s} Q{cx-40*s} {base-35*s} {cx} {base} Q{cx+40*s} {base-35*s} {cx+55*s} {top+135*s}',8),path(f'M{cx-95*s} {top+122*s} Q{cx} {top+155*s} {cx+95*s} {top+122*s}',5)]
            for dx in [-50,0,50]:a.append(circle(cx+dx*s,top+90*s,7*s,4))
        a += [path('M250 1390q90-55 180 0m730 0q90-55 180 0',6)]
        for x,y in [(330,1370),(1280,1360),(620,1460),(980,1460)]:a.append(path(f'M{x} {y}q-30-40-60-8q30 32 60 8q30-32 60 8q-30 35-60 0z',5))
    elif slug=='desert_cactus':
        a += [path('M800 1350V610 Q800 500 900 500 Q1000 500 1000 620 V760 Q1000 840 1080 840 Q1160 840 1160 760 V680',13),path('M800 860 Q800 770 710 770 Q620 770 620 870 V1000',13),path('M300 1370 Q550 1290 800 1370 T1300 1370',7),circle(1120,480,88,8)]
        for x,y in [(800,680),(800,930),(800,1170),(960,580),(1000,700),(620,870),(620,960)]:a.append(path(f'M{x-14} {y-18}l14 18-14 18m28-36-14 18 14 18',4))
        a += [path('M400 1270l-28-55m28 55 35-45M1210 1270l-30-55m30 55 32-45',5)]
    elif slug=='sitting_cat':
        a += [path('M520 1260 C470 1150 500 980 600 900 L570 650 L750 770 Q850 735 950 770 L1130 650 L1090 930 C1190 1030 1180 1220 1080 1310 Q900 1430 680 1320 Q600 1290 520 1260z',12),path('M520 1220 C350 1370 430 1490 600 1420 Q690 1390 670 1320',11),path('M650 1010 Q700 950 750 1010 M900 1010 Q950 950 1000 1010',7),path('M780 1090 Q830 1140 880 1090 M830 1140v35',7),path('M760 1180q-140-30-240 5m250 25q-150 0-245 45m345-70q140-30 240 5m-250 25q150 0 245 45',5),path('M680 1300q150 70 300 0',7)]
    elif slug=='koi_pond':
        a += [path('M270 830 C420 560 820 570 980 790 C1130 1010 900 1210 650 1080 C470 990 510 800 680 770 C850 740 930 900 820 980 C720 1050 650 960 720 900',10),path('M270 830l-110-85v170z',8),circle(400,760,9,5),path('M1300 1080 C1150 810 750 820 590 1040 C430 1260 660 1460 910 1330 C1090 1240 1050 1050 880 1020 C710 990 630 1150 740 1230 C840 1300 910 1210 840 1150',10),path('M1300 1080l110-85v170z',8),circle(1170,1010,9,5),path('M320 530q75-75 150 0t150 0M950 1390q75-75 150 0t150 0',6)]
    elif slug=='woodland_deer':
        a += [path('M500 1300 Q470 1120 570 1000 Q680 900 860 970 Q1000 930 1090 1050 Q1170 1170 1100 1300 L1060 1450 M650 1280 L630 1460 M900 1280 L920 1460 M1080 1260 L1160 1410',12),path('M560 1010 Q500 850 570 690 L650 800 Q730 735 825 800 Q900 860 860 970',10),path('M570 700 Q440 590 420 450 Q540 520 620 675 M640 700 Q700 540 820 470 Q800 620 700 760',9),path('M610 870q45-40 90 0',6),circle(710,870,8,5),path('M725 930q45 35 85 0',6),path('M350 1460q250-65 500 0t470 0',5)]
    elif slug=='city_rooftops':
        a += [path('M220 1370v-390h200v390M420 1370V780h240v590M660 1370V960h210v410M870 1370V650h240v720M1110 1370V890h270v480',10)]
        for x,y in [(270,1060),(350,1060),(480,900),(570,900),(480,1060),(570,1060),(920,790),(1010,790),(920,950),(1010,950),(1160,1030),(1260,1030)]:a.append(path(f'M{x} {y}v65',5))
        a += [path('M190 1370h1220M350 780l190-150 190 150M850 650l140-135 140 135',8),circle(800,420,100,8),path('M280 1450h1040',5)]
    elif slug=='arched_doorway':
        a += [path('M420 1430V780a380 380 0 0 1 760 0v650',12),path('M510 1430V790a290 290 0 0 1 580 0v640',7),path('M620 1430V805a180 180 0 0 1 360 0v625',6),path('M420 1430h760',10),circle(1010,1110,14,6)]
        for side in [-1,1]:
            x=800+side*470
            a += [path(f'M{x} 1380q{-side*10}-200 {side*80}-330 M{x} 1240q{-side*80}-85 {-side*135}-20q55 85 135 20z M{x+side*40} 1130q{side*70}-85 {side*140}-30q-30 90-140 30z',6)]
    elif slug=='citrus_branch':
        a += [path('M270 1330 C550 1160 840 880 1310 430',11)]
        for i in range(8):
            x=400+i*115;y=1220-i*95
            a.append(ellipse(x,y,78,37,7,-35))
            a.append(path(f'M{x-65} {y+40}q65-45 130-80',4))
        for x,y,r in [(570,1060,52),(960,735,63),(1160,555,48)]:
            a += [circle(x,y,r,8),path(f'M{x} {y-r}q-22-38 18-50m-18 50q-40-20-55-50m55 50q35-25 60-28',5),circle(x,y,9,4)]
    elif slug=='jungle_leaves':
        a += [path('M380 1450 Q450 980 780 430 M1220 1450 Q1120 950 820 420',12)]
        for i in range(8):
            y=1320-i*120; x=470+i*45
            a += [path(f'M{x} {y} Q{x-230} {y-20} {x-260} {y-170} Q{x-80} {y-195} {x} {y}z',8),path(f'M{x} {y}Q{x-125} {y-60} {x-240} {y-160}',5)]
            x2=1170-i*40
            a += [path(f'M{x2} {y} Q{x2+220} {y-25} {x2+250} {y-170} Q{x2+75} {y-195} {x2} {y}z',8),path(f'M{x2} {y}Q{x2+120} {y-60} {x2+230} {y-160}',5)]
    elif slug=='swan_on_pond':
        a += [path('M420 1030 C530 780 780 760 920 900 C1030 1010 960 1190 810 1210 C680 1230 580 1150 590 1040 C600 960 710 920 770 970 C830 1020 800 1090 740 1080',11),path('M910 900 Q960 720 1130 720 Q1210 725 1250 790 Q1150 800 1120 880',10),path('M1215 790l110 25-105 28',7),circle(1170,760,8,5),path('M300 1280 Q500 1230 700 1280 T1100 1280 T1400 1280 M340 1380 Q540 1330 740 1380 T1140 1380 T1400 1380',7),path('M580 1450q70-55 140 0t140 0t140 0',5)]
    elif slug=='hot_air_balloon':
        a += [path('M800 300 C480 300 470 690 800 950 C1130 690 1120 300 800 300z',11),path('M520 530q280 100 560 0M575 700q225 90 450 0M650 850q150 70 300 0',7),path('M700 850l-40 180h280l-40-180M660 1030h280v90H660z',9),path('M800 300v730M600 470l100 490M1000 470L900 960',5)]
        for x,y in [(350,550),(1250,600),(400,1120),(1200,1280)]:a.append(path(f'M{x} {y-22}l7 17 19 3-14 11 5 18-17-10-17 10 5-18-14-11 19-3z',5))
    elif slug=='geometric_sunroom':
        a += [path('M280 1420V570h1040v850M390 1420V680h820v740M500 1420V790h600v630',10),path('M280 570l520-300 520 300M390 680l410-235 410 235M500 790l300-170 300 170',8),path('M800 270v1150M280 990h1040M390 1080h820M500 1170h600',6),circle(800,490,55,7)]
    else:
        raise KeyError(slug)
    # Add delicate hand-drawn hatch ticks near the lower corners for a pen-
    # and-ink sketchbook finish, away from the central motif and tracing lines.
    for side in (0, 1):
        for row in range(5):
            x = 185 + row * 22 if side == 0 else 1415 - row * 22
            y = 1480 + (row % 2) * 20
            a.append(path(f'M{x} {y}l28 -34m-18 44l28 -34', 3))
    # Keep contours unfilled so the templates stay clear and easy to trace.
    return '\n'.join(a)

def kotlin_q(value: str) -> str:
    return '"' + value.replace('\\','\\\\').replace('"','\\"') + '"'

OUT.mkdir(parents=True, exist_ok=True)
THUMBS.mkdir(parents=True, exist_ok=True)
rows=[]
for index,(slug,title,category) in enumerate(DESIGNS,1):
    ident='wall_'+slug
    art=draw(slug)
    svg=f'''<svg xmlns="http://www.w3.org/2000/svg" width="{W}" height="{H}" viewBox="0 0 {W} {H}">
<!-- Original WallScale Calligraphy pen-and-ink sketch template. Copyright (C) 2026. -->
<metadata>Original monochrome hand-inked wall sketch for pen tracing in WallScale Calligraphy. Separate from devotional calligraphy. No third-party artwork used.</metadata>
<defs>
  <filter id="inkWobble" x="-2%" y="-2%" width="104%" height="104%">
    <feTurbulence type="fractalNoise" baseFrequency="0.024" numOctaves="2" seed="{index+11}" result="grain"/>
    <feDisplacementMap in="SourceGraphic" in2="grain" scale="6" xChannelSelector="R" yChannelSelector="G"/>
  </filter>
</defs>
<rect width="{W}" height="{H}" fill="{PAPER}"/>
<g fill="none" stroke="#6F6961" stroke-opacity=".28" stroke-width="4.5" stroke-linecap="round" stroke-linejoin="round" transform="translate(-112 -126) scale(1.14) translate(7 -5)">{art}</g>
<g transform="translate(-112 -126) scale(1.14)" filter="url(#inkWobble)">{art}</g>
</svg>'''
    svg_path=OUT/f'{ident}.svg'; svg_path.write_text(svg,encoding='utf-8')
    render='''const fs=require("fs");const {Resvg}=require("@resvg/resvg-js");const s=fs.readFileSync(process.argv[1],"utf8");process.stdout.write(new Resvg(s,{fitTo:{mode:"width",value:Number(process.argv[2])}}).render().asPng());'''
    master=subprocess.check_output(['node','-e',render,str(svg_path),'3000'],env=NODE_ENV)
    (OUT/f'{ident}.png').write_bytes(master)
    thumb=subprocess.check_output(['node','-e',render,str(svg_path),'480'],env=NODE_ENV)
    (THUMBS/f'{ident}.png').write_bytes(thumb)
    rows.extend([
        '        SampleArtwork(',
        f'            id = {kotlin_q(ident)},',
        f'            title = {kotlin_q(title)},',
        f'            subtitle = {kotlin_q("Pen sketch · "+category.split(" · ")[-1])},',
        '            arabic = "",',
        f'            assetPath = {kotlin_q("wall_drawings/"+ident+".png")},',
        f'            drawableRes = R.drawable.{ident},',
        '            attribution = "Original pen-and-ink sketch created for WallScale Calligraphy"',
        '        )'+(',' if index<len(DESIGNS) else '')
    ])
    print(f'{index:02d}/{len(DESIGNS)} {title} · {len(master):,} bytes')
source='''package com.wallscale.calligraphy

import com.wallscale.calligraphy.model.SampleArtwork

/** Original monochrome pen-tracing templates; intentionally separate from devotional calligraphy. */
internal object WallDrawingCatalog {
    val all: List<SampleArtwork> = listOf(
'''+ '\n'.join(rows)+'''\n    )
}
'''
CATALOG.write_text(source,encoding='utf-8')
print(f'Wall drawing count: {len(DESIGNS)}')
print('Full-size PNG total MiB:',round(sum(p.stat().st_size for p in OUT.glob('*.png'))/1048576,2))

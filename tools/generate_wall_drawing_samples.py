#!/usr/bin/env python3
"""Generate original monochrome wall-drawing templates for pen tracing.

All drawings are original SVG line art composed in this file. SVG paths are
preserved as editable masters; large PNGs are used by the wall-scale tiler.
Requires npm ci --prefix tools for @resvg/resvg-js.
"""
from __future__ import annotations
import json
import os
import random
import math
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

# Forty subject families, each with five distinct compositions, add 200 more
# original hand-inked templates while keeping the collection varied and useful.
EXTRA_SUBJECTS = [
    ('flower','Daisy Meadow','Botanical · flowers'),('flower','Tulip Garden','Botanical · flowers'),
    ('flower','Poppy Field','Botanical · flowers'),('flower','Camellia Stem','Botanical · flowers'),
    ('flower','Iris Study','Botanical · flowers'),('flower','Cosmos Spray','Botanical · flowers'),
    ('flower','Lavender Patch','Botanical · flowers'),('flower','Peony Branch','Botanical · flowers'),
    ('leaf','Palm Fronds','Botanical · foliage'),('leaf','Eucalyptus Spray','Botanical · foliage'),
    ('leaf','Ginkgo Leaves','Botanical · foliage'),('leaf','Maple Branch','Botanical · foliage'),
    ('leaf','Ivy Climber','Botanical · foliage'),('leaf','Fan Palm','Botanical · foliage'),
    ('fruit','Cherry Branch','Botanical · fruit'),('fruit','Pomegranate Bough','Botanical · fruit'),
    ('fruit','Pear Branch','Botanical · fruit'),('fruit','Apple Harvest','Botanical · fruit'),
    ('animal_cat','Curious Kitten','Animals · cat'),('animal_dog','Playful Puppy','Animals · dog'),
    ('animal_rabbit','Meadow Rabbit','Animals · rabbit'),('animal_fox','Forest Fox','Animals · fox'),
    ('animal_deer','Fawn in Ferns','Animals · deer'),('animal_owl','Little Owl','Animals · birds'),
    ('animal_turtle','Garden Tortoise','Animals · turtle'),('animal_squirrel','Acorn Squirrel','Animals · squirrel'),
    ('bird','Swallow Flight','Nature · birds'),('bird','Hummingbird Bloom','Nature · birds'),
    ('bird','Robin on a Twig','Nature · birds'),('bird','Sparrow Pair','Nature · birds'),
    ('landscape','Pine Ridge','Landscape · forest'),('landscape','Desert Dunes','Landscape · desert'),
    ('landscape','Lake Reflections','Landscape · lake'),('landscape','Waterfall Valley','Landscape · landscape'),
    ('architecture','Garden Cottage','Architecture · home'),('architecture','Greenhouse Window','Architecture · garden'),
    ('architecture','Round Window','Architecture · interiors'),
    ('sky','Kites in the Breeze','Playful · sky'),('sky','Cloud Parade','Playful · sky'),
    ('sky','Balloon Festival','Playful · sky'),
]
VARIANT_NAMES = ['Single Study','Gathered Cluster','Trailing Sketch','Circle Wreath','Wild Arrangement']


def flower_head(a, cx, cy, radius, petal_count, petal_style=0):
    for p in range(petal_count):
        angle = p * 360 / petal_count
        a.append(ellipse(cx, cy-radius*.62, radius*.27, radius*.56, 6, angle))
    a.append(circle(cx,cy,radius*.23,7))
    for spoke in range(4):
        angle=spoke*math.pi/2
        x1=cx+math.cos(angle)*radius*.27; y1=cy+math.sin(angle)*radius*.27
        x2=cx+math.cos(angle)*radius*.48; y2=cy+math.sin(angle)*radius*.48
        a.append(path(f'M{x1:.1f} {y1:.1f}l{x2-x1:.1f} {y2-y1:.1f}',3))


def sketch_leaf(a, x, y, length, angle, width=7):
    rad=math.radians(angle); dx=math.cos(rad)*length; dy=math.sin(rad)*length
    px=-math.sin(rad)*length*.30; py=math.cos(rad)*length*.30
    tipx=x+dx; tipy=y+dy
    a.append(path(f'M{x:.1f} {y:.1f} Q{x+dx*.28+px:.1f} {y+dy*.28+py:.1f} {tipx:.1f} {tipy:.1f} Q{x+dx*.68-px*.65:.1f} {y+dy*.68-py*.65:.1f} {x:.1f} {y:.1f}z',width))
    a.append(path(f'M{x:.1f} {y:.1f} Q{x+dx*.48:.1f} {y+dy*.48:.1f} {tipx:.1f} {tipy:.1f}',3))
    for t in (.32,.52,.7):
        bx=x+dx*t; by=y+dy*t
        a.append(path(f'M{bx:.1f} {by:.1f} q{px*.35:.1f} {py*.35:.1f} {px*.55:.1f} {py*.55:.1f}',2))


def draw_extra(family, subject_index, variant):
    """Create one deterministic original drawing with a theme-specific layout."""
    rng=random.Random(8300+subject_index*97+variant*131)
    a=[]
    if family=='flower':
        if variant==0:
            centers=[(800,490,105),(560,760,78),(1030,700,84),(720,930,58),(950,1000,65)]
        elif variant==1:
            centers=[(660,600,80),(830,480,112),(1010,650,78),(560,830,60),(960,900,58),(760,830,62)]
        elif variant==2:
            centers=[(520,520,60),(1100,580,82),(650,850,74),(1050,980,60),(760,1120,55)]
        elif variant==3:
            centers=[]
            for j in range(9):
                ang=math.radians(-90+j*40); centers.append((800+450*math.cos(ang),900+500*math.sin(ang),48+(j%3)*9))
        else:
            centers=[(520,800,88),(800,520,112),(1090,790,91),(680,1080,58),(940,1090,60)]
        for j,(cx,cy,r) in enumerate(centers):
            base=1370 if variant in (0,1,4) else 1320
            a.append(path(f'M{800+rng.randint(-60,60)} {base} Q{(cx+800)/2:.0f} {(cy+base)/2:.0f} {cx} {cy+int(r*.7)}',7))
            flower_head(a,cx,cy,r,5+(j+variant)%4)
            for side in (-1,1):
                lx=cx+side*r*.45; ly=cy+rng.randint(90,190)
                sketch_leaf(a,lx,ly,rng.randint(55,105),-55 if side<0 else 235,5)
        if variant in (1,4):
            a += [path('M590 1170 L635 1440 Q800 1510 965 1440 L1010 1170 Q800 1240 590 1170z',9),path('M600 1210q200 70 400 0',5)]
        elif variant==3:
            a.append(path('M800 1380a450 450 0 1 0 0-1',4))
    elif family=='leaf':
        if variant==0:
            a.append(path('M800 1430 Q780 900 800 390',11))
            n=11
            for j in range(n):
                y=1320-j*83; side=-1 if j%2==0 else 1
                sketch_leaf(a,800,y,220+(j%3)*35,-28 if side<0 else 208,8)
        elif variant==1:
            a.append(path('M370 1330 Q760 980 1240 430',12))
            for j in range(13):
                t=j/12; x=420+760*t; y=1280-790*t
                sketch_leaf(a,x,y,145+(j%3)*20,-45 if j%2==0 else 145,7)
        elif variant==2:
            a.append(path('M800 1410 C540 1170 1120 1000 780 760 C530 590 900 440 820 330',10))
            for j in range(14):
                t=j/13; x=780+70*math.sin(j*.8); y=1320-t*950
                sketch_leaf(a,x,y,90+(j%4)*16,-48 if j%2 else 135,6)
        elif variant==3:
            for j in range(12):
                ang=math.radians(j*30); x=800+400*math.cos(ang); y=900+500*math.sin(ang)
                sketch_leaf(a,x,y,145,math.degrees(ang)+90,7)
            a.append(ellipse(800,900,400,500,4))
        else:
            a.append(path('M800 1430V850M800 1110Q590 1060 500 820M800 1200Q1010 1130 1100 880M800 960Q650 900 625 670M800 1020Q970 950 990 690',10))
            for x,y,angle in [(760,1060,215),(700,970,210),(650,860,220),(850,1120,-35),(930,1010,-35),(990,880,-45),(770,800,215),(850,830,-35)]:sketch_leaf(a,x,y,rng.randint(105,180),angle,7)
    elif family=='fruit':
        a.append(path('M300 1330 C560 1180 800 930 1300 440',11))
        count=5+variant*2
        for j in range(count):
            t=(j+.5)/count; x=365+820*t; y=1260-800*t
            side=-1 if (j+variant)%2==0 else 1
            fx=x+side*rng.randint(35,95); fy=y+side*rng.randint(20,100)
            a.append(path(f'M{x} {y} Q{fx} {fy-90} {fx} {fy}',5))
            a.append(ellipse(fx,fy+45,rng.randint(38,58),rng.randint(48,67),8,rng.randint(-20,20)))
            sketch_leaf(a,x,y,rng.randint(80,135),-45 if side<0 else 145,6)
            a.append(path(f'M{fx} {fy-10}q-24-35 4-52q25 20 5 48',4))
    elif family.startswith('animal_'):
        species=family.split('_',1)[1]
        centers=[(800,920,1)] if variant in (0,2,4) else [(610,920,.75),(1030,900,.8)]
        for cx,cy,s in centers:
            def p(d,w=9): a.append(path(d,w))
            if species=='cat':
                p(f'M{cx-180*s} {cy+210*s} Q{cx-250*s} {cy+20*s} {cx-125*s} {cy-70*s} L{cx-155*s} {cy-270*s} L{cx-20*s} {cy-180*s} Q{cx} {cy-210*s} {cx+35*s} {cy-180*s} L{cx+170*s} {cy-270*s} L{cx+135*s} {cy-60*s} Q{cx+245*s} {cy+100*s} {cx+150*s} {cy+220*s} Q{cx} {cy+330*s} {cx-180*s} {cy+210*s}z',10)
                p(f'M{cx-100*s} {cy+10*s}q40-45 80 0m45 0q40-45 80 0m-105 65q30 25 60 0',6)
                p(f'M{cx-90*s} {cy+135*s}q-115-10-180 20m180 10q-115 15-175 55m270-85q115-10 180 20m-180 10q115 15 175 55',4)
                p(f'M{cx+145*s} {cy+190*s}q230 20 130 190q-60 75-175 10',9)
            elif species=='dog':
                p(f'M{cx-180*s} {cy+60*s}Q{cx-170*s} {cy-100*s} {cx} {cy-115*s}Q{cx+180*s} {cy-100*s} {cx+180*s} {cy+80*s}L{cx+140*s} {cy+230*s}L{cx+70*s} {cy+230*s}L{cx+50*s} {cy+80*s}L{cx-55*s} {cy+80*s}L{cx-75*s} {cy+230*s}L{cx-145*s} {cy+230*s}z',10)
                p(f'M{cx-95*s} {cy-90*s}Q{cx-220*s} {cy-210*s} {cx-180*s} {cy-10*s}m210-80Q{cx+90*s} {cy-230*s} {cx+160*s} {cy-25*s}',9)
                p(f'M{cx+170*s} {cy-55*s}q140-100 140 20q0 60-110 75m-70 0q60 75 120 0',7)
                a.append(circle(cx+70*s,cy-25*s,8*s,5))
            elif species=='rabbit':
                a.append(ellipse(cx-25*s,cy+115*s,165*s,105*s,9,-10)); a.append(circle(cx+115*s,cy-5*s,88*s,9))
                p(f'M{cx+65*s} {cy-65*s}Q{cx-5*s} {cy-300*s} {cx+90*s} {cy-240*s}Q{cx+135*s} {cy-160*s} {cx+120*s} {cy-90*s} M{cx+155*s} {cy-85*s}Q{cx+180*s} {cy-305*s} {cx+225*s} {cy-220*s}Q{cx+225*s} {cy-140*s} {cx+190*s} {cy-70*s}',9)
                a.append(circle(cx+145*s,cy-15*s,7*s,5)); p(f'M{cx+180*s} {cy+25*s}q-35 25-65 0',5)
            elif species=='fox':
                p(f'M{cx-220*s} {cy+180*s}Q{cx-195*s} {cy-100*s} {cx} {cy-70*s}Q{cx+175*s} {cy-60*s} {cx+230*s} {cy+80*s}L{cx+150*s} {cy+195*s}L{cx+70*s} {cy+195*s}L{cx+50*s} {cy+90*s}L{cx-100*s} {cy+100*s}L{cx-130*s} {cy+195*s}z',10)
                p(f'M{cx+75*s} {cy-60*s}L{cx+130*s} {cy-250*s}L{cx+235*s} {cy-90*s}Q{cx+185*s} {cy+30*s} {cx+75*s} {cy-60*s}z M{cx+120*s} {cy+75*s}q150 0 155 135q-95 95-200 0',8)
                a.append(circle(cx+160*s,cy-35*s,7*s,5))
            elif species=='deer':
                p(f'M{cx-150*s} {cy+155*s}Q{cx-195*s} {cy-10*s} {cx-85*s} {cy-100*s}L{cx+35*s} {cy-80*s}Q{cx+150*s} {cy-10*s} {cx+120*s} {cy+160*s}L{cx+90*s} {cy+290*s}m-180-130L{cx-115*s} {cy+290*s}m150-125L{cx+165*s} {cy+290*s}',10)
                p(f'M{cx-65*s} {cy-85*s}Q{cx-170*s} {cy-220*s} {cx-95*s} {cy-300*s}L{cx-25*s} {cy-185*s}Q{cx+25*s} {cy-325*s} {cx+90*s} {cy-270*s}L{cx+40*s} {cy-105*s}',9)
                p(f'M{cx-90*s} {cy-260*s}q-120-60-130-180q90 40 125 145m90 10q65-155 155-175q-10 105-140 175',6)
                a.append(circle(cx+5*s,cy-155*s,7*s,5))
            elif species=='owl':
                p(f'M{cx-170*s} {cy+220*s}Q{cx-225*s} {cy-30*s} {cx-130*s} {cy-185*s}L{cx-90*s} {cy-110*s}Q{cx} {cy-185*s} {cx+90*s} {cy-110*s}L{cx+135*s} {cy-185*s}Q{cx+230*s} {cy-10*s} {cx+165*s} {cy+220*s}Q{cx} {cy+310*s} {cx-170*s} {cy+220*s}z',10)
                for side in (-1,1):
                    x=cx+side*65*s;a.append(circle(x,cy-40*s,48*s,7));a.append(circle(x,cy-40*s,10*s,5))
                p(f'M{cx-20*s} {cy+5*s}l20 35 20-35 M{cx-100*s} {cy+235*s}l-30 65m140-65 30 65',6)
                for j in range(5):p(f'M{cx-125*s+j*55*s} {cy+105*s}q25 25 50 0',4)
            elif species=='turtle':
                a.append(ellipse(cx,cy+70*s,200*s,125*s,9));a.append(ellipse(cx,cy+35*s,130*s,90*s,7))
                p(f'M{cx+175*s} {cy+15*s}Q{cx+275*s} {cy-30*s} {cx+290*s} {cy+55*s}Q{cx+260*s} {cy+115*s} {cx+185*s} {cy+90*s} M{cx-135*s} {cy+155*s}l-50 65m100-45-30 70m170-70 30 70m100-90 50 60',8)
                for j in range(4):p(f'M{cx-55*s+j*40*s} {cy-30*s}l20 35-35 25',4)
                a.append(circle(cx+250*s,cy+35*s,6*s,5))
            else: # squirrel
                p(f'M{cx-150*s} {cy+210*s}Q{cx-210*s} {cy+40*s} {cx-70*s} {cy-55*s}Q{cx+60*s} {cy-110*s} {cx+95*s} {cy+40*s}Q{cx+140*s} {cy+180*s} {cx+25*s} {cy+235*s}z',9)
                p(f'M{cx-25*s} {cy-50*s}Q{cx-70*s} {cy-220*s} {cx+40*s} {cy-225*s}Q{cx+125*s} {cy-180*s} {cx+70*s} {cy-100*s}m-120 40q-95-120-165-30q-40 75 65 115',8)
                a.append(circle(cx+45*s,cy-145*s,7*s,5));p(f'M{cx+40*s} {cy+225*s}l-30 65m110-60 40 55',6)
                p(f'M{cx+95*s} {cy+90*s}q190-100 130-240q-35-75-105-35q-35 50 20 70',8)
    elif family=='bird':
        for j in range(1 if variant in (0,2) else 2):
            cx=560+j*480 if variant in (1,3) else 800+rng.randint(-90,90); cy=820+rng.randint(-90,90); s=1 if j==0 else .78
            a += [path(f'M{cx-150*s} {cy+30*s}Q{cx-95*s} {cy-145*s} {cx+40*s} {cy-90*s}Q{cx+150*s} {cy-30*s} {cx+105*s} {cy+85*s}Q{cx-20*s} {cy+160*s} {cx-150*s} {cy+30*s}z',9),path(f'M{cx-45*s} {cy-30*s}Q{cx+20*s} {cy-110*s} {cx+95*s} {cy-5*s}Q{cx+15*s} {cy+45*s} {cx-45*s} {cy-30*s}z',6),path(f'M{cx+95*s} {cy-30*s}l75 20-75 22',6),circle(cx+50*s,cy-42*s,7*s,5),path(f'M{cx-15*s} {cy+130*s}l-15 65m55-65 15 65',5)]
        a += [path('M250 1300Q800 1210 1350 1300',6),path('M520 1275q-60-120-150-135m560 145q60-120 150-135',5)]
    elif family=='landscape':
        variant_seed=subject_index%8
        a += [path(f'M130 1250L{350+variant*20} {760+variant_seed*14}L600 1110L{850+variant*12} {650+variant_seed*11}L1120 1080L1370 770L1480 1250',10),path('M160 1250Q400 1190 630 1250T1100 1250T1460 1250',8),path('M220 1370Q460 1300 700 1370T1180 1370T1430 1360',6)]
        a.append(circle(800+rng.randint(-280,280),530+rng.randint(-80,100),rng.randint(70,130),7))
        for j in range(7+variant):
            x=230+j*180; y=1180-rng.randint(10,140)
            a.append(path(f'M{x} {y}v-{rng.randint(100,210)}m0 55l-45 65m45-25 50 60m-50-10-40 65m40-25 55 60',5))
        for j in range(4):
            x=450+j*220; y=1030+j%2*90
            a.append(path(f'M{x} {y}q35-40 70 0q-35 40-70 0m35-20v40',4))
    elif family=='architecture':
        style=subject_index%3
        if style==0: # cottage
            a += [path('M360 1420V850L800 500L1240 850V1420Z',11),path('M650 1420V1050Q800 850 950 1050V1420M390 850L800 520L1210 850',7),path('M300 1420h1000',8)]
            for x in (490,1080):a += [path(f'M{x} 930h120v150h-120z',6),path(f'M{x+60} 930v150m-60-75h120',4)]
            a.append(path('M760 1420v-205q40-55 80 0v205',6))
        elif style==1: # greenhouse
            a += [path('M350 1430V650H1250V1430M300 650L800 350L1300 650M500 650V1430M800 650V1430M1050 650V1430M350 930H1250M350 1180H1250',9)]
            for x in (425,680,930,1130):a.append(path(f'M{x} 875q70-130 140 0v35h-140z M{x+70} 780v135',5))
        else: # window/arch
            a += [path('M370 1420V840a430 430 0 0 1 860 0v580M470 1420V850a330 330 0 0 1 660 0v570M570 1420V860a230 230 0 0 1 460 0v560',10),path('M370 1080h860M470 1090h660M570 1100h460',6)]
            for x in (550,800,1050):a.append(path(f'M{x} 900v160m-70-80h140',5))
        if variant%2:
            for side in (-1,1):
                x=800+side*535;a.append(path(f'M{x} 1400q-20-180 {side*70}-290m0 180q{side*80}-80 {side*125} 0q-60 70-125 0z',5))
    else: # sky / playful subjects
        if subject_index%3==0: # kites
            for j in range(1 if variant in (0,2) else 2):
                x=560+j*500;y=560+j*120;size=170 if j==0 else 125
                a += [path(f'M{x} {y-size}l{size} {size}l-{size} {size}l-{size} -{size}z M{x} {y-size}v{2*size}m-{size} -{size}l{size} {size}',8),path(f'M{x} {y+size}q-100 100 10 180q100 80 0 170',5)]
        elif subject_index%3==1: # clouds and breeze
            for x,y,s in [(380,850,1),(800,650,1.15),(1170,930,.85)]:
                a += [circle(x-65*s,y,60*s,7),circle(x,y-40*s,80*s,7),circle(x+75*s,y,58*s,7),path(f'M{x-120*s} {y+35*s}q120 45 {x+130*s} {y+35*s}',7)]
            for y in (1130,1240,1350):a.append(path(f'M300 {y}q240-75 470 0t470 0t260 0',5))
        else: # balloon cluster
            n=1 if variant in (0,2) else 3
            for j in range(n):
                x=460+j*(680//max(1,n-1)) if n>1 else 800;y=700+(j%2)*150;r=130 if j==0 else 90
                a += [path(f'M{x} {y-r}C{x-r*1.5} {y-r} {x-r*1.4} {y+r*.5} {x} {y+r}C{x+r*1.4} {y+r*.5} {x+r*1.5} {y-r} {x} {y-r}z',8),path(f'M{x-r*.55} {y}q{r*.55} 35 {r*1.1} 0M{x-r*.35} {y+r*.7}l-15 80h30l-15-80',5),path(f'M{x} {y-r}v{r*1.7}',4)]
        for x,y in [(310,430),(1290,500),(380,1150),(1220,1250)]:a.append(path(f'M{x} {y-20}l7 16 18 3-13 11 4 18-16-9-16 9 4-18-13-11 18-3z',4))
    # Small corner hatching gives the page a sketchbook finish without
    # crossing the motif or being clipped when the artwork is scaled up.
    for x in (205,1365):
        for j in range(5):
            y=1460+j*18
            a.append(path(f'M{x+j*10} {y}l30 -36m-20 48l30 -36',3))
    return a


def kotlin_q(value: str) -> str:
    return '"' + value.replace('\\','\\\\').replace('"','\\"') + '"'

OUT.mkdir(parents=True, exist_ok=True)
THUMBS.mkdir(parents=True, exist_ok=True)
EXTRA_VARIANTS=[]
for subject_index,(family,subject,category) in enumerate(EXTRA_SUBJECTS):
    normalized=''.join(ch.lower() if ch.isascii() and ch.isalnum() else '_' for ch in subject).strip('_')
    while '__' in normalized: normalized=normalized.replace('__','_')
    for variant,suffix in enumerate(VARIANT_NAMES):
        ident=f'wall_extra_{normalized}_{variant+1:02d}'
        EXTRA_VARIANTS.append((ident,f'{subject} · {suffix}',category,family,subject_index,variant))
ALL_COUNT=len(DESIGNS)+len(EXTRA_VARIANTS)
rows=[]
render='''const fs=require("fs");const {Resvg}=require("@resvg/resvg-js");const s=fs.readFileSync(process.argv[1],"utf8");process.stdout.write(new Resvg(s,{fitTo:{mode:"width",value:Number(process.argv[2])}}).render().asPng());'''

def render_design(index,ident,title,category,art,master_width):
    svg=f'''<svg xmlns="http://www.w3.org/2000/svg" width="{W}" height="{H}" viewBox="0 0 {W} {H}">
<!-- Original WallScale Calligraphy pen-and-ink sketch template. Copyright (C) 2026. -->
<metadata>{escape(title)}. Original monochrome hand-inked wall sketch for pen tracing in WallScale Calligraphy. Separate from devotional calligraphy. No third-party artwork used.</metadata>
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
    master=subprocess.check_output(['node','-e',render,str(svg_path),str(master_width)],env=NODE_ENV)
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
        '        )'
    ])
    print(f'{index:03d}/{ALL_COUNT} {title} · {len(master):,} bytes',flush=True)

for idx,(slug,title,category) in enumerate(DESIGNS):
    i=idx+1
    if os.environ.get('WALL_EXTRA_ONLY') != '1':
        render_design(i,'wall_'+slug,title,category,draw(slug),3000)
    else:
        # Keep every existing catalog entry when regenerating only the added set.
        rows.extend([
            '        SampleArtwork(',
            f'            id = {kotlin_q("wall_"+slug)},',
            f'            title = {kotlin_q(title)},',
            f'            subtitle = {kotlin_q("Pen sketch · "+category.split(" · ")[-1])},',
            '            arabic = "",',
            f'            assetPath = {kotlin_q("wall_drawings/wall_"+slug+".png")},',
            f'            drawableRes = R.drawable.wall_{slug},',
            '            attribution = "Original pen-and-ink sketch created for WallScale Calligraphy"',
            '        )'
        ])
    rows.append(',')
for extra_index,(ident,title,category,family,subject_index,variant) in enumerate(EXTRA_VARIANTS):
    global_index=len(DESIGNS)+extra_index+1
    art=chr(10).join(draw_extra(family,subject_index,variant))
    render_design(global_index,ident,title,category,art,2200)
    rows.append(',' if extra_index<len(EXTRA_VARIANTS)-1 else '')
normalized_rows=[]
for row in rows:
    if row == ',':
        normalized_rows[-1] += ','
    elif row:
        normalized_rows.append(row)
rows=normalized_rows
source='''package com.wallscale.calligraphy

import com.wallscale.calligraphy.model.SampleArtwork

/** Original hand-inked wall sketches; separate from devotional calligraphy. */
internal object WallDrawingCatalog {
    val all: List<SampleArtwork> = listOf(
'''+chr(10).join(rows)+chr(10)+'''    )
}
'''
CATALOG.write_text(source,encoding='utf-8')
print(f'Wall sketch count: {ALL_COUNT} ({len(EXTRA_VARIANTS)} new designs)')
print('Full-size PNG total MiB:',round(sum(p.stat().st_size for p in OUT.glob('*.png'))/1048576,2))

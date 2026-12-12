#!/usr/bin/env python3
"""Build the comic/pop-art samples from original SVG fan-art and user references."""
from pathlib import Path
import html
import shutil
import subprocess

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "app/src/main/assets/comic_artwork"
THUMBS = ROOT / "app/src/main/res/drawable-nodpi"
CATALOG = ROOT / "app/src/main/java/com/wallscale/calligraphy/ComicCatalog.kt"
REFERENCES = ROOT / "tools/comic_references"

# These illustrations are original, hand-authored fan-art vector compositions;
# they are not extracted from or traced over official character artwork.
ART = {
    "spider_hero_mask": ("Spider-Man Mask Fan Art", "Hero portrait", r'''
<path d="M600 230 C420 230 310 390 330 650 Q355 1030 600 1250 Q845 1030 870 650 C890 390 780 230 600 230Z" fill="#c9252b" stroke="#171717" stroke-width="25"/>
<path d="M390 600 Q455 490 545 555 Q510 660 390 695 Q365 665 390 600Z M810 600 Q745 490 655 555 Q690 660 810 695 Q835 665 810 600Z" fill="#fffdf8" stroke="#171717" stroke-width="22"/>
<g fill="none" stroke="#171717" stroke-width="12" stroke-linecap="round"><path d="M600 245V1260M480 270Q525 430 600 520Q675 430 720 270M375 410Q495 515 600 520Q705 515 825 410M340 610Q485 625 600 600Q715 625 860 610M365 820Q500 745 600 600Q700 745 835 820M425 1010Q525 800 600 600Q675 800 775 1010M430 320Q475 465 390 600M770 320Q725 465 810 600"/></g>
<path d="M350 675Q385 700 420 716M850 675Q815 700 780 716" fill="none" stroke="#fff0dc" stroke-width="10"/>
'''),
    "spider_geometric_portrait": ("Spider-Man · Geometric Facets", "Alternate style · low-poly", r'''
<path d="M600 255L765 310L850 475L875 700L800 940L600 1180L400 940L325 700L350 475L435 310Z" fill="#c9252b" stroke="#171717" stroke-width="26"/>
<path d="M600 255L435 310L510 510L600 575L690 510L765 310Z" fill="#df3840" stroke="#171717" stroke-width="12"/>
<path d="M350 475L510 510L440 675L325 700Z M850 475L690 510L760 675L875 700Z" fill="#bb2028" stroke="#171717" stroke-width="12"/>
<path d="M325 700L440 675L515 835L400 940Z M875 700L760 675L685 835L800 940Z" fill="#24558b" stroke="#171717" stroke-width="12"/>
<path d="M510 510L600 575L690 510L760 675L685 835L600 910L515 835L440 675Z" fill="#d22a32" stroke="#171717" stroke-width="12"/>
<path d="M405 590Q480 520 550 580L520 680Q455 680 405 640ZM795 590Q720 520 650 580L680 680Q745 680 795 640Z" fill="#fffdf8" stroke="#171717" stroke-width="18"/>
<path d="M600 260V1165M360 480L600 575L840 480M330 700L515 835L600 910L685 835L870 700" fill="none" stroke="#171717" stroke-width="10"/>
'''),
    "spider_vintage_comic": ("Spider-Man · Retro Comic Burst", "Alternate style · vintage pop", r'''
<circle cx="600" cy="760" r="530" fill="#f4cf52" stroke="#171717" stroke-width="24"/>
<g stroke="#c9252b" stroke-width="18"><path d="M600 230V420M600 1100V1290M70 760H260M940 760H1130M225 385L370 520M830 1000L975 1135M975 385L830 520M370 1000L225 1135"/></g>
<path d="M600 430Q760 430 825 570L790 720L900 815L805 900L845 1090L690 1000L600 1180L510 1000L355 1090L395 900L300 815L410 720L375 570Q440 430 600 430Z" fill="#c9252b" stroke="#171717" stroke-width="25"/>
<path d="M425 825L490 760L555 810L525 875ZM775 825L710 760L645 810L675 875Z" fill="#fffdf8" stroke="#171717" stroke-width="18"/>
<path d="M425 570L600 660L775 570M390 720L600 790L810 720M350 900L600 820L850 900M440 1030L600 820L760 1030M600 445V1160" fill="none" stroke="#171717" stroke-width="12"/>
<g fill="#171717" opacity=".45"><circle cx="190" cy="650" r="10"/><circle cx="245" cy="610" r="10"/><circle cx="300" cy="650" r="10"/><circle cx="910" cy="600" r="10"/><circle cx="965" cy="640" r="10"/><circle cx="1020" cy="600" r="10"/><circle cx="210" cy="970" r="10"/><circle cx="270" cy="1010" r="10"/><circle cx="930" cy="1000" r="10"/><circle cx="990" cy="960" r="10"/></g>
'''),
    "spider_ink_study": ("Spider-Man · Monochrome Ink Study", "Alternate style · pen and ink", r'''
<path d="M600 275C420 260 320 430 340 665Q360 990 600 1210Q840 990 860 665C880 430 780 260 600 275Z" fill="#fffdf8" stroke="#171717" stroke-width="24"/>
<path d="M395 600Q465 510 550 565L520 675Q455 700 385 660ZM805 600Q735 510 650 565L680 675Q745 700 815 660Z" fill="#171717" stroke="#171717" stroke-width="12"/>
<g fill="none" stroke="#171717" stroke-width="13" stroke-linecap="round"><path d="M600 285V1200M475 310Q515 470 600 570Q685 470 725 310M355 430Q480 535 600 570Q720 535 845 430M340 660Q480 665 600 625Q720 665 860 660M375 860Q500 770 600 625Q700 770 825 860M440 1050Q530 835 600 625Q670 835 760 1050"/></g>
<g stroke="#171717" stroke-width="7"><path d="M360 930L425 975M385 895L450 940M790 940L850 895M775 980L840 935M505 1080L550 1110M695 1110L745 1075"/></g>
<path d="M330 670Q355 1010 598 1235M870 670Q845 1010 602 1235" fill="none" stroke="#171717" stroke-width="5" opacity=".55"/>
'''),
    "spider_chibi_swing": ("Spider-Man · Playful Swing", "Alternate style · playful comic", r'''
<path d="M785 175Q900 330 1010 270Q1070 240 1100 320" fill="none" stroke="#171717" stroke-width="18"/>
<path d="M800 190Q895 345 1000 285" fill="none" stroke="#fffdf8" stroke-width="7"/>
<path d="M580 520Q680 400 790 470L850 590L760 770L625 840L515 760L500 660L650 605Z" fill="#c9252b" stroke="#171717" stroke-width="24"/>
<path d="M500 810L395 1010Q375 1080 440 1105Q500 1120 535 1060L640 900L760 1005Q805 1055 855 1010Q895 965 845 915L700 760Z" fill="#285b91" stroke="#171717" stroke-width="24"/>
<path d="M570 760L445 835L365 780Q320 745 285 790Q255 840 315 875L440 960L585 910Z" fill="#c9252b" stroke="#171717" stroke-width="22"/>
<circle cx="640" cy="470" r="195" fill="#c9252b" stroke="#171717" stroke-width="24"/>
<path d="M490 455Q555 380 610 455L580 535Q530 535 490 495ZM790 455Q725 380 670 455L700 535Q750 535 790 495Z" fill="#fffdf8" stroke="#171717" stroke-width="18"/>
<g fill="none" stroke="#171717" stroke-width="9"><path d="M640 280V660M465 390L640 470L815 390M450 530L640 470L830 530M500 620L640 470L780 620"/></g>
<path d="M780 475L820 330L915 235" fill="none" stroke="#171717" stroke-width="20" stroke-linecap="round"/>
'''),
    "iron_hero_helmet": ("Iron Man Helmet Fan Art", "Hero portrait", r'''
<path d="M345 430Q380 245 600 210Q820 245 855 430L820 970L600 1205L380 970Z" fill="#b91f25" stroke="#191919" stroke-width="28"/>
<path d="M405 415L600 300L795 415L760 560L600 620L440 560Z" fill="#d9a83a" stroke="#191919" stroke-width="20"/>
<path d="M380 690L480 630L535 665L520 900L600 1060L680 900L665 665L720 630L820 690L790 950L600 1150L410 950Z" fill="#c9282c" stroke="#191919" stroke-width="20"/>
<path d="M420 610L555 655L530 705L420 680ZM780 610L645 655L670 705L780 680Z" fill="#e9f5f0" stroke="#151515" stroke-width="16"/>
<path d="M545 810L655 810L635 900L565 900Z" fill="#111" stroke="#181818" stroke-width="12"/>
<path d="M475 480L585 445M725 480L615 445M465 940L560 1040M735 940L640 1040" fill="none" stroke="#f2c34c" stroke-width="9" opacity=".8"/>
'''),
    "star_shield": ("Captain America Shield Fan Art", "Hero emblem", r'''
<circle cx="600" cy="800" r="490" fill="#c6282d" stroke="#171717" stroke-width="26"/>
<circle cx="600" cy="800" r="385" fill="#f8f3e8" stroke="#171717" stroke-width="18"/>
<circle cx="600" cy="800" r="280" fill="#24558b" stroke="#171717" stroke-width="18"/>
<path d="M600 565L655 735L835 735L690 840L745 1015L600 910L455 1015L510 840L365 735L545 735Z" fill="#fffdf8" stroke="#171717" stroke-width="12"/>
<path d="M180 800H285M915 800H1020M600 300V405M600 1195V1300" stroke="#171717" stroke-width="12" opacity=".8"/>
'''),
    "thunder_hammer": ("Thor Hammer Fan Art", "Hero portrait", r'''
<path d="M690 360L790 260L900 370L800 470L1030 700L940 790L710 560L610 660L500 550Z" fill="#6c7880" stroke="#181818" stroke-width="26"/>
<path d="M550 590L700 440L860 600L710 750Z" fill="#aeb9bd" stroke="#171717" stroke-width="18"/>
<path d="M680 725L760 805L430 1135L335 1040Z" fill="#704a32" stroke="#171717" stroke-width="24"/>
<path d="M640 835L725 920M555 920L640 1005M470 1005L555 1090" stroke="#d5b887" stroke-width="13"/>
<path d="M820 250L870 190M955 350L1035 330M400 1120L340 1190" stroke="#e2b83e" stroke-width="15" stroke-linecap="round"/>
'''),
    "green_hero_fist": ("Hulk Fist Fan Art", "Hero portrait", r'''
<path d="M375 940L340 705Q330 645 385 625Q425 612 455 675L435 445Q430 380 485 375Q540 370 550 435L565 350Q572 290 625 300Q680 310 672 372L690 410Q745 385 770 435L790 500Q845 470 875 525L935 650L885 980Q810 1120 650 1190L445 1110Z" fill="#719b53" stroke="#181818" stroke-width="28"/>
<path d="M455 675L550 650L570 770M550 435L650 430L660 680M625 300L720 340L720 620M770 435L835 485L795 670M375 940Q565 1000 885 980" fill="none" stroke="#1b2018" stroke-width="18" stroke-linecap="round"/>
<path d="M435 1110L650 1190L825 1110L795 1300L455 1280Z" fill="#354b84" stroke="#181818" stroke-width="22"/>
<path d="M388 790L448 770M820 745L890 770M510 1080L555 1098M700 1080L750 1060" stroke="#d4c481" stroke-width="12"/>
'''),
    "panther_hero_mask": ("Black Panther Mask Fan Art", "Hero portrait", r'''
<path d="M300 405L210 165L480 315Q600 270 720 315L990 165L900 405L875 835Q830 1080 600 1230Q370 1080 325 835Z" fill="#20252b" stroke="#111" stroke-width="30"/>
<path d="M350 650Q470 530 565 635L520 740Q430 700 350 730ZM850 650Q730 530 635 635L680 740Q770 700 850 730Z" fill="#f5eee1" stroke="#111" stroke-width="20"/>
<path d="M600 540L540 810L600 880L660 810Z" fill="#454c52" stroke="#111" stroke-width="18"/>
<path d="M390 850Q480 930 565 910M810 850Q720 930 635 910M415 470L530 520M785 470L670 520" fill="none" stroke="#c6a54c" stroke-width="12"/>
<path d="M425 900L510 1090M775 900L690 1090" stroke="#a4a8a6" stroke-width="9" opacity=".7"/>
'''),
    "clawed_hero_cowl": ("Wolverine Mask and Claws", "Hero portrait", r'''
<path d="M320 780L350 360L480 455L600 270L720 455L850 360L880 780L780 1050L600 1180L420 1050Z" fill="#d4a927" stroke="#111" stroke-width="28"/>
<path d="M355 595Q455 515 560 630L520 700Q440 655 365 685ZM845 595Q745 515 640 630L680 700Q760 655 835 685Z" fill="#f6edcf" stroke="#111" stroke-width="18"/>
<path d="M375 430L495 490L435 560L355 530ZM825 430L705 490L765 560L845 530ZM600 315L550 480L600 525L650 480Z" fill="#191b1e" stroke="#111" stroke-width="12"/>
<path d="M600 730L540 920L600 970L660 920Z" fill="#191b1e" stroke="#111" stroke-width="17"/>
<path d="M405 950L190 1210M465 980L335 1290M795 950L1010 1210M735 980L865 1290" stroke="#aeb4ba" stroke-width="23" stroke-linecap="round"/>
<path d="M190 1210L235 1185M335 1290L370 1255M1010 1210L965 1185M865 1290L830 1255" stroke="#171717" stroke-width="10"/>
'''),
    "doctor_strange": ("Doctor Strange Fan Art", "Marvel hero", r'''
<path d="M600 320L480 470L370 500L310 840L400 1100L600 1260L800 1100L890 840L830 500L720 470Z" fill="#242a5b" stroke="#171717" stroke-width="28"/>
<path d="M370 500L260 400L220 690L390 650M830 500L940 400L980 690L810 650" fill="#b52b32" stroke="#171717" stroke-width="24"/>
<circle cx="600" cy="760" r="170" fill="#d8b94e" stroke="#171717" stroke-width="24"/><circle cx="600" cy="760" r="105" fill="#edf1e5" stroke="#171717" stroke-width="18"/>
<path d="M600 665L630 735L705 760L630 790L600 865L570 790L495 760L570 735Z" fill="#2b6676" stroke="#171717" stroke-width="12"/>
<path d="M330 520Q600 600 870 520M360 980Q600 1100 840 980" fill="none" stroke="#d5b44a" stroke-width="16"/>
'''),
    "captain_marvel": ("Captain Marvel Fan Art", "Marvel hero", r'''
<path d="M600 240L790 320L860 520L820 900L600 1220L380 900L340 520L410 320Z" fill="#c92731" stroke="#171717" stroke-width="28"/>
<path d="M410 320L600 410L790 320L745 575L600 650L455 575Z" fill="#d9b53e" stroke="#171717" stroke-width="20"/>
<path d="M380 700L500 630L600 700L700 630L820 700L770 920L600 1080L430 920Z" fill="#24568b" stroke="#171717" stroke-width="20"/>
<path d="M600 700L650 830L785 840L680 925L715 1060L600 980L485 1060L520 925L415 840L550 830Z" fill="#f6e7a5" stroke="#171717" stroke-width="12"/>
<path d="M470 465L560 500M730 465L640 500" stroke="#fff4d8" stroke-width="18" stroke-linecap="round"/>
'''),
    "black_widow": ("Black Widow Fan Art", "Marvel hero", r'''
<path d="M600 270Q430 250 380 440L410 700L345 980L460 1200L600 1080L740 1200L855 980L790 700L820 440Q770 250 600 270Z" fill="#27252a" stroke="#171717" stroke-width="28"/>
<path d="M410 390Q310 450 300 720L390 850L470 730L465 480ZM790 390Q890 450 900 720L810 850L730 730L735 480Z" fill="#a62a32" stroke="#171717" stroke-width="22"/>
<path d="M480 505Q535 455 580 520L560 625L485 620ZM720 505Q665 455 620 520L640 625L715 620Z" fill="#f3eee1" stroke="#171717" stroke-width="15"/>
<path d="M600 670L550 800L600 840L650 800Z" fill="#171717" stroke="#d6b64a" stroke-width="12"/>
<path d="M375 875L525 1030M825 875L675 1030" stroke="#bfc5c8" stroke-width="25" stroke-linecap="round"/>
'''),
    "batman_cowl": ("Batman Fan Art Cowl", "DC hero", r'''
<path d="M330 790L300 250L480 420L600 210L720 420L900 250L870 790L780 1050L600 1220L420 1050Z" fill="#262c34" stroke="#111" stroke-width="30"/>
<path d="M385 625Q480 540 565 635L525 710Q455 675 390 710ZM815 625Q720 540 635 635L675 710Q745 675 810 710Z" fill="#f3efe3" stroke="#111" stroke-width="20"/>
<path d="M600 740L535 900L600 960L665 900Z" fill="#e0bd43" stroke="#111" stroke-width="15"/>
<path d="M420 1000L600 1180L780 1000L740 1390L600 1280L460 1390Z" fill="#171a20" stroke="#111" stroke-width="18"/>
'''),
    "superman_crest": ("Superman Fan Art Crest", "DC hero", r'''
<path d="M220 380L980 380L875 880L600 1210L325 880Z" fill="#c52b31" stroke="#171717" stroke-width="30"/>
<path d="M300 460L900 460L825 820L600 1085L375 820Z" fill="#2770a5" stroke="#171717" stroke-width="18"/>
<text x="600" y="870" text-anchor="middle" font-family="DejaVu Sans,Arial,sans-serif" font-size="480" font-weight="900" fill="#e6bb39" stroke="#171717" stroke-width="14">S</text>
<path d="M365 505L835 505M400 810L600 1040L800 810" fill="none" stroke="#fff1bd" stroke-width="12"/>
'''),
    "wonder_woman": ("Wonder Woman Fan Art", "DC hero", r'''
<path d="M360 360L480 275L600 380L720 275L840 360L790 580L600 720L410 580Z" fill="#d7b244" stroke="#171717" stroke-width="24"/>
<path d="M600 360L630 450L725 450L650 510L680 600L600 545L520 600L550 510L475 450L570 450Z" fill="#c52b31" stroke="#171717" stroke-width="14"/>
<path d="M400 690L600 615L800 690L750 1130L600 1270L450 1130Z" fill="#c52b31" stroke="#171717" stroke-width="26"/>
<path d="M600 650L540 790L600 900L660 790Z" fill="#d9b340" stroke="#171717" stroke-width="16"/>
<ellipse cx="600" cy="1000" rx="360" ry="135" fill="none" stroke="#d9b340" stroke-width="22"/>
'''),
    "flash_hero": ("The Flash Fan Art", "DC hero", r'''
<path d="M600 250L900 350L850 680L750 920L600 1180L450 920L350 680L300 350Z" fill="#c9272d" stroke="#171717" stroke-width="28"/>
<path d="M390 480L500 435L540 475L660 475L700 435L810 480L775 575L680 620L600 700L520 620L425 575Z" fill="#d7b33e" stroke="#171717" stroke-width="18"/>
<path d="M570 490L455 700L590 670L520 900L760 610L630 640L700 490Z" fill="#fff1bd" stroke="#171717" stroke-width="18"/>
<path d="M370 420L250 370M830 420L950 370" stroke="#f4d75b" stroke-width="22" stroke-linecap="round"/>
'''),
    "aquaman": ("Aquaman Fan Art", "DC hero", r'''
<path d="M600 280L810 390L850 700L780 970L600 1190L420 970L350 700L390 390Z" fill="#d3a93d" stroke="#171717" stroke-width="28"/>
<path d="M420 530L500 455L570 530L530 610L440 610ZM780 530L700 455L630 530L670 610L760 610Z" fill="#fff1c4" stroke="#171717" stroke-width="16"/>
<path d="M600 650L535 805L600 865L665 805Z" fill="#267a73" stroke="#171717" stroke-width="18"/>
<path d="M600 870V1320M600 870L440 560V390M600 870L760 560V390M600 870L600 360" fill="none" stroke="#328f85" stroke-width="28" stroke-linecap="round"/>
<path d="M440 390V590M760 390V590M600 360V570" stroke="#171717" stroke-width="12"/>
'''),
    "green_lantern": ("Green Lantern Fan Art", "DC hero", r'''
<circle cx="600" cy="750" r="390" fill="#e8efe1" stroke="#171717" stroke-width="28"/>
<circle cx="600" cy="750" r="300" fill="#27894e" stroke="#171717" stroke-width="20"/>
<path d="M360 660L475 660L475 565L725 565L725 660L840 660L840 850L725 850L725 945L475 945L475 850L360 850Z" fill="#f7f3e7" stroke="#171717" stroke-width="18"/>
<path d="M600 575L760 750L600 925L440 750Z" fill="#27894e" stroke="#171717" stroke-width="18"/>
<circle cx="600" cy="750" r="62" fill="#e9efe0" stroke="#171717" stroke-width="14"/>
'''),
    "cyborg_hero": ("Cyborg Fan Art", "DC hero", r'''
<path d="M600 260Q390 250 350 470L390 870L600 1170L810 870L850 470Q810 250 600 260Z" fill="#a9b5bb" stroke="#171717" stroke-width="30"/>
<path d="M375 470L580 400L580 640L410 700ZM825 470L620 400L620 640L790 700Z" fill="#303b46" stroke="#171717" stroke-width="20"/>
<path d="M430 535L555 500L540 585L430 615ZM770 535L645 500L660 585L770 615Z" fill="#57d6e1" stroke="#171717" stroke-width="14"/>
<path d="M600 400V1060M400 790L580 720L600 880L800 780M455 970L580 900" fill="none" stroke="#171717" stroke-width="20"/>
<circle cx="600" cy="740" r="78" fill="#d7b340" stroke="#171717" stroke-width="18"/>
'''),
    "harley_quinn": ("Harley Quinn Fan Art", "DC hero", r'''
<path d="M600 280Q420 260 350 440L390 760L330 1020L600 1220L870 1020L810 760L850 440Q780 260 600 280Z" fill="#f4eee2" stroke="#171717" stroke-width="28"/>
<path d="M370 430L500 300L565 520L430 650ZM830 430L700 300L635 520L770 650Z" fill="#202b49" stroke="#171717" stroke-width="18"/>
<path d="M370 430L500 300L565 520L430 650ZM830 430L700 300L635 520L770 650Z" fill="#b92a3a" opacity=".7"/>
<path d="M400 680Q490 600 560 690L530 770L410 755ZM800 680Q710 600 640 690L670 770L790 755Z" fill="#171717" stroke="#171717" stroke-width="16"/>
<path d="M455 900Q600 1020 745 900" fill="none" stroke="#b92a3a" stroke-width="28"/>
'''),
    "green_arrow": ("Green Arrow Fan Art", "DC hero", r'''
<path d="M600 260L820 380L800 760L600 1080L400 760L380 380Z" fill="#39784f" stroke="#171717" stroke-width="28"/>
<path d="M390 500L520 560L600 500L680 560L810 500L770 700L600 865L430 700Z" fill="#d2ba66" stroke="#171717" stroke-width="18"/>
<path d="M320 1120L900 420M330 1090L860 425" stroke="#171717" stroke-width="22" stroke-linecap="round"/>
<path d="M900 420L1040 360L985 505Z" fill="#d6bd62" stroke="#171717" stroke-width="16"/>
<path d="M320 1120L250 1170L280 1060Z" fill="#d6bd62" stroke="#171717" stroke-width="16"/>
'''),
    "joker_face": ("The Joker Fan Art", "DC villain", r'''
<path d="M600 300Q390 250 345 485L380 870L600 1190L820 870L855 485Q810 250 600 300Z" fill="#e8e3cd" stroke="#171717" stroke-width="28"/>
<path d="M390 410L480 290L540 420L490 545L410 540ZM810 410L720 290L660 420L710 545L790 540Z" fill="#427b53" stroke="#171717" stroke-width="20"/>
<path d="M415 620Q490 560 565 630L535 700L430 690ZM785 620Q710 560 635 630L665 700L770 690Z" fill="#2c3455" stroke="#171717" stroke-width="16"/>
<path d="M430 850Q600 1040 770 850L720 960L600 990L480 960Z" fill="#c42537" stroke="#171717" stroke-width="18"/>
<path d="M475 865L500 930M535 900L550 960M665 960L680 900M725 930L750 865" stroke="#fff7e7" stroke-width="12"/>
'''),
    "dc_wordmark": ("DC Comics Wordmark", "DC logo", r'''
<circle cx="600" cy="750" r="400" fill="#168dc6" stroke="#171717" stroke-width="26"/>
<circle cx="600" cy="750" r="315" fill="#f9f6ec" stroke="#171717" stroke-width="16"/>
<text x="600" y="870" text-anchor="middle" font-family="DejaVu Sans,Arial,sans-serif" font-size="330" font-weight="900" fill="#168dc6" stroke="#171717" stroke-width="10">DC</text>
<path d="M340 1010H860" stroke="#171717" stroke-width="16"/>
'''),
    "bat_sigillogo": ("Bat Emblem", "DC logo", r'''
<path d="M120 730Q230 540 400 650Q480 510 600 630Q720 510 800 650Q970 540 1080 730L970 710L1015 920L845 805L830 985L700 840L600 1010L500 840L370 985L355 805L185 920L230 710Z" fill="#17191d" stroke="#111" stroke-width="22"/>
<path d="M160 720Q260 610 390 690Q480 570 600 670Q720 570 810 690Q940 610 1040 720" fill="none" stroke="#d8bb52" stroke-width="18"/>
'''),
    "superman_shield_logo": ("Super Shield Emblem", "DC logo", r'''
<path d="M190 340H1010L910 900L600 1210L290 900Z" fill="#c52b31" stroke="#171717" stroke-width="30"/>
<path d="M285 425H915L835 850L600 1080L365 850Z" fill="#1675a7" stroke="#171717" stroke-width="18"/>
<text x="600" y="845" text-anchor="middle" font-family="DejaVu Sans,Arial,sans-serif" font-size="450" font-weight="900" fill="#e9bf39" stroke="#171717" stroke-width="12">S</text>
'''),
    "flash_bolt_logo": ("Flash Bolt Emblem", "DC logo", r'''
<circle cx="600" cy="750" r="430" fill="#c7272d" stroke="#171717" stroke-width="28"/>
<circle cx="600" cy="750" r="335" fill="#f7f1df" stroke="#171717" stroke-width="20"/>
<path d="M650 355L420 790L590 760L520 1140L800 620L625 655Z" fill="#e0b63b" stroke="#171717" stroke-width="22"/>
'''),
    "lantern_emblem": ("Lantern Emblem", "DC logo", r'''
<circle cx="600" cy="750" r="420" fill="#23894c" stroke="#171717" stroke-width="28"/>
<path d="M360 625L480 625V525H720V625H840V875H720V975H480V875H360Z" fill="#f7f3e6" stroke="#171717" stroke-width="20"/>
<path d="M600 555L775 750L600 945L425 750Z" fill="#23894c" stroke="#171717" stroke-width="18"/>
<circle cx="600" cy="750" r="70" fill="#f7f3e6" stroke="#171717" stroke-width="14"/>
'''),
    "wonder_woman_logo": ("Wonder Woman Emblem", "DC logo", r'''
<path d="M150 520L330 420L470 620L600 475L730 620L870 420L1050 520L880 1050L720 900L600 1060L480 900L320 1050Z" fill="#d6ad3c" stroke="#171717" stroke-width="26"/>
<path d="M230 585L380 500L500 700L600 585L700 700L820 500L970 585L850 900L720 800L600 930L480 800L350 900Z" fill="#b92532" stroke="#171717" stroke-width="18"/>
'''),
    "marvel_wordmark": ("Marvel Wordmark", "Comic logo", r'''
<rect x="145" y="555" width="910" height="430" rx="12" fill="#d51f2a" stroke="#171717" stroke-width="24"/>
<text x="600" y="850" text-anchor="middle" font-family="DejaVu Sans,Arial,sans-serif" font-size="180" font-weight="900" letter-spacing="-15" fill="#fff">MARVEL</text>
<path d="M205 1015H995" stroke="#171717" stroke-width="16"/>
<text x="600" y="1095" text-anchor="middle" font-family="DejaVu Sans,Arial,sans-serif" font-size="54" font-weight="700" fill="#171717">COMIC WALL ART</text>
'''),
    "avengers_emblem": ("Avengers A Emblem", "Comic logo", r'''
<circle cx="600" cy="800" r="490" fill="#f7f1e6" stroke="#171717" stroke-width="30"/>
<path d="M600 345L950 1115H810L735 940H465L390 1115H250Z" fill="#25292d" stroke="#111" stroke-width="20"/>
<path d="M600 595L510 815H690Z" fill="#f7f1e6"/>
<path d="M600 355V1245" stroke="#c5262e" stroke-width="28"/>
<path d="M745 800H1020" stroke="#c5262e" stroke-width="28"/>
'''),
    "spider_emblem": ("Spider-Hero Emblem", "Comic logo", r'''
<g fill="none" stroke="#17191c" stroke-width="72" stroke-linecap="round" stroke-linejoin="round"><path d="M550 640Q455 560 360 470L275 420M530 700Q410 675 315 640L220 625M530 800Q410 830 315 890L235 970M550 870Q470 975 420 1085L360 1180M650 640Q745 560 840 470L925 420M670 700Q790 675 885 640L980 625M670 800Q790 830 885 890L965 970M650 870Q730 975 780 1085L840 1180"/></g>
<ellipse cx="600" cy="865" rx="125" ry="215" fill="#17191c" stroke="#101112" stroke-width="20"/>
<path d="M600 490Q500 540 520 665Q600 730 680 665Q700 540 600 490Z" fill="#17191c" stroke="#101112" stroke-width="20"/>
<path d="M540 680L600 740L660 680" fill="none" stroke="#b9272e" stroke-width="20"/>
'''),
    "arc_reactor_emblem": ("Arc Reactor Emblem", "Comic logo", r'''
<circle cx="600" cy="800" r="440" fill="#232a30" stroke="#111" stroke-width="28"/>
<circle cx="600" cy="800" r="340" fill="#d9e2e6" stroke="#111" stroke-width="22"/>
<circle cx="600" cy="800" r="250" fill="#5dbbd2" stroke="#182126" stroke-width="20"/>
<path d="M600 580L665 740L825 800L665 860L600 1020L535 860L375 800L535 740Z" fill="#f7f2e8" stroke="#20272c" stroke-width="18"/>
<circle cx="600" cy="800" r="78" fill="#70d8e7" stroke="#172026" stroke-width="16"/>
<g stroke="#151a1d" stroke-width="14"><path d="M600 335V465M600 1135V1265M135 800H265M935 800H1065M270 470L365 565M835 1035L930 1130M930 470L835 565M365 1035L270 1130"/></g>
'''),
    "web_shield_logo": ("Web Shield Logo", "Comic logo", r'''
<path d="M600 245L970 405V720Q970 1010 600 1265Q230 1010 230 720V405Z" fill="#c8272c" stroke="#171717" stroke-width="28"/>
<path d="M600 325L890 450V710Q890 940 600 1140Q310 940 310 710V450Z" fill="#f8f3e9" stroke="#171717" stroke-width="18"/>
<path d="M600 325V1140M310 710H890M350 485Q600 620 850 485M350 935Q600 800 850 935M430 370Q475 620 600 710Q725 620 770 370M430 1050Q475 800 600 710Q725 800 770 1050" fill="none" stroke="#c8272c" stroke-width="18"/>
<path d="M510 680L600 600L690 680L650 800L550 800Z" fill="#1b1b1b"/>
'''),
}

DC_ART_IDS = {
    "batman_cowl", "superman_crest", "wonder_woman", "flash_hero", "aquaman",
    "green_lantern", "cyborg_hero", "harley_quinn", "green_arrow", "joker_face",
    "dc_wordmark", "bat_sigillogo", "superman_shield_logo", "flash_bolt_logo",
    "lantern_emblem", "wonder_woman_logo",
}

# Each source file is a user-provided reference. Exact duplicate uploads are
# omitted so the gallery contains one entry per distinct image.
USER_REFERENCES = [
    ("reference_pixel_dino", "Pixel Dino", "Pixel reference", "1111685489291532527.jpg"),
    ("reference_hanging_web_hero", "Hanging Web Hero", "Comic reference", "1144969905304896018.jpg"),
    ("reference_geometric_skull", "Geometric Skull Wall Art", "Wall sculpture reference", "315322411406986707.jpg"),
    ("reference_love_character", "Love Character 愛", "Character art reference", "452611831321367517.jpg"),
    ("reference_hero_leap", "Leaping Masked Hero", "Comic reference", "618541330062494449.jpg"),
    ("reference_star_glyph", "Star Lettering Emblem", "Logo reference", "796152040415469945.jpg"),
    ("reference_bat_wings", "Bat Wing Emblem", "Logo reference", "874331715177202499.jpg"),
    ("reference_web_panel", "Web Pattern Panel", "Comic reference", "916693699174958514.jpg"),
    ("reference_coupe_sketch", "Coupe and Roundel Sketch", "Automotive reference", "993747474042709747.jpg"),
    ("reference_horror_mask", "Screaming Horror Mask", "Pop-art reference", "pinterest_1092122978552377338.jpg"),
    ("reference_deer_head", "Deer Head Silhouette", "Wall sculpture reference", "pinterest_1100637596453169363.jpg"),
    ("reference_geometric_wolf", "Geometric Wolf Head", "Wall sculpture reference", "pinterest_1131248000193996122.jpg"),
    ("reference_cap_ghost", "Cap-Wearing Ghost", "Pop-art reference", "pinterest_675610381650524429.jpg"),
    ("reference_spider_wordmark", "Vertical Spider-Hero Wordmark", "Logo reference", "pinterest_978547825288878325.jpg"),
]


def q(value: str) -> str:
    return '"' + value.replace('\\', '\\\\').replace('"', '\\"') + '"'


def main():
    ASSETS.mkdir(parents=True, exist_ok=True)
    THUMBS.mkdir(parents=True, exist_ok=True)
    render_script = r'''const fs=require("fs");const {Resvg}=require("@resvg/resvg-js");const s=fs.readFileSync(process.argv[1],"utf8");fs.writeFileSync(process.argv[3],new Resvg(s,{fitTo:{mode:"width",value:Number(process.argv[2])}}).render().asPng());'''
    node_env = dict(__import__('os').environ)
    node_env['NODE_PATH'] = str(ROOT / 'tools/node_modules') + __import__('os').pathsep + node_env.get('NODE_PATH', '')
    entries = []

    def add_entry(ident, title, category, credit):
        entries.append(f'''        SampleArtwork(
            id = {q("comic_" + ident)},
            title = {q(title)},
            subtitle = {q("Comic art · " + category)},
            arabic = "",
            assetPath = {q("comic_artwork/" + ident + ".png")},
            drawableRes = R.drawable.{ident},
            attribution = {q(credit)}
        )''')

    for ident, (title, category, drawing) in ART.items():
        svg = f'''<svg xmlns="http://www.w3.org/2000/svg" width="1200" height="1500" viewBox="0 0 1200 1500">
<rect width="1200" height="1500" fill="#fffdf8"/>
<g fill="none" stroke="#171717" stroke-width="8" stroke-linecap="round" stroke-linejoin="round" opacity=".22" transform="translate(4 5)">{drawing}</g>
<g stroke-linecap="round" stroke-linejoin="round">{drawing}</g>
</svg>'''
        svg_path = ASSETS / f"{ident}.svg"
        svg_path.write_text(svg, encoding='utf-8')
        master = ASSETS / f"{ident}.png"
        subprocess.run(['node', '-e', render_script, str(svg_path), '2400', str(master)], check=True, env=node_env)
        subprocess.run(['node', '-e', render_script, str(svg_path), '480', str(THUMBS / f"{ident}.png")], check=True, env=node_env)
        brand = "DC Comics" if ident in DC_ART_IDS else "Marvel Entertainment"
        add_entry(ident, title, category, f"Original fan-art illustration. Character names and trademarks belong to {brand}.")

    # Six established Marvel heroes and thirteen additional Marvel/DC heroes
    # receive these four broad visual treatments. Spider-Man already has four
    # hand-authored alternates in ART.
    characters = [
        ("iron_hero_helmet", "Iron Man", "Marvel Entertainment"),
        ("star_shield", "Captain America", "Marvel Entertainment"),
        ("thunder_hammer", "Thor", "Marvel Entertainment"),
        ("green_hero_fist", "Hulk", "Marvel Entertainment"),
        ("panther_hero_mask", "Black Panther", "Marvel Entertainment"),
        ("clawed_hero_cowl", "Wolverine", "Marvel Entertainment"),
        ("doctor_strange", "Doctor Strange", "Marvel Entertainment"),
        ("captain_marvel", "Captain Marvel", "Marvel Entertainment"),
        ("black_widow", "Black Widow", "Marvel Entertainment"),
        ("batman_cowl", "Batman", "DC Comics"),
        ("superman_crest", "Superman", "DC Comics"),
        ("wonder_woman", "Wonder Woman", "DC Comics"),
        ("flash_hero", "The Flash", "DC Comics"),
        ("aquaman", "Aquaman", "DC Comics"),
        ("green_lantern", "Green Lantern", "DC Comics"),
        ("cyborg_hero", "Cyborg", "DC Comics"),
        ("harley_quinn", "Harley Quinn", "DC Comics"),
        ("green_arrow", "Green Arrow", "DC Comics"),
        ("joker_face", "The Joker", "DC Comics"),
    ]
    styles = [
        ("faceted", "Faceted geometric", "Alternate style · geometric"),
        ("retro", "Retro comic burst", "Alternate style · vintage pop"),
        ("ink", "Monochrome ink", "Alternate style · pen and ink"),
        ("neon", "Neon panel", "Alternate style · neon pop"),
    ]
    for base_id, character, brand in characters:
        drawing = ART[base_id][2]
        for style_id, style_title, category in styles:
            ident = f"{base_id}_{style_id}"
            title = f"{character} · {style_title}"
            if style_id == "faceted":
                composition = f'''<rect width="1200" height="1500" fill="#f2ecdf"/>
<path d="M600 120L1040 375V1125L600 1380L160 1125V375Z" fill="#fffaf0" stroke="#171717" stroke-width="24"/>
<g transform="translate(185 165) scale(.69)">{drawing}</g>
<path d="M600 120L470 490L600 760L330 900L160 1125M600 120L730 490L600 760L870 900L1040 1125M160 375L470 490L730 490L1040 375M330 900L600 760L870 900M470 490L330 900M730 490L870 900" fill="none" stroke="#171717" stroke-width="13" opacity=".54"/>
<path d="M600 120L730 490L600 760L470 490Z" fill="#e4bd45" opacity=".25"/>'''
            elif style_id == "retro":
                composition = f'''<rect width="1200" height="1500" fill="#f2ce54"/>
<g stroke="#cf3031" stroke-width="22" opacity=".88"><path d="M600 50V300M600 1200V1450M20 750H270M930 750H1180M150 260L340 440M860 1060L1050 1240M1050 260L860 440M340 1060L150 1240"/></g>
<circle cx="600" cy="750" r="485" fill="#fff6dc" stroke="#171717" stroke-width="24"/>
<g transform="translate(210 240) scale(.65)">{drawing}</g>
<g fill="#171717" opacity=".28"><circle cx="170" cy="550" r="14"/><circle cx="220" cy="600" r="14"/><circle cx="180" cy="650" r="14"/><circle cx="1020" cy="530" r="14"/><circle cx="970" cy="585" r="14"/><circle cx="1020" cy="640" r="14"/><circle cx="170" cy="900" r="14"/><circle cx="220" cy="950" r="14"/><circle cx="1020" cy="900" r="14"/><circle cx="970" cy="950" r="14"/></g>
<path d="M75 80H1125V1420H75Z" fill="none" stroke="#171717" stroke-width="18"/>'''
            elif style_id == "ink":
                composition = f'''<defs><filter id="mono"><feColorMatrix type="saturate" values="0"/><feComponentTransfer><feFuncR type="gamma" amplitude="1.25" exponent=".8" offset="0"/><feFuncG type="gamma" amplitude="1.25" exponent=".8" offset="0"/><feFuncB type="gamma" amplitude="1.25" exponent=".8" offset="0"/></feComponentTransfer></filter></defs>
<rect width="1200" height="1500" fill="#fffdf8"/>
<g transform="translate(205 135) scale(.66)" filter="url(#mono)" opacity=".30">{drawing}</g>
<g transform="translate(198 128) scale(.66)" filter="url(#mono)">{drawing}</g>
<g fill="none" stroke="#171717" stroke-width="8" stroke-linecap="round"><path d="M230 1180l105 -120m-65 150l105 -120m510 90l105 -120m-65 150l105 -120M260 320l70 -85m540 85l70 -85M300 1280l85 -100m430 0l85 100"/></g>
<path d="M100 90H1100V1410H100Z" fill="none" stroke="#171717" stroke-width="12" stroke-dasharray="22 15"/>'''
            else:
                composition = f'''<rect width="1200" height="1500" fill="#111824"/>
<path d="M600 90L1080 360V1140L600 1410L120 1140V360Z" fill="#182636" stroke="#44d8e8" stroke-width="18"/>
<g transform="translate(205 165) scale(.66)" style="filter:drop-shadow(0 0 18px #3de5ef)">{drawing}</g>
<path d="M210 300H370M830 1200H990M190 1190L300 1080M900 420L1010 310M600 100V260M600 1240V1400" stroke="#ec4c91" stroke-width="18" stroke-linecap="round"/>
<circle cx="600" cy="750" r="560" fill="none" stroke="#45dbea" stroke-width="8" stroke-dasharray="18 22"/>'''
            svg = f'''<svg xmlns="http://www.w3.org/2000/svg" width="1200" height="1500" viewBox="0 0 1200 1500">{composition}</svg>'''
            svg_path = ASSETS / f"{ident}.svg"
            svg_path.write_text(svg, encoding='utf-8')
            master = ASSETS / f"{ident}.png"
            subprocess.run(['node', '-e', render_script, str(svg_path), '2400', str(master)], check=True, env=node_env)
            subprocess.run(['node', '-e', render_script, str(svg_path), '480', str(THUMBS / f"{ident}.png")], check=True, env=node_env)
            add_entry(ident, title, category, f"Original fan-art style variation. Character names and trademarks belong to {brand}.")

    # Finish ten distinct styles per featured character. Spider-Man gets the
    # same five additions as everyone else; the remaining heroes keep the four
    # styles generated just above, and the new heroes get all nine shared styles.
    extra_styles = [
        ("blueprint", "Blueprint linework", "Alternate style · blueprint"),
        ("noir", "Noir silhouette", "Alternate style · noir"),
        ("stained", "Stained-glass facets", "Alternate style · stained glass"),
        ("minimal", "Minimal emblem", "Alternate style · minimalist"),
        ("action", "Dynamic action panel", "Alternate style · action comic"),
    ]
    all_characters = characters + [("spider_hero_mask", "Spider-Man", "Marvel Entertainment")]
    for base_id, character, brand in all_characters:
        drawing = ART[base_id][2]
        for style_id, style_title, category in extra_styles:
            ident = f"{base_id}_{style_id}"
            title = f"{character} · {style_title}"
            if style_id == "blueprint":
                composition = f'''<rect width="1200" height="1500" fill="#102638"/>
<path d="M70 90H1130V1410H70Z" fill="none" stroke="#7de3eb" stroke-width="8"/>
<path d="M140 180H1060M140 1320H1060M160 220V1280M1040 220V1280M300 100V165M900 1335V1400" stroke="#377b99" stroke-width="5" stroke-dasharray="18 14"/>
<g transform="translate(205 150) scale(.66)" style="filter:drop-shadow(0 0 14px #48d8eb)">{drawing}</g>
<path d="M80 750H200M1000 750H1120M600 100V230M600 1270V1400" stroke="#e7be57" stroke-width="12"/>
<circle cx="600" cy="750" r="530" fill="none" stroke="#7de3eb" stroke-width="5" stroke-dasharray="12 18"/>'''
            elif style_id == "noir":
                composition = f'''<defs><radialGradient id="spot"><stop offset="0" stop-color="#fffdf5"/><stop offset=".56" stop-color="#d5d0c4"/><stop offset="1" stop-color="#292b30"/></radialGradient><filter id="mono"><feColorMatrix type="saturate" values="0"/></filter></defs>
<rect width="1200" height="1500" fill="#17191e"/>
<ellipse cx="600" cy="710" rx="490" ry="580" fill="url(#spot)" stroke="#050506" stroke-width="28"/>
<g transform="translate(215 150) scale(.65)" filter="url(#mono)">{drawing}</g>
<path d="M80 1190L1120 1190M150 1260L1050 1260" stroke="#e8e3d7" stroke-width="12" opacity=".68"/>
<path d="M150 270L300 190M900 1310L1050 1220" stroke="#fffdf5" stroke-width="8"/>'''
            elif style_id == "stained":
                composition = f'''<rect width="1200" height="1500" fill="#f5efdf"/>
<path d="M600 110L1040 360V1140L600 1390L160 1140V360Z" fill="#fffaf0" stroke="#171717" stroke-width="34"/>
<g transform="translate(200 145) scale(.67)">{drawing}</g>
<path d="M600 110L490 490L600 750L300 900L160 1140M600 110L710 490L600 750L900 900L1040 1140M160 360L490 490L710 490L1040 360M300 900L600 750L900 900M490 490L300 900M710 490L900 900M490 490L710 900M710 490L490 900" fill="none" stroke="#171717" stroke-width="16"/>
<path d="M600 110L710 490L600 750L490 490Z" fill="#d9b43e" opacity=".46"/>
<path d="M160 360L490 490L300 900Z" fill="#4e9baa" opacity=".24"/><path d="M1040 360L710 490L900 900Z" fill="#be3038" opacity=".22"/>'''
            elif style_id == "minimal":
                composition = f'''<rect width="1200" height="1500" fill="#fffdf8"/>
<circle cx="600" cy="735" r="455" fill="#f5f0e5" stroke="#171717" stroke-width="18"/>
<g transform="translate(300 290) scale(.50)">{drawing}</g>
<path d="M285 1235H915M365 1300H835" stroke="#171717" stroke-width="12"/>
<circle cx="600" cy="1300" r="16" fill="#c92d36"/>
<path d="M180 735H250M950 735H1020M600 180V250M600 1220V1290" stroke="#c92d36" stroke-width="10"/>'''
            else:
                composition = f'''<rect width="1200" height="1500" fill="#f0c849"/>
<path d="M600 70L1120 350V1150L600 1430L80 1150V350Z" fill="#fffdf3" stroke="#171717" stroke-width="24"/>
<path d="M100 360L340 505M1100 360L860 505M100 1140L340 995M1100 1140L860 995" stroke="#cc3038" stroke-width="22"/>
<g transform="translate(195 140) scale(.68)">{drawing}</g>
<path d="M100 740L250 680L215 780L350 755M1100 740L950 680L985 780L850 755" fill="none" stroke="#171717" stroke-width="14"/>
<circle cx="600" cy="750" r="545" fill="none" stroke="#171717" stroke-width="8" stroke-dasharray="8 20"/>'''
            svg = f'''<svg xmlns="http://www.w3.org/2000/svg" width="1200" height="1500" viewBox="0 0 1200 1500">{composition}</svg>'''
            svg_path = ASSETS / f"{ident}.svg"
            svg_path.write_text(svg, encoding='utf-8')
            master = ASSETS / f"{ident}.png"
            subprocess.run(['node', '-e', render_script, str(svg_path), '2400', str(master)], check=True, env=node_env)
            subprocess.run(['node', '-e', render_script, str(svg_path), '480', str(THUMBS / f"{ident}.png")], check=True, env=node_env)
            add_entry(ident, title, category, f"Original fan-art style variation. Character names and trademarks belong to {brand}.")

    for ident, title, category, filename in USER_REFERENCES:
        src = REFERENCES / filename
        if not src.is_file():
            raise FileNotFoundError(src)
        master = ASSETS / f"{ident}.png"
        thumb = THUMBS / f"{ident}.png"
        # Keep the user-supplied source photograph/art as-is, converted to PNG.
        subprocess.run(['convert', str(src), '-auto-orient', '-strip', '-resize', '2400x2400>', '-background', '#fffdf8', '-alpha', 'remove', str(master)], check=True)
        subprocess.run(['convert', str(master), '-resize', '480x480>', str(thumb)], check=True)
        add_entry(ident, title, category, "User-supplied reference image; creator and redistribution permissions not independently verified.")

    body = ',\n'.join(entries)
    source = f'''package com.wallscale.calligraphy

import com.wallscale.calligraphy.model.SampleArtwork

/** User-provided pop-art references and original Marvel/DC fan-art studies. */
internal object ComicCatalog {{
    val all: List<SampleArtwork> = listOf(
{body}
    )
}}
'''
    CATALOG.write_text(source, encoding='utf-8')
    print(f"Generated {len(entries)} comic and pop-art gallery samples ({len(ART) + len(characters) * len(styles) + len(all_characters) * len(extra_styles)} original fan-art illustrations, {len(USER_REFERENCES)} user references).")

if __name__ == '__main__':
    main()

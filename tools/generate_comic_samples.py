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
        add_entry(ident, title, category, "Original fan-art illustration. Marvel character names and trademarks belong to Marvel Entertainment.")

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

/** User-provided pop-art references and original Marvel fan-art studies. */
internal object ComicCatalog {{
    val all: List<SampleArtwork> = listOf(
{body}
    )
}}
'''
    CATALOG.write_text(source, encoding='utf-8')
    print(f"Generated {len(entries)} comic and pop-art gallery samples ({len(ART)} original fan-art illustrations, {len(USER_REFERENCES)} user references).")

if __name__ == '__main__':
    main()

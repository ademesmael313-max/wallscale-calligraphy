#!/usr/bin/env python3
"""Render contemporary Arabic sample cards from Reem Kufi vector glyph outlines.

Requires fonttools, uharfbuzz, pillow and resvg-js in a local development environment.
The app consumes the checked-in SVG masters and PNG exports, not these tools.
"""
from __future__ import annotations

import os
import re
import subprocess
from pathlib import Path

import uharfbuzz as hb
from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.ttLib import TTFont

ROOT = Path(__file__).resolve().parents[1]
FONT = ROOT / 'tools/fonts/ReemKufi-Bold.ttf'
NODE_ENV = os.environ.copy()
NODE_ENV['NODE_PATH'] = str(ROOT / 'tools/node_modules') + os.pathsep + NODE_ENV.get('NODE_PATH', '')
OUT = ROOT / 'app/src/main/assets/modern_calligraphy'
THUMBS = ROOT / 'app/src/main/res/drawable-nodpi'
CATALOG = ROOT / 'app/src/main/java/com/wallscale/calligraphy/ModernSampleCatalog.kt'
W, H = 1600, 1800

# Each entry is an original contemporary layout composition. The Arabic phrases
# are common devotional / inspirational expressions, accurately shaped by HarfBuzz.
DESIGNS = [
    dict(id='modern_bismillah', title='Bismillah', arabic='بسم الله الرحمن الرحيم', latin='In the name of God, the Most Merciful', style='Kufi · Arch', palette=('#F7F3EA','#163F3A','#C28E54'), motif='arch', weight=700),
    dict(id='modern_alhamdulillah', title='Alhamdulillah', arabic='الحمد لله', latin='All praise is for God', style='Kufi · Orbit', palette=('#F4F5F0','#243E6B','#D6A85F'), motif='orbit', weight=700),
    dict(id='modern_noor', title='Noor', arabic='نور', latin='Light', style='Kufi · Halo', palette=('#F8F3E8','#203B49','#D8B56E'), motif='halo', weight=700),
    dict(id='modern_salam', title='Salam', arabic='سلام', latin='Peace', style='Kufi · Ripple', palette=('#EDF4F1','#145C55','#E28A68'), motif='ripple', weight=700),
    dict(id='modern_hub', title='Hubb', arabic='حب', latin='Love', style='Kufi · Bloom', palette=('#FAF0EF','#742E4A','#D9918A'), motif='bloom', weight=700),
    dict(id='modern_sabr', title='Sabr', arabic='صبر', latin='Patience', style='Kufi · Stacked', palette=('#F2EFE8','#4D493E','#B67B48'), motif='stack', weight=700),
    dict(id='modern_tawakkul', title='Tawakkul', arabic='توكلت على الله', latin='I put my trust in God', style='Kufi · Horizon', palette=('#F3F5F8','#2A476D','#D59B66'), motif='horizon', weight=700),
    dict(id='modern_mashaallah', title='Masha Allah', arabic='ما شاء الله', latin='What God has willed', style='Kufi · Tile', palette=('#F4F2E8','#346257','#C77B5E'), motif='tile', weight=700),
    dict(id='modern_shukr', title='Shukr', arabic='شكراً لله', latin='Gratitude to God', style='Kufi · Garden', palette=('#F4F5EE','#415C3D','#C39356'), motif='garden', weight=700),
    dict(id='modern_jamal', title='Jamal', arabic='الجمال', latin='Beauty', style='Kufi · Frame', palette=('#F8F1EA','#553C67','#D6A16D'), motif='frame', weight=700),
    dict(id='modern_salaam_alaikum', title='As-salaam alaykum', arabic='السلام عليكم', latin='Peace be upon you', style='Kufi · Crescent', palette=('#F1F5F4','#214C56','#C5A25C'), motif='crescent', weight=700),
    dict(id='modern_kun_jamila', title='Kun Jameelan', arabic='كن جميلاً', latin='Be beautiful', style='Kufi · Lines', palette=('#F6F1E9','#4C465F','#D07A58'), motif='lines', weight=700),
]

font_bytes = FONT.read_bytes()
face = hb.Face(font_bytes)
hb_font = hb.Font(face)
hb_font.scale = (face.upem, face.upem)
font = TTFont(str(FONT))
glyphset = font.getGlyphSet()
glyph_order = font.getGlyphOrder()


def shape_path(text: str, max_w: float, max_h: float) -> tuple[str, float, float]:
    """HarfBuzz-shape RTL text and place glyph outline paths centered in an area."""
    buf = hb.Buffer()
    buf.add_str(text)
    buf.direction = 'rtl'
    buf.script = 'arab'
    buf.language = 'ar'
    hb.shape(hb_font, buf)
    infos, positions = buf.glyph_infos, buf.glyph_positions
    # HarfBuzz returns an RTL run in visual order (rightmost glyph first).
    # Our SVG canvas is laid out left-to-right, so that first visual glyph belongs
    # at the left edge and subsequent glyph positions advance across the canvas.
    cursor = 0.0
    placements = []
    min_x, min_y = float('inf'), float('inf')
    max_x, max_y = float('-inf'), float('-inf')
    for info, pos in zip(infos, positions):
        name = glyph_order[info.codepoint]
        glyph = glyphset[name]
        adv = float(pos.x_advance)
        x = cursor + pos.x_offset
        cursor += adv
        y = pos.y_offset
        bounds = font['glyf'][name]
        if hasattr(bounds, 'xMin'):
            x0, y0, x1, y1 = bounds.xMin, bounds.yMin, bounds.xMax, bounds.yMax
            min_x = min(min_x, x + x0); max_x = max(max_x, x + x1)
            min_y = min(min_y, y + y0); max_y = max(max_y, y + y1)
        pen = SVGPathPen(glyphset)
        glyph.draw(pen)
        d = pen.getCommands()
        if d:
            placements.append((d, x, y))
    if not placements or max_x <= min_x or max_y <= min_y:
        raise ValueError(f'Could not shape phrase: {text}')
    bounds_w, bounds_h = max_x - min_x, max_y - min_y
    scale = min(max_w / bounds_w, max_h / bounds_h)
    dest_x = (W - bounds_w * scale) / 2
    dest_y = (H - bounds_h * scale) / 2
    paths=[]
    for d, x, y in placements:
        tx = dest_x + (x - min_x) * scale
        # Font coordinates grow upward; SVG coordinates grow downward.
        baseline = dest_y + (max_y - y) * scale
        paths.append(f'<path d="{d}" transform="translate({tx:.3f},{baseline:.3f}) scale({scale:.6f},-{scale:.6f})"/>')
    return '\n'.join(paths), bounds_w * scale, bounds_h * scale


def motif(name: str, bg: str, ink: str, accent: str) -> str:
    # Thin, restrained geometric detail frames the phrase without competing with it.
    if name == 'arch':
        return f'''<path d="M230 1430V800a570 570 0 0 1 1140 0v630" fill="none" stroke="{accent}" stroke-width="9"/><path d="M290 1430V810a510 510 0 0 1 1020 0v620" fill="none" stroke="{ink}" stroke-opacity=".16" stroke-width="3"/><circle cx="800" cy="245" r="12" fill="{accent}"/>'''
    if name == 'orbit':
        return f'''<circle cx="800" cy="900" r="590" fill="none" stroke="{accent}" stroke-width="3"/><ellipse cx="800" cy="900" rx="670" ry="390" fill="none" stroke="{ink}" stroke-opacity=".16" stroke-width="3" transform="rotate(-28 800 900)"/><circle cx="1332" cy="587" r="18" fill="{accent}"/><circle cx="270" cy="1155" r="11" fill="{ink}"/>'''
    if name == 'halo':
        return f'''<circle cx="800" cy="850" r="590" fill="none" stroke="{accent}" stroke-width="5"/><circle cx="800" cy="850" r="548" fill="none" stroke="{accent}" stroke-width="2" opacity=".55"/><path d="M800 170v100M800 1430v100M120 850h100M1380 850h100" stroke="{ink}" stroke-width="5" stroke-linecap="round"/>'''
    if name == 'ripple':
        return f'''<path d="M180 1040c190-250 380-250 620 0s430 250 620 0" fill="none" stroke="{accent}" stroke-width="5"/><path d="M180 1115c190-250 380-250 620 0s430 250 620 0" fill="none" stroke="{ink}" stroke-opacity=".2" stroke-width="3"/><path d="M220 1185c180-210 360-210 580 0s400 210 580 0" fill="none" stroke="{accent}" stroke-opacity=".55" stroke-width="3"/>'''
    if name == 'bloom':
        petals=[]
        for a in range(0,360,45):
            petals.append(f'<ellipse cx="800" cy="360" rx="44" ry="120" fill="none" stroke="{accent}" stroke-width="5" transform="rotate({a} 800 900)"/>')
        return ''.join(petals)+f'<circle cx="800" cy="900" r="10" fill="{ink}"/>'
    if name == 'stack':
        return f'''<path d="M350 330h900M300 360h1000M350 1470h900M300 1440h1000" stroke="{accent}" stroke-width="4" stroke-linecap="round"/><path d="M460 390v1050M1140 390v1050" stroke="{ink}" stroke-opacity=".16" stroke-width="3"/><circle cx="800" cy="265" r="10" fill="{accent}"/><circle cx="800" cy="1535" r="10" fill="{accent}"/>'''
    if name == 'horizon':
        return f'''<path d="M180 1190h1240M260 1230h1080" stroke="{accent}" stroke-width="4"/><circle cx="800" cy="1220" r="220" fill="none" stroke="{ink}" stroke-opacity=".18" stroke-width="3"/><path d="M240 510h1120M350 470h900" stroke="{accent}" stroke-opacity=".5" stroke-width="3"/>'''
    if name == 'tile':
        return f'''<path d="M800 260l540 310v650l-540 310-540-310V570z" fill="none" stroke="{accent}" stroke-width="6"/><path d="M800 350l460 265v550l-460 265-460-265V615z" fill="none" stroke="{ink}" stroke-opacity=".2" stroke-width="3"/><circle cx="800" cy="900" r="580" fill="none" stroke="{accent}" stroke-opacity=".35" stroke-width="2"/>'''
    if name == 'garden':
        return f'''<path d="M800 1420V520M800 910c-220-20-320-160-330-350 210 10 330 120 330 350zM800 1080c210-20 320-150 330-330-200 10-330 110-330 330z" fill="none" stroke="{accent}" stroke-width="6" stroke-linecap="round" stroke-linejoin="round"/><circle cx="800" cy="400" r="14" fill="{ink}"/>'''
    if name == 'frame':
        return f'''<path d="M260 340h1080v1120H260z" fill="none" stroke="{accent}" stroke-width="5"/><path d="M310 390h980v1020H310z" fill="none" stroke="{ink}" stroke-opacity=".18" stroke-width="2"/><path d="M260 400l90-60M1340 400l-90-60M260 1400l90 60M1340 1400l-90 60" stroke="{accent}" stroke-width="6"/>'''
    if name == 'crescent':
        return f'''<circle cx="800" cy="500" r="190" fill="none" stroke="{accent}" stroke-width="7"/><circle cx="890" cy="450" r="160" fill="{bg}"/><path d="M280 1370h1040" stroke="{ink}" stroke-opacity=".18" stroke-width="4"/><path d="M390 1420h820" stroke="{accent}" stroke-width="4"/>'''
    if name == 'lines':
        return f'''<path d="M260 620h1080M340 660h920M260 1180h1080M340 1220h920" stroke="{accent}" stroke-width="4"/><circle cx="800" cy="390" r="8" fill="{ink}"/><circle cx="800" cy="1410" r="8" fill="{ink}"/>'''
    return ''


def xml_escape(s: str) -> str:
    return s.replace('&','&amp;').replace('<','&lt;').replace('>','&gt;').replace('"','&quot;')


def q(s: str) -> str:
    return '"' + s.replace('\\','\\\\').replace('"','\\"') + '"'

lines=['package com.wallscale.calligraphy','', 'import com.wallscale.calligraphy.model.SampleArtwork','', '/** Contemporary typography-led Arabic compositions built with Reem Kufi. */', 'internal object ModernSampleCatalog {', '    val all: List<SampleArtwork> = listOf(']
for index,item in enumerate(DESIGNS):
    bg,ink,accent=item['palette']
    path,tw,th=shape_path(item['arabic'],max_w=1270,max_h=650)
    motif_svg=motif(item['motif'],bg,ink,accent)
    # Label and small design index establish a contemporary poster/art-print finish.
    svg=f'''<svg xmlns="http://www.w3.org/2000/svg" width="{W}" height="{H}" viewBox="0 0 {W} {H}">
<rect width="1600" height="1800" fill="{bg}"/>
{motif_svg}
<g fill="{ink}" stroke="{ink}" stroke-linejoin="round" stroke-linecap="round">{path}</g>
<path d="M560 1545h480" stroke="{accent}" stroke-width="5" stroke-linecap="round"/>
<text x="800" y="1620" text-anchor="middle" fill="{ink}" font-family="sans-serif" font-size="36" letter-spacing="5">{xml_escape(item['latin'].upper())}</text>
<text x="800" y="1690" text-anchor="middle" fill="{ink}" fill-opacity=".5" font-family="sans-serif" font-size="20" letter-spacing="7">MODERN ARABIC · {index+1:02d}</text>
</svg>'''
    svg_path=OUT/(item['id']+'.svg')
    svg_path.write_text(svg)
    # The app uses a print-ready 3200 px master (small, sharp, lossless).
    png=subprocess.check_output(['node','-e', '''const fs=require("fs");const {Resvg}=require("@resvg/resvg-js");const src=fs.readFileSync(process.argv[1],"utf8");const out=new Resvg(src,{fitTo:{mode:"width",value:3200}}).render().asPng();process.stdout.write(out);''', str(svg_path)], env=NODE_ENV)
    (OUT/(item['id']+'.png')).write_bytes(png)
    # Gallery preview at a fraction of the master resolution.
    thumb=subprocess.check_output(['node','-e', '''const fs=require("fs");const {Resvg}=require("@resvg/resvg-js");const src=fs.readFileSync(process.argv[1],"utf8");const out=new Resvg(src,{fitTo:{mode:"width",value:480}}).render().asPng();process.stdout.write(out);''', str(svg_path)], env=NODE_ENV)
    (THUMBS/(item['id']+'.png')).write_bytes(thumb)
    lines.extend([
      '        SampleArtwork(',
      f'            id = {q(item["id"])},',
      f'            title = {q(item["title"])},',
      f'            subtitle = {q(item["style"])},',
      f'            arabic = {q(item["arabic"])},',
      f'            assetPath = {q("modern_calligraphy/"+item["id"]+".png")},',
      f'            drawableRes = R.drawable.{item["id"]}',
      '        )'+(',' if index<len(DESIGNS)-1 else '')
    ])
    print('rendered',item['id'],len(png),'bytes')
lines+=['    )','}']
CATALOG.write_text('\n'.join(lines)+'\n')
print('Modern sample count:',len(DESIGNS))
print('Masters MiB:',round(sum(p.stat().st_size for p in OUT.glob('*.png'))/1048576,2))

#!/usr/bin/env python3
"""Render verified Tanzil ayat as high-resolution Qur'anic calligraphy artwork.

The verse strings in quranic-verses.json are verbatim Tanzil Uthmani v1.1 text.
This renderer changes layout only (line wrapping and vector glyph rendering); it
never edits, normalizes, transliterates, or truncates the Arabic source strings.
"""
from __future__ import annotations

import json
import os
import subprocess
import struct
import zlib
from pathlib import Path
from xml.sax.saxutils import escape

import uharfbuzz as hb
from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.ttLib import TTFont

ROOT = Path(__file__).resolve().parents[1]
DATA = json.loads((ROOT / 'tools/quranic-verses.json').read_text(encoding='utf-8'))
NOTICE = DATA['copyright_notice'].rstrip('\n')
FONT = ROOT / 'tools/fonts/AmiriQuran-Regular.ttf'
OUT = ROOT / 'app/src/main/assets/quranic_calligraphy'
THUMBS = ROOT / 'app/src/main/res/drawable-nodpi'
CATALOG = ROOT / 'app/src/main/java/com/wallscale/calligraphy/QuranicSampleCatalog.kt'
W, H = 1600, 1800
NODE_ENV = os.environ.copy()
NODE_ENV['NODE_PATH'] = str(ROOT / 'tools/node_modules') + os.pathsep + NODE_ENV.get('NODE_PATH', '')

font_bytes = FONT.read_bytes()
face = hb.Face(font_bytes)
hb_font = hb.Font(face)
hb_font.scale = (face.upem, face.upem)
font = TTFont(str(FONT))
glyphset = font.getGlyphSet()
glyph_order = font.getGlyphOrder()

def shape_line(text: str):
    """Return RTL glyph paths and their exact font-unit extents for one line."""
    buf = hb.Buffer()
    buf.add_str(text)
    buf.direction = 'rtl'
    buf.script = 'arab'
    buf.language = 'ar'
    hb.shape(hb_font, buf)
    if any(info.codepoint == 0 for info in buf.glyph_infos):
        raise ValueError(f'Amiri Quran Regular lacks a glyph in line {text!r}')
    cursor = 0.0
    paths = []
    min_x, min_y = float('inf'), float('inf')
    max_x, max_y = float('-inf'), float('-inf')
    advance = 0.0
    for info, pos in zip(buf.glyph_infos, buf.glyph_positions):
        name = glyph_order[info.codepoint]
        glyph = glyphset[name]
        x = cursor + pos.x_offset
        y = pos.y_offset
        cursor += pos.x_advance
        advance += pos.x_advance
        bounds = font['glyf'][name]
        if hasattr(bounds, 'xMin'):
            min_x = min(min_x, x + bounds.xMin)
            max_x = max(max_x, x + bounds.xMax)
            min_y = min(min_y, y + bounds.yMin)
            max_y = max(max_y, y + bounds.yMax)
        pen = SVGPathPen(glyphset)
        glyph.draw(pen)
        d = pen.getCommands()
        if d:
            paths.append((d, x, y))
    if not paths or max_x <= min_x or max_y <= min_y:
        raise ValueError(f'Could not shape verse line {text!r}')
    return paths, (min_x, min_y, max_x, max_y), advance


def layout_verse(text: str) -> str:
    """Wrap only between existing words, then render the unchanged full verse."""
    words = text.split(' ')
    lines: list[str] = []
    current = ''
    max_advance = 13000  # Amiri Quran font units; wraps long ayat into broad lines.
    for word in words:
        candidate = word if not current else current + ' ' + word
        _, _, advance = shape_line(candidate)
        if current and advance > max_advance:
            lines.append(current)
            current = word
        else:
            current = candidate
    if current:
        lines.append(current)

    shaped = [shape_line(line) for line in lines]
    widths = [b[2] - b[0] for _, b, _ in shaped]
    heights = [b[3] - b[1] for _, b, _ in shaped]
    widest = max(widths)
    # Airy line leading helps preserve the clear outlines and diacritics.
    gap_units = 170
    block_h = sum(heights) + gap_units * (len(lines) - 1)
    scale = min(1380 / widest, 1070 / block_h)
    x_start = (W - widest * scale) / 2
    block_top = 870 - block_h * scale / 2
    parts = []
    line_top = block_top
    for (paths, bounds, _), height in zip(shaped, heights):
        min_x, min_y, max_x, max_y = bounds
        for d, x, y in paths:
            tx = x_start + (x - min_x) * scale
            baseline = line_top + (max_y - y) * scale
            parts.append(
                f'<path d="{d}" transform="translate({tx:.4f},{baseline:.4f}) '
                f'scale({scale:.7f},-{scale:.7f})"/>'
            )
        line_top += (height + gap_units) * scale
    return '\n'.join(parts)


def decor(motif: str, bg: str, ink: str, accent: str) -> str:
    if motif == 'arch':
        return f'<path d="M170 1450V770a630 630 0 0 1 1260 0v680" fill="none" stroke="{accent}" stroke-width="8"/><path d="M235 1450V785a565 565 0 0 1 1130 0v665" fill="none" stroke="{ink}" opacity=".16" stroke-width="3"/>'
    if motif == 'orbit':
        return f'<circle cx="800" cy="300" r="78" fill="none" stroke="{accent}" stroke-width="5"/><ellipse cx="800" cy="300" rx="118" ry="42" fill="none" stroke="{ink}" opacity=".2" stroke-width="3" transform="rotate(-28 800 300)"/><circle cx="910" cy="255" r="12" fill="{accent}"/>'
    if motif == 'ripple':
        return f'<path d="M125 520q675-310 1350 0M155 1280q645-300 1290 0M205 1340q595-240 1190 0" fill="none" stroke="{accent}" stroke-width="4"/><path d="M160 480q640-260 1280 0" fill="none" stroke="{ink}" opacity=".14" stroke-width="3"/>'
    if motif == 'halo':
        return f'<circle cx="800" cy="270" r="68" fill="none" stroke="{accent}" stroke-width="5"/><circle cx="800" cy="270" r="49" fill="none" stroke="{accent}" opacity=".45" stroke-width="2"/><path d="M800 150v42M680 270h42M878 270h42M800 348v42" stroke="{ink}" stroke-width="4"/>'
    if motif == 'frame':
        return f'<path d="M180 250h1240v1260H180z" fill="none" stroke="{accent}" stroke-width="5"/><path d="M230 300h1140v1160H230z" fill="none" stroke="{ink}" opacity=".15" stroke-width="2"/>'
    if motif == 'light':
        return f'<circle cx="800" cy="250" r="58" fill="none" stroke="{accent}" stroke-width="5"/><circle cx="800" cy="250" r="39" fill="none" stroke="{accent}" opacity=".55" stroke-width="2"/><path d="M800 105v70M720 130l38 58M880 130l-38 58M675 220h65M925 220h-65M720 315l38-38M880 315l-38-38" stroke="{accent}" stroke-width="4" stroke-linecap="round"/>'
    if motif == 'garden':
        return f'<path d="M800 520V300M800 420c-100-5-150-70-155-160 105 5 155 65 155 160zM800 455c100-5 150-70 155-160-105 5-155 65-155 160z" fill="none" stroke="{accent}" stroke-width="6" stroke-linejoin="round"/><circle cx="800" cy="255" r="12" fill="{ink}"/>'
    if motif == 'mountain':
        return f'<path d="M180 1430l350-120 180 85 260-155 450 190" fill="none" stroke="{accent}" stroke-width="6" stroke-linejoin="round"/><path d="M250 1475h1100" stroke="{ink}" opacity=".18" stroke-width="3"/>'
    if motif == 'lines':
        return f'<path d="M200 410h1200M280 450h1040M200 1390h1200M280 1430h1040" stroke="{accent}" stroke-width="4"/><circle cx="800" cy="290" r="9" fill="{ink}"/>'
    if motif == 'crescent':
        return f'<circle cx="800" cy="280" r="160" fill="none" stroke="{accent}" stroke-width="7"/><circle cx="885" cy="235" r="135" fill="{bg}"/><path d="M240 1450h1120" stroke="{ink}" opacity=".18" stroke-width="4"/>'
    if motif == 'stack':
        return f'<path d="M320 250h960M260 285h1080M320 1490h960M260 1455h1080" stroke="{accent}" stroke-width="4"/>'
    return ''


def esc(text: str) -> str:
    return escape(text, {'"': '&quot;'})


def add_itxt(png: bytes, key: str, value: str) -> bytes:
    """Embed the required full source notice and verse reference in PNG metadata."""
    keyword = key.encode('latin-1')
    payload = keyword + b'\x00\x00\x00\x00\x00' + value.encode('utf-8')
    chunk_type = b'iTXt'
    chunk = struct.pack('>I', len(payload)) + chunk_type + payload
    chunk += struct.pack('>I', zlib.crc32(chunk_type + payload) & 0xffffffff)
    # Insert metadata immediately after IHDR (8-byte signature + one 25-byte chunk).
    return png[:33] + chunk + png[33:]


def q(s: str) -> str:
    return '"' + s.replace('\\', '\\\\').replace('"', '\\"') + '"'

OUT.mkdir(parents=True, exist_ok=True)
THUMBS.mkdir(parents=True, exist_ok=True)

# Keep the exact text in an XML metadata node and a comment so vector-source
# files retain the full Tanzil copyright block as required by its terms.
notice_comment = '<!--\n' + NOTICE.replace('--', '- -') + '\n-->'
lines = [
    'package com.wallscale.calligraphy', '',
    'import com.wallscale.calligraphy.model.SampleArtwork', '',
    '/**',
    ' * Selected Quranic ayat rendered verbatim from Tanzil Quran Text (Uthmani v1.1).',
    ' * The complete required source notice is reproduced below; do not edit the Arabic strings.',
    ' *',
    ' * ' + NOTICE.replace('\n', '\n * '),
    ' */',
    'internal object QuranicSampleCatalog {',
    '    const val sourceCredit: String = "Qur\'anic text: Tanzil Quran Text (Uthmani, Version 1.1) · https://tanzil.net/ · CC BY 3.0, verbatim only"',
    '    const val copyrightNotice: String = """' + NOTICE + '"""',
    '    val all: List<SampleArtwork> = listOf('
]

for index, verse in enumerate(DATA['verses']):
    verse_text = verse['text']
    assert verse_text and verse['reference'] and verse['global_number'] > 0
    assert '\n' not in verse_text and '\r' not in verse_text
    paths = layout_verse(verse_text)
    bg, ink, accent = verse['background'], verse['ink'], verse['accent']
    ref = verse['reference']
    citation = esc(verse['subtitle'])
    title = esc(verse['title'])
    svg = f'''<svg xmlns="http://www.w3.org/2000/svg" xmlns:tanzil="https://tanzil.net/ns/verse" width="{W}" height="{H}" viewBox="0 0 {W} {H}">
{notice_comment}
<metadata><tanzil:source>Tanzil Quran Text (Uthmani, Version 1.1), https://tanzil.net/</tanzil:source><tanzil:reference>{esc(ref)}</tanzil:reference><tanzil:arabic>{esc(verse_text)}</tanzil:arabic><tanzil:copyright>{esc(NOTICE)}</tanzil:copyright></metadata>
<rect width="1600" height="1800" fill="{bg}"/>
{decor(verse['motif'], bg, ink, accent)}
<g fill="{ink}" stroke="{ink}" stroke-linejoin="round" stroke-linecap="round">{paths}</g>
<path d="M550 1510h500" stroke="{accent}" stroke-width="5" stroke-linecap="round"/>
<text x="800" y="1580" text-anchor="middle" fill="{ink}" font-family="sans-serif" font-size="34" letter-spacing="4">{title.upper()}</text>
<text x="800" y="1640" text-anchor="middle" fill="{ink}" fill-opacity=".75" font-family="sans-serif" font-size="25" letter-spacing="2">{citation}</text>
<text x="800" y="1705" text-anchor="middle" fill="{ink}" fill-opacity=".5" font-family="sans-serif" font-size="18" letter-spacing="5">TANZIL · UTHMANI 1.1</text>
</svg>'''
    svg_path = OUT / (verse['id'] + '.svg')
    svg_path.write_text(svg, encoding='utf-8')
    render_script = '''const fs=require("fs");const {Resvg}=require("@resvg/resvg-js");const src=fs.readFileSync(process.argv[1],"utf8");const w=Number(process.argv[2]);process.stdout.write(new Resvg(src,{fitTo:{mode:"width",value:w}}).render().asPng());'''
    master = subprocess.check_output(['node', '-e', render_script, str(svg_path), '3200'], env=NODE_ENV)
    tags = f"{NOTICE}\n\nTanzil source: https://tanzil.net/\nText version: Uthmani 1.1\nAyah reference: {ref}\nVerbatim Arabic text: {verse_text}"
    master = add_itxt(master, 'Tanzil Copyright and Ayah', tags)
    (OUT / (verse['id'] + '.png')).write_bytes(master)
    thumb = subprocess.check_output(['node', '-e', render_script, str(svg_path), '480'], env=NODE_ENV)
    thumb = add_itxt(thumb, 'Tanzil Copyright and Ayah', tags)
    (THUMBS / (verse['id'] + '.png')).write_bytes(thumb)
    subtitle = "Qur'anic · " + verse["subtitle"]
    lines.extend([
        '        SampleArtwork(',
        f'            id = {q(verse["id"])},',
        f'            title = {q(verse["title"])},',
        f'            subtitle = {q(subtitle)},',
        f'            arabic = {q(verse_text)},',
        f'            assetPath = {q("quranic_calligraphy/" + verse["id"] + ".png")},',
        f'            drawableRes = R.drawable.{verse["id"]},',
        '            attribution = sourceCredit',
        '        )' + (',' if index < len(DATA['verses']) - 1 else '')
    ])
    print('rendered', verse['reference'], verse['title'], len(master), 'bytes')
lines += ['    )', '}']
CATALOG.write_text('\n'.join(lines) + '\n', encoding='utf-8')
print('Quranic samples:', len(DATA['verses']))
print('Master PNG size MiB:', round(sum(p.stat().st_size for p in OUT.glob('*.png')) / 1048576, 2))

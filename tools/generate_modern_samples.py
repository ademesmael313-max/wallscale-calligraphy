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

# A substantial second wave of original poster compositions; the wordings are
# common Arabic devotional, welcoming, and inspirational phrases.
EXTRA_PHRASES = [
    ('inshallah', 'Insha Allah', 'إن شاء الله', 'If God wills'),
    ('subhanallah', 'Subhan Allah', 'سبحان الله', 'Glory to God'),
    ('allahu_akbar', 'Allahu Akbar', 'الله أكبر', 'God is greatest'),
    ('la_ilaha_illallah', 'La ilaha illa Allah', 'لا إله إلا الله', 'There is no god but God'),
    ('astaghfirullah', 'Astaghfirullah', 'أستغفر الله', 'I seek God’s forgiveness'),
    ('hasbiyallah', 'Hasbi Allah', 'حسبي الله', 'God is sufficient for me'),
    ('rahma', 'Rahma', 'رحمة', 'Mercy'),
    ('baraka', 'Baraka', 'بركة', 'Blessing'),
    ('sakina', 'Sakina', 'سكينة', 'Serenity'),
    ('yaqin', 'Yaqin', 'يقين', 'Certainty'),
    ('amal', 'Amal', 'أمل', 'Hope'),
    ('rida', 'Rida', 'رضا', 'Contentment'),
    ('hayat', 'Hayat', 'حياة', 'Life'),
    ('ilm_nur', 'Al-ilm Nur', 'العلم نور', 'Knowledge is light'),
    ('ikhlas', 'Ikhlas', 'إخلاص', 'Sincerity'),
    ('tawbah', 'Tawbah', 'توبة', 'Repentance'),
    ('wafa', 'Wafa', 'وفاء', 'Loyalty'),
    ('salam_alqalb', 'Salam al-Qalb', 'سلام القلب', 'Peace of the heart'),
    ('najah', 'Najah', 'نجاح', 'Success'),
    ('farah', 'Farah', 'فرح', 'Joy'),
    ('khayr', 'Khayr', 'خير', 'Goodness'),
    ('shukran', 'Shukran', 'شكراً', 'Thank you'),
    ('marhaba', 'Marhaba', 'مرحبا', 'Welcome'),
    ('ahlan_wasahlan', 'Ahlan wa Sahlan', 'أهلاً وسهلاً', 'A warm welcome'),
    ('sabah_alkhayr', 'Sabah al-Khayr', 'صباح الخير', 'Good morning'),
    ('masa_alkhayr', 'Masa al-Khayr', 'مساء الخير', 'Good evening'),
    ('kun_lateefan', 'Kun Lateefan', 'كن لطيفاً', 'Be gentle'),
    ('bidaya_jadida', 'Bidaya Jadida', 'بداية جديدة', 'A new beginning'),
    ('kull_yawm_fursa', 'Kull Yawm Fursa', 'كل يوم فرصة', 'Every day is an opportunity'),
    ('tumaanina', 'Tumaanina', 'طمأنينة', 'Tranquility'),
    ('mawadda', 'Mawadda', 'مودة', 'Affection'),
    ('ya_karim', 'Ya Karim', 'يا كريم', 'O Most Generous'),
    ('ya_lateef', 'Ya Lateef', 'يا لطيف', 'O Most Gentle'),
    ('ya_rab', 'Ya Rabb', 'يا رب', 'My Lord'),
    ('husn_alzann', 'Husn al-Zann', 'حسن الظن', 'Good expectation'),
    ('alkhayr_qadim', 'Al-Khayr Qadim', 'الخير قادم', 'Good is coming'),
]
EXTRA_PALETTES = [
    ('#F4F0E7','#244A45','#C49A59'), ('#F1F4F2','#304A6B','#D4A76A'),
    ('#F7F1E9','#5D3D50','#D59478'), ('#EEF3F0','#285359','#C5A25C'),
    ('#F4F2E8','#48523D','#C79455'), ('#F5EFF0','#633A58','#D19B75'),
    ('#F2F4F7','#344B73','#D0A15B'), ('#F8F2E8','#3E5149','#BC8650'),
    ('#F1F3ED','#45604B','#D2A968'), ('#F6F0E9','#63494A','#C78E66'),
    ('#EEF3F5','#355669','#CEA45D'), ('#F7F0E7','#574B68','#C39459'),
]
EXTRA_MOTIFS = ['seal','bottom_wave','corners','topdiamond','sidepillars','ribbon',
                'rosette','stars','lower_halo','top_arch','bottom_leaf','badge']
for extra_index, (slug, title, arabic, latin) in enumerate(EXTRA_PHRASES):
    motif_name = EXTRA_MOTIFS[extra_index % len(EXTRA_MOTIFS)]
    DESIGNS.append(dict(
        id='modern_' + slug, title=title, arabic=arabic, latin=latin,
        style='Kufi · ' + motif_name.replace('_', ' ').title(),
        palette=EXTRA_PALETTES[extra_index % len(EXTRA_PALETTES)],
        motif=motif_name, weight=700,
    ))

# A new vivid subcollection pairs layered, multi-ink lettering with denser
# arabesque, rosette, and mosaic detailing while keeping the phrase unobstructed.
COLORFUL_PHRASES = [
    ('ya_noor','Ya Noor','يا نور','O Light'),
    ('ya_salam','Ya Salam','يا سلام','O Peace'),
    ('aljamal','Al-Jamal','الجمال','Beauty'),
    ('alataa','Al-Ataa','العطاء','Generosity'),
    ('ibdaa','Ibdaa','إبداع','Creativity'),
    ('shaghaf','Shaghaf','شغف','Passion'),
    ('amal_jadid','Amal Jadid','أمل جديد','New hope'),
    ('noor_salam','Noor wa Salam','نور وسلام','Light and peace'),
    ('hub_salam','Hubb wa Salam','حب وسلام','Love and peace'),
    ('qalb_dhahab','Qalb min Dhahab','قلب من ذهب','A heart of gold'),
    ('hayat_jamila','Al-Hayat Jamila','الحياة جميلة','Life is beautiful'),
    ('rooh_jamila','Rooh Jamila','روح جميلة','A beautiful soul'),
    ('naseem_sabah','Naseem al-Sabah','نسيم الصباح','Morning breeze'),
    ('shams_alamal','Shams al-Amal','شمس الأمل','Sun of hope'),
    ('fann_hayat','Fann wa Hayat','فن وحياة','Art and life'),
    ('horouf_arabiya','Horouf Arabiya','حروف عربية','Arabic letters'),
    ('ishq_al_khatt','Ishq al-Khatt','عشق الخط','Love of calligraphy'),
    ('reesha_qalam','Reesha wa Qalam','ريشة وقلم','Brush and pen'),
    ('alwan_alhayat','Alwan al-Hayat','ألوان الحياة','Colors of life'),
    ('hulm_kabir','Hulm Kabir','حلم كبير','A big dream'),
    ('nahw_alqimma','Nahw al-Qimma','نحو القمة','Toward the summit'),
    ('salam_mawadda','Salam wa Mawadda','سلام ومودة','Peace and affection'),
    ('zahra_alamal','Zahra al-Amal','زهرة الأمل','Flower of hope'),
    ('farah_alqalb','Farah al-Qalb','فرح القلب','Joy of the heart'),
]
COLOR_PALETTES = [
    ('#FCF4E8','#243A74','#D64E62','#ECAF3E'),
    ('#EDF7F6','#175C67','#E7795D','#7652A3'),
    ('#FBF0F5','#69436D','#E0536B','#E8B94D'),
    ('#EFF4E8','#426243','#D47C45','#5577C6'),
    ('#F6F1FF','#4B3F83','#D483B6','#E5AA45'),
    ('#FFF3E9','#723E3A','#E28248','#2D7C89'),
    ('#EEF6FF','#334A8C','#E65764','#F0BE4F'),
    ('#F5F6E9','#454C44','#D57E49','#548C93'),
    ('#FFF4E6','#713D53','#E2A23E','#4D83A5'),
    ('#EFF5FA','#3C536D','#D76C62','#58A18B'),
    ('#F8EFF4','#593A61','#E18B68','#D1B148'),
    ('#F1F5E9','#3F6148','#C35B57','#D7A640'),
]
COLOR_MOTIFS = ['chromatic_mandala','chromatic_arch','chromatic_mosaic','chromatic_flora',
                'chromatic_sun','chromatic_tiles','chromatic_corners','chromatic_pearls',
                'chromatic_swirls','chromatic_rosette','chromatic_kufic','chromatic_ribbon']
for color_index, (slug, title, arabic, latin) in enumerate(COLORFUL_PHRASES):
    ornament = COLOR_MOTIFS[color_index % len(COLOR_MOTIFS)]
    DESIGNS.append(dict(
        id='modern_color_' + slug, title=title, arabic=arabic, latin=latin,
        style='Colorful · ' + ornament.removeprefix('chromatic_').replace('_',' ').title(),
        palette=COLOR_PALETTES[color_index % len(COLOR_PALETTES)],
        motif=ornament, weight=700, colorful=True,
    ))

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
    if any(info.codepoint == 0 for info in infos):
        raise ValueError(f'Reem Kufi Bold lacks a glyph in phrase: {text!r}')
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


def motif(name: str, bg: str, ink: str, accent: str, secondary=None) -> str:
    # Thin, restrained geometric detail frames the phrase without competing with it.
    secondary = secondary or accent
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
    if name == 'seal':
        return f'''<circle cx="800" cy="285" r="82" fill="none" stroke="{accent}" stroke-width="5"/><circle cx="800" cy="285" r="58" fill="none" stroke="{ink}" stroke-opacity=".22" stroke-width="3"/><path d="M800 170v35M685 285h35M880 285h35M800 365v35" stroke="{accent}" stroke-width="4"/>'''
    if name == 'bottom_wave':
        return f'''<path d="M150 1370c220-100 390-100 650 0s430 100 650 0M200 1430c200-80 370-80 600 0s400 80 600 0" fill="none" stroke="{accent}" stroke-width="5"/><circle cx="800" cy="1490" r="9" fill="{ink}"/>'''
    if name == 'corners':
        return f'''<path d="M100 470V250h220M1500 470V250h-220M100 1330v220h220M1500 1330v220h-220" fill="none" stroke="{accent}" stroke-width="6"/><path d="M125 470V275h195M1475 470V275h-195M125 1330v195h195M1475 1330v195h-195" fill="none" stroke="{ink}" stroke-opacity=".18" stroke-width="2"/>'''
    if name == 'topdiamond':
        return f'''<path d="M800 195l105 95-105 95-105-95zM800 235l60 55-60 55-60-55z" fill="none" stroke="{accent}" stroke-width="4"/><circle cx="800" cy="290" r="7" fill="{ink}"/>'''
    if name == 'sidepillars':
        return f'''<path d="M75 500c45 180-45 390 0 610M1525 500c-45 180 45 390 0 610" fill="none" stroke="{accent}" stroke-width="5"/><circle cx="75" cy="450" r="11" fill="{ink}"/><circle cx="1525" cy="450" r="11" fill="{ink}"/><circle cx="75" cy="1160" r="11" fill="{ink}"/><circle cx="1525" cy="1160" r="11" fill="{ink}"/>'''
    if name == 'ribbon':
        return f'''<path d="M300 300h1000M400 340h800M300 1420h1000M400 1460h800" stroke="{accent}" stroke-width="4"/><path d="M760 280l40-28 40 28-40 28zM760 1440l40-28 40 28-40 28z" fill="{ink}"/>'''
    if name == 'rosette':
        petals=[]
        for angle in range(0,360,45):
            petals.append(f'<ellipse cx="800" cy="285" rx="20" ry="66" fill="none" stroke="{accent}" stroke-width="3" transform="rotate({angle} 800 285)"/>')
        return ''.join(petals)+f'<circle cx="800" cy="285" r="9" fill="{ink}"/>'
    if name == 'stars':
        return f'''<path d="M190 300l15 38 40 2-31 25 10 39-34-22-34 22 10-39-31-25 40-2zM1410 300l15 38 40 2-31 25 10 39-34-22-34 22 10-39-31-25 40-2zM190 1390l15 38 40 2-31 25 10 39-34-22-34 22 10-39-31-25 40-2zM1410 1390l15 38 40 2-31 25 10 39-34-22-34 22 10-39-31-25 40-2z" fill="none" stroke="{accent}" stroke-width="4"/>'''
    if name == 'lower_halo':
        return f'''<ellipse cx="800" cy="1440" rx="185" ry="58" fill="none" stroke="{accent}" stroke-width="5"/><ellipse cx="800" cy="1440" rx="140" ry="35" fill="none" stroke="{ink}" stroke-opacity=".22" stroke-width="3"/><circle cx="800" cy="1440" r="8" fill="{accent}"/>'''
    if name == 'top_arch':
        return f'''<path d="M650 375v-65a150 150 0 0 1 300 0v65M690 375v-65a110 110 0 0 1 220 0v65" fill="none" stroke="{accent}" stroke-width="5"/><circle cx="800" cy="225" r="8" fill="{ink}"/>'''
    if name == 'bottom_leaf':
        return f'''<path d="M800 1490v-130m0 80c-70-5-100-50-105-105 70 4 105 40 105 105zm0-20c70-5 100-50 105-105-70 4-105 40-105 105z" fill="none" stroke="{accent}" stroke-width="5" stroke-linejoin="round"/>'''
    if name == 'badge':
        return f'''<circle cx="800" cy="1440" r="78" fill="none" stroke="{accent}" stroke-width="5"/><circle cx="800" cy="1440" r="57" fill="none" stroke="{ink}" stroke-opacity=".24" stroke-width="3"/><path d="M800 1338v25M698 1440h25M877 1440h25M800 1517v25" stroke="{accent}" stroke-width="4"/>'''
    if name == 'chromatic_mandala':
        petals=[]
        for angle in range(0,360,30):
            color=accent if angle % 60 == 0 else secondary
            petals.append(f'<ellipse cx="800" cy="285" rx="24" ry="90" fill="none" stroke="{color}" stroke-width="6" transform="rotate({angle} 800 285)"/>')
        return ''.join(petals)+f'<circle cx="800" cy="285" r="42" fill="{bg}" stroke="{ink}" stroke-width="4"/><circle cx="800" cy="285" r="20" fill="{accent}"/><path d="M650 430h300M680 1460h240" stroke="{secondary}" stroke-width="4"/>'
    if name == 'chromatic_arch':
        return f'''<path d="M70 1500V720a730 730 0 0 1 1460 0v780" fill="none" stroke="{accent}" stroke-width="10"/><path d="M105 1500V735a695 695 0 0 1 1390 0v765" fill="none" stroke="{secondary}" stroke-width="5"/><path d="M145 1500V750a655 655 0 0 1 1310 0v750" fill="none" stroke="{ink}" stroke-opacity=".22" stroke-width="3"/><circle cx="800" cy="235" r="18" fill="{accent}" stroke="{secondary}" stroke-width="7"/>'''
    if name == 'chromatic_mosaic':
        shapes=[]
        for x in (145,260,1340,1455):
            for y in (280,395,1390,1505):
                c=accent if (x+y)%2 else secondary
                shapes.append(f'<path d="M{x} {y-30}l30 30-30 30-30-30z" fill="none" stroke="{c}" stroke-width="5"/><circle cx="{x}" cy="{y}" r="7" fill="{ink}"/>')
        return ''.join(shapes)+f'<path d="M360 260h880M360 1540h880" stroke="{secondary}" stroke-width="3" opacity=".7"/>'
    if name == 'chromatic_flora':
        return f'''<path d="M95 1480C220 1280 35 1130 125 930S55 570 145 370M1505 1480c-125-200 60-350-30-550s70-360-20-560" fill="none" stroke="{accent}" stroke-width="8"/><path d="M115 1290c-55-20-80-70-72-125 65 8 92 50 72 125zm20-290c55-20 80-70 72-125-65 8-92 50-72 125zm-15-335c-55-20-80-70-72-125 65 8 92 50 72 125zm1360 625c55-20 80-70 72-125-65 8-92 50-72 125zm-20-290c-55-20-80-70-72-125 65 8 92 50 72 125zm15-335c55-20 80-70 72-125-65 8-92 50-72 125z" fill="none" stroke="{secondary}" stroke-width="6"/><circle cx="125" cy="370" r="13" fill="{ink}"/><circle cx="1475" cy="370" r="13" fill="{ink}"/>'''
    if name == 'chromatic_sun':
        return f'''<circle cx="800" cy="290" r="88" fill="none" stroke="{accent}" stroke-width="10"/><circle cx="800" cy="290" r="64" fill="none" stroke="{secondary}" stroke-width="5"/><circle cx="800" cy="290" r="38" fill="{accent}" opacity=".7"/><path d="M800 125v55M800 400v55M635 290h55M910 290h55M683 173l40 40M877 367l40 40M917 173l-40 40M723 367l-40 40" stroke="{ink}" stroke-width="7" stroke-linecap="round"/><path d="M570 460h460" stroke="{secondary}" stroke-width="5"/>'''
    if name == 'chromatic_tiles':
        tiles=[]
        for x,y in ((150,350),(1450,350),(150,1430),(1450,1430)):
            tiles.append(f'<path d="M{x} {y-60}l52 30v60l-52 30-52-30v-60z" fill="none" stroke="{accent}" stroke-width="6"/><path d="M{x} {y-34}l29 17v34l-29 17-29-17v-34z" fill="none" stroke="{secondary}" stroke-width="4"/><circle cx="{x}" cy="{y}" r="8" fill="{ink}"/>')
        return ''.join(tiles)+f'<path d="M350 245h900M350 1555h900" stroke="{secondary}" stroke-width="3"/>'
    if name == 'chromatic_corners':
        return f'''<path d="M82 500V230h285M1518 500V230h-285M82 1300v270h285M1518 1300v270h-285" fill="none" stroke="{accent}" stroke-width="10"/><path d="M112 500V260h255M1488 500V260h-255M112 1300v240h255M1488 1300v240h-255" fill="none" stroke="{secondary}" stroke-width="5"/><circle cx="367" cy="230" r="12" fill="{ink}"/><circle cx="1233" cy="230" r="12" fill="{ink}"/><circle cx="367" cy="1570" r="12" fill="{ink}"/><circle cx="1233" cy="1570" r="12" fill="{ink}"/>'''
    if name == 'chromatic_pearls':
        beads=[]
        for i,x in enumerate(range(350,1251,100)):
            c=accent if i%2==0 else secondary
            beads.append(f'<circle cx="{x}" cy="255" r="{7+(i%3)*3}" fill="{c}"/><circle cx="{x}" cy="1545" r="{7+(i%3)*3}" fill="{c}"/>')
        return ''.join(beads)+f'<path d="M300 255h-95M1300 255h95M300 1545h-95M1300 1545h95" stroke="{ink}" stroke-width="3" opacity=".55"/>'
    if name == 'chromatic_swirls':
        return f'''<path d="M80 515c130-220 335-220 425-90s-25 215-125 145-25-160 48-98M1520 515c-130-220-335-220-425-90s25 215 125 145 25-160-48-98M80 1285c130 220 335 220 425 90s-25-215-125-145-25 160 48 98M1520 1285c-130 220-335 220-425 90s25-215 125-145 25 160 48 98" fill="none" stroke="{accent}" stroke-width="8"/><path d="M100 520c120-170 285-170 350-70M1500 520c-120-170-285-170-350-70M100 1280c120 170 285 170 350 70M1500 1280c-120 170-285 170-350 70" fill="none" stroke="{secondary}" stroke-width="5"/>'''
    if name == 'chromatic_rosette':
        petals=[]
        for angle in range(0,360,24):
            c=accent if angle%48==0 else secondary
            petals.append(f'<ellipse cx="800" cy="285" rx="22" ry="95" fill="none" stroke="{c}" stroke-width="5" transform="rotate({angle} 800 285)"/>')
        return ''.join(petals)+f'<circle cx="800" cy="285" r="26" fill="{bg}" stroke="{ink}" stroke-width="4"/><path d="M720 440h160M720 1460h160" stroke="{secondary}" stroke-width="5"/>'
    if name == 'chromatic_kufic':
        motifs=[]
        for base_y in (250,1450):
            for i,x in enumerate(range(250,1351,100)):
                c=accent if i%2==0 else secondary
                motifs.append(f'<path d="M{x} {base_y}h55v-36h36v72h-36v-36h-55z" fill="none" stroke="{c}" stroke-width="4"/>')
        return ''.join(motifs)+f'<circle cx="800" cy="250" r="9" fill="{ink}"/><circle cx="800" cy="1450" r="9" fill="{ink}"/>'
    if name == 'chromatic_ribbon':
        return f'''<path d="M95 420c150 150 150 280 0 430s-150 280 0 430M1505 420c-150 150-150 280 0 430s150 280 0 430" fill="none" stroke="{accent}" stroke-width="12"/><path d="M125 420c120 150 120 280 0 430s-120 280 0 430M1475 420c-120 150-120 280 0 430s120 280 0 430" fill="none" stroke="{secondary}" stroke-width="5"/><circle cx="95" cy="420" r="15" fill="{ink}"/><circle cx="1505" cy="420" r="15" fill="{ink}"/>'''
    return ''


def xml_escape(s: str) -> str:
    return s.replace('&','&amp;').replace('<','&lt;').replace('>','&gt;').replace('"','&quot;')


def q(s: str) -> str:
    return '"' + s.replace('\\','\\\\').replace('"','\\"') + '"'

lines=['package com.wallscale.calligraphy','', 'import com.wallscale.calligraphy.model.SampleArtwork','', '/** Contemporary typography-led Arabic compositions built with Reem Kufi. */', 'internal object ModernSampleCatalog {', '    val all: List<SampleArtwork> = listOf(']
for index,item in enumerate(DESIGNS):
    bg,ink,accent=item['palette'][:3]
    colorful=item.get('colorful',False)
    secondary=item['palette'][3] if colorful else accent
    path,tw,th=shape_path(item['arabic'],max_w=1150 if colorful else 1270,max_h=650)
    motif_svg=motif(item['motif'],bg,ink,accent,secondary)
    if colorful:
        background=f'''<defs><linearGradient id="paper" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="{bg}"/><stop offset="1" stop-color="{secondary}" stop-opacity=".18"/></linearGradient></defs><rect width="1600" height="1800" fill="url(#paper)"/>'''
        text_art=f'''<g fill="{secondary}" opacity=".42" transform="translate(13 16)">{path}</g><g fill="{accent}" stroke="{accent}" stroke-width="20" stroke-linejoin="round" stroke-linecap="round">{path}</g><g fill="{ink}" stroke="{ink}" stroke-width="2" stroke-linejoin="round" stroke-linecap="round">{path}</g>'''
        detail_label=f'COLOR STUDY · {index-len(DESIGNS)+len(COLORFUL_PHRASES)+1:02d}'
    else:
        background=f'<rect width="1600" height="1800" fill="{bg}"/>'
        text_art=f'<g fill="{ink}" stroke="{ink}" stroke-linejoin="round" stroke-linecap="round">{path}</g>'
        detail_label=f'MODERN ARABIC · {index+1:02d}'
    # Label and small design index establish a contemporary poster/art-print finish.
    svg=f'''<svg xmlns="http://www.w3.org/2000/svg" width="{W}" height="{H}" viewBox="0 0 {W} {H}">
{background}
{motif_svg}
{text_art}
<path d="M560 1545h480" stroke="{accent}" stroke-width="5" stroke-linecap="round"/><circle cx="800" cy="1545" r="8" fill="{secondary}"/>
<text x="800" y="1620" text-anchor="middle" fill="{ink}" font-family="sans-serif" font-size="36" letter-spacing="5">{xml_escape(item['latin'].upper())}</text>
<text x="800" y="1690" text-anchor="middle" fill="{secondary if colorful else ink}" fill-opacity=".72" font-family="sans-serif" font-size="20" letter-spacing="7">{detail_label}</text>
</svg>'''
    svg_path=OUT/(item['id']+'.svg')
    svg_path.write_text(svg)
    # Keep original masters at 3200 px; vivid gradient designs use 2600 px to keep the app download lean while retaining wall-art detail.
    master_width=2600 if colorful else 3200
    png=subprocess.check_output(['node','-e', '''const fs=require("fs");const {Resvg}=require("@resvg/resvg-js");const src=fs.readFileSync(process.argv[1],"utf8");const out=new Resvg(src,{fitTo:{mode:"width",value:Number(process.argv[2])}}).render().asPng();process.stdout.write(out);''', str(svg_path), str(master_width)], env=NODE_ENV)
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

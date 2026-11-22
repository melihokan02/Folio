"""Lucide SVG ikonlarını Kotlin path listelerine çevirir.
Kullanım: python tools/gen_lucide.py tools/lucide app/src/main/java/com/okanm/folio/ui/icons/Lucide.kt
Yeni ikon: lucide.dev/icons adresindeki SVG dosyasını tools/lucide/ içine koyup betiği çalıştır."""
import sys, os, re
import xml.etree.ElementTree as ET

def f(v): return ('%g' % float(v))

def to_path(el):
    tag = el.tag.split('}')[-1]; a = el.attrib
    if tag == 'path': return a['d']
    if tag == 'circle':
        cx, cy, r = float(a['cx']), float(a['cy']), float(a['r'])
        return f"M{f(cx-r)} {f(cy)}a{f(r)} {f(r)} 0 1 0 {f(2*r)} 0a{f(r)} {f(r)} 0 1 0 {f(-2*r)} 0"
    if tag == 'ellipse':
        cx, cy, rx, ry = (float(a[k]) for k in ('cx', 'cy', 'rx', 'ry'))
        return f"M{f(cx-rx)} {f(cy)}a{f(rx)} {f(ry)} 0 1 0 {f(2*rx)} 0a{f(rx)} {f(ry)} 0 1 0 {f(-2*rx)} 0"
    if tag == 'line':
        return f"M{a['x1']} {a['y1']}L{a['x2']} {a['y2']}"
    if tag in ('polyline', 'polygon'):
        pts = re.split(r'[\s,]+', a['points'].strip())
        pairs = [f"{pts[i]} {pts[i+1]}" for i in range(0, len(pts), 2)]
        return 'M' + 'L'.join(pairs) + ('Z' if tag == 'polygon' else '')
    if tag == 'rect':
        x, y = float(a.get('x', 0)), float(a.get('y', 0)); w, h = float(a['width']), float(a['height'])
        rx = float(a.get('rx', a.get('ry', 0))); ry = float(a.get('ry', rx))
        if rx == 0:
            return f"M{f(x)} {f(y)}h{f(w)}v{f(h)}h{f(-w)}Z"
        return (f"M{f(x+rx)} {f(y)}h{f(w-2*rx)}a{f(rx)} {f(ry)} 0 0 1 {f(rx)} {f(ry)}v{f(h-2*ry)}"
                f"a{f(rx)} {f(ry)} 0 0 1 {f(-rx)} {f(ry)}h{f(-(w-2*rx))}a{f(rx)} {f(ry)} 0 0 1 {f(-rx)} {f(-ry)}"
                f"v{f(-(h-2*ry))}a{f(rx)} {f(ry)} 0 0 1 {f(rx)} {f(-ry)}Z")
    raise ValueError(tag)

def camel(n): return ''.join(p.capitalize() for p in n.split('-'))

src, out = sys.argv[1], sys.argv[2]
lines = ['// Bu dosya tools/gen_lucide.py ile üretildi — elle düzenleme.',
         '// Kaynak: Lucide (ISC lisansı) https://lucide.dev', '',
         'package com.okanm.folio.ui.icons', '',
         '@Suppress("SpellCheckingInspection")', 'object Lucide {']
for fn in sorted(os.listdir(src)):
    if not fn.endswith('.svg'): continue
    root = ET.parse(os.path.join(src, fn)).getroot()
    paths = [to_path(e) for e in root.iter() if e is not root and e.tag.split('}')[-1] != 'title']
    body = ',\n        '.join('"%s"' % p for p in paths)
    lines.append(f'    val {camel(fn[:-4])} = LucideIcon(\n        {body},\n    )')
lines.append('}')
open(out, 'w', encoding='utf-8').write('\n'.join(lines) + '\n')
print('ok', out)

"""Dependency-free build-time guard: native IDs, preview/provider geometry and raster integrity."""
import struct
import zlib
import xml.etree.ElementTree as ET
from pathlib import Path
from widget_layouts import A, SPECS, sample_layout

res=Path("upstream/app/src/main/res")
def signature(e):
    """Exclude only preview text, so picker and installed layouts cannot drift."""
    return (e.tag, tuple(sorted((k,v) for k,v in e.attrib.items() if k!=A+"text")),tuple(signature(c) for c in e))
for key,(layout,make,w,h,mw,mh,rw,rh,mode) in SPECS.items():
    root=ET.parse(res/'layout'/f'{layout}.xml').getroot()
    sample=ET.parse(res/'layout'/f'sample_{key}.xml').getroot()
    assert signature(root)==signature(sample)==signature(make()),key
    assert all(x.tag in ('FrameLayout','LinearLayout','TextView','ImageView','ImageButton','ProgressBar','ViewFlipper') for x in root.iter())
    assert all(x.get(A+'scaleType')=='centerInside' for x in root.iter('ImageButton'))
    for folder in ('xml','xml-v31'):
        e=ET.parse(res/folder/f'{key}_widget_info.xml').getroot()
        assert e.get(A+'targetCellWidth')==str(w)
        assert e.get(A+'targetCellHeight')==str(h)
        assert e.get(A+'minWidth')==f'{mw}dp' and e.get(A+'minHeight')==f'{mh}dp'
        assert e.get(A+'minResizeWidth')==f'{rw}dp' and e.get(A+'minResizeHeight')==f'{rh}dp'
        assert e.get(A+'initialLayout')==f'@layout/{layout}'
        assert e.get(A+'previewLayout')==f'@layout/sample_{key}'
        assert e.get(A+'previewImage')==f'@drawable/witch_preview_{key}'
    raw=(res/'drawable-nodpi'/f'witch_preview_{key}.png').read_bytes()
    assert raw[:8]==b'\x89PNG\r\n\x1a\n'
    width,height,bit,typ=struct.unpack_from('>IIBB',raw,16)
    assert width>=300 and height>=150 and bit==8 and typ==6
    p=8
    while p<len(raw):
        n=struct.unpack_from('>I',raw,p)[0];crc=struct.unpack_from('>I',raw,p+n+8)[0]
        assert zlib.crc32(raw[p+4:p+8+n])==crc
        p+=n+12
    assert p==len(raw)
    print(key,width,height,'PASS: layout, provider, preview')
print('All widget resources checked.')

"""Dependency-free build-time guard: native IDs, preview/provider geometry and raster integrity."""
import struct
import zlib
import xml.etree.ElementTree as ET
from pathlib import Path
from widget_layouts import A, SPECS, VARIANTS, sample_layout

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

# All runtime variants must retain the action IDs; compact progress is the only
# intentional extra subtree. Playback backgrounds have a fixed size, even
# inside weighted groups (the regression seen on an expanded Android widget).
def ids(root):
    return {x.get(A+"id") for x in root.iter() if x.get(A+"id")}
base_bar=ET.parse(res/"layout/widget_np_4x1.xml").getroot()
for n, make in VARIANTS.items():
    root=ET.parse(res/"layout"/f"{n}.xml").getroot()
    assert signature(root)==signature(make()),n
    if n.startswith("widget_np_4x1"):
        assert ids(root)==ids(base_bar),n
    for child in root.iter():
        for sub in child:
            if sub.get(A+"background")=="@drawable/witch_widget_control":
                width=sub.get(A+"layout_width");height=sub.get(A+"layout_height")
                if width=="match_parent" and height=="match_parent":
                    assert child.get(A+"layout_width")==child.get(A+"layout_height") and child.get(A+"layout_width").endswith("dp"),n
                else:
                    assert width==height and width.endswith("dp"),n
compact=ET.parse(res/"layout/widget_compact_wide.xml").getroot()
short=ET.parse(res/"layout/widget_compact_wide_short.xml").getroot()
assert ids(compact)-ids(short)=={"@+id/widget_wide_progress_track","@+id/widget_wide_progress_fill"}
for key, (layout, *_) in SPECS.items():
    root=ET.parse(res/"layout"/f"{layout}.xml").getroot()
    for parent in root.iter():
        for el in parent:
            if el.get(A+"background")=="@drawable/witch_widget_control":
                w,h=el.get(A+"layout_width"),el.get(A+"layout_height")
                assert (w==h and w.endswith("dp")) or (w==h=="match_parent" and parent.get(A+"layout_width")==parent.get(A+"layout_height") and parent.get(A+"layout_width").endswith("dp")),key
manager=(res.parent/"kotlin/com/mochyy/mochymusic/widget/MetrolistWidgetManager.kt").read_text()
receiver=(res.parent/"kotlin/com/mochyy/mochymusic/widget/NowPlayingWidgetReceivers.kt").read_text()
assert "NowPlayingWidgetLayouts.bar(appWidgetManager.getAppWidgetOptions(id))" in manager
assert "NowPlayingWidgetLayouts.classic(options)" in manager
assert "NowPlayingWidgetLayouts.bar(options)" in receiver
assert 'R.id.widget_wide_progress_fill, "setImageLevel"' in manager
print("Runtime variants, click targets, fixed playback geometry and size dispatch: PASS")

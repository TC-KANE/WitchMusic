"""Check that in-app branding is the launcher artwork, minus its background."""
from pathlib import Path
from xml.etree import ElementTree as ET
import re
ns='{http://schemas.android.com/apk/res/android}'
p=Path('android/res/drawable/icon.xml')
source=ET.parse(p).getroot()
expected=[(x.attrib[ns+'fillColor'],x.attrib[ns+'pathData']) for x in source.iter('path')][1:]
dest=Path('upstream/app/src/main/res/drawable')
header=ET.parse(dest/'witchmusic_mark.xml').getroot()
assert [(x.attrib[ns+'fillColor'],x.attrib[ns+'pathData']) for x in header.iter('path')]==expected
assert (dest/'witchwave.xml').read_bytes()==p.read_bytes()
s=Path('index.html').read_text()
svg=ET.fromstring(re.search(r'<header><h1>(<svg.*?</svg>)',s,re.S).group(1))
assert [(x.attrib['fill'],x.attrib['d']) for x in svg if x.tag.endswith('path')]==expected
assert Path('native/WitchWave.kt').read_text().count('painterResource(R.drawable.witchmusic_mark)')==2
print('Header and launcher identity: OK')

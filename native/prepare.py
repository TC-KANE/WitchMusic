"""Apply the WitchWave variant to a clean pinned Mochy Music checkout."""
from pathlib import Path
import re, shutil
root = Path('upstream')
app = root/'app'
src = app/'src'
gradle = app/'build.gradle.kts'
data = gradle.read_text().replace('applicationId = "com.mochyy.mochymusic"', 'applicationId = "com.covenantdevs.witchwave.nativeplayer"')
data = re.sub(r'versionName = "[^"]+"','versionName = "0.6.0"',data)
data = data.replace('isMinifyEnabled = true','isMinifyEnabled = false').replace('isShrinkResources = true','isShrinkResources = false')
gradle.write_text(data)
shutil.copyfile('android/res/drawable/icon.xml',src/'main/res/drawable/witchwave.xml')
for f in src.rglob('*.xml'):
    s = f.read_text()
    t = re.sub(r'(<string\b[^>]*name="app_name"[^>]*>).*?</string>', r'\g<1>WitchWave</string>', s)
    if f.name == 'AndroidManifest.xml':
        t = t.replace('@mipmap/ic_launcher_round','@drawable/witchwave').replace('@mipmap/ic_launcher"','@drawable/witchwave"')
    if s != t:
        print(f)
        f.write_text(t)
for f in src.rglob('*.kt'):
    s = f.read_text()
    t = re.sub(r'(HideUpdateNoticeKey,\s*(?:defaultValue = )?)false',r'\g<1>true',s)
    t = re.sub(r'(DynamicThemeKey,\s*(?:defaultValue = )?)true',r'\g<1>false',t)
    t = re.sub(r'(val DefaultThemeColor = Color\()0x[0-9a-fA-F]+',r'\g<1>0xFFC22B49',t)
    if s != t: 
        print(f)
        f.write_text(t)
shutil.copyfile('native/NOTICE.md',root/'WITCHWAVE.md')

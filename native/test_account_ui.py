"""Static regressions for account screens and their existing preference routes."""
from pathlib import Path
s=Path("upstream/app/src/main/kotlin/com/mochyy/mochymusic/WitchMusic.kt").read_text()
assert 'sheet !in accountPages)ModalBottomSheet' in s
assert 'targetState=sheet.takeIf{it in accountPages}.orEmpty()' in s
assert 'BackHandler(enabled=sheet in accountPages){accountBack()}' in s
assert 'accountTrail.take(previous)' in s and 'accountTrail.dropLast(1)' in s
assert 'ProfileMetric(lists.size' in s and 'ProfileMetric(likes.size' in s and 'ProfileMetric(offline.size' in s
assert '"Mi año"->YearProfile()' in s and 'history.take(5)' in s
assert 'Actividad privada · Solo en este dispositivo' in s and 'PauseListenHistoryKey' in s
assert 'checkedTrackColor=Action4' in s and 'uncheckedTrackColor=Surface4' in s
assert 'accountFocus.clearFocus()' in s and 'fadeOut(tween(130))' in s
for page in ('Cuenta','Fuentes','Audio y reproducción','Letras','Descargas y datos','Biblioteca y copias','Escuchar juntos'):
    assert f'accountForward("{page}")' in s and f'"{page}"->' in s
print("PASS: profile data from actual library, privacy, full-screen settings, route back stack and existing controls")

"""Build-time regression checks against the actual prepared native source."""
from pathlib import Path
root=Path("upstream/app/src/main/kotlin/com/mochyy/mochymusic")
service=(root/"playback/MusicService.kt").read_text()
transport=(root/"playback/TransportTransitions.kt").read_text()
ui=(root/"WitchMusic.kt").read_text()
assert ".setBufferDurationsMs(15_000, 25_000, 750, 2_500)" in service
ready=service.split("private suspend fun readyQueue(queue: Queue): Queue.Status?",1)[1].split("private suspend fun readQueue",1)[0]
assert "warmPick(" not in ready
assert "pendingWitchQueue?.cancel()" in service
assert "private const val SkipOutMaxMs = 280f" in transport
assert "pick(song, ready = {})" in transport
assert "state!=Player.STATE_BUFFERING" in ui
assert "searchCache.size>16" in ui and "ensureActive()" in ui
assert "Powered By The Covenant · WitchUI 4" in ui
assert Path("upstream/app/src/main/res/font/lora400.ttf").read_bytes()[:4] in (b"\x00\x01\x00\x00",b"OTTO")
print("PASS: patched native transport, selection priority, bounded search cache and WitchUI 4 font")

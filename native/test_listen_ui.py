from pathlib import Path
base=Path('upstream/app/src/main/kotlin/com/mochyy/mochymusic')
service=(base/'playback/MusicService.kt').read_text()
dao=(base/'db/DatabaseDao.kt').read_text()
ui=(base/'WitchMusic.kt').read_text()
assert 'addAnalyticsListener(PlaybackStatsListener' not in service
assert 'sampleWitchListening(discontinuity = true)' in service
assert 'sampleWitchListening(finish = true)' in service
assert 'insertWitchEvent(Event(' in service
assert 'UPDATE event SET playTime = playTime + :delta WHERE id = :eventId' in dao
assert 'witchListeningVersion(): Flow<Long>' in dao
assert 'db.witchListeningVersion()' in ui
assert 'DownloadService.sendSetStopReason' in ui
assert "fun CompactHeaderKey" in ui and "Glyph(icon,label,Ink,21)" in ui
assert 'override fun onDownloadRemoved' in (base/'playback/DownloadUtil.kt').read_text()
print('Live annual recap, compact headers and download manager wired')

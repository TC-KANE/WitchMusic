"""Regression checks for the prepared source without requesting any remote media."""
from pathlib import Path
r=Path("upstream/app/src/main/kotlin/com/mochyy/mochymusic")
s=(r/"playback/MusicService.kt").read_text()
u=(r/"WitchMusic.kt").read_text()
p=(r/"WitchRecents.kt").read_text()
recent=s.split("private fun updateWitchRecents()",1)[1].split("private var previousMediaItemIndex",1)[0]
assert "player.isPlaying" in recent and "delay(com.mochyy.mochymusic.WitchRecents.LISTEN_MS)" in recent
assert "witchRecentJob?.cancel()" in recent and "prefs[PauseListenHistoryKey] != true" in recent
assert recent.index("database.withTransaction { insert(metadata) }") < recent.index("dataStore.edit")
assert "Event(" not in recent and "incrementTotalPlayTime" not in recent
assert "LISTEN_MS = 3000L" in p and "LIMIT = 48" in p and ".distinct().take(LIMIT)" in p
assert "TvProfiles.databaseName(context)" in p
assert "db.songsByIds(recentIds)" in u and "(recentIds.mapNotNull{byId[it]}+recent).distinctBy{it.id}" in u
assert "val roomy=maxWidth>=390.dp" in u
assert "DownloadKey(downloads[t.id]" in u and "Arrangement.spacedBy(7.dp)" in u
assert "FlowRow" in u and "maxItemsInEachRow=columns" in u
db=(r/"db/MusicDatabase.kt").read_text()
assert "MusicDatabaseVersion = 47" in db
print("PASS: real playback guard, privacy, stable recent order, no schema migration, fixed download touch targets and responsive player layout")

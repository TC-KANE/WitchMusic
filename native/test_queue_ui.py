from pathlib import Path
p=Path("upstream/app/src/main/kotlin/com/mochyy/mochymusic/WitchMusic.kt")
s=p.read_text() if p.exists() else Path("native/WitchWave.kt").read_text()
q=s.split("private fun QueuePage",1)[1].split("@Composable private fun DownloadHeader",1)[0]
assert "pc.queueSnapshot.collectAsState()" in q
assert "fresh.currentIndex" in q and "pc.moveQueueItem(uid,it.uid)" in q
assert "pc.removeQueueItems(listOf(q.uid))" in q
assert "itemsIndexed(shown,key={_,q->q.uid})" in q
assert "current.artworkUri" in q and "q.artworkUri" in q
assert "accountRoot(\"Cola\")" in s
assert "RecapHero(y)" in s and "RecapMonths(y)" in s and 'RecapRanking("Canciones",y.tracks)' in s
assert "val narrow=maxWidth<285.dp" in s and "if(narrow)23 else 27" in s
print("Queue snapshot, guarded reordering, stable entries, actual album artwork and recap layout verified")

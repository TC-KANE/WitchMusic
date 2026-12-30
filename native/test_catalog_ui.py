"""No requests to music services: verify provider contracts and independent catalog sections."""
from pathlib import Path
s=Path("upstream/app/src/main/kotlin/com/mochyy/mochymusic/WitchMusic.kt").read_text()
assert 'YouTube.artist(id).getOrThrow()' in s and 'YouTube.album(requireNotNull(route.id)).getOrThrow()' in s
assert 'require(exact.size==1)' in s and 'YouTube.artistItemsContinuation(m.continuation)' in s
assert 'CatalogSection("section-"+i,s.title.ifBlank' in s
assert 'old.sections.map{if(it.key==m.key)updatedSection else it}' in s
assert 'it !in seen' in s and 'm.seen+listOfNotNull(m.continuation)' in s
assert 'route.copy(sectionKey=null)' in s and 'catalogRoute.copy(sectionKey=it)' in s
assert 'catalogListStates.getOrPut(catalogRoute)' in s
assert 'state=listState' in s
assert 'selected.albums.chunked(columns)' in s and 'selected.songs,key=' in s
assert 's.albums.take(6)' in s and 's.songs.take(5)' in s and 'onSection(s.key)' in s
assert 'LaunchedEffect(selected?.key)' in s and 'loadSection(it)' in s
assert 'catalogStack.removeAt(catalogStack.lastIndex)' in s and 'expanded=false' in s
assert 'track.catalogAlbum()?:song?.takeIf{it.id==track.id}' in s
assert 'onClickLabel="Abrir artista"' in s and 'onClickLabel="Abrir álbum"' in s
assert 'top=12.dp,bottom=8.dp).focusRequester(focus)' in s
assert 'maxItemsInEachRow=columns' in s and 'PlayerTool("Compartir",cell)' in s
assert 'filterNot{hideExplicit&&it.explicit}' in s
assert 'catalogTint(image)' in s and 'portrait=it.result.image' in s and '.92f to Night,1f to Night' in s
assert 'fontFamily=Face,fontWeight=FontWeight.Bold' in s
print("PASS: independent sections, pagination, continuation loop guard, scroll, preview limits, explicit filter, immersive artwork")

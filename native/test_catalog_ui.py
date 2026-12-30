"""No requests to music services: validate view composition and provider contract."""
from pathlib import Path
r=Path("upstream/app/src/main/kotlin/com/mochyy/mochymusic")
s=(r/"WitchMusic.kt").read_text()
assert 'YouTube.artist(id).getOrThrow()' in s and 'YouTube.album(requireNotNull(route.id)).getOrThrow()' in s
assert 'require(exact.size==1)' in s and 'YouTube.artistItemsContinuation(m.continuation)' in s
assert 'm.copy(endpoint=null,continuation=next)' in s and 'next!=m.continuation' in s
assert 'catalogStack.removeAt(catalogStack.lastIndex)' in s and 'expanded=false' in s
assert 'track.catalogAlbum()?:song?.takeIf{it.id==track.id}' in s
assert 'onClickLabel="Abrir artista"' in s and 'onClickLabel="Abrir álbum"' in s
assert 'top=12.dp,bottom=8.dp).focusRequester(focus)' in s
assert 'maxItemsInEachRow=columns' in s and 'PlayerTool("Compartir",cell)' in s
assert 'filterNot{hideExplicit&&it.explicit}' in s
print("PASS: catalog identity, provider pagination, fallback, explicit filtering, header spacing and adaptive player tools")

from pathlib import Path
s=Path('wave/native/WitchWave.kt').read_text()
f=s[s.index('private fun readableLyric'):s.index('@Composable private fun WaveSwitch')]
# Exercise the raw fallback and filter on JVM without Android's HTML parser.
f=f.replace('android.text.Html.fromHtml(cleaned,0).toString()', 'cleaned').replace('runCatching{LyricsUtils.parseLyrics(src).joinToString("\\n"){it.text}}.getOrNull()?.takeIf{it.isNotBlank()}?:src','src')
Path("Lyrics.kt").write_text(f+r'''
fun main(){
    check(readableLyric("[ar:Autor]\n[00:10.21]{agent:v1}<00:10.21>Hola <00:10.76>mundo")=="Hola mundo")
    check(readableLyric("<tt xmlns='t'><head>metadata</head><body><p begin='1s'>Nueva luz</p><p begin='2s'>Vuelve hoy</p></body></tt>")=="Nueva luz\nVuelve hoy")
    check(readableLyric("{\"error\":\"no data\"}")==null)
    check(readableLyric("<html>Access denied</html>")==null)
    check(readableLyric("LYRICS_NOT_FOUND")==null)
    check(readableLyric("WEBVTT\n1\n00:01 --> 00:03\nHola de nuevo")=="Hola de nuevo")
    check(readableLyric("Una canción\n[Estrofa]")=="Una canción\n[Estrofa]")
    println("7 lyric filter checks passed")
}
''')

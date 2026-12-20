from pathlib import Path
# Keep the network protocol and timing calculations, replace Android audio and Compose state in this JVM test.
source=Path('native/WaveRoom.kt').read_text()
source=source[source.index('internal class WaveRoom'):source.index('@Composable internal fun RoomPanel')]
source=source.replace('it.name.startsWith("wlan")','true').replace('Dispatchers.Main','mainThread')
source=source.replace(' by mutableStateOf("")',' = ""')
Path("Session.kt").write_text("""
import java.net.*
import java.io.*
import kotlinx.coroutines.*
import kotlin.math.abs

val mainThread=newSingleThreadContext("player")
object SystemClock {fun elapsedRealtime()=System.nanoTime()/1000000L}
data class MediaMetadata(val id:String,val title:String,val artists:List<Artist>,val duration:Int,val thumbnailUrl:String?=null,val explicit:Boolean=false,val localUri:String?=null){
    data class Artist(val id:String?,val name:String)
}
class PlayerConnection{
    val mediaMetadata=this
    var value:MediaMetadata?=null
    val player=this
    var currentPosition=0L
    var isPlaying=false
    val playWhenReady get()=isPlaying
    fun pause(){isPlaying=false}
    fun play(){isPlaying=true}
    fun seekTo(ms:Long){currentPosition=ms}
}
"""+source+"""
fun main()=runBlocking(mainThread){
    val host=PlayerConnection()
    val server=WaveRoom(host,this)
    val clients=List(2){PlayerConnection()}
    val rooms=clients.map{WaveRoom(it,this)}
    try{
        host.value=MediaMetadata("123456789ab","Tema 1", emptyList(),200)
        host.play();host.seekTo(11100)
        server.start("",false){}
        withTimeout(5000){while(server.code.isBlank())delay(100)}
        rooms.forEachIndexed{i,r->r.start(server.code,false){clients[i].value=it}}
        delay(2900)
        check(clients.all{it.value?.title=="Tema 1"&&it.isPlaying&&abs(it.currentPosition-11100L)<350})
        host.pause();host.seekTo(32000);delay(1700)
        check(clients.all{!it.isPlaying&&it.currentPosition==32000L})
        host.value=MediaMetadata("123456789ac","Tema 2", emptyList(),120)
        host.play();host.seekTo(600);delay(2800)
        check(clients.all{it.value?.title=="Tema 2"&&it.isPlaying&&abs(it.currentPosition-600L)<350})
        host.value=null;delay(1600);check(clients.none{it.isPlaying})
        val wrong=WaveRoom(PlayerConnection(),this)
        try{
            wrong.start(server.code.substringBefore('-')+"-00000000",false){error("wrong PIN accepted")}
            delay(4900)
            check(wrong.status.startsWith("Sin conexión"))
            println("OK bad PIN denied")
        }finally{wrong.close()}
        println("OK host + 2 listeners: start, seek, pause, next and local-only")
    }finally{rooms.forEach{it.close()};server.close()}
}
""")

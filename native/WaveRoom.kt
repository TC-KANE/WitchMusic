package com.mochyy.mochymusic

import android.os.SystemClock
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.mochyy.mochymusic.models.MediaMetadata
import com.mochyy.mochymusic.playback.PlayerConnection
import kotlinx.coroutines.*
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.*
import kotlin.math.abs

internal val roomInvite=mutableStateOf("")
private fun shortCode(ip:Inet4Address,pin:Int):String{
    val n=ip.address.fold(0L){v,b->v*256+(b.toInt() and 255)}
    return (n*100000000L+pin).toString(32).uppercase().padStart(12,'0').chunked(4).joinToString("-")
}
private fun decodeRoom(input:String):String?=runCatching{
    val text=input.substringAfterLast("witchmusic://join/").trim()
    if(text.matches(Regex("[0-9.]+-[0-9]{8}"))&&text.contains('.'))return@runCatching text
    val raw=text.replace("-","").replace(" ","")
    require(raw.length==12)
    val n=raw.toLong(32)
    val ip=n/100000000L
    require(ip in 1..4294967295L&&n%100000000L>=10000000)
    val addr=InetAddress.getByAddress(ByteArray(4){(ip shr (24-8*it)).toByte()})
    require(addr.isSiteLocalAddress)
    addr.hostAddress+"-"+(n%100000000L)
}.getOrNull()

// Only the host publishes state. Guests play the same ID independently.
internal class WaveRoom(private val pc:PlayerConnection,private val scope:CoroutineScope){
    var status by mutableStateOf("")
    var code by mutableStateOf("")
    private var session:Job?=null
    private val port=43862
    private val video=Regex("[A-Za-z0-9_-]{11}")
    fun close(){session?.cancel();session=null;status="";code=""}
    fun start(address:String,hide:Boolean,play:(MediaMetadata)->Unit){
        close()
        status="Conectando…"
        session=scope.launch {
            try {
                withContext(Dispatchers.IO){
                    if(address.isEmpty())host() else follow(address,hide,play)
                }
            } catch(e:CancellationException){throw e}
              catch(e:Exception){code="";status="Sin conexión. Revisá la red local y el código de la sala."}
        }
    }
    private suspend fun host(){
        val ip=NetworkInterface.getNetworkInterfaces().toList().filter{it.isUp&&!it.isLoopback&&it.name.startsWith("wlan")}
            .flatMap{it.inetAddresses.toList()}.filterIsInstance<Inet4Address>().first{it.isSiteLocalAddress}
        val pin=java.security.SecureRandom().nextInt(90000000)+10000000
        val seen=mutableMapOf<String,Long>()
        ServerSocket().use{server->
            server.reuseAddress=true;server.bind(InetSocketAddress(ip,port),16);server.soTimeout=700
            withContext(Dispatchers.Main){code=shortCode(ip,pin);status="Esperando participantes"}
            while(currentCoroutineContext().isActive){
                val client=try{server.accept()}catch(e:SocketTimeoutException){null}
                client?.use poll@{s->
                    try{
                        s.soTimeout=900
                        if(!s.inetAddress.isSiteLocalAddress||DataInputStream(s.getInputStream()).readInt()!=pin)return@poll
                        val out=DataOutputStream(s.getOutputStream())
                        withContext(Dispatchers.Main){
                            seen[s.inetAddress.hostAddress.orEmpty()]=SystemClock.elapsedRealtime()
                        }
                        val state=withContext(Dispatchers.Main){
                            val t=pc.mediaMetadata.value
                            if(t==null||t.localUri!=null||!video.matches(t.id))null
                            else Triple(t,pc.player.currentPosition,pc.player.isPlaying)
                        }
                        out.writeBoolean(state!=null)
                        if(state!=null){
                            val t=state.first
                            out.writeUTF(t.id);out.writeUTF(t.title.take(180));out.writeUTF(t.artists.firstOrNull()?.name.orEmpty().take(100))
                            out.writeInt(t.duration);out.writeBoolean(t.explicit);out.writeLong(state.second);out.writeBoolean(state.third)
                        }
                        out.flush()
                    }catch(e:java.io.IOException){ /* the next poll reconnects */ }
                }
                seen.entries.removeAll{SystemClock.elapsedRealtime()-it.value>5000}
                withContext(Dispatchers.Main){status="Sala activa · "+(seen.size+1)+" participantes"}
            }
        }
    }
    private suspend fun follow(address:String,hide:Boolean,play:(MediaMetadata)->Unit){
        val host=address.substringBefore('-')
        require(host.matches(Regex("""\d{1,3}(\.\d{1,3}){3}""")))
        val ip=InetAddress.getByName(host)
        require(ip is Inet4Address&&ip.isSiteLocalAddress)
        val pin=address.substringAfter('-').toInt()
        var requested="";var failures=0;var retryAt=0L
        while(currentCoroutineContext().isActive){
            try{
                Socket().use{s->
                    s.connect(InetSocketAddress(ip,port),1800);s.soTimeout=2200
                    val time=SystemClock.elapsedRealtime()
                    DataOutputStream(s.getOutputStream()).apply{writeInt(pin);flush()}
                    val input=DataInputStream(s.getInputStream())
                    if(!input.readBoolean()){
                        withContext(Dispatchers.Main){if(requested.isNotEmpty())pc.pause();status="Esperando una canción de YouTube Music"}
                    }else{
                        val id=input.readUTF();require(video.matches(id))
                        val t=MediaMetadata(id,input.readUTF().take(180),listOf(MediaMetadata.Artist(null,input.readUTF().take(100))),input.readInt().coerceIn(-1,86400),"https://i.ytimg.com/vi/"+id+"/hqdefault.jpg",explicit=input.readBoolean())
                        val pos=input.readLong().coerceIn(0L,86400000L);val playing=input.readBoolean()
                        withContext(Dispatchers.Main){
                            if(hide&&t.explicit){pc.pause();status="Tema explícito oculto"}
                            else if(pc.mediaMetadata.value?.id!=id){
                                if(requested!=id||SystemClock.elapsedRealtime()>retryAt){requested=id;retryAt=SystemClock.elapsedRealtime()+12000;play(t)}
                                status="Cargando "+t.title
                            }else{
                                requested=id
                                val target=pos+if(playing)(SystemClock.elapsedRealtime()-time)/2 else 0L
                                if(pc.player.playbackState==androidx.media3.common.Player.STATE_READY &&
                                    abs(pc.player.currentPosition-target)>(if(playing)250L else 90L))pc.seekTo(target)
                                if(pc.player.playWhenReady!=playing){if(playing)pc.play() else pc.pause()}
                                status="Siguiendo al anfitrión · "+t.title
                            }
                        }
                    }
                    failures=0
                }
            }catch(e:java.io.IOException){if(++failures>=7)throw e
                withContext(Dispatchers.Main){status="Reconectando · intento $failures de 7"}
                delay(250L*failures)}
            delay(650)
        }
    }
}

@Composable internal fun RoomPanel(room:WaveRoom,hide:Boolean,play:(MediaMetadata)->Unit){
    var input by remember{mutableStateOf(roomInvite.value)}
    LaunchedEffect(roomInvite.value){if(roomInvite.value.isNotBlank()){input=roomInvite.value;roomInvite.value=""}}
    var pending by remember{mutableStateOf("")}
    var denied by remember{mutableStateOf(false)}
    val context=LocalContext.current
    val permission="android.permission.ACCESS_LOCAL_NETWORK"
    val ask=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){ok->
        denied=!ok
        if(ok)room.start(pending,hide,play)
    }
    fun begin(code:String){
        pending=code
        if(android.os.Build.VERSION.SDK_INT>=37&&context.checkSelfPermission(permission)!=0)ask.launch(permission)
        else room.start(code,hide,play)
    }
    val colors=ButtonDefaults.buttonColors(containerColor=Color(0xffc22b49),contentColor=Color.White)
    Column(verticalArrangement=Arrangement.spacedBy(12.dp)){
        Text("Usen la misma red Wi-Fi de confianza. Cada teléfono reproduce desde YouTube Music. Se comparte la canción y su posición por la red local sin cifrar. Mantené WitchMusic abierta.")
        if(denied)Text("Habilitá la red local en los permisos de Android.")
        if(room.status.isEmpty()){
            Button(colors=colors,onClick={begin("")}){Text("Crear sala")}
            OutlinedTextField(value=input,onValueChange={input=it.trim().take(200)},label={Text("Código o enlace")},singleLine=true)
            Button(colors=colors,enabled=decodeRoom(input)!=null,onClick={decodeRoom(input)?.let{begin(it)}}){Text("Unirme")}
        }else{
            if(room.code.isNotEmpty()){
                androidx.compose.foundation.text.selection.SelectionContainer{Text(room.code,style=MaterialTheme.typography.titleLarge)}
                TextButton(onClick={
                    context.getSystemService(android.content.ClipboardManager::class.java)?.setPrimaryClip(android.content.ClipData.newPlainText("WitchMusic",room.code))
                }){Text("Copiar código")}
                Button(colors=colors,onClick={
                    val intent=android.content.Intent(android.content.Intent.ACTION_SEND).apply{
                        type="text/plain"
                        putExtra(android.content.Intent.EXTRA_TEXT,"WitchMusic · Escuchar juntos en la misma Wi-Fi\nwitchmusic://join/"+room.code)
                    }
                    context.startActivity(android.content.Intent.createChooser(intent,"Invitar a la sala"))
                }){Text("Compartir invitación")}
            }
            Text(room.status)
            Button(colors=colors,onClick={room.close()}){Text("Salir de la sala")}
        }
        Spacer(Modifier.height(18.dp))
    }
}

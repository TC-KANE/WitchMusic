// WitchMusic 1.1.6 · WitchUI 4 · Powered By The Covenant · GPL-3.0
package com.mochyy.mochymusic

import androidx.compose.foundation.interaction.collectIsDraggedAsState
import com.mochyy.mochymusic.ui.player.CanvasArtworkPlayer
import com.mochyy.mochymusic.ui.player.findCanvasCached
import com.music.innertube.models.PlaylistItem
import android.content.Intent
import com.mochyy.mochymusic.db.entities.Playlist as WPlaylist
import com.mochyy.mochymusic.lyrics.YouTubeCaptionTranslation
import com.mochyy.mochymusic.lyrics.LyricsEntry
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures

import coil3.toBitmap
import coil3.imageLoader
import coil3.request.allowHardware
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.SpanStyle
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import androidx.navigation.NavHostController
import coil3.compose.AsyncImage
import com.mochyy.mochymusic.constants.*
import com.mochyy.mochymusic.extensions.toMediaItem
import com.mochyy.mochymusic.importer.importLocalAudio
import com.mochyy.mochymusic.models.MediaMetadata
import com.mochyy.mochymusic.models.toMediaMetadata
import com.mochyy.mochymusic.playback.PlayerConnection
import com.mochyy.mochymusic.playback.queues.ListQueue
import com.mochyy.mochymusic.playback.queues.YouTubeQueue
import com.mochyy.mochymusic.ui.component.LocalZoomOutOverlayState

import com.mochyy.mochymusic.ui.screens.settings.importsync.rememberYouTubeSignedIn
import com.mochyy.mochymusic.ui.screens.settings.importsync.showYouTubeSignInSheet
import com.mochyy.mochymusic.utils.rememberPreference
import com.music.innertube.YouTube
import com.music.innertube.models.SongItem
import kotlinx.coroutines.*
import kotlin.math.sin
import com.mochyy.mochymusic.db.entities.PlaylistEntity
import com.mochyy.mochymusic.db.entities.PlaylistSongMap
import com.mochyy.mochymusic.lyrics.LyricsUtils
import com.mochyy.mochymusic.utils.rememberEnumPreference
import kotlinx.coroutines.flow.first
import java.time.LocalDateTime
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.DownloadService
import com.mochyy.mochymusic.playback.ExoDownloadService
import com.mochyy.mochymusic.utils.SyncStatus

internal val openWavePlayer=mutableStateOf(false)

// WitchUI 4 — neutral surfaces; pink for information, burgundy for actions.
private val Ink=Color(0xfff5f6fa)
private val Dim=Color(0xffb7bfce)
private val Red=Color(0xffffa6ba)
private val Night=Color(0xff101217)
private val Panel=Color(0xff191c24)
private val Surface4=Color(0xff242934)
private val Border4=Color(0xff353b49)
private val Action4=Color(0xffac2346)
private val Wine=Color(0xff392330)
private val Heading=FontFamily(Font(R.font.lora400,FontWeight.Normal))
private val Face=FontFamily(Font(R.font.wave500,FontWeight.Normal),Font(R.font.wave700,FontWeight.Bold))
private val MediaMetadata.byline get()=artists.joinToString(", "){it.name}.ifBlank { if(localUri!=null)"Archivo local" else "YouTube Music" }
private val sections=listOf("Inicio","Explorar","Radio","Biblioteca","Buscar")
private val symbols=listOf(R.drawable.home_outlined,R.drawable.explore_outlined,R.drawable.radio,R.drawable.library_music_outlined,R.drawable.search_outline)
private fun clock(ms:Long):String {
    val seconds=ms.coerceAtLeast(0)/1000
    return "${seconds/60}:"+ (seconds%60).toString().padStart(2,'0')
}
@Composable private fun Label(s:String,size:Int=14,color:Color=Ink,bold:Boolean=false,lines:Int=1,mod:Modifier=Modifier){
    val editorial=bold&&size>=23
    Text(s,modifier=mod,fontSize=size.sp,lineHeight=(size*1.25).sp,color=color,fontFamily=if(editorial)Heading else Face,
        fontWeight=if(bold&&!editorial)FontWeight.Bold else FontWeight.Normal,maxLines=lines,overflow=TextOverflow.Ellipsis)
}
@Composable private fun Glyph(id:Int,name:String,tint:Color=Ink,side:Int=24){
    if(id==R.drawable.play||id==R.drawable.pause){
        Canvas(Modifier.size(side.dp).semantics { contentDescription=name }){
            val w=size.width
            if(id==R.drawable.play){
                drawPath(Path().apply{moveTo(w*.24f,w*.09f);lineTo(w*.90f,w*.5f);lineTo(w*.24f,w*.91f);close()},tint)
            }else for(x in listOf(.19f,.59f))drawRoundRect(tint,Offset(w*x,w*.12f),androidx.compose.ui.geometry.Size(w*.22f,w*.76f),androidx.compose.ui.geometry.CornerRadius(w*.045f))
        }
        return
    }
    Icon(painterResource(id),name,tint=tint,modifier=Modifier.size(side.dp))
}
@Composable private fun Key(id:Int,name:String,tint:Color=Ink,action:()->Unit){
    IconButton(onClick=action){Glyph(id,name,tint)}
}
// Each action keeps its own 48 dp touch target, even when an icon becomes a spinner.
private fun Download.isPending()=state in listOf(Download.STATE_QUEUED,Download.STATE_DOWNLOADING,Download.STATE_RESTARTING,Download.STATE_STOPPED)
@Composable private fun WaveActionKey(id:Int,name:String,tint:Color=Ink,mod:Modifier=Modifier.size(48.dp),action:()->Unit){
    IconButton(onClick=action,modifier=mod.clip(RoundedCornerShape(12.dp)).background(Surface4).border(1.dp,Border4,RoundedCornerShape(12.dp))){
        Glyph(id,name,tint,21)
    }
}
@Composable private fun DownloadKey(task:Download?,onDownload:()->Unit,onProgress:()->Unit,mod:Modifier=Modifier.size(48.dp)){
    val pending=task?.isPending()==true
    val completed=task?.state==Download.STATE_COMPLETED
    val name=when{
        completed->"Descargada"
        task?.state==Download.STATE_FAILED->"Reintentar descarga"
        task?.state==Download.STATE_STOPPED->"Descarga pausada"
        task?.state==Download.STATE_DOWNLOADING->"Descargando"
        pending->"Descarga en espera"
        else->"Descargar"
    }
    IconButton(onClick=if(pending)onProgress else onDownload,modifier=mod.clip(RoundedCornerShape(12.dp)).background(Surface4).border(1.dp,Border4,RoundedCornerShape(12.dp)).semantics{contentDescription=name}){
        if(task?.state==Download.STATE_DOWNLOADING){
            CircularProgressIndicator(Modifier.size(20.dp),color=Red,strokeWidth=2.dp)
        }else Glyph(if(completed)R.drawable.check else R.drawable.download,name,if(completed||pending)Red else Dim,21)
    }
}
@Composable private fun PlayerTool(name:String,width:androidx.compose.ui.unit.Dp,content:@Composable ()->Unit){
    Column(Modifier.width(width),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(5.dp)){
        content();Label(name,10,Dim,lines=1)
    }
}
@Composable private fun Pill(name:String,id:Int,action:()->Unit){
    Row(Modifier.clip(RoundedCornerShape(12.dp)).background(Action4).clickable(onClick=action).padding(horizontal=16.dp,vertical=12.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)){
        Glyph(id,name,Ink,18);Label(name,13,Ink,true)
    }
}
@Composable private fun Art(url:String?,mod:Modifier,seed:Int=0){
    var loaded by remember(url){mutableStateOf(false)}
    Box(mod.clip(RoundedCornerShape(12.dp)).background(Surface4)){
        if(!loaded)Canvas(Modifier.matchParentSize()){
            val w=size.width;val h=size.height
            val sun=Offset(w*if(w>h*1.2f) .73f else .53f,h*.39f)
            val colors=when(seed % 3){
                1->listOf(Color(0xffffd8f3),Color(0xff7967ca),Color(0xff111237))
                2->listOf(Color(0xffffdf96),Color(0xff00888f),Color(0xff0d232b))
                else->listOf(Color(0xffffbe8b),Red,Color(0xff2b0929))
            }
            drawRect(Brush.radialGradient(colors,sun,w*.76f))
            drawCircle(colors.first(),h*.22f,sun)
            repeat(6){k->
                val p=Path().apply{
                    moveTo(0f,h)
                    for(j in 0..100)lineTo(j*w/100,h*(.48f+k*.085f+.08f*sin(j*.082f+k)+.032f*sin(j*.23f+k)+.009f*sin(j*.85f)))
                    lineTo(w,h);close()
                }
                drawPath(p,Color(0xff100b20).copy(alpha=.3f+k*.11f))
            }
        }
        if(!url.isNullOrBlank()) AsyncImage(model=url,contentDescription=null,contentScale=ContentScale.Crop,modifier=Modifier.matchParentSize(),onSuccess={loaded=true},onError={loaded=false})
    }
}
@Composable private fun Caption(track:MediaMetadata,mod:Modifier=Modifier,large:Boolean=false){
    Column(mod){Label(track.title,if(large)24 else 13,Ink,true,if(large)3 else 1);Label(track.byline,if(large)15 else 11,Dim)}
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun WaveProgress(pc:PlayerConnection,accent:Color=Red){
    val progress by pc.progressState.collectAsState()
    var drag by remember {mutableStateOf<Float?>(null)}
    val duration=progress.duration.coerceAtLeast(0)
    val fraction=drag?:if(duration>0)(progress.position.toFloat()/duration).coerceIn(0f,1f) else 0f
    Slider(value=fraction,onValueChange={drag=it},enabled=duration>0,
        onValueChangeFinished={drag?.let{pc.seekTo((duration*it).toLong())};drag=null},
        thumb={Box(Modifier.size(1.dp))},track={
            Box(Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(Ink.copy(alpha=.21f))){
                Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(accent,CircleShape))
            }
        })
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
        Label(clock((fraction*duration).toLong()),12,Dim);Label(clock(duration),12,Dim)
    }
}
@Composable private fun MenuLine(name:String,id:Int,click:()->Unit){
    Row(Modifier.fillMaxWidth().clickable(onClick=click).padding(vertical=14.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(15.dp)){
        Glyph(id,name,Red,22);Label(name,15,lines=2)
    }
}
private fun readableLyric(raw:String?):String? {
    val src=raw?.trim()?.takeIf{it.length in 2..500000}?:return null
    if(src.startsWith("{\"")||src.startsWith("[{")||src.contains("<html",true)||src.contains("<script",true)||src.contains("LYRICS_NOT_FOUND"))return null
    val text=if(src.contains("<tt ")||src.contains("<p ")){
        src.replace(Regex("(?is)<head.*?</head>"),"").replace(Regex("(?i)</p>|<br\\s*/?>"),"\n")
    }else runCatching{LyricsUtils.parseLyrics(src).joinToString("\n"){it.text}}.getOrNull()?.takeIf{it.isNotBlank()}?:src
    val tags=Regex("""(?i)<[^>\n]+>|\[(?:\d+[:.,][\d:.]+|(?:ar|al|ti|by|offset|length|re|ve|au):[^\]]*)\]|\{(?:agent:|bg|end:|start:|\\)[^}]*\}|\(\d+,\d+,\d+\)""")
    return text.replace("\\n","\n").lineSequence().map{line->
        val cleaned=line.replace(tags,"").trim()
        if('&' in cleaned)android.text.Html.fromHtml(cleaned,0).toString().replace(tags,"").trim() else cleaned
    }.filter{it.isNotBlank()&&!it.contains("-->")&&!it.startsWith("WEBVTT")&&!it.contains("{\"")&&!it.contains("https://")&&!it.matches(Regex("\\d+"))}
        .joinToString("\n").takeIf{it.count(Char::isLetter)>4 && !it.contains(Regex("""[<>]\d+[:.,]|"\w+"\s*:|\{agent|\[\d+:\d+"""))}
}


private val accountPages=setOf("Cola","En progreso","Menú","Mi perfil","Mi año","Cuenta","Cerrar sesión","Fuentes","Audio y reproducción","Ecualizador y efectos","Letras","Descargas y datos","Biblioteca y copias","Tu actividad","Historial","Escuchar juntos")
private fun accountTitle(page:String)=when(page){"Menú"->"Configuración";"Cuenta"->"Cuenta y privacidad";"En progreso"->"Descargas";"Cola"->"Cola de reproducción";else->page}
@Composable private fun witchSwitchColors()=SwitchDefaults.colors(
    checkedThumbColor=Ink,checkedTrackColor=Action4,checkedBorderColor=Action4,
    uncheckedThumbColor=Dim,uncheckedTrackColor=Surface4,uncheckedBorderColor=Border4
)
@Composable private fun ProfileAvatar(name:String,url:String?,side:Int){
    Box(Modifier.size(side.dp).clip(CircleShape).background(Wine).border(2.dp,Red.copy(alpha=.6f),CircleShape),contentAlignment=Alignment.Center){
        if(name.isNotBlank())Label(name.take(1).uppercase(),(side/3).coerceAtLeast(17),Ink,true)
        else Glyph(R.drawable.person,"Perfil local",Red,side/2)
        if(!url.isNullOrBlank())AsyncImage(url,"Foto de perfil",Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
    }
}
@Composable private fun ProfileIdentity(name:String,url:String?,signed:Boolean,privateMode:Boolean){
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Brush.linearGradient(listOf(Wine,Color(0xff252535),Panel)))){
        Canvas(Modifier.matchParentSize()){
            val r=size.width*.55f
            repeat(5){i->drawCircle(Red.copy(alpha=.05f),r+i*size.width*.09f,Offset(size.width*.96f,size.height*.03f),style=androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))}
        }
        BoxWithConstraints(Modifier.fillMaxWidth().padding(16.dp)){
            val narrow=maxWidth<285.dp
            val avatarSize=if(narrow)64 else 84
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)){
                ProfileAvatar(name,url,avatarSize)
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp)){
                    Label(name.ifBlank{"Mi perfil"},if(narrow)23 else 27,Ink,true,2)
                    Label(if(signed)"YouTube Music conectado" else "Perfil local · Sin conexión de cuenta",12,Dim,lines=2)
                    Label(if(privateMode)"Historial pausado · Solo en este dispositivo" else "Actividad privada · Solo en este dispositivo",11,Red,true,3)
                }
            }
        }
    }
}
@Composable private fun CompactHeaderKey(icon:Int,label:String,onClick:()->Unit){
    IconButton(onClick=onClick,modifier=Modifier.size(48.dp)){
        Glyph(icon,label,Ink,21)
    }
}
@Composable private fun QueueMore(label:String,content:@Composable ColumnScope.()->Unit){
    var open by remember{mutableStateOf(false)}
    Box{
        IconButton(onClick={open=true},modifier=Modifier.size(48.dp).semantics{contentDescription=label}){
            Canvas(Modifier.size(20.dp)){for(i in 0..2)drawCircle(Ink,2.dp.toPx(),Offset(size.width/2,size.height*(.22f+i*.28f)))}
        }
        DropdownMenu(expanded=open,onDismissRequest={open=false}){
            Column(Modifier.widthIn(min=180.dp)){
                // Closing on any menu action keeps a single menu open.
                CompositionLocalProvider(LocalQueueMenuClose provides {open=false}){content()}
            }
        }
    }
}
private val LocalQueueMenuClose=compositionLocalOf<()->Unit>{{}}
@Composable private fun QueueMenuItem(title:String,enabled:Boolean=true,action:()->Unit){
    val close=LocalQueueMenuClose.current
    DropdownMenuItem(text={Text(title,fontFamily=Face)},enabled=enabled,onClick={close();action()})
}
@Composable private fun QueuePage(pc:PlayerConnection){
    val snap by pc.queueSnapshot.collectAsState()
    val playing by pc.isPlaying.collectAsState()
    val shuffle by pc.shuffleModeEnabled.collectAsState()
    val queue=snap.items
    val index=snap.currentIndex.takeIf{it in queue.indices}?:-1
    val current=queue.getOrNull(index)
    val upcoming=queue.drop(index+1)
    val previous=queue.take(index.coerceAtLeast(0))
    var history by rememberSaveable{mutableStateOf(false)}
    var clear by remember{mutableStateOf(false)}
    fun move(uid:Int,delta:Int){
        val fresh=pc.queueSnapshot.value
        val i=fresh.items.indexOfFirst{it.uid==uid}
        val target=i+delta
        if(i<=fresh.currentIndex||target<=fresh.currentIndex||target !in fresh.items.indices)return
        val after=if(delta<0)target-1 else target
        fresh.items.getOrNull(after)?.let{pc.moveQueueItem(uid,it.uid)}
    }
    fun next(uid:Int){
        val fresh=pc.queueSnapshot.value
        if(fresh.items.indexOfFirst{it.uid==uid}>fresh.currentIndex)pc.playQueueItemNext(uid)
    }
    Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(12.dp)){
        if(current!=null){
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Brush.horizontalGradient(listOf(Wine,Panel))).border(1.dp,Red.copy(alpha=.32f),RoundedCornerShape(18.dp)).padding(12.dp),
                verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                Art(current.artworkUri?.toString(),Modifier.size(64.dp))
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){
                    Label(if(playing)"REPRODUCIENDO AHORA" else "EN PAUSA",10,Red,true,2)
                    Label(current.title,16,Ink,true,2)
                    Label(current.artist,12,Dim,lines=2)
                }
                IconButton(onClick={if(playing)pc.pause() else pc.play()},modifier=Modifier.size(48.dp).clip(CircleShape).background(Action4)){
                    Glyph(if(playing)R.drawable.pause else R.drawable.play,if(playing)"Pausar" else "Reproducir",Ink,23)
                }
            }
        }
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
            FilterChip(selected=!history,onClick={history=false},label={Label("Siguientes · ${upcoming.size}",12,if(!history)Red else Dim,true)})
            FilterChip(selected=history,onClick={history=true},label={Label("Anteriores · ${previous.size}",12,if(history)Red else Dim,true)})
            Spacer(Modifier.weight(1f))
            if(!history&&upcoming.isNotEmpty())QueueMore("Opciones de la cola"){
                QueueMenuItem("Vaciar siguientes"){clear=true}
            }
        }
        val shown=if(history)previous.asReversed() else upcoming
        Row(verticalAlignment=Alignment.CenterVertically){
            Label(if(history)"Ya reproducidas en esta cola" else if(shuffle)"Orden aleatorio" else snap.title.ifBlank{"Orden de reproducción"},13,Dim,true,2,Modifier.weight(1f))
            if(!history){val total=upcoming.sumOf{it.duration.coerceAtLeast(0L)};if(total>0)Label(clock(total),12,Dim)}
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(6.dp),contentPadding=PaddingValues(bottom=12.dp)){
            if(shown.isEmpty())item{
                Column(Modifier.fillMaxWidth().background(Panel,RoundedCornerShape(14.dp)).padding(18.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
                    Label(if(history)"Todavía no hay anteriores" else "No hay canciones siguientes",16,Ink,true,2)
                    Label(if(history)"Las pistas anteriores de esta sesión aparecerán acá." else "Agregá más canciones desde tu biblioteca.",13,Dim,lines=4)
                }
            }
            itemsIndexed(shown,key={_,q->q.uid}){i,q->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if(!history&&i==0)Wine else Panel).padding(start=8.dp,top=6.dp,bottom=6.dp),
                    verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    if(!history)Label((i+1).toString().padStart(2,'0'),11,if(i==0)Red else Dim,true,1,Modifier.width(25.dp))
                    Row(Modifier.weight(1f).clickable{pc.playQueueItem(q.uid)}.heightIn(min=48.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                        Art(q.artworkUri?.toString(),Modifier.size(46.dp))
                        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)){
                            Label(q.title.ifBlank{"Sin título"},14,Ink,true,2)
                            Label(q.artist,12,Dim,lines=1)
                            if(q.duration>0)Label((if(!history&&i==0)"Siguiente · " else "")+clock(q.duration),10,if(!history&&i==0)Red else Dim)
                        }
                    }
                    QueueMore("Opciones de ${q.title}"){
                        QueueMenuItem("Reproducir ahora"){pc.playQueueItem(q.uid)}
                        if(!history){
                            QueueMenuItem("Reproducir después",i>0){next(q.uid)}
                            QueueMenuItem("Subir",i>0){move(q.uid,-1)}
                            QueueMenuItem("Bajar",i<shown.lastIndex){move(q.uid,1)}
                            QueueMenuItem("Quitar de la cola"){pc.removeQueueItems(listOf(q.uid))}
                        }
                    }
                }
            }
        }
    }
    if(clear)AlertDialog(onDismissRequest={clear=false},title={Label("Vaciar las siguientes",20,Ink,true)},text={Label("Se quitarán las canciones que siguen. La canción actual y tu biblioteca se conservan.",14,Dim,lines=4)},confirmButton={TextButton(onClick={
        val fresh=pc.queueSnapshot.value
        pc.removeQueueItems(fresh.items.drop((fresh.currentIndex+1).coerceIn(0,fresh.items.size)).map{it.uid})
        clear=false
    }){Text("Vaciar cola",color=Red)}},dismissButton={TextButton(onClick={clear=false}){Text("Cancelar")}},containerColor=Panel)
}
@Composable private fun DownloadHeader(pending:Int,failed:Int,onOpen:()->Unit){
    val total=pending+failed
    IconButton(onClick=onOpen,modifier=Modifier.size(48.dp).semantics{contentDescription="Descargas: $pending pendientes, $failed fallidas"}){
        Box(Modifier.size(36.dp),contentAlignment=Alignment.Center){
            Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(Surface4).border(1.dp,Border4,RoundedCornerShape(10.dp)),contentAlignment=Alignment.Center){
                Glyph(R.drawable.download,"Descargas",if(total>0)Red else Dim,19)
            }
            if(total>0)Box(Modifier.align(Alignment.TopEnd).offset(x=4.dp,y=(-4).dp).clip(CircleShape).background(Action4).padding(horizontal=5.dp,vertical=2.dp)){
                Label(if(total>99)"99+" else total.toString(),9,Ink,true)
            }
        }
    }
}
@Composable private fun DownloadManagerPage(tasks:Map<String,Download>,savedCount:Int,onSaved:()->Unit,onPause:(Download)->Unit,onResume:(Download)->Unit,onCancel:(Download)->Unit){
    val db=LocalDatabase.current
    val visible=tasks.values.filter{it.isPending()||it.state==Download.STATE_FAILED}.sortedWith(compareBy<Download>{
        when(it.state){Download.STATE_DOWNLOADING->0;Download.STATE_QUEUED,Download.STATE_RESTARTING->1;Download.STATE_STOPPED->2;else->3}
    }.thenBy{it.startTimeMs})
    val ids=visible.map{it.request.id}
    val metadata by remember(db,ids){db.songsByIds(ids)}.collectAsState(initial=emptyList())
    val byId=remember(metadata){metadata.associateBy{it.id}}
    // DownloadProgress is mutable and state-flow changes needn't emit on every byte.
    // Capture fresh values periodically while this page is visible.
    var progressTick by remember{mutableIntStateOf(0)}
    LaunchedEffect(visible.any{it.state==Download.STATE_DOWNLOADING}){
        while(visible.any{it.state==Download.STATE_DOWNLOADING}){delay(500);progressTick++}
    }
    var confirmId by remember{mutableStateOf<String?>(null)}
    val active=visible.count{it.state==Download.STATE_DOWNLOADING}
    val failed=visible.count{it.state==Download.STATE_FAILED}
    val queued=visible.size-active-failed
    LazyColumn(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(bottom=20.dp)){
        item{
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Brush.linearGradient(listOf(Wine,Panel))).padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
                Label(if(active>0)"$active en descarga" else if(queued>0)"$queued pendientes" else if(failed>0)"$failed por reintentar" else "Al día",23,Ink,true,2)
                Label("$queued en espera o pausadas · $failed fallidas",12,Dim,lines=2)
                if(active>0)LinearProgressIndicator(Modifier.fillMaxWidth(),color=Red,trackColor=Border4)
                SettingsRow("Descargas guardadas","$savedCount canciones disponibles sin conexión",R.drawable.library,onSaved)
            }
        }
        if(visible.isEmpty())item{
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Panel).padding(18.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
                Glyph(R.drawable.download,"Sin descargas pendientes",Dim,24)
                Label("No hay descargas en curso",16,Ink,true,2)
                Label("Cuando descargues una canción, vas a poder seguir su progreso acá.",13,Dim,lines=4)
            }
        }
        items(visible,key={it.request.id}){d->
            val t=byId[d.request.id]?.toMediaMetadata()
            val progress=remember(d,progressTick){d.percentDownloaded.takeIf{it.isFinite()&&it>=0f}?.coerceIn(0f,100f)}
            val status=when(d.state){
                Download.STATE_FAILED->"Falló · Reintentar"
                Download.STATE_STOPPED->"Pausada"
                Download.STATE_DOWNLOADING->if(progress==null)"Descargando…" else "${progress.toInt()} %"
                Download.STATE_RESTARTING->"Reiniciando…"
                else->"En espera"
            }
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Panel).border(1.dp,Border4,RoundedCornerShape(16.dp)).padding(12.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                    Art(t?.thumbnailUrl,Modifier.size(48.dp))
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){
                        Label(t?.title?:d.request.data.toString(Charsets.UTF_8).ifBlank{d.request.id},14,Ink,true,2)
                        if(t!=null)Label(t.byline,12,Dim,lines=1)
                        Label(status,12,if(d.state==Download.STATE_FAILED)Red else Dim,true,2)
                    }
                    if(d.state==Download.STATE_FAILED||d.state==Download.STATE_STOPPED)CompactHeaderKey(R.drawable.play,if(d.state==Download.STATE_FAILED)"Reintentar" else "Reanudar"){onResume(d)}
                    else CompactHeaderKey(R.drawable.pause,"Pausar"){onPause(d)}
                    CompactHeaderKey(R.drawable.close,"Cancelar descarga"){confirmId=d.request.id}
                }
                if(progress!=null)LinearProgressIndicator(progress={progress/100f},modifier=Modifier.fillMaxWidth(),color=Red,trackColor=Border4)
                else if(d.state==Download.STATE_DOWNLOADING)LinearProgressIndicator(Modifier.fillMaxWidth(),color=Red,trackColor=Border4)
                if(d.state==Download.STATE_DOWNLOADING){
                    val bytes=remember(d,progressTick){d.bytesDownloaded}
                    Label(String.format(java.util.Locale("es","AR"),"%.1f MB descargados",bytes/1048576.0),11,Dim)
                }
            }
        }
    }
    if(confirmId!=null)AlertDialog(onDismissRequest={confirmId=null},title={Label("Cancelar descarga",20,Ink,true)},text={Label("Se eliminará la descarga incompleta. La canción seguirá en tu biblioteca.",14,Dim,lines=4)},
        confirmButton={TextButton(onClick={val selected=confirmId?.let{tasks[it]};confirmId=null;if(selected!=null&&selected.state!=Download.STATE_COMPLETED)onCancel(selected)}){Text("Cancelar descarga",color=Red)}},
        dismissButton={TextButton(onClick={confirmId=null}){Text("Conservar",color=Ink)}},containerColor=Panel)
}

@Composable private fun ProfileMetric(count:Int,title:String,id:Int,mod:Modifier,action:()->Unit){
    Column(mod.clip(RoundedCornerShape(16.dp)).background(Panel).border(1.dp,Border4,RoundedCornerShape(16.dp)).clickable(onClick=action).padding(10.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){
        Glyph(id,title,Red,20);Label(count.toString(),22,Ink,true,1);Label(title,11,Dim,lines=2)
    }
}
@Composable private fun SettingsGroup(title:String="",content:@Composable ColumnScope.()->Unit){
    Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
        if(title.isNotEmpty())Label(title,15,Dim,true,2,Modifier.padding(start=3.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Panel).border(1.dp,Border4,RoundedCornerShape(18.dp)),content=content)
    }
}
@Composable private fun SettingsRow(title:String,detail:String,id:Int,action:()->Unit){
    Row(Modifier.fillMaxWidth().clickable(onClick=action).heightIn(min=64.dp).padding(horizontal=12.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(11.dp)).background(Wine),contentAlignment=Alignment.Center){Glyph(id,title,Red,21)}
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){Label(title,14,Ink,true,2);Label(detail,12,Dim,lines=3)}
        Glyph(R.drawable.arrow_forward,"Abrir",Dim,18)
    }
}

@Composable private fun WaveSwitch(label:String,key:androidx.datastore.preferences.core.Preferences.Key<Boolean>,initial:Boolean=false){
    var active by rememberPreference(key,initial)
    Row(Modifier.fillMaxWidth().heightIn(min=52.dp),verticalAlignment=Alignment.CenterVertically){
        Label(label,14,Ink,lines=3,mod=Modifier.weight(1f))
        Switch(checked=active,onCheckedChange={active=it},colors=witchSwitchColors())
    }
}

@Composable private fun SoundPanel(){
    val lab:com.mochyy.mochymusic.viewmodels.AudioLabViewModel=androidx.hilt.navigation.compose.hiltViewModel()
    val eq by lab.eq.collectAsState()
    val reverb by lab.reverb.collectAsState()
    val spatial by lab.spatial.collectAsState()
    val surround by lab.eightD.collectAsState()
    val saved by lab.presets.collectAsState()
    Column(Modifier.verticalScroll(rememberScrollState())){
        Label("Efectos",17,Ink,true)
        MenuLine("Reverberación",if(reverb.enabled)R.drawable.radio_button_checked else R.drawable.radio_button_unchecked){lab.updateReverb{it.copy(enabled=!it.enabled)}}
        MenuLine("Espacio estéreo",if(spatial.enabled)R.drawable.radio_button_checked else R.drawable.radio_button_unchecked){lab.updateSpatial{it.copy(enabled=!it.enabled)}}
        MenuLine("Audio 8D",if(surround.enabled)R.drawable.radio_button_checked else R.drawable.radio_button_unchecked){lab.updateEightD{it.copy(enabled=!it.enabled)}}
        Spacer(Modifier.height(14.dp))
        Label("Ecualizador",17,Ink,true)
        MenuLine(if(eq.enabled)"Desactivar" else "Activar",if(eq.enabled)R.drawable.radio_button_checked else R.drawable.radio_button_unchecked){lab.setEnabled(!eq.enabled)}
        val presets=com.mochyy.mochymusic.eq.EqPresets.BuiltIn.map{it.id to it.name}+saved.map{it.id to it.name}
        for((id,title) in presets)MenuLine(title,if(eq.enabled&&eq.presetId==id)R.drawable.radio_button_checked else R.drawable.radio_button_unchecked){lab.applyPreset(id);lab.setEnabled(true)}
    }
}

private const val MUSIC_APK="https://github.com/TC-KANE/WitchMusic/releases/latest/download/WitchMusic.apk"
private data class YearMix(
    val year:Int, val total:Long, val plays:Int, val songs:Int, val days:Int,
    val performers:List<Pair<String,Long>>, val genres:List<Pair<String,Long>>,
    val tracks:List<Pair<String,Long>>, val months:List<Long>, val tagged:Int
){
    private fun amount(unit:Long):String{
        val fmt=java.text.NumberFormat.getNumberInstance(java.util.Locale("es","AR"))
        fmt.maximumFractionDigits=2
        return if(total>0&&total*100<unit)"< 0,01" else fmt.format(total.toDouble()/unit)
    }
    val minutes get()=amount(60000)
    val hours get()=amount(3600000)
    val equivalentDays get()=amount(86400000)
    val caption get()="Mi año con WitchMusic · $year 🎧\nEscuché $minutes minutos de música, equivalentes a $hours horas o $equivalentDays días.\n\nDescargá WitchMusic para Android\n$MUSIC_APK"
}

private suspend fun buildYear(context:android.content.Context,db:com.mochyy.mochymusic.db.MusicDatabase,year:Int):YearMix{
    fun boundary(y:Int)=java.time.LocalDate.of(y,1,1).atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
    val events=db.recapEvents(boundary(year),boundary(year+1)).filter{it.playTime>0}
    val durations=mutableMapOf<String,Long>()
    val months=MutableList(12){0L}
    val days=mutableSetOf<Int>()
    for(e in events){
        val date=LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(e.timestamp),java.time.ZoneOffset.UTC)
        days.add(date.dayOfYear)
        months[date.monthValue-1]+=e.playTime
        durations[e.songId]=(durations[e.songId]?:0L)+e.playTime
    }
    val cached=com.mochyy.mochymusic.utils.ArtistGenres.load(context)
    val artists=mutableMapOf<String,Long>()
    val genres=mutableMapOf<String,Long>()
    val titles=mutableListOf<Pair<String,Long>>()
    var tagged=0
    for(chunk in durations.keys.chunked(400)){
        for(song in db.getSongsByIds(chunk)){
            val time=durations[song.id]?:continue
            val names=song.artists.map{it.name.trim()}.filter{it.isNotBlank()}.distinctBy{it.lowercase()}
            titles.add(song.title to time)
            for(n in names)artists[n]=(artists[n]?:0L)+time
            val tags=song.song.genre.orEmpty().split(';','|').map{it.trim()}.filter{it.isNotEmpty()}
                .ifEmpty{names.mapNotNull{cached[it.lowercase()]}}.distinctBy{it.lowercase()}
            if(tags.isNotEmpty())tagged++
            for(g in tags)genres[g]=(genres[g]?:0L)+time
        }
    }
    fun top(map:Map<String,Long>)=map.toList().sortedByDescending{it.second}.take(5)
    return YearMix(year,months.sum(),events.size,durations.size,days.size,top(artists),top(genres),titles.sortedByDescending{it.second}.take(5),months,tagged)
}

// The shared card deliberately has no account, listening history or ranking.
private fun yearCard(context:android.content.Context,y:YearMix):android.net.Uri{
    val bmp=android.graphics.Bitmap.createBitmap(1080,1920,android.graphics.Bitmap.Config.ARGB_8888)
    try{
        val c=android.graphics.Canvas(bmp)
        val p=android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        fun color(s:String)=android.graphics.Color.parseColor(s)
        val bold=androidx.core.content.res.ResourcesCompat.getFont(context,R.font.wave700)
        val regular=androidx.core.content.res.ResourcesCompat.getFont(context,R.font.wave500)
        fun line(s:String,y:Float,size:Float,tint:String="#fff5f8",heavy:Boolean=true){
            p.color=color(tint);p.typeface=if(heavy)bold else regular;p.textSize=size
            if(p.measureText(s)>914f)p.textSize*=914f/p.measureText(s)
            c.drawText(s,80f,y,p)
        }
        p.shader=android.graphics.LinearGradient(0f,0f,1080f,1700f,intArrayOf(color("#541429"),color("#17101c"),color("#0b090c")),null,android.graphics.Shader.TileMode.CLAMP)
        c.drawPaint(p);p.shader=null
        p.color=color("#c52c49")
        c.drawPath(android.graphics.Path().apply{moveTo(0f,0f);lineTo(965f,0f);lineTo(560f,1360f);lineTo(0f,1520f);close()},p)
        p.color=color("#100f14")
        c.drawPath(android.graphics.Path().apply{moveTo(1080f,0f);lineTo(1080f,960f);lineTo(668f,1400f);close()},p)
        p.color=color("#f5efe6")
        c.drawPath(android.graphics.Path().apply{moveTo(1080f,1130f);lineTo(1080f,1440f);lineTo(822f,1440f);close()},p)
        line("WitchMusic",138f,54f)
        line("MI AÑO",356f,42f,"#ffa7bc")
        line(y.year.toString(),535f,146f)
        line(y.minutes,832f,182f,"#ff6487")
        line("minutos de música",915f,58f)
        line(y.hours+" horas",1048f,56f)
        line(y.equivalentDays+" días",1122f,56f,"#ffc1ce")
        val peak=y.months.maxOrNull()?.coerceAtLeast(1L)?:1L
        for((i,value) in y.months.withIndex()){
            val h=10f+148f*value.toFloat()/peak.toFloat()
            val x=80f+i*77f
            p.color=color(if(value==peak)"#ffa7bc" else if(value>0)"#ec3c62" else "#522034")
            c.drawRoundRect(x,1370f-h,x+56f,1370f,16f,16f,p)
            p.textSize=25f;p.color=color("#ffd7e2")
            c.drawText("EFMAMJJASOND"[i].toString(),x+17f,1415f,p)
        }
        p.color=color("#361924")
        c.drawRoundRect(54f,1490f,1026f,1850f,52f,52f,p)
        line("Llevá tu música",1610f,54f)
        line("con vos",1676f,54f,"#ff819e")
        line("Escaneá para descargar",1755f,34f,"#ffe2eb",false)
        line("WitchMusic para Android",1801f,34f,"#ffe2eb",false)
        val qr=com.google.zxing.qrcode.QRCodeWriter().encode(MUSIC_APK,com.google.zxing.BarcodeFormat.QR_CODE,294,294)
        p.isAntiAlias=false
        p.color=android.graphics.Color.WHITE
        c.drawRect(700f,1523f,994f,1817f,p)
        p.color=android.graphics.Color.BLACK
        for(j in 0 until qr.height)for(i in 0 until qr.width)if(qr[i,j])c.drawRect(700f+i,1523f+j,701f+i,1524f+j,p)
        val dir=java.io.File(context.cacheDir,"recap_share").apply{mkdirs()}
        dir.listFiles()?.filter{it.name.startsWith("WitchMusic-")&&it.lastModified()<System.currentTimeMillis()-86400000}?.forEach{it.delete()}
        val file=java.io.File.createTempFile("WitchMusic-"+y.year+"-",".png",dir)
        file.outputStream().use{check(bmp.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it))}
        return androidx.core.content.FileProvider.getUriForFile(context,context.packageName+".FileProvider",file)
    }finally{bmp.recycle()}
}

private val RecapRed=Color(0xffc52c49)
private val RecapPaper=Color(0xfff5efe6)
@Composable private fun RecapTitle(value:String,subtitle:String?=null){
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){
        Canvas(Modifier.width(7.dp).height(25.dp)){drawPath(Path().apply{moveTo(size.width*.4f,0f);lineTo(size.width,0f);lineTo(size.width*.6f,size.height);lineTo(0f,size.height);close()},RecapRed)}
        Column(Modifier.weight(1f)){
            Text(value,fontFamily=Face,fontStyle=FontStyle.Italic,fontWeight=FontWeight.Bold,color=Ink,fontSize=21.sp,lineHeight=25.sp)
            if(subtitle!=null)Label(subtitle,11,Dim,lines=3)
        }
    }
}
@Composable private fun RecapHero(y:YearMix){
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xff241c26))){
        Canvas(Modifier.matchParentSize()){
            val w=size.width;val h=size.height
            drawPath(Path().apply{moveTo(0f,0f);lineTo(w*.78f,0f);lineTo(w*.55f,h);lineTo(0f,h);close()},RecapRed)
            drawPath(Path().apply{moveTo(w*.87f,0f);lineTo(w,0f);lineTo(w,h*.33f);lineTo(w*.66f,h);lineTo(w*.59f,h);close()},Color(0xff08090d))
            drawPath(Path().apply{moveTo(w*.84f,h*.72f);lineTo(w,h*.49f);lineTo(w,h);lineTo(w*.73f,h);close()},RecapPaper)
            for(i in 0..6)drawLine(Color.White.copy(alpha=.10f),Offset(w*(.8f+i*.027f),0f),Offset(w*(.55f+i*.027f),h),1.5.dp.toPx())
        }
        Column(Modifier.fillMaxWidth().padding(20.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){
            Text("${y.year} / RESUMEN",fontFamily=Face,fontWeight=FontWeight.Bold,fontSize=13.sp,color=RecapPaper)
            Text(y.minutes,fontFamily=Face,fontStyle=FontStyle.Italic,fontWeight=FontWeight.Bold,fontSize=48.sp,lineHeight=52.sp,color=RecapPaper,maxLines=2,overflow=TextOverflow.Ellipsis)
            Label("minutos de música",17,RecapPaper,true,2)
            Label(y.hours+" horas",14,RecapPaper,true,2,Modifier.padding(top=8.dp,bottom=3.dp))
        }
    }
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)){
        listOf(y.plays to "Escuchas",y.songs to "Canciones",y.days to "Días activos").forEach{(n,label)->
            Column(Modifier.weight(1f).background(Panel,RoundedCornerShape(8.dp)).padding(10.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
                Text(n.toString(),fontFamily=Face,fontWeight=FontWeight.Bold,fontSize=24.sp,color=Red,maxLines=1,overflow=TextOverflow.Ellipsis)
                Label(label,11,Ink,true,2)
            }
        }
    }
}
@Composable private fun RecapMonths(y:YearMix){
    RecapTitle("Tu ritmo del año")
    val peak=(y.months.maxOrNull()?:0L).coerceAtLeast(1L)
    val names=listOf("Ene","Feb","Mar","Abr","May","Jun","Jul","Ago","Sep","Oct","Nov","Dic")
    Column(Modifier.fillMaxWidth().background(Panel,RoundedCornerShape(12.dp)).padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){
            y.months.forEachIndexed{i,value->
                Column(Modifier.weight(1f).semantics{contentDescription="${names[i]}: ${clock(value)}"},horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(4.dp)){
                    Box(Modifier.fillMaxWidth().height(82.dp),contentAlignment=Alignment.BottomCenter){
                        Box(Modifier.fillMaxWidth().height((if(value>0)8+70*value.toFloat()/peak.toFloat() else 2f).dp).background(if(value>0)RecapRed else Border4))
                    }
                    Label(names[i].take(1),10,Dim)
                }
            }
        }
        val best=y.months.indexOf(peak)
        if(best>=0)Label("Mes más escuchado · ${names[best]} · "+(peak/60000.0).let{String.format(java.util.Locale("es","AR"),"%.1f min",it)},12,Ink,true,2)
    }
}
@Composable private fun RecapRanking(title:String,rows:List<Pair<String,Long>>,empty:String="Sin datos suficientes"){
    RecapTitle(title)
    if(rows.isEmpty()){Label(empty,13,Dim,lines=4);return}
    val peak=rows.maxOf{it.second}.coerceAtLeast(1L)
    Column(Modifier.fillMaxWidth().background(Panel,RoundedCornerShape(12.dp)).padding(12.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        rows.forEachIndexed{i,(name,time)->
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                Box(Modifier.size(32.dp).background(if(i==0)RecapRed else Surface4,RoundedCornerShape(5.dp)),contentAlignment=Alignment.Center){
                    Text((i+1).toString().padStart(2,'0'),fontFamily=Face,fontStyle=FontStyle.Italic,fontWeight=FontWeight.Bold,fontSize=14.sp,color=Ink)
                }
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp)){
                    Label(name,14,Ink,true,2)
                    Box(Modifier.fillMaxWidth().height(4.dp).background(Border4)){
                        Box(Modifier.fillMaxWidth(time.toFloat().div(peak.toFloat()).coerceIn(0f,1f)).fillMaxHeight().background(if(i==0)RecapRed else Red))
                    }
                }
                Label(if(time<60000)clock(time) else "${time/60000} min",12,Dim)
            }
        }
    }
}
@Composable private fun YearProfile(){
    val context=LocalContext.current
    val db=LocalDatabase.current
    val scope=rememberCoroutineScope()
    val now=java.time.LocalDate.now().year
    var year by rememberSaveable{mutableIntStateOf(now)}
    var summary by remember(year){mutableStateOf<YearMix?>(null)}
    var earliest by remember{mutableIntStateOf(now)}
    var error by remember(year){mutableStateOf(false)}
    var sharing by remember{mutableStateOf(false)}
    var reload by remember{mutableIntStateOf(0)}
    val revision by remember(db){db.witchListeningVersion()}.collectAsState(initial=-1L)
    LaunchedEffect(year,revision,reload){
        if(revision<0L)return@LaunchedEffect
        error=false
        try{
            earliest=db.firstEventTimestamp()?.let{LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(it),java.time.ZoneOffset.UTC).year}?:now
            summary=withContext(Dispatchers.IO){buildYear(context,db,year)}
        }catch(e:CancellationException){throw e}catch(_:Exception){error=true}
    }
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(14.dp)){
        Row(verticalAlignment=Alignment.CenterVertically){
            if(year>earliest)Key(R.drawable.skip_previous,"Año anterior"){year--}
            Label("Tu resumen · $year",17,Ink,true,2,Modifier.weight(1f))
            if(year<now)Key(R.drawable.skip_next,"Año siguiente"){year++}
        }
        Row(verticalAlignment=Alignment.CenterVertically){
            Label("Privado · Solo en este dispositivo",12,Red,true,2,Modifier.weight(1f))
            CompactHeaderKey(R.drawable.refresh,"Actualizar resumen"){reload++}
        }
        val y=summary
        if(error)MenuLine("Reintentar resumen",R.drawable.graphic_eq){reload++}
        else if(y==null)LinearProgressIndicator(Modifier.fillMaxWidth(),color=Red)
        else if(y.plays==0)Label("Todavía no hay escuchas guardadas de este año. Escuchá música durante unos segundos con el historial activo; el resumen se actualiza mientras escuchás.",15,Dim,lines=8)
        else{
            RecapHero(y)
            RecapMonths(y)
            RecapRanking("Artistas y bandas",y.performers)
            RecapRanking("Canciones",y.tracks)
            RecapRanking("Géneros",y.genres,"Todavía no tenemos etiquetas de género de tus canciones.")
            if(y.tagged>0)Label("Géneros disponibles en ${y.tagged} de ${y.songs} canciones.",11,Dim,lines=2)
            Label("La tarjeta para compartir solo incluye tus tiempos y un QR de descarga. Tus rankings quedan privados.",12,Dim,lines=4)
            Pill(if(sharing)"Preparando tarjeta…" else "Compartir mi año",R.drawable.share){
                if(!sharing){
                    sharing=true
                    scope.launch{
                        try{
                            val uri=withContext(Dispatchers.IO){runCatching{yearCard(context,y)}.getOrNull()}
                            val send=Intent(Intent.ACTION_SEND).apply{
                                type=if(uri==null)"text/plain" else "image/png"
                                putExtra(Intent.EXTRA_TEXT,y.caption)
                                if(uri!=null){
                                    putExtra(Intent.EXTRA_STREAM,uri)
                                    clipData=android.content.ClipData.newUri(context.contentResolver,"Mi año",uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                            }
                            context.startActivity(Intent.createChooser(send,"Compartir mi año"))
                        }catch(e:CancellationException){throw e}catch(_:Exception){Toast.makeText(context,"No se pudo compartir.",Toast.LENGTH_SHORT).show()}finally{sharing=false}
                    }
                }
            }

        }
        Label("Se usa el historial local. El tiempo es de reproducción efectiva y se guarda periódicamente. Las escuchas con el historial pausado no se guardan. Cada colaboración cuenta para sus artistas y una sola vez para el total.",12,Dim,lines=7)
    }
}

@Composable private fun MixRail(lists:List<PlaylistItem>,loading:String,open:(PlaylistItem)->Unit){
    LazyRow(horizontalArrangement=Arrangement.spacedBy(12.dp)){
        items(lists,key={it.id}){pl->
            Column(Modifier.width(146.dp).clickable(enabled=loading.isEmpty()){open(pl)},verticalArrangement=Arrangement.spacedBy(5.dp)){
                Art(pl.thumbnail,Modifier.size(146.dp))
                Label(if(loading==pl.id)"Cargando…" else pl.title,13,Ink,true,2)
                pl.author?.name?.let{Label(it,11,Dim)}
            }
        }
    }
}

private val shades=listOf(Red,Color(0xffff995e),Color(0xffd5bc70),Color(0xff79dec9),Color(0xff80b4ff),Color(0xffbf99ff),Color(0xfffa90cf))
private data class Look(val shade:Int,val bio:String,val pin:Boolean,val photo:String,val symbol:String){
    val color get()=shades[shade]
}
private fun readLook(p:android.content.SharedPreferences,id:String):Look{
    val k="collection.$id."
    return Look(p.getInt(k+"tone",(id.hashCode() and Int.MAX_VALUE)%shades.size).coerceIn(shades.indices),
        p.getString(k+"bio","").orEmpty(),p.getBoolean(k+"pin",false),p.getString(k+"photo","").orEmpty(),p.getString(k+"symbol","✦").orEmpty())
}
@Composable private fun Sleeve(p:WPlaylist,look:Look,side:Int){
    val covers=p.songThumbnails.filterNotNull().distinct().take(4).ifEmpty{p.thumbnails}
    Box(Modifier.size(side.dp).clip(RoundedCornerShape((side*.18).dp))
        .background(Brush.linearGradient(listOf(look.color,lerp(Night,look.color,.32f),Night))),contentAlignment=Alignment.Center){
        when{
            look.photo.isNotBlank()->AsyncImage(java.io.File(look.photo),p.title,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
            covers.size>=2->Column(Modifier.fillMaxSize()){
                repeat(2){y->Row(Modifier.weight(1f).fillMaxWidth()){
                    repeat(2){x->AsyncImage(covers[(x+2*y+y*(if(covers.size==2)1 else 0))%covers.size],null,Modifier.weight(1f).fillMaxHeight(),contentScale=ContentScale.Crop)}
                }}
            }
            covers.isNotEmpty()->AsyncImage(covers.first(),null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
            else->Label(look.symbol,side/2,Ink,true)
        }
        if(look.photo.isNotBlank()||covers.isNotEmpty()){
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color.Transparent,Night.copy(alpha=.34f)))))
            Label(look.symbol,15,Ink,true,mod=Modifier.align(Alignment.BottomEnd).padding(5.dp))
        }
    }
}
@Composable private fun PlaylistRow(p:WPlaylist,look:Look,open:()->Unit){
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Brush.horizontalGradient(listOf(lerp(Night,look.color,.17f),Panel))).clickable{open()}.padding(10.dp),verticalAlignment=Alignment.CenterVertically){
        Sleeve(p,look,70)
        Column(Modifier.weight(1f).padding(horizontal=14.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
            Label(p.title,16,Ink,true,3)
            Label(p.songCount.toString()+" temas · "+if(p.playlist.browseId==null)"Local" else "YouTube Music",12,look.color,lines=2)
            if(look.bio.isNotBlank())Label(look.bio,12,Dim,lines=2)
        }
        if(look.pin)Glyph(R.drawable.ic_push_pin,"Fijada",look.color,18)
    }
}
@Composable private fun LookEditor(p:WPlaylist,prefs:android.content.SharedPreferences,done:()->Unit){
    val context=LocalContext.current
    val scope=rememberCoroutineScope()
    val original=remember(p.id){readLook(prefs,p.id)}
    var look by remember(p.id){mutableStateOf(original)}
    var image by remember(p.id){mutableStateOf<android.net.Uri?>(null)}
    var saving by remember{mutableStateOf(false)}
    val choose=rememberLauncherForActivityResult(ActivityResultContracts.GetContent()){if(it!=null)image=it}
    Column(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(bottom=24.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        Row(verticalAlignment=Alignment.CenterVertically){
            if(image==null)Sleeve(p,look,104)
            else AsyncImage(image,"Nueva portada",Modifier.size(104.dp).clip(RoundedCornerShape(18.dp)),contentScale=ContentScale.Crop)
            Column(Modifier.weight(1f).padding(start=12.dp)){
                Label(p.title,19,look.color,true,3)
                TextButton(onClick={choose.launch("image/*")}){Label("Elegir foto",14,Ink,true)}
                TextButton(onClick={image=null;look=look.copy(photo="")}){Label("Usar mosaico",14,Dim)}
            }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
            shades.forEachIndexed{i,c->Box(Modifier.size(40.dp).clip(CircleShape).background(c).clickable{look=look.copy(shade=i)},contentAlignment=Alignment.Center){
                if(look.shade==i)Label("✓",20,Night,true)
            }}
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
            for(v in listOf("✦","☾","✿","♡","♬","☀"))TextButton(onClick={look=look.copy(symbol=v)},modifier=Modifier.width(44.dp),contentPadding=PaddingValues(0.dp)){Label(v,22,if(look.symbol==v)look.color else Dim)}
        }
        OutlinedTextField(look.bio,{look=look.copy(bio=it.take(180))},Modifier.fillMaxWidth(),label={Label("Descripción personal",14,Dim)},maxLines=5,
            colors=OutlinedTextFieldDefaults.colors(focusedTextColor=Ink,unfocusedTextColor=Ink,focusedBorderColor=look.color,unfocusedBorderColor=Wine))
        Row(verticalAlignment=Alignment.CenterVertically){Label("Fijar arriba",15,Ink,mod=Modifier.weight(1f));Switch(look.pin,{look=look.copy(pin=it)})}
        Label("Solo se personaliza en este dispositivo. YouTube Music conserva su propia portada.",12,Dim,lines=4)
        Button(enabled=!saving,onClick={
            saving=true
            val draft=look
            val uri=image
            scope.launch{
                try{
                    withContext(Dispatchers.IO){
                        val file=if(uri==null)draft.photo else{
                            val bitmap=context.imageLoader.execute(coil3.request.ImageRequest.Builder(context).data(uri).size(900,900).allowHardware(false).build()).image?.toBitmap()?:error("Sin imagen")
                            val crop=minOf(bitmap.width,bitmap.height)
                            val cover=android.graphics.Bitmap.createBitmap(bitmap,(bitmap.width-crop)/2,(bitmap.height-crop)/2,crop,crop)
                            val dest=java.io.File.createTempFile("cover_",".jpg",context.filesDir)
                            dest.outputStream().use{check(cover.compress(android.graphics.Bitmap.CompressFormat.JPEG,90,it))}
                            dest.absolutePath
                        }
                        val k="collection."+p.id+"."
                        check(prefs.edit().putString(k+"bio",draft.bio.trim()).putString(k+"symbol",draft.symbol).putInt(k+"tone",draft.shade).putString(k+"photo",file).putBoolean(k+"pin",draft.pin).commit())
                        if(original.photo!=file&&original.photo.startsWith(context.filesDir.absolutePath+"/cover_"))java.io.File(original.photo).delete()
                    }
                    done()
                }catch(e:Exception){Toast.makeText(context,"No se pudo guardar la portada",Toast.LENGTH_SHORT).show()}finally{saving=false}
            }
        },modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=look.color)){Label(if(saving)"Guardando…" else "Guardar cambios",15,Night,true)}
    }
}

private data class Verse(val at:Long,val words:String,val pieces:List<com.mochyy.mochymusic.lyrics.WordTimestamp> = emptyList())
private fun verses(raw:String?):List<Verse>{
    val clean=readableLyric(raw)?:return emptyList()
    val timed=runCatching{LyricsUtils.parseLyrics(raw!!).mapNotNull{line->
        val text=line.text.replace(Regex("""<[^>]*>|\{[^}]*\}|\(\d+,\d+,\d+\)"""),"").trim()
        if(text.isBlank()||text.contains("-->")||text.contains("https://")||text.startsWith("[" )&&text.contains(":"))null
        else Verse(line.time,text,line.words.orEmpty())
    }.sortedBy{it.at}}.getOrDefault(emptyList())
    return if(timed.distinctBy{it.at}.size>1 && timed.size*2>=clean.lines().size)timed
           else clean.lines().map{Verse(-1,it)}
}

@Composable private fun LyricsCard(pc:PlayerConnection,track:MediaMetadata){
    val db=LocalDatabase.current
    var full by rememberSaveable{mutableStateOf(false)}
    var retry by remember(track.id){mutableIntStateOf(0)}
    var provider by remember(track.id){mutableStateOf("")}
    var problem by remember(track.id){mutableStateOf(false)}
    val prefs=remember{pc.service.getSharedPreferences("wave_ui",0)}
    var font by rememberSaveable{mutableIntStateOf(prefs.getInt("verseSize",24).coerceIn(18,32))}
    var shift by remember(track.id){mutableIntStateOf(prefs.getInt("sync_"+track.id,0))}
    var adjust by remember(track.id){mutableStateOf(false)}
    var lines by remember(track.id){mutableStateOf(emptyList<Verse>())}
    var busy by remember(track.id){mutableStateOf(true)}
    val sourceKey="lyricSource:"+track.id
    var selectedSource by remember(track.id){mutableStateOf(prefs.getString(sourceKey,"").orEmpty())}
    var selectLyrics by remember(track.id){mutableStateOf(false)}
    var sourceMessage by remember(track.id){mutableStateOf("")}
    if(selectLyrics)AlertDialog(onDismissRequest={selectLyrics=false},containerColor=Panel,
        title={Label("Versión de la letra",20,Ink,true)},
        text={Column(Modifier.verticalScroll(rememberScrollState())){
            Label("Se recuerda para esta canción. Si la fuente falla, se busca otra versión.",14,Dim,lines=5)
            for(src in listOf("","BetterLyrics","LrcLib","YouLyPlus","SimpMusic","NetEase")){
                MenuLine(when(src){""->"Automática";"LrcLib"->"LRCLIB";"BetterLyrics"->"Better Lyrics";else->src},if(src==selectedSource)R.drawable.radio_button_checked else R.drawable.radio_button_unchecked){
                    prefs.edit().putString(sourceKey,src).apply()
                    selectedSource=src;selectLyrics=false;retry++
                }
            }
        }},confirmButton={TextButton(onClick={selectLyrics=false}){Label("Cerrar",15,Ink)}})
    LaunchedEffect(track.id,retry,selectedSource){
        sourceMessage=""
        busy=true;problem=false
        val helper=pc.service.lyricsHelper
        fun score(a:List<Verse>):Int{
            if(a.isEmpty())return 0
            val timedCount=a.count{it.at>=0}
            val coverage=if(track.duration>0)a.last().at/(track.duration*1000.0) else 0.85
            return a.distinctBy{it.words}.size.coerceAtMost(45)+(if(timedCount>=4)65 else 0)+
                (if(a.count{it.pieces.size>1}>=a.size/2+1)30 else 0)-
                (if(timedCount>0&&coverage !in 0.26..1.08)60 else 0)
        }
        suspend fun consider(raw:String?,source:String="Guardada"){
            val candidate=withContext(Dispatchers.Default){verses(raw)}
            if(candidate.isNotEmpty()&&score(candidate)>=score(lines)){lines=candidate;provider=source}
        }
        try{
            if(selectedSource.isNotBlank()){
                val chosen=withContext(Dispatchers.IO){
                    val service=helper.orderedProviders().firstOrNull{it.name.equals(selectedSource,true)}
                    if(service==null)null else helper.fetchCandidate(track,service,0)
                }
                if(chosen!=null){
                    val parsed=withContext(Dispatchers.Default){verses(chosen.lyrics)}
                    if(parsed.isNotEmpty()){lines=parsed;provider=chosen.providerName;return@LaunchedEffect}
                }
                sourceMessage="Fuente desactivada o sin resultados. Usando selección automática."
            }
            if(retry>0){lines=emptyList();provider=""}
            if(retry==0)consider(withContext(Dispatchers.IO){db.lyrics(track.id).first()?.lyrics})
            if(retry>0||lines.isEmpty()){
                val found=withTimeoutOrNull(12000L){withContext(Dispatchers.IO){helper.getLyrics(track,forceRefresh=retry>0)}}
                if(found!=null)consider(found.lyrics,found.provider) else problem=true
            }
            if(lines.size<4||lines.first().at<0){
                val more=withTimeoutOrNull(9500L){withContext(Dispatchers.IO){helper.fetchCandidates(track)}}
                if(more==null)problem=true
                more?.forEach{consider(it.lyrics,it.providerName)}
            }
        }catch(e:CancellationException){throw e}catch(_:Exception){problem=true}finally{busy=false}
    }
    val timed=lines.firstOrNull()?.let{it.at>=0}==true
    var current by remember(track.id,lines){mutableIntStateOf(-1)}
    val life=LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lines,life,shift){
        if(timed)life.repeatOnLifecycle(Lifecycle.State.STARTED){
            while(isActive){
                val pos=pc.player.currentPosition+shift
                current=lines.indexOfLast{it.at<=pos}
                delay(if(pc.player.isPlaying)180L else 550L)
            }
        }
    }
    val ctx=LocalContext.current
    val scope=rememberCoroutineScope()
    var lang by rememberPreference(androidx.datastore.preferences.core.stringPreferencesKey("wmLang"),"")
    val target=lang.ifBlank{java.util.Locale.getDefault().language}
    val automatic by rememberPreference(androidx.datastore.preferences.core.booleanPreferencesKey("wmMachine"),true)
    var dual by remember(track.id){mutableStateOf(false)}
    var consent by remember(track.id){mutableStateOf(false)}
    var translation by remember(track.id,lines,target){mutableStateOf(emptyList<String>())}
    var note by remember(track.id){mutableStateOf("")}
    val cache=remember(track.id,lines,target,automatic){
        val key=java.util.UUID.nameUUIDFromBytes((track.id+target+automatic+lines.joinToString("\n"){it.words}).toByteArray())
        java.io.File(ctx.cacheDir,"lyrics-$key.json")
    }
    LaunchedEffect(dual,lines,target,busy,automatic){
        note=""
        if(!dual||lines.isEmpty()||busy)return@LaunchedEffect
        note="Traduciendo…"
        val input=lines.map{it.words}
        val result=withContext(Dispatchers.IO){
            val cached=runCatching{
                val obj=org.json.JSONObject(cache.readText())
                val a=obj.getJSONArray("lines")
                obj.getString("origin") to List(a.length()){a.getString(it)}
            }.getOrNull()
            if(cached!=null&&cached.second.size==input.size)return@withContext cached
            val captions=if(!timed||track.localUri!=null)null else withTimeoutOrNull(10000L){
                YouTubeCaptionTranslation.translate(YouTubeCaptionTranslation.Request(track.id,track.title,track.byline,track.isVideoSong,
                    lines.map{LyricsEntry(it.at,it.words)},target))
            }
            val out=input.indices.map{captions?.getOrNull(it).orEmpty()}.toMutableList()
            val holes=out.indices.filter{out[it].isBlank()}
            var machine=false
            if(automatic&&holes.isNotEmpty()){
                val unique=holes.map{input[it]}.distinct()
                val extra=runCatching{withTimeoutOrNull(30000L){com.mochyy.mochymusic.lyrics.GoogleTranslateEngine.translate(unique,target)}}.getOrNull()
                if(extra!=null&&extra.size==unique.size){
                    val map=unique.zip(extra).toMap()
                    for(i in holes)out[i]=map[input[i]].orEmpty()
                    machine=true
                }
            }
            val origin=when{
                machine&&captions!=null->"YouTube + automática"
                machine->"Automática"
                captions!=null->"Subtítulos del video"
                else->""
            }
            if(out.all{it.isNotBlank()})runCatching{
                cache.writeText(org.json.JSONObject().put("origin",origin).put("lines",org.json.JSONArray(out)).toString())
            }
            origin to out
        }
        translation=result.second
        note=when{
            result.first.isNotBlank()->result.first+" · "+target.uppercase()
            !automatic->"Sin traducción publicada. Podés activar la automática en Letras."
            else->"Sin traducción disponible para esta versión."
        }
    }
    @Composable fun translateButton(){
        if(lines.isNotEmpty())Key(R.drawable.translate,"Traducir",if(dual)Red else Ink){
            if(dual)dual=false else if(prefs.getBoolean("translateConsentV2_"+automatic,false))dual=true else consent=true
        }
    }
    if(consent)AlertDialog(onDismissRequest={consent=false},containerColor=Panel,
        title={Label("Traducir la letra",20,Ink,true)},text={Label(if(automatic)"Se buscan subtítulos traducidos en YouTube. Los versos que falten se envían a Google Translate. El resultado queda en caché." else "Se buscan subtítulos publicados en YouTube y se alinean con la letra. La traducción automática es opcional.",15,Ink,lines=9)},
        confirmButton={TextButton(onClick={prefs.edit().putBoolean("translateConsentV2_"+automatic,true).apply();dual=true;consent=false}){Label("Traducir",15,Red)}},
        dismissButton={TextButton(onClick={consent=false}){Label("Cancelar",15,Ink)}})
    fun shareVerse(v:String){
        scope.launch{
            runCatching{
                val uri=withContext(Dispatchers.IO){
                    val img=android.graphics.Bitmap.createBitmap(1080,1350,android.graphics.Bitmap.Config.ARGB_8888)
                    try{
                        val c=android.graphics.Canvas(img)
                        val paint=android.text.TextPaint(1)
                        paint.shader=android.graphics.LinearGradient(0f,0f,960f,1350f,0xff741634.toInt(),0xff100d16.toInt(),android.graphics.Shader.TileMode.CLAMP)
                        c.drawPaint(paint);paint.shader=null
                        paint.color=0xffffa4bc.toInt();paint.textSize=38f;paint.isFakeBoldText=true
                        c.drawText("✦   WitchMusic",84f,130f,paint)
                        fun block(text:String,y:Float,size:Float,n:Int){
                            paint.textSize=size
                            val layout=android.text.StaticLayout.Builder.obtain(text,0,text.length,paint,910).setMaxLines(n).setEllipsize(android.text.TextUtils.TruncateAt.END).build()
                            c.save();c.translate(84f,y);layout.draw(c);c.restore()
                        }
                        paint.color=android.graphics.Color.WHITE
                        block(v,350f,68f,8);block(track.title,1080f,46f,2)
                        paint.color=0xffffb5ca.toInt();block(track.byline,1220f,34f,1)
                        val f=java.io.File(ctx.cacheDir,"recap_share").apply{mkdirs()}.resolve("verso-"+System.currentTimeMillis()+".png")
                        f.outputStream().use{img.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)}
                        androidx.core.content.FileProvider.getUriForFile(ctx,ctx.packageName+".FileProvider",f)
                    }finally{img.recycle()}
                }
                ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM,uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),"Compartir verso"))
            }.onFailure{Toast.makeText(ctx,"No se pudo compartir",Toast.LENGTH_SHORT).show()}
        }
    }
    val status=when{
        lines.isEmpty()&&busy->"Buscando letra…"
        lines.isEmpty()&&problem->"No se pudo obtener la letra"
        lines.isEmpty()->"Sin letra disponible"
        timed->"Letra sincronizada"
        busy->"Buscando sincronización…"
        else->"Letra sin sincronizar"
    }
    Column(Modifier.fillMaxWidth().padding(vertical=12.dp).clip(RoundedCornerShape(18.dp)).background(Wine.copy(alpha=.9f)).clickable{full=true}.padding(18.dp)){
        Row(verticalAlignment=Alignment.CenterVertically){
            Label(status,16,Ink,true,2,Modifier.weight(1f))
            translateButton()
            if(lines.isNotEmpty())TextButton(onClick={full=true}){Label("Ampliar",13,Ink,true)}
        }
        if(note.isNotBlank())Label(note,12,Dim,lines=3)
        if(busy)LinearProgressIndicator(Modifier.fillMaxWidth(),color=Red,trackColor=Night)
        
        val first=(current-1).coerceIn(0,(lines.size-4).coerceAtLeast(0))
        lines.subList(first,minOf(first+4,lines.size)).forEachIndexed{i,line->
            val lit=timed&&i+first==current
            Label(line.words,18,if(lit)Color(0xffffbbcd) else if(timed)Dim else Ink,lit||!timed,5,Modifier.padding(vertical=6.dp))
            if(dual)translation.getOrNull(first+i)?.takeIf{it.isNotBlank()}?.let{Label(it,14,Dim,lines=6)}
        }
        if(sourceMessage.isNotBlank())Label(sourceMessage,12,Dim,lines=3)
        Row(verticalAlignment=Alignment.CenterVertically){
            TextButton(onClick={selectLyrics=true},modifier=Modifier.weight(1f)){Label(provider.ifBlank{"Elegir fuente"},13,Ink,lines=2)}
            if(!busy)TextButton(onClick={retry++}){Label("Volver a buscar",13,Color(0xffffacc1))}
        }
    }
    if(full)androidx.compose.ui.window.Dialog(onDismissRequest={full=false},properties=androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth=false)){
        Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Wine,Night))).systemBarsPadding().padding(horizontal=18.dp)){
            Row(verticalAlignment=Alignment.CenterVertically){
                Caption(track,Modifier.weight(1f))
                translateButton()
                lines.getOrNull(current.coerceAtLeast(0))?.let{v->Key(R.drawable.share,"Compartir verso"){shareVerse(v.words)}}
                Key(R.drawable.close,"Cerrar letra"){full=false}
            }
            if(note.isNotBlank())Label(note,13,Dim,lines=3)
            val scroll=key(track.id){rememberLazyListState()}
            var follow by remember(track.id){mutableStateOf(true)}
            val dragging by scroll.interactionSource.collectIsDraggedAsState()
            LaunchedEffect(dragging){if(dragging)follow=false}
            Row(verticalAlignment=Alignment.CenterVertically){
                Label(status,13,Dim,mod=Modifier.weight(1f))
                if(timed)TextButton(onClick={follow=!follow}){Label(if(follow)"Pausar seguimiento" else "Seguir letra",13,Ink)}
            }
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                Label(provider,12,Dim,mod=Modifier.weight(1f))
                if(timed)TextButton(onClick={adjust=!adjust}){Label("Ajustar",12,Ink)}
                for(step in listOf(-2,2))TextButton(onClick={font=(font+step).coerceIn(18,32);prefs.edit().putInt("verseSize",font).apply()}){
                    Label(if(step<0)"A−" else "A+",15,Ink,true)
                }
            }
            if(timed&&adjust)Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween){
                for(step in listOf(-250,0,250))TextButton(onClick={shift=if(step==0)0 else (shift+step).coerceIn(-10000,10000);prefs.edit().putInt("sync_"+track.id,shift).apply()}){
                    Label(when(step){0->"$shift ms · Reset";250->"+250";else->"−250"},13,Ink)
                }
            }
            if(lines.isEmpty()&&!busy)TextButton(onClick={retry++}){Label("Reintentar",14,Ink)}
            LazyColumn(Modifier.weight(1f).fillMaxWidth(),state=scroll,contentPadding=PaddingValues(vertical=24.dp)){
                itemsIndexed(lines){i,line->
                    val lit=timed&&i==current
                    val color by animateColorAsState(if(lit)Color.White else if(timed)Color(0xffc9afba) else Ink,label="verso")
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if(lit)Wine else Color.Transparent)
                        .clickable(enabled=timed){pc.seekTo((line.at-shift).coerceAtLeast(0));follow=true}.padding(vertical=12.dp,horizontal=8.dp),
                        verticalAlignment=Alignment.CenterVertically){
                        Column(Modifier.weight(1f)){
                            if(lit&&line.pieces.isNotEmpty()){
                                val progress by pc.progressState.collectAsState()
                                val sec=(progress.position+shift)/1000.0
                                val words=buildAnnotatedString{
                                    var end=0
                                    for(w in line.pieces){
                                        val start=line.words.indexOf(w.text,end,true)
                                        if(start<0)continue
                                        append(line.words.substring(end,start));end=start+w.text.length
                                        withStyle(SpanStyle(color=if(sec in w.startTime..w.endTime)Color(0xffff89a5) else if(sec>w.endTime)Ink else Dim)){append(line.words.substring(start,end))}
                                    }
                                    append(line.words.substring(end))
                                }
                                Text(words,fontSize=font.sp,fontFamily=Face,fontWeight=FontWeight.Bold,color=Ink,lineHeight=(font*1.3).sp)
                            }else Label(line.words,font,color,lit||!timed,Int.MAX_VALUE)
                            if(dual)translation.getOrNull(i)?.takeIf{it.isNotBlank()}?.let{Label(it,font-4,if(lit)Color(0xffffbace) else Dim,lines=Int.MAX_VALUE)}
                            if(!timed)TextButton(onClick={shareVerse(line.words)}){Label("Compartir",12,Dim)}
                        }
                    }
                }
            }
            LaunchedEffect(current,follow,font,scroll){if(follow&&current>=0)scroll.animateScrollToItem(current,-scroll.layoutInfo.viewportSize.height/3)}
            WaveProgress(pc)
            val playing by pc.isPlaying.collectAsState()
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly){
                Key(R.drawable.skip_previous,"Anterior"){pc.skipToPreviousSong()}
                Key(if(playing)R.drawable.pause else R.drawable.play,if(playing)"Pausar" else "Reproducir"){pc.togglePlayPause()}
                Key(R.drawable.skip_next,"Siguiente"){pc.seekToNext()}
            }
        }
    }
}


@Composable private fun ArtLoop(track:MediaMetadata,playing:Boolean,mod:Modifier){
    val context=LocalContext.current
    val life=LocalLifecycleOwner.current.lifecycle
    var url by remember(track.id){mutableStateOf<String?>(null)}
    var visible by remember{mutableStateOf(false)}
    LaunchedEffect(track.id,life){
        life.repeatOnLifecycle(Lifecycle.State.RESUMED){
            visible=true
            try{
                if(url==null){
                    delay(450)
                    url=withContext(Dispatchers.IO){runCatching{
                        findCanvasCached(context,track.id,track.title,track.artists.firstOrNull()?.name.orEmpty(),track.duration)?.preferredAnimationUrl
                    }.getOrNull()}
                }
                awaitCancellation()
            }finally{visible=false}
        }
    }
    if(visible&&url!=null)key(track.id,url){
        var ready by remember{mutableStateOf(false)}
        CanvasArtworkPlayer(url,null,playing,mod.graphicsLayer{alpha=if(ready)1f else 0f},onReadyChange={ready=it})
    }
}
// Provider sections retain their identity, initial preview and continuation independently.
private data class CatalogRoute(val artist:Boolean,val id:String?,val name:String,val thumb:String?,val remote:Boolean,val sectionKey:String?=null)
private data class CatalogAlbum(val id:String,val title:String,val thumb:String?,val subtitle:String,val remote:Boolean)
private data class CatalogSection(
    val key:String,val title:String,val songs:List<MediaMetadata> = emptyList(),
    val albums:List<CatalogAlbum> = emptyList(),val endpoint:com.music.innertube.models.BrowseEndpoint?=null,
    val continuation:String?=null,val loadedFull:Boolean=false,val seen:Set<String> = emptySet()
){
    val hasNext get()=(!loadedFull&&endpoint!=null)||!continuation.isNullOrBlank()
    val hasMore get()=hasNext||albums.size>6||songs.size>5
}
private data class CatalogData(
    val title:String,val thumb:String?,val subtitle:String="",val songs:List<MediaMetadata> = emptyList(),
    val sections:List<CatalogSection> = emptyList(),val artists:List<MediaMetadata.Artist> = emptyList()
)
private fun com.music.innertube.models.AlbumItem.catalogAlbum()=CatalogAlbum(browseId,title,thumbnail,year?.toString().orEmpty(),true)
private fun MediaMetadata.matchesArtist(route:CatalogRoute)=artists.any{
    if(!route.id.isNullOrBlank()&&!it.id.isNullOrBlank())it.id==route.id else it.name.trim().equals(route.name.trim(),true)
}
private fun MediaMetadata.catalogAlbum()=album?.takeIf{it.id.isNotBlank()&&it.title.isNotBlank()}?.let{
    CatalogAlbum(it.id,it.title,thumbnailUrl,"",localUri==null)
}
private fun List<com.music.innertube.models.YTItem>.catalogSongs(hideExplicit:Boolean)=filterIsInstance<SongItem>()
    .filterNot{hideExplicit&&it.explicit}.map{it.toMediaMetadata()}.distinctBy{it.id}
private fun List<com.music.innertube.models.YTItem>.catalogAlbums(hideExplicit:Boolean)=filterIsInstance<com.music.innertube.models.AlbumItem>()
    .filterNot{hideExplicit&&it.explicit}.map{it.catalogAlbum()}.distinctBy{it.id}
private suspend fun fetchCatalog(route:CatalogRoute,hideExplicit:Boolean):CatalogData {
    if(route.artist){
        val id=route.id?.takeIf{it.isNotBlank()}?:run{
            val exact=YouTube.search(route.name,YouTube.SearchFilter.FILTER_ARTIST).getOrThrow().items
                .filterIsInstance<com.music.innertube.models.ArtistItem>().filter{it.title.trim().equals(route.name.trim(),true)}.distinctBy{it.id}
            require(exact.size==1){"No se pudo identificar el artista sin ambigüedad"}
            exact.single().id
        }
        val page=YouTube.artist(id).getOrThrow()
        val sections=page.sections.mapIndexedNotNull{i,s->
            val songs=s.items.catalogSongs(hideExplicit)
            val albums=s.items.catalogAlbums(hideExplicit)
            if(songs.isEmpty()&&albums.isEmpty())return@mapIndexedNotNull null
            CatalogSection("section-"+i,s.title.ifBlank{if(albums.isNotEmpty())"Álbumes" else "Canciones"},songs,albums,s.moreEndpoint)
        }
        return CatalogData(page.artist.title,page.artist.thumbnail,page.monthlyListenerCount.orEmpty(),sections=sections)
    }
    val page=YouTube.album(requireNotNull(route.id)).getOrThrow()
    return CatalogData(page.album.title,page.album.thumbnail,page.album.year?.toString().orEmpty(),
        page.songs.catalogSongs(hideExplicit),
        artists=page.album.artists.orEmpty().map{MediaMetadata.Artist(it.id,it.name)})
}
// Use the already decoded portrait, not a second network request for color extraction.
private fun catalogTint(image:coil3.Image):Color{
    val bitmap=image.toBitmap()
    val bins=IntArray(24);val hsv=FloatArray(3)
    for(x in 0 until bitmap.width step (bitmap.width/32).coerceAtLeast(1))
        for(y in 0 until bitmap.height step (bitmap.height/32).coerceAtLeast(1)){
            android.graphics.Color.colorToHSV(bitmap.getPixel(x,y),hsv)
            if(hsv[1]>.30f&&hsv[2]>.16f)bins[(hsv[0]/15).toInt()%24]+=(hsv[1]*5).toInt().coerceAtLeast(1)
        }
    val best=bins.indices.maxByOrNull{bins[it]}?:0
    return if(bins[best]<8)Action4 else Color(android.graphics.Color.HSVToColor(floatArrayOf(best*15f+7f,.68f,.83f)))
}
@Composable private fun CatalogHeader(route:CatalogRoute,data:CatalogData?,tracks:List<MediaMetadata>,back:()->Unit,play:()->Unit){
    if(route.artist){
        val context=LocalContext.current
        val url=data?.thumb?:route.thumb
        var portrait by remember(url){mutableStateOf<coil3.Image?>(null)}
        val request=remember(url,context){coil3.request.ImageRequest.Builder(context).data(url).allowHardware(false).build()}
        val tint by produceState(Action4,portrait){
            value=portrait?.let{image->withContext(Dispatchers.Default){runCatching{catalogTint(image)}.getOrDefault(Action4)}}?:Action4
        }
        val glow by androidx.compose.animation.animateColorAsState(tint,label="Artista")
        BoxWithConstraints(Modifier.fillMaxWidth()){
            val heroHeight=(maxWidth*.84f).coerceIn(300.dp,420.dp)
            Box(Modifier.fillMaxWidth().height(heroHeight).background(Night)){
                Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(lerp(Night,glow,.34f),Night)))){
                    if(!url.isNullOrBlank())AsyncImage(request,null,contentScale=ContentScale.Crop,
                        modifier=Modifier.matchParentSize(),alignment=Alignment.Center,onSuccess={portrait=it.result.image})
                    // Continuous image-to-background blend, with a restrained accent from this artist.
                    Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                        0f to Color.Black.copy(alpha=.18f),.32f to Color.Transparent,.54f to glow.copy(alpha=.10f),
                        .76f to Night.copy(alpha=.72f),.92f to Night,1f to Night)))
                }
                Box(Modifier.align(Alignment.TopStart).padding(16.dp).size(48.dp).clip(CircleShape).background(Night.copy(alpha=.63f)),contentAlignment=Alignment.Center){
                    Key(R.drawable.arrow_back,"Volver",Ink,back)
                }
                Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal=24.dp,vertical=8.dp),
                    horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(6.dp)){
                    Text(data?.title?:route.name,fontSize=34.sp,lineHeight=38.sp,color=Ink,fontFamily=Face,fontWeight=FontWeight.Bold,
                        maxLines=2,overflow=TextOverflow.Ellipsis,textAlign=androidx.compose.ui.text.style.TextAlign.Center)
                    data?.subtitle?.takeIf{it.isNotBlank()}?.let{Label(it,13,Dim,lines=2)}
                    Box(Modifier.size(84.dp).background(Brush.radialGradient(listOf(glow.copy(alpha=.46f),Color.Transparent)),CircleShape),
                        contentAlignment=Alignment.Center){
                        IconButton(onClick=play,enabled=tracks.isNotEmpty(),modifier=Modifier.size(62.dp).clip(CircleShape)
                            .background(if(tracks.isNotEmpty())glow else Surface4).border(2.dp,Ink.copy(alpha=.12f),CircleShape)){
                            Glyph(R.drawable.play,"Reproducir artista",if(tracks.isNotEmpty()&&glow.luminance()>.40f)Night else Ink,29)
                        }
                    }
                }
            }
        }
    }else{
        Column(Modifier.fillMaxWidth(),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(12.dp)){
            Row(Modifier.fillMaxWidth().padding(horizontal=8.dp),verticalAlignment=Alignment.CenterVertically){Key(R.drawable.arrow_back,"Volver",Ink,back);Label("Álbum",15,Dim,true)}
            Art(data?.thumb?:route.thumb,Modifier.size(182.dp))
            Label(data?.title?:route.name,27,Ink,true,3)
            if(!data?.subtitle.isNullOrBlank())Label(data?.subtitle.orEmpty(),13,Dim)
            if(tracks.isNotEmpty())Pill("Reproducir álbum",R.drawable.play,play)
        }
    }
}
@Composable private fun CatalogAlbumCard(a:CatalogAlbum,mod:Modifier=Modifier,onAlbum:(CatalogAlbum)->Unit){
    Column(mod.clip(RoundedCornerShape(13.dp)).clickable(onClickLabel="Abrir álbum"){onAlbum(a)},verticalArrangement=Arrangement.spacedBy(5.dp)){
        Art(a.thumb,Modifier.fillMaxWidth().aspectRatio(1f))
        Text(a.title,fontSize=13.sp,lineHeight=17.sp,color=Ink,fontFamily=Face,fontWeight=FontWeight.Bold,maxLines=2,minLines=2,overflow=TextOverflow.Ellipsis)
        if(a.subtitle.isNotBlank())Label(a.subtitle,11,Dim)
    }
}
@Composable private fun CatalogTrackRow(t:MediaMetadata,index:Int,currentId:String?,downloads:Map<String,Download>,
    onPlay:()->Unit,onDownload:(MediaMetadata)->Unit,onProgress:()->Unit,onAdd:(MediaMetadata)->Unit){
    Row(Modifier.fillMaxWidth().padding(horizontal=16.dp).clip(RoundedCornerShape(12.dp)).clickable{onPlay()},verticalAlignment=Alignment.CenterVertically){
        Art(t.thumbnailUrl,Modifier.size(52.dp),index)
        Column(Modifier.weight(1f).padding(horizontal=10.dp)){Caption(t)}
        if(currentId==t.id)Glyph(R.drawable.graphic_eq,"Actual",Red,16)
        Row(horizontalArrangement=Arrangement.spacedBy(7.dp),verticalAlignment=Alignment.CenterVertically){
            if(t.localUri==null)DownloadKey(downloads[t.id],{onDownload(t)},onProgress)
            WaveActionKey(R.drawable.playlist_add,"Agregar a playlist o cola"){onAdd(t)}
        }
    }
}
@OptIn(ExperimentalLayoutApi::class)
@Composable private fun CatalogScreen(
    route:CatalogRoute,library:List<MediaMetadata>,cache:MutableMap<CatalogRoute,CatalogData>,
    allowRemote:Boolean,hideExplicit:Boolean,currentId:String?,downloads:Map<String,Download>,
    onBack:()->Unit,onPlay:(List<MediaMetadata>,Int)->Unit,onAlbum:(CatalogAlbum)->Unit,onSection:(String)->Unit,
    onArtist:(MediaMetadata.Artist,String?,Boolean)->Unit,onDownload:(MediaMetadata)->Unit,onProgress:()->Unit,
    onAdd:(MediaMetadata)->Unit,listState:LazyListState,mod:Modifier=Modifier,
){
    val db=LocalDatabase.current
    val scope=rememberCoroutineScope()
    val root=remember(route){route.copy(sectionKey=null)}
    val localRows by remember(db,root){
        val id=root.id
        if(id.isNullOrBlank())kotlinx.coroutines.flow.flowOf(emptyList<com.mochyy.mochymusic.db.entities.Song>())
        else if(root.artist)db.artistSongsByNameAsc(id) else db.albumSongs(id)
    }.collectAsState(initial=emptyList())
    val localSongs=remember(localRows,library,root,hideExplicit,allowRemote){
        (localRows.map{it.toMediaMetadata()}+library.filter{if(root.artist)it.matchesArtist(root) else it.album?.id==root.id})
            .filter{(!hideExplicit||!it.explicit)&&(allowRemote||it.localUri!=null)}.distinctBy{it.id}
    }
    var data by remember(root,hideExplicit,allowRemote){mutableStateOf(cache[root])}
    var busy by remember(root){mutableStateOf(false)}
    var retry by remember(root){mutableIntStateOf(0)}
    var failed by remember(root){mutableStateOf(false)}
    var paging by remember(route){mutableStateOf(false)}
    var pageError by remember(route){mutableStateOf(false)}
    LaunchedEffect(root,retry,allowRemote,hideExplicit){
        if(!root.remote||!allowRemote||data!=null)return@LaunchedEffect
        busy=true;failed=false
        try{
            val found=withTimeoutOrNull(15000L){withContext(Dispatchers.IO){
                try{fetchCatalog(root,hideExplicit)}catch(e:CancellationException){throw e}catch(e:Exception){null}
            }}
            ensureActive()
            if(found==null)failed=true else{
                data=found;cache[root]=found
                if(cache.size>12)cache.remove(cache.keys.first())
            }
        }finally{busy=false}
    }
    val catalogSections=remember(data,localSongs,root){
        val provided=data?.sections.orEmpty()
        val existingAlbums=provided.flatMap{it.albums}.map{it.id}.toSet()
        val localAlbums=localSongs.mapNotNull{it.catalogAlbum()}.distinctBy{it.id}.filterNot{it.id in existingAlbums}
        buildList{
            addAll(provided)
            if(root.artist&&localAlbums.isNotEmpty())add(CatalogSection("local-releases","Álbumes de tu biblioteca",albums=localAlbums))
            if(root.artist&&localSongs.isNotEmpty()&&provided.none{it.title.contains("biblioteca",true)||it.title.contains("library",true)})
                add(CatalogSection("local-tracks","De tu biblioteca",songs=localSongs))
        }
    }
    val selected=catalogSections.firstOrNull{it.key==route.sectionKey}
    fun loadSection(m:CatalogSection){
        if(paging||!allowRemote||!m.hasNext)return
        paging=true;pageError=false
        scope.launch{
            try{
                val result=withTimeoutOrNull(15000L){withContext(Dispatchers.IO){
                    try{
                        if(m.continuation!=null){val p=YouTube.artistItemsContinuation(m.continuation).getOrThrow();p.items to p.continuation}
                        else{val p=YouTube.artistItems(requireNotNull(m.endpoint)).getOrThrow();p.items to p.continuation}
                    }catch(e:CancellationException){throw e}catch(e:Exception){null}
                }}
                ensureActive()
                val old=data?:return@launch
                if(result==null){pageError=true;return@launch}
                val (items,next)=result
                val songs=items.catalogSongs(hideExplicit)
                val albums=items.catalogAlbums(hideExplicit)
                val seen=m.seen+listOfNotNull(m.continuation)
                val updatedSection=m.copy(
                    songs=(if(m.loadedFull)m.songs+songs else songs+m.songs).distinctBy{it.id},
                    albums=(if(m.loadedFull)m.albums+albums else albums+m.albums).distinctBy{it.id},
                    loadedFull=true,continuation=next?.takeIf{it.isNotBlank()&&it !in seen},seen=seen)
                val updated=old.copy(sections=old.sections.map{if(it.key==m.key)updatedSection else it})
                data=updated;cache[root]=updated
            }finally{paging=false}
        }
    }
    LaunchedEffect(selected?.key){selected?.takeIf{!it.loadedFull&&it.endpoint!=null}?.let{loadSection(it)}}
    val tracks=remember(data,localSongs,root){
        if(root.artist)(data?.sections.orEmpty().firstOrNull{it.songs.isNotEmpty()}?.songs.orEmpty()+localSongs).distinctBy{it.id}
        else(data?.songs.orEmpty()+localSongs).distinctBy{it.id}
    }
    BoxWithConstraints(mod.fillMaxWidth()){
        val columns=(maxWidth.value/148).toInt().coerceIn(2,5)
        LazyColumn(Modifier.fillMaxSize(),state=listState,contentPadding=PaddingValues(bottom=28.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
            if(route.sectionKey==null){
                item{CatalogHeader(root,data,tracks,onBack){onPlay(tracks,0)}}
                if(!root.artist&&data?.artists.orEmpty().isNotEmpty())item{
                    FlowRow(Modifier.padding(horizontal=16.dp),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
                        data?.artists.orEmpty().forEach{a->TextButton(onClick={onArtist(a,if(root.remote)null else data?.thumb,root.remote)}){Label(a.name,14,Red,true,2)}}
                    }
                }
            }else item{
                Column(Modifier.fillMaxWidth().background(Panel).padding(horizontal=8.dp,vertical=10.dp)){
                    Row(verticalAlignment=Alignment.CenterVertically){
                        Key(R.drawable.arrow_back,"Volver",Ink,onBack)
                        Column(Modifier.weight(1f).padding(end=12.dp)){
                            Label(selected?.title?: "Catálogo",21,Ink,true,2)
                            Label(data?.title?:root.name,13,Dim,lines=2)
                        }
                    }
                }
            }
            if(busy)item{LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal=16.dp),color=Red,trackColor=Wine)}
            if(failed)item{
                Row(Modifier.padding(horizontal=16.dp),verticalAlignment=Alignment.CenterVertically){
                    Label("No se pudo cargar el catálogo en línea. Se muestran los temas disponibles localmente.",13,Dim,lines=4,mod=Modifier.weight(1f))
                    TextButton(onClick={retry++}){Label("Reintentar",13,Red,true)}
                }
            }
            if(root.artist&&route.sectionKey==null){
                catalogSections.forEach{s->
                    item(key="head-"+s.key){
                        Row(Modifier.fillMaxWidth().padding(start=16.dp,end=8.dp,top=6.dp),verticalAlignment=Alignment.CenterVertically){
                            Label(s.title,20,Ink,true,2,Modifier.weight(1f))
                            if(s.hasMore)TextButton(onClick={onSection(s.key)}){
                                Label("Ver todo",13,Red,true);Glyph(R.drawable.arrow_forward,"Ver "+s.title,Red,16)
                            }
                        }
                    }
                    if(s.albums.isNotEmpty())item(key="rail-"+s.key){
                        LazyRow(contentPadding=PaddingValues(horizontal=16.dp),horizontalArrangement=Arrangement.spacedBy(12.dp)){
                            items(s.albums.take(6),key={it.id}){a->CatalogAlbumCard(a,Modifier.width(132.dp),onAlbum)}
                        }
                    }
                    itemsIndexed(s.songs.take(5),key={_,t->s.key+"-"+t.id}){i,t->
                        CatalogTrackRow(t,i,currentId,downloads,{onPlay(s.songs,i)},onDownload,onProgress,onAdd)
                    }
                }
                if(catalogSections.isEmpty()&&!busy)item{Label("No hay contenido disponible de este artista.",13,Dim,mod=Modifier.padding(horizontal=16.dp))}
            }else if(root.artist&&route.sectionKey!=null){
                if(selected!=null){
                    itemsIndexed(selected.albums.chunked(columns),key={i,_->"grid-"+i}){_,row->
                        Row(Modifier.fillMaxWidth().padding(horizontal=16.dp),horizontalArrangement=Arrangement.spacedBy(12.dp)){
                            row.forEach{a->CatalogAlbumCard(a,Modifier.weight(1f),onAlbum)}
                            repeat(columns-row.size){Spacer(Modifier.weight(1f))}
                        }
                    }
                    itemsIndexed(selected.songs,key={_,t->t.id}){i,t->
                        CatalogTrackRow(t,i,currentId,downloads,{onPlay(selected.songs,i)},onDownload,onProgress,onAdd)
                    }
                    if(paging)item{Row(Modifier.fillMaxWidth().padding(12.dp),horizontalArrangement=Arrangement.Center){CircularProgressIndicator(Modifier.size(24.dp),color=Red,strokeWidth=2.dp)}}
                    else if(selected.hasNext)item{
                        Box(Modifier.fillMaxWidth().padding(16.dp),contentAlignment=Alignment.Center){
                            TextButton(onClick={loadSection(selected)}){Label(if(pageError)"Reintentar carga" else "Cargar más",14,Red,true)}
                        }
                    }
                    if(selected.albums.isEmpty()&&selected.songs.isEmpty()&&!paging)item{Label("Esta sección no tiene resultados disponibles.",13,Dim,mod=Modifier.padding(16.dp))}
                }else if(!busy)item{Label("Esta sección ya no está disponible. Volvé a la ficha del artista.",13,Dim,lines=3,mod=Modifier.padding(16.dp))}
            }else{
                item{Label("Lista de canciones",20,Ink,true,mod=Modifier.padding(horizontal=16.dp))}
                if(tracks.isEmpty()&&!busy)item{Label("No hay canciones vinculadas en el catálogo disponible.",13,Dim,lines=3,mod=Modifier.padding(horizontal=16.dp))}
                itemsIndexed(tracks,key={_,t->t.id}){i,t->CatalogTrackRow(t,i,currentId,downloads,{onPlay(tracks,i)},onDownload,onProgress,onAdd)}
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class,ExperimentalLayoutApi::class)
@Composable fun WitchMusic(nav:NavHostController){
    val pc=LocalPlayerConnection.current
    if(pc==null){
        Box(Modifier.fillMaxSize().background(Night),contentAlignment=Alignment.Center){CircularProgressIndicator(color=Red)}
        return
    }
    val context=LocalContext.current
    val db=LocalDatabase.current
    val scope=rememberCoroutineScope()
    val overlay=LocalZoomOutOverlayState.current

    val signed=rememberYouTubeSignedIn()
    val name by rememberPreference(AccountNameKey,"")
    val photo by rememberPreference(ProfilePicUriKey,"")
    val hideExplicit by rememberPreference(HideExplicitKey,false)
    val now by pc.mediaMetadata.collectAsState()
    val song by pc.currentSong.collectAsState(initial=null)
    val playing by pc.isPlaying.collectAsState()
    val state by pc.playbackState.collectAsState()
    val error by pc.error.collectAsState()
    val recent by remember(db){db.recentlyPlayedSongs(18)}.collectAsState(initial=emptyList())
    val recentRaw by rememberPreference(WitchRecents.key(context),"")
    val recentIds=remember(recentRaw){WitchRecents.decode(recentRaw)}
    val liveRecent by remember(db,recentIds){db.songsByIds(recentIds)}.collectAsState(initial=emptyList())
    val likes by remember(db){db.likedSongsByCreateDateAsc()}.collectAsState(initial=emptyList())
    val saved by remember(db){db.songsByCreateDateAsc()}.collectAsState(initial=emptyList())
    val local by remember(db){db.localSongsByNameAsc()}.collectAsState(initial=emptyList())
    val offline by remember(db){db.downloadedSongsByCreateDateAsc()}.collectAsState(initial=emptyList())
    val manager=LocalDownloadUtil.current
    val downloads by manager.downloads.collectAsState()
    val sync=LocalSyncUtils.current
    val syncState by sync.syncState.collectAsState()
    val lifecycle=LocalLifecycleOwner.current.lifecycle
    val lists by remember(db){db.playlistsByNameAsc()}.collectAsState(initial=emptyList())
    var listId by rememberSaveable{mutableStateOf("")}
    val members by key(listId){remember(db,listId){db.playlistSongs(listId)}.collectAsState(initial=emptyList())}
    val room=remember(pc){WaveRoom(pc,scope)}
    DisposableEffect(room){onDispose{room.close()}}
    val preferences=remember(context,name){context.getSharedPreferences("wave_ui",0)}
    val email by rememberPreference(AccountEmailKey,"")
    val syncKey="follow:"+email.ifBlank{name}
    var follow by remember(syncKey){mutableStateOf(preferences.getBoolean(syncKey,true))}
    var revision by remember{mutableIntStateOf(0)}
    val looks=remember(lists,revision){lists.associate{it.id to readLook(preferences,it.id)}}
    val shelf=remember(lists,looks){lists.sortedByDescending{looks[it.id]?.pin==true}}
    val library=remember(saved,local,likes,offline){(saved.asReversed()+local+likes.asReversed()+offline).distinctBy{it.id}.map{it.toMediaMetadata()}}
    val history=remember(recent,recentIds,liveRecent){
        val byId=liveRecent.associateBy{it.id}
        (recentIds.mapNotNull{byId[it]}+recent).distinctBy{it.id}.map{it.toMediaMetadata()}
    }
    val track=now
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var mode by rememberSaveable { mutableIntStateOf(4) }
    var draft by rememberSaveable{mutableStateOf("")}
    var adding by remember{mutableStateOf<MediaMetadata?>(null)}
    var working by remember{mutableStateOf(false)}
    var showLyrics by rememberSaveable{mutableStateOf(preferences.getBoolean("showLyrics",true))}
    var canvas by rememberSaveable{mutableStateOf(preferences.getBoolean("motion",true))}
    var syncing by rememberSaveable{mutableStateOf(false)}
    val moods=remember{linkedMapOf("Chill" to "chill relax","Energía" to "workout energy","Estudio" to "lofi focus","Fiesta" to "fiesta latina","Romance" to "románticas","Nostalgia" to "nostalgia 2000","Noche" to "late night")}
    var mood by rememberSaveable{mutableStateOf("Chill")}
    var radioRetry by remember{mutableIntStateOf(0)}
    var radioLoading by remember{mutableStateOf(false)}
    var loadingList by remember{mutableStateOf("")}
    var pickIndex by rememberSaveable{mutableIntStateOf(0)}
    val pending=downloads.values.filter{it.isPending()}
    var expanded by rememberSaveable { mutableStateOf(false) }
    var source by rememberSaveable { mutableIntStateOf(0) }
    val catalogStack=remember{mutableStateListOf<CatalogRoute>()}
    val catalogRoute=catalogStack.lastOrNull()
    val catalogListStates=remember{LinkedHashMap<CatalogRoute,LazyListState>()}
    val catalogCache=remember(signed,source,hideExplicit){LinkedHashMap<CatalogRoute,CatalogData>()}
    fun openCatalog(route:CatalogRoute){
        if(catalogStack.lastOrNull()!=route){if(catalogStack.size>=12){catalogListStates.remove(catalogStack.removeAt(0))};catalogStack.add(route)}
        expanded=false
    }
    fun backCatalog(){if(catalogStack.isNotEmpty()){val removed=catalogStack.removeAt(catalogStack.lastIndex);if(removed !in catalogStack)catalogListStates.remove(removed)}}
    fun openAlbum(a:CatalogAlbum){openCatalog(CatalogRoute(false,a.id,a.title,a.thumb,a.remote))}
    fun openArtist(a:MediaMetadata.Artist,thumb:String?,remote:Boolean){
        if(a.name.isNotBlank())openCatalog(CatalogRoute(true,a.id,a.name,thumb,remote))
    }
    var sheet by remember {mutableStateOf("")}
    var accountTrail by remember{mutableStateOf<List<String>>(emptyList())}
    fun accountRoot(page:String){accountTrail=emptyList();sheet=page}
    fun accountForward(page:String){
        if(sheet!=page){
            val previous=accountTrail.indexOf(page)
            accountTrail=if(previous>=0)accountTrail.take(previous) else if(sheet in accountPages)(accountTrail+sheet).takeLast(12) else emptyList()
            sheet=page
        }
    }
    fun accountBack(){sheet=accountTrail.lastOrNull().orEmpty();accountTrail=accountTrail.dropLast(1)}
    val accountFocus=androidx.compose.ui.platform.LocalFocusManager.current
    LaunchedEffect(sheet){
        if(sheet !in accountPages)accountTrail=emptyList() else accountFocus.clearFocus()
    }

    var query by rememberSaveable {mutableStateOf("")}
    var refresh by remember {mutableIntStateOf(0)}
    var loading by remember {mutableStateOf(false)}
    var looking by remember {mutableStateOf(false)}
    var matches by remember {mutableStateOf<List<MediaMetadata>>(emptyList())}
    var failed by remember {mutableStateOf(false)}
    var importing by remember {mutableStateOf(false)}

    var online by remember(signed,source,refresh,hideExplicit){mutableStateOf<List<MediaMetadata>>(emptyList())}
    var publicLists by remember(signed,source,refresh){mutableStateOf<List<PlaylistItem>>(emptyList())}
    var homeLoaded by remember(signed,source,refresh,hideExplicit){mutableStateOf(false)}
    var playlistsLoaded by remember(signed,source,refresh){mutableStateOf(false)}
    var playbackPick by remember{mutableLongStateOf(0L)}
    var backgroundReady by remember{mutableStateOf(false)}
    // Optional queries wait for playback to be ready and a short quiet window.
    LaunchedEffect(state,playbackPick){
        backgroundReady=false
        if(state!=Player.STATE_BUFFERING){delay(1400L);backgroundReady=true}
    }
    var extrasReady by remember(track?.id){mutableStateOf(false)}
    LaunchedEffect(track?.id,backgroundReady){
        if(backgroundReady){extrasReady=true}
    }
    val searchCache=remember(signed,name,source,refresh,hideExplicit){LinkedHashMap<String,List<MediaMetadata>>(16,0.75f,true)}
    val moodCache=remember(signed,source,refresh,hideExplicit){mutableStateMapOf<String,List<PlaylistItem>>()}
    val songCache=remember(signed,source,refresh,hideExplicit){mutableStateMapOf<String,List<MediaMetadata>>()}
    var avatar by remember(signed,name,source){mutableStateOf<String?>(null)}
    LaunchedEffect(signed,name,source,backgroundReady){
        if(backgroundReady&&signed&&source!=1&&avatar==null) avatar=withTimeoutOrNull(8000L){withContext(Dispatchers.IO){YouTube.accountInfo().getOrNull()?.thumbnailUrl}}
    }
    val listState=rememberLazyListState()
    fun message(text:String){Toast.makeText(context,text,Toast.LENGTH_SHORT).show()}
    val backupLists=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")){uri->
        if(uri!=null)scope.launch{
            val ok=withContext(Dispatchers.IO){runCatching{
                val data=org.json.JSONArray()
                for(p in lists){
                    val songs=org.json.JSONArray()
                    for(row in db.playlistSongs(p.id).first()){
                        val t=row.song.toMediaMetadata()
                        if(t.localUri==null&&t.id.matches(Regex("[a-zA-Z0-9_-]{11}")))
                            songs.put(org.json.JSONObject().put("id",t.id).put("title",t.title).put("artist",t.byline).put("seconds",t.duration))
                    }
                    data.put(org.json.JSONObject().put("name",p.playlist.name).put("songs",songs))
                }
                requireNotNull(context.contentResolver.openOutputStream(uri)).bufferedWriter().use{it.write(org.json.JSONObject().put("wave",1).put("lists",data).toString())}
            }.isSuccess}
            message(if(ok)"Copia de playlists guardada" else "No se pudo guardar la copia.")
        }
    }
    val restoreLists=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        if(uri!=null)scope.launch{
            val count=withContext(Dispatchers.IO){runCatching{
                val raw=requireNotNull(context.contentResolver.openInputStream(uri)).bufferedReader().use{reader->
                    val buf=CharArray(8192)
                    val result=StringBuilder()
                    while(true){
                        val n=reader.read(buf)
                        if(n<0)break
                        require(result.length+n<=16000000)
                        result.append(buf,0,n)
                    }
                    result.toString()
                }
                val root=org.json.JSONObject(raw)
                require(root.getInt("wave")==1)
                val data=root.getJSONArray("lists")
                require(data.length()<=2000)
                db.withTransaction{
                    for(i in 0 until data.length()){
                        val item=data.getJSONObject(i)
                        val p=PlaylistEntity(name=item.getString("name").take(120)+" · Copia",isLocal=true,bookmarkedAt=LocalDateTime.now())
                        insert(p)
                        val songs=item.getJSONArray("songs")
                        for(j in 0 until songs.length()){
                            val o=songs.getJSONObject(j)
                            val id=o.getString("id")
                            require(id.matches(Regex("[a-zA-Z0-9_-]{11}")))
                            insert(MediaMetadata(id,o.getString("title").take(500),listOf(MediaMetadata.Artist(null,o.optString("artist").take(500))),o.optInt("seconds",-1),"https://i.ytimg.com/vi/"+id+"/hqdefault.jpg"))
                            insert(PlaylistSongMap(playlistId=p.id,songId=id,position=j))
                        }
                    }
                }
                data.length()
            }.getOrNull()}
            message(if(count==null)"No se pudo importar la copia." else "Playlists locales restauradas · "+count)
        }
    }
    fun change(i:Int){
        tab=i;sheet="";expanded=false;catalogStack.clear();catalogListStates.clear()
        scope.launch{listState.scrollToItem(0)}
    }
    fun runPlayer(block:()->Unit){runCatching(block).onFailure{message("No se pudo iniciar la reproducción.")}}
    fun start(items:List<MediaMetadata>,index:Int=0,radio:Boolean=false){
        val item=items.getOrNull(index)?:return
        backgroundReady=false
        playbackPick++
        runPlayer{
            if(radio&&item.localUri==null)pc.playQueue(YouTubeQueue.radio(item))
            else{
                val from=(index-50).coerceAtLeast(0)
                val window=items.drop(from).take(200)
                pc.playQueue(ListQueue("WitchMusic",window.map{it.toMediaItem()},index-from))
            }
        }
    }
    LaunchedEffect(openWavePlayer.value,track?.id){
        if(openWavePlayer.value&&track!=null){sheet="";expanded=true;openWavePlayer.value=false}
    }
    LaunchedEffect(signed,follow,source,syncKey,lifecycle,tab==3&&mode==4,backgroundReady){
        if(signed&&follow&&source!=1&&backgroundReady)lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED){
            // Don't trigger a fresh sync on every song change; wait for the periodic window.
            while(isActive){
                delay(if(tab==3&&mode==4)20000L else 90000L)
                if(sync.syncState.value.overallStatus!=SyncStatus.Syncing){
                    if(sync.syncState.value.likedSongs!=SyncStatus.Syncing)sync.syncLikedSongs()
                    if(sync.syncState.value.playlists!=SyncStatus.Syncing)sync.syncSavedPlaylists()
                }
            }
        }
    }
    fun enqueue(t:MediaMetadata){
        db.transaction{insert(t)}
        val req=DownloadRequest.Builder(t.id,android.net.Uri.parse(t.id)).setCustomCacheKey(t.id).setData(t.title.toByteArray()).build()
        DownloadService.sendAddDownload(context,ExoDownloadService::class.java,req,false)
    }
    fun cache(t:MediaMetadata){
        if(t.localUri!=null){message("Ya está en tu dispositivo.");return}
        val d=downloads[t.id]
        if(d!=null&&d.state!=Download.STATE_FAILED){
            message(if(d.state==Download.STATE_COMPLETED)"Ya está descargada." else "Descarga en curso o en espera.");return
        }
        runCatching{enqueue(t)}.onSuccess{message("Agregada a Descargas")}.onFailure{message("No se pudo iniciar la descarga.")}
    }
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()){files->
        if(files.isNotEmpty())scope.launch{
            importing=true
            val known=library.mapNotNull{it.localUri}.toMutableSet()
            val count=withContext(Dispatchers.IO){
                files.distinct().count{uri->
                    if(!known.add(uri.toString()))false else runCatching{
                        context.contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        importLocalAudio(context,db,uri)
                        true
                    }.getOrDefault(false)
                }
            }
            importing=false;message("Se agregaron $count de ${files.size} archivos.")
        }
    }
    LaunchedEffect(refresh,signed,hideExplicit,source,tab,backgroundReady){
        if(source==1||tab !in 0..1||!backgroundReady||homeLoaded){loading=false;return@LaunchedEffect}
        loading=true
        try{
            val found=withTimeoutOrNull(12000L){withContext(Dispatchers.IO){
                val songs=YouTube.home().getOrNull()?.sections.orEmpty().flatMap{it.items}.filterIsInstance<SongItem>()
                songs.ifEmpty{YouTube.search("éxitos",YouTube.SearchFilter.FILTER_SONG).getOrNull()?.items.orEmpty().filterIsInstance<SongItem>()}
                    .distinctBy{it.id}.filterNot{hideExplicit&&it.explicit}.take(75).map{it.toMediaMetadata()}
            }}
            if(found!=null){online=found;homeLoaded=true}
        }finally{loading=false}
    }
    LaunchedEffect(refresh,signed,source,tab,backgroundReady,homeLoaded){
        if(source==1||tab!=0||!backgroundReady||!homeLoaded||playlistsLoaded)return@LaunchedEffect
        delay(400L)
        val found=withTimeoutOrNull(10000L){withContext(Dispatchers.IO){
            YouTube.search("hits",YouTube.SearchFilter.FILTER_FEATURED_PLAYLIST).getOrNull()?.items.orEmpty()
                .filterIsInstance<PlaylistItem>().filterNot{it.isEditable}.distinctBy{it.id}.take(10)
        }}
        if(found!=null){publicLists=found;playlistsLoaded=true}
    }
    LaunchedEffect(tab,mood,source,refresh,hideExplicit,signed,radioRetry,backgroundReady){
        if(tab!=2||source==1||!backgroundReady)return@LaunchedEffect
        val selected=mood
        val q=moods.getValue(selected)
        radioLoading=true
        try{
            delay(180)
            coroutineScope{
                for(community in listOf(false,true))launch{
                    val k=selected+community
                    if(moodCache.containsKey(k))return@launch
                    val filter=if(community)YouTube.SearchFilter.FILTER_COMMUNITY_PLAYLIST else YouTube.SearchFilter.FILTER_FEATURED_PLAYLIST
                    val result=withTimeoutOrNull(12000L){withContext(Dispatchers.IO){
                        YouTube.search(q,filter).getOrNull()?.items.orEmpty().filterIsInstance<PlaylistItem>()
                            .filterNot{it.isEditable||hideExplicit&&it.explicit}.distinctBy{it.id}.take(12)
                    }}
                    if(!result.isNullOrEmpty())moodCache[k]=result
                }
                if(!songCache.containsKey(selected))launch{
                    val tracks=withTimeoutOrNull(12000L){withContext(Dispatchers.IO){
                        YouTube.search(q,YouTube.SearchFilter.FILTER_SONG).getOrNull()?.items.orEmpty().filterIsInstance<SongItem>()
                            .filterNot{hideExplicit&&it.explicit}.distinctBy{it.id}.take(20).map{it.toMediaMetadata()}
                    }}
                    if(!tracks.isNullOrEmpty())songCache[selected]=tracks
                }
            }
        }finally{radioLoading=false}
    }
    val latestExplicit by rememberUpdatedState(hideExplicit)
    fun playMix(pl:PlaylistItem){
        if(loadingList.isNotEmpty())return
        val origin=tab
        val selection=mood
        loadingList=pl.id
        scope.launch{
            try{
                val tracks=withTimeoutOrNull(18000L){withContext(Dispatchers.IO){
                    YouTube.playlist(pl.id).getOrNull()?.songs.orEmpty().map{it.toMediaMetadata()}
                }}.orEmpty().filterNot{latestExplicit&&it.explicit}
                if(origin!=tab||source==1||selection!=mood)return@launch
                if(tracks.isEmpty())message("No hay canciones disponibles en esta playlist.")
                else{start(tracks);expanded=true}
            }finally{loadingList=""}
        }
    }
    LaunchedEffect(query,tab,source,hideExplicit,refresh,signed,name){
        matches=emptyList();failed=false;looking=false
        val q=query.trim()
        if(tab!=4||q.length<2||source==1)return@LaunchedEffect
        val key=q.lowercase(java.util.Locale.ROOT)
        searchCache[key]?.let{matches=it;return@LaunchedEffect}
        looking=true
        try{
            delay(180L)
            val result=withTimeoutOrNull(12000L){withContext(Dispatchers.IO){
                try { YouTube.search(q,YouTube.SearchFilter.FILTER_SONG).getOrThrow().items.filterIsInstance<SongItem>()
                    .distinctBy{it.id}.map{it.toMediaMetadata()}.filterNot{hideExplicit&&it.explicit}
                } catch(e:CancellationException){throw e} catch(e:Exception){null}
            }}
            ensureActive()
            failed=result==null;matches=result.orEmpty()
            if(!result.isNullOrEmpty()){
                searchCache[key]=result
                if(searchCache.size>16)searchCache.remove(searchCache.keys.first())
            }
        }finally{looking=false}
    }
    val eligible=remember(library,source,hideExplicit){library.filter{(!hideExplicit||!it.explicit)&&(source==0||((it.localUri!=null)==(source==1)))}}
    val recentTracks=remember(history,source,hideExplicit){history.filter{(!hideExplicit||!it.explicit)&&(source==0||((it.localUri!=null)==(source==1)))}.take(18)
    }
        var level by rememberPreference(androidx.datastore.preferences.core.intPreferencesKey("djDepth"),1)
    var style by rememberPreference(androidx.datastore.preferences.core.intPreferencesKey("wmStyle"),0)
    var dynamic by rememberPreference(androidx.datastore.preferences.core.booleanPreferencesKey("wmDynamic"),true)
    var driving by rememberSaveable{mutableStateOf(false)}
    var privateMode by rememberPreference(PauseListenHistoryKey,false)
    var dj by remember{mutableStateOf(false)}
    var cycle by remember{mutableIntStateOf(0)}
    var feedback by remember{mutableStateOf("")}
    val inserted=remember{java.util.Collections.newSetFromMap(java.util.IdentityHashMap<androidx.media3.common.MediaItem,Boolean>())}
    val played=remember{mutableListOf<String>()}
    val skipped=remember{mutableSetOf<String>()}
    val events by remember(db){db.recentEvents(800)}.collectAsState(initial=emptyList())
    var podcasts by rememberSaveable{mutableStateOf(false)}
    var topic by rememberSaveable{mutableStateOf("")}
    var episodes by remember{mutableStateOf(emptyList<MediaMetadata>())}
    var episodeStatus by remember{mutableStateOf("")}
    var episode by rememberSaveable{mutableStateOf("")}
    val podcastTab=tab==1&&podcasts
    LaunchedEffect(podcastTab,topic,hideExplicit,source,refresh){
        if(!podcastTab)return@LaunchedEffect
        episodes=emptyList()
        if(source==1){episodeStatus="Activá YouTube Music en Fuentes para buscar episodios.";return@LaunchedEffect}
        episodeStatus="Buscando episodios…"
        delay(450)
        val result=withTimeoutOrNull(15000L){withContext(Dispatchers.IO){
            YouTube.search(topic.trim().ifBlank{"en español"}+" podcast",YouTube.SearchFilter.FILTER_VIDEO).getOrNull()?.items
                ?.filterIsInstance<SongItem>()?.filterNot{hideExplicit&&it.explicit}?.map{it.toMediaMetadata()}
                ?.filter{it.duration>=300||it.duration<=0}?.distinctBy{it.id}
        }}
        episodes=result.orEmpty()
        episodeStatus=when{result==null->"No se pudo consultar YouTube Music";episodes.isEmpty()->"No hay episodios para esa búsqueda";else->""}
    }
    LaunchedEffect(episode,track?.id,privateMode){
        if(privateMode||episode.isEmpty()||track?.id!=episode)return@LaunchedEffect
        val k="podcast_"+episode
        val resume=preferences.getLong(k,0L)
        var ready=false
        while(isActive&&pc.player.currentMediaItem?.mediaId==episode){
            if(pc.player.playbackState==Player.STATE_READY){
                if(!ready&&resume>3000L&&pc.player.currentPosition<3000L)pc.seekTo(resume)
                ready=true
                val at=pc.player.currentPosition
                if(at>3000L)preferences.edit().putLong(k,if(pc.player.duration>0&&at>pc.player.duration-6000)0L else at).apply()
            }
            delay(if(ready)3000L else 300L)
        }
    }
    val offlineIds=remember(offline){offline.map{it.id}.toSet()}
    val libraryPool=remember(events,eligible,recentTracks,source,hideExplicit,privateMode){
        val data=if(privateMode)emptyList() else events.map{it.song.toMediaMetadata()}
        (recentTracks.take(if(privateMode)0 else 18)+eligible+data).filter{
            (!hideExplicit||!it.explicit)&&(source==0||((it.localUri!=null)==(source==1)))&&!preferences.contains("podcast_"+it.id)
        }.distinctBy{it.id}
    }
    fun clearDJ(){
        val p=pc.player
        for(i in p.mediaItemCount-1 downTo p.currentMediaItemIndex+1)
            if(p.getMediaItemAt(i) in inserted)p.removeMediaItem(i)
        inserted.clear()
    }
    LaunchedEffect(dj,track?.id,level,source,hideExplicit,cycle,privateMode,backgroundReady){
        val current=track?:return@LaunchedEffect
        if(!dj||!backgroundReady)return@LaunchedEffect
        val p=pc.player
        val pool=libraryPool
        played.add(current.id)
        if(played.size>30)played.removeAt(0)
        inserted.retainAll((0 until p.mediaItemCount).map{p.getMediaItemAt(it)}.toSet())
        val left=(p.currentMediaItemIndex+1 until p.mediaItemCount).takeWhile{p.getMediaItemAt(it) in inserted}.count()
        if(left>2)return@LaunchedEffect
        feedback="Preparando la mezcla…"
        val connection=context.getSystemService(android.net.ConnectivityManager::class.java)
        val onlineNow=source!=1&&connection?.activeNetwork!=null
        val prior=if(privateMode)emptyList() else events
        val counts=prior.groupingBy{it.event.songId}.eachCount()
        val hour=LocalDateTime.now().hour
        val sameTime=prior.filter{kotlin.math.abs(it.event.timestamp.hour-hour)<=2}.map{it.event.songId}.toSet()
        val seeds=(listOf(current)+pool.take(6).shuffled()).filter{it.localUri==null&&it.id !in skipped}.distinctBy{it.id}
        val genres=prior.take(8).mapNotNull{it.song.song.genre}.toSet()
        val relatedIds=prior.filter{it.song.song.genre?.let{g->g in genres}==true}.map{it.event.songId}.toSet()
        val radio=if(!onlineNow)emptyList() else withContext(Dispatchers.IO){
            seeds.take(2).map{seed->async{
                withTimeoutOrNull(8000L){
                    YouTube.next(com.music.innertube.models.WatchEndpoint(videoId=seed.id,playlistId="RDAMVM"+seed.id))
                        .getOrNull()?.items.orEmpty().filterIsInstance<SongItem>().map{it.toMediaMetadata()}
                }.orEmpty()
            }}.awaitAll().flatten()
        }
        if(pc.mediaMetadata.value?.id!=current.id||!dj)return@LaunchedEffect
        val known=pool.map{it.id}.toSet()
        val artists=(pool.take(35)+current).map{it.byline}.toSet()
        val blocked=played.takeLast(minOf(14,(pool.size+radio.size)/2)).toSet()+current.id+skipped+
            (p.currentMediaItemIndex+1 until p.mediaItemCount).map{p.getMediaItemAt(it).mediaId}.filter{a->inserted.any{it.mediaId==a}}
        val candidates=(pool+radio).distinctBy{it.id}.filter{
            it.id !in blocked&&(!hideExplicit||!it.explicit)&&(onlineNow||it.localUri!=null||it.id in offlineIds)
        }
        fun score(t:MediaMetadata)=kotlin.random.Random.nextInt(10)+(counts[t.id]?:0).coerceAtMost(6)+
            (if(t.id in sameTime)3 else 0)+(if(t.liked)4 else 0)+(if(t.id in relatedIds)3 else 0)+(if(t.byline==current.byline)3 else 0)
        val familiar=candidates.filter{it.id in known}.map{it to score(it)}.sortedByDescending{it.second}.map{it.first}
        val newTracks=candidates.filter{it.id !in known}.shuffled()
        val similar=newTracks.filter{it.byline in artists}+newTracks.take(6)
        val discovery=newTracks.filter{it.byline !in artists}.asReversed()
        val plan=when(level){0->"0000000112";2->"0011122222";else->"0000011122"}
        val mix=mutableListOf<MediaMetadata>()
        for(slot in plan.toList().shuffled()){
            val group=when(slot){'0'->familiar;'1'->similar;else->discovery}
            val choices=(group+familiar+newTracks).filterNot{it in mix}
            val choice=choices.firstOrNull{it.byline!=(mix.lastOrNull()?:current).byline}?:choices.firstOrNull()?:break
            mix.add(choice)
        }
        if(mix.isEmpty()){feedback="Sin temas nuevos. Probá otra canción o fuente.";return@LaunchedEffect}
        val batch=mix.map{it.toMediaItem()}
        runCatching{
            p.addMediaItems((p.currentMediaItemIndex+1+left).coerceIn(0,p.mediaItemCount),batch)
            inserted.addAll(batch)
            feedback=if(radio.isEmpty())"Tu biblioteca" else "Mezcla personalizada"
        }.onFailure{feedback="No se pudo renovar la cola"}
    }
    LaunchedEffect(roomInvite.value){if(roomInvite.value.isNotBlank()){expanded=false;sheet="Escuchar juntos"}}
    val picks=remember(online,recentTracks,eligible){(online+recentTracks+eligible).distinctBy{it.id}}
    LaunchedEffect(picks.size,tab,expanded,sheet){
        if(tab==0&&picks.size>1&&!expanded&&sheet.isBlank())lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED){
            while(isActive){delay(15000);pickIndex=(pickIndex+1)%picks.size}
        }
    }
    val options=listOf("Todo","Me gusta","Archivos","Descargas","Playlists")
    val rows=when(tab){
        0->recentTracks
        1->if(podcasts)episodes else picks
        2->if(source==1)eligible else songCache[mood].orEmpty().ifEmpty{picks.filter{it.localUri==null}}
        3->when(mode){
            1->likes.asReversed().map{it.toMediaMetadata()}
            2->local.map{it.toMediaMetadata()}
            3->offline.asReversed().map{it.toMediaMetadata()}
            4->if(listId.isBlank())emptyList() else members.map{it.song.toMediaMetadata()}
            else->library
        }.filterNot{hideExplicit&&it.explicit}
        else->(eligible.filter{it.title.contains(query.trim(),true)||it.byline.contains(query.trim(),true)}+matches).distinctBy{it.id}
    }
    val liked=song?.takeIf{it.id==track?.id}?.song?.liked?:track?.liked?:false
    val tone by produceState(Red,track?.thumbnailUrl,dynamic,backgroundReady){
        value=Red
        val cover=track?.thumbnailUrl
        if(dynamic&&backgroundReady&&!cover.isNullOrBlank())withContext(Dispatchers.IO){
            runCatching{
                val image=context.imageLoader.execute(coil3.request.ImageRequest.Builder(context).data(cover).size(48,48).allowHardware(false).build()).image?.toBitmap()
                if(image!=null){
                    val hsv=FloatArray(3)
                    val bins=IntArray(24)
                    for(x in 0 until image.width step 2)for(y in 0 until image.height step 2){
                        android.graphics.Color.colorToHSV(image.getPixel(x,y),hsv)
                        if(hsv[1]>.24f&&hsv[2]>.25f)bins[(hsv[0]/15).toInt()%24]++
                    }
                    val h=bins.indices.maxByOrNull{bins[it]}?:0
                    if(bins[h]>2)value=Color(android.graphics.Color.HSVToColor(floatArrayOf(h*15f+7f,.54f,1f)))
                }
            }
        }
    }
    val accent by animateColorAsState(tone,label="Portada")
    val playIcon=if(playing)R.drawable.pause else R.drawable.play
    val playLabel=if(playing)"Pausar" else "Reproducir"
    val likeIcon=if(liked)R.drawable.favorite else R.drawable.favorite_border
    val likeColor=if(liked)Red else Ink
    val likeLabel=if(liked)"Quitar de favoritos" else "Agregar a favoritos"
    val sheetBody: @Composable ColumnScope.(String)->Unit = { page ->
            when(page){
                "Personalizar"->lists.find{it.id==listId}?.let{p->LookEditor(p,preferences){revision++;sheet=""}}
                "Vincular playlist"->lists.find{it.id==listId&&it.playlist.browseId==null}?.let{p->
                    Column(Modifier.verticalScroll(rememberScrollState())){
                        Label("Se creará "+p.title+" en tu biblioteca de YouTube Music. Solo se envían el nombre y los temas del catálogo. La portada personal, el color y tus notas quedan en el teléfono.",14,Ink,lines=12)
                        Button(enabled=signed&&!working,onClick={
                            working=true
                            scope.launch{
                                try{
                                    val id=withContext(Dispatchers.IO){
                                        val current=db.playlistSongs(p.id).first()
                                        val ids=current.filterNot{it.song.song.isLocal}.map{it.song.id}.distinct()
                                        val remote=requireNotNull(YouTube.createPlaylist(p.title))
                                        check(remote.isNotBlank())
                                        com.mochyy.mochymusic.importer.PlaylistAddedHere.add(context,p.id,ids)
                                        db.withTransaction{update(p.playlist.copy(browseId=remote,isLocal=false,isAutoSync=true,bookmarkedAt=LocalDateTime.now()))}
                                        remote
                                    }
                                    sync.syncPlaylist(id,p.id)
                                    sheet=""
                                    message("Lista vinculada. Sincronizando canciones…")
                                }catch(e:Exception){message("No se pudo vincular. Revisá tu biblioteca antes de reintentar.")}
                                finally{working=false}
                            }
                        }){Text("Crear en YouTube Music")}
                    }
                }
                "Temporizador"->Column{
                    for(n in listOf(15,30,45,60,-1))MenuLine(if(n<0)"Al terminar la canción" else "$n minutos",R.drawable.timer){pc.service.sleepTimer.start(n);message("Temporizador activado");sheet=""}
                    MenuLine("Cancelar temporizador",R.drawable.close){pc.service.sleepTimer.clear();sheet=""}
                }
                "Cola"->QueuePage(pc)
                "Escuchar juntos"->Column(Modifier.verticalScroll(rememberScrollState())){RoomPanel(room,hideExplicit){start(listOf(it))}}
                "Fuentes"->Column(Modifier.verticalScroll(rememberScrollState())){
                    listOf("Todas","Solo biblioteca local","YouTube Music").forEachIndexed{i,s->
                        MenuLine(s,if(source==i)R.drawable.radio_button_checked else R.drawable.radio_button_unchecked){source=i;accountBack()}
                    }
                    MenuLine("Abrir audio local",R.drawable.add){sheet="";picker.launch(arrayOf("audio/*"))}
                }
                "Nueva playlist"->Column(Modifier.verticalScroll(rememberScrollState())){
                    OutlinedTextField(value=draft,onValueChange={draft=it.take(120)},singleLine=true,label={Text("Nombre")},modifier=Modifier.fillMaxWidth())
                    Label(if(signed)"Se creará en WitchMusic y YouTube Music." else "Sin sesión se guardará solo en este dispositivo.",13,Dim,lines=3)
                    if(!signed)MenuLine("Conectar YouTube Music",R.drawable.account){sheet="";overlay.showYouTubeSignInSheet()}
                    Button(enabled=!working&&draft.isNotBlank(),onClick={
                        val title=draft.trim()
                        val onlineCreation=signed
                        working=true
                        scope.launch{
                            try{
                                val playlist=withContext(Dispatchers.IO){
                                    val remote=if(onlineCreation)requireNotNull(YouTube.createPlaylist(title)?.takeIf{it.isNotBlank()}) else null
                                    val entity=PlaylistEntity(name=title,browseId=remote,bookmarkedAt=LocalDateTime.now(),isLocal=remote==null,isAutoSync=remote!=null)
                                    db.withTransaction{insert(entity)}
                                    entity
                                }
                                message(when{playlist.browseId!=null->"Creada en WitchMusic y YouTube Music";onlineCreation->"Creada localmente. YouTube no confirmó la creación.";else->"Playlist local creada"})
                                if(sheet=="Nueva playlist"){
                                    if(adding==null){listId=playlist.id;mode=4;change(3)}else sheet="Agregar a…"
                                }
                            }catch(e:Exception){message("No se pudo guardar. Revisá YouTube antes de reintentar.")}
                            finally{working=false}
                        }
                    }){Text(if(working)"Procesando…" else "Crear playlist")}
                }
                "Agregar a…"->Column(Modifier.verticalScroll(rememberScrollState())){
                    adding?.let{t->
                        MenuLine("Reproducir después",R.drawable.skip_next){runPlayer{if(track==null)start(listOf(t)) else pc.playNext(t.toMediaItem());sheet=""}}
                        MenuLine("Agregar a la cola",R.drawable.queue_music){runPlayer{if(track==null)start(listOf(t)) else pc.addToQueue(t.toMediaItem());sheet=""}}
                        MenuLine("Nueva playlist",R.drawable.add){draft="";sheet="Nueva playlist"}
                        for(p in lists.filter{it.playlist.isEditable}){
                            val remote=p.playlist.browseId
                            MenuLine(p.playlist.name, R.drawable.playlist_add){
                                if(working)return@MenuLine
                                if(remote!=null&&(!signed||t.localUri!=null)){message("Se necesita una cuenta y una canción de YouTube.");return@MenuLine}
                                working=true
                                scope.launch{
                                    try{
                                        val result=withContext(Dispatchers.IO){
                                            val current=db.playlistSongs(p.id).first()
                                            if(current.any{it.map.songId==t.id})return@withContext "Ya figura en esta playlist."
                                            val setId=remote?.let{YouTube.addVideosToPlaylistWithSetVideoIds(it,listOf(t.id)).getOrThrow().firstOrNull()?.second}
                                            db.withTransaction{
                                                insert(t)
                                                insert(PlaylistSongMap(playlistId=p.id,songId=t.id,position=(current.maxOfOrNull{it.map.position}?:-1)+1,setVideoId=setId))
                                            }
                                            "Canción agregada"
                                        }
                                        message(result);if(sheet=="Agregar a…")sheet=""
                                    }catch(e:Exception){message("No se pudo confirmar el cambio. Actualizá la playlist.")}
                                    finally{working=false}
                                }
                            }
                        }
                    }
                }
                "En progreso"->DownloadManagerPage(downloads,offline.size,
                    onSaved={mode=3;change(3)},
                    onPause={d->runCatching{DownloadService.sendSetStopReason(context,ExoDownloadService::class.java,d.request.id,1,false)}.onFailure{message("No se pudo pausar.")}},
                    onResume={d->runCatching{
                        if(d.state==Download.STATE_FAILED)DownloadService.sendAddDownload(context,ExoDownloadService::class.java,d.request,false)
                        else DownloadService.sendSetStopReason(context,ExoDownloadService::class.java,d.request.id,0,false)
                    }.onFailure{message("No se pudo reanudar.")}},
                    onCancel={d->runCatching{DownloadService.sendRemoveDownload(context,ExoDownloadService::class.java,d.request.id,false)}.onFailure{message("No se pudo cancelar.")}}
                )
                "Cuenta"->Column(Modifier.verticalScroll(rememberScrollState())){
                    if(signed){
                        Label(name.ifBlank{"YouTube Music"},18,Ink,true)
                        MenuLine("Actualizar playlists y Me gusta",R.drawable.library_add){sync.syncLikedSongs();sync.syncSavedPlaylists()}
                        MenuLine(if(follow)"Desactivar sincronización" else "Activar sincronización",R.drawable.queue_music){follow=!follow;preferences.edit().putBoolean(syncKey,follow).apply()}
                        MenuLine("Cerrar sesión en este dispositivo",R.drawable.account){accountForward("Cerrar sesión")}
                    }else MenuLine("Iniciar sesión en YouTube Music",R.drawable.account){sheet="";overlay.showYouTubeSignInSheet()}
                    MenuLine("Playlists",R.drawable.queue_music){mode=4;listId="";change(3)}
                    WaveSwitch("Ocultar contenido explícito",HideExplicitKey)
                    WaveSwitch("Modo privado · pausar escuchas",PauseListenHistoryKey)
                    WaveSwitch("Pausar historial de búsqueda",PauseSearchHistoryKey)
                }
                "Cerrar sesión"->Column{
                    Label("Se conservarán tus playlists y descargas locales.",14,Dim,lines=3)
                    MenuLine("Confirmar cierre de sesión",R.drawable.account){
                        follow=false;preferences.edit().putBoolean(syncKey,false).apply()
                        scope.launch{
                            val ok=withContext(Dispatchers.IO){runCatching{App.forgetAccount(context)}.isSuccess}
                            avatar=null;sheet=""
                            message(if(ok)"Sesión cerrada" else "No se pudo cerrar la sesión.")
                        }
                    }
                }
                "Biblioteca y copias"->Column(Modifier.verticalScroll(rememberScrollState())){
                    Label("La copia guarda nombres y referencias de canciones de YouTube. Los archivos de audio y las credenciales quedan fuera.",13,Dim,lines=5)
                    MenuLine("Exportar playlists",R.drawable.download){backupLists.launch("WitchMusic-playlists.json")}
                    MenuLine("Importar como copias locales",R.drawable.library_add){restoreLists.launch(arrayOf("application/json","text/plain"))}
                    MenuLine("Estadísticas de escucha",R.drawable.graphic_eq){accountForward("Tu actividad")}
                }
                "Mi perfil"->Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(18.dp)){
                    ProfileIdentity(name,avatar?.takeIf{it.isNotBlank()}?:photo,signed,privateMode)
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                        ProfileMetric(lists.size,"Playlists",R.drawable.queue_music,Modifier.weight(1f)){mode=4;listId="";change(3)}
                        ProfileMetric(likes.size,"Me gusta",R.drawable.favorite,Modifier.weight(1f)){mode=1;change(3)}
                        ProfileMetric(offline.size,"Descargas",R.drawable.download,Modifier.weight(1f)){mode=3;change(3)}
                    }
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Brush.linearGradient(listOf(Color(0xff6d243f),Wine,Panel))).padding(18.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                        Glyph(R.drawable.graphic_eq,"Resumen anual",Red,28)
                        Label("Mi año en WitchMusic",25,Ink,true,2)
                        Label("Tus minutos, artistas y canciones del año.",13,Dim,lines=3)
                        Pill("Abrir mi año",R.drawable.arrow_forward){accountForward("Mi año")}
                    }
                    Label("Tu actividad",21,Ink,true)
                    SettingsGroup{
                        SettingsRow("Estadísticas de escucha","Tu música más escuchada",R.drawable.graphic_eq){accountForward("Tu actividad")}
                        SettingsRow("Historial","Escuchas guardadas por fecha",R.drawable.history){accountForward("Historial")}
                    }
                    if(history.isNotEmpty()){
                        Label("Escuchadas recientemente",19,Ink,true,2)
                        history.take(5).forEachIndexed{i,t->
                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable{start(history,i);sheet=""}.padding(vertical=5.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                                Art(t.thumbnailUrl,Modifier.size(50.dp),i)
                                Caption(t,Modifier.weight(1f))
                                Glyph(R.drawable.play,"Reproducir",Red,20)
                            }
                        }
                    }else Label("Todavía no hay escuchas recientes guardadas.",13,Dim,lines=3)
                    Label("Tu cuenta",21,Ink,true)
                    SettingsGroup{
                        SettingsRow("Cuenta y privacidad",if(signed)"YouTube Music conectado" else "Vincular YouTube Music",R.drawable.account){accountForward("Cuenta")}
                        SettingsRow("Configuración","Personalizá tu experiencia",R.drawable.tune){accountForward("Menú")}
                    }
                }
                "Mi año"->YearProfile()
                "Tu actividad"->Column(Modifier.verticalScroll(rememberScrollState())){
                    val top by remember(db){db.mostPlayedSongs(0L,10)}.collectAsState(initial=emptyList())
                    MenuLine("Historial por fecha",R.drawable.history){accountForward("Historial")}
                    Label("Playlists · "+lists.size+"     Favoritos · "+likes.size,15,Ink,true,lines=2)
                    Label("Descargas · "+offline.size,14,Dim)
                    Spacer(Modifier.height(18.dp))
                    val month=java.time.YearMonth.now()
                    val monthPlays=events.filter{java.time.YearMonth.from(it.event.timestamp)==month}
                    Label("Este mes · últimos 800 registros",16,Ink,true,2)
                    Label((monthPlays.sumOf{it.event.playTime}/60000).toString()+" min · "+monthPlays.map{it.event.songId}.distinct().size+" canciones",14,Dim)
                    Label("Más escuchadas",17,Ink,true)
                    if(top.isEmpty())Label("Todavía no hay historial.",13,Dim)
                    top.forEachIndexed{i,t->MenuLine((i+1).toString()+" · "+t.toMediaMetadata().title,R.drawable.play){start(top.map{it.toMediaMetadata()},i);sheet=""}}
                }
                "Historial"->LazyColumn(Modifier.fillMaxWidth().weight(1f),verticalArrangement=Arrangement.spacedBy(7.dp)){
                    if(events.isEmpty())item{Label("Todavía no hay escuchas guardadas.",14,Dim,lines=3)}
                    events.groupBy{it.event.timestamp.toLocalDate()}.forEach{(date,group)->
                        item{
                            Row(Modifier.fillMaxWidth().padding(top=8.dp,bottom=4.dp),verticalAlignment=Alignment.CenterVertically){
                                Label(date.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")),15,Red,true,2,Modifier.weight(1f))
                                Label("${group.size} escuchas",12,Dim)
                            }
                        }
                        items(group,key={it.event.id}){ev->
                            val m=ev.song.toMediaMetadata()
                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Panel).clickable{start(listOf(m));sheet=""}.padding(9.dp),
                                verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                                Art(m.thumbnailUrl,Modifier.size(48.dp))
                                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){
                                    Label(m.title,14,Ink,true,2)
                                    Label(m.byline,12,Dim,lines=1)
                                    Label(ev.event.timestamp.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))+" · "+clock(ev.event.playTime)+" escuchados",10,Dim,lines=1)
                                }
                                Glyph(R.drawable.play,"Reproducir",Red,21)
                            }
                        }
                    }
                }
                "Ecualizador y efectos"->SoundPanel()
                "Audio y reproducción"->Column(Modifier.verticalScroll(rememberScrollState())){
                    val (quality,setQuality)=rememberEnumPreference(AudioQualityKey,AudioQuality.AUTO)
                    Label("Reproductor",17,Ink,true)
                    listOf("Inmersivo","Clásico","Minimalista").forEachIndexed{i,title->MenuLine(title,if(i==style)R.drawable.radio_button_checked else R.drawable.radio_button_unchecked){style=i}}
                    WaveSwitch("Color de la portada",androidx.datastore.preferences.core.booleanPreferencesKey("wmDynamic"),true)
                    MenuLine(if(driving)"Salir de conducción" else "Modo conducción",R.drawable.play){driving=!driving;sheet="";if(track!=null)expanded=true}
                    Label("WitchDJ · descubrimiento",16,Ink,true,2)
                    listOf("Familiar","Equilibrado","Explorador").forEachIndexed{i,title->MenuLine(title,if(i==level)R.drawable.radio_button_checked else R.drawable.radio_button_unchecked){level=i;clearDJ();cycle++}}
                    Label("Calidad de streaming",16,Ink,true)
                    for((q,title) in listOf(AudioQuality.AUTO to "Automática",AudioQuality.HIGH to "Alta",AudioQuality.MEDIUM to "Media",AudioQuality.LOW to "Baja"))
                        MenuLine(title,if(q==quality)R.drawable.radio_button_checked else R.drawable.radio_button_unchecked){setQuality(q)}
                    MenuLine("Ecualizador y efectos",R.drawable.tune){accountForward("Ecualizador y efectos")}
                    WaveSwitch("Pausar al silenciar",PauseOnMute)
                    WaveSwitch("Normalizar volumen",AudioNormalizationKey,true)
                    WaveSwitch("Omitir silencios",SkipSilenceKey)
                    WaveSwitch("Reanudar con Bluetooth",ResumeOnBluetoothConnectKey)
                    WaveSwitch("Recordar aleatorio y repetición",RememberShuffleAndRepeatKey,true)
                    WaveSwitch("Fundido al pausar",TransportFadeEnabledKey)
                    val (transition,setTransition)=rememberEnumPreference(CrossmixModeKey,DefaultTransitionMode)
                    Label("Transiciones",16,Ink,true)
                    for((m,title) in listOf(CrossmixMode.OFF to "Sin mezcla",CrossmixMode.MANUAL_CROSSFADE to "Fundido manual",CrossmixMode.AUTO_CROSSFADE to "Fundido automático",CrossmixMode.CROSSMIX to "Mezcla inteligente"))
                        MenuLine(title,if(m==transition)R.drawable.radio_button_checked else R.drawable.radio_button_unchecked){setTransition(m)}
                    if(transition==CrossmixMode.MANUAL_CROSSFADE){
                        var seconds by rememberPreference(CrossfadeDurationKey,5f)
                        Label("Fundido · "+seconds.toInt()+" s",14,Ink)
                        Slider(seconds.coerceIn(1f,30f),{seconds=it},valueRange=1f..30f,steps=28)
                    }
                    WaveSwitch("Continuidad entre temas del álbum",CrossfadeGaplessKey,true)
                }
                "Descargas y datos"->Column(Modifier.verticalScroll(rememberScrollState())){
                    MenuLine("En progreso · "+pending.size,R.drawable.download){accountForward("En progreso")}
                    MenuLine("Canciones guardadas",R.drawable.library){mode=3;change(3)}
                    val (quality,setQuality)=rememberEnumPreference(DownloadQualityKey,DownloadQuality.HIGH)
                    Label("Calidad de descarga",16,Ink,true)
                    for((q,title) in listOf(DownloadQuality.HIGH to "Alta",DownloadQuality.MEDIUM to "Media",DownloadQuality.LOW to "Baja"))
                        MenuLine(title,if(q==quality)R.drawable.radio_button_checked else R.drawable.radio_button_unchecked){setQuality(q)}
                    WaveSwitch("Descargar al marcar favorito con Wi-Fi",AutoDownloadOnLikeKey)
                    WaveSwitch("Ahorro de datos",DataSaverKey)
                    var limit by rememberPreference(MaxSongCacheSizeKey,1024)
                    Label("Caché de audio al reiniciar",15,Ink,true,lines=2)
                    for(mb in listOf(256,512,1024,2048))MenuLine(mb.toString()+" MB",if(limit==mb)R.drawable.radio_button_checked else R.drawable.radio_button_unchecked){limit=mb}
                    WaveSwitch("Ahorrar solo con datos móviles",DataSaverMobileOnlyKey,true)
                }
                "Letras"->Column(Modifier.verticalScroll(rememberScrollState())){
                    var targetLang by rememberPreference(androidx.datastore.preferences.core.stringPreferencesKey("wmLang"),"")
                    WaveSwitch("Traducción automática de versos faltantes",androidx.datastore.preferences.core.booleanPreferencesKey("wmMachine"),true)
                    Label("Idioma de traducción",16,Ink,true)
                    for((id,n) in listOf("" to "Del dispositivo","es" to "Español","en" to "Inglés","pt" to "Portugués","fr" to "Francés","it" to "Italiano"))
                        MenuLine(n,if(targetLang==id)R.drawable.radio_button_checked else R.drawable.radio_button_unchecked){targetLang=id}
                    MenuLine(if(showLyrics)"Ocultar tarjeta de letra" else "Mostrar tarjeta de letra",R.drawable.lyrics){showLyrics=!showLyrics;preferences.edit().putBoolean("showLyrics",showLyrics).apply()}
                    Label("Fuentes adicionales a YouTube Music",15,Ink,true,lines=2)
                    WaveSwitch("LRCLIB",EnableLrcLibKey,true)
                    WaveSwitch("Better Lyrics",EnableBetterLyricsKey,true)
                    WaveSwitch("SimpMusic",EnableSimpMusicKey,true)
                    WaveSwitch("YouLyPlus",EnableYouLyPlusKey,true)
                    WaveSwitch("NetEase",EnableNetEaseKey,true)
                    Label("Usá Volver a buscar en el reproductor para renovar la letra.",13,Dim,lines=3)
                }
                "Menú"->Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(16.dp)){
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Brush.linearGradient(listOf(Wine,Panel))).clickable{accountForward("Mi perfil")}.padding(16.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                        ProfileAvatar(name,avatar?.takeIf{it.isNotBlank()}?:photo,54)
                        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){
                            Label(name.ifBlank{"Mi perfil"},17,Ink,true,2)
                            Label(if(signed)"YouTube Music conectado" else "Perfil local",12,Dim,lines=2)
                        }
                        Glyph(R.drawable.arrow_forward,"Abrir perfil",Red,20)
                    }
                    SettingsGroup("Cuenta y privacidad"){
                        SettingsRow("Cuenta y privacidad","Sesión, sincronización e historial",R.drawable.account){accountForward("Cuenta")}
                        SettingsRow("Fuentes","Elegí dónde buscar música",R.drawable.tune){accountForward("Fuentes")}
                        SettingsRow("Mi año en WitchMusic","Resumen privado de escucha",R.drawable.graphic_eq){accountForward("Mi año")}
                    }
                    SettingsGroup("Reproductor y sonido"){
                        SettingsRow("Audio y reproducción","Calidad, ecualizador y transiciones",R.drawable.graphic_eq){accountForward("Audio y reproducción")}
                        SettingsRow("Letras","Idioma, traducción y fuentes",R.drawable.lyrics){accountForward("Letras")}
                        Row(Modifier.fillMaxWidth().padding(horizontal=14.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                            Column(Modifier.weight(1f)){
                                Label("Canvas animados",14,Ink,true,2)
                                Label("Videos externos al ampliar el reproductor. Usa datos móviles.",12,Dim,lines=5)
                            }
                            Switch(checked=canvas,onCheckedChange={canvas=it;preferences.edit().putBoolean("motion",it).apply()},colors=witchSwitchColors())
                        }
                    }
                    SettingsGroup("Biblioteca y almacenamiento"){
                        SettingsRow("Descargas y datos","Calidad, caché y ahorro de datos",R.drawable.download){accountForward("Descargas y datos")}
                        SettingsRow("Biblioteca y copias","Importar y exportar playlists",R.drawable.library){accountForward("Biblioteca y copias")}
                    }
                    SettingsGroup("En grupo"){
                        SettingsRow("Escuchar juntos","Sesiones compartidas",R.drawable.group){accountForward("Escuchar juntos")}
                    }
                    Label("Powered By The Covenant · WitchUI 4\nWitchMusic 1.1.6 · GPL-3.0\nLicencias y créditos en GitHub",11,Dim,lines=4,mod=Modifier.padding(vertical=12.dp))
                }
                else->Unit
            }
    }
    BackHandler(enabled=sheet in accountPages){accountBack()}
    BackHandler(enabled=sheet.isEmpty()&&(expanded||catalogRoute!=null||tab!=0)){if(expanded)expanded=false else if(catalogStack.isNotEmpty())backCatalog() else if(tab==3&&mode==4&&listId.isNotEmpty())listId="" else change(0)}
    Box(Modifier.fillMaxSize().background(Night).statusBarsPadding().navigationBarsPadding().imePadding()){
        Column(Modifier.fillMaxSize()){
            if(catalogRoute==null){
            Row(Modifier.fillMaxWidth().height(64.dp).background(Panel).padding(horizontal=6.dp),verticalAlignment=Alignment.CenterVertically){
                IconButton(onClick={accountRoot("Menú")}){
                    Column(verticalArrangement=Arrangement.spacedBy(4.dp)){
                        repeat(3){Box(Modifier.size(19.dp,2.dp).background(Ink,CircleShape))}
                    }
                }
                Image(painterResource(R.drawable.witchmusic_mark),contentDescription="WitchMusic",modifier=Modifier.size(28.dp))
                Spacer(Modifier.width(6.dp))
                Text(buildAnnotatedString{
                    withStyle(SpanStyle(color=Ink)){append("Witch")}
                    withStyle(SpanStyle(color=Red)){append("Music")}
                },Modifier.weight(1f),fontFamily=Face,fontWeight=FontWeight.Bold,fontSize=18.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                DownloadHeader(pending.size,downloads.values.count{it.state==Download.STATE_FAILED}){accountRoot("En progreso")}
                Spacer(Modifier.width(6.dp))
                Box(Modifier.padding(end=4.dp).size(44.dp).clip(RoundedCornerShape(12.dp)).background(Wine).clickable{accountRoot("Mi perfil")},contentAlignment=Alignment.Center){
                    if(!avatar.isNullOrBlank()||photo.isNotBlank())AsyncImage(avatar?:photo,"Perfil",Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
                    else if(signed&&name.isNotBlank())Label(name.take(1).uppercase(),16,Ink,true)
                    else Glyph(R.drawable.person,"Perfil",Color(0xffffaabb))
                }
            }
            val focus=remember{FocusRequester()}
            LaunchedEffect(tab){if(tab==4)focus.requestFocus()}
            if(tab==4)OutlinedTextField(value=query,onValueChange={query=it},singleLine=true,
                modifier=Modifier.widthIn(max=780.dp).fillMaxWidth().align(Alignment.CenterHorizontally).padding(start=16.dp,end=16.dp,top=12.dp,bottom=8.dp).focusRequester(focus),shape=RoundedCornerShape(16.dp),
                placeholder={Label("Canción o artista",14,Dim)},leadingIcon={Glyph(R.drawable.search_outline,"Buscar")},
                trailingIcon={if(query.isNotEmpty())Key(R.drawable.close,"Limpiar"){query=""}},
                colors=OutlinedTextFieldDefaults.colors(focusedTextColor=Ink,unfocusedTextColor=Ink,focusedBorderColor=Red,unfocusedBorderColor=Border4,cursorColor=Red))
            LazyColumn(Modifier.weight(1f).widthIn(max=780.dp).fillMaxWidth().align(Alignment.CenterHorizontally),state=listState,
                contentPadding=PaddingValues(16.dp,8.dp,16.dp,20.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
                if(tab==0){
                    val index=pickIndex%picks.size.coerceAtLeast(1)
                    val hero=picks.getOrNull(index)
                    item{
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Panel).clickable{query="";change(4)}.padding(14.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                            Glyph(R.drawable.search_outline,"Buscar",Red)
                            Label("Buscar canción o artista",14,Dim)
                        }
                    }
                    item{
                        Box(Modifier.fillMaxWidth().height(258.dp).clip(RoundedCornerShape(22.dp))){
                            Art(hero?.thumbnailUrl,Modifier.fillMaxSize())
                            Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0x22000000),Color(0xec160710)),Offset(850f,0f),Offset(0f,660f))))
                            Column(Modifier.align(Alignment.BottomStart).padding(21.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                                Label(if(online.isNotEmpty())"YOUTUBE MUSIC" else "WITCHMUSIC  /  INICIO",11,Color(0xffffa9bd),true)
                                Label(hero?.title?:"Tu música, a tu ritmo",31,Ink,true,2)
                                Label(hero?.byline?:if(loading)"Buscando música…" else "Abrí un archivo o buscá una canción",13,Ink)
                                Pill(if(hero==null)"Buscar" else "Escuchar",if(hero==null)R.drawable.search_outline else R.drawable.play){
                                    if(hero==null)change(4) else {start(picks,index);expanded=true}
                                }
                            }
                        }
                    }
                    val cards=picks.filterNot{it.id==hero?.id}.take(12)
                    if(cards.isNotEmpty()){
                        item{Label("Canciones recomendadas",19,Ink,true,2)}
                        item{LazyRow(horizontalArrangement=Arrangement.spacedBy(12.dp)){
                            itemsIndexed(cards,key={_,t->t.id}){i,t->
                                Column(Modifier.width(136.dp).clickable{start(cards,i);expanded=true},verticalArrangement=Arrangement.spacedBy(5.dp)){
                                    Art(t.thumbnailUrl,Modifier.size(136.dp),i)
                                    Caption(t)
                                }
                            }
                        }}
                    }
                    if(source!=1){
                        item{Label("Playlists públicas",19,Ink,true)}
                        if(publicLists.isEmpty())item{Label("Sin playlists por ahora",13,Dim)}
                        else item{MixRail(publicLists,loadingList,::playMix)}
                    }
                }
                if(tab==0&&!privateMode&&libraryPool.isNotEmpty()){
                    val nowDate=LocalDateTime.now()
                    val sorted=events.filter{ev->libraryPool.any{it.id==ev.event.songId}}
                    val week=sorted.filter{it.event.timestamp.isAfter(nowDate.minusDays(7))}.groupingBy{it.event.songId}.eachCount()
                    val matchesHour=sorted.filter{kotlin.math.abs(it.event.timestamp.hour-nowDate.hour)<=2}.map{it.event.songId}.toSet()
                    val fresh=sorted.filter{it.event.timestamp.isAfter(nowDate.minusDays(30))}.map{it.event.songId}.toSet()
                    val old=sorted.filter{it.event.timestamp.isBefore(nowDate.minusMonths(2))}.map{it.event.songId}.toSet()
                    val habits=libraryPool.map{it.byline}.toSet()
                    val decks=listOf(
                        "Tu mezcla diaria" to libraryPool.shuffled(kotlin.random.Random(nowDate.dayOfYear)),
                        "Tus obsesiones" to libraryPool.filter{it.id in week}.sortedByDescending{week[it.id]},
                        "Para esta hora" to libraryPool.filter{it.id in matchesHour},
                        "Redescubrir" to libraryPool.filter{it.id in old&&it.id !in fresh},
                        "Artistas de antes" to libraryPool.filter{it.id in old}.distinctBy{it.byline},
                        "Descubrimientos" to online.filter{it.byline !in habits&&source!=1}
                    ).filter{it.second.isNotEmpty()}
                    item{Label("WitchMix",20,Ink,true)}
                    item{LazyRow(horizontalArrangement=Arrangement.spacedBy(12.dp)){
                        itemsIndexed(decks){i,deck->
                            Column(Modifier.width(150.dp).clip(RoundedCornerShape(17.dp)).background(Panel).clickable{start(deck.second.take(40))}.padding(10.dp)){
                                Art(deck.second.first().thumbnailUrl,Modifier.fillMaxWidth().height(92.dp),i)
                                Label(deck.first,13,Ink,true,2,Modifier.padding(top=9.dp))
                            }
                        }
                    }}
                }
                item{Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                    Label(if(tab==0)"Escuchadas recientemente" else sections[tab],20,Ink,true,mod=Modifier.weight(1f))
                    if(tab==0||tab==1)Key(R.drawable.tune,"Fuentes"){sheet="Fuentes"}
                }}
                if(tab==1){
                    item{Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                        listOf("Música","Podcasts").forEachIndexed{i,n->
                            Label(n,14,Ink,true,mod=Modifier.clip(CircleShape).background(if(podcasts==(i==1))Wine else Panel).clickable{podcasts=i==1}.padding(horizontal=20.dp,vertical=14.dp))
                        }
                    }}
                    if(podcasts)item{
                        OutlinedTextField(topic,{topic=it},Modifier.fillMaxWidth(),singleLine=true,placeholder={Label("Buscar podcast o episodio",14,Dim)},leadingIcon={Glyph(R.drawable.search_outline,"Buscar",Red)},colors=OutlinedTextFieldDefaults.colors(focusedTextColor=Ink,unfocusedTextColor=Ink,focusedBorderColor=Red,unfocusedBorderColor=Wine))
                        if(episodeStatus.isNotBlank())TextButton(onClick={refresh++}){Label(episodeStatus,14,Dim,lines=3)}
                    }
                }
                if(tab==3){
                    item{Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(7.dp)){
                        listOf(4,0,1,2,3).forEach{i->val s=options[i];Label(s,12,if(mode==i)Ink else Dim,true,mod=Modifier.clip(CircleShape).background(if(i==mode)Wine else Panel).clickable{mode=i;listId=""}.padding(12.dp))}
                    }}
                    if(mode==4){
                        if(listId.isBlank()){
                            item{
                                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Brush.linearGradient(listOf(Wine,Panel))).clickable{mode=1;scope.launch{listState.scrollToItem(0)}}.padding(12.dp),verticalAlignment=Alignment.CenterVertically){
                                    Box(Modifier.size(58.dp).background(Brush.linearGradient(listOf(Red,Color(0xff9e1640))),RoundedCornerShape(16.dp)),contentAlignment=Alignment.Center){Glyph(R.drawable.favorite,"Me gusta",Ink,30)}
                                    Column(Modifier.weight(1f).padding(horizontal=14.dp)){
                                        Label("Me gusta",17,Ink,true)
                                        Label(likes.count{!hideExplicit||!it.song.explicit}.toString()+" canciones",13,Dim)
                                    }
                                    Key(R.drawable.add,"Crear playlist",Red){adding=null;draft="";sheet="Nueva playlist"}
                                }
                            }
                            item{Pill("Crear playlist",R.drawable.add){adding=null;draft="";sheet="Nueva playlist"}}
                            item{Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Panel).padding(14.dp)){
                                Row(Modifier.fillMaxWidth().clickable{syncing=!syncing}.heightIn(min=44.dp),verticalAlignment=Alignment.CenterVertically){
                                    Glyph(R.drawable.graphic_eq,"YouTube Music",Red)
                                    Label("Playlists y Me gusta",15,Ink,true,2,Modifier.weight(1f).padding(horizontal=10.dp))
                                    Box(Modifier.graphicsLayer{rotationZ=if(syncing)180f else 0f}){Glyph(R.drawable.expand_more,if(syncing)"Contraer" else "Expandir")}
                                }
                                if(syncing){if(signed){
                                    MenuLine("Actualizar ahora",R.drawable.library_add){sync.syncLikedSongs();sync.syncSavedPlaylists()}
                                    Row(verticalAlignment=Alignment.CenterVertically){
                                        Label("Al volver, cada 20 s acá y cada 90 s en otras pestañas",13,Dim,lines=4,mod=Modifier.weight(1f))
                                        Switch(checked=follow,onCheckedChange={follow=it;preferences.edit().putBoolean(syncKey,it).apply()})
                                    }
                                    Label(when(syncState.playlists){
                                        SyncStatus.Syncing->"Actualizando listas…"
                                        SyncStatus.Completed->"Consulta finalizada"
                                        is SyncStatus.Error->"Error de sincronización. Revisá la cuenta."
                                        else->"Las listas se guardan en este teléfono."
                                    },12,Dim,lines=3)
                                    MenuLine("Cuenta y sincronización",R.drawable.tune){sheet="Cuenta"}
                                }else MenuLine("Conectar YouTube Music",R.drawable.account){sheet="";overlay.showYouTubeSignInSheet()}}
                            }}
                            items(shelf,key={p->"shelf_"+p.id}){p->
                                PlaylistRow(p,looks.getValue(p.id)){
                                    listId=p.id
                                    scope.launch{listState.scrollToItem(0)}
                                    if(signed&&follow&&source!=1&&syncState.playlists!=SyncStatus.Syncing)p.playlist.browseId?.let{sync.syncPlaylist(it,p.id)}
                                }
                            }
                        }else item{Column(verticalArrangement=Arrangement.spacedBy(14.dp)){
                            val entry=lists.find{it.id==listId}
                            val look=looks[listId]?:readLook(preferences,listId)
                            Row(verticalAlignment=Alignment.CenterVertically){
                                Box(Modifier.weight(1f)){MenuLine("Volver a playlists",R.drawable.arrow_back){listId=""}}
                            }
                            val available=rows.distinctBy{it.id}.filter{it.localUri==null&&(downloads[it.id]==null||downloads[it.id]?.state==Download.STATE_FAILED)}
                            val listPending=rows.count{downloads[it.id]?.isPending()==true}
                            if(entry!=null)Column(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(23.dp))
                                    .background(Brush.linearGradient(listOf(lerp(Night,look.color,.35f),Panel))).padding(18.dp),
                                horizontalAlignment=Alignment.CenterHorizontally,
                                verticalArrangement=Arrangement.spacedBy(12.dp)
                            ){
                                Box(Modifier.clip(RoundedCornerShape(22.dp)).clickable{sheet="Personalizar"}){Sleeve(entry,look,156)}
                                Text(entry.playlist.name,fontSize=22.sp,fontWeight=FontWeight.Bold,fontFamily=Face,color=Ink,textAlign=androidx.compose.ui.text.style.TextAlign.Center,maxLines=4,overflow=TextOverflow.Ellipsis)
                                Label(rows.size.toString()+" temas · "+(rows.sumOf{it.duration.coerceAtLeast(0).toLong()}/60)+" min",13,Dim,true)
                                if(look.bio.isNotBlank())Label(look.bio,14,Ink,lines=12)
                                if(rows.isNotEmpty()){
                                    Button(onClick={dj=false;clearDJ();pc.player.shuffleModeEnabled=false;start(rows)},modifier=Modifier.fillMaxWidth().heightIn(min=52.dp),
                                        shape=RoundedCornerShape(14.dp),colors=ButtonDefaults.buttonColors(containerColor=Action4)){
                                        Glyph(R.drawable.play,"Reproducir playlist",Ink,22)
                                        Spacer(Modifier.width(9.dp));Label("Reproducir",14,Ink,true)
                                    }
                                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically){
                                        OutlinedButton(onClick={dj=false;clearDJ();pc.player.shuffleModeEnabled=false;start(rows.shuffled())},
                                            modifier=Modifier.weight(1f).heightIn(min=48.dp),shape=RoundedCornerShape(12.dp),border=BorderStroke(1.dp,Border4),contentPadding=PaddingValues(8.dp)){
                                            Glyph(R.drawable.shuffle,"Mezclar playlist",Ink,19);Spacer(Modifier.width(6.dp));Label("Mezclar",12,Ink,true)
                                        }
                                        if(available.isNotEmpty()||listPending>0)OutlinedButton(
                                            enabled=!working,onClick={
                                                if(available.isEmpty())sheet="En progreso"
                                                else if(!working){
                                                    working=true
                                                    scope.launch{
                                                        try{
                                                            var count=0
                                                            for(t in available){
                                                                if(runCatching{enqueue(t)}.isSuccess)count++
                                                                delay(55)
                                                            }
                                                            message("Enviadas a descargas · "+count+" de "+available.size)
                                                        }finally{working=false}
                                                    }
                                                }
                                            },
                                            modifier=Modifier.weight(1f).heightIn(min=48.dp),shape=RoundedCornerShape(12.dp),border=BorderStroke(1.dp,Border4),contentPadding=PaddingValues(8.dp)){
                                            Glyph(R.drawable.download,"Descargas de playlist",Red,19);Spacer(Modifier.width(6.dp))
                                            Label(if(working)"Enviando…" else if(available.isEmpty())"En curso" else "Descargar",12,Ink,true)
                                        }
                                    }
                                    if(available.isEmpty()&&listPending==0&&rows.all{it.localUri!=null||downloads[it.id]?.state==Download.STATE_COMPLETED}){
                                        Label("Disponible sin conexión",12,Dim)
                                    }
                                }
                                TextButton(onClick={sheet="Personalizar"},modifier=Modifier.heightIn(min=48.dp)){Label("Personalizar playlist",13,Ink,true)}
                            }
                            if(entry!=null){
                                val remoteId=entry.playlist.browseId
                                when{
                                    !signed->MenuLine("Conectar YouTube Music",R.drawable.account){sheet="";overlay.showYouTubeSignInSheet()}
                                    remoteId!=null->MenuLine("Actualizar desde YouTube Music",R.drawable.library_add){sync.syncPlaylist(remoteId,entry.id)}
                                    else->MenuLine("Guardar en YouTube Music",R.drawable.library_add){sheet="Vincular playlist"}
                                }
                            }
                        }}
                    }else if(mode==1)item{
                        Row(verticalAlignment=Alignment.CenterVertically){
                            Box(Modifier.weight(1f)){MenuLine("Mis playlists",R.drawable.arrow_back){mode=4}}
                            if(signed)TextButton(enabled=syncState.likedSongs!=SyncStatus.Syncing,onClick={sync.syncLikedSongs()}){Label("Actualizar",14,Red,true)}
                            else TextButton(onClick={overlay.showYouTubeSignInSheet()}){Label("Conectar",14,Red,true)}
                        }
                        Label(when{
                            !signed->"Conectá YouTube Music para sincronizar tus Me gusta."
                            syncState.likedSongs==SyncStatus.Syncing->"Actualizando Me gusta…"
                            syncState.likedSongs is SyncStatus.Error->"No se pudo actualizar. Intentá de nuevo."
                            else->rows.size.toString()+" canciones · "+if(follow&&source!=1)"Sincronización activa" else "Actualización manual"
                        },13,Dim,lines=3)
                    }else if(mode==2)item{Pill(if(importing)"Importando…" else "Abrir audio local",R.drawable.add){if(!importing)picker.launch(arrayOf("audio/*"))}}
                }
                if(tab==2)item{
                    Column(verticalArrangement=Arrangement.spacedBy(12.dp)){
                        Label(if(source==1)"Tu música local" else "Elegí un mood, una playlist o una canción para iniciar la radio.",14,Dim,lines=3)
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)){
                            if(track!=null&&track.localUri==null)Button(onClick={start(listOf(track),radio=true);expanded=true},modifier=Modifier.weight(1f).heightIn(min=54.dp),colors=ButtonDefaults.buttonColors(containerColor=Wine),contentPadding=PaddingValues(8.dp)){
                                Glyph(R.drawable.radio,"Radio de esta canción",Red,20);Spacer(Modifier.width(6.dp));Label("Crear radio",13,Ink,true,2)
                            }
                            if(eligible.isNotEmpty())Button(onClick={start(eligible.shuffled())},modifier=Modifier.weight(1f).heightIn(min=54.dp),colors=ButtonDefaults.buttonColors(containerColor=Wine),contentPadding=PaddingValues(8.dp)){
                                Glyph(R.drawable.shuffle,"Mezcla de biblioteca",Red,20);Spacer(Modifier.width(6.dp));Label("Mezclar",13,Ink,true,2)
                            }
                        }
                    }
                }
                if(tab==2&&source!=1){
                    item{LazyRow(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                        items(moods.keys.toList()){m->
                            Label(m,13,if(mood==m)Ink else Dim,true,mod=Modifier.clip(CircleShape).background(if(mood==m)Wine else Panel).clickable{mood=m}.padding(14.dp))
                        }
                    }}
                    if(radioLoading)item{LinearProgressIndicator(Modifier.fillMaxWidth(),color=Red)}
                    for(community in listOf(false,true)){
                        val mixes=moodCache[mood+community].orEmpty()
                        if(mixes.isNotEmpty()){
                            item{Label(if(community)"De la comunidad" else "Playlists · "+mood,19,Ink,true,2)}
                            item{key(mood,community){MixRail(mixes,loadingList,::playMix)}}
                        }
                    }
                    if(!radioLoading&&(!moodCache.containsKey(mood+true)||!moodCache.containsKey(mood+false)))item{
                        TextButton(onClick={radioRetry++}){Label("Volver a buscar playlists",13,Red)}
                    }
                    item{Label(if(songCache.containsKey(mood))"Canciones · "+mood else "Canciones sueltas",19,Ink,true)}
                }
                if(!podcastTab&&(looking||loading&&tab<3))item{LinearProgressIndicator(Modifier.fillMaxWidth(),color=Red,trackColor=Wine)}
                if(!podcastTab&&(failed||(!loading&&online.isEmpty()&&source!=1&&tab<3)))item{
                    Row(verticalAlignment=Alignment.CenterVertically){
                        Label(if(failed)"No se pudo consultar YouTube Music." else "Sin sugerencias en línea. Podés buscar por título.",13,Dim,lines=3,mod=Modifier.weight(1f))
                        TextButton(onClick={refresh++}){Label("Reintentar",13,Red,true)}
                    }
                }
                if(!podcastTab&&rows.isEmpty()&&!looking&&!loading&&!(tab==3&&mode==4&&listId.isBlank()))item{
                    Label(when(tab){0->if(privateMode)"El modo privado está activo: las nuevas escuchas no se guardan." else if(source!=0)"No hay escuchas recientes en esta fuente." else "Escuchá una canción durante unos segundos y aparecerá acá.";3->"Todavía no hay canciones en esta lista.";4->if(query.length<2)"Escribí al menos dos caracteres." else "No hay coincidencias." else->"Abrí tu biblioteca o buscá música para escuchar."},14,Dim,lines=3)
                }
                itemsIndexed(rows){i,t->
                    Row(Modifier.fillMaxWidth().clickable{if(podcastTab){dj=false;clearDJ();episode=t.id;pc.player.shuffleModeEnabled=false;start(listOf(t));expanded=true}
                        else{episode="";start(rows,i,tab==2&&source!=1);if(tab==2)expanded=true}},verticalAlignment=Alignment.CenterVertically){
                        Art(t.thumbnailUrl,Modifier.size(52.dp),i)
                        Column(Modifier.weight(1f).padding(horizontal=12.dp)){
                            if(tab==4){
                                val release=t.catalogAlbum()
                                Label(t.title,13,Ink,true,1,if(release!=null)Modifier.clickable(onClickLabel="Abrir álbum"){openAlbum(release)}.padding(vertical=2.dp) else Modifier)
                                if(t.artists.isEmpty())Label(t.byline,11,Dim)
                                else FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)){
                                    t.artists.forEach{a->Label(a.name,11,Red,lines=1,mod=Modifier.clickable(onClickLabel="Abrir artista"){openArtist(a,if(t.localUri!=null)t.thumbnailUrl else null,t.localUri==null)}.padding(vertical=3.dp))}
                                }
                            }else Caption(t)
                            if(podcastTab){
                                val pos=if(privateMode)0L else preferences.getLong("podcast_"+t.id,0L)
                                Label(if(pos>0)"Retomar · "+clock(pos) else if(t.duration>0)clock(t.duration*1000L) else "Episodio",12,Red)
                            }
                        }
                        if(track?.id==t.id)Box(Modifier.padding(end=6.dp)){Glyph(R.drawable.graphic_eq,"Actual",Red,17)}
                        Row(horizontalArrangement=Arrangement.spacedBy(7.dp),verticalAlignment=Alignment.CenterVertically){
                            if(t.localUri==null)DownloadKey(downloads[t.id],{cache(t)},{sheet="En progreso"})
                            WaveActionKey(R.drawable.playlist_add,"Agregar a playlist o cola"){adding=t;sheet="Agregar a…"}
                        }
                    }
                }
            }
            }else key(catalogRoute){
                CatalogScreen(catalogRoute,library+history+listOfNotNull(track),catalogCache,source!=1,hideExplicit,track?.id,downloads,
                    onBack=::backCatalog,onPlay={songs,index->start(songs,index);expanded=true},
                    onAlbum=::openAlbum,onSection={openCatalog(catalogRoute.copy(sectionKey=it))},onArtist=::openArtist,onDownload=::cache,onProgress={sheet="En progreso"},
                    onAdd={adding=it;sheet="Agregar a…"},listState=catalogListStates.getOrPut(catalogRoute){LazyListState()},mod=Modifier.weight(1f).widthIn(max=780.dp).align(Alignment.CenterHorizontally))
            }
            if(room.status.isNotEmpty())TextButton(onClick={sheet="Escuchar juntos"}){Label(room.status,12,Red,lines=2)}
            if(error!=null)Label("Error de reproducción. Probá otra pista o revisá la conexión.",12,Red,lines=2,mod=Modifier.padding(horizontal=18.dp))
            if(track!=null)BoxWithConstraints(Modifier.fillMaxWidth()){
                val roomy=maxWidth>=390.dp
                Row(Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=8.dp).clip(RoundedCornerShape(20.dp))
                    .background(Brush.linearGradient(listOf(lerp(Night,accent,.24f),Panel,Night))).border(1.dp,accent.copy(alpha=.32f),RoundedCornerShape(23.dp))
                    .clickable{expanded=true}.padding(horizontal=10.dp,vertical=9.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                    Art(track.thumbnailUrl,Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)))
                    Column(Modifier.weight(1f)){
                        Caption(track)
                        if(state==Player.STATE_BUFFERING)Label("Cargando audio…",11,Red,lines=1)
                        Spacer(Modifier.height(5.dp))
                        val stateMini by pc.progressState.collectAsState()
                        Box(Modifier.fillMaxWidth().height(2.dp).background(Ink.copy(alpha=.15f),CircleShape)){
                            Box(Modifier.fillMaxWidth((stateMini.position.toFloat()/stateMini.duration.coerceAtLeast(1L)).coerceIn(0f,1f)).fillMaxHeight().background(accent,CircleShape))
                        }
                    }
                    Row(horizontalArrangement=Arrangement.spacedBy(7.dp),verticalAlignment=Alignment.CenterVertically){
                        if(roomy)IconButton(onClick={pc.toggleLike()},modifier=Modifier.size(48.dp)){Glyph(likeIcon,likeLabel,likeColor,22)}
                        IconButton(onClick={pc.togglePlayPause()},modifier=Modifier.size(48.dp)){
                            Box(Modifier.size(42.dp).background(accent,CircleShape),contentAlignment=Alignment.Center){Glyph(playIcon,playLabel,Night,23)}
                        }
                        IconButton(onClick={if(dj&&!privateMode&&pc.player.currentPosition<20000L)skipped.add(track.id);pc.seekToNext()},modifier=Modifier.size(48.dp)){Glyph(R.drawable.skip_next,"Siguiente",Ink,22)}
                    }
                }
            }
            Row(Modifier.fillMaxWidth().height(66.dp).background(Panel).padding(horizontal=4.dp,vertical=3.dp),verticalAlignment=Alignment.CenterVertically){
                sections.forEachIndexed{i,s->
                    val c=if(i==tab)Red else Dim
                    Column(Modifier.weight(1f).fillMaxHeight().padding(horizontal=2.dp).clip(RoundedCornerShape(12.dp)).background(if(i==tab)Wine else Panel).clickable{if(i==3){mode=4;listId=""};change(i)},horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
                        Glyph(symbols[i],s,c,22);Spacer(Modifier.height(4.dp));Label(s,10,c)
                    }
                }
            }
        }
        AnimatedVisibility(visible=expanded&&track!=null,enter=slideInVertically(tween(180)){it/8}+fadeIn(tween(150)),exit=slideOutVertically(tween(160)){it/8}+fadeOut(tween(150))){
            if(track!=null)BoxWithConstraints(Modifier.fillMaxSize().background(Night).clickable(enabled=false){}){
                val playSize=minOf(if(driving)96.dp else 74.dp,maxWidth*.23f)
                val side=when{driving->112.dp;style==2->maxHeight*.21f;style==1->minOf(maxWidth,maxHeight*.5f);else->minOf(maxWidth*1.12f,maxHeight*.56f)}
                val breathing=(maxHeight*.038f).coerceIn(14.dp,40.dp)
                val wideCover=maxWidth>side*1.2f
                AsyncImage(model=track.thumbnailUrl,contentDescription=null,contentScale=ContentScale.Crop,modifier=Modifier.matchParentSize().graphicsLayer{scaleX=-1.16f;scaleY=1.16f}.blur(32.dp))
                Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Night.copy(alpha=.10f),Night.copy(alpha=.60f),Night))).verticalScroll(rememberScrollState()),horizontalAlignment=Alignment.CenterHorizontally){
                Box(Modifier.fillMaxWidth().height(side).pointerInput(track.id){
                    var dx=0f
                    detectHorizontalDragGestures(onDragStart={dx=0f},onDragEnd={
                        if(dx>72.dp.toPx())pc.skipToPreviousSong()
                        if(dx< -72.dp.toPx())pc.seekToNext()
                    }){change,amount->change.consume();dx+=amount}
                }){
                    if(style==1&&!driving)Box(Modifier.align(Alignment.Center).padding(top=44.dp).size(side-56.dp).clip(RoundedCornerShape(22.dp))){
                        Art(track.thumbnailUrl,Modifier.fillMaxSize())
                    }else if(style==2||driving)Box(Modifier.align(Alignment.BottomCenter)){Art(track.thumbnailUrl,Modifier.size(64.dp).clip(CircleShape))}
                    else {
                    if(track.thumbnailUrl.isNullOrBlank())Art(null,Modifier.fillMaxSize())
                    else AsyncImage(track.thumbnailUrl,"Portada de "+track.title,Modifier.fillMaxSize().graphicsLayer{compositingStrategy=CompositingStrategy.Offscreen}.drawWithContent{
                        drawContent()
                        drawRect(Brush.verticalGradient(0f to Color.Black,.68f to Color.Black,1f to Color.Transparent),blendMode=BlendMode.DstIn)
                    },contentScale=if(wideCover) ContentScale.Fit else ContentScale.Crop)
                    if(canvas&&source!=1&&track.localUri==null&&extrasReady)ArtLoop(track,playing,Modifier.matchParentSize().graphicsLayer{compositingStrategy=CompositingStrategy.Offscreen}.drawWithContent{
                        drawContent()
                        drawRect(Brush.verticalGradient(0f to Color.Black,.68f to Color.Black,1f to Color.Transparent),blendMode=BlendMode.DstIn)
                    })
                    }
                    Box(Modifier.matchParentSize().background(Brush.verticalGradient(0f to Color.Black.copy(alpha=.5f),.17f to Color.Transparent,.67f to Color.Transparent,1f to Color.Transparent)))
                Row(Modifier.fillMaxWidth().padding(horizontal=14.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween){
                    Key(R.drawable.expand_more,"Minimizar"){expanded=false}
                    Label(if(state==Player.STATE_BUFFERING)"CARGANDO…" else if(playing)"REPRODUCIENDO" else "EN PAUSA",11,Color(0xffffaabb),true)
                    Key(R.drawable.queue_music,"Cola"){accountRoot("Cola")}
                }
                }
                Column(Modifier.fillMaxWidth().padding(horizontal=22.dp),horizontalAlignment=Alignment.CenterHorizontally){
                Spacer(Modifier.height(breathing))
                Row(verticalAlignment=Alignment.CenterVertically){
                    Column(Modifier.weight(1f)){
                        val release=track.catalogAlbum()?:song?.takeIf{it.id==track.id}?.toMediaMetadata()?.catalogAlbum()
                        Label(track.title,24,Ink,true,3,if(release!=null)Modifier.clickable(onClickLabel="Abrir álbum"){openAlbum(release)}.padding(vertical=4.dp) else Modifier)
                        if(track.artists.isEmpty())Label(track.byline,15,Dim)
                        else FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(2.dp)){
                            track.artists.forEach{a->
                                Label(a.name,15,Red,false,2,Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClickLabel="Abrir artista"){openArtist(a,if(track.localUri!=null)track.thumbnailUrl else null,track.localUri==null)}.padding(vertical=6.dp,horizontal=2.dp))
                            }
                        }
                    }
                    Key(likeIcon,likeLabel,likeColor){pc.toggleLike()}
                }
                if(error!=null)Label("No se pudo reproducir. Probá otra canción.",13,Red,lines=2)
                Spacer(Modifier.height(16.dp))
                key(track.id){WaveProgress(pc,accent)}
                Spacer(Modifier.height(breathing))
                val random by pc.shuffleModeEnabled.collectAsState()
                val loop by pc.repeatMode.collectAsState()
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
                    Box{
                        Key(R.drawable.shuffle,if(dj)"WitchDJ activo" else if(random)"Activar WitchDJ" else "Aleatorio",if(random||dj)accent else Ink){
                            runPlayer{
                                when{
                                    dj->{dj=false;clearDJ();pc.player.shuffleModeEnabled=false;message("En orden")}
                                    random->{pc.player.shuffleModeEnabled=false;pc.player.repeatMode=Player.REPEAT_MODE_OFF;dj=true;cycle++;message("WitchDJ")}
                                    else->{pc.player.shuffleModeEnabled=true;message("Aleatorio")}
                                }
                            }
                        }
                        if(dj)Label("✦",15,Red,true,mod=Modifier.align(Alignment.TopEnd))
                    }
                    Key(R.drawable.skip_previous,"Anterior"){pc.skipToPreviousSong()}
                    Box(Modifier.size(playSize).background(Brush.linearGradient(listOf(lerp(accent,Color.White,.34f),accent)),CircleShape).clip(CircleShape).clickable{pc.togglePlayPause()},contentAlignment=Alignment.Center){Glyph(playIcon,playLabel,Night,if(driving)46 else 36)}
                    Key(R.drawable.skip_next,"Siguiente"){if(dj&&!privateMode&&pc.player.currentPosition<20000L)skipped.add(track.id);pc.seekToNext()}
                    Key(if(loop==Player.REPEAT_MODE_ONE)R.drawable.repeat_one else R.drawable.repeat,"Repetir",if(loop==0)Ink else Red){
                        runPlayer{pc.player.repeatMode=when(loop){Player.REPEAT_MODE_OFF->Player.REPEAT_MODE_ALL;Player.REPEAT_MODE_ALL->Player.REPEAT_MODE_ONE;else->Player.REPEAT_MODE_OFF}}
                    }
                }
                if(dj)Row(verticalAlignment=Alignment.CenterVertically){
                    Label("✦ WitchDJ · "+feedback,12,accent,true,2,Modifier.weight(1f))
                    TextButton(onClick={clearDJ();cycle++}){Label("Cambiar ambiente",12,Ink)}
                }
                Spacer(Modifier.height(breathing))
                if(driving)Pill("Salir de conducción",R.drawable.close){driving=false}
                else BoxWithConstraints(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Panel).padding(12.dp)){
                    val count=if(track.localUri==null)5 else 4
                    val columns=if(maxWidth>=56.dp*count+8.dp*(count-1))count else minOf(3,count)
                    val cell=(maxWidth-8.dp*(columns-1))/columns
                    val keyMod=Modifier.fillMaxWidth().height(48.dp)
                    FlowRow(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp,Alignment.CenterHorizontally),
                        verticalArrangement=Arrangement.spacedBy(10.dp),maxItemsInEachRow=columns){
                        PlayerTool("Tiempo",cell){WaveActionKey(R.drawable.timer,"Temporizador",mod=keyMod){sheet="Temporizador"}}
                        if(track.localUri==null)PlayerTool("Descarga",cell){DownloadKey(downloads[track.id],{cache(track)},{sheet="En progreso"},keyMod)}
                        PlayerTool("Detener",cell){IconButton(onClick={pc.pause();pc.seekTo(0)},modifier=keyMod.clip(RoundedCornerShape(12.dp)).background(Surface4).border(1.dp,Border4,RoundedCornerShape(12.dp))){
                            Box(Modifier.size(16.dp).clip(RoundedCornerShape(3.dp)).background(Ink).semantics{contentDescription="Detener"})
                        }}
                        PlayerTool("Juntos",cell){WaveActionKey(R.drawable.group,"Escuchar juntos",mod=keyMod){sheet="Escuchar juntos"}}
                        PlayerTool("Compartir",cell){WaveActionKey(R.drawable.share,"Compartir",mod=keyMod){
                            val text=track.title+" · "+track.byline+if(track.localUri==null)" https://music.youtube.com/watch?v="+android.net.Uri.encode(track.id) else ""
                            context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,text),"Compartir"))
                        }}
                    }
                }
                if(track.localUri==null)downloads[track.id]?.let{d->
                    Label(when(d.state){
                        Download.STATE_COMPLETED->"Disponible sin conexión"
                        Download.STATE_FAILED->"Falló la descarga. Tocá descargar para reintentar."
                        Download.STATE_DOWNLOADING->if(d.percentDownloaded>=0)"Descargando · "+d.percentDownloaded.toInt()+" %" else "Descargando…"
                        else->"Descarga en espera"
                    },12,Dim,lines=2)
                }
                Spacer(Modifier.height(24.dp))
                if(showLyrics&&!driving&&episode!=track.id&&extrasReady)LyricsCard(pc,track)
                }
                }
            }
        }
        AnimatedContent(
            targetState=sheet.takeIf{it in accountPages}.orEmpty(),
            modifier=Modifier.matchParentSize(),
            transitionSpec={
                val distance=if(initialState.isEmpty()||targetState.isEmpty())18 else 36
                (fadeIn(tween(160))+slideInHorizontally(tween(200)){it/distance}).togetherWith(
                    fadeOut(tween(130))+slideOutHorizontally(tween(180)){-it/distance})
            },label="Navegación de perfil y configuración"
        ){page->
            if(page.isNotEmpty()){
                Column(Modifier.fillMaxSize().background(Night).semantics{paneTitle=accountTitle(page)}){
                    Row(Modifier.fillMaxWidth().background(Night).padding(start=if(accountTrail.isEmpty())16.dp else 2.dp,end=4.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(2.dp)){
                        if(accountTrail.isNotEmpty())CompactHeaderKey(R.drawable.arrow_back,"Volver"){accountBack()}
                        Text(accountTitle(page),modifier=Modifier.weight(1f),fontFamily=Face,fontWeight=FontWeight.Bold,fontSize=19.sp,color=Ink,maxLines=2,overflow=TextOverflow.Ellipsis)
                        CompactHeaderKey(R.drawable.close,"Cerrar"){sheet="";accountTrail=emptyList()}
                    }
                    HorizontalDivider(color=Border4)
                    Column(Modifier.weight(1f).widthIn(max=760.dp).fillMaxWidth().align(Alignment.CenterHorizontally).padding(horizontal=16.dp,vertical=14.dp)){
                        sheetBody(page)
                    }
                }
            }
        }
    }
    if(sheet.isNotEmpty()&&sheet !in accountPages)ModalBottomSheet(onDismissRequest={sheet=""},containerColor=Panel,contentColor=Ink,sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true)){
        Column(Modifier.fillMaxWidth().padding(horizontal=22.dp).navigationBarsPadding()){
            Row(verticalAlignment=Alignment.CenterVertically){
                Label(sheet,22,Ink,true,mod=Modifier.weight(1f))
                CompactHeaderKey(R.drawable.close,"Cerrar"){sheet=""}
            }
            sheetBody(sheet)
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable fun WaveBrand(){
    Row(verticalAlignment=Alignment.CenterVertically){
        Image(painterResource(R.drawable.witchmusic_mark),contentDescription="WitchMusic",modifier=Modifier.size(36.dp))
        Spacer(Modifier.width(8.dp))
        Text(buildAnnotatedString{
            withStyle(SpanStyle(color=Ink)){append("Witch")}
            withStyle(SpanStyle(color=Red)){append("Music")}
        },fontFamily=Face,fontWeight=FontWeight.Bold,fontSize=26.sp,maxLines=1)
    }
}

@Composable fun WaveWelcome(onNew:()->Unit,onReturning:(()->Unit)?=null){
    Column(Modifier.fillMaxSize().background(Night).statusBarsPadding().navigationBarsPadding()
        .verticalScroll(rememberScrollState()).padding(26.dp),
        verticalArrangement=Arrangement.spacedBy(22.dp),horizontalAlignment=Alignment.CenterHorizontally){
        WaveBrand()
        Art(null,Modifier.fillMaxWidth().aspectRatio(1.4f))
        Label(if(onReturning==null)"Tu música, a tu ritmo." else "Tu biblioteca",24,Ink,true,2)
        Label(if(onReturning==null)"Buscá en YouTube Music o escuchá los archivos de tu teléfono. Podés conectar tu cuenta desde el menú." else "Empezá de cero o recuperá una copia de seguridad compatible.",15,Ink,false,6)
        Pill(if(onReturning==null)"Continuar" else "Empezar",R.drawable.play,onNew)
        if(onReturning!=null) Pill("Restaurar copia",R.drawable.add,onReturning)
        Label("Powered By The Covenant · WitchUI 4",12,Red,true,2)
    }
}

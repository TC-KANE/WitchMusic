// WitchWave 0.8.0 · THE COVENANT · GPL-3.0
package com.mochyy.mochymusic

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.mochyy.mochymusic.ui.screens.devices.rememberDevicesLink
import com.mochyy.mochymusic.ui.screens.devices.showDeviceIntegration
import com.mochyy.mochymusic.ui.screens.settings.importsync.rememberYouTubeSignedIn
import com.mochyy.mochymusic.ui.screens.settings.importsync.showYouTubeSignInSheet
import com.mochyy.mochymusic.utils.rememberPreference
import com.music.innertube.YouTube
import com.music.innertube.models.SongItem
import kotlinx.coroutines.*
import kotlin.math.sin
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.draw.blur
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

private val Ink=Color(0xfffaf6f4)
private val Dim=Color(0xffc1b7c1)
private val Red=Color(0xffff4567)
private val Night=Color(0xff0a090c)
private val Panel=Color(0xff19151b)
private val Wine=Color(0xff401724)
private val Face=FontFamily(Font(R.font.wave500,FontWeight.Normal),Font(R.font.wave700,FontWeight.Bold))
private val MediaMetadata.byline get()=artists.joinToString(", "){it.name}.ifBlank { if(localUri!=null)"Archivo local" else "YouTube Music" }
private val sections=listOf("Inicio","Explorar","Radio","Biblioteca","Buscar")
private val symbols=listOf(R.drawable.home_outlined,R.drawable.explore_outlined,R.drawable.radio,R.drawable.library_music_outlined,R.drawable.search_outline)
private fun clock(ms:Long):String {
    val seconds=ms.coerceAtLeast(0)/1000
    return "${seconds/60}:"+ (seconds%60).toString().padStart(2,'0')
}
@Composable private fun Label(s:String,size:Int=14,color:Color=Ink,bold:Boolean=false,lines:Int=1,mod:Modifier=Modifier){
    Text(s,modifier=mod,fontSize=size.sp,lineHeight=(size*1.25).sp,color=color,fontFamily=Face,
        fontWeight=if(bold)FontWeight.Bold else FontWeight.Normal,maxLines=lines,overflow=TextOverflow.Ellipsis)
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
@Composable private fun Pill(name:String,id:Int,action:()->Unit){
    Row(Modifier.clip(CircleShape).background(Color(0xffcd2045)).clickable(onClick=action).padding(horizontal=16.dp,vertical=12.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)){
        Glyph(id,name,Ink,18);Label(name,13,Ink,true)
    }
}
@Composable private fun Art(url:String?,mod:Modifier,seed:Int=0){
    Box(mod.clip(RoundedCornerShape(14.dp))){
        Canvas(Modifier.matchParentSize()){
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
        if(!url.isNullOrBlank()) AsyncImage(model=url,contentDescription=null,contentScale=ContentScale.Crop,modifier=Modifier.matchParentSize())
    }
}
@Composable private fun Caption(track:MediaMetadata,mod:Modifier=Modifier,large:Boolean=false){
    Column(mod){Label(track.title,if(large)24 else 13,Ink,true,if(large)3 else 1);Label(track.byline,if(large)15 else 11,Dim)}
}
@Composable private fun WaveProgress(pc:PlayerConnection){
    val progress by pc.progressState.collectAsState()
    var drag by remember {mutableStateOf<Float?>(null)}
    val duration=progress.duration.coerceAtLeast(0)
    val fraction=drag?:if(duration>0)(progress.position.toFloat()/duration).coerceIn(0f,1f) else 0f
    Slider(value=fraction,onValueChange={drag=it},enabled=duration>0,
        onValueChangeFinished={drag?.let{pc.seekTo((duration*it).toLong())};drag=null},
        colors=SliderDefaults.colors(thumbColor=Red,activeTrackColor=Red,inactiveTrackColor=Color(0xff544652)))
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
        Label(clock((fraction*duration).toLong()),12,Dim);Label(clock(duration),12,Dim)
    }
}
@Composable private fun MenuLine(name:String,id:Int,click:()->Unit){
    Row(Modifier.fillMaxWidth().clickable(onClick=click).padding(vertical=14.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(15.dp)){
        Glyph(id,name,Red,22);Label(name,15,lines=2)
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun WitchWave(nav:NavHostController){
    val pc=LocalPlayerConnection.current
    if(pc==null){
        Box(Modifier.fillMaxSize().background(Night),contentAlignment=Alignment.Center){CircularProgressIndicator(color=Red)}
        return
    }
    val context=LocalContext.current
    val db=LocalDatabase.current
    val scope=rememberCoroutineScope()
    val overlay=LocalZoomOutOverlayState.current
    val devices=rememberDevicesLink()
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
    val members by remember(db,listId){db.playlistSongs(listId)}.collectAsState(initial=emptyList())
    val room=remember(pc){WaveRoom(pc,scope)}
    DisposableEffect(room){onDispose{room.close()}}
    val preferences=remember(context,name){context.getSharedPreferences("wave_ui",0)}
    val email by rememberPreference(AccountEmailKey,"")
    val syncKey="follow:"+email.ifBlank{name}
    var follow by remember(syncKey){mutableStateOf(preferences.getBoolean(syncKey,false))}
    val library=remember(saved,local,likes,offline){(saved.asReversed()+local+likes.asReversed()+offline).distinctBy{it.id}.map{it.toMediaMetadata()}}
    val history=remember(recent){recent.map{it.toMediaMetadata()}}
    val track=now
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var mode by rememberSaveable { mutableIntStateOf(0) }
    var expanded by rememberSaveable { mutableStateOf(false) }
    var sheet by remember {mutableStateOf("")}
    var query by rememberSaveable {mutableStateOf("")}
    var refresh by remember {mutableIntStateOf(0)}
    var loading by remember {mutableStateOf(false)}
    var looking by remember {mutableStateOf(false)}
    var online by remember {mutableStateOf<List<MediaMetadata>>(emptyList())}
    var matches by remember {mutableStateOf<List<MediaMetadata>>(emptyList())}
    var failed by remember {mutableStateOf(false)}
    var importing by remember {mutableStateOf(false)}
    var source by rememberSaveable { mutableIntStateOf(0) }
    var avatar by remember(signed,name,source){mutableStateOf<String?>(null)}
    LaunchedEffect(signed,name,source){
        if(signed && source!=1) avatar=withContext(Dispatchers.IO){YouTube.accountInfo().getOrNull()?.thumbnailUrl}
    }
    val listState=rememberLazyListState()
    fun message(text:String){Toast.makeText(context,text,Toast.LENGTH_SHORT).show()}
    fun change(i:Int){
        tab=i;sheet="";expanded=false
        scope.launch{listState.scrollToItem(0)}
    }
    fun runPlayer(block:()->Unit){runCatching(block).onFailure{message("No se pudo iniciar la reproducción.")}}
    fun start(items:List<MediaMetadata>,index:Int=0,radio:Boolean=false){
        val item=items.getOrNull(index)?:return
        runPlayer{
            if(radio&&item.localUri==null)pc.playQueue(YouTubeQueue.radio(item))
            else{
                val from=(index-50).coerceAtLeast(0)
                val window=items.drop(from).take(200)
                pc.playQueue(ListQueue("WitchWave",window.map{it.toMediaItem()},index-from))
            }
        }
    }
    LaunchedEffect(openWavePlayer.value,track?.id){
        if(openWavePlayer.value&&track!=null){sheet="";expanded=true;openWavePlayer.value=false}
    }
    LaunchedEffect(signed,follow,source,syncKey,lifecycle,tab==3&&mode==4){
        if(signed&&follow&&source!=1)lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED){
            while(isActive){
                if(sync.syncState.value.playlists!=SyncStatus.Syncing && sync.syncState.value.overallStatus!=SyncStatus.Syncing)sync.syncSavedPlaylists()
                delay(if(tab==3&&mode==4)20000L else 90000L)
            }
        }
    }
    fun cache(t:MediaMetadata){
        if(t.localUri!=null){message("Ya está en tu dispositivo.");return}
        val d=downloads[t.id]
        if(d!=null&&d.state!=Download.STATE_FAILED){
            message(if(d.state==Download.STATE_COMPLETED)"Ya está descargada." else "Descarga en curso o en espera.");return
        }
        runCatching{
            db.transaction{insert(t)}
            val req=DownloadRequest.Builder(t.id,android.net.Uri.parse(t.id)).setCustomCacheKey(t.id).setData(t.title.toByteArray()).build()
            DownloadService.sendAddDownload(context,ExoDownloadService::class.java,req,false)
        }.onSuccess{message("Agregada a Descargas")}.onFailure{message("No se pudo iniciar la descarga.")}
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
    LaunchedEffect(refresh,signed,hideExplicit,source){
        online=emptyList();loading=source!=1
        if(loading){
            online=withContext(Dispatchers.IO){
                runCatching{YouTube.home().getOrNull()?.sections.orEmpty().flatMap{it.items}.filterIsInstance<SongItem>()
                    .distinctBy{it.id}.map{it.toMediaMetadata()}.filterNot{hideExplicit&&it.explicit}.take(75)}.getOrDefault(emptyList())
            }
            loading=false
        }
    }
    LaunchedEffect(query,tab,source,hideExplicit,refresh){
        matches=emptyList();failed=false;looking=false
        val q=query.trim()
        if(tab!=4||q.length<2||source==1)return@LaunchedEffect
        looking=true;delay(400)
        val result=withContext(Dispatchers.IO){
            runCatching{YouTube.search(q,YouTube.SearchFilter.FILTER_SONG).getOrThrow().items.filterIsInstance<SongItem>()
                .map{it.toMediaMetadata()}.filterNot{hideExplicit&&it.explicit}}.getOrNull()
        }
        failed=result==null;matches=result.orEmpty();looking=false
    }
    val eligible=remember(library,source,hideExplicit){library.filter{(!hideExplicit||!it.explicit)&&(source==0||((it.localUri!=null)==(source==1)))}}
    val recentTracks=history.filter{(!hideExplicit||!it.explicit)&&(source==0||((it.localUri!=null)==(source==1)))}
    val picks=(online+recentTracks+eligible).distinctBy{it.id}
    val options=listOf("Todo","Favoritos","Archivos","Descargas","Playlists")
    val rows=when(tab){
        0->recentTracks.ifEmpty{picks.take(14)}
        1->picks
        2->picks.filter{it.localUri==null}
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
    val playIcon=if(playing)R.drawable.pause else R.drawable.play
    val playLabel=if(playing)"Pausar" else "Reproducir"
    val likeIcon=if(liked)R.drawable.favorite else R.drawable.favorite_border
    val likeColor=if(liked)Red else Ink
    val likeLabel=if(liked)"Quitar de favoritos" else "Agregar a favoritos"
    BackHandler(enabled=expanded||tab!=0){if(expanded)expanded=false else if(tab==3&&mode==4&&listId.isNotEmpty())listId="" else change(0)}
    Box(Modifier.fillMaxSize().background(Night).statusBarsPadding().navigationBarsPadding().imePadding()){
        Column(Modifier.fillMaxSize()){
            Row(Modifier.fillMaxWidth().height(64.dp).padding(horizontal=6.dp),verticalAlignment=Alignment.CenterVertically){
                IconButton(onClick={sheet="Menú"}){
                    Column(verticalArrangement=Arrangement.spacedBy(4.dp)){
                        repeat(3){Box(Modifier.size(19.dp,2.dp).background(Ink,CircleShape))}
                    }
                }
                Glyph(R.drawable.graphic_eq,"WitchWave",Red,30)
                Spacer(Modifier.width(6.dp))
                Label("Witch",20,Ink,true);Label("Wave",20,Red,true)
                Spacer(Modifier.weight(1f))
                Box(Modifier.padding(end=10.dp).size(40.dp).clip(CircleShape).background(Wine).clickable{sheet="Menú"},contentAlignment=Alignment.Center){
                    if(!avatar.isNullOrBlank()||photo.isNotBlank())AsyncImage(avatar?:photo,"Perfil",Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
                    else if(signed&&name.isNotBlank())Label(name.take(1).uppercase(),16,Ink,true)
                    else Glyph(R.drawable.person,"Perfil",Color(0xffffaabb))
                }
            }
            if(tab==4)OutlinedTextField(value=query,onValueChange={query=it},singleLine=true,
                modifier=Modifier.fillMaxWidth().padding(horizontal=16.dp),shape=RoundedCornerShape(18.dp),
                placeholder={Label("Canción o artista",14,Dim)},leadingIcon={Glyph(R.drawable.search_outline,"Buscar")},
                trailingIcon={if(query.isNotEmpty())Key(R.drawable.close,"Limpiar"){query=""}},
                colors=OutlinedTextFieldDefaults.colors(focusedTextColor=Ink,unfocusedTextColor=Ink,focusedBorderColor=Red,unfocusedBorderColor=Wine,cursorColor=Red))
            LazyColumn(Modifier.weight(1f).widthIn(max=780.dp).fillMaxWidth().align(Alignment.CenterHorizontally),state=listState,
                contentPadding=PaddingValues(16.dp,8.dp,16.dp,20.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
                if(tab==0){
                    val hero=picks.firstOrNull()
                    item{
                        Box(Modifier.fillMaxWidth().height(258.dp).clip(RoundedCornerShape(22.dp))){
                            Art(hero?.thumbnailUrl,Modifier.fillMaxSize())
                            Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0x22000000),Color(0xec160710)),Offset(850f,0f),Offset(0f,660f))))
                            Column(Modifier.align(Alignment.BottomStart).padding(21.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                                Label(if(online.isNotEmpty())"YOUTUBE MUSIC" else "WITCHWAVE  /  INICIO",11,Color(0xffffa9bd),true)
                                Label(hero?.title?:"Tu música, a tu ritmo",31,Ink,true,2)
                                Label(hero?.byline?:if(loading)"Buscando música…" else "Abrí un archivo o buscá una canción",13,Ink)
                                Pill(if(hero==null)"Buscar" else "Escuchar",if(hero==null)R.drawable.search_outline else R.drawable.play){
                                    if(hero==null)change(4) else {start(picks);expanded=true}
                                }
                            }
                        }
                    }
                    val cards=picks.drop(1).take(3)
                    if(cards.isNotEmpty()){
                        item{Label("Hecho para vos",20,Ink,true)}
                        item{Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)){
                            cards.forEachIndexed{i,t->
                                Column(Modifier.weight(1f).clickable{start(picks,i+1);expanded=true},verticalArrangement=Arrangement.spacedBy(5.dp)){
                                    Art(t.thumbnailUrl,Modifier.fillMaxWidth().aspectRatio(1f),i)
                                    Label(t.title,12,Ink,true);Label(t.byline,11,Dim)
                                }
                            }
                            repeat(3-cards.size){Spacer(Modifier.weight(1f))}
                        }}
                    }
                }
                item{Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                    Label(if(tab==0)if(recentTracks.isEmpty())"Para empezar" else "Últimas escuchas" else sections[tab],20,Ink,true,mod=Modifier.weight(1f))
                    if(tab==0||tab==1)Key(R.drawable.tune,"Fuentes"){sheet="Fuentes"}
                }}
                if(tab==3){
                    item{Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(7.dp)){
                        options.forEachIndexed{i,s->Label(s,12,if(mode==i)Ink else Dim,true,mod=Modifier.clip(CircleShape).background(if(i==mode)Wine else Panel).clickable{mode=i}.padding(12.dp))}
                    }}
                    if(mode==4){
                        if(listId.isBlank()){
                            item{Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Panel).padding(14.dp)){
                                Label("YouTube Music",18,Ink,true)
                                if(signed){
                                    MenuLine("Importar o actualizar ahora",R.drawable.library_add){sync.syncSavedPlaylists()}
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
                                    MenuLine("Elegir listas y opciones",R.drawable.tune){nav.navigate("youtube_sync")}
                                }else MenuLine("Conectar YouTube Music",R.drawable.account){overlay.showYouTubeSignInSheet()}
                            }}
                            items(lists){p->MenuLine(p.playlist.name+" · "+p.songCount,R.drawable.queue_music){listId=p.id}}
                        }else item{MenuLine("Volver a playlists",R.drawable.arrow_back){listId=""}}
                    }else item{Pill(if(importing)"Importando…" else "Abrir audio local",R.drawable.add){if(!importing)picker.launch(arrayOf("audio/*"))}}
                }
                if(tab==2)item{
                    Column(verticalArrangement=Arrangement.spacedBy(12.dp)){
                        Label("Elegí una canción para iniciar una radio de YouTube Music.",14,Dim,lines=3)
                        if(track!=null&&track.localUri==null)Pill("Radio de esta canción",R.drawable.radio){start(listOf(track),radio=true);expanded=true}
                        if(eligible.isNotEmpty())Pill("Mezcla de biblioteca",R.drawable.shuffle){start(eligible.shuffled())}
                    }
                }
                if(looking||loading&&tab<3)item{LinearProgressIndicator(Modifier.fillMaxWidth(),color=Red,trackColor=Wine)}
                if(failed||(!loading&&online.isEmpty()&&source!=1&&tab<3))item{
                    Row(verticalAlignment=Alignment.CenterVertically){
                        Label(if(failed)"No se pudo consultar YouTube Music." else "Sin sugerencias en línea. Podés buscar por título.",13,Dim,lines=3,mod=Modifier.weight(1f))
                        TextButton(onClick={refresh++}){Label("Reintentar",13,Red,true)}
                    }
                }
                if(rows.isEmpty()&&!looking&&!loading&&!(tab==3&&mode==4&&listId.isBlank()))item{
                    Label(when(tab){3->"Todavía no hay canciones en esta lista.";4->if(query.length<2)"Escribí al menos dos caracteres." else "No hay coincidencias." else->"Abrí tu biblioteca o buscá música para escuchar."},14,Dim,lines=3)
                }
                itemsIndexed(rows){i,t->
                    Row(Modifier.fillMaxWidth().clickable{start(rows,i,tab==2);if(tab==2)expanded=true},verticalAlignment=Alignment.CenterVertically){
                        Art(t.thumbnailUrl,Modifier.size(52.dp),i)
                        Caption(t,Modifier.weight(1f).padding(horizontal=12.dp))
                        if(track?.id==t.id)Glyph(R.drawable.graphic_eq,"Actual",Red)
                        if(t.localUri==null){
                            val task=downloads[t.id]
                            if(task?.state==Download.STATE_DOWNLOADING)CircularProgressIndicator(Modifier.size(24.dp),color=Red,strokeWidth=2.dp)
                            else Key(R.drawable.download,if(task?.state==Download.STATE_COMPLETED)"Descargada" else "Descargar",if(task?.state==Download.STATE_COMPLETED)Red else Dim){cache(t)}
                        }
                        Key(R.drawable.playlist_add,"Agregar a la cola"){
                            runPlayer{if(track==null)start(listOf(t)) else pc.addToQueue(t.toMediaItem());message("En la cola")}
                        }
                    }
                }
            }
            if(room.status.isNotEmpty())TextButton(onClick={sheet="Escuchar juntos"}){Label(room.status,12,Red,lines=2)}
            if(error!=null)Label("Error de reproducción. Probá otra pista o revisá la conexión.",12,Red,lines=2,mod=Modifier.padding(horizontal=18.dp))
            if(track!=null){
                Row(Modifier.fillMaxWidth().padding(horizontal=12.dp).clip(RoundedCornerShape(18.dp))
                    .background(Brush.horizontalGradient(listOf(Wine,Panel))).border(1.dp,Color(0xff683044),RoundedCornerShape(18.dp))
                    .clickable{expanded=true}.padding(start=10.dp,end=2.dp,top=8.dp,bottom=8.dp),verticalAlignment=Alignment.CenterVertically){
                    Art(track.thumbnailUrl,Modifier.size(44.dp));Caption(track,Modifier.weight(1f).padding(start=9.dp))
                    Key(likeIcon,likeLabel,likeColor){pc.toggleLike()}
                    Key(playIcon,playLabel){pc.togglePlayPause()}
                    Key(R.drawable.skip_next,"Siguiente"){pc.seekToNext()}
                }
            }
            Row(Modifier.fillMaxWidth().height(66.dp),verticalAlignment=Alignment.CenterVertically){
                sections.forEachIndexed{i,s->
                    val c=if(i==tab)Red else Dim
                    Column(Modifier.weight(1f).fillMaxHeight().clickable{change(i)},horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
                        Glyph(symbols[i],s,c,22);Spacer(Modifier.height(4.dp));Label(s,10,c)
                    }
                }
            }
        }
        AnimatedVisibility(visible=expanded&&track!=null,enter=slideInVertically{it}+fadeIn(),exit=slideOutVertically{it}+fadeOut()){
            if(track!=null)BoxWithConstraints(Modifier.fillMaxSize().background(Night).clickable(enabled=false){}){
                val playSize=minOf(62.dp,maxWidth*.20f)
                val side=minOf(maxWidth*.83f,maxHeight*.39f,380.dp)
                AsyncImage(model=track.thumbnailUrl,contentDescription=null,contentScale=ContentScale.Crop,modifier=Modifier.matchParentSize().graphicsLayer{scaleX=-1.16f;scaleY=1.16f}.blur(32.dp))
                Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Night.copy(alpha=.56f),Night.copy(alpha=.95f),Night))).verticalScroll(rememberScrollState()).padding(horizontal=14.dp),horizontalAlignment=Alignment.CenterHorizontally){
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween){
                    Key(R.drawable.expand_more,"Minimizar"){expanded=false}
                    Label(if(state==Player.STATE_BUFFERING)"CARGANDO…" else if(playing)"REPRODUCIENDO" else "EN PAUSA",11,Color(0xffffaabb),true)
                    Key(R.drawable.queue_music,"Cola"){sheet="Cola"}
                }
                Art(track.thumbnailUrl,Modifier.size(side))
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment=Alignment.CenterVertically){
                    Caption(track,Modifier.weight(1f),true)
                    Key(likeIcon,likeLabel,likeColor){pc.toggleLike()}
                }
                if(error!=null)Label("No se pudo reproducir. Probá otra canción.",13,Red,lines=2)
                key(track.id){WaveProgress(pc)}
                Spacer(Modifier.height(14.dp))
                val random by pc.shuffleModeEnabled.collectAsState()
                val loop by pc.repeatMode.collectAsState()
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
                    Key(R.drawable.shuffle,"Aleatorio",if(random)Red else Ink){runPlayer{pc.player.shuffleModeEnabled=!random}}
                    Key(R.drawable.skip_previous,"Anterior"){pc.skipToPreviousSong()}
                    Box(Modifier.size(playSize).background(Red,CircleShape).clip(CircleShape).clickable{pc.togglePlayPause()},contentAlignment=Alignment.Center){Glyph(playIcon,playLabel,Ink,36)}
                    Key(R.drawable.skip_next,"Siguiente"){pc.seekToNext()}
                    Key(if(loop==Player.REPEAT_MODE_ONE)R.drawable.repeat_one else R.drawable.repeat,"Repetir",if(loop==0)Ink else Red){
                        runPlayer{pc.player.repeatMode=when(loop){Player.REPEAT_MODE_OFF->Player.REPEAT_MODE_ALL;Player.REPEAT_MODE_ALL->Player.REPEAT_MODE_ONE;else->Player.REPEAT_MODE_OFF}}
                    }
                }
                Spacer(Modifier.height(18.dp))
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
                    Key(R.drawable.download,"Descargar",if(downloads[track.id]?.state==Download.STATE_COMPLETED)Red else Dim){cache(track)}
                    IconButton(onClick={pc.pause();pc.seekTo(0)}){Box(Modifier.size(16.dp).clip(RoundedCornerShape(3.dp)).background(Ink).semantics{contentDescription="Detener"})}
                    Key(R.drawable.group,"Escuchar juntos"){sheet="Escuchar juntos"}
                    Key(R.drawable.share,"Compartir"){
                        val text=track.title+" · "+track.byline+if(track.localUri==null)" https://music.youtube.com/watch?v="+android.net.Uri.encode(track.id) else ""
                        context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,text),"Compartir"))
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
                Column(Modifier.fillMaxWidth().padding(vertical=14.dp).clip(RoundedCornerShape(18.dp)).background(Wine.copy(alpha=.86f)).padding(18.dp)){
                    Label("Letra",18,Ink,true)
                    Spacer(Modifier.height(10.dp))
                    var lyrics by remember(track?.id){mutableStateOf("Buscando letra…")}
                    LaunchedEffect(track?.id){
                        lyrics=runCatching{pc.player.currentMediaItem?.let{pc.fetchLyricsForMixIt(it)}}.getOrNull()
                            ?.replace(Regex("""\[\d{1,3}:\d{2}(?:[.:]\d+)?\]"""),"")?.trim()?.takeIf{it.isNotEmpty()}?:"No hay letra disponible para esta canción."
                    }
                    Label(lyrics,16,Ink,lines=Int.MAX_VALUE)
                }
                }
            }
        }
    }
    if(sheet.isNotEmpty())ModalBottomSheet(onDismissRequest={sheet=""},containerColor=Panel,contentColor=Ink,sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true)){
        Column(Modifier.fillMaxWidth().padding(horizontal=22.dp).navigationBarsPadding()){
            Row(verticalAlignment=Alignment.CenterVertically){
                Label(if(sheet=="Menú")name.ifBlank{"WitchWave"} else sheet,22,Ink,true,mod=Modifier.weight(1f))
                Key(R.drawable.close,"Cerrar"){sheet=""}
            }
            when(sheet){
                "Cola"->{
                    val queue by pc.queueItems.collectAsState()
                    if(queue.isEmpty())Label("La cola está vacía.",14,Dim)
                    LazyColumn(Modifier.fillMaxWidth().weight(1f,fill=false)){
                        items(queue){q->MenuLine(q.title+" · "+q.artist,R.drawable.play){pc.playQueueItem(q.uid);sheet=""}}
                    }
                }
                "Escuchar juntos"->Column(Modifier.verticalScroll(rememberScrollState())){RoomPanel(room,hideExplicit){start(listOf(it))}}
                "Fuentes"->Column(Modifier.verticalScroll(rememberScrollState())){
                    listOf("Todas","Solo biblioteca local","YouTube Music").forEachIndexed{i,s->
                        MenuLine(s,if(source==i)R.drawable.radio_button_checked else R.drawable.radio_button_unchecked){source=i;sheet=""}
                    }
                    MenuLine("Importar listas de otros servicios",R.drawable.library_add){sheet="";nav.navigate("import_providers")}
                }
                else->Column(Modifier.verticalScroll(rememberScrollState())){
                    MenuLine(if(signed)"Cuenta de YouTube Music" else "Iniciar sesión en YouTube Music",R.drawable.account){
                        sheet=""
                        if(signed)nav.navigate("youtube_sync") else overlay.showYouTubeSignInSheet()
                    }
                    MenuLine("Fuentes",R.drawable.tune){sheet="Fuentes"}
                    MenuLine("Calidad de audio",R.drawable.graphic_eq){sheet="";nav.navigate("audio_quality")}
                    MenuLine("Descargas",R.drawable.download){mode=3;change(3)}
                    MenuLine("Playlists de YouTube Music",R.drawable.queue_music){mode=4;listId="";change(3)}
                    MenuLine("Escuchar juntos",R.drawable.group){sheet="Escuchar juntos"}
                    MenuLine("Vincular dispositivos",R.drawable.group){sheet="";overlay.showDeviceIntegration(devices)}
                    MenuLine("Almacenamiento y caché",R.drawable.library){sheet="";nav.navigate("storage_settings")}
                    MenuLine("Reproducción",R.drawable.play){sheet="";nav.navigate("playback_settings")}
                    for((label,route) in listOf("Ecualizador" to "equalizer","Efectos de sonido" to "audio_fx","Mezclas y transiciones" to "crossmix_settings","Gestos" to "gesture_settings","Personalización" to "customisation_settings","Estadísticas" to "stats","Importación y sincronización" to "import_sync")){
                        MenuLine(label,R.drawable.tune){sheet="";nav.navigate(route)}
                    }
                    MenuLine("Letras y visualización",R.drawable.lyrics){sheet="";nav.navigate("now_playing_settings")}
                    MenuLine("Copias de seguridad",R.drawable.library){sheet="";nav.navigate("integrations_settings/backup")}
                    MenuLine("Integraciones",R.drawable.group){sheet="";nav.navigate("integrations_settings")}
                    MenuLine("Comportamiento",R.drawable.settings){sheet="";nav.navigate("general_settings")}
                    MenuLine("Todos los ajustes",R.drawable.settings){sheet="";nav.navigate("mochy_settings")}
                    Label("WitchWave 0.8.0 · THE COVENANT\nLicencias y créditos en GitHub · GPL-3.0",11,Dim,lines=3,mod=Modifier.padding(vertical=18.dp))
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable fun WaveBrand(){
    Row(verticalAlignment=Alignment.CenterVertically){
        Glyph(R.drawable.graphic_eq,"WitchWave",Red,36)
        Spacer(Modifier.width(8.dp))
        Label("Witch",26,Ink,true);Label("Wave",26,Red,true)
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
        Label("THE COVENANT",12,Red,true)
    }
}

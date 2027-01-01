"""Apply the WitchMusic variant to a clean pinned Mochy Music checkout."""
from pathlib import Path
import re, shutil
root = Path('upstream')
app = root/'app'
src = app/'src'
gradle = app/'build.gradle.kts'
data = gradle.read_text().replace('applicationId = "com.mochyy.mochymusic"', 'applicationId = "com.covenantdevs.witchwave.nativeplayer"')
data = re.sub(r'versionName = "[^"]+"','versionName = "1.1.7"',data)
data = data.replace('isMinifyEnabled = true','isMinifyEnabled = false').replace('isShrinkResources = true','isShrinkResources = false')
gradle.write_text(data)
shutil.copyfile('android/res/drawable/icon.xml',src/'main/res/drawable/witchwave.xml')
for f in src.rglob('*.xml'):
    s = f.read_text()
    t = re.sub(r'(<string\b[^>]*name="app_name"[^>]*>).*?</string>', r'\g<1>WitchMusic</string>', s)
    if f.name == 'AndroidManifest.xml':
        t = t.replace('@mipmap/ic_launcher_round','@drawable/witchwave').replace('@mipmap/ic_launcher"','@drawable/witchwave"')
    if s != t:
        print(f)
        f.write_text(t)
for f in src.rglob('*.kt'):
    s = f.read_text()
    t = re.sub(r'(HideUpdateNoticeKey,\s*(?:defaultValue = )?)false',r'\g<1>true',s)
    t = re.sub(r'(DynamicThemeKey,\s*(?:defaultValue = )?)true',r'\g<1>false',t)
    t = re.sub(r'(val DefaultThemeColor = Color\()0x[0-9a-fA-F]+',r'\g<1>0xFFAC2346',t)
    if s != t: 
        print(f)
        f.write_text(t)
shutil.copyfile('native/NOTICE.md',root/'WITCHMUSIC.md')

# WitchMusic 1.1.7, native Compose UI. Keep database, package, service and account providers.
from base64 import b64decode
from zlib import decompress
base = src/'main/kotlin/com/mochyy/mochymusic'
def patch(file,old,new):
    data=file.read_text()
    if data.count(old)!=1:
        raise ValueError(f'Unexpected source structure in {file}: {old[:48]}')
    file.write_text(data.replace(old,new))

patch(gradle, 'versionCode = 74', 'versionCode = 117')
shutil.copyfile('native/WitchWave.kt',base/'WitchMusic.kt')
shutil.copyfile('native/WitchRecents.kt',base/'WitchRecents.kt')
shutil.copyfile('native/WitchListenClock.kt',base/'WitchListenClock.kt')
for n in (500,700):
    (src/f'main/res/font/wave{n}.ttf').write_bytes(decompress(b64decode(Path(f'native/fonts/wave{n}.txt').read_text())))
(src/'main/res/font/lora400.ttf').write_bytes(decompress(b64decode(Path('native/fonts/lora400.txt').read_text())))
(src/'main/assets').mkdir(exist_ok=True)
shutil.copyfile('native/fonts/Lora-OFL.txt',src/'main/assets/Lora-OFL.txt')
shutil.copyfile('native/fonts/OFL.txt',src/'main/assets/Montserrat-OFL.txt')
patch(base/'ui/screens/NavigationBuilder.kt','HomeScreen(navController = navController, snackbarHostState = snackbarHostState)','com.mochyy.mochymusic.WitchMusic(navController)')
main=base/'MainActivity.kt'
patch(main,'introRequested = savedInstanceState == null && intent?.action == Intent.ACTION_MAIN','introRequested = false')
patch(main,'visible = shouldShowTopBar,','visible = shouldShowTopBar && currentRoute != Screens.Home.route,')
patch(main,'bottomBar = {\n                                val onNavItemClick','bottomBar = {\n                                if (currentRoute != Screens.Home.route) {\n                                val onNavItemClick')
patch(main,'                            },\n                            modifier = Modifier\n                                .fillMaxSize()\n                                .nestedScroll(topAppBarScrollBehavior.nestedScrollConnection)','                                }\n                            },\n                            modifier = Modifier\n                                .fillMaxSize()\n                                .nestedScroll(topAppBarScrollBehavior.nestedScrollConnection)')
patch(main,'if (getAutoUpdateCheckSetting(context)) {','if (false) { // Release updates are managed by WitchMusic')
patch(main,'HomeUpdatePrompt(currentRoute = currentRoute)','// WitchMusic updates are on GitHub.')
patch(main,'enabled = setupCompleted && onboardedHere && !forceShowSetup && !finishingSetup,','enabled = false,')
wizard=base/'ui/screens/setup/SetupWizardScreen.kt'
patch(wizard,'Step.Welcome -> WelcomeStep(isHiding = isLeavingWelcome, onNext = ::leaveWelcome)','Step.Welcome -> com.mochyy.mochymusic.WaveWelcome(::leaveWelcome)')
patch(wizard,'Step.BeforeThat -> BeforeThatPage(','Step.BeforeThat -> com.mochyy.mochymusic.WaveWelcome(')
patch(wizard,'onNew = { go(Step.ImportAsk) },','onNew = { vm.saveCard(); vm.closeProvider(); onComplete("", null) },')
patch(next(base.rglob('TermsPage.kt')),'PoppingMascot(R.drawable.mochy_reading, entrance)','com.mochyy.mochymusic.WaveBrand()')
shutil.copyfile('native/WaveRoom.kt',base/'WaveRoom.kt')
service=base/'playback/MusicService.kt'
service.write_text(service.read_text().replace('Intent(this, MainActivity::class.java),','Intent(this, MainActivity::class.java).setAction("com.covenantdevs.witchwave.PLAYER").addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),'))
# Prioritize the selected media. A warm read of the same stream can otherwise
# compete with Media3 and hold the UI switch for up to five seconds.
# Leave queue filters, player URL resolution, caches, providers and user-selected
# crossmix intact. The real player alone prepares the selected track.
patch(service, '.setBufferDurationsMs(15_000, 25_000, 1_500, 3_000)',
      '.setBufferDurationsMs(15_000, 25_000, 750, 2_500)')
patch(service, '        if (first != null) warmPick(first)',
      '        // WitchMusic: selected playback is prepared by Media3, not a second reader.')
patch(service, '        val first = queue.firstSongId ?: status?.items?.getOrNull(status.mediaItemIndex)?.mediaId\n',
      '')
patch(service, '    private var prefetchJob: Job? = null',
      '    private var prefetchJob: Job? = null\n    private var pendingWitchQueue: Job? = null')
patch(service, '        if (!playerInitialized.value) {\n            Timber.tag(TAG).w("playQueue called before player initialization, queuing request")\n            scope.launch {\n                playerInitialized.first { it }\n                playQueue(queue, playWhenReady)\n            }',
      '        pendingWitchQueue?.cancel()\n        pendingWitchQueue = null\n        prefetchJob?.cancel()\n        if (!playerInitialized.value) {\n            Timber.tag(TAG).w("playQueue called before player initialization, queuing latest request")\n            pendingWitchQueue = scope.launch {\n                playerInitialized.first { it }\n                pendingWitchQueue = null\n                playQueue(queue, playWhenReady)\n            }')
transport=base/'playback/TransportTransitions.kt'
patch(transport,'private const val SkipOutMaxMs = 1_500f','private const val SkipOutMaxMs = 280f')
patch(transport,'private const val PickOutMinMs = 200f','private const val PickOutMinMs = 120f')
patch(transport,'        pick(song, ready = { host.getReady(song) }) { seekToPicked(it, index) }',
      '        pick(song, ready = {}) { seekToPicked(it, index) }')

# Record a track after three continuous seconds of real playback, including in the
# background. Do not write synthetic statistics or change Room's schema.
patch(service, '    private var previousMediaItemIndex = C.INDEX_UNSET', '''    private var witchRecentJob: Job? = null
    private var witchRecentTarget: String? = null
    private var witchRecentRecorded = false

    private fun updateWitchRecents() {
        val metadata = player.currentMetadata
        if (metadata?.id != witchRecentTarget) {
            witchRecentJob?.cancel()
            witchRecentJob = null
            witchRecentTarget = metadata?.id
            witchRecentRecorded = false
        }
        if (metadata == null || !player.isPlaying || dataStore.get(PauseListenHistoryKey, false)) {
            witchRecentJob?.cancel()
            witchRecentJob = null
            return
        }
        if (witchRecentRecorded || witchRecentJob?.isActive == true) return
        witchRecentJob = scope.launch {
            delay(com.mochyy.mochymusic.WitchRecents.LISTEN_MS)
            if (player.currentMetadata?.id != metadata.id || !player.isPlaying ||
                dataStore.get(PauseListenHistoryKey, false)) return@launch
            try {
                // The song must exist before the shelf references it, even on a fresh search.
                database.withTransaction { insert(metadata) }
                if (player.currentMetadata?.id != metadata.id || !player.isPlaying) return@launch
                val key = com.mochyy.mochymusic.WitchRecents.key(this@MusicService)
                val saved = dataStore.edit { prefs ->
                    if (prefs[PauseListenHistoryKey] != true) {
                        prefs[key] = com.mochyy.mochymusic.WitchRecents.advance(prefs[key].orEmpty(), metadata.id)
                    }
                }
                if (witchRecentTarget == metadata.id) witchRecentRecorded = saved[PauseListenHistoryKey] != true
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.w(e, "Could not save WitchMusic recent track")
            }
        }
    }

    private var previousMediaItemIndex = C.INDEX_UNSET''')
patch(service, '        playerInitialized.value = true\n        Timber.tag(TAG).d("Player successfully initialized")',
      '        playerInitialized.value = true\n        dataStore.data.map { it[PauseListenHistoryKey] ?: false }.distinctUntilChanged().collect(scope) { updateWitchRecents() }\n        Timber.tag(TAG).d("Player successfully initialized")')
patch(service, '        clearStreamFailure()\n        if (!promotingCrossmix)', '        updateWitchRecents()\n        clearStreamFailure()\n        if (!promotingCrossmix)')
patch(service, '        if (events.containsAny(Player.EVENT_IS_PLAYING_CHANGED, Player.EVENT_PLAYBACK_STATE_CHANGED)) {\n            scrobbleTimer.onPlayingChanged',
      '        if (events.containsAny(Player.EVENT_IS_PLAYING_CHANGED, Player.EVENT_PLAYBACK_STATE_CHANGED, Player.EVENT_MEDIA_ITEM_TRANSITION)) {\n            updateWitchRecents()\n        }\n        if (events.containsAny(Player.EVENT_IS_PLAYING_CHANGED, Player.EVENT_PLAYBACK_STATE_CHANGED)) {\n            scrobbleTimer.onPlayingChanged')
# Checkpoint real listening while a song is playing (no Room migration).
dao=base/'db/DatabaseDao.kt'
patch(dao, '    fun insert(event: Event)', """    fun insert(event: Event)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insertWitchEvent(event: Event): Long

    @Query("UPDATE event SET playTime = playTime + :delta WHERE id = :eventId")
    fun advanceWitchEvent(eventId: Long, delta: Long): Int

    @Query("SELECT COALESCE(SUM(playTime), 0) FROM event")
    fun witchListeningVersion(): Flow<Long>""")
# Do not run the legacy completion-only analytics writer in parallel.
patch(service, '                addAnalyticsListener(PlaybackStatsListener(false, this@MusicService))',
      '                // WitchMusic uses checkpointed listening from the active Player.')
p=service.read_text()
start=p.index('        val mediaItem = eventTime.timeline.getWindow(eventTime.windowIndex, Timeline.Window()).mediaItem',p.index('    override fun onPlaybackStatsReady('))
end=p.index('    // what the last save wrote',start)
p=p[:start]+"""        // The active-player clock is the single history writer.
    }

"""+p[end:]
# Avoid counting a forward seek as listening, even if the jump is small.
seek=p.index('    override fun onPositionDiscontinuity(')
body=p.index('    ) {',seek)+len('    ) {')
p=p[:body]+'\n        sampleWitchListening(discontinuity = true)'+p[body:]
service.write_text(p)
patch(service, '    private var witchRecentJob: Job? = null', """    private val witchListenClock = com.mochyy.mochymusic.WitchListenClock<com.mochyy.mochymusic.models.MediaMetadata>()
    private fun sampleWitchListening(boundary: Boolean = false, discontinuity: Boolean = false, finish: Boolean = false) {
        if (!playerInitialized.value) return
        val metadata = player.currentMetadata
        val checkpoints = witchListenClock.sample(metadata, metadata?.id, player.currentPosition,
            android.os.SystemClock.elapsedRealtime(), LocalDateTime.now(), player.playbackParameters.speed,
            player.isPlaying, dataStore.get(PauseListenHistoryKey, false), boundary, discontinuity, finish)
        for (checkpoint in checkpoints) {
            // transactionExecutor serializes checkpoints; its row ID is never shared with UI state.
            database.transaction {
                val session = checkpoint.session
                try {
                    if (session.rowId == 0L) {
                        insert(session.track)
                        session.rowId = insertWitchEvent(Event(songId = session.id, timestamp = session.timestamp, playTime = checkpoint.delta))
                        if (session.rowId > 0L) incrementTotalPlayTime(session.id, checkpoint.delta)
                    } else if (session.rowId > 0L) {
                        if (advanceWitchEvent(session.rowId, checkpoint.delta) > 0) incrementTotalPlayTime(session.id, checkpoint.delta)
                        else session.rowId = -1L // cleared from history; don't recreate it
                    }
                } catch (e: Exception) {
                    Timber.w(e, "Could not checkpoint WitchMusic listening")
                }
            }
        }
    }

    private var witchRecentJob: Job? = null""")
patch(service, '        dataStore.data.map { it[PauseListenHistoryKey] ?: false }.distinctUntilChanged().collect(scope) { updateWitchRecents() }',
      """        dataStore.data.map { it[PauseListenHistoryKey] ?: false }.distinctUntilChanged().collect(scope) {
            sampleWitchListening(); updateWitchRecents()
        }
        scope.launch {
            while (isActive) {
                delay(1000L)
                sampleWitchListening()
            }
        }""")
patch(service, '        updateWitchRecents()\n        clearStreamFailure()', '        sampleWitchListening(boundary = true)\n        updateWitchRecents()\n        clearStreamFailure()')
patch(service, '            updateWitchRecents()\n        }\n        if (events.containsAny(Player.EVENT_IS_PLAYING_CHANGED',
      '            sampleWitchListening()\n            updateWitchRecents()\n        }\n        if (events.containsAny(Player.EVENT_IS_PLAYING_CHANGED')
patch(service, '    override fun onDestroy() {\n        isRunning = false', '    override fun onDestroy() {\n        sampleWitchListening(finish = true)\n        isRunning = false')
# Clear the manager UI map when a canceled download is actually removed.
downloadUtil=base/'playback/DownloadUtil.kt'
patch(downloadUtil, '                    override fun onDownloadChanged(', """                    override fun onDownloadRemoved(downloadManager: DownloadManager, download: Download) {
                        downloads.update { it - download.request.id }
                    }

                    override fun onDownloadChanged(""")
# Source caches and API behavior are intentionally unchanged.

patch(main,'// the device link\'s notification opens its sheet','''if(intent.action=="com.covenantdevs.witchwave.PLAYER"){
            intent.action=null
            openWavePlayer.value=true
            if(navController.currentDestination!=null && navController.currentDestination?.route!=Screens.Home.route){
                if(!navController.popBackStack(Screens.Home.route,false))navController.navigate(Screens.Home.route)
            }
            return
        }
        // the device link's notification opens its sheet''')
res=src/'main/res'
mark=Path('android/res/drawable/icon.xml').read_text()
mono=re.sub(r'<path android:fillColor="#101217"[^>]+/>','',mark).replace('#C22B49','#ffffff').replace('#DC3656','#ffffff').replace('#FF516D','#ffffff').replace('108dp','24dp')
for icon in ('mochy_notification','ic_mochy_mark','ic_launcher_mark','ic_splash_mark'):
    (res/f'drawable/{icon}.xml').write_text(mono)
# Keep original credits, licence notices, URLs, identifiers and configuration keys.
for f in res.glob('values*/*.xml'):
    data=f.read_text()
    def label(m):
        if re.search('copyright|licen[cs]|github|realidkroo|https?://|@string|credit|original author',m[0],re.I):return m[0]
        return m[1]+re.sub(r'(?<![./@])\bmochy(?: ?music)?\b','WitchMusic',m[2],flags=re.I)+m[3]
    updated=re.sub(r'(<string [^>]+>)([^<]*)(</string>)',label,data)
    if data!=updated:f.write_text(updated)

# Settings launched by the WitchMusic menu use the waveform mark, including screen readers.
for f in (base/'ui/screens/settings').rglob('*.kt'):
    original=f.read_text()
    updated=original.replace('contentDescription = "Mochy"','contentDescription = "WitchMusic"')
    if updated!=original:f.write_text(updated)

# Keep the existing provider classes so homescreen placements survive updates.
widgets=base/'widget'
colors={'primary_container':'#D42151','on_primary_container':'#FFF6F8',
 'tertiary_container':'#491B2D','on_tertiary_container':'#FF7895',
 'text_primary':'#FFF6F8','text_secondary':'#E2BCCB',
 'play_button_low_bg':'#D42151','play_button_low_icon':'#FFFFFF'}
for f in res.glob('values*/*colors*.xml'):
    original=f.read_text()
    changed=original
    for name,color in colors.items():
        changed=re.sub('(<color name="widget_'+name+'">)[^<]+',r'\g<1>'+color,changed)
    if original!=changed:f.write_text(changed)
for f in res.glob('drawable*/widget_*.xml'):
    key=f.stem[7:]
    if key in ('np_gradient','background','np_surface','np_pill'):
        radius=26 if key=='np_pill' else 22
        f.write_text(f'''<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
        <gradient android:angle="0" android:startColor="#FF48142C" android:centerColor="#FF211321" android:endColor="#FF0F0D17"/>
        <stroke android:width="1dp" android:color="#764258"/>
        <corners android:radius="{radius}dp"/></shape>''')
    elif key=='np_overlay':
        f.write_text(f.read_text().replace('#99090B16','#B3491227').replace('#AA11162B','#C1280E1B').replace('#E6101426','#EE120D13'))
    else:
        color={'progress_fill':'#FF4567','progress_track':'#633044','play_pill_bg':'#D42151','turntable_play_bg':'#D42151','turntable_nav_bg':'#27141F','like_button_bg':'#491B2D','play_button_circular':'#D42151'}.get(key)
        if color:f.write_text(re.sub('(<solid android:color=")[^"]+',r'\g<1>'+color,f.read_text()))
for f in res.glob('xml*/np_4x1_widget_info.xml'):
    f.write_text(f.read_text().replace('180dp','250dp').replace('targetCellWidth="3"','targetCellWidth="4"'))
pill=res/'layout/widget_np_4x1.xml'
pill.write_text(pill.read_text().replace('paddingTop="6dp"','paddingTop="1dp"').replace('paddingBottom="6dp"','paddingBottom="1dp"').replace('padding="6dp"','padding="2dp"').replace('padding="7dp"','padding="3dp"').replace('layout_height="32dp"','layout_height="0dp" android:layout_weight="1"').replace('layout_height="wrap_content"','layout_height="match_parent"',1))
manager=widgets/'MetrolistWidgetManager.kt'
for file in (manager,widgets/'NowPlayingWidgetReceivers.kt'):
    start='Intent(context, MainActivity::class.java)'
    patch(file,start,start+'.setAction("com.covenantdevs.witchwave.PLAYER").addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)')
patch(manager,'npAccent = albumArt?.let { accentOf(it) } ?: Color.WHITE','npAccent = Color.parseColor("#FFB2C4")')
for key in ('widget_album_art','widget_compact_album_art','widget_wide_album_art','widget_turntable_album_art','widget_np_art'):
    token='views.setOnClickPendingIntent(R.id.'+key+','
    manager.write_text(manager.read_text().replace(token,'views.setOnClickPendingIntent(android.R.id.background, getOpenAppIntent())\n        '+token))
# Before the first playback there is no service to bind the classic widgets.
for name,layout in [('Music','music_player'),('Turntable','turntable')]:
    f=widgets/(name+'WidgetReceiver.kt')
    s=f.read_text()
    idx=s.index('        if (MusicService.isRunning)')
    idle='''        if (!MusicService.isRunning) {
            val views = android.widget.RemoteViews(context.packageName, com.mochyy.mochymusic.R.layout.widget_LAYOUT)
            val open = NowPlayingWidgetIntents.openApp(context)
            views.setOnClickPendingIntent(android.R.id.background, open)
            BIND
            appWidgetManager.updateAppWidget(appWidgetIds, views)
            return
        }
'''
    actions=['widget_song_title','widget_artist_name','widget_like_button','widget_play_pause_container','widget_album_art'] if name=='Music' else ['widget_turntable_album_art','widget_turntable_play_container','widget_turntable_prev_button','widget_turntable_next_button']
    bind='\n            '.join('views.setOnClickPendingIntent(com.mochyy.mochymusic.R.id.'+i+', open)' for i in actions)
    if name=='Music':bind+='\n            views.setTextViewText(com.mochyy.mochymusic.R.id.widget_song_title, "WitchMusic")\n            views.setTextViewText(com.mochyy.mochymusic.R.id.widget_artist_name, "Abrir reproductor")'
    f.write_text(s[:idx]+idle.replace('LAYOUT',layout).replace('BIND',bind)+s[idx:])

# Android 8+ masks the foreground like WitchReader and WitchManga.
adaptive=res/'drawable-anydpi-v26'
adaptive.mkdir(exist_ok=True)
foreground=re.sub(r'<path android:fillColor="#101217"[^>]+/>','',mark)
(res/'drawable/witch_music_notes.xml').write_text(foreground)
# Header uses exactly the launcher's coloured foreground, enlarged optically at 28dp.
header_mark=foreground
first=header_mark.index('>')+1
last=header_mark.rindex('</vector>')
header_mark=header_mark[:first]+'<group android:pivotX="54" android:pivotY="54" android:scaleX="1.58" android:scaleY="1.58">\n'+header_mark[first:last]+'</group>\n'+header_mark[last:]
(res/'drawable/witchmusic_mark.xml').write_text(header_mark)

(res/'values/witch_music_colors.xml').write_text('<resources><color name="witch_music_black">#101217</color></resources>')
(adaptive/'witchwave.xml').write_text('''<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
 <background android:drawable="@color/witch_music_black"/>
 <foreground android:drawable="@drawable/witch_music_notes"/>
</adaptive-icon>''')
adaptive33=res/'drawable-anydpi-v33'
adaptive33.mkdir(exist_ok=True)
(res/'drawable/witch_music_mono.xml').write_text(foreground.replace('#C22B49','#FFFFFF').replace('#DC3656','#FFFFFF').replace('#FF516D','#FFFFFF'))
(adaptive33/'witchwave.xml').write_text('''<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
 <background android:drawable="@color/witch_music_black"/>
 <foreground android:drawable="@drawable/witch_music_notes"/>
 <monochrome android:drawable="@drawable/witch_music_mono"/>
</adaptive-icon>''')

manifest105=src/'main/AndroidManifest.xml'
xml=manifest105.read_text()
idx=xml.index('<intent-filter',xml.index('android:name=".MainActivity"'))
manifest105.write_text(xml[:idx]+'''<intent-filter>
                <action android:name="android.intent.action.VIEW"/>
                <category android:name="android.intent.category.DEFAULT"/>
                <category android:name="android.intent.category.BROWSABLE"/>
                <data android:scheme="witchmusic" android:host="join"/>
            </intent-filter>
            '''+xml[idx:])
patch(main,'if(intent.action=="com.covenantdevs.witchwave.PLAYER"){','''if(intent.data?.scheme=="witchmusic" && intent.data?.host=="join"){
            roomInvite.value=intent.data?.lastPathSegment.orEmpty().take(28)
            intent.data=null
            if(navController.currentDestination!=null && navController.currentDestination?.route!=Screens.Home.route){
                if(!navController.popBackStack(Screens.Home.route,false))navController.navigate(Screens.Home.route)
            }
            return
        }
        if(intent.action=="com.covenantdevs.witchwave.PLAYER"){''')
patch(service,'if (dataStore.get(AutoDownloadOnLikeKey, false) && song.liked) {','''if (dataStore.get(AutoDownloadOnLikeKey, false) && song.liked && !song.isLocal &&
                        getSystemService(android.net.ConnectivityManager::class.java).let { cm ->
                            cm?.getNetworkCapabilities(cm.activeNetwork)?.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI)==true
                        }) {''')
(res/'drawable/witch_disc.xml').write_text('''<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="oval">
    <gradient android:angle="315" android:startColor="#FF516F" android:endColor="#B91242"/>
    <stroke android:width="1dp" android:color="#70FFBBCB"/>
</shape>''')
pillText=pill.read_text().replace('android:textSize="13sp"', 'android:textSize="13sp" android:fontFamily="sans-serif-medium" android:gravity="center_vertical"')
ix=pillText.index('android:id="@+id/widget_np_play"')
pill.write_text(pillText[:ix]+pillText[ix:].replace('android:background="@null"', 'android:background="@drawable/witch_disc"',1))
# Pending additions must survive partial uploads even on playlists over 300 tracks.
pending105=base/'importer/PlaylistAddedHere.kt'
pending105.write_text(pending105.read_text().replace('.take(MaxRemembered)',''))

# Android widget catalog. Keep existing components and installed widget IDs.
gradle.write_text(gradle.read_text()+'\ndependencies { implementation("com.google.zxing:core:3.5.3") }\n')
for layout in (res/'layout').glob('widget_*.xml'):
    body=layout.read_text().replace('@mipmap/ic_launcher','@drawable/witchwave')
    if layout.stem=='widget_music_player':
        body=body.replace('android:layout_height="wrap_content"','android:layout_height="match_parent"',1).replace('88dp','68dp').replace('16dp','10dp')
    if layout.stem=='widget_np_4x1':
        body=body.replace('46dp','38dp').replace('android:textSize="13sp"','android:includeFontPadding="false" android:textSize="12sp"')
    if layout.stem=='widget_np_4x2':
        body=body.replace('76dp','58dp').replace('16dp','12dp')
    layout.write_text(body)
labels={}
for key,w,h,label,name,desc in [
 ('music',4,2,'widget_music_player','Favoritos','Reproducí y guardá canciones en Me gusta'),
 ('turntable',2,2,'widget_turntable','Vinilo','Controlá la música desde el disco'),
 ('np_2x2',2,2,'widget_np_2x2','Portada','Arte del álbum y controles compactos'),
 ('np_4x1',4,1,'widget_np_4x1','Barra','Reproducción, favoritos y repetición'),
 ('np_4x2',4,2,'widget_np_4x2','Estudio','Letra, tiempo y controles de reproducción')]:
    info=res/('xml/'+key+'_widget_info.xml')
    doc=info.read_text()
    target=re.search(r'android:initialLayout="@layout/(\w+)"',doc)[1]
    preview=(res/('layout/'+target+'.xml')).read_text()
    preview=preview.replace('@string/not_playing','WitchMusic').replace('@string/tap_to_play','Tus favoritos').replace('@string/widget_np_preview_title_artist','WitchMusic · En reproducción').replace('@string/widget_np_lyrics_unavailable','WitchMusic').replace('@drawable/widget_np_art_placeholder','@drawable/witchwave').replace('@string/widget_np_time_zero','1:24',1).replace('@string/widget_np_time_zero','3:48')
    preview=preview.replace('android:id="@+id/widget_np_track"','android:id="@+id/widget_np_track" android:text="Tu música"')
    (res/('layout/sample_'+key+'.xml')).write_text(preview)
    doc=re.sub(r'android:minWidth="\d+dp"',f'android:minWidth="{70*w-30}dp"',doc)
    doc=re.sub(r'android:description="[^"]+"',f'android:description="@string/witch_{key}_info"',doc)
    doc=doc.replace('android:previewLayout="@layout/'+target+'"',f'android:previewLayout="@layout/sample_{key}" android:previewImage="@drawable/witchwave" android:targetCellWidth="{w}" android:targetCellHeight="{h}"')
    info.write_text(doc)
    labels[label]='WitchMusic · '+name
    labels['witch_'+key+'_info']=desc
for f in res.glob('values*/*.xml'):
    s=f.read_text()
    for k,v in labels.items():
        if k in s:s=re.sub('(<string [^>]*name="'+k+'"[^>]*>).*?</string>',r'\g<1>'+v+'</string>',s,flags=re.S)
    if s!=f.read_text():f.write_text(s)
(res/'values/witch_catalog.xml').write_text('<resources>'+''.join(f'<string name="{k}">{v}</string>' for k,v in labels.items() if k.startswith('witch_'))+'</resources>')

# Android 12+ prefers version-specific provider resources in the launcher.
for provider in (res/'xml-v31').glob('*_widget_info.xml'):
    provider.write_text((res/'xml'/provider.name).read_text())
disc=res/'drawable/widget_turntable_default_art.xml'
disc.write_text(disc.read_text().replace('@drawable/ic_launcher_foreground','@drawable/ic_launcher_mark').replace('#283A4D','#280D1D').replace('#405571','#9C2043').replace('#6B8099','#331123'))
for key in ['np_2x2','np_4x2']:
    f=res/('layout/sample_'+key+'.xml')
    f.write_text(f.read_text().replace('@drawable/witchwave','@drawable/widget_np_gradient',1).replace('@drawable/witchwave','@drawable/widget_turntable_default_art'))

# WitchUI widget geometry: the picker and installed widgets share the same visual hierarchy.
# Keep receiver classes and IDs stable so placements, actions and preferences survive updates.
import xml.etree.ElementTree as ET
A = '{http://schemas.android.com/apk/res/android}'
ET.register_namespace('android', A)
def read_widget(path):
    return ET.parse(path)
def save_widget(tree,path):
    tree.write(path,encoding='utf-8',xml_declaration=True)
def by_id(tree,name):
    return next((e for e in tree.iter() if e.get(A+'id','').split('/')[-1]==name),None)
def change(node,**attrs):
    if node is not None:
        for key,value in attrs.items():node.set(A+key,value)
def stylize_layout(path):
    tree=read_widget(path)
    name=path.stem
    for item in tree.iter():
        val=item.get(A+'src','')
        if 'ic_launcher' in val or 'mochy' in val.lower():
            item.set(A+'src','@drawable/witch_widget_art')
        if val=='@drawable/widget_np_art_placeholder':
            item.set(A+'src','@drawable/witch_widget_art')
        if item.tag=='TextView':
            change(item,includeFontPadding='false',fontFamily='sans-serif-medium')
    backdrop=by_id(tree,'widget_np_backdrop')
    change(backdrop,src='@drawable/widget_np_gradient')
    if name=='widget_music_player':
        change(tree.getroot(),padding='12dp',gravity='center_vertical')
        change(by_id(tree,'widget_album_art'),layout_width='70dp',layout_height='70dp',src='@drawable/witch_widget_art')
        change(by_id(tree,'widget_song_title'),textSize='15sp',maxLines='1',ellipsize='end')
        change(by_id(tree,'widget_artist_name'),textSize='12sp',maxLines='1',ellipsize='end')
    if name=='widget_np_4x1':
        change(tree.getroot(),paddingTop='1dp',paddingBottom='1dp',paddingStart='10dp',paddingEnd='10dp')
        change(by_id(tree,'widget_np_art'),layout_width='34dp',layout_height='34dp')
        change(by_id(tree,'widget_np_title'),textSize='12sp',maxLines='1',ellipsize='end')
        for key in ('like','prev','play','next','repeat'):
            change(by_id(tree,'widget_np_'+key),padding='2dp')
    if name=='widget_np_2x2':
        change(tree.getroot(),clipToOutline='true')
        for key in ('a','b'):
            change(by_id(tree,'widget_np_lyric_'+key),textSize='14sp',maxLines='2')
            change(by_id(tree,'widget_np_next_'+key),textSize='10sp',maxLines='1')
    if name=='widget_np_4x2':
        change(by_id(tree,'widget_np_art'),layout_width='56dp',layout_height='56dp')
        for key in ('a','b'):
            change(by_id(tree,'widget_np_lyric_'+key),textSize='16sp',maxLines='2')
            change(by_id(tree,'widget_np_next_'+key),textSize='11sp',maxLines='1')
    # Never change control IDs or parent or child bindings.
    save_widget(tree,path)
# The real WitchMusic symbol and palette; no stock launcher artwork.
(res/'drawable/witch_widget_art.xml').write_text('''<layer-list xmlns:android="http://schemas.android.com/apk/res/android">
 <item><shape android:shape="rectangle"><solid android:color="#211321"/><corners android:radius="12dp"/><stroke android:width="1dp" android:color="#704057"/></shape></item>
 <item android:drawable="@drawable/witch_music_notes" android:gravity="fill"/>
</layer-list>''')
for f in (res/'layout').glob('widget_*.xml'):
    stylize_layout(f)
# Both idle and active updates must use the correct artwork, including the lyrics backdrop.
m=manager.read_text()
m=m.replace('R.id.widget_np_art, R.drawable.widget_np_art_placeholder','R.id.widget_np_art, R.drawable.witch_widget_art')
m=m.replace('R.id.widget_np_backdrop, R.drawable.widget_np_art_placeholder','R.id.widget_np_backdrop, R.drawable.widget_np_gradient')
manager.write_text(m)
disc.write_text(disc.read_text().replace('@drawable/ic_launcher_mark','@drawable/witch_music_notes'))
# Explicit target cells prevent the launcher from advertising a smaller, unusable layout.
specs={
 'music':(4,2,250,110,110,40,'widget_music_player'),
 'turntable':(2,2,110,110,110,110,'widget_turntable'),
 'np_2x2':(2,2,110,110,110,110,'widget_np_2x2'),
 'np_4x1':(4,1,250,40,250,40,'widget_np_4x1'),
 'np_4x2':(4,2,250,110,250,110,'widget_np_4x2'),
}
for key,(w,h,mw,mh,rw,rh,layout) in specs.items():
    src_layout=res/'layout'/f'{layout}.xml'
    sample=res/'layout'/f'sample_{key}.xml'
    preview=read_widget(src_layout)
    # Honest previews of the actual layout, never a fake song or generic launcher icon.
    for id_,value in {
        'widget_song_title':'WitchMusic','widget_artist_name':'Tu música',
        'widget_np_title':'WitchMusic · Reproducir',
        'widget_np_track':'WitchMusic','widget_np_lyric_a':'Letra sincronizada',
        'widget_np_next_a':'Siguiente verso',
        'widget_np_elapsed':'0:00','widget_np_duration':'0:00',
    }.items(): change(by_id(preview,id_),text=value)
    save_widget(preview,sample)
    for folder in (res/'xml',res/'xml-v31'):
        folder.mkdir(exist_ok=True)
        path=folder/f'{key}_widget_info.xml'
        tree=read_widget(res/'xml'/path.name)
        change(tree.getroot(),minWidth=f'{mw}dp',minHeight=f'{mh}dp',
            minResizeWidth=f'{rw}dp',minResizeHeight=f'{rh}dp',
            targetCellWidth=str(w),targetCellHeight=str(h),
            previewLayout=f'@layout/sample_{key}',previewImage='@drawable/witch_music_notes')
        save_widget(tree,path)
# A fixed, coordinated playback accent on all lyric variants and their preview.
for key in ('np_2x2','np_4x2'):
    for name in (f'widget_{key}',f'sample_{key}'):
        path=res/'layout'/f'{name}.xml'
        tree=read_widget(path)
        change(by_id(tree,'widget_np_play'),background='@drawable/witch_disc')
        save_widget(tree,path)

# 1.1.0: measured widget geometry and transparent raster fallback.
from widget_layouts import install
install(res)

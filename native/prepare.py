"""Apply the WitchMusic variant to a clean pinned Mochy Music checkout."""
from pathlib import Path
import re, shutil
root = Path('upstream')
app = root/'app'
src = app/'src'
gradle = app/'build.gradle.kts'
data = gradle.read_text().replace('applicationId = "com.mochyy.mochymusic"', 'applicationId = "com.covenantdevs.witchwave.nativeplayer"')
data = re.sub(r'versionName = "[^"]+"','versionName = "1.0.6"',data)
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
    t = re.sub(r'(val DefaultThemeColor = Color\()0x[0-9a-fA-F]+',r'\g<1>0xFFC22B49',t)
    if s != t: 
        print(f)
        f.write_text(t)
shutil.copyfile('native/NOTICE.md',root/'WITCHMUSIC.md')

# WitchMusic 1.0.6, native Compose UI. Keep database, package, service and account providers.
from base64 import b64decode
from zlib import decompress
base = src/'main/kotlin/com/mochyy/mochymusic'
def patch(file,old,new):
    data=file.read_text()
    if data.count(old)!=1:
        raise ValueError(f'Unexpected source structure in {file}: {old[:48]}')
    file.write_text(data.replace(old,new))

patch(gradle, 'versionCode = 74', 'versionCode = 106')
shutil.copyfile('native/WitchWave.kt',base/'WitchMusic.kt')
for n in (500,700):
    (src/f'main/res/font/wave{n}.ttf').write_bytes(decompress(b64decode(Path(f'native/fonts/wave{n}.txt').read_text())))
(src/'main/assets').mkdir(exist_ok=True)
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
mono=re.sub(r'<path android:fillColor="#110c10"[^>]+/>','',mark).replace('#C22B49','#ffffff').replace('#DC3656','#ffffff').replace('#FF516D','#ffffff').replace('108dp','24dp')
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
foreground=re.sub(r'<path android:fillColor="#110c10"[^>]+/>','',mark)
(res/'drawable/witch_music_notes.xml').write_text(foreground)
(res/'values/witch_music_colors.xml').write_text('<resources><color name="witch_music_black">#0A0908</color></resources>')
(adaptive/'witchwave.xml').write_text('''<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
 <background android:drawable="@color/witch_music_black"/>
 <foreground android:drawable="@drawable/witch_music_notes"/>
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

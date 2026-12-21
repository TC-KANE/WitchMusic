"""WitchMusic's native RemoteViews layouts and matching launcher previews.
The layouts retain all existing receiver IDs and actions; only geometry changes.
"""
from pathlib import Path
import copy
import shutil
import xml.etree.ElementTree as ET

A = "{http://schemas.android.com/apk/res/android}"
ET.register_namespace("android", A)
M = "match_parent"
W = "wrap_content"
INK = "#FFF4F6"
SECONDARY = "#E3BAC7"
ACCENT = "#FF9CB4"

def node(tag, width=M, height=W, **props):
    props = {"layout_width": width, "layout_height": height, **props}
    return ET.Element(tag, {A+k: str(v) for k,v in props.items()})

def add(parent, element):
    parent.append(element)
    return element

def id_(name):
    return "@+id/" + name

def column(width=M, height=M, **props):
    return node("LinearLayout", width, height, orientation="vertical", **props)

def row(width=M, height=W, **props):
    return node("LinearLayout", width, height, orientation="horizontal", gravity="center_vertical", **props)

def card(tag="LinearLayout", **props):
    return node(tag,M,M,id="@android:id/background",background="@drawable/witch_widget_surface",clipToOutline="true",**props)

def text(name, size, value=None, *, color=INK, bold=False, lines=1, width=M, **props):
    p = dict(id=id_(name), textSize=f"{size}sp", textColor=color, maxLines=str(lines),
             ellipsize="end", includeFontPadding="false", fontFamily="sans-serif-medium" if bold else "sans-serif",
             **props)
    if value is not None: p["text"] = value
    return node("TextView",width,W,**p)

def art(name, width, height, *, src="@drawable/witch_widget_art", **props):
    return node("ImageView",width,height,id=id_(name),scaleType="fitCenter",src=src,contentDescription="@string/album_art",**props)

def icon(name, drawable, description, width, height, *, pad="6dp", bg="@android:color/transparent", **props):
    return node("ImageButton",width,height,id=id_(name),src="@drawable/"+drawable,
                scaleType="centerInside",padding=pad,background=bg,contentDescription="@string/"+description,**props)

def controls(prefix="widget_np_", *, h=36, width=M, five=False, gap=3):
    """A measured control strip: backgrounds are always square and never inherit
    the card's height. Transparent buttons get separate, equally-sized touch slots."""
    r = row(width,f"{h}dp",layout_gravity="center")
    entries = [("prev","ic_np_prev","widget_np_previous"),("play","ic_np_play","play_pause"),("next","ic_np_next","widget_np_next")]
    if five: entries = [("like","ic_np_star","like"), *entries, ("repeat","ic_np_repeat","widget_np_repeat")]
    for i,(key, drawable, desc) in enumerate(entries):
        play = key == "play"
        slot = add(r,node("FrameLayout",f"{h}dp" if play else "0dp",f"{h}dp",
                           **({} if play else {"layout_weight":"1"}),layout_marginStart=f"{gap}dp" if i else "0dp"))
        add(slot,icon(prefix+key,drawable,desc,M,M,
                      pad="2dp" if h<30 else "5dp",
                      bg="@drawable/witch_widget_control" if play else "@android:color/transparent",
                      layout_gravity="center"))
    return r

def lyric_flipper(prefix="widget_np_", *, size=13, next_size=10, next_gap="3dp"):
    f = node("ViewFlipper",M,"0dp",id=id_(prefix+"lyric_flipper"),layout_weight="1",animateFirstView="false",autoStart="false",
             inAnimation="@anim/widget_lyric_in",outAnimation="@anim/widget_lyric_out")
    for suffix in ("a","b"):
        c=add(f,column(gravity="center_vertical"))
        add(c,text(prefix+"lyric_"+suffix,size,"@string/widget_np_lyrics_unavailable" if suffix=="a" else None,bold=True,lines=2))
        add(c,text(prefix+"next_"+suffix,next_size,color=SECONDARY,layout_marginTop=next_gap))
    return f

def backdrop(root):
    # An album cover stays subtly behind the lyrics; it is never a giant foreground icon.
    add(root, node("ImageView",M,M,id=id_("widget_np_backdrop"),
        scaleType="centerCrop",src="@drawable/witch_widget_surface",contentDescription="@string/album_art"))
    return add(root, column(background="@drawable/witch_widget_veil",padding="9dp"))

def vinyl():
    root=card(orientation="vertical",padding="10dp")
    add(root,art("widget_turntable_album_art",M,"0dp",layout_weight="1",src="@drawable/widget_turntable_default_art",layout_marginBottom="6dp"))
    r=add(root,row(M,"34dp"))
    add(r,icon("widget_turntable_prev_button","ic_widget_skip_previous","previous","0dp",M,layout_weight="1",pad="6dp"))
    frame=add(r,node("FrameLayout","34dp","34dp",id=id_("widget_turntable_play_container"),background="@drawable/witch_widget_control",layout_marginStart="3dp",layout_marginEnd="3dp"))
    add(frame,art("widget_turntable_play_pause","21dp","21dp",src="@drawable/ic_widget_play_secondary",layout_gravity="center"))
    frame[-1].set(A+"contentDescription","@string/play_pause")
    add(r,icon("widget_turntable_next_button","ic_widget_skip_next","next","0dp",M,layout_weight="1",pad="6dp"))
    return root

def cover():
    root=card("FrameLayout")
    c=backdrop(root)
    add(c,text("widget_np_track",11,"WitchMusic",color=ACCENT,bold=True))
    add(c,lyric_flipper(size=12))
    control=controls(h=34)
    control.set(A+"layout_marginTop","3dp")
    add(c,control)
    return root

def bar(short=True):
    """The narrow version accommodates the complete five-control strip at 250dp."""
    p=1 if short else 2
    h=21 if short else 28
    root=card(orientation="horizontal",gravity="center_vertical",paddingStart="9dp",paddingEnd="9dp",paddingTop=f"{p}dp",paddingBottom=f"{p}dp")
    add(root,art("widget_np_art",f"{34 if short else 42}dp",M))
    c=add(root,column("0dp",W,layout_weight="1",layout_marginStart="9dp"))
    add(c,text("widget_np_title",10 if short else 11,"@string/widget_np_preview_title_artist",bold=True,gravity="center_horizontal"))
    r=controls(h=h,five=True,gap=2)
    r.set(A+"layout_marginTop","1dp" if short else "2dp")
    add(c,r)
    return root

def bar_comfortable():
    return bar(short=False)

def bar_wide():
    """A genuinely wide launcher slot puts title and transport on the same axis."""
    r=card(orientation="horizontal",gravity="center_vertical",paddingStart="12dp",paddingEnd="12dp",paddingTop="5dp",paddingBottom="5dp")
    add(r,art("widget_np_art","51dp",M))
    add(r,text("widget_np_title",13,"@string/widget_np_preview_title_artist",width="0dp",layout_weight="1",
               layout_marginStart="11dp",layout_marginEnd="10dp",bold=True,lines=2))
    add(r,controls(h=39,width="190dp",five=True,gap=3))
    return r

def progress(parent):
    add(parent,node("ProgressBar",M,"3dp",id=id_("widget_np_progress"),
        layout_marginTop="3dp",max="1000",progress="0",progressDrawable="@drawable/widget_np_progress",progressTint="#F04E71",progressBackgroundTint="#633044",**{"minHeight":"3dp","maxHeight":"3dp"}))
    parent[-1].set("style","?android:attr/progressBarStyleHorizontal")
    times=add(parent,row(M,W,layout_marginTop="2dp"))
    add(times,text("widget_np_elapsed",9.5,"@string/widget_np_time_zero",width="0dp",layout_weight="1",color=SECONDARY))
    add(times,text("widget_np_duration",9.5,"@string/widget_np_time_zero",width=W,color=SECONDARY))

def studio():
    root=card("FrameLayout")
    add(root,node("ImageView",M,M,id=id_("widget_np_backdrop"),scaleType="centerCrop",src="@drawable/witch_widget_surface",contentDescription="@string/album_art"))
    r=add(root,row(M,M,background="@drawable/witch_widget_veil",paddingStart="10dp",paddingEnd="10dp",paddingTop="7dp",paddingBottom="7dp"))
    c=add(r,column("0dp",M,layout_weight="1"))
    head=add(c,row(M,"22dp"))
    add(head,text("widget_np_track",11,"WitchMusic",width="0dp",layout_weight="1",color=ACCENT,bold=True))
    add(head,icon("widget_np_like","ic_np_star","like","28dp",M,pad="4dp",layout_marginStart="4dp"))
    add(c,lyric_flipper(size=12.5,next_size=9.5,next_gap="2dp"))
    progress(c)
    right=add(r,column("100dp",M,layout_weight="0.20",layout_marginStart="12dp",gravity="center_horizontal"))
    add(right,art("widget_np_art",M,"0dp",layout_weight="1",layout_marginBottom="5dp"))
    add(right,controls(h=34,width="100dp",gap=2))
    return root

def favorites():
    root=card(orientation="horizontal",paddingStart="10dp",paddingEnd="10dp",paddingTop="6dp",paddingBottom="6dp",gravity="center_vertical")
    # fitCenter keeps the cover square even when the slot's height is constrained.
    add(root,art("widget_album_art","102dp",M))
    c=add(root,column("0dp",W,layout_weight="1",layout_marginStart="12dp"))
    add(c,text("widget_song_title",15,"@string/not_playing",bold=True))
    add(c,text("widget_artist_name",12,"@string/tap_to_play",color=SECONDARY,layout_marginTop="3dp"))
    r=add(c,row(M,"38dp",layout_marginTop="8dp"))
    track=add(r,node("FrameLayout","0dp","4dp",layout_weight="1",layout_marginEnd="8dp"))
    add(track,node("ImageView",M,M,id=id_("widget_progress_track"),src="@drawable/widget_progress_track",scaleType="fitXY"))
    add(track,node("ImageView",M,M,id=id_("widget_progress_fill"),src="@drawable/widget_progress_clip",scaleType="fitXY"))
    add(r,icon("widget_like_button","ic_widget_heart_outline_nav","like","34dp","38dp",pad="5dp",layout_marginEnd="4dp"))
    play=add(r,node("FrameLayout","38dp","38dp",id=id_("widget_play_pause_container"),background="@drawable/witch_widget_control"))
    play_icon=add(play,art("widget_play_pause","23dp","23dp",src="@drawable/ic_widget_play",layout_gravity="center"))
    play_icon.set(A+"contentDescription","@string/play_pause")
    return root

def compact_square():
    r=card(orientation="horizontal",gravity="center_vertical",padding="4dp")
    add(r,art("widget_compact_album_art","0dp",M,layout_weight="1"))
    play=add(r,node("FrameLayout","32dp","32dp",id=id_("widget_compact_play_container"),background="@drawable/witch_widget_control",layout_marginStart="6dp"))
    add(play,art("widget_compact_play_pause","20dp","20dp",src="@drawable/ic_widget_play_low",layout_gravity="center")).set(A+"contentDescription","@string/play_pause")
    return r

def compact_wide(short=False):
    r=card(orientation="horizontal",paddingStart="7dp" if short else "12dp",paddingEnd="7dp" if short else "12dp",paddingTop="3dp" if short else "5dp",paddingBottom="3dp" if short else "5dp",gravity="center_vertical")
    add(r,art("widget_wide_album_art","32dp" if short else "51dp",M))
    c=add(r,column("0dp",W,layout_weight="1",layout_marginStart="7dp" if short else "11dp",layout_marginEnd="4dp" if short else "8dp",gravity="center_vertical"))
    add(c,text("widget_wide_song_title",11 if short else 14,"@string/not_playing",bold=True))
    add(c,text("widget_wide_artist_name",9 if short else 12,"@string/tap_to_play",color=SECONDARY,layout_marginTop="2dp"))
    if not short:
        track=add(c,node("FrameLayout",M,"3dp",layout_marginTop="5dp"))
        add(track,node("ImageView",M,M,id=id_("widget_wide_progress_track"),src="@drawable/widget_progress_track",scaleType="fitXY"))
        add(track,node("ImageView",M,M,id=id_("widget_wide_progress_fill"),src="@drawable/widget_progress_clip",scaleType="fitXY"))

    add(r,icon("widget_wide_like_button","ic_widget_heart_outline_nav","like","28dp" if short else "38dp","28dp" if short else "38dp",pad="4dp"))
    play=add(r,node("FrameLayout","28dp" if short else "38dp","28dp" if short else "38dp",id=id_("widget_wide_play_container"),background="@drawable/witch_widget_control",layout_marginStart="5dp"))
    add(play,art("widget_wide_play_pause","22dp","22dp",src="@drawable/ic_widget_play_low",layout_gravity="center")).set(A+"contentDescription","@string/play_pause")
    return r

def compact_wide_short():
    return compact_wide(short=True)

VARIANTS={
    "widget_np_4x1_comfortable":bar_comfortable,
    "widget_np_4x1_wide":bar_wide,
    "widget_compact_square":compact_square,
    "widget_compact_wide":compact_wide,
    "widget_compact_wide_short":compact_wide_short,
}

SPECS={
    "music":("widget_music_player", favorites,4,2,250,120,110,40,"horizontal|vertical"),
    "turntable":("widget_turntable",vinyl,2,2,110,110,110,110,"none"),
    "np_2x2":("widget_np_2x2",cover,2,2,110,120,110,110,"horizontal|vertical"),
    "np_4x1":("widget_np_4x1",bar,4,1,250,48,250,40,"horizontal"),
    "np_4x2":("widget_np_4x2",studio,4,2,250,120,250,110,"horizontal|vertical"),
}
SAMPLE={
    "widget_song_title":"WitchMusic","widget_artist_name":"Tu música",
    "widget_np_title":"WitchMusic · Tu música","widget_np_track":"WitchMusic",
    "widget_np_lyric_a":"Letra sincronizada","widget_np_next_a":"Siguiente verso",
    "widget_np_elapsed":"0:00","widget_np_duration":"0:00",
    "widget_wide_song_title":"WitchMusic","widget_wide_artist_name":"Tu música",
}
def sample_layout(root):
    root=copy.deepcopy(root)
    for el in root.iter():
        key=el.get(A+"id","").split("/")[-1]
        if key in SAMPLE:el.set(A+"text",SAMPLE[key])
    return root

def write(root,path):
    ET.indent(root,space="    ")
    ET.ElementTree(root).write(path,encoding="utf-8",xml_declaration=True)

def patch_runtime(res):
    """Use the very same size selection for idle and playing widgets."""
    k=res.parent/"kotlin/com/mochyy/mochymusic/widget"
    manager=k/"MetrolistWidgetManager.kt"
    receivers=k/"NowPlayingWidgetReceivers.kt"
    classic=k/"MusicWidgetReceiver.kt"
    def replace(src, a, b):
        if b in src: return src
        assert src.count(a)==1, a[:80]
        return src.replace(a,b,1)
    m=manager.read_text()
    m=replace(m,"""            val views = createNowPlaying4x1RemoteViews(title, artist, circularAlbumArt, isPlaying, isLiked, repeatMode)
            np4x1Ids.forEach { appWidgetManager.updateAppWidget(it, views) }""","""            // Each placed widget can have a different size. Don't reuse a wide layout for a short slot.
            np4x1Ids.forEach { id ->
                val layout = NowPlayingWidgetLayouts.bar(appWidgetManager.getAppWidgetOptions(id))
                val views = createNowPlaying4x1RemoteViews(title, artist, roundedAlbumArt, isPlaying, isLiked, repeatMode, layout)
                appWidgetManager.updateAppWidget(id, views)
            }""")
    m=replace(m,"""        repeatMode: Int,
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_np_4x1)""","""        repeatMode: Int,
        layout: Int,
    ): RemoteViews {
        val views = RemoteViews(context.packageName, layout)""")
    m=m.replace('R.id.widget_np_art, circularAlbumArt ?: getCircularDefaultIcon()', 'R.id.widget_np_art, circularAlbumArt ?: getRoundedDefaultIcon(48f)')
    m=replace(m,"private val classicDrawn = HashMap<Int, Boolean>()","private val classicDrawn = HashMap<Int, Int>()")
    m=replace(m,"val full = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT) >= 100","val layout = NowPlayingWidgetLayouts.classic(options)")
    m=replace(m,"classicDrawn[widgetId] == full","classicDrawn[widgetId] == layout")
    m=replace(m,"if (full) {\n                        val partial = RemoteViews(context.packageName, R.layout.widget_music_player)","if (layout == R.layout.widget_music_player) {\n                        val partial = RemoteViews(context.packageName, R.layout.widget_music_player)")
    m=replace(m,"classicDrawn[widgetId] = full","classicDrawn[widgetId] = layout")
    start=m.index("        val minWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)",m.index("private fun createRemoteViewsForSize")) if "        val minWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)" in m[m.index("private fun createRemoteViewsForSize"):] else -1
    end=m.index("\n    }",start) if start>=0 else -1
    m=m[:start]+"""        val layout = NowPlayingWidgetLayouts.classic(options)
        return when (layout) {
            R.layout.widget_compact_square -> createCompactSquareRemoteViews(albumArt, isPlaying)
            R.layout.widget_compact_wide, R.layout.widget_compact_wide_short ->
                createCompactWideRemoteViews(title, artist, albumArt, isPlaying, isLiked, layout, duration, currentPosition)
            else -> createRemoteViews(title, artist, albumArt, isPlaying, isLiked, duration, currentPosition)
        }"""+m[end:] if start>=0 else m
    m=replace(m,"""        isLiked: Boolean
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_compact_wide)""","""        isLiked: Boolean,
        layout: Int,
        duration: Long,
        currentPosition: Long
    ): RemoteViews {
        val views = RemoteViews(context.packageName, layout)""")
    m=replace(m,"""                        appWidgetManager.partiallyUpdateAppWidget(widgetId, partial)
                    }
                } else {""","""                        appWidgetManager.partiallyUpdateAppWidget(widgetId, partial)
                    } else if (layout == R.layout.widget_compact_wide) {
                        val partial = RemoteViews(context.packageName, layout)
                        partial.setInt(R.id.widget_wide_progress_fill, "setImageLevel", level.coerceIn(0, 10000))
                        appWidgetManager.partiallyUpdateAppWidget(widgetId, partial)
                    }
                } else {""")
    m=replace(m,"""        views.setTextViewText(R.id.widget_wide_artist_name, artist)

        if (albumArt""","""        views.setTextViewText(R.id.widget_wide_artist_name, artist)
        if (layout == R.layout.widget_compact_wide) {
            val level = if (duration > 0) ((currentPosition.toDouble() / duration.toDouble()) * 10000).toInt() else 0
            views.setInt(R.id.widget_wide_progress_fill, "setImageLevel", level.coerceIn(0, 10000))
        }

        if (albumArt""")
    manager.write_text(m)
    r=receivers.read_text()
    r=replace(r,"    protected abstract val layoutRes: Int","    protected abstract val layoutRes: Int\n    protected open fun layoutFor(options: Bundle): Int = layoutRes")
    r=replace(r,"""            val views = RemoteViews(context.packageName, layoutRes)
            bindIdle(context, views)
            views.setOnClickPendingIntent(android.R.id.background, NowPlayingWidgetIntents.openApp(context))
            buttons.forEachIndexed { index, (viewId, action) ->
                views.setOnClickPendingIntent(
                    viewId,
                    NowPlayingWidgetIntents.broadcast(context, this::class.java, action, index)
                )
            }
            appWidgetIds.forEach { appWidgetManager.updateAppWidget(it, views) }""","""            appWidgetIds.forEach { id ->
                val views = RemoteViews(context.packageName, layoutFor(appWidgetManager.getAppWidgetOptions(id)))
                bindIdle(context, views)
                views.setOnClickPendingIntent(android.R.id.background, NowPlayingWidgetIntents.openApp(context))
                buttons.forEachIndexed { index, (viewId, action) ->
                    views.setOnClickPendingIntent(
                        viewId,
                        NowPlayingWidgetIntents.broadcast(context, this::class.java, action, index)
                    )
                }
                appWidgetManager.updateAppWidget(id, views)
            }""")
    r=replace(r,"        if (!MusicService.isRunning) return","""        if (!MusicService.isRunning) {
            onUpdate(context, appWidgetManager, intArrayOf(appWidgetId))
            return
        }""")
    r=replace(r,"    override val layoutRes = R.layout.widget_np_4x1","    override val layoutRes = R.layout.widget_np_4x1\n    override fun layoutFor(options: Bundle): Int = NowPlayingWidgetLayouts.bar(options)")
    if "object NowPlayingWidgetLayouts" not in r:
        r+="""

internal object NowPlayingWidgetLayouts {
    fun bar(options: Bundle): Int {
        val width = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
        val height = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)
        return when {
            width >= 360 && height >= 52 -> R.layout.widget_np_4x1_wide
            height >= 52 -> R.layout.widget_np_4x1_comfortable
            else -> R.layout.widget_np_4x1
        }
    }

    fun classic(options: Bundle): Int {
        val width = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
        val height = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)
        return when {
            width <= 0 || height <= 0 -> R.layout.widget_music_player
            width < 180 -> R.layout.widget_compact_square
            width >= 240 && height >= 100 -> R.layout.widget_music_player
            width >= 250 && height >= 58 -> R.layout.widget_compact_wide
            else -> R.layout.widget_compact_wide_short
        }
    }
}
"""
    receivers.write_text(r)
    r=classic.read_text()
    start=r.index('            val views = android.widget.RemoteViews')
    end=r.index('            return',start)
    if 'NowPlayingWidgetLayouts.classic' not in r:
        r=r[:start]+"""            appWidgetIds.forEach { id ->
                val layout = NowPlayingWidgetLayouts.classic(appWidgetManager.getAppWidgetOptions(id))
                val views = android.widget.RemoteViews(context.packageName, layout)
                val open = NowPlayingWidgetIntents.openApp(context)
                views.setOnClickPendingIntent(android.R.id.background, open)
                when (layout) {
                    com.mochyy.mochymusic.R.layout.widget_compact_square -> {
                        views.setOnClickPendingIntent(com.mochyy.mochymusic.R.id.widget_compact_album_art, open)
                        views.setOnClickPendingIntent(com.mochyy.mochymusic.R.id.widget_compact_play_container, open)
                    }
                    com.mochyy.mochymusic.R.layout.widget_compact_wide, com.mochyy.mochymusic.R.layout.widget_compact_wide_short -> {
                        views.setTextViewText(com.mochyy.mochymusic.R.id.widget_wide_song_title, "WitchMusic")
                        views.setTextViewText(com.mochyy.mochymusic.R.id.widget_wide_artist_name, "Abrir reproductor")
                        views.setOnClickPendingIntent(com.mochyy.mochymusic.R.id.widget_wide_album_art, open)
                        views.setOnClickPendingIntent(com.mochyy.mochymusic.R.id.widget_wide_play_container, open)
                        views.setOnClickPendingIntent(com.mochyy.mochymusic.R.id.widget_wide_like_button, open)
                    }
                    else -> {
                        views.setTextViewText(com.mochyy.mochymusic.R.id.widget_song_title, "WitchMusic")
                        views.setTextViewText(com.mochyy.mochymusic.R.id.widget_artist_name, "Abrir reproductor")
                        views.setOnClickPendingIntent(com.mochyy.mochymusic.R.id.widget_album_art, open)
                        views.setOnClickPendingIntent(com.mochyy.mochymusic.R.id.widget_play_pause_container, open)
                        views.setOnClickPendingIntent(com.mochyy.mochymusic.R.id.widget_like_button, open)
                    }
                }
                appWidgetManager.updateAppWidget(id, views)
            }
"""+r[end:]
        # Idle hosts also redraw after resize, rather than showing the old two-row card in a one-row slot.
        r=replace(r,"""        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)

        if (MusicService.isRunning)""","""        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        if (!MusicService.isRunning) {
            onUpdate(context, appWidgetManager, intArrayOf(appWidgetId))
            return
        }
        if (MusicService.isRunning)""")
    classic.write_text(r)

def install(res, *, copy_previews=True):
    # Single surface across all density/light/dark qualifiers, no dynamic Material overrides.
    d=res/"drawable"
    # Balance optical sizes: the star/repeat paths fill more of their viewport than transport symbols.
    for n in ("ic_np_star","ic_np_star_filled","ic_np_repeat","ic_np_repeat_on","ic_np_repeat_one"):
        f=d/(n+".xml")
        v=ET.parse(f).getroot()
        v.set(A+"width","20dp");v.set(A+"height","20dp")
        if n == "ic_np_star":
            v = ET.parse(d/"ic_widget_heart_outline_nav.xml").getroot()
            v.set(A+"width","22dp");v.set(A+"height","22dp")
        elif n == "ic_np_star_filled":
            v = ET.parse(d/"ic_widget_heart_nav.xml").getroot()
            v.set(A+"width","22dp");v.set(A+"height","22dp")
        if n in ("ic_np_star","ic_np_star_filled"):
            for path in v.iter("path"):path.set(A+"fillColor","#FF7895" if n.endswith("filled") else "#E3BAC7")
        write(v,f)
    (d/"witch_widget_surface.xml").write_text("""<shape xmlns:android="http://schemas.android.com/apk/res/android">
    <gradient android:angle="0" android:startColor="#35151F" android:centerColor="#21141B" android:endColor="#151219"/>
    <corners android:radius="20dp"/><stroke android:width="1dp" android:color="#744151"/>
</shape>""")
    (d/"witch_widget_veil.xml").write_text("""<shape xmlns:android="http://schemas.android.com/apk/res/android">
    <gradient android:angle="270" android:startColor="#CF281520" android:endColor="#F0141117"/>
    <corners android:radius="20dp"/><stroke android:width="1dp" android:color="#744151"/>
</shape>""")
    (d/"witch_widget_control.xml").write_text("""<shape xmlns:android="http://schemas.android.com/apk/res/android">
    <solid android:color="#C22B49"/><corners android:radius="10dp"/>
</shape>""")
    (d/"witch_widget_art.xml").write_text("""<layer-list xmlns:android="http://schemas.android.com/apk/res/android">
    <item><shape><solid android:color="#281820"/><corners android:radius="12dp"/><stroke android:width="1dp" android:color="#744151"/></shape></item>
    <item android:drawable="@drawable/witch_music_notes" android:gravity="fill"/>
</layer-list>""")
    # Avoid launcher/theme white progress in Estudio: pin the drawable and tint.
    progress_xml=d/"widget_np_progress.xml"
    progress_xml.write_text(progress_xml.read_text().replace("#66FFFFFF","#633044").replace("#FFFFFFFF","#F04E71"))
    # Grooved dark disc with a modest, firm centre mark; album art remains circular during playback.
    (d/"widget_turntable_default_art.xml").write_text("""<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">
    <path android:fillColor="#22151D" android:strokeColor="#744151" android:strokeWidth="1" android:pathData="M54,2 A52,52 0 1,1 53.99,2 Z"/>
    <path android:fillColor="#00000000" android:strokeColor="#472733" android:strokeWidth="1" android:pathData="M54,10 A44,44 0 1,1 53.99,10 Z M54,16 A38,38 0 1,1 53.99,16 Z M54,22 A32,32 0 1,1 53.99,22 Z"/>
    <path android:fillColor="#582235" android:strokeColor="#AE3B59" android:strokeWidth="1" android:pathData="M54,30 A24,24 0 1,1 53.99,30 Z"/>
    <group android:scaleX="0.54" android:scaleY="0.54" android:pivotX="54" android:pivotY="54">
       <path android:fillColor="#C22B49" android:pathData="M42,39L58,35V44L48,46.5V69C48,78 35,84 29,76C23,68 34,59 42,61Z"/>
       <path android:fillColor="#DC3656" android:pathData="M58,35L79,30V66C79,76 65,82 59,74C53,66 64,57 73,59V40.5L58,44Z"/>
       <path android:fillColor="#FF516D" android:pathData="M35,29Q36,35 42,36Q36,37 35,43Q34,37 28,36Q34,35 35,29Z"/>
    </group>
</vector>""")
    for key,(layout,make,w,h,mw,mh,rw,rh,mode) in SPECS.items():
        original=ET.parse(res/"layout"/f"{layout}.xml").getroot()
        root=make()
        ids=lambda el:{x.get(A+"id") for x in el.iter() if x.get(A+"id")}
        assert ids(original)==ids(root), (key,ids(original)-ids(root),ids(root)-ids(original))
        write(root,res/"layout"/f"{layout}.xml")
        write(sample_layout(root),res/"layout"/f"sample_{key}.xml")
        for folder in ("xml","xml-v31"):
            p=res/folder/f"{key}_widget_info.xml"
            provider=ET.parse(p).getroot()
            for k,v in {"minWidth":f"{mw}dp","minHeight":f"{mh}dp","minResizeWidth":f"{rw}dp","minResizeHeight":f"{rh}dp",
                        "targetCellWidth":str(w),"targetCellHeight":str(h),"resizeMode":mode,
                        "previewLayout":f"@layout/sample_{key}","previewImage":f"@drawable/witch_preview_{key}"}.items():
                provider.set(A+k,v)
            write(provider,p)
        if copy_previews:
            dest=res/"drawable-nodpi";dest.mkdir(exist_ok=True)
            shutil.copyfile(Path(__file__).resolve().parent/"widgets"/f"witch_preview_{key}.png",dest/f"witch_preview_{key}.png")
    for name,make in VARIANTS.items():
        write(make(),res/"layout"/f"{name}.xml")
    # Make both live idle art and preview art match. No package-manager launcher badge.
    manager=res.parent/"kotlin/com/mochyy/mochymusic/widget/MetrolistWidgetManager.kt"
    m=manager.read_text()
    sequential=["R.drawable.widget_turntable_default_art","R.drawable.witch_widget_art"]
    for drawable in sequential:
        old="val drawable = context.packageManager.getApplicationIcon(context.packageName)"
        replacement=f"val drawable = requireNotNull(context.getDrawable({drawable}))"
        if replacement not in m:
            assert old in m
            m=m.replace(old,replacement,1)
    m=m.replace("R.id.widget_np_backdrop, R.drawable.widget_np_gradient","R.id.widget_np_backdrop, R.drawable.witch_widget_surface")
    m=m.replace("const val CompactBelowDp = 140","const val CompactBelowDp = 126")
    manager.write_text(m)
    patch_runtime(res)

if __name__=="__main__":
    import sys
    install(Path(sys.argv[1]),copy_previews=False)

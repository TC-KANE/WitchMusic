'use strict'
const $=id=>document.getElementById(id)
const paths={
 home:'M3 10l9-7 9 7v11h-6v-7H9v7H3Z',explore:'M22 12a10 10 0 1 1-20 0 10 10 0 1 1 20 0M16 8l-3 5-5 3 3-5Z',
 back:'M15 5l-7 7 7 7M8 12h13',time:'M12 22a10 10 0 1 1 0-20 10 10 0 0 1 0 20ZM12 6v6l4 2',menu:'M3 6h18M3 12h18M3 18h18',download:'M12 3v12m-5-5 5 5 5-5M4 16v5h16v-5',
 people:'M14 8a4 4 0 1 1-8 0 4 4 0 0 1 8 0M3 21q0-6 7-6t7 6M17 5q6 3 0 7M19 15q3 1 3 5',
 speed:'M3 18a10 10 0 1 1 18 0M12 14l5-6M10 20h4',
 prefs:'M3 6h6m4 0h8M3 12h12m4 0h2M3 18h3m4 0h11M9 4h4v4H9ZM15 10h4v4h-4ZM6 16h4v4H6Z',
 radio:'M8 8q-4 4 0 8m8-8q4 4 0 8M5 5q-7 7 0 14M19 5q7 7 0 14M14 12a2 2 0 1 1-4 0 2 2 0 1 1 4 0',
 dice:'M5 3h14q2 0 2 2v14q0 2-2 2H5q-2 0-2-2V5q0-2 2-2M7 7h.6M16 7h.6M12 12h.6M7 17h.6M16 17h.6',
 up:'M5 15l7-7 7 7',down:'M5 9l7 7 7-7',queue:'M3 6h12M3 12h9M3 18h7M17 11v10M12 16h10',
 library:'M4 4v16M9 4v16M14 5l5 14',heart:'M12 21 3.8 13C-2 6 6 0 12 6 18 0 26 6 20.2 13Z',
 video:'M5 5h14q3 0 3 3v8q0 3-3 3H5q-3 0-3-3V8q0-3 3-3M10 9l5 3-5 3Z',
 spotify:'M22 12a10 10 0 1 1-20 0 10 10 0 1 1 20 0M6 9q7-2 12 1M7 12q5-1.5 10 1M8 15q4-1 8 1',
 plus:'M12 4v16M4 12h16',search:'M17 10a7 7 0 1 1-14 0 7 7 0 1 1 14 0M15 15l6 6',
 play:'M6 4l14 8-14 8Z',pause:'M6 5h4v14H6ZM14 5h4v14h-4Z',
 next:'M4 5l11 7-11 7ZM19 5v14',prev:'M20 5 9 12l11 7ZM5 5v14',
 shuffle:'M3 6c9 0 9 12 18 12m-3-3 3 3-3 3M3 18q4 0 7-4m4-5q3-3 7-3m-3-3 3 3-3 3',
 loop:'M4 11V9q0-4 4-4h12l-3-3m3 3-3 3M20 13v2q0 4-4 4H4l3 3m-3-3 3-3',
 volume:'M3 9h4l5-5v16l-5-5H3ZM16 8q4 4 0 8M19 5q7 7 0 14',
 mute:'M3 9h4l5-5v16l-5-5H3ZM16 9l6 6m0-6-6 6',lyrics:'M4 5h16M4 10h10M4 15h16M4 20h11',remove:'M6 6l12 12M6 18 18 6'
}
const icon=k=>'<svg width="21" height="21" viewBox="0 0 24 24" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" fill="'+(['play','pause','next','prev'].includes(k)?'currentColor':'none')+'" aria-hidden="true"><path d="'+paths[k]+'"/></svg>'
document.querySelectorAll('[data-i]').forEach(e=>e.innerHTML=icon(e.dataset.i))
function el(tag,text,cls){const e=document.createElement(tag);if(text!=null)e.textContent=text;if(cls)e.className=cls;return e}
function btn(label,fn,k){const b=el('button',label);b.onclick=fn;if(k)b.innerHTML=icon(k);b.setAttribute('aria-label',label);b.title=label;return b}
function link(label,url){const a=el('a',label);a.href=url;a.target='_blank';a.rel='noopener noreferrer';return a}
let timer
function toast(t){$('toast').textContent=t;$('toast').hidden=false;clearTimeout(timer);timer=setTimeout(()=>$('toast').hidden=true,4200)}
function load(k,d){try{return JSON.parse(localStorage.getItem('ww:'+k))??d}catch{return d}}
function save(k,v){try{localStorage.setItem('ww:'+k,JSON.stringify(v))}catch{toast('No se pudo conservar el cambio en este navegador.')}}
const audio=$('audio'),likes=new Set(load('likes',[])),covers=[0,1,2].map(n=>'media/'+n+'.jpg')
const library=['Umbral','Marea lenta','Luz violeta'].map((name,i)=>({name,artist:'WitchWave  ·  Nocturnos',get src(){return this.soundURL??=score(i)},art:covers[i],id:'demo'+i,duration:[61,69.6,54.4][i]}))
let current=library[0],page='library',db,verses=[],focusLine
let catalogStack=[],catalogOrigin='home',catalogScroll=new Map()
const storage=new Promise(resolve=>{
 try{
 const req=indexedDB.open('witchwave',1)
 req.onupgradeneeded=()=>req.result.createObjectStore('audio',{keyPath:'id'})
 req.onerror=req.onblocked=()=>resolve(false)
 req.onsuccess=()=>{db=req.result;const get=db.transaction('audio').objectStore('audio').getAll()
 get.onsuccess=()=>{for(const row of get.result)attach(row);resolve(true);render()}
 get.onerror=()=>resolve(false)}
 }catch{resolve(false)}
})
function write(method,value){return new Promise((ok,fail)=>{
 const tx=db.transaction('audio','readwrite')
 tx.objectStore('audio')[method](value)
 tx.oncomplete=ok;tx.onabort=tx.onerror=fail
})}
let tagQueue=Promise.resolve()
function attach({id,file,persisted=true}){
 const parts=file.name.replace(/\.[^.]+$/,'').split(' - ')
 const artist=parts.length>1?parts.shift():'Archivo local'
 const track={id,bytes:file.size,name:parts.join(' - '),artist,art:covers[library.length%3],src:URL.createObjectURL(file),local:true,persisted}
 library.push(track);if(allSongs){pool=library.slice();upcoming.push(track)}
 tagQueue=tagQueue.then(async()=>{
  const tags=await embeddedTags(file)
  const art=await embeddedArt(file).catch(()=>null)
  if(!library.includes(track)){if(art)URL.revokeObjectURL(art);return}
  Object.assign(track,tags)
  if(art)track.art=art
  if(track===current){
   $('art').src=$('thumb').src=track.art;tint()
   for(const id of ['name','now'])$(id).textContent=track.name
   for(const id of ['by','artist'])$(id).textContent=track.artist
   document.dispatchEvent(new Event('waveTrack'))
  }
  render()
 }).catch(()=>{})
 if(load('eco',false))return
 const probe=new Audio();probe.preload='metadata';probe.onloadedmetadata=()=>{track.duration=probe.duration;render()};probe.src=track.src
}
$('add').onclick=()=>$('files').click()
let importState=[]
function updateImport(){
 const count=importState.filter(t=>t.state==='En espera'||t.state==='Importando').length
 $('downloadBadge').hidden=!count;$('downloadBadge').textContent=count>99?'99+':count
 $('downloadOpen').setAttribute('aria-label','Descargas y archivos · '+count+' pendientes')
 if(typeof paintDownloads==='function'&&$('panel').open&&!$('downloadsPage').hidden)paintDownloads()
}
$('files').onchange=async e=>{
 const files=[...e.target.files];e.target.value=''
 if(importState.some(t=>t.state==='En espera'||t.state==='Importando'))return toast('Esperá a que termine la importación actual.')
 let added=0,temporary=false
 importState=files.filter(file=>!library.some(t=>t.id==='local:'+file.name+':'+file.size+':'+file.lastModified)).map(file=>({file,state:'En espera'}))
 updateImport();await storage
 for(const task of importState){
 const file=task.file,id='local:'+file.name+':'+file.size+':'+file.lastModified
 if(library.some(t=>t.id===id)){task.state='Ya guardado';updateImport();continue}
 task.state='Importando';updateImport()
 let persisted=true
 try{await write('put',{id,file})}catch{temporary=true;persisted=false}
 attach({id,file,persisted});added++;task.state=persisted?'Guardado':'Solo esta sesión';updateImport()
 }
 $('query').value='';if(!$('panel').open)go('library')
 toast(temporary?'Algunos archivos solo durarán esta sesión.':added?'Agregados · '+added:'No hay archivos nuevos.')
}
async function remove(t){
 if(!confirm('¿Quitar la copia de «'+t.name+'» de WitchWave? El archivo original se conserva.'))return
 if(db)try{await write('delete',t.id)}catch{return toast('No se pudo quitar la copia.')}
 if(current===t)select(library[0],false)
 library.splice(library.indexOf(t),1);forget(t)
 URL.revokeObjectURL(t.src);if(t.art.startsWith("blob:"))URL.revokeObjectURL(t.art);likes.delete(t.id);save('likes',[...likes]);save('lyrics:'+t.id,'');render()
}
function like(t){likes.has(t.id)?likes.delete(t.id):likes.add(t.id);save('likes',[...likes]);render()}
function render(){
 if(page==='catalog'){paintCatalog();paintQueue();$('love').classList.toggle('liked',likes.has(current.id));$('love').setAttribute('aria-pressed',likes.has(current.id));return}
 const q=$('query').value.toLowerCase().trim()
 const list=visible=library.filter(t=>(page!=='likes'||likes.has(t.id))&&(t.name+' '+t.artist).toLowerCase().includes(q))
 $('heading').textContent=page==='home'?'Para escuchar':page==='search'?'En este dispositivo':page==='likes'?'Favoritos':'Canciones'
 $('count').textContent=list.length+(list.length===1?' pista':' pistas')
 $('songs').replaceChildren()
 if(!list.length)$('songs').append(el('p',q?'No hay coincidencias.':'Marcá una pista con el corazón para verla acá.'))
 for(const t of list){
 const row=el('div',null,'entry'+(t===current?' current':'')),pick=el('button',null,'pick'),img=el('img'),info=el('span')
 img.loading='lazy';img.decoding='async';img.src=t.art;img.alt='';info.append(el('strong',t.name),el('small',t.artist));pick.append(img,info)
 pick.onclick=()=>{resetPool(list,t);t===current?toggle():select(t)}
 const fav=btn(likes.has(t.id)?'Quitar favorito':'Marcar favorito',()=>like(t),'heart')
 fav.classList.toggle('liked',likes.has(t.id))
 row.append(pick,el('time',fmt(t.duration)),fav)
 row.append(btn('Reproducir después',()=>prioritize(t),'queue'))
 if(t.local)row.append(btn('Quitar archivo',()=>remove(t),'remove'))
 $('songs').append(row)
 }
 paintQueue();paintRecentShelf()
 $('love').innerHTML=icon('heart');$('love').classList.toggle('liked',likes.has(current.id))
 $('love').setAttribute('aria-pressed',likes.has(current.id))
}
// Render large libraries after the browser has received the playback request.
let renderFrame=0,playAttempt=0
function renderSoon(){
 if(renderFrame)return
 renderFrame=requestAnimationFrame(()=>{renderFrame=0;render()})
}
function controls(){
 const q=$('queuePlay');if(q){const label=audio.paused?'Reproducir':'Pausar';q.innerHTML=icon(audio.paused?'play':'pause');q.title=label;q.setAttribute('aria-label',label)}

 const playing=!audio.paused
 $('play').innerHTML=icon(playing?'pause':'play')
 $('play').setAttribute('aria-label',playing?'Pausar':'Reproducir')
 $('listen').innerHTML=$('play').innerHTML+(playing?'Pausar':'Reproducir')
 $('status').textContent=playing?'Sonando ahora':'En el reproductor'
}
function start(){
 const attempt=++playAttempt
 $('frame').replaceChildren()
 enableSound()
 $('status').textContent='Cargando audio…'
 audio.play().catch(e=>{
  if(attempt!==playAttempt||e.name==='AbortError')return
  controls();toast('No se pudo reproducir. Revisá el formato o pulsá Reproducir.')
 })
}
function select(t,auto=true){
 if(!t)return
 playAttempt++;if(t!==current&&window.waveBack)cancelPlan();current=t;audio.src=t.src;audio.playbackRate=Number($('speed').value);tint()
 for(const id of ['name','now'])$(id).textContent=t.name
 for(const id of ['by','artist'])$(id).textContent=t.artist
 for(const id of ['art','thumb'])$(id).src=t.art
 if('mediaSession' in navigator&&window.MediaMetadata)navigator.mediaSession.metadata=new MediaMetadata({title:t.name,artist:t.artist})
 $('seek').value=0;$('elapsed').textContent='0:00';$('duration').textContent=fmt(t.duration)
 controls();if(auto)start();renderSoon();document.dispatchEvent(new Event('waveTrack'));if($('words').open)showLyrics()
}
function toggle(){if(audio.paused)start();else{playAttempt++;audio.pause()}}

audio.onplay=audio.onpause=controls
audio.onended=()=>{if($('sleep').value==='end'){cancelSleep();audio.currentTime=0;return}if(!upcoming.length&&repeatMode==='off'&&mode!=='radio'){audio.currentTime=0;controls();return}skip(1)}
audio.onloadedmetadata=()=>{current.duration=audio.duration;$('duration').textContent=fmt(audio.duration);renderSoon()}
audio.onwaiting=()=>{if(!audio.paused)$('status').textContent='Cargando audio…'}
audio.ontimeupdate=()=>{
 $('elapsed').textContent=fmt(audio.currentTime)
 $('seek').value=audio.duration?1000*audio.currentTime/audio.duration:0
 if($('words').open)highlight()
}
$('seek').oninput=e=>{if(Number.isFinite(audio.duration))audio.currentTime=e.target.value*audio.duration/1000}
$('play').onclick=$('listen').onclick=toggle
$('next').onclick=()=>skip(1);$('prev').onclick=()=>skip(-1)
$('love').onclick=()=>like(current)
$('random').onclick=()=>switchMode('shuffle')
const repeatLabels={off:'Sin repetición',all:'Repetir lista',one:'Repetir canción'}
let repeatMode='off'
function setRepeat(value){
 repeatMode=value;audio.loop=value==='one'
 $('loop').classList.toggle('on',value!=='off')
 $('loop').setAttribute('aria-label',repeatLabels[value])
}
$('loop').onclick=()=>{
 if($('sleep').value==='end')cancelSleep()
 setRepeat({off:'all',all:'one',one:'off'}[repeatMode])
 if(!$('player').open)toast(repeatLabels[repeatMode])
}
audio.volume=.8
$('vol').oninput=e=>{audio.muted=false;audio.volume=+e.target.value}
$('mute').onclick=()=>audio.muted=!audio.muted
audio.onvolumechange=()=>$('mute').innerHTML=icon(audio.muted||!audio.volume?'mute':'volume')
$('query').oninput=render
document.addEventListener('keydown',e=>{if(e.code==='Space'&&e.target===document.body){e.preventDefault();toggle()}})
if('mediaSession' in navigator)for(const [k,fn] of Object.entries({nexttrack:()=>skip(1),previoustrack:()=>skip(-1),play:start,pause:()=>audio.pause()}))try{navigator.mediaSession.setActionHandler(k,fn)}catch{}
function showLyrics(){
 $('songTitle').textContent=current.name
 $('text').value=load('lyrics:'+current.id,'')
 verses=lrc($('text').value);focusLine=null
 $('lines').replaceChildren(...verses.map(v=>el('p',v.text)))
 highlight()
}
function highlight(){
 let index=-1;verses.forEach((v,i)=>{if(v.time>=0&&v.time<=audio.currentTime)index=i})
 if(focusLine===index)return
 focusLine=index
 const box=$('lines');box.querySelector('.on')?.classList.remove('on')
 const line=box.children[index]
 if(line){line.classList.add('on');box.scrollTop=line.offsetTop-box.offsetTop-box.clientHeight/2}
}
$('lyrics').onclick=()=>{$('words').showModal();showLyrics()}
$('apply').onclick=()=>{save('lyrics:'+current.id,$('text').value);showLyrics()}
$('close').onclick=()=>$('words').close()
function go(p){
 if(p!=='catalog'){catalogStack=[];catalogScroll.clear()}
 $('catalog').hidden=p!=='catalog'
 $('musicBar').hidden=p!=='home'||load('source','youtube')!=='youtube'
 page=p;document.body.dataset.page=p;document.body.classList.remove('expanded')
 const titles={home:'Inicio',explore:'Explorar',station:'Radio',library:'Biblioteca',likes:'Biblioteca',search:'Buscar'}
 $('title').textContent=titles[p]||'';$('title').hidden=!titles[p]
 $('tools').hidden=!['library','likes'].includes(p)
 $('likes').classList.toggle('on',p==='likes')
 $('browse').hidden=p!=='explore';$('finder').hidden=p!=='search';$('station').hidden=p!=='station'
 if(p==='station')buildRadio();if(p==='explore')genres()
 if(p==='search')$('query').focus()
 $('spotifyPanel').hidden=p!=='spotify'
 const local=['home','search','library','likes'].includes(p)
 document.querySelectorAll('aside nav button').forEach(b=>b.classList.toggle('active',b.dataset.page===({youtube:'explore',spotify:'explore',likes:'library'}[p]||p)))
 $('ytTools').hidden=p!=='youtube';$('results').hidden=p!=='youtube'||!$('resultTitle').textContent; $('local').hidden=!local;$('external').hidden=!['youtube','spotify'].includes(p)
 $('query').parentElement.hidden=!local
 $('frame').replaceChildren();$('query').value=''
 if(p==='catalog')paintCatalog()
 else if(local)render()
 else if(!$('external').hidden){
 const yt=p==='youtube'
 $('service').textContent=yt?'YouTube Music':'Spotify'
 $('guide').textContent=yt?'Pegá un enlace de YouTube Music o YouTube. Para una lista completa usá su enlace de playlist. La reproducción usa los controles oficiales de YouTube.':'Guardá accesos a tus playlists. Se abren en Spotify, donde controlás la reproducción.'
 $('link').value='';$('link').placeholder=yt?'https://music.youtube.com/…':'https://open.spotify.com/playlist/…'
 $('extras').replaceChildren(yt?link('Buscar en YouTube Music ↗','https://music.youtube.com/'):link('Mi biblioteca en Spotify ↗','https://open.spotify.com/collection/playlists'))
 if(!yt&&!window.Wave&&location.protocol!=='file:'&&!window.standalone)$('extras').append(link('Consultar mis playlists ↗','spotify.html'))
 saved()
 }
 window.scrollTo(0,0)
}
function openLocalCatalog(route){
 if(!route)return
 if(page!=='catalog'){catalogOrigin=page;catalogStack=[];catalogScroll.clear()}
 if(catalogStack.at(-1)?.key!==route.key){if(catalogStack.length)catalogScroll.set(catalogStack.at(-1).key,window.scrollY);catalogStack.push(route)}
 if(catalogStack.length>12)catalogScroll.delete(catalogStack.shift().key)
 if($('player').open)$('player').close()
 go('catalog')
}
function backCatalog(){
 const old=catalogStack.pop();if(old&&!catalogStack.some(r=>r.key===old.key))catalogScroll.delete(old.key)
 if(catalogStack.length){paintCatalog();window.scrollTo(0,catalogScroll.get(catalogStack.at(-1).key)||0)}
 else go(catalogOrigin)
}
function paintCatalog(){
 const route=catalogStack.at(-1);if(!route)return
 const parent=route.kind==='section'?route.parent:route
 const box=$('catalog'),tracks=catalogTracks(library,parent),albums=catalogAlbums(tracks)
 const renderAlbums=(values,rail=false)=>{
  const grid=el('div',null,'catalog-albums'+(rail?' catalog-rail':''))
  for(const a of values){
   const card=btn(a.name,()=>openLocalCatalog(a)),art=el('img')
   art.src=a.art||covers[0];art.alt='';card.replaceChildren(art,el('strong',a.name));grid.append(card)
  }
  box.append(grid)
 }
 const renderSongs=values=>{
  const songs=el('div',null,'catalog-songs');box.append(songs)
  for(const t of values){
   const row=el('div',null,'entry'),pick=btn(t.name,()=>{resetPool(tracks,t);select(t)}),art=el('img'),info=el('span')
   pick.className='pick';art.src=t.art;art.alt='';info.append(el('strong',t.name),el('small',t.artist));pick.replaceChildren(art,info)
   row.append(pick,el('time',fmt(t.duration)),btn('Agregar a la cola',()=>prioritize(t),'queue'));songs.append(row)
  }
  if(!values.length)box.append(el('p','No hay pistas de este catálogo en tu biblioteca.'))
 }
 const heading=(title,section,more)=>{
  const head=el('div',null,'catalog-section-heading');head.append(el('h3',title))
  if(more){const all=btn('Ver todo',()=>openLocalCatalog(catalogSectionRoute(parent,section)));all.className='catalog-all';all.setAttribute('aria-label','Ver todo: '+title);head.append(all)}
  box.append(head)
 }
 if(route.kind==='section'){
  const title=el('div',null,'catalog-section-page'),back=btn('Volver',backCatalog)
  back.className='catalog-back';const labels=el('div');labels.append(el('h2',route.name),el('p',parent.name));title.append(back,labels);box.replaceChildren(title)
  if(route.section==='albums'){renderAlbums(albums);if(!albums.length)box.append(el('p','No hay álbumes vinculados en tu biblioteca.'))}
  else renderSongs(tracks)
  return
 }
 const hero=el('div',null,'catalog-hero '+route.kind),img=el('img'),info=el('div',null,'catalog-hero-info'),title=el('h2',route.name)
 img.src=route.art||covers[0];img.alt='';hero.append(img)
 const close=btn('Volver',backCatalog);close.className='catalog-back';hero.append(close)
 const subtitle=el('p',route.kind==='album'?[route.artist,tracks.length+' pistas'].filter(Boolean).join(' · '):'Tu biblioteca · '+tracks.length+' pistas','catalog-subtitle')
 const play=btn('Reproducir',()=>{if(tracks.length){resetPool(tracks,tracks[0]);select(tracks[0])}},'play')
 play.className='catalog-play';play.disabled=!tracks.length;info.append(title,subtitle,play);hero.append(info)
 box.replaceChildren(hero)
 if(route.kind==='album'&&route.artist){
  const artist=catalogRouteFor({artist:route.artist,art:route.art},'artist')
  if(artist){const a=btn('Ver artista · '+route.artist,()=>openLocalCatalog(artist));a.className='catalog-artist';box.append(a)}
 }
 if(route.kind==='artist'&&albums.length){heading('Álbumes de tu biblioteca','albums',albums.length>6);renderAlbums(albums.slice(0,6),true)}
 if(route.kind==='artist'){heading('Canciones de tu biblioteca','songs',tracks.length>5);renderSongs(tracks.slice(0,5))}
 else{heading('Lista de canciones','songs',false);renderSongs(tracks)}
}
function openItem(item){
 audio.pause();$('frame').replaceChildren()
 if(window.Wave){
  if(page==='spotify')Wave.visit(item.url)
  else if(load('systemMusic',false)&&!item.embed.includes('?playlist='))Wave.visit(item.url.replace('www.youtube.com','music.youtube.com'))
  else if(Wave.music&&!load('systemMusic',false))Wave.music(item.embed,item.url.replace('www.youtube.com','music.youtube.com'))
  else if(item.embed.includes('?playlist='))Wave.visit('https://www.youtube.com/watch_videos?video_ids='+item.id+','+item.embed.split('?playlist=')[1])
  else Wave.visit(item.url.replace('www.youtube.com','music.youtube.com'))
  return
 }
 if(page==='spotify'||location.protocol==='file:'||window.standalone){
 window.open(item.url,'_blank','noopener,noreferrer');return
 }
 const f=el('iframe');f.src=item.embed;f.title='YouTube';f.allow='encrypted-media; fullscreen; picture-in-picture';f.referrerPolicy='strict-origin-when-cross-origin'
 $('frame').append(f,link('Abrir en YouTube ↗',item.url));$('frame').scrollIntoView({block:'start'})
}
function saved(){
 const items=load(page,[])
 $('saved').replaceChildren(el('h3','Enlaces guardados'))
 for(const item of items){
 let safe
 try{safe=parseLink(item.url,page)}catch{continue}
 const row=el('div',null,'entry'),input=el('input')
 input.value=item.name;input.setAttribute('aria-label','Nombre del enlace');input.maxLength=90
 input.onchange=()=>{item.name=input.value.trim()||safe.id;save(page,items)}
 row.append(input,btn('Abrir',()=>openItem(safe)),btn('Quitar enlace',()=>{save(page,items.filter(x=>x.url!==item.url));saved()},'remove'))
 $('saved').append(row)
 }
 if(!items.length)$('saved').append(el('p','Al abrir un enlace se guarda en este navegador. Podés cambiarle el nombre.'))
}
$('linkForm').onsubmit=e=>{
 e.preventDefault()
 try{
 const item=parseLink($('link').value,page),items=load(page,[])
 if(!items.some(x=>x.url===item.url))save(page,[{url:item.url,name:item.id},...items])
 $('link').value='';saved();openItem(item)
 }catch{toast('Revisá que sea un enlace completo de '+$('service').textContent+'.')}
}
document.querySelectorAll('aside nav button').forEach(b=>b.onclick=()=>go(b.dataset.page))

// Local queue. Upcoming songs are explicit, including the shuffled order.
let pool=library.slice(),visible=pool,allSongs=true,upcoming=pool.slice(1),back=[],mode='normal',seed=current,showHistory=false,generation=0
let historyIds=load('history',[]);if(!Array.isArray(historyIds))historyIds=[]
const recentTracker=createRecentTracker()
let listenDays=load('listenDays',{})
if(!listenDays||typeof listenDays!=='object'||Array.isArray(listenDays))listenDays={}
const yearTracker=createYearTracker(({day,track,ms,plays})=>{
 const rows=Array.isArray(listenDays[day])?listenDays[day]:[]
 const old=rows.find(t=>t.id===track.id)
 if(old){old.ms+=ms;old.plays+=plays}else rows.push({...track,ms,plays})
 listenDays[day]=rows;save('listenDays',listenDays)
 if(typeof paintYear==='function'&&$('panel').open&&!$('yearPage').hidden)paintYear()
})
function observeYear(){
 const now=new Date(),day=now.getFullYear()+'-'+String(now.getMonth()+1).padStart(2,'0')+'-'+String(now.getDate()).padStart(2,'0')
 yearTracker.observe({track:current,day,position:audio.currentTime,now:performance.now(),active:!audio.paused&&!audio.seeking&&audio.readyState>=2&&!audio.ended,enabled:$('keep').checked,rate:audio.playbackRate})
}
audio.addEventListener('timeupdate',observeYear)
audio.addEventListener('playing',observeYear)
for(const event of ['pause','waiting','seeking','error'])audio.addEventListener(event,()=>yearTracker.interrupt())
for(const event of ['ended','emptied'])audio.addEventListener(event,()=>yearTracker.finish())
document.addEventListener('waveTrack',()=>yearTracker.finish())
window.addEventListener('pagehide',()=>yearTracker.finish())
function forget(t){
 pool=pool.filter(s=>s!==t);upcoming=upcoming.filter(s=>s!==t);back=back.filter(s=>s!==t)
 historyIds=historyIds.filter(id=>id!==t.id);save('history',historyIds)
 if(!pool.length){pool=library.slice();allSongs=true}
 if(seed===t)seed=current
}
function resetPool(list,t){
 pool=list.slice();allSongs=pool.length===library.length;generation++
 if(mode==='radio')mode='normal'
 upcoming=mode==='shuffle'?shuffled(pool.filter(s=>s!==t)):pool.slice(pool.indexOf(t)+1)
 if(t!==current)back.push(current)
 paintQueue()
}
function refill(){
 if(mode==='shuffle')return shuffled(pool,current)
 if(mode==='radio')return station(pool,seed,current)
 return pool.slice()
}
function skip(delta){
 if(delta<0){
 const prev=back.pop()||step(pool,current.id,-1,false)
 if(prev){upcoming=[current,...upcoming.filter(t=>t!==current&&t!==prev)];select(prev)}
 return
 }
 if(!upcoming.length)upcoming=refill()
 jump(0)
}
function jump(i){
 const t=upcoming.splice(i,1)[0];if(!t)return
 back.push(current);back=back.slice(-100);select(t)
}
function prioritize(t){
 if(t===current)return toast('Ya está seleccionada.')
 upcoming=[t,...upcoming.filter(x=>x!==t)];showHistory=false;paintQueue();toast('Sigue · '+t.name)
}
let queueDrag=null
function moveUpcoming(from,to){
 const next=moveQueueEntry(upcoming,from,to)
 if(next===upcoming)return
 generation++;upcoming=next;paintQueue()
}
function paintQueue(){
 const box=$('up');box.replaceChildren()
 $('upcoming').classList.toggle('on',!showHistory);$('historyTab').classList.toggle('on',showHistory)
 for(const key of ['mix','random','radio']){
 const active=mode===(key==='radio'?'radio':'shuffle')
 $(key).classList.toggle('on',active);$(key).setAttribute('aria-pressed',active)
 }
 const now=$('queueNow');now.replaceChildren()
 now.hidden=showHistory||!current
 if(!now.hidden){
  const cover=el('img'),info=el('div'),play=btn(audio.paused?'Reproducir':'Pausar',toggle,audio.paused?'play':'pause')
  cover.src=current.art;cover.alt='';info.append(el('small','EN EL REPRODUCTOR'),el('strong',current.name),el('span',current.artist));now.append(cover,info,play);play.id='queuePlay'
 }
 $('queueClear').hidden=showHistory||!upcoming.length
 const list=showHistory?historyIds.map(id=>library.find(t=>t.id===id)).filter(Boolean):upcoming
 const seconds=upcoming.reduce((n,t)=>n+(Number.isFinite(t.duration)?t.duration:0),0)
 $('mode').textContent=showHistory?'Últimas escuchas en este equipo':(mode==='radio'?'Radio · '+seed.name:mode==='shuffle'?'Aleatorio':'En orden')+' · '+upcoming.length+' siguientes'+(seconds>0?' · '+Math.round(seconds/60)+' min':'')
 if(!list.length)box.append(el('p',showHistory?'Todavía no hay escuchas.':'No hay canciones siguientes. Agregá más desde tu biblioteca.'))
 list.forEach((t,i)=>{
 const row=el('div',null,'entry queue-row'),pick=el('button',null,'pick'),art=el('img'),label=el('span')
 art.loading='lazy';art.decoding='async';art.src=t.art;art.alt='';label.append(el('strong',t.name),el('small',t.artist))
 if(!showHistory&&i===0)label.append(el('small','Siguiente','next-label'))
 pick.append(art,label)
 const live=()=>upcoming[i]===t?i:-1
 pick.onclick=()=>{if(showHistory){resetPool(library,t);select(t)}else if(live()>=0)jump(live())}
 if(!showHistory){
  const number=el('span',String(i+1).padStart(2,'0'),'queue-number');row.append(number)
 }
 row.append(pick)
 if(!showHistory){
  const actions=el('div',null,'queue-actions')
  const up=btn('Subir en la cola',()=>moveUpcoming(live(),live()-1),'up'),down=btn('Bajar en la cola',()=>moveUpcoming(live(),live()+1),'down')
  up.disabled=i===0;down.disabled=i===list.length-1
  actions.append(up,down,btn('Reproducir después',()=>moveUpcoming(live(),0),'next'),btn('Quitar de esta ronda',()=>{const j=live();if(j>=0){generation++;upcoming.splice(j,1);paintQueue()}},'remove'))
  row.append(actions)
  row.draggable=true
  row.addEventListener('dragstart',e=>{queueDrag={track:t,index:i};e.dataTransfer.effectAllowed='move';e.dataTransfer.setData('text/plain',String(i));row.classList.add('dragging')})
  row.addEventListener('dragend',()=>{queueDrag=null;row.classList.remove('dragging')})
  row.addEventListener('dragover',e=>{if(queueDrag){e.preventDefault();e.dataTransfer.dropEffect='move';row.classList.add('drop-target')}})
  row.addEventListener('dragleave',()=>row.classList.remove('drop-target'))
  row.addEventListener('drop',e=>{e.preventDefault();row.classList.remove('drop-target');const from=queueDrag&&upcoming[queueDrag.index]===queueDrag.track?queueDrag.index:-1,to=live();queueDrag=null;moveUpcoming(from,to)})
 }
 box.append(row)
 })
}
$('queueClear').onclick=()=>{
 if(!upcoming.length||!confirm('¿Vaciar las canciones siguientes? La música actual y tu biblioteca se conservan.'))return
 generation++;upcoming=[];mode='normal';setRepeat('off');paintQueue();controls()
}
$('upcoming').onclick=()=>{showHistory=false;paintQueue()}
$('historyTab').onclick=()=>{showHistory=true;paintQueue()}
function paintRecentShelf(){
 const shelf=$('recentShelf'),box=$('recentTracks')
 shelf.hidden=page!=='home';box.replaceChildren()
 const tracks=historyIds.map(id=>library.find(t=>t.id===id)).filter(Boolean).slice(0,8)
 $('recentAll').hidden=!tracks.length
 if(!tracks.length){box.append(el('p',$('keep').checked?'Escuchá una canción local durante unos segundos para verla acá.':'El historial local está pausado.'));return}
 for(const t of tracks){
  const card=el('button',null,'recent-track'),art=el('img'),info=el('span')
  art.src=t.art;art.alt='';art.loading='lazy';art.decoding='async'
  info.append(el('strong',t.name),el('small',t.artist));card.append(art,info)
  card.onclick=()=>{resetPool(library,t);t===current?toggle():select(t)}
  box.append(card)
 }
}
$('recentAll').onclick=()=>{showHistory=true;paintQueue();$('deck').scrollIntoView({block:'start',behavior:'smooth'})}
function observeRecent(){
 if(!recentTracker.observe({id:current.id,position:audio.currentTime,now:performance.now(),active:!audio.paused&&!audio.seeking&&audio.readyState>=2&&!audio.ended,enabled:$('keep').checked,rate:audio.playbackRate}))return
 historyIds=rememberRecent(historyIds,current.id);save('history',historyIds);paintRecentShelf();if($('panel').open)paintAccount()
 if(showHistory)paintQueue()
}
audio.onplaying=()=>{controls();save('last',current.id);observeRecent()}
audio.addEventListener('timeupdate',observeRecent)
for(const event of ['pause','waiting','seeking','ended','emptied','error'])audio.addEventListener(event,()=>recentTracker.interrupt())
document.addEventListener('waveTrack',()=>recentTracker.select(current.id))
$('dice').onclick=()=>{
 if(!visible.length)return toast('No hay pistas en esta selección.')
 const t=shuffled(visible,current)[0]
 resetPool(visible,t);select(t);toast('Salió · '+t.name)
}
$('queueJump').onclick=()=>{
 if($('local').hidden)go('home')
 showHistory=false;paintQueue();$('deck').scrollIntoView({block:'start'})
}
function switchMode(target){
 const localPage=!$('local').hidden
 if(localPage&&!visible.length&&target!==mode)return toast('No hay pistas en esta selección.')
 generation++;showHistory=false
 if(mode===target){mode='normal';resetPool(pool,current);return}
 mode=target;seed=current
 pool=(localPage?visible:library).slice();allSongs=pool.length===library.length
 const rest=pool.filter(s=>s!==current)
 upcoming=mode==='radio'?station(rest,seed,current):shuffled(rest)
 setRepeat('off')
 paintQueue()
 if(mode==='radio'&&!load('eco',false))analyze(generation,seed,rest)
 if(audio.paused){if(pool.includes(current))start();else skip(1)}
}
$('mix').onclick=()=>switchMode('shuffle')
$('radio').onclick=()=>switchMode('radio')
let context,filters=[]
function ctx(){
 if(!context)context=new (window.AudioContext||window.webkitAudioContext)()
 return context
}
async function analyze(ticket,origin,rest){
 const before=upcoming.slice()
 try{
 const c=ctx()
 for(const t of [origin,...rest].slice(0,24)){
 if(ticket!==generation||origin!==current)return
 if(t.sound)continue
 try{
 const response=await fetch(t.src)
 if(!response.ok||Number(response.headers.get('content-length'))>16000000)continue
 const blob=await response.blob()
 if(blob.size>16000000||t.duration>420)continue
 const decoded=await c.decodeAudioData(await blob.arrayBuffer())
 t.sound=signature(decoded.getChannelData(0),decoded.sampleRate)
 }catch{}
 }
 if(ticket!==generation||current!==origin||upcoming.length!==before.length||before.some((t,i)=>t!==upcoming[i]))return
 upcoming=station(rest,origin,current);paintQueue()
 toast(origin.sound&&rest.some(t=>t.sound)?'Radio local · afinada por sonido':'Radio local · artista y duración')
 }catch{toast('Radio local · artista y duración')}
}
const profiles={Plano:[0,0,0,0,0],Graves:[5,3,0,-1,0],Voces:[-2,-1,3,3,0],Brillo:[-1,0,0,2,4]}
let eq=load('eq',profiles.Plano)
function enableSound(){
 try{
 if(!context&&eq.every(x=>!x))return
 const c=ctx()
 if(c.state==='suspended')c.resume().catch(()=>{})
 if(filters.length||!eq.some(Boolean))return
 if(location.protocol==='file:'&&!window.standalone&&!current.local)throw Error()
 const chain=[80,250,1000,4000,12000].map((hz,i)=>{
 const f=c.createBiquadFilter();f.type=i===0?'lowshelf':i===4?'highshelf':'peaking';f.frequency.value=hz;f.gain.value=eq[i];return f
 })
 const limiter=c.createDynamicsCompressor();limiter.threshold.value=-3;limiter.ratio.value=12;limiter.knee.value=1
 const source=c.createMediaElementSource(audio)
 chain.reduce((node,f)=>node.connect(f),source).connect(limiter).connect(c.destination)
 filters=chain
 }catch{$('eqNotice').textContent='Ecualizador no disponible en este navegador. Probá la versión con servidor local.'}
}
function refreshEQ(){
 $('preset').value=Object.keys(profiles).find(n=>profiles[n].every((v,i)=>v===eq[i]))||'Personalizado'
 Array.from($('bands').children).forEach((row,i)=>{
 row.children[1].value=eq[i];row.children[2].textContent=eq[i]+' dB'
 if(filters[i])filters[i].gain.setTargetAtTime(eq[i],context.currentTime,.03)
 })
}
;['80 Hz','250 Hz','1 kHz','4 kHz','12 kHz'].forEach((v,i)=>{
 const row=el('label'),slider=el('input')
 slider.type='range';slider.min=-8;slider.max=8
 row.append(el('span',v),slider,el('output'));$('bands').append(row)
 slider.oninput=()=>{eq=[...eq];eq[i]=Number(slider.value);save('eq',eq);enableSound();refreshEQ()}
})
$('preset').onchange=()=>{eq=profiles[$('preset').value]||eq;save('eq',eq);enableSound();refreshEQ()}
$('speed').value=load('speed','1')
$('speed').onchange=()=>{audio.playbackRate=Number($('speed').value);save('speed',$('speed').value)}
let until=0,clock
function cancelSleep(){
 clearInterval(clock);until=0;$('sleep').value='0';$('remaining').textContent='';$('timerBadge').hidden=true
}
function tick(){
 const seconds=Math.ceil((until-Date.now())/1000)
 if(seconds<=0){cancelSleep();audio.pause();$('frame').replaceChildren();toast('Temporizador finalizado.');return}
 $('timerBadge').hidden=false;$('timerBadge').textContent=fmt(seconds);$('remaining').textContent='Tiempo restante · '+fmt(seconds)
}
$('sleep').onchange=()=>{
 clearInterval(clock);until=0
 const minutes=$('sleep').value
 if(minutes==='0')return cancelSleep()
 if(minutes==='end'){setRepeat('off');$('timerBadge').hidden=true;$('remaining').textContent='Se detendrá al terminar esta pista.';return}
 until=Date.now()+Number(minutes)*60000;tick();clock=setInterval(tick,1000)
}
document.addEventListener('visibilitychange',()=>{if(until)tick()})
$('timerBadge').onclick=$('prefs').onclick=()=>openAccount('audio')
$('wipe').onclick=()=>{historyIds=[];recentTracker.suppress();yearTracker.clear();listenDays={};save('listenDays',{});save('history',[]);paintQueue();paintRecentShelf();if($('panel').open)paintAccount();$('wipe').textContent='Historial vacío'}
function tint(){
 const ix=$('colorize').checked?Math.max(0,covers.indexOf(current.art)):0
 document.documentElement.dataset.tone=String(ix)
}
for(const id of ['keep','colorize']){
 $(id).checked=load(id,true)
 $(id).onchange=()=>{save(id,$(id).checked);if(id==='keep'){yearTracker.finish();recentTracker.interrupt();paintRecentShelf();if($('panel').open)paintAccount()}else tint()}
}
document.querySelectorAll('[data-close]').forEach(b=>b.onclick=()=>b.closest('dialog').close())
refreshEQ()
select(current,false)

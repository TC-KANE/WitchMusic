'use strict'
// YouTube data is fetched on demand. No cookies, password or OAuth token are stored by the app.
;(()=>{
const scope='https://www.googleapis.com/auth/youtube.readonly'
const standalone=window.standalone||!['http:','https:'].includes(location.protocol)
const api='https://www.googleapis.com/youtube/v3/'
let client,token='',expires,sequence=0,more='',request,items=[],recent=[],authGeneration=0
const msg=s=>$('authMsg').textContent=s
$('clientId').value=load('youtubeClient','')
$('prefer').checked=load('preferSongs',true)
$('prefer').onchange=()=>save('preferSongs',$('prefer').checked)
$('origin').textContent=standalone?'Para conectar Google abrí la versión del ZIP con npm start. Este archivo permite abrir enlaces externos.':'Origen autorizado de JavaScript · '+location.origin
$('openConfig').onclick=()=>$('setup').showModal()
function reset(){
 identity('youtube',null)
 sequence++;authGeneration++;clearTimeout(expires);token='';client=null;items=[];more='';recent=[];request=null
 $('online').hidden=$('disconnect').hidden=$('results').hidden=true
 $('term').value='';$('resultTitle').textContent='';$('hits').replaceChildren()
 $('frame').replaceChildren();$('connect').textContent=window.Wave?'Vincular listas de Google':'Conectar YouTube';$('connect').hidden=false;$('connect').disabled=false
}
async function channel(){
 const active=token
 try{
  const r=await fetch(api+'channels?part=snippet&mine=true',{headers:{Authorization:'Bearer '+active}})
  const profile=(await r.json()).items?.[0]?.snippet
  if(active===token&&active&&profile)identity('youtube',{name:profile.title,photo:profile.thumbnails?.default?.url})
 }catch{}
}
function prepare(){
 const id=$('clientId').value.trim()
 if(standalone){$('configNote').textContent='Necesitás la versión con servidor local.';return}
 if(!/^[\w-]+\.apps\.googleusercontent\.com$/.test(id)){
 $('configNote').textContent='Revisá el ID público terminado en .apps.googleusercontent.com';return
 }
 reset()
 const generation=authGeneration
 save('youtubeClient',id);$('configNote').textContent=''
 if($('setup').open)$('setup').close()
 $('connect').disabled=true;msg('Preparando el acceso de Google…')
 function failed(){if(generation!==authGeneration)return;msg('No se pudo cargar Google. Revisá la conexión y volvé a intentar.');$('connect').disabled=false}
 function ready(){
 if(generation!==authGeneration)return
 try{
 client=google.accounts.oauth2.initTokenClient({
 client_id:id,scope,include_granted_scopes:false,
 callback:r=>{
 if(generation!==authGeneration)return
 if(!r.access_token||r.error||!google.accounts.oauth2.hasGrantedAllScopes(r,scope)){
 msg('No se concedió acceso de lectura. Podés seguir usando enlaces.');return
 }
 token=r.access_token;channel()
 expires=setTimeout(()=>{reset();msg('Sesión vencida. Volvé a conectar YouTube.')},Math.max(1,Number(r.expires_in||3600)-30)*1000)
 $('connect').hidden=true;$('disconnect').hidden=$('online').hidden=false
 msg('YouTube conectado · Solo lectura')
 $('myLists').click()
 },error_callback:()=>{if(generation===authGeneration)msg('Acceso cancelado o ventana bloqueada.')}
 })
 $('connect').disabled=false;$('connect').textContent='Iniciar sesión con Google';msg('Todo listo. Iniciá sesión para acceder a tus listas.')
 }catch{failed()}
 }
 if(window.google?.accounts?.oauth2)return ready()
 const script=el('script');script.src='https://accounts.google.com/gsi/client';script.onload=ready;script.onerror=failed;document.head.append(script)
}
$('configure').onclick=prepare
if(window.Wave){
 $('openConfig').hidden=true
 $('systemLogin').hidden=false
 $('useExternal').checked=load('systemMusic',false)
 $('useExternal').onchange=()=>save('systemMusic',$('useExternal').checked)
 $('useMusic').onclick=()=>{
  $('useExternal').checked=true;save('systemMusic',true)
  visit('https://music.youtube.com/library')
 }
 window.googleReady=value=>{
  $('connect').disabled=false
  if(!value){
   msg('No se autorizó el acceso a las listas dentro de WitchWave. Usá Entrar a YouTube Music para escuchar con tu cuenta.')
   $('useMusic').focus();return
  }
  reset();token=value;channel()
  $('useExternal').checked=false;save('systemMusic',false)
  expires=setTimeout(reset,3300000)
  $('connect').hidden=true;$('disconnect').hidden=$('online').hidden=false
  msg('Google · Solo lectura');$('myLists').click()
 }
}
$('connect').onclick=()=>{
 if(window.Wave){$('connect').disabled=true;msg('Elegí una cuenta de Google…');Wave.google();return}
 if(standalone||!$('clientId').value)return $('openConfig').click()
 if(!client)return prepare()
 client.requestAccessToken({prompt:'select_account'})
}
$('disconnect').onclick=()=>{reset();msg('Sesión cerrada en Witchwave. Para revocar el permiso visitá tu cuenta de Google.')}
if(standalone)msg('El acceso con Google está en la versión completa del ZIP.')
else msg(window.Wave?'La vinculación de listas está en pruebas y requiere autorización de Google.':'Podés usar enlaces sin conectar Google.')
function search(q,radio=false){
 try{
 const args=searchArgs(q,$('prefer').checked)
 browse('search',args,radio?'Radio por artista · '+q:'Resultados de YouTube')
 }catch(e){msg(e.message)}
}
$('searchYT').onsubmit=e=>{e.preventDefault();search($('term').value)}
$('myLists').onclick=()=>browse('playlists',{mine:'true'},'Mis playlists de YouTube')
$('likedYT').onclick=()=>browse('videos',{myRating:'like'},'Me gusta de YouTube')
$('moreYT').onclick=()=>{if(request&&more)browse(...request,more)}
function sequencePlayer(mix){
 const item=ytSequence(items,mix,$('prefer').checked)
 if(!item)return msg('No hay canciones disponibles en esta selección.')
 openItem(item)
}
$('ytPlay').onclick=()=>sequencePlayer(false)
$('ytShuffle').onclick=()=>sequencePlayer(true)
function playHit(t){
 openItem(parseLink('https://www.youtube.com/watch?v='+t.id,'youtube'))
 recent.push(t.id)
}
$('ytDice').onclick=()=>{
 let options=items.filter(t=>!recent.includes(t.id))
 if(!options.length){options=items.filter(t=>t.id!==recent[recent.length-1]);recent=[]}
 if(!options.length)options=items
 if(!options.length)return
 const songs=options.filter(t=>isSong(t.snippet))
 const source=$('prefer').checked&&songs.length?songs:options
 playHit(source[Math.floor(Math.random()*source.length)])
}
function drawHit(t,isList){
 const s=t.snippet,row=el('div',null,'entry')
 const pick=el('button',null,'pick'),label=el('span')
 const thumb=s.thumbnails?.default?.url
 if(thumb&&/^https:\/\/(?:i\d*\.ytimg\.com|yt3\.ggpht\.com)\//.test(thumb)){
 const img=el('img');img.src=thumb;img.alt='';img.loading='lazy';pick.append(img)
 }
 label.append(el('strong',s.title),el('small',s.channelTitle));pick.append(label)
 if(isList){
 pick.onclick=()=>browse('playlistItems',{playlistId:t.id},s.title)
 row.append(pick,btn('Reproducir lista',()=>openItem(parseLink('https://www.youtube.com/playlist?list='+t.id,'youtube'))))
 }else{
 pick.onclick=()=>playHit(t)
 row.append(pick)
 if(isSong(s))row.append(el('small','Audio','audioLabel'))
 const artist=(s.videoOwnerChannelTitle||s.channelTitle||'').replace(/ - (Topic|Tema)$/i,'').replace(/VEVO$/i,'').trim()
 if(artist)row.append(btn('Radio por artista',()=>{ $('term').value=artist;search(artist,true) },'radio'))
 }
 $('hits').append(row)
}
async function browse(resource,args,title,cursor=''){
 if(!token)return
 const seq=++sequence,isList=resource==='playlists'
 if(!cursor){items=[];recent=[];$('hits').replaceChildren()}
 $('results').hidden=false;$('resultTitle').textContent=title
 $('ytNote').textContent='Consultando YouTube…';$('moreYT').hidden=$('listActions').hidden=true
 const params=new URLSearchParams({part:'snippet',maxResults:'50',...args})
 if(cursor)params.set('pageToken',cursor)
 try{
 const res=await fetch(api+resource+'?'+params,{headers:{Authorization:'Bearer '+token}})
 const data=await res.json()
 if(seq!==sequence)return
 if(res.status===401){reset();msg('La sesión venció. Volvé a conectar Google.');return}
 if(!res.ok)throw Error(res.status===403?'Revisá los permisos, la activación de la API y la cuota de Google.':'No se pudo obtener esta selección de YouTube.')
 for(const entry of data.items||[]){
 const s=entry.snippet
 const id=resource==='playlistItems'?s?.resourceId?.videoId:resource==='search'?entry.id?.videoId:entry.id
 if(!s||!id||!(/^[\w-]+$/).test(id)||items.some(t=>t.id===id))continue
 const t={id,snippet:s}
 items.push(t);drawHit(t,isList)
 }
 request=[resource,args,title];more=data.nextPageToken||''
 $('moreYT').hidden=!more;$('listActions').hidden=isList||!items.length
 $('ytNote').textContent=!items.length?'No se encontraron resultados.':isList?'Elegí una lista para ver su contenido.':title.startsWith('Radio por artista')?'Radio por canal o artista. Pulsá Escuchar selección para cargar hasta 50 temas en YouTube.':'Elegí una pista o cargá hasta 50 temas. Con la prioridad activa se adelantan las versiones de audio detectadas.'
 }catch(e){
 if(seq!==sequence)return
 $('ytNote').textContent=e.message||'Revisá tu conexión.'
 if(cursor)$('moreYT').hidden=false
 }
}
})()

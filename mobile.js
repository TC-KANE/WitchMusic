'use strict'
const accounts={}
function identity(service,user){
 if(user)accounts[service]=user
 else delete accounts[service]
 const a=accounts.youtube||accounts.spotify
 $('display').textContent=a?.name||'Perfil local'
 $('photo').src=a?.photo?.startsWith('https://')?a.photo:covers[0]
 $('account').textContent=accounts.youtube?'YouTube':accounts.spotify?'Spotify':'Tu música en este dispositivo'
}
$('photo').onerror=()=>{$('photo').src=covers[0]}
window.waveError=toast
function visit(url){
 audio.pause()
 if(window.Wave)Wave.visit(url)
 else window.open(url,'_blank','noopener,noreferrer')
}
document.addEventListener('click',e=>{
 const a=e.target.closest('a')
 if(window.Wave&&a){e.preventDefault();visit(a.href)}
})
$('menu').onclick=()=>$('panel').showModal()
function sheet(title,...parts){
 $('panel').close();$('sheetTitle').textContent=title
 $('sheetContent').replaceChildren(...parts);$('sheet').showModal()
}
for(const [id,p] of Object.entries({toYT:'youtube',toSP:'spotify',accountLogin:'youtube',spLogin:'spotify'})){
 $(id).onclick=()=>{$('panel').close();go(p)}
}
$('prefs').onclick=()=>{$('panel').close();$('options').showModal()}
$('likes').onclick=()=>go(page==='likes'?'library':'likes')
$('source').value=load('source','youtube')
$('source').onchange=()=>{
 save('source',$('source').value)
 $('musicBar').hidden=page!=='home'||$('source').value!=='youtube'
 if(page==='explore')genres()
 $('destination').textContent='Fuente preferida · '+$('source').selectedOptions[0].textContent
}
$('source').onchange()
function searchMusic(service,q){
 if(!q.trim())return toast('Escribí el nombre de una canción o artista.')
 if(service==='youtube'&&/^https:\/\//i.test(q.trim()))return receiveMusic(q)
 if(service==='local'){go('search');$('query').value=q;render();return}
 if(service==='youtube'&&!$('online').hidden){go(service);$('term').value=q;$('searchYT').requestSubmit();return}
 if(service==='spotify'&&spToken){go(service);spotifyResults(q);return}
 if(service==='youtube'&&window.Wave?.music){
  const url='https://music.youtube.com/search?q='+encodeURIComponent(q.trim().slice(0,300))
  audio.pause();Wave.music(url,url);return
 }
 visit((service==='youtube'?'https://music.youtube.com/search?q=':'https://open.spotify.com/search/')+encodeURIComponent(q))
}
$('ytSearch').onclick=()=>searchMusic('youtube',$('query').value)
$('spSearch').onclick=()=>searchMusic('spotify',$('query').value)
$('query').onkeydown=e=>{if(e.key==='Enter')searchMusic($('source').value,e.target.value)}
function genres(){
 $('genres').replaceChildren()
 const local=$('source').value==='local'
 const names=local?[...new Set(library.map(t=>t.artist))]:['Indie','Lo-fi','Rock','Electrónica','Jazz','Clásica','Pop','Metal']
 for(const name of names)$('genres').append(btn(name,()=>searchMusic($('source').value,name)))
 $('browse').querySelector('h3').textContent=local?'Tus artistas':'Elegí un ambiente'
}
function buildRadio(){
 $('seeds').replaceChildren()
 for(const t of library){
  const item=btn(t.name,()=>{
   go('home');resetPool(library,t);select(t,false);switchMode('radio')
  })
  const img=el('img');img.src=t.art;img.alt='';item.prepend(img)
  item.append(el('small',t.artist));$('seeds').append(item)
 }
}
$('downloads').onclick=()=>{
 const local=library.filter(t=>t.local)
 sheet('Descargas',el('p',local.length+' archivos importados · '+(local.reduce((n,t)=>n+t.bytes,0)/1048576).toFixed(1)+' MB'),
 btn('Agregar archivos',()=>{$('sheet').close();$('add').click()}),
 el('p','Los archivos que agregás se copian a este dispositivo. Las descargas de suscripción se administran en cada app.'),
 btn('YouTube Music ↗',()=>visit('https://music.youtube.com/library')),
 btn('Spotify ↗',()=>visit('https://open.spotify.com/collection/playlists')))
 for(const t of local){
  const b=btn('Quitar copia · '+t.name,async()=>{await remove(t);$('sheet').close();$('downloads').click()})
  $('sheetContent').append(b)
 }
}
$('perf').onclick=()=>{
 const check=el('input');check.type='checkbox';check.checked=load('eco',false)
 check.onchange=()=>{save('eco',check.checked);audio.preload=check.checked?'none':'metadata';generation++}
 const label=el('label','Ahorro de recursos');label.append(check)
 sheet('Rendimiento',label,el('p','Reduce la precarga y evita analizar el audio para la radio. Usa artista y duración.'),
 btn('Ver historial',()=>{$('sheet').close();go('home');$('historyTab').click();$('deck').scrollIntoView()}))
}
if(load('eco',false))audio.preload='none'
let scheduled
function plan(t,when){
 clearTimeout(scheduled);audio.pause();audio.loop=false;$('loop').classList.remove('on')
 go('home');resetPool(library,t);select(t,false)
 $('speed').value='1';audio.playbackRate=1
 const delay=when-Date.now()
 const notice=$('invitation');notice.hidden=false
 $('schedule').textContent='Inicio · '+new Date(when).toLocaleTimeString('es-AR')
 const begin=()=>{
  scheduled=null;notice.hidden=true
  if(current!==t)return
  const at=Math.max(0,(Date.now()-when)/1000)
  if(Number.isFinite(audio.duration)&&at>=audio.duration)return toast('La pista ya terminó.')
  audio.currentTime=at;start()
 }
 scheduled=setTimeout(begin,Math.max(0,delay))
}
function cancelPlan(){clearTimeout(scheduled);scheduled=null;$('invitation').hidden=true}
$('cancelPlan').onclick=cancelPlan
audio.addEventListener('play',cancelPlan)
$('join').onclick=()=>{
 const field=el('textarea');field.placeholder='Pegá la invitación';field.rows=3
 const create=btn('Compartir inicio en 1 minuto',async()=>{
  const when=Date.now()+60000
  const data='WW1.'+when+'.'+encodeURIComponent(current.name)
  const text='WitchWave · '+current.name+'\n'+data
  $('sheet').close();plan(current,when)
  if(window.Wave)Wave.invite(text)
  else try{await navigator.clipboard.writeText(text);toast('Invitación copiada.')}catch{sheet('Copiá la invitación',el('p',text))}
 })
 const status=el('p')
 const join=btn('Unirme',()=>{
  try{
   const [,stamp,song]=field.value.match(/WW1\.(\d{13})\.(\S+)/)
   const t=library.find(t=>t.name===decodeURIComponent(song))
   if(!t){status.textContent='Necesitás la misma canción en tu biblioteca.';return}
   if(Math.abs(Number(stamp)-Date.now())>90000)throw Error()
   $('sheet').close();plan(t,Number(stamp))
  }catch{status.textContent='La invitación es inválida o venció.'}
 })
 sheet('Escuchar juntos',el('p','Los dos necesitan la misma pista local y el reloj en hora. Mantené la app abierta. Se sincroniza el inicio y luego cada uno controla su reproducción.'),create,field,join,status)
}
function expand(){
 if(page!=='home')go('home')
 document.body.classList.toggle('expanded');window.scrollTo(0,0)
}
$('thumb').onclick=$('now').onclick=expand
$('thumb').tabIndex=0;$('thumb').setAttribute('role','button');$('thumb').alt='Ampliar reproductor'
$('thumb').onkeydown=e=>{if(e.key==='Enter')expand()}
window.waveBack=()=>{
 const dialog=document.querySelector('dialog[open]')
 if(dialog)dialog.close()
 else if(document.body.classList.contains('expanded'))expand()
 else if(page!=='home')go('home')
 else return false
 return true
}
const spRedirect=window.Wave?'com.covenantdevs.witchwave.login://callback':location.origin+location.pathname
$('returnURI').textContent='Retorno · '+spRedirect
$('spID').value=load('spID','')
const base64url=b=>btoa(String.fromCharCode(...new Uint8Array(b))).replaceAll('+','-').replaceAll('/','_').replaceAll('=','')
const randomString=()=>base64url(crypto.getRandomValues(new Uint8Array(48)))
let spToken='',spTimer,spOffset=0,spTerm='',spRequest=0
$('authorize').onclick=async()=>{
 const id=$('spID').value.trim()
 if(!/^[a-z0-9]{32}$/i.test(id)){$('spConfig').open=true;$('spState').textContent='Registrá el ID público de Spotify para conectar tu cuenta.';return}
 save('spID',id)
 const verifier=randomString(),state=randomString()
 sessionStorage.setItem('pkce',JSON.stringify({id,verifier,state}))
 const challenge=base64url(await crypto.subtle.digest('SHA-256',new TextEncoder().encode(verifier)))
 const target='https://accounts.spotify.com/authorize?'+new URLSearchParams({client_id:id,response_type:'code',scope:'playlist-read-private playlist-read-collaborative',redirect_uri:spRedirect,state,code_challenge_method:'S256',code_challenge:challenge})
 if(window.Wave)visit(target);else location.assign(target)
}
function logout(){
 clearTimeout(spTimer);spToken='';spRequest++;sessionStorage.removeItem('pkce');identity('spotify',null)
 $('spExit').hidden=$('spMore').hidden=true;$('authorize').hidden=false;$('spHits').replaceChildren();$('spState').textContent='Sesión cerrada.'
}
$('spExit').onclick=logout
async function spotify(path){
 const r=await fetch('https://api.spotify.com/v1/'+path,{headers:{Authorization:'Bearer '+spToken}})
 if(!r.ok)throw Error('Spotify no respondió. Revisá los permisos y la cuenta asociada.')
 return r.json()
}
async function spotifyResults(q='',offset=0){
 const req=++spRequest;spTerm=q;spOffset=offset
 if(!offset)$('spHits').replaceChildren()
 $('spMore').hidden=true
 $('spState').textContent='Consultando Spotify…'
 try{
  const body=await spotify((q?'search?type=track&q='+encodeURIComponent(q)+'&':'me/playlists?')+'limit=10&offset='+offset)
  if(req!==spRequest)return
  const data=q?body.tracks:body
  $('spState').textContent=q?'Resultados de Spotify':'Mis playlists'
  if(q&&!offset)$('spHits').append(btn('Mis playlists',()=>spotifyResults()))
  for(const t of data.items||[]){
   if(!t||!/^\w{22}$/.test(t.id))continue
   const url='https://open.spotify.com/'+(q?'track/':'playlist/')+t.id
   $('spHits').append(btn(t.name+(q?' · '+t.artists.map(a=>a.name).join(', '):'')+' ↗',()=>visit(url)))
  }
  $('spMore').hidden=!data.next
 }catch(e){if(req===spRequest)$('spState').textContent=e.message}
}
$('spMore').onclick=()=>spotifyResults(spTerm,spOffset+10)
window.spotifyReady=async url=>{
 try{
  const q=new URL(url).searchParams,conf=JSON.parse(sessionStorage.getItem('pkce'))
  if(!conf||q.get('state')!==conf.state)return
  sessionStorage.removeItem('pkce')
  if(!q.get('code'))throw Error()
  const body=new URLSearchParams({grant_type:'authorization_code',client_id:conf.id,code:q.get('code'),redirect_uri:spRedirect,code_verifier:conf.verifier})
  const r=await fetch('https://accounts.spotify.com/api/token',{method:'POST',body})
  const token=await r.json()
  if(!r.ok||!token.access_token)throw Error()
  spToken=token.access_token;spTimer=setTimeout(logout,(token.expires_in-30)*1000)
  const profile=await spotify('me')
  if(!spToken)return
  identity('spotify',{name:profile.display_name||'Spotify',photo:profile.images?.[0]?.url})
  $('authorize').hidden=true;$('spConfig').open=false;$('spExit').hidden=false
  spotifyResults()
 }catch{logout();$('spState').textContent='No se pudo conectar Spotify. Verificá el ID, el retorno y la cuenta.'}
}
window.receiveMusic=raw=>{
 try{
  const url=raw.match(/https:\/\/[^\s]+/i)?.[0]
  const item=parseLink(url,'youtube')
  for(const d of document.querySelectorAll('dialog[open]'))d.close()
  go('youtube');$('link').value=item.url
  $('linkForm').requestSubmit()
 }catch{toast('Compartí una canción o una playlist de YouTube Music.')}
}
$('musicBar').onsubmit=e=>{e.preventDefault();searchMusic('youtube',$('primarySearch').value)}
$('charts').onclick=()=>{
 const url='https://music.youtube.com/explore'
 if(window.Wave?.music){audio.pause();Wave.music(url,url)}else visit(url)
}
$('onlineRadio').onclick=()=>searchMusic('youtube',(current.local?current.name+' '+current.artist:'Instrumental')+' mix')
go('home')
if(!window.Wave&&location.search.includes('state=')){
 const url=location.href;history.replaceState({},'',location.pathname);go('spotify');window.spotifyReady(url)
}
storage.then(()=>{const t=library.find(t=>t.id===load('last',''));if(t&&audio.paused&&!played)select(t,false)})
function drawProgress(){$('seek').style.setProperty('--pct',Number($('seek').value)/10+'%')}
audio.addEventListener('timeupdate',drawProgress)
$('seek').addEventListener('input',drawProgress)

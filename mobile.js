'use strict'
const accounts={}
function identity(service,user){
 if(user)accounts[service]=user
 else delete accounts[service]
 const a=accounts.youtube||accounts.spotify
 $('display').textContent=a?.name||'Perfil local'
 $('photo').src=a?.photo?.startsWith('https://')?a.photo:covers[0]
 $('account').textContent=[accounts.youtube?'YouTube Music':null,accounts.spotify?'Spotify':null].filter(Boolean).join(' · ')||'Tu música en este dispositivo'
 $('settingsIdentity').textContent=a?.name||'Perfil local'
 if($('panel').open)paintAccount()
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
// Independent account views, preserving the previous app page and playback.
const accountTitles={profile:'Mi perfil',settings:'Configuración',privacy:'Cuenta y privacidad',sources:'Fuentes',audio:'Audio y reproducción',appearance:'Apariencia',activity:'Tu actividad',year:'Mi año',downloads:'Descargas y archivos'}
let accountTrail=[]
function paintAccount(){
 const tracks=historyIds.map(id=>library.find(t=>t.id===id)).filter(Boolean)
 $('profileFiles').textContent=library.filter(t=>t.local).length
 $('profileLikes').textContent=library.filter(t=>likes.has(t.id)).length
 $('profileRecent').textContent=tracks.length
 $('profilePrivacy').textContent=$('keep').checked?'Actividad privada · Solo en este dispositivo':'Historial pausado · Solo en este dispositivo'
 function fill(id,list){
  const box=$(id);box.replaceChildren()
  if(!list.length){box.append(el('p','Todavía no hay escuchas guardadas.'));return}
  for(const t of list){
   const b=el('button',null,'account-track'),img=el('img'),info=el('span')
   img.src=t.art;img.alt='';info.append(el('strong',t.name),el('small',t.artist));b.append(img,info)
   const play=el('i');play.innerHTML=icon('play');b.append(play)
   b.onclick=()=>{$('panel').close();resetPool(list,t);select(t,true)}
   box.append(b)
  }
 }
 fill('profileTracks',tracks.slice(0,5));fill('profileHistory',tracks)
 if(!$('yearPage').hidden)paintYear()
 if(!$('downloadsPage').hidden)paintDownloads()
}
function showAccountPage(route){
 if(!accountTitles[route])return
 $('accountTitle').textContent=accountTitles[route]
 document.querySelectorAll('[data-account-page]').forEach(section=>{
  section.hidden=section.dataset.accountPage!==route
  if(!section.hidden){section.classList.remove('account-enter');void section.offsetWidth;section.classList.add('account-enter')}
 })
 document.querySelectorAll('.account-nav [data-account-route]').forEach(button=>{
  if(button.dataset.accountRoute===route)button.setAttribute('aria-current','page');else button.removeAttribute('aria-current')
 })
 $('accountBack').hidden=accountTrail.length<2
 $('accountPages').scrollTop=0
 paintAccount()
}
function openAccount(route,root=false){
 if(!accountTitles[route])return
 const panel=$('panel')
 if(root||!panel.open)accountTrail=[route]
 else if(accountTrail.at(-1)!==route){
  const i=accountTrail.indexOf(route)
  accountTrail=i>=0?accountTrail.slice(0,i+1):[...accountTrail.slice(-11),route]
 }
 showAccountPage(route)
 if(!panel.open)panel.showModal()
}
$('menu').onclick=()=>openAccount('settings',true)
$('profileOpen').onclick=()=>openAccount('profile',true)
$('accountBack').onclick=()=>{if(accountTrail.length>1){accountTrail.pop();showAccountPage(accountTrail.at(-1))}}
$('panel').addEventListener('cancel',event=>{if(accountTrail.length>1){event.preventDefault();$('accountBack').click()}})
document.querySelectorAll('[data-account-route]').forEach(b=>b.onclick=()=>openAccount(b.dataset.accountRoute))
document.querySelectorAll('[data-profile-action]').forEach(b=>b.onclick=()=>{$('panel').close();go(b.dataset.profileAction)})

function sheet(title,...parts){
 $('sheetTitle').textContent=title
 $('sheetContent').replaceChildren(...parts);$('sheet').showModal()
}
for(const [id,p] of Object.entries({toYT:'youtube',toSP:'spotify',accountLogin:'youtube',spLogin:'spotify'})){
 $(id).onclick=()=>{$('panel').close();go(p)}
}
$('prefs').onclick=()=>openAccount('audio')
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
 if(service==='youtube'&&window.Wave&&load('systemMusic',false))return visit('https://music.youtube.com/search?q='+encodeURIComponent(q.trim()))
 if(service==='youtube'&&window.witchDesktopSearch)return window.witchDesktopSearch(q)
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
function paintYear(){
 const now=new Date().getFullYear(),years=[...new Set([now,...Object.keys(listenDays).map(k=>Number(k.slice(0,4))).filter(y=>Number.isInteger(y)&&y>=2000&&y<=now)])].sort((a,b)=>b-a)
 const selectYear=$('yearSelect'),year=years.includes(Number(selectYear.value))?Number(selectYear.value):now
 selectYear.replaceChildren(...years.map(y=>{const o=el('option',String(y));o.value=String(y);return o}));selectYear.value=String(year)
 const stats=yearTotals(listenDays,year),box=$('yearSummary'),rank=$('yearRank')
 box.replaceChildren();rank.replaceChildren()
 if(!stats.ms){box.append(el('p',$('keep').checked?'Escuchá una canción durante unos segundos para empezar tu resumen.':'El historial está pausado.'));return}
 const card=el('div',null,'year-card')
 card.append(el('small',year+' / RESUMEN'),el('strong',(stats.ms/60000).toLocaleString('es-AR',{maximumFractionDigits:2})),el('p','minutos de música'))
 const metrics=el('div',null,'year-metrics')
 for(const [n,label] of [[stats.plays,'Escuchas'],[stats.songs,'Canciones'],[stats.days,'Días activos']]){const metric=el('div');metric.append(el('strong',String(n)),el('small',label));metrics.append(metric)}
 box.append(card,metrics,el('h3','Tu ritmo del año','recap-heading'))
 const bars=el('div',null,'year-bars'),max=Math.max(1,...stats.months)
 for(let i=0;i<12;i++){const bar=el('div'),fill=el('span');fill.style.height=Math.max(2,stats.months[i]/max*72)+'px';fill.title=(stats.months[i]/60000).toFixed(1)+' min';fill.className=stats.months[i]?'active-month':'';bar.append(fill,el('small','EFMAMJJASOND'[i]));bars.append(bar)}
 box.append(bars)
 for(const [name,rows] of [['Artistas y bandas',stats.artists],['Canciones',stats.top.map(t=>[t.title,t.ms])]]){
  rank.append(el('h3',name,'recap-heading'))
  const group=el('div',null,'rank-group'),peak=Math.max(1,...rows.map(row=>row[1]))
  rows.forEach(([title,ms],i)=>{const row=el('div',null,'year-rank'),number=el('b',String(i+1).padStart(2,'0'),'rank-number'),info=el('div'),progress=el('div',null,'rank-progress'),fill=el('span');fill.style.width=(ms/peak*100)+'%';progress.append(fill);info.append(el('strong',title),progress);row.append(number,info,el('small',(ms/60000).toLocaleString('es-AR',{maximumFractionDigits:1})+' min'));group.append(row)})
  rank.append(group)
 }
}
$('yearSelect').onchange=paintYear
function paintDownloads(){
 const local=library.filter(t=>t.local),saved=local.filter(t=>t.persisted!==false),queue=$('importQueue'),list=$('savedFiles')
 $('downloadSummary').textContent=saved.length+' archivos guardados'
 $('downloadStatus').textContent=(saved.reduce((n,t)=>n+(t.bytes||0),0)/1048576).toFixed(1)+' MB · '+importState.filter(t=>t.state==='En espera'||t.state==='Importando').length+' pendientes'
 queue.replaceChildren();list.replaceChildren()
 for(const task of importState){const row=el('div',null,'download-row');row.append(el('strong',task.file.name),el('small',task.state));queue.append(row)}
 if(!importState.length)queue.append(el('p','No hay importaciones en curso.'))
 if(!local.length)list.append(el('p','Todavía no hay archivos locales guardados.'))
 for(const t of local){const row=el('div',null,'download-row'),info=el('span'),art=el('img');art.src=t.art;art.alt='';info.append(el('strong',t.name),el('small',t.artist+' · '+(t.persisted===false?'Solo esta sesión':(t.bytes/1048576).toFixed(1)+' MB')));row.append(art,info,btn('Quitar copia',async()=>{await remove(t);paintDownloads()},'remove'));list.append(row)}
}
$('downloads').onclick=()=>openAccount('downloads')
$('downloadOpen').onclick=()=>openAccount('downloads',true)
$('importMore').onclick=()=>$('add').click()
$('perf').onclick=()=>{
 const check=el('input');check.type='checkbox';check.checked=load('eco',false)
 check.onchange=()=>{save('eco',check.checked);audio.preload=check.checked?'none':'metadata';generation++}
 const label=el('label','Ahorro de recursos');label.append(check)
 sheet('Rendimiento',label,el('p','Reduce la precarga y evita analizar el audio para la radio. Usa artista y duración.'),
 btn('Ver historial',()=>{$('sheet').close();$('panel').close();go('home');$('historyTab').click();$('deck').scrollIntoView()}))
}
if(load('eco',false))audio.preload='none'
let scheduled
function plan(t,when){
 clearTimeout(scheduled);audio.pause();setRepeat('off')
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
window.waveBack=()=>{
 const dialog=$('words').open?$('words'):$('player').open?$('player'):document.querySelector('dialog[open]')
 if(dialog)dialog.close()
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
 if(window.Wave?.music&&!load('systemMusic',false)){audio.pause();Wave.music(url,url)}else visit(url)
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


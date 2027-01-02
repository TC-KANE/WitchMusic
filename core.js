if(typeof Element!=="undefined"&&!Element.prototype.replaceChildren)Element.prototype.replaceChildren=function(...nodes){this.textContent="";this.append(...nodes)}
function parseLink(raw,kind){
  const u=new URL(raw.trim())
  if(u.protocol!=='https:'||u.username||u.password||u.port)throw Error()
  const host=u.hostname, parts=u.pathname.split('/').filter(Boolean)
  if(kind==='spotify'){
    const m=u.pathname.match(/^\/(?:intl-[\w-]+\/)?(?:embed\/)?playlist\/([A-Za-z0-9]{22})\/?$/)
    if(host!=='open.spotify.com'||!m)throw Error()
    return {id:m[1],url:'https://open.spotify.com/playlist/'+m[1]}
  }
  if(!['youtube.com','www.youtube.com','music.youtube.com','m.youtube.com','youtu.be'].includes(host))throw Error()
  const id=host==='youtu.be'?parts[0]:['shorts','embed'].includes(parts[0])?parts[1]:u.searchParams.get('v')
  const list=u.searchParams.get('list')
  if(id&&/^[\w-]{11}$/.test(id))return {id,url:'https://www.youtube.com/watch?v='+id,embed:'https://www.youtube.com/embed/'+id}
  if(list&&/^[\w-]{10,100}$/.test(list))return {id:list,url:'https://www.youtube.com/playlist?list='+list,embed:'https://www.youtube.com/embed/videoseries?list='+list}
  throw Error()
}
function lrc(s){
  return s.split(/\r?\n/).flatMap(line=>{
    const ts=[...line.matchAll(/\[(\d+):(\d{2}(?:\.\d+)?)\]/g)]
    return ts.length?ts.map(m=>({time:Number(m[1])*60+Number(m[2]),text:line.slice(ts[ts.length-1].index+ts[ts.length-1][0].length)})):[{time:-1,text:line}]
  }).sort((a,b)=>a.time-b.time)
}
function fmt(n){return Number.isFinite(n)?Math.floor(n/60)+':'+String(Math.floor(n%60)).padStart(2,'0'):'–:––'}
function step(items,id,delta,shuffle){
  if(!items.length)return
  const index=items.findIndex(s=>s.id===id),n=items.length
  if(index<0)return items[0]
  const offset=shuffle&&n>1?1+Math.floor(Math.random()*(n-1)):delta
  return items[(index+offset+n)%n]
}
// Recents count actual advancing playback, not selection or seeking.
// Reset the continuous observation window on pause, waiting, or a track change.
function rememberRecent(ids,id,limit=50){
 return [id,...(Array.isArray(ids)?ids:[])].filter((v,i,a)=>typeof v==='string'&&!!v&&a.indexOf(v)===i).slice(0,limit)
}
function createRecentTracker(minimumMs=3000){
 let selected=null,recorded=false,previous=null,elapsed=0
 function interrupt(){previous=null;elapsed=0}
 function select(id){selected=id;recorded=false;interrupt()}
 function observe({id,position,now,active,enabled,rate=1}){
  if(id!==selected)select(id)
  if(!enabled||!active||!Number.isFinite(position)||!Number.isFinite(now)){interrupt();return false}
  if(recorded)return false
  if(previous){
   const dt=now-previous.now,advanced=position-previous.position
   if(dt>0&&dt<=2500&&advanced>0&&advanced<=dt/1000*Math.max(1,rate)+0.75)elapsed+=dt
   else if(advanced!==0||dt>2500)elapsed=0
  }
  previous={position,now}
  if(elapsed<minimumMs)return false
  recorded=true;return true
 }
 function suppress(){recorded=true;interrupt()}
 return {observe,select,interrupt,suppress}
}
if(typeof module!=='undefined')module.exports={parseLink,lrc,fmt,step,rememberRecent,createRecentTracker}
// Match local catalog routes only to actual metadata, never to a guessed release.
const catalogText=v=>String(v||'').trim().normalize('NFKC').toLocaleLowerCase()
function catalogRouteFor(t,kind){
 if(!t)return null
 if(kind==='album'){
  const name=String(t.album||'').trim(),artist=String(t.albumArtist||t.artist||'').trim()
  return name?{kind,name,artist,art:t.art,key:'album:'+JSON.stringify([catalogText(name),catalogText(artist)])}:null
 }
 const name=String(t.artist||'').trim()
 return name&&catalogText(name)!=='archivo local'?{kind:'artist',name,art:t.art,key:'artist:'+catalogText(name)}:null
}
function catalogTracks(tracks,route){
 if(!route)return []
 return tracks.filter(t=>catalogRouteFor(t,route.kind)?.key===route.key)
}
function catalogAlbums(tracks){
 const unique=new Map()
 for(const t of tracks){const route=catalogRouteFor(t,'album');if(route&&!unique.has(route.key))unique.set(route.key,route)}
 return [...unique.values()]
}
function catalogSectionRoute(parent,section){
 if(parent?.kind!=='artist'||!['albums','songs'].includes(section))return null
 const name=section==='albums'?'Álbumes de tu biblioteca':'Canciones de tu biblioteca'
 return {kind:'section',name,art:parent.art,parent,section,key:parent.key+':section:'+section}
}
if(typeof module!=='undefined')Object.assign(module.exports,{catalogRouteFor,catalogTracks,catalogAlbums,catalogSectionRoute})

// Annual totals from measured local playback. Old recents contain no duration
// or dates, so they are deliberately not imported as fabricated listens.
function createYearTracker(commit){
 let session=null,prev=null
 function flush(force=false){
  if(!session||session.total<3000)return
  const delta=Math.floor(session.total-session.sent)
  if(delta>0&&(force||session.sent===0||delta>=5000)){
   commit({day:session.day,track:session.track,ms:delta,plays:session.sent===0?1:0})
   session.sent+=delta
  }
 }
 function finish(){flush(true);session=prev=null}
 function interrupt(){flush(true);prev=null}
 function observe({track,day,position,now,active,enabled,rate=1}){
  if(!enabled||!track||!day){finish();return}
  if(session&&(session.track.id!==track.id||session.day!==day))finish()
  if(!session&&active)session={track:{id:track.id,title:track.name,artist:track.artist},day,total:0,sent:0}
  if(session&&prev?.active){
   const dt=now-prev.now,advance=(position-prev.position)*1000,speed=Math.max(.1,Math.min(5,prev.rate))
   if(dt>0&&dt<=2500&&advance>0&&advance<=dt*speed+250)session.total+=Math.min(dt,advance/speed)
  }
  flush(!active)
  prev={now,position,rate,active}
 }
 function clear(){session=prev=null}
 return {observe,finish,interrupt,clear}
}
function yearTotals(records,year){
 const months=Array(12).fill(0),songs=new Map(),artists=new Map();let ms=0,plays=0,days=0
 for(const [date,rows] of Object.entries(records||{})){
  if(!date.startsWith(year+'-')||!Array.isArray(rows))continue
  const month=Number(date.slice(5,7))-1;if(month<0||month>11||!Number.isInteger(month))continue
  let dayTotal=0
  for(const t of rows){
   if(!Number.isFinite(t?.ms)||t.ms<=0||typeof t.id!=='string')continue
   ms+=t.ms;dayTotal+=t.ms;months[month]+=t.ms;plays+=Math.max(0,Number(t.plays)||0)
   const old=songs.get(t.id)||{title:t.title,artist:t.artist,ms:0};old.ms+=t.ms;songs.set(t.id,old)
   if(t.artist)artists.set(t.artist,(artists.get(t.artist)||0)+t.ms)
  }
  if(dayTotal>0)days++
 }
 return {ms,plays,days,months,songs:songs.size,top:[...songs.values()].sort((a,b)=>b.ms-a.ms).slice(0,5),artists:[...artists].sort((a,b)=>b[1]-a[1]).slice(0,5)}
}
if(typeof module!=='undefined')Object.assign(module.exports,{createYearTracker,yearTotals})

// Reordering works on entry positions, never on titles or guessed metadata.
function moveQueueEntry(list,from,to){
 if(!Number.isInteger(from)||!Number.isInteger(to)||from<0||to<0||from>=list.length||to>=list.length||from===to)return list
 const copy=list.slice();copy.splice(to,0,copy.splice(from,1)[0]);return copy
}
if(typeof module!=='undefined')Object.assign(module.exports,{moveQueueEntry})


// Keep Google errors actionable without displaying raw server response details.
function youtubeApiError(status,body={}){
 const error=body?.error
 const reasons=new Set([error?.status,...(Array.isArray(error?.errors)?error.errors.map(x=>x?.reason):[]),...(Array.isArray(error?.details)?error.details.map(x=>x?.reason):[])].filter(Boolean))
 const any=(...codes)=>codes.some(code=>reasons.has(code))
 if(status===401)return 'La sesión de Google venció. Volvé a iniciar sesión.'
 if(any('SERVICE_DISABLED','accessNotConfigured','apiNotActivated'))return 'YouTube Data API v3 no está habilitada. Activala en el proyecto de Google Cloud del cliente OAuth.'
 if(status===429||any('quotaExceeded','dailyLimitExceeded','rateLimitExceeded','userRateLimitExceeded','RESOURCE_EXHAUSTED'))return 'Se alcanzó el límite de consultas de YouTube. Volvé a intentar cuando se restablezca la cuota.'
 if(any('youtubeSignupRequired','channelNotFound'))return 'La cuenta todavía no tiene un canal de YouTube. Podés abrir YouTube para completar el perfil.'
 if(status===403)return 'Google rechazó la consulta. Revisá el consentimiento, los usuarios de prueba y el permiso de lectura de YouTube.'
 if(status>=500)return 'YouTube no está disponible en este momento. Volvé a intentar.'
 return 'No se pudo obtener esta selección de YouTube.'
}
if(typeof module!=='undefined')Object.assign(module.exports,{youtubeApiError})

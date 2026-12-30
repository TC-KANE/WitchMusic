'use strict'
;(()=>{
 const player=$('player'),mini=document.querySelector('footer'),track=mini.querySelector('.track')
 const button=(name,fn)=>$(name).onclick=fn
 function expand(){
  if(player.open)return
  sync();player.showModal();document.body.classList.add('listening')
  player.scrollTop=0
 }
 track.tabIndex=0;track.role='button'
 track.setAttribute('aria-label','Ampliar reproductor')
 track.setAttribute('aria-haspopup','dialog')
 track.onkeydown=e=>{
  if(e.target===track&&['Enter',' '].includes(e.key)){e.preventDefault();expand()}
 }
 mini.addEventListener('click',e=>{if(!e.target.closest('button,input,a'))expand()})
 button('minimize',()=>player.close())
 player.onclose=()=>document.body.classList.remove('listening')
 function progress(){
  if(!player.open)return
  const length=Number.isFinite(audio.duration)?audio.duration:current.duration
  const slider=$('songSeek')
  slider.disabled=!Number.isFinite(length)||length<=0
  slider.max=slider.disabled?1:length;slider.value=audio.currentTime
  slider.style.setProperty('--progress',100*slider.value/slider.max+'%')
  $('songAt').textContent=fmt(audio.currentTime)
  $('songLength').textContent=fmt(length)
  slider.setAttribute('aria-valuetext',fmt(audio.currentTime)+' de '+fmt(length))
 }
 function sync(){
  const fave=likes.has(current.id)
  if($('album').getAttribute('src')!==current.art)$('album').src=current.art
  $('fullName').textContent=current.name;$('fullArtist').textContent=current.artist
  for(const [id,kind] of [['fullName','album'],['fullArtist','artist']]){
   const route=catalogRouteFor(current,kind);$(id).disabled=!route
   $(id).title=route?'Abrir '+(kind==='album'?'álbum':'artista'):'Sin datos vinculados'
  }
  $('fullLove').classList.toggle('liked',fave)
  $('fullLove').setAttribute('aria-pressed',fave)
  $('fullLove').setAttribute('aria-label',fave?'Quitar de favoritos':'Agregar a favoritos')
  $('fullPlay').innerHTML=icon(audio.paused?'play':'pause')
  $('fullPlay').setAttribute('aria-label',audio.paused?'Reproducir':'Pausar')
  $('fullShuffle').setAttribute('aria-pressed',mode==='shuffle')
  $('fullRepeat').dataset.state=repeatMode
  $('fullRepeat').setAttribute('aria-label','Repetición · '+repeatLabels[repeatMode])
  $('repeatState').textContent=repeatLabels[repeatMode]
  progress()
 }
 for(const [full,original] of Object.entries({fullLove:'love',fullPrev:'prev',fullNext:'next',fullPlay:'play',fullLyrics:'lyrics',fullRepeat:'loop'})){
  button(full,()=>{$(original).click();sync()})
 }
 button('fullName',()=>openLocalCatalog(catalogRouteFor(current,'album')))
 button('fullArtist',()=>openLocalCatalog(catalogRouteFor(current,'artist')))
 button('fullShuffle',()=>{
  if(mode==='shuffle'){mode='normal';resetPool(pool,current)}
  else{
   generation++;mode='shuffle';upcoming=shuffled(pool.filter(t=>t!==current));showHistory=false;paintQueue()
  }
  sync()
 })
 $('songSeek').oninput=e=>{audio.currentTime=+e.target.value;progress()}
 player.addEventListener('keydown',e=>{
  if(e.code==='Space'&&e.target===player){e.preventDefault();toggle()}
 })
 for(const event of ['play','pause','loadedmetadata','durationchange','emptied'])audio.addEventListener(event,sync)
 audio.addEventListener('timeupdate',progress)
 player.addEventListener('focusin',progress)
 document.addEventListener('waveTrack',sync)
 let y
 player.addEventListener('touchstart',e=>{y=e.target.closest('#album,.playerTop')?e.touches[0].clientY:null},{passive:true})
 player.addEventListener('touchend',e=>{if(y!=null&&player.scrollTop===0&&e.changedTouches[0].clientY-y>90)player.close();y=null},{passive:true})
})()

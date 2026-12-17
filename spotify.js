'use strict'
const $=id=>document.getElementById(id),redirect=location.origin+location.pathname
$('redirect').textContent=redirect
const b64=bytes=>btoa(String.fromCharCode(...bytes)).split('+').join('-').split('/').join('_').split('=').join('')
const random=()=>b64(crypto.getRandomValues(new Uint8Array(48)))
let token,offset=0
$('auth').onsubmit=async e=>{
 e.preventDefault()
 if(location.protocol!=='https:'&&location.hostname!=='127.0.0.1')return $('msg').textContent='Usá HTTPS o la dirección 127.0.0.1.'
 try{
 const verifier=random(),state=random(),client_id=$('client').value
 const digest=await crypto.subtle.digest('SHA-256',new TextEncoder().encode(verifier))
 sessionStorage.setItem('auth',JSON.stringify({verifier,state,client_id}))
 const q=new URLSearchParams({response_type:'code',client_id,redirect_uri:redirect,state,scope:'playlist-read-private playlist-read-collaborative',code_challenge_method:'S256',code_challenge:b64(new Uint8Array(digest))})
 location.assign('https://accounts.spotify.com/authorize?'+q)
 }catch{$('msg').textContent='Verificá el almacenamiento de sesión y el origen seguro.'}
}
async function lists(){
 $('more').disabled=true
 try{
 const r=await fetch('https://api.spotify.com/v1/me/playlists?limit=20&offset='+offset,{headers:{Authorization:'Bearer '+token}})
 if(!r.ok)throw Error(String(r.status))
 const data=await r.json()
 for(const item of data.items){
 if(!item||!/^\w{22}$/.test(item.id))continue
 const a=document.createElement('a')
 a.href='https://open.spotify.com/playlist/'+item.id;a.rel='noopener noreferrer';a.target='_blank'
 a.textContent=item.name+' · Abrir en Spotify ↗';a.className='entry'
 $('lists').append(a)
 }
 offset+=data.items.length
 $('msg').textContent=offset+' listas consultadas'
 $('more').hidden=!data.next||!data.items.length
 }catch{$('msg').textContent='No se pudieron consultar las listas. Revisá permisos y acceso de tu aplicación o volvé a conectar.'}
 finally{$('more').disabled=false}
}
$('more').onclick=lists
$('exit').onclick=()=>{token=null;location.replace(redirect)}
async function callback(){
 if(!location.search)return
 const q=new URLSearchParams(location.search)
 history.replaceState({},'',redirect)
 try{
 const conf=JSON.parse(sessionStorage.getItem('auth'))
 sessionStorage.removeItem('auth')
 if(!conf?.state||q.get('state')!==conf.state||!q.get('code'))throw Error()
 const body=new URLSearchParams({grant_type:'authorization_code',code:q.get('code'),client_id:conf.client_id,redirect_uri:redirect,code_verifier:conf.verifier})
 const r=await fetch('https://accounts.spotify.com/api/token',{method:'POST',body})
 if(!r.ok)throw Error()
 token=(await r.json()).access_token
 if(!token)throw Error()
 $('exit').hidden=false;$('auth').hidden=true
 await lists()
 }catch{$('msg').textContent='Conexión cancelada o vencida. Comprobá la dirección de retorno.'}
}
callback()

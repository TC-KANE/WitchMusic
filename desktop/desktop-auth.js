'use strict'
;(()=>{
 // Keep OAuth tokens and the desktop client credential out of the renderer.
 // The loopback backend accepts only requests from this local application.
 const request=(path,data={})=>fetch('/_witch/google/'+path,{
  method:'POST',credentials:'same-origin',cache:'no-store',
  headers:{'Content-Type':'application/json','X-WitchMusic':'1'},body:JSON.stringify(data)
 })
 async function auth(path,data={}){
  const r=await request(path,data)
  const result=await r.json()
  if(!r.ok)throw Error(result.error||'No se pudo completar el acceso de Google.')
  return result
 }
 document.addEventListener('DOMContentLoaded',()=>{
  const shortcut=document.getElementById('desktopGoogle')
  if(shortcut)shortcut.onclick=()=>{
   document.getElementById('accountLogin').click()
   const connect=document.getElementById('connect')
   if(!connect.hidden&&!connect.disabled)connect.click()
  }
 })
 window.WitchDesktop=Object.freeze({auth,query:(resource,params)=>request('api',{resource,params:Object.fromEntries(params)})})
})()

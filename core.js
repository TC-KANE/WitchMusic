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
if(typeof module!=='undefined')module.exports={parseLink,lrc,fmt,step}

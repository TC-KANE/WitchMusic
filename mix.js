'use strict'
const resolveVideo=typeof module!=='undefined' ? require('./core').parseLink : parseLink
// Each cycle contains every track once. Its first item cannot be the previous last.
function shuffled(items,last,rand=Math.random){
 const result=items.slice()
 for(let i=result.length-1;i>0;i--){
  const j=Math.floor(rand()*(i+1))
  ;[result[i],result[j]]=[result[j],result[i]]
 }
 if(result.length>1&&result[0]===last){
  const j=1+Math.floor(rand()*(result.length-1))
  ;[result[0],result[j]]=[result[j],result[0]]
 }
 return result
}
function signature(samples,rate){
 // RMS, zero crossings and dynamic contrast from short windows across the song.
 const len=Math.max(1,Math.round(rate*.05)),values=[]
 let flips=0,total=0
 for(let k=1;k<=80;k++){
  let energy=0,n=0
  for(let i=Math.max(1,Math.floor(samples.length*k/81));n<len&&i<samples.length;i++,n++){
   energy+=samples[i]*samples[i]
   if((samples[i]>=0)!==(samples[i-1]>=0))flips++
  }
  total+=n
  values.push(Math.sqrt(energy/(n||1)))
 }
 values.sort((a,b)=>a-b)
 return [Math.log(.01+values[40]),Math.log(1+rate*flips/(total||1)),(values[72]-values[8])/(.02+values[40])]
}
function similarity(seed,t){
 const common=seed.artist===t.artist&&t.artist!=='Archivo local'
 const diff=seed.sound&&t.sound?seed.sound.reduce((d,v,i)=>d+Math.abs(v-t.sound[i]),0):2
 return diff+(common?0:.6)+Math.min(1,Math.abs((seed.duration||180)-(t.duration||180))/180)
}
function station(items,seed,last,rand=Math.random){
 const ranked=items.map(t=>({t,score:similarity(seed,t)+rand()*.38})).sort((a,b)=>a.score-b.score).map(r=>r.t)
 if(ranked[0]===last&&ranked.length>1)ranked.push(ranked.shift())
 return ranked
}
function searchArgs(term,songs){
 const q=term.trim()
 if(!q)throw Error('Escribí un artista o canción.')
 const args={q,type:'video',videoEmbeddable:'true',videoSyndicated:'true',maxResults:'20'}
 if(songs){
  args.videoCategoryId='10'
  if(!/\baudio\b/i.test(q))args.q+=' audio'
 }
 return args
}
function isSong(t){
 return / - Topic$| - Tema$/i.test(t.channelTitle||'')||/\b(official audio|audio oficial|audio only|audio visualizer)\b/i.test(t.title||'')
}
function ytSequence(rows,mixed=false,prefer=true){
 const valid=rows.filter(t=>/^[a-zA-Z0-9_-]{11}$/.test(t.id))
 const pool=mixed?shuffled(valid):valid
 const order=prefer?pool.filter(t=>isSong(t.snippet)).concat(pool.filter(t=>!isSong(t.snippet))):pool
 const ids=[...new Set(order.map(t=>t.id))].slice(0,50)
 if(!ids.length)return null
 const item=resolveVideo('https://www.youtube.com/watch?v='+ids[0],'youtube')
 if(ids.length>1)item.embed+='?playlist='+ids.slice(1).join(',')
 return item
}
if(typeof module!=='undefined')module.exports={ytSequence,shuffled,signature,similarity,station,searchArgs,isSong}

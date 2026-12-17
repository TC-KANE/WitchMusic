const test=require('node:test'),assert=require('node:assert/strict')
const {shuffled,signature,station,similarity,searchArgs,isSong}=require('../mix')
test('cada ronda contiene todos los temas sin repetir el último al reiniciar',()=>{
 const list=[0,1,2,3,4]
 let last=0
 for(let i=0;i<250;i++){
  const next=shuffled(list,last)
  assert.notEqual(next[0],last)
  assert.deepEqual([...next].sort(),list)
  last=next.at(-1)
 }
})
test('colecciones chicas',()=>{
 assert.deepEqual(shuffled([],0),[])
 assert.deepEqual(shuffled([1],1),[1])
 assert.deepEqual(shuffled([1,2],1),[2,1])
})
test('radio detecta semejanza de audio y mantiene el origen intacto',()=>{
 const track=f=>({artist:'Local',duration:120,sound:signature(Float32Array.from({length:48000},(_,i)=>.5*Math.sin(2*Math.PI*f*i/48000)),48000)})
 const seed=track(440),a=track(442),b=track(5200),tracks=[b,a]
 assert.ok(similarity(seed,a)<similarity(seed,b))
 assert.equal(station(tracks,seed,seed,()=>0)[0],a)
 assert.deepEqual(tracks,[b,a])
})
test('radio sin análisis prioriza artista y evita repetición inmediata',()=>{
 const a={artist:'A'},b={artist:'B'},c={artist:'A'}
 assert.equal(station([b,c],a,a,()=>0)[0],c)
 assert.equal(station([b,c],a,c,()=>0)[0],b)
})
test('prioridad musical con y sin filtro',()=>{
 const music=searchArgs('Muse',true)
 assert.equal(music.videoCategoryId,'10')
 assert.equal(music.q,'Muse audio')
 assert.equal(searchArgs('Muse audio',true).q,'Muse audio')
 assert.equal(searchArgs('Muse',false).videoCategoryId,undefined)
 assert.equal(searchArgs('Muse',false).q,'Muse')
 assert.throws(()=>searchArgs('  ',true))
})
test('indicios de versión de audio',()=>{
 assert.ok(isSong({channelTitle:'Banda - Topic'}))
 assert.ok(isSong({title:'Mi tema (Audio Oficial)'}))
 assert.equal(isSong({title:'Mi tema (Music Video)'}),false)
})
test('sesión YouTube prioriza audio, conserva orden opcional y excluye duplicados',()=>{
 const {ytSequence}=require('../mix')
 const video={id:'aaaaaaaaaaa',snippet:{title:'Video'}},song={id:'bbbbbbbbbbb',snippet:{title:'Audio oficial'}}
 const input=[video,song,video]
 assert.equal(ytSequence(input).embed,'https://www.youtube.com/embed/bbbbbbbbbbb?playlist=aaaaaaaaaaa')
 assert.equal(ytSequence(input,false,false).id,video.id)
 assert.equal(ytSequence([]),null)
 assert.equal(ytSequence([{id:'javascript:123'}]),null)
})

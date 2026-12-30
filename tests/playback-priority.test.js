'use strict'
const {test}=require('node:test')
const assert=require('node:assert/strict')
const vm=require('node:vm')
const {readFileSync}=require('node:fs')

// Exercise the actual transport functions using a fake media element. No remote
// media is contacted, and the test never renders or decodes a music file.
function mock(){
 const source=readFileSync('app.js','utf8')
 const code=source.slice(source.indexOf('let renderFrame=0,playAttempt=0'),source.indexOf('audio.onplay='))
 const calls=[],frames=[],pending=[],elements={}
 const $=id=>elements[id]??={value:1,textContent:'',setAttribute(){},replaceChildren(){}}
 const audio={paused:true,play(){calls.push('play');return new Promise((resolve,reject)=>pending.push({resolve,reject}))},pause(){this.paused=true;calls.push('pause')}}
 const context=vm.createContext({audio,$,current:{id:'a'},window:{},navigator:{},document:{dispatchEvent(){}},Event:class{},icon:()=>'',fmt:()=>'',tint(){},render(){calls.push('render')},enableSound(){},toast(){calls.push('toast')},requestAnimationFrame(fn){frames.push(fn);return frames.length},showLyrics(){}})
 vm.runInContext(code,context)
 return {calls,frames,pending,run:(expr)=>vm.runInContext(expr,context)}
}
test('select requests playback before rendering the library; repeated updates coalesce',()=>{
 const m=mock()
 m.run('select({id:"b",src:"blob:b",name:"B",artist:"test",art:"blob:cover",duration:1})')
 assert.deepEqual(m.calls,['play'])
 m.run('renderSoon(); renderSoon()')
 assert.equal(m.frames.length,1)
 m.frames.shift()()
 assert.deepEqual(m.calls,['play','render'])
})
test('a superseded play rejection cannot show an error for the new selection',async()=>{
 const m=mock()
 m.run('start();start()')
 m.pending[0].reject(new Error('previous request'))
 await Promise.resolve();await Promise.resolve()
 assert.equal(m.calls.filter(x=>x==='toast').length,0)
 m.pending[1].reject(new Error('current request'))
 await Promise.resolve();await Promise.resolve()
 assert.equal(m.calls.filter(x=>x==='toast').length,1)
})
